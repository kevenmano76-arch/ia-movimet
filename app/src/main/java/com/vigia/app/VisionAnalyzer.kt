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
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions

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
 * Analisa o fluxo da câmera com 4 detectores do ML Kit (todos offline):
 * objetos, rótulos de cena, rostos (com contornos = "poros") e mãos (pose).
 */
class VisionAnalyzer(
    private val detectObjects: () -> Boolean,
    private val detectFaces: () -> Boolean,
    private val detectHands: () -> Boolean,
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
            .setConfidenceThreshold(0.55f)
            .build()
    )

    private val faceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
    )

    private val poseDetector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
    )

    private var lastAnalysis = 0L

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - lastAnalysis < 140L) {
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

        // Dimensões no espaço já rotacionado (é onde o ML Kit devolve as caixas)
        val rotated = rotation == 90 || rotation == 270
        val imgW = if (rotated) imageProxy.height else imageProxy.width
        val imgH = if (rotated) imageProxy.width else imageProxy.height

        val wantObjects = detectObjects()
        val wantFaces = detectFaces()
        val wantHands = detectHands()

        val objTask = if (wantObjects) objectDetector.process(image) else null
        val labelTask = if (wantObjects) labeler.process(image) else null
        val faceTask = if (wantFaces) faceDetector.process(image) else null
        val poseTask = if (wantHands) poseDetector.process(image) else null

        val tasks = listOfNotNull(objTask, labelTask, faceTask, poseTask)

        Tasks.whenAllComplete(tasks)
            .addOnSuccessListener {
                try {
                    val sceneLabels = mutableListOf<String>()
                    labelTask?.let { t ->
                        if (t.isSuccessful) {
                            t.result.forEach { l -> sceneLabels.add(l.text) }
                        }
                    }

                    // Melhor rótulo da cena que existe no bunker de dados
                    val sceneEntry: KBEntry? = sceneLabels.firstNotNullOfOrNull { KnowledgeBase.find(it) }

                    val objects = mutableListOf<TrackedObj>()
                    objTask?.let { t ->
                        if (t.isSuccessful) {
                            t.result.forEachIndexed { index, obj ->
                                val box = RectF(obj.boundingBox)
                                val classifierLabel = obj.labels.maxByOrNull { it.confidence }?.text
                                val entry = when {
                                    obj.labels.any { KnowledgeBase.find(it.text) != null } ->
                                        obj.labels.firstNotNullOfOrNull { KnowledgeBase.find(it.text) }!!
                                    else -> null
                                }
                                val isLargest = index == 0
                                val chosen = entry
                                    ?: (if (isLargest) sceneEntry else null)
                                    ?: KnowledgeBase.entradaGenerica(classifierLabel ?: sceneLabels.firstOrNull() ?: "objeto")
                                val dist = estimarDistancia(box, chosen.alturaMediaM, imgH)
                                objects.add(
                                    TrackedObj(
                                        id = index,
                                        rect = box,
                                        label = chosen.nome,
                                        entry = chosen,
                                        distanceM = dist
                                    )
                                )
                            }
                        }
                    }

                    // Nenhuma caixa detectada, mas a cena tem rótulo conhecido:
                    // cria um alvo central para o VigIA conseguir focar (ex.: tomada na parede)
                    if (objects.isEmpty() && sceneEntry != null) {
                        val box = RectF(imgW * 0.32f, imgH * 0.34f, imgW * 0.68f, imgH * 0.66f)
                        objects.add(
                            TrackedObj(
                                id = 99,
                                rect = box,
                                label = sceneEntry.nome,
                                entry = sceneEntry,
                                distanceM = estimarDistancia(box, sceneEntry.alturaMediaM, imgH)
                            )
                        )
                    }

                    val faces = mutableListOf<TrackedFace>()
                    faceTask?.let { t ->
                        if (t.isSuccessful) {
                            t.result.forEachIndexed { index, face ->
                                val contours = face.allContours
                                    .filter { it.points.isNotEmpty() }
                                    .map { c -> c.points.map { PointF(it.x, it.y) } }
                                faces.add(
                                    TrackedFace(
                                        id = index,
                                        rect = RectF(face.boundingBox),
                                        smile = face.smilingProbability ?: -1f,
                                        olhoEsq = face.leftEyeOpenProbability ?: -1f,
                                        olhoDir = face.rightEyeOpenProbability ?: -1f,
                                        contours = contours
                                    )
                                )
                            }
                        }
                    }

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
            if (lm != null && lm.inFrameLikelihood > 0.5f) PointF(lm.position.x, lm.position.y) else null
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
