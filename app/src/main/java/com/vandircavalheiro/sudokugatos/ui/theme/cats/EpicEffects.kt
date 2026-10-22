package com.vandircavalheiro.sudokugatos.ui.theme.cats

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Temas com efeitos exclusivos de vitória e animações: os épicos do Premium e o Pretinho. */
fun ThemeDefinition.hasSpecialEffects(): Boolean =
    unlock == ThemeUnlock.PREMIUM || unlock == ThemeUnlock.COLLECTION

/** Chuva de faíscas genérica (cerimônias de figurinha brilhante). */
@Composable
fun SparkleRain(colors: List<Color>, modifier: Modifier = Modifier, count: Int = 26) {
    val transition = rememberInfiniteTransition(label = "sparkle_rain")
    val phase = transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "sparkle_phase"
    ).value
    Canvas(modifier = modifier) {
        for (i in 0 until count) {
            val column = (i * 37 % count) / count.toFloat()
            val speed = 0.6f + (i % 5) * 0.12f
            val t = (phase * speed + i / count.toFloat()) % 1f
            val x = size.width * (0.04f + 0.92f * column) + 14f * sin((t * 2f + i) * PI.toFloat())
            val y = size.height * t
            val strength = sin(t * PI.toFloat()).coerceIn(0f, 1f)
            drawSparkle(Offset(x, y), (6f + (i % 4) * 3f) * strength, colors[i % colors.size].copy(alpha = 0.25f + 0.6f * strength))
        }
    }
}

/**
 * Efeito de vitória exclusivo: chuva de faíscas na cor do tema (dourado no Bengal, prata-azulado no
 * Azul Russo, âmbar no Pretinho). Apenas decorativo e sem interação.
 */
@Composable
fun ThemeVictoryEffect(theme: ThemeDefinition, modifier: Modifier = Modifier) {
    if (!theme.hasSpecialEffects()) return
    val transition = rememberInfiniteTransition(label = "victory_effect")
    val phase = transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "victory_phase"
    ).value
    val colors = listOf(theme.cat.eyes, theme.cat.innerEar, theme.cat.furShade.copy(alpha = 1f), Color.White)
    Canvas(modifier = modifier) {
        val count = 26
        for (i in 0 until count) {
            val column = (i * 37 % count) / count.toFloat()
            val speed = 0.6f + (i % 5) * 0.12f
            val t = (phase * speed + i / count.toFloat()) % 1f
            val x = size.width * (0.04f + 0.92f * column) + 14f * sin((t * 2f + i) * PI.toFloat())
            val y = size.height * t
            val strength = sin(t * PI.toFloat()).coerceIn(0f, 1f)
            val radius = (6f + (i % 4) * 3f) * strength
            drawSparkle(Offset(x, y), radius, colors[i % colors.size].copy(alpha = 0.25f + 0.6f * strength))
        }
    }
}

/**
 * Olhos do Pretinho espiando por cima da moldura do tabuleiro: dois pontos âmbar que brilham e
 * piscam de vez em quando.
 */
@Composable
fun PeekingEyes(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "peeking_eyes")
    val phase = transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "peeking_phase"
    ).value
    val glow = 0.55f + 0.45f * sin(phase * 2f * PI.toFloat())
    // pisca perto do fim do ciclo
    val blink = if (phase > 0.93f) 0.15f else 1f
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Eye(color, glow, blink)
        Spacer(Modifier.width(10.dp))
        Eye(color, glow, blink)
    }
}

@Composable
private fun Eye(color: Color, glow: Float, openness: Float) {
    Canvas(Modifier.size(width = 22.dp, height = 18.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.5f * glow), Color.Transparent), center, size.width / 2f),
            radius = size.width / 2f, center = center
        )
        val w = size.width * 0.42f
        val h = size.height * 0.62f * openness
        drawOval(color, Offset(center.x - w / 2f, center.y - h / 2f), Size(w, h))
        drawOval(Color(0xFF111111), Offset(center.x - w * 0.12f, center.y - h / 2f), Size(w * 0.24f, h))
    }
}
