package com.vigia.app

import android.graphics.PointF
import android.graphics.RectF
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions

data class TrackedObj(
    val id: Int,
    val rect: RectF,
    val label: String,
    val entry: KBEntry,
    val distanceM: Float
)

data class TrackedFace(
    val id: Int,
    val rect: RectF,
    val smile: Float,
    val olhoEsq: Float,
    val olhoDir: Float,
    val contours: List<List<PointF>>
)

data class TrackedHand(
    val points: List<PointF>
)

data class VisionResult(
    val objects: List<TrackedObj>,
    val sceneLabels: List<String>,
    val faces: List<TrackedFace>,
    val hands: List<TrackedHand>,
    val imgW: Int,
    val imgH: Int,
    val timestamp: Long
)

/**
 * Analisa o fluxo da câmera com 4 detectores do ML Kit (todos offline).
 * v1.1: confiança mínima alta, exigência de estabilidade anti-falsos-positivos,
 * rosto no modo preciso e mãos só quando uma pessoa real está na cena.
 */
class VisionAnalyzer(
    private val detectObjects: () -> Boolean,
    private val detectFaces: () -> Boolean,
    private val detectHands: () -> Boolean,
    private val strictMode: () -> Boolean,
    private val onResult: (VisionResult) -> Unit
) : ImageAnalysis.Analyzer {

    private val objectDetector = ObjectDetection.getClient(
        ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
            .enableMultipleObjects()
            .enableClassification()
            .build()
    )

    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder()
            .setConfidenceThreshold(0.5f)
            .build()
    )

    // Modo PRECISO + tamanho mínimo de rosto: bem menos rosto fantasma
    private val faceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.15f)
            .build()
    )

    // Modelo PRECISO de pose: rastreio de mão muito melhor
    private val poseDetector = PoseDetection.getAccurateClient(
        AccuratePoseDetectorOptions.Builder()
            .setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE)
            .build()
    )

    private var lastAnalysis = 0L
    private var lastPersonSeen = 0L
    private val objStabilizer = LabelStabilizer()
    private val faceStabilizer = FaceStabilizer()

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - lastAnalysis < 160L) {
            imageProxy.close()
            return
        }
        lastAnalysis = now

        val media = imageProxy.image
        if (media == null) {
            imageProxy.close()
            return
        }
        val rotation = imageProxy.imageInfo.rotationDegrees
        val image = InputImage.fromMediaImage(media, rotation)

        val rotated = rotation == 90 || rotation == 270
        val imgW = if (rotated) imageProxy.height else imageProxy.width
        val imgH = if (rotated) imageProxy.width else imageProxy.height

        val strict = strictMode()
        val minConf = if (strict) 0.72f else 0.58f
        val minConsecutive = if (strict) 3 else 2

        val wantObjects = detectObjects()
        val wantFaces = detectFaces()
        val wantHands = detectHands()

        val objTask = if (wantObjects) objectDetector.process(image) else null
        val labelTask = if (wantObjects) labeler.process(image) else null
        val faceTask = if (wantFaces) faceDetector.process(image) else null
        // Mãos só são rastreadas quando uma pessoa real esteve na cena há pouco
        val personRecently = now - lastPersonSeen < 3000L
        val poseTask = if (wantHands && personRecently) poseDetector.process(image) else null

        val tasks = listOfNotNull(objTask, labelTask, faceTask, poseTask)

        Tasks.whenAllComplete(tasks)
            .addOnSuccessListener {
                try {
                    // ---------- Rótulos da cena (só os de confiança alta) ----------
                    val sceneLabels = mutableListOf<String>()
                    val rawSceneLabels = mutableListOf<Pair<String, Float>>()
                    labelTask?.let { t ->
                        if (t.isSuccessful) {
                            t.result.forEach { l ->
                                rawSceneLabels.add(l.text to l.confidence)
                                if (l.confidence >= minConf) sceneLabels.add(l.text)
                            }
                        }
                    }

                    // Pessoa na cena? (para liberar o rastreio das mãos)
                    val personWords = listOf("person", "people", "human", "man", "woman", "boy", "girl", "child", "pessoa")
                    if (rawSceneLabels.any { p -> p.second >= 0.5f && personWords.any { w -> p.first.lowercase().contains(w) } }) {
                        lastPersonSeen = now
                    }

                    // Melhor rótulo da cena que existe no bunker (ordem = maior confiança primeiro)
                    val sceneEntry: KBEntry? = sceneLabels.firstNotNullOfOrNull { KnowledgeBase.find(it) }

                    // ---------- Objetos ----------
                    val rawObjects = mutableListOf<TrackedObj>()
                    objTask?.let { t ->
                        if (t.isSuccessful) {
                            t.result.forEachIndexed { index, obj ->
                                val box = RectF(obj.boundingBox)
                                // Caixas minúsculas são ruído: ignora
                                if (box.width() < imgW * 0.08f || box.height() < imgH * 0.08f) return@forEachIndexed

                                val melhorLabel = obj.labels.maxByOrNull { it.confidence }
                                val entryDoObjeto = obj.labels
                                    .sortedByDescending { it.confidence }
                                    .firstNotNullOfOrNull { l -> KnowledgeBase.find(l.text) }

                                val escolhido = when {
                                    entryDoObjeto != null -> entryDoObjeto
                                    index == 0 && sceneEntry != null -> sceneEntry
                                    !strict && melhorLabel != null && melhorLabel.confidence >= 0.65f ->
                                        KnowledgeBase.entradaGenerica(melhorLabel.text)
                                    else -> null // no modo rigoroso, desconhecido não vira spam na tela
                                }

                                if (escolhido != null) {
                                    rawObjects.add(
                                        TrackedObj(
                                            id = index,
                                            rect = box,
                                            label = escolhido.nome,
                                            entry = escolhido,
                                            distanceM = estimarDistancia(box, escolhido.alturaMediaM, imgH)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Nenhuma caixa, mas a cena tem rótulo CONFIÁVEL e conhecido:
                    // alvo central (ex.: tomada na parede)
                    if (rawObjects.isEmpty() && sceneEntry != null) {
                        val box = RectF(imgW * 0.32f, imgH * 0.34f, imgW * 0.68f, imgH * 0.66f)
                        rawObjects.add(
                            TrackedObj(
                                id = 99,
                                rect = box,
                                label = sceneEntry.nome,
                                entry = sceneEntry,
                                distanceM = estimarDistancia(box, sceneEntry.alturaMediaM, imgH)
                            )
                        )
                    }

                    // Filtro de estabilidade: só mostra o que persiste vários quadros
                    val objects = objStabilizer.filter(rawObjects, minConsecutive)

                    // ---------- Rostos (precisos + estáveis + tamanho mínimo) ----------
                    val rawFaces = mutableListOf<TrackedFace>()
                    faceTask?.let { t ->
                        if (t.isSuccessful) {
                            t.result.forEachIndexed { index, face ->
                                val box = RectF(face.boundingBox)
                                if (box.width() < imgW * 0.10f) return@forEachIndexed
                                val contours = face.allContours
                                    .filter { it.points.isNotEmpty() }
                                    .map { c -> c.points.map { PointF(it.x, it.y) } }
                                rawFaces.add(
                                    TrackedFace(
                                        id = index,
                                        rect = box,
                                        smile = face.smilingProbability ?: -1f,
                                        olhoEsq = face.leftEyeOpenProbability ?: -1f,
                                        olhoDir = face.rightEyeOpenProbability ?: -1f,
                                        contours = contours
                                    )
                                )
                            }
                        }
                    }
                    if (rawFaces.isNotEmpty()) lastPersonSeen = now
                    val faceEstavel = faceStabilizer.update(rawFaces.isNotEmpty())
                    val faces = if (faceEstavel) rawFaces else emptyList()

                    // ---------- Mãos (só com pessoa na cena, modelo preciso) ----------
                    val hands = mutableListOf<TrackedHand>()
                    poseTask?.let { t ->
                        if (t.isSuccessful) {
                            val pose = t.result
                            val left = maoPontos(pose, leftSide = true)
                            val right = maoPontos(pose, leftSide = false)
                            if (left.isNotEmpty()) hands.add(TrackedHand(left))
                            if (right.isNotEmpty()) hands.add(TrackedHand(right))
                        }
                    }

                    onResult(
                        VisionResult(
                            objects = objects,
                            sceneLabels = sceneLabels,
                            faces = faces,
                            hands = hands,
                            imgW = imgW,
                            imgH = imgH,
                            timestamp = now
                        )
                    )
                } catch (_: Exception) {
                } finally {
                    imageProxy.close()
                }
            }
            .addOnFailureListener {
                imageProxy.close()
            }
    }

    private fun maoPontos(pose: com.google.mlkit.vision.pose.Pose, leftSide: Boolean): List<PointF> {
        val tipos = if (leftSide) {
            listOf(
                PoseLandmark.LEFT_WRIST, PoseLandmark.LEFT_THUMB, PoseLandmark.LEFT_INDEX,
                PoseLandmark.LEFT_PINKY
            )
        } else {
            listOf(
                PoseLandmark.RIGHT_WRIST, PoseLandmark.RIGHT_THUMB, PoseLandmark.RIGHT_INDEX,
                PoseLandmark.RIGHT_PINKY
            )
        }
        return tipos.mapNotNull { tipo ->
            val lm = pose.getPoseLandmark(tipo)
            if (lm != null && lm.inFrameLikelihood > 0.4f) PointF(lm.position.x, lm.position.y) else null
        }
    }

    /** Distância estimada pela altura aparente do objeto na imagem (modelo pinhole simplificado). */
    private fun estimarDistancia(box: RectF, alturaRealM: Float, imgH: Int): Float {
        val boxH = box.height().coerceAtLeast(1f)
        val focal = imgH * 1.1f
        val d = (alturaRealM * focal) / boxH
        return d.coerceIn(0.2f, 12f)
    }

    fun close() {
        try { objectDetector.close() } catch (_: Exception) {}
        try { labeler.close() } catch (_: Exception) {}
        try { faceDetector.close() } catch (_: Exception) {}
        try { poseDetector.close() } catch (_: Exception) {}
    }
}
