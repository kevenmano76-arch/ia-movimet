package com.vigia.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Entrada cinematográfica do VigIA:
 * vários quadrados no centro com imagens de coisas do "bunker de dados"
 * deslizam para os lados aumentando a velocidade, ficam brancos,
 * a luz explode e aparece o nome vigIA (vig laranja, IA laranja).
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(5600, easing = LinearEasing))
        onFinished()
    }

    val p = progress.value
    val cores = LocalVigiaColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050507))
            .clickable { onFinished() }, // toque para pular a introdução
        contentAlignment = Alignment.Center
    ) {
        // Vinheta / sombras cinematográficas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                        radius = 1400f
                    )
                )
        )

        // Fase 1: quadrados do bunker de dados deslizando e acelerando (0% .. 74%)
        if (p < 0.86f) {
            BunkerSquares(p)
        }

        // Fase 2: explosão de luz (68% .. 88%)
        val flash = when {
            p < 0.68f -> 0f
            p < 0.80f -> (p - 0.68f) / 0.12f
            p < 0.90f -> 1f - ((p - 0.80f) / 0.10f)
            else -> 0f
        }
        if (flash > 0f) {
            Box(
                modifier = Modifier
                    .size((300 + flash * 2200).dp)
                    .alpha(flash * 0.95f)
                    .background(Color.White, CircleShape)
            )
        }

        // Fase 3: o nome vigIA aparece (a partir de 78%)
        if (p > 0.78f) {
            LogoReveal(((p - 0.78f) / 0.22f).coerceIn(0f, 1f))
        }

        // Legenda discreta
        Text(
            text = if (p < 0.78f) "carregando o bunker de dados…" else "",
            color = cores.textSoft.copy(alpha = 0.6f),
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 42.dp)
        )
    }
}

private val bunkerItens = listOf("🔌", "🐕", "🪑", "🚗", "🍌", "📱", "💡", "📚", "🐈")

@Composable
private fun BunkerSquares(p: Float) {
    val cores = LocalVigiaColors.current
    // Quanto mais perto do fim da fase, mais rápido e mais brancos
    val fase = (p / 0.74f).coerceIn(0f, 1f)
    val acelera = fase * fase * fase

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        bunkerItens.forEachIndexed { i, emoji ->
            val dir = if (i % 2 == 0) -1f else 1f
            val atraso = i * 0.04f
            val local = ((fase - atraso).coerceIn(0f, 1f - atraso) / (1f - atraso)).coerceIn(0f, 1f)
            val deslize = dir * local * local * local * (1600f + i * 160f)
            val some = 1f - ((local - 0.82f) / 0.18f).coerceIn(0f, 1f)
            val branco = lerp(Color(0xFF1B1B22), Color.White, (local * 1.35f).coerceIn(0f, 1f))
            val emojiAlpha = 1f - ((local - 0.45f) / 0.4f).coerceIn(0f, 1f)
            val tam = (64 + (i % 3) * 10).dp
            val yBase = ((i % 3) - 1) * 110f

            Box(
                modifier = Modifier
                    .offset { IntOffset(deslize.toInt(), yBase.toInt()) }
                    .size(tam)
                    .alpha(some)
                    .shadow(elevation = (8 + local * 24).dp, shape = RoundedCornerShape(16.dp))
                    .background(branco, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emoji,
                    fontSize = 26.sp,
                    modifier = Modifier.alpha(emojiAlpha)
                )
            }
        }

        // Linhas de velocidade
        if (acelera > 0.05f) {
            repeat(6) { i ->
                val dir = if (i % 2 == 0) -1f else 1f
                val comp = (60 + i * 40) * (0.5f + acelera)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (dir * (120 + acelera * 900 + i * 60)).toInt(),
                                (-160 + i * 64)
                            )
                        }
                        .size(width = comp.dp, height = 3.dp)
                        .alpha((acelera * 0.7f).coerceIn(0f, 0.8f))
                        .background(cores.orange.copy(alpha = 0.9f), RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
private fun LogoReveal(t: Float) {
    val escala = 0.6f + 0.4f * t
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .scale(escala)
            .alpha(t)
    ) {
        // Brilho atrás do nome
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(320.dp, 140.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                LaranjaVigia.copy(alpha = 0.38f * t),
                                Color.Transparent
                            )
                        )
                    )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "vig",
                    style = TextStyle(
                        color = LaranjaVigia,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(color = LaranjaVigia.copy(alpha = 0.8f), blurRadius = 40f)
                    )
                )
                Text(
                    text = "IA",
                    style = TextStyle(
                        color = LaranjaClaro,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(color = LaranjaClaro.copy(alpha = 0.8f), blurRadius = 40f)
                    )
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "seu assistente que enxerga o mundo",
            color = Color(0xFFB9B9C2),
            fontSize = 14.sp,
            modifier = Modifier.alpha(abs(t))
        )
    }
}
