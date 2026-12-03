package com.nunziotech.koradest.boot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val FullTurn = 360f
private const val Sparks = 26

internal val BootDeep = Color(0xFF00100D)
internal val BootNight = Color(0xFF00382F)
internal val BootAbyss = Color(0xFF061A33)
internal val BootMint = Color(0xFF5CF2C9)
internal val BootSky = Color(0xFF58A6FF)
internal val BootSoft = Color(0xFFD9FFF4)

internal fun bootStage(progress: Float, from: Float, to: Float): Float =
    ((progress - from) / (to - from)).coerceIn(0f, 1f)

internal fun DrawScope.drawBootSparks(progress: Float, turn: Float) {
    val appear = bootStage(progress, 0f, 0.4f)
    repeat(Sparks) { index ->
        val seed = index * 137.508f
        val x = (index * 0.754877f % 1f) * size.width
        val drift = (turn / FullTurn + index / Sparks.toFloat()) % 1f
        val y = ((index * 0.569840f % 1f + 1f - drift * 0.35f) % 1f) * size.height
        val pulse = 0.35f + 0.65f * ((sin((turn * 4f + seed) * PI.toFloat() / 180f) + 1f) / 2f)
        drawCircle(
            color = (if (index % 3 == 0) BootSky else BootMint).copy(alpha = 0.5f * pulse * appear),
            radius = (1.5f + index % 4) * density,
            center = Offset(x, y),
        )
    }
}

internal fun DrawScope.drawBootKernel(progress: Float, turn: Float) {
    val centre = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f
    val core = bootStage(progress, 0f, 0.22f)
    drawCircle(
        Brush.radialGradient(listOf(BootMint.copy(alpha = 0.45f * core), Color.Transparent), centre, radius),
        radius,
        centre,
    )
    listOf(
        Triple(0.96f, 1f, BootMint),
        Triple(0.8f, -1.6f, BootSky),
        Triple(0.64f, 2.4f, BootMint),
    ).forEachIndexed { index, (scale, speed, color) ->
        val reveal = bootStage(progress, 0.04f * index, 0.34f + 0.04f * index)
        val ringRadius = radius * scale
        rotate(turn * speed + index * 70f, centre) {
            val corner = Offset(centre.x - ringRadius, centre.y - ringRadius)
            val box = Size(ringRadius * 2f, ringRadius * 2f)
            val stroke = Stroke((3 - index).coerceAtLeast(1) * density, cap = StrokeCap.Round)
            drawArc(color.copy(alpha = 0.85f), 0f, 110f * reveal, false, corner, box, style = stroke)
            drawArc(color.copy(alpha = 0.45f), 180f, 70f * reveal, false, corner, box, style = stroke)
            drawCircle(color, 4f * density * reveal, Offset(centre.x + ringRadius, centre.y))
        }
    }
    val hexagon = Path().apply {
        repeat(6) { index ->
            val angle = PI.toFloat() / 3f * index - PI.toFloat() / 2f
            val point = Offset(
                centre.x + cos(angle) * radius * 0.46f * core,
                centre.y + sin(angle) * radius * 0.46f * core,
            )
            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        }
        close()
    }
    drawPath(hexagon, Brush.linearGradient(listOf(Color(0xFF00796B), Color(0xFF1456A8))))
    drawPath(hexagon, BootMint.copy(alpha = core), style = Stroke(2f * density, join = StrokeJoin.Round))
    val letter = bootStage(progress, 0.16f, 0.36f)
    val unit = radius * 0.0092f
    fun at(x: Float, y: Float) = Offset(centre.x + (x - 55f) * unit * letter, centre.y + (y - 54f) * unit * letter)
    val glyph = Path().apply {
        val points = listOf(
            38f to 30f, 46f to 30f, 46f to 49f, 62f to 30f, 72.5f to 30f, 55.5f to 50f, 73.5f to 78f, 63f to 78f,
            49.5f to 57.5f, 46f to 61.5f, 46f to 78f, 38f to 78f,
        )
        points.forEachIndexed { index, (x, y) ->
            val point = at(x, y)
            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        }
        close()
    }
    drawPath(glyph, Color.White.copy(alpha = letter))
}
