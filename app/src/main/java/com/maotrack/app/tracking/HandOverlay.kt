package com.maotrack.app.tracking

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.hypot
import kotlin.math.max

/**
 * =====================================================================
 *  HandOverlay — renderizador do "modo contorno neon" (arquivo isolado)
 * =====================================================================
 *  Desenha, usando só os 21 pontos do MediaPipe HandLandmarker, o
 *  CONTORNO ao redor da mão inteira (pulso -> polegar -> dedos ->
 *  volta pelo lado do dedo mínimo), igual ao efeito das fotos:
 *  traço neon com brilho (glow) em volta e núcleo claro no centro.
 *
 *  Este arquivo é AUTOCONTIDO: só depende de Jetpack Compose.
 *  Para reaproveitar em outro app, basta copiar este arquivo e
 *  chamar [HandOverlay] passando os pontos normalizados + cores.
 *
 *  @param hands      lista de mãos; cada mão = 21 pares (x, y) normalizados [0,1]
 *                    na ordem: 0 pulso, 1-4 polegar (base..ponta),
 *                    5-8 indicador, 9-12 médio, 13-16 anelar, 17-20 mínimo.
 *  @param lineColor  cor principal do traço do contorno.
 *  @param glowColor  cor do brilho (camada externa, mais grossa e translúcida).
 *  @param dotColor   cor das bolinhas na ponta de cada dedo.
 *  @param lineWidth  espessura base (8 = padrão).
 *  @param imageWidth largura em pixels da imagem analisada (já rotacionada).
 *  @param imageHeight altura em pixels da imagem analisada (já rotacionada).
 */
