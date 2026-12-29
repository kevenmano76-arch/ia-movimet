package com.maotrack.app.data

/**
 * Resultado de um frame de câmera já processado.
 * @param hands lista de mãos; cada mão tem 21 pares (x, y) normalizados em [0,1]
 *              na ordem padrão do MediaPipe HandLandmarker (0=WRIST ... 20=PINKY_TIP).
 * @param imageWidth/largura e altura (em pixels) da imagem (já rotacionada)
 *        que foi enviada ao MediaPipe — usados para mapear os pontos
 *        normalizados para a tela sem desalinhar do preview.
 */
data class HandFrame(
    val hands: List<List<Pair<Float, Float>>>,
    val imageWidth: Int = 640,
    val imageHeight: Int = 480
)
