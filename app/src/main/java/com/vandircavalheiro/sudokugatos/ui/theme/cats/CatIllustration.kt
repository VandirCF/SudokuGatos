package com.vandircavalheiro.sudokugatos.ui.theme.cats

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin

private val Ink = Color(0xFF3B2A20)
private val NoseColor = Color(0xFFE58FA0)

/**
 * Gato desenhado em Compose; placeholder de boa qualidade até a arte final. Com [animated], os temas
 * épicos e o Pretinho ganham brilho pulsante nos olhos e faíscas (Bengal dourado, Nala com
 * olhos verde-oliva, Pretinho com olhos âmbar); os demais ficam estáticos.
 */
@Composable
fun CatIllustration(look: CatLook, modifier: Modifier = Modifier, animated: Boolean = false) {
    val special = animated && (look.pattern == CatPattern.ROSETTES || look.pattern == CatPattern.GLOW ||
            look.pattern == CatPattern.TABBY_CAP)
    val phase = if (special) {
        val transition = rememberInfiniteTransition(label = "cat_phase")
        transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
            label = "cat_phase_value"
        ).value
    } else 0f
    Canvas(modifier = modifier.aspectRatio(1.2f)) {
        val k = size.width / 120f
        drawCat(look, k, if (special) phase else -1f)
    }
}

/** Faísca de quatro pontas usada nos efeitos dos temas especiais. */
internal fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