@Composable
fun HandOverlay(
    hands: List<List<Pair<Float, Float>>>,
    lineColor: Color,
    glowColor: Color,
    dotColor: Color,
    lineWidth: Float,
    imageWidth: Int,
    imageHeight: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        try {
        if (hands.isEmpty()) return@Canvas

        val wImg = imageWidth.coerceAtLeast(1).toFloat()
        val hImg = imageHeight.coerceAtLeast(1).toFloat()

        // Preview em FILL_CENTER: escala a imagem cobrindo a tela (corta o excesso).
        val scale = max(size.width / wImg, size.height / hImg)
        val offX = (size.width - wImg * scale) / 2f
        val offY = (size.height - hImg * scale) / 2f

        fun toCanvas(p: Offset): Offset =
            Offset(offX + p.x * scale, offY + p.y * scale)

        // Espessura proporcional à tela (a configuração é um multiplicador).
        val safeLineWidth = if (lineWidth.isFinite()) lineWidth else 8f
        val baseStroke = ((safeLineWidth / 8f) * (size.minDimension * 0.014f))
            .let { if (it.isFinite()) it else 8f }
            .coerceIn(2f, 32f)

        for (hand in hands) {
            if (hand.size != 21) continue
            if (hand.any { !it.first.isFinite() || !it.second.isFinite() }) continue

            // Pontos em coordenadas de pixel da imagem analisada.
            val pts: List<Offset> = hand.map { Offset(it.first * wImg, it.second * hImg) }

            val outline = buildHandOutline(pts)
            if (outline != null) {
                val path = Path()
                var firstMove = true
                for (seg in outline) {
                    when (seg) {
                        is Seg.Move -> {
                            path.moveTo(toCanvas(seg.to).x, toCanvas(seg.to).y)
                            firstMove = false
                        }
                        is Seg.Line -> {
                            val c = toCanvas(seg.to)
                            if (firstMove) {
                                path.moveTo(c.x, c.y); firstMove = false
                            } else path.lineTo(c.x, c.y)
                        }
                        is Seg.Quad -> {
                            val ctrl = toCanvas(seg.ctrl)
                            val end = toCanvas(seg.to)
                            path.quadraticBezierTo(ctrl.x, ctrl.y, end.x, end.y)
                        }
                    }
                }
                path.close()

                val round = Stroke(
                    width = baseStroke,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                // 1) Brilho externo (glow) grosso e translúcido.
                drawPath(
                    path = path,
                    color = glowColor,
                    alpha = 0.30f,
                    style = Stroke(
                        width = baseStroke * 3.6f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                // 2) Traço principal na cor escolhida.
                drawPath(
                    path = path,
                    color = lineColor,
                    alpha = 0.55f,
                    style = Stroke(
                        width = baseStroke * 1.9f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                // 3) Núcleo claro (quase branco) no centro — efeito tubo de neon.
                drawPath(
                    path = path,
                    color = lerp(lineColor, Color.White, 0.55f),
                    alpha = 0.95f,
                    style = round
                )
            }

            // Bolinhas na ponta de cada dedo (4, 8, 12, 16, 20).
            val tipRadius = (baseStroke * 0.65f).coerceAtLeast(3f)
            for (tipIdx in listOf(4, 8, 12, 16, 20)) {
                val c = toCanvas(pts[tipIdx])
                drawCircle(color = dotColor, radius = tipRadius, center = c)
                drawCircle(
                    color = lerp(dotColor, Color.White, 0.6f),
                    radius = tipRadius * 0.45f,
                    center = c
                )
            }
        }
        } catch (t: Throwable) {
            // Desenho jamais derruba o app: pontos estranhos são só ignorados.
            Log.e("MaoTrackOverlay", "Erro ao desenhar contorno", t)
        }
    }
}

// ---------------------------------------------------------------------
// Geometria da silhueta (tudo em pixels da imagem, sem telas/cores)
// ---------------------------------------------------------------------

private sealed class Seg {
    data class Move(val to: Offset) : Seg()
    data class Line(val to: Offset) : Seg()
    data class Quad(val ctrl: Offset, val to: Offset) : Seg()
}

private data class FingerOutline(
    val firstSide: List<Offset>,      // base -> ponta (lado por onde o contorno sobe)
    val secondSide: List<Offset>,     // base -> ponta (lado por onde o contorno desce)
    val firstTipExt: Offset,          // canto estendido da ponta (1º lado)
    val secondTipExt: Offset,         // canto estendido da ponta (2º lado)
    val apex: Offset                  // ponto mais alto da curva da ponta
)

/** Índices das cadeias de cada dedo (base..ponta). */
private val FINGER_CHAINS = listOf(
    listOf(1, 2, 3, 4),     // polegar
    listOf(5, 6, 7, 8),     // indicador
    listOf(9, 10, 11, 12),  // médio
    listOf(13, 14, 15, 16), // anelar
    listOf(17, 18, 19, 20)  // mínimo
)

/** Meia-largura de cada dedo, como fração da distância pulso->base do médio. */
private val FINGER_HALF_FACTORS = listOf(0.135f, 0.105f, 0.110f, 0.105f, 0.090f)

/**
 * Ponto de referência usado para decidir qual lado do dedo é o primeiro
 * do contorno, e se o primeiro lado é o mais PERTO (+true) ou mais
 * LONGE (-false) desse ponto:
 *  - polegar: sobe pelo lado de fora (longe do indicador);
 *  - os demais: sobem pelo lado virado para o dedo anterior (perto dele).
 */
private val FINGER_FIRST_NEARER = listOf(false, true, true, true, true)
private val FINGER_REF_INDEX = listOf(5, 4, 5, 9, 13)

private fun buildHandOutline(pts: List<Offset>): List<Seg>? {
    if (pts.size < 21) return null

    val palmScale = dist(pts[0], pts[9]).coerceAtLeast(1f)

    val fingers: List<FingerOutline> = FINGER_CHAINS.mapIndexed { fi, chain ->
        buildFinger(pts, chain, palmScale * FINGER_HALF_FACTORS[fi], fi)
    }

    // Lado do pulso virado para o polegar e para o dedo mínimo.
    val palmDir = norm(sub(pts[9], pts[0]))
    val wristPerp = Offset(-palmDir.y, palmDir.x)
    val wristCenter = add(pts[0], mul(palmDir, -palmScale * 0.30f)) // prolonga um pouco pelo antebraço
    val candA = add(wristCenter, mul(wristPerp, palmScale * 0.40f))
    val candB = sub(wristCenter, mul(wristPerp, palmScale * 0.40f))
    val wristThumbSide: Offset
    val wristPinkySide: Offset
    if (dist(candA, pts[1]) <= dist(candB, pts[1])) {
        wristThumbSide = candA; wristPinkySide = candB
    } else {
        wristThumbSide = candB; wristPinkySide = candA
    }

    val segs = mutableListOf<Seg>()
    segs += Seg.Move(wristThumbSide)

    for (f in fingers) {
        // Sobe o primeiro lado.
        segs += Seg.Line(f.firstSide[0])
        for (i in 1 until f.firstSide.lastIndex) segs += Seg.Line(f.firstSide[i])
        segs += Seg.Line(f.firstTipExt)
        // Curva arredondada da ponta do dedo.
        segs += Seg.Quad(f.apex, f.secondTipExt)
        // Desce o segundo lado.
        for (i in f.secondSide.lastIndex - 1 downTo 0) segs += Seg.Line(f.secondSide[i])
        // O próximo dedo (ou o pulso) é ligado ao final desta base:
        // a linha entre as bases vizinhas forma o "V" entre os dedos.
    }

    segs += Seg.Line(wristPinkySide)
    return segs
}

private fun buildFinger(
    pts: List<Offset>,
    chain: List<Int>,
    halfWidth: Float,
    fingerIndex: Int
): FingerOutline {
    val fingersPts = chain.map { pts[it] }

    // Direção e perpendicular suavizadas em cada ponto da cadeia.
    val sideA = mutableListOf<Offset>()
    val sideB = mutableListOf<Offset>()
    var tipDir = Offset.Zero
    for (i in fingersPts.indices) {
        val dir = when (i) {
            0 -> norm(sub(fingersPts[1], fingersPts[0]))
            fingersPts.lastIndex -> norm(sub(fingersPts[i], fingersPts[i - 1]))
            else -> norm(sub(fingersPts[i + 1], fingersPts[i - 1]))
        }
        if (i == fingersPts.lastIndex) tipDir = dir
        val perp = Offset(-dir.y, dir.x)
        val off = mul(perp, halfWidth)
        sideA += add(fingersPts[i], off)
        sideB += sub(fingersPts[i], off)
    }

    // Escolhe qual lado é o primeiro do contorno usando o ponto de referência.
    val ref = pts[FINGER_REF_INDEX[fingerIndex]]
    val nearerIsA = dist(sideA[0], ref) <= dist(sideB[0], ref)
    val firstIsNearer = FINGER_FIRST_NEARER[fingerIndex]
    val firstSide: List<Offset>
    val secondSide: List<Offset>
    if (nearerIsA == firstIsNearer) {
        firstSide = sideA; secondSide = sideB
    } else {
        firstSide = sideB; secondSide = sideA
    }

    val ext = mul(tipDir, halfWidth * 1.15f)
    val firstTipExt = add(firstSide.last(), ext)
    val secondTipExt = add(secondSide.last(), ext)
    val apex = add(fingersPts.last(), mul(tipDir, halfWidth * 1.5f))

    return FingerOutline(firstSide, secondSide, firstTipExt, secondTipExt, apex)
}

// --- matemática de vetores simples sobre Offset ---

private fun add(a: Offset, b: Offset) = Offset(a.x + b.x, a.y + b.y)
private fun sub(a: Offset, b: Offset) = Offset(a.x - b.x, a.y - b.y)
private fun mul(a: Offset, s: Float) = Offset(a.x * s, a.y * s)
private fun len(a: Offset) = hypot(a.x, a.y)
private fun dist(a: Offset, b: Offset) = len(sub(a, b))
private fun norm(a: Offset): Offset {
    val l = len(a)
    return if (l < 1e-6f) Offset.Zero else Offset(a.x / l, a.y / l)
}
