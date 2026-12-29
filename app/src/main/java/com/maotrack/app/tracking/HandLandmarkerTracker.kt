package com.maotrack.app.tracking

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker

/**
 * Câmera (CameraX ImageAnalysis) -> Bitmap -> MediaPipe HandLandmarker
 * em modo LIVE_STREAM (GPU, com fallback para CPU).
 *
 * Os resultados chegam pelo callback [onResult] com os 21 pontos
 * normalizados de cada mão + o tamanho (pixels) da imagem rotacionada
 * que foi analisada. O desenho na tela fica por conta de [HandOverlay].
 */
class HandLandmarkerTracker(
    private val context: Context,
    private val onResult: (
        hands: List<List<Pair<Float, Float>>>,
        imageWidth: Int,
        imageHeight: Int
    ) -> Unit,
    private val onError: (String) -> Unit = {}
) : ImageAnalysis.Analyzer {

    private var landmarker: HandLandmarker? = null

    @Volatile
    var lightMode: Boolean = false

    /** Câmera frontal espelha a imagem (prévia de selfie) antes de analisar. */
    @Volatile
    var isFrontCamera: Boolean = true

    private var frameCounter = 0L
    private var lastTimestampMs = 0L

    fun init() {
        if (landmarker != null) return
        // 1ª tentativa: GPU. Se o aparelho não suportar, cai para CPU.
        try {
            landmarker = createLandmarker(Delegate.GPU)
        } catch (e: Exception) {
            try {
                landmarker = createLandmarker(Delegate.CPU)
            } catch (e2: Exception) {
                onError("Não consegui iniciar o rastreamento: ${e2.message}")
            }
        }
    }

    private fun createLandmarker(delegate: Delegate): HandLandmarker {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(MODEL_ASSET)
            .setDelegate(delegate)
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setMinHandDetectionConfidence(0.5f)
            .setMinHandPresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setNumHands(2)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setResultListener { result, _ ->
                val hands = result.landmarks().map { hand ->
                    hand.map { lm -> lm.x() to lm.y() }
                }
                // O tamanho da imagem é o do último frame enviado (ver analyze).
                onResult(hands, lastImageWidth, lastImageHeight)
            }
            .build()

        return HandLandmarker.createFromOptions(context, options)
    }

    @Volatile
    private var lastImageWidth = 640

    @Volatile
    private var lastImageHeight = 480

    override fun analyze(image: ImageProxy) {
        try {
            frameCounter++
            // Modo leve: processa um frame sim, um não (economiza CPU/GPU).
            if (lightMode && frameCounter % 2L == 1L) return

            val lm = landmarker ?: return

            val source = yuv420ToBitmap(image)
            val rotation = image.imageInfo.rotationDegrees
            val bitmap = rotateAndMaybeMirror(source, rotation)
            if (bitmap !== source) source.recycle()

            lastImageWidth = bitmap.width
            lastImageHeight = bitmap.height

            val mpImage = BitmapImageBuilder(bitmap).build()

            val now = SystemClock.uptimeMillis()
            val timestamp = synchronized(this) {
                val ts = if (now <= lastTimestampMs) lastTimestampMs + 1 else now
                lastTimestampMs = ts
                ts
            }
            lm.detectAsync(mpImage, timestamp)
        } catch (e: Exception) {
            // Não derruba o app por causa de um frame ruim.
        } finally {
            image.close()
        }
    }

    fun close() {
        try {
            landmarker?.close()
        } catch (_: Exception) {
        }
        landmarker = null
    }

    // -----------------------------------------------------------------
    // Conversão YUV_420_888 (CameraX) -> Bitmap ARGB, sem dependências.
    // -----------------------------------------------------------------

    private fun yuv420ToBitmap(image: ImageProxy): Bitmap {
        val width = image.width
        val height = image.height
        val planes = image.planes
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]

        val yBuffer = yPlane.buffer
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val uRowStride = uPlane.rowStride
        val vRowStride = vPlane.rowStride
        val uPixelStride = uPlane.pixelStride
        val vPixelStride = vPlane.pixelStride

        val pixels = IntArray(width * height)
        var idx = 0
        for (y in 0 until height) {
            val yRow = y * yRowStride
            val uvRowU = (y / 2) * uRowStride
            val uvRowV = (y / 2) * vRowStride
            for (x in 0 until width) {
                val yVal = (yBuffer.get(yRow + x).toInt() and 0xFF) - 16
                val uvIndexU = uvRowU + (x / 2) * uPixelStride
                val uvIndexV = uvRowV + (x / 2) * vPixelStride
                val uVal = (uBuffer.get(uvIndexU).toInt() and 0xFF) - 128
                val vVal = (vBuffer.get(uvIndexV).toInt() and 0xFF) - 128

                val yy = 298 * yVal
                var r = (yy + 409 * vVal + 128) shr 8
                var g = (yy - 100 * uVal - 208 * vVal + 128) shr 8
                var b = (yy + 516 * uVal + 128) shr 8

                r = r.coerceIn(0, 255)
                g = g.coerceIn(0, 255)
                b = b.coerceIn(0, 255)

                pixels[idx++] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    private fun rotateAndMaybeMirror(source: Bitmap, rotationDegrees: Int): Bitmap {
        val normalized = ((rotationDegrees % 360) + 360) % 360
        if (normalized == 0 && !isFrontCamera) return source

        val matrix = Matrix()
        if (normalized != 0) matrix.postRotate(normalized.toFloat())
        if (isFrontCamera) matrix.postScale(-1f, 1f)

        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    companion object {
        const val MODEL_ASSET = "hand_landmarker.task"
    }
}
