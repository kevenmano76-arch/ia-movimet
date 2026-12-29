package com.maotrack.app.tracking

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker

/**
 * Câmera (CameraX ImageAnalysis) -> Bitmap -> MediaPipe HandLandmarker
 * em modo LIVE_STREAM.
 *
 * Correções importantes desta versão (o app fechava ao mostrar a mão):
 *  - O modelo é criado e usado SOMENTE na thread do analisador da câmera
 *    (antes era criado numa thread IO qualquer e usado na thread da câmera;
 *    com o delegate GPU isso derrubava o processo em vários aparelhos).
 *  - Delegate fixo em CPU: mais lento que GPU, mas não depende do driver
 *    gráfico do aparelho — era a principal causa de crash/sem detecção.
 *  - A imagem chega em RGBA quando possível (cópia rápida do CameraX);
 *    a conversão YUV manual fica só como reserva.
 *  - Qualquer erro (inclusive Error de biblioteca nativa) é capturado:
 *    um frame ruim nunca derruba o app inteiro.
 *  - Throttle de frames + guarda de "inferência em andamento" para não
 *    sobrecarregar CPU/memória em celulares fracos.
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
    private var initialized = false

    @Volatile
    private var initFailed = false

    @Volatile
    private var inferenceInProgress = false

    @Volatile
    private var closed = false

    /** Modo leve: processa ~15 fps em vez de ~30 fps. */
    @Volatile
    var lightMode: Boolean = false

    /** Câmera frontal espelha a imagem (prévia de selfie) antes de analisar. */
    @Volatile
    var isFrontCamera: Boolean = true

    private var lastTimestampMs = 0L

    @Volatile
    private var lastSubmitMs = 0L

    @Volatile
    private var lastImageWidth = 640

    @Volatile
    private var lastImageHeight = 480

    /**
     * Mantido por compatibilidade, mas hoje é seguro chamar de qualquer
     * thread: quem realmente cria o modelo é a thread do analisador,
     * na primeira vez que um frame chega (ver [ensureInitialized]).
     */
    fun init() {
        ensureInitialized()
    }

    private fun ensureInitialized() {
        if (initialized || initFailed || closed) return
        synchronized(this) {
            if (initialized || initFailed || closed) return
            try {
                landmarker = createLandmarker()
                initialized = true
                Log.d(TAG, "HandLandmarker criado (CPU)")
            } catch (t: Throwable) {
                // Throwable (e não só Exception): erros de biblioteca nativa
                // (UnsatisfiedLinkError etc.) também são capturados aqui.
                initFailed = true
                Log.e(TAG, "Falha ao iniciar o HandLandmarker", t)
                onError("Não consegui iniciar o rastreamento (${t.message ?: t.javaClass.simpleName}).")
            }
        }
    }

    private fun createLandmarker(): HandLandmarker {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(MODEL_ASSET)
            .setDelegate(Delegate.CPU)
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setMinHandDetectionConfidence(0.5f)
            .setMinHandPresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setNumHands(1) // 1 mão: bem mais leve/estável em celular fraco
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setResultListener { result, _ ->
                try {
                    val hands = result.landmarks()
                        .filter { hand ->
                            hand.size == 21 && hand.all { lm ->
                                lm.x().isFinite() && lm.y().isFinite()
                            }
                        }
                        .map { hand -> hand.map { lm -> lm.x() to lm.y() } }
                    onResult(hands, lastImageWidth, lastImageHeight)
                } catch (t: Throwable) {
                    Log.e(TAG, "Erro ao processar resultado do MediaPipe", t)
                } finally {
                    inferenceInProgress = false
                }
            }
            .setErrorListener { error ->
                inferenceInProgress = false
                Log.e(TAG, "MediaPipe erro de inferência", error)
                onError("Erro no rastreamento: ${error.message ?: "erro desconhecido"}")
            }
            .build()

        return HandLandmarker.createFromOptions(context, options)
    }

    override fun analyze(image: ImageProxy) {
        try {
            ensureInitialized()
            if (!initialized) return

            val lm = landmarker ?: return

            // Throttle: no máximo ~30 fps (normal) ou ~15 fps (modo leve).
            val now = SystemClock.uptimeMillis()
            val minIntervalMs = if (lightMode) 66L else 33L
            if (now - lastSubmitMs < minIntervalMs) return

            // Se ainda tem inferência em andamento, descarta este frame.
            if (inferenceInProgress) return

            val source = imageToBitmap(image)
            val rotation = image.imageInfo.rotationDegrees
            val bitmap = rotateAndMaybeMirror(source, rotation)
            if (bitmap !== source) source.recycle()

            lastImageWidth = bitmap.width
            lastImageHeight = bitmap.height

            val mpImage = BitmapImageBuilder(bitmap).build()

            val timestamp = synchronized(this) {
                val ts = if (now <= lastTimestampMs) lastTimestampMs + 1 else now
                lastTimestampMs = ts
                ts
            }

            inferenceInProgress = true
            lastSubmitMs = now
            try {
                lm.detectAsync(mpImage, timestamp)
            } catch (t: Throwable) {
                inferenceInProgress = false
                Log.e(TAG, "detectAsync falhou", t)
            }
        } catch (t: Throwable) {
            // Um frame ruim jamais derruba o app.
            Log.e(TAG, "Falha ao analisar frame da câmera", t)
        } finally {
            image.close()
        }
    }

    fun close() {
        closed = true
        synchronized(this) {
            try {
                landmarker?.close()
            } catch (t: Throwable) {
                Log.e(TAG, "Erro ao fechar HandLandmarker", t)
            }
            landmarker = null
            initialized = false
            inferenceInProgress = false
        }
    }

    // -----------------------------------------------------------------
    // Conversão do frame -> Bitmap
    // RGBA (preferido, rápido) ou YUV_420_888 (reserva, manual).
    // -----------------------------------------------------------------

    private fun imageToBitmap(image: ImageProxy): Bitmap {
        // Pedimos só RGBA ou YUV_420_888 ao CameraX: se não for YUV, é RGBA.
        // (Não existe ImageFormat.RGBA_8888 no Android — por isso a checagem é invertida.)
        return if (image.format != ImageFormat.YUV_420_888) {
            val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
            val buffer = image.planes[0].buffer.duplicate()
            buffer.rewind()
            bitmap.copyPixelsFromBuffer(buffer)
            bitmap
        } else {
            yuv420ToBitmap(image)
        }
    }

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
        private const val TAG = "MaoTrackTracker"
        const val MODEL_ASSET = "hand_landmarker.task"
    }
}
