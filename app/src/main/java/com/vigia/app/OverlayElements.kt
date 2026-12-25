package com.vigia.app

import android.graphics.PointF
import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Mapeia um retângulo do espaço da imagem para o espaço da tela (FILL_CENTER). */
fun mapRect(r: RectF, imgW: Int, imgH: Int, viewW: Float, viewH: Float): RectF {
    if (imgW <= 0 || imgH <= 0) return r
    val scale = maxOf(viewW / imgW.toFloat(), viewH / imgH.toFloat())
    val dx = (viewW - imgW * scale) / 2f
    val dy = (viewH - imgH * scale) / 2f
    return RectF(
        r.left * scale + dx,
        r.top * scale + dy,
        r.right * scale + dx,
        r.bottom * scale + dy
    )
}

fun mapPoint(p: PointF, imgW: Int, imgH: Int, viewW: Float, viewH: Float): PointF {
    if (imgW <= 0 || imgH <= 0) return p
    val scale = maxOf(viewW / imgW.toFloat(), viewH / imgH.toFloat())
    val dx = (viewW - imgW * scale) / 2f
    val dy = (viewH - imgH * scale) / 2f
    return PointF(p.x * scale + dx, p.y * scale + dy)
}

/** Caixa de rastreio de um objeto, com nome, o que é e distância embaixo. */
@Composable
fun ObjTrackingBox(
    obj: TrackedObj,
    mapped: RectF,
    focused: Boolean,
    cores: VigiaColors
) {
    val borderColor = when {
        obj.entry.perigoso -> cores.danger
        focused -> cores.orange
        else -> Color.White.copy(alpha = 0.75f)
    }
    val boxWidth = (mapped.width() / 2.75f).dp.coerceIn(70.dp, 260.dp)

    Column(
        modifier = Modifier.offset { IntOffset(mapped.left.roundToInt(), mapped.top.roundToInt()) }
    ) {
        Box(
            modifier = Modifier
                .size(
                    width = boxWidth,
                    height = (mapped.height() / 2.75f).dp.coerceIn(50.dp, 320.dp)
                )
                .border(
                    width = if (focused) 3.dp else 2.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(14.dp)
                )
        )
        // Etiqueta embaixo do quadrado: nome, o que é e distância
        Column(
            modifier = Modifier
                .width(boxWidth.coerceAtLeast(130.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (obj.entry.perigoso) {
                    Text("⚠️", fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = obj.label + if (focused) "  🎯" else "",
                    color = if (obj.entry.perigoso) cores.danger else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Text(
                text = obj.entry.oQueE,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.sp,
                maxLines = 2,
                lineHeight = 12.sp
            )
            Text(
                text = "📏 " + KnowledgeBase.formatarDistancia(obj.distanceM) + " (est.)",
                color = cores.orangeSoft,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/** Caixa de rastreio de um rosto, com status, idade e sexo estimados. */
@Composable
fun FaceTrackingBox(
    face: TrackedFace,
    mapped: RectF,
    nomeTag: String?,
    status: String,
    idade: String,
    sexo: String,
    focused: Boolean,
    cores: VigiaColors
) {
    val boxWidth = (mapped.width() / 2.75f).dp.coerceIn(80.dp, 240.dp)

    Column(
        modifier = Modifier.offset { IntOffset(mapped.left.roundToInt(), mapped.top.roundToInt()) }
    ) {
        Box(
            modifier = Modifier
                .size(
                    width = boxWidth,
                    height = (mapped.height() / 2.75f).dp.coerceIn(80.dp, 300.dp)
                )
                .border(
                    width = if (focused) 3.dp else 2.dp,
                    color = if (nomeTag != null) cores.ok else cores.face,
                    shape = RoundedCornerShape(16.dp)
                )
        )
        Column(
            modifier = Modifier
                .width(boxWidth.coerceAtLeast(140.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = "👤 " + (nomeTag ?: "Rosto desconhecido"),
                color = if (nomeTag != null) cores.ok else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = "Status: $status",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 10.sp,
                maxLines = 1
            )
            Text(
                text = "$sexo (est.) • $idade (est.)",
                color = cores.face,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

/** Os "poros" do rastreio do rosto: pontinhos sobre os contornos do rosto. */
@Composable
fun FaceMeshDots(
    face: TrackedFace,
    imgW: Int,
    imgH: Int,
    viewW: Float,
    viewH: Float,
    cores: VigiaColors
) {
    face.contours.forEach { contour ->
        contour.forEach { p ->
            val mp = mapPoint(p, imgW, imgH, viewW, viewH)
            Box(
                modifier = Modifier
                    .offset { IntOffset((mp.x - 1.5f).roundToInt(), (mp.y - 1.5f).roundToInt()) }
                    .size(3.dp)
                    .alpha(0.75f)
                    .background(cores.face, CircleShape)
            )
        }
    }
}

/** Pontinhos do rastreio da mão ("poros" da mão). */
@Composable
fun HandDots(
    hand: TrackedHand,
    imgW: Int,
    imgH: Int,
    viewW: Float,
    viewH: Float,
    cores: VigiaColors
) {
    hand.points.forEach { p ->
        val mp = mapPoint(p, imgW, imgH, viewW, viewH)
        Box(
            modifier = Modifier
                .offset { IntOffset((mp.x - 4f).roundToInt(), (mp.y - 4f).roundToInt()) }
                .size(8.dp)
                .alpha(0.85f)
                .border(2.dp, cores.orangeSoft, CircleShape)
                .background(cores.orange.copy(alpha = 0.35f), CircleShape)
        )
    }
    val pulso = hand.points.firstOrNull()
    if (pulso != null) {
        val mp = mapPoint(pulso, imgW, imgH, viewW, viewH)
        Text(
            text = "✋ mão",
            color = cores.orangeSoft,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.offset { IntOffset(mp.x.roundToInt(), (mp.y + 10f).roundToInt()) }
        )
    }
}