/** [phase] em 0..1 liga os efeitos animados; valor negativo = sem animação. */
private fun DrawScope.drawCat(look: CatLook, k: Float, phase: Float = -1f) {
    fun o(x: Float, y: Float) = Offset(x * k, y * k)
    val cx = 60f
    val cy = 62f
    val s = 1.9f

    fun tri(a: Offset, b: Offset, c: Offset) = Path().apply {
        moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
    }

    fun oval(x: Float, y: Float, rx: Float, ry: Float, color: Color) =
        drawOval(color, o(x - rx, y - ry), Size(2 * rx * k, 2 * ry * k))

    // contorno por baixo das formas: só a borda externa aparece e gatos claros ficam legíveis
    val outline = look.furShade.copy(alpha = 0.6f)
    for (sx in listOf(-1f, 1f)) {
        drawPath(
            tri(o(cx + sx * 22 * s, cy - 6 * s), o(cx + sx * 20 * s, cy - 32 * s), o(cx + sx * 5 * s, cy - 17 * s)),
            outline, style = Stroke(2.4f * k)
        )
    }
    drawOval(outline, o(cx - 24 * s, cy - 20 * s), Size(48 * s * k, 40 * s * k), style = Stroke(2.4f * k))

    // orelhas
    for (sx in listOf(-1f, 1f)) {
        val earColor = if (look.pattern == CatPattern.POINTS || look.pattern == CatPattern.TABBY_CAP) look.patternColor else look.fur
        drawPath(
            tri(o(cx + sx * 22 * s, cy - 6 * s), o(cx + sx * 20 * s, cy - 32 * s), o(cx + sx * 5 * s, cy - 17 * s)),
            earColor
        )
        drawPath(
            tri(o(cx + sx * 19 * s, cy - 10 * s), o(cx + sx * 18 * s, cy - 25 * s), o(cx + sx * 9 * s, cy - 16 * s)),
            look.innerEar
        )
    }
    // cabeça
    oval(cx, cy, 24 * s, 20 * s, look.fur)
    // padrões
    when (look.pattern) {
        CatPattern.STRIPES -> {
            for (dx in listOf(-5f, 0f, 5f)) {
                drawLine(look.furShade, o(cx + dx * s, cy - 19 * s), o(cx + dx * s, cy - 11 * s), 1.6f * s * k, StrokeCap.Round)
            }
            for (sx in listOf(-1f, 1f)) {
                drawLine(look.furShade, o(cx + sx * 23 * s, cy + 1 * s), o(cx + sx * 17 * s, cy + 2 * s), 1.4f * s * k, StrokeCap.Round)
                drawLine(look.furShade, o(cx + sx * 22 * s, cy + 6 * s), o(cx + sx * 16 * s, cy + 6 * s), 1.4f * s * k, StrokeCap.Round)
            }
        }
        CatPattern.POINTS -> oval(cx, cy + 5 * s, 13 * s, 11 * s, look.patternColor.copy(alpha = 0.85f))
        CatPattern.TUXEDO -> {
            oval(cx, cy + 7 * s, 11 * s, 9 * s, look.patternColor)
            drawLine(look.patternColor, o(cx, cy - 19 * s), o(cx, cy - 3 * s), 5f * s * k, StrokeCap.Round)
        }
        CatPattern.CALICO -> {
            oval(cx - 12 * s, cy - 8 * s, 10 * s, 9 * s, look.patternColor)
            oval(cx + 13 * s, cy - 6 * s, 9 * s, 8 * s, Ink)
            oval(cx, cy + 9 * s, 12 * s, 7 * s, look.fur)
        }
        CatPattern.TABBY_CAP -> {
            // Nala: boné de tigrada marrom-acinzentado, manchas ao lado dos olhos, triângulo e focinho brancos
            oval(cx, cy - 9 * s, 21 * s, 11.5f * s, look.patternColor)
            for (sx in listOf(-1f, 1f)) {
                oval(cx + sx * 18 * s, cy + 0.5f * s, 5.5f * s, 6f * s, look.patternColor)
                for (dx in listOf(9f, 14f)) {
                    drawLine(Ink.copy(alpha = 0.5f), o(cx + sx * dx * s, cy - 19 * s), o(cx + sx * (dx - 1f) * s, cy - 12 * s), 1.5f * s * k, StrokeCap.Round)
                }
            }
            drawPath(tri(o(cx, cy - 11 * s), o(cx - 7 * s, cy + 3 * s), o(cx + 7 * s, cy + 3 * s)), look.fur)
            oval(cx, cy + 8 * s, 12f * s, 9f * s, look.fur)
        }
        CatPattern.ROSETTES -> {
            val spots = listOf(-14f to -6f, 14f to -6f, -9f to 8f, 9f to 8f, -4f to -13f, 4f to -13f)
            for ((dx, dy) in spots) {
                drawCircle(look.patternColor, 2.6f * s * k, o(cx + dx * s, cy + dy * s), style = Stroke(1.1f * s * k))
            }
        }
        else -> Unit
    }

    // olhos
    for (sx in listOf(-1f, 1f)) {
        val ex = cx + sx * 10 * s
        val ey = cy - 1 * s
        if (look.pattern == CatPattern.GLOW || look.pattern == CatPattern.TABBY_CAP) {
            val pulse = if (phase >= 0f) 1f + 0.35f * sin(phase * 2f * PI.toFloat()) else 1f
            drawCircle(
                Brush.radialGradient(
                    listOf(look.eyes.copy(alpha = if (phase >= 0f) 0.5f + 0.3f * pulse else 0.55f), Color.Transparent),
                    center = o(ex, ey), radius = 9 * s * k * pulse
                ),
                radius = 9 * s * k * pulse, center = o(ex, ey)
            )
        }
        oval(ex, ey, 4.2f * s, 4.8f * s, look.eyes)
        oval(ex, ey, 1.5f * s, 3.8f * s, Ink)
        oval(ex - 1.1f * s, ey - 1.6f * s, 0.9f * s, 0.9f * s, Color.White)
    }

    // nariz, boca, bigodes
    drawPath(tri(o(cx - 3 * s, cy + 6 * s), o(cx + 3 * s, cy + 6 * s), o(cx, cy + 9.5f * s)), NoseColor)
    val mouth = Path().apply {
        moveTo(cx * k, (cy + 9.5f * s) * k); lineTo(cx * k, (cy + 11.5f * s) * k)
        moveTo((cx - 4 * s) * k, (cy + 13 * s) * k)
        quadraticTo((cx - 1.5f * s) * k, (cy + 13.5f * s) * k, cx * k, (cy + 11.5f * s) * k)
        quadraticTo((cx + 1.5f * s) * k, (cy + 13.5f * s) * k, (cx + 4 * s) * k, (cy + 13 * s) * k)
    }
    drawPath(mouth, Ink, style = Stroke(0.9f * s * k, cap = StrokeCap.Round))
    for (sx in listOf(-1f, 1f)) {
        for (dy in listOf(-1.5f, 1.5f)) {
            drawLine(
                Color.White.copy(alpha = 0.75f),
                o(cx + sx * 13 * s, cy + (5 + dy) * s), o(cx + sx * 23 * s, cy + (4 + dy * 2.6f) * s),
                0.8f * s * k, StrokeCap.Round
            )
        }
    }

    if (phase >= 0f) {
        // faíscas que piscam ao redor do gato; o Bengal ainda ganha um brilho que cruza o rosto
        if (look.pattern == CatPattern.ROSETTES) {
            val sweep = (phase * 1.6f) - 0.3f
            val x = (cx - 24 * s + 48 * s * sweep) * k
            drawLine(
                Color.White.copy(alpha = 0.28f), Offset(x, (cy - 20 * s) * k), Offset(x - 14 * s * k, (cy + 20 * s) * k),
                7f * s * k, StrokeCap.Round
            )
        }
        val spots = listOf(-34f to -30f, 36f to -22f, -38f to 14f, 34f to 20f, 0f to -42f)
        spots.forEachIndexed { i, (dx, dy) ->
            val t = (phase + i * 0.2f) % 1f
            val strength = sin(t * PI.toFloat()).coerceIn(0f, 1f)
            drawSparkle(o(cx + dx * s * 0.62f, cy + dy * s * 0.62f), (2f + 4.5f * strength) * s * k * 0.7f,
                look.eyes.copy(alpha = 0.15f + 0.85f * strength))
        }
    }
}
