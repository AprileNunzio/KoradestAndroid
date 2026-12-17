package com.nunziotech.koradest.feature.korapet.scene

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val Kibble = listOf(Color(0xFFFF9F43), Color(0xFFE5533D), Color(0xFFF7C948), Color(0xFF8BC34A))
private const val KibbleCount = 8
private const val BubbleCount = 16

internal fun DrawScope.drawFeedProps(owl: OwlGeometry, progress: Float) {
    val r = owl.radius
    val bowlX = owl.centerX + r * 1.5f
    val bowlY = owl.baseY + r * 0.1f
    drawOval(
        color = Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(bowlX - r * 0.62f, bowlY - r * 0.06f),
        size = Size(r * 1.24f, r * 0.34f),
    )
    drawOval(
        brush = Brush.verticalGradient(listOf(Color(0xFFF2F2F7), Color(0xFF9AA3B5)), startY = bowlY - r * 0.3f, endY = bowlY + r * 0.2f),
        topLeft = Offset(bowlX - r * 0.55f, bowlY - r * 0.3f),
        size = Size(r * 1.1f, r * 0.5f),
    )
    drawOval(
        color = Color(0xFF6B4527),
        topLeft = Offset(bowlX - r * 0.46f, bowlY - r * 0.27f),
        size = Size(r * 0.92f, r * 0.26f),
    )
    for (i in 0 until KibbleCount) {
        val start = i * 0.07f
        val local = ((progress - start) / 0.4f).coerceIn(0f, 1f)
        if (local <= 0f || local >= 1f) continue
        val fromX = bowlX + (i % 3 - 1) * r * 0.15f
        val fromY = bowlY - r * 0.3f
        val toX = owl.centerX
        val toY = owl.centerY - owl.ry * 0.05f
        val arc = sin(local * 3.1415927f) * r * 0.9f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.85f), Kibble[i % Kibble.size]),
                center = Offset(fromX + (toX - fromX) * local - r * 0.02f, fromY + (toY - fromY) * local - arc - r * 0.02f),
                radius = r * 0.09f,
            ),
            radius = r * 0.08f,
            center = Offset(fromX + (toX - fromX) * local, fromY + (toY - fromY) * local - arc),
        )
    }
    for (i in 0..2) {
        drawCircle(Kibble[i], r * 0.07f, Offset(bowlX + (i - 1) * r * 0.22f, bowlY - r * 0.2f))
    }
}

internal fun DrawScope.drawHotelProps(owl: OwlGeometry, progress: Float, measurer: TextMeasurer) {
    val r = owl.radius
    val fade = (sin(progress * 3.1415927f) * 1.4f).coerceIn(0f, 1f)
    drawRect(color = Color(0xFF050A1C).copy(alpha = 0.45f * fade), size = size)
    val bedX = owl.centerX - r * 2.1f
    val bedY = owl.baseY - r * 0.1f
    drawRoundRect(
        color = Color(0xFF6B4527),
        topLeft = Offset(bedX - r * 0.8f, bedY - r * 0.35f),
        size = Size(r * 1.6f, r * 0.6f),
        cornerRadius = CornerRadius(r * 0.1f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFF4DA), Color(0xFFD9C79C)), startY = bedY - r * 0.55f, endY = bedY),
        topLeft = Offset(bedX - r * 0.75f, bedY - r * 0.55f),
        size = Size(r * 1.5f, r * 0.45f),
        cornerRadius = CornerRadius(r * 0.14f),
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF3F6FD1), Color(0xFF7FA6F0)), startX = bedX - r * 0.2f, endX = bedX + r * 0.75f),
        topLeft = Offset(bedX - r * 0.2f, bedY - r * 0.5f),
        size = Size(r * 0.95f, r * 0.42f),
        cornerRadius = CornerRadius(r * 0.1f),
    )
    for (i in 0..2) {
        val t = ((progress * 3f + i * 0.33f) % 1f)
        val x = owl.centerX + r * 0.7f + t * r * 0.7f
        val y = owl.centerY - owl.ry * 1.0f - t * r * 0.9f
        drawText(
            textMeasurer = measurer,
            text = "Z",
            topLeft = Offset(x, y),
            style = TextStyle(
                color = Color.White.copy(alpha = (1f - t) * fade),
                fontSize = (r * (0.18f + 0.1f * i)).toSp(),
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

internal fun DrawScope.drawTrainProps(owl: OwlGeometry, progress: Float) {
    val r = owl.radius
    val lift = (sin(progress * TwoPi * 3f) * 0.5f + 0.5f) * r * 0.5f
    val y = owl.centerY - owl.ry * 1.35f - lift
    val barHalf = r * 0.95f
    drawLine(
        brush = Brush.verticalGradient(listOf(Color(0xFFDDE3EE), Color(0xFF5E6A82)), startY = y - r * 0.03f, endY = y + r * 0.03f),
        start = Offset(owl.centerX - barHalf, y),
        end = Offset(owl.centerX + barHalf, y),
        strokeWidth = r * 0.07f,
        cap = StrokeCap.Round,
    )
    listOf(-1f, 1f).forEach { side ->
        listOf(0f, 0.18f).forEach { inset ->
            val x = owl.centerX + side * (barHalf - inset * r)
            val plate = r * (0.3f - inset * 0.4f)
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF8A94AA), Color(0xFF232A3A)),
                    center = Offset(x - plate * 0.1f, y - plate * 0.2f),
                    radius = plate * 1.6f,
                ),
                topLeft = Offset(x - plate * 0.45f, y - plate),
                size = Size(plate * 0.9f, plate * 2f),
            )
        }
    }
    for (i in 0..3) {
        val t = (progress * 4f + i * 0.25f) % 1f
        val side = if (i % 2 == 0) -1f else 1f
        val x = owl.centerX + side * r * (0.9f + t * 0.7f)
        val dropY = owl.centerY - owl.ry * 0.9f + t * r * 0.9f - sin(t * 3.1415927f) * r * 0.3f
        drawCircle(Color(0xFF7CC8FF).copy(alpha = 1f - t), r * 0.06f, Offset(x, dropY))
    }
}

internal fun DrawScope.drawCleanProps(owl: OwlGeometry, progress: Float) {
    val r = owl.radius
    drawFoam(owl)
    for (i in 0 until BubbleCount) {
        val seed = i / BubbleCount.toFloat()
        val t = (progress * 1.6f + seed) % 1f
        val x = owl.centerX + cos(seed * TwoPi * 3f) * r * (0.7f + 0.9f * abs(sin(seed * 7f))) + sin(t * TwoPi * 2f) * r * 0.08f
        val y = owl.baseY - t * owl.ry * 2.3f
        val bubble = r * (0.07f + 0.08f * ((i * 37) % 10) / 10f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.9f), Color(0xFFBFE9FF).copy(alpha = 0.35f)),
                center = Offset(x - bubble * 0.3f, y - bubble * 0.3f),
                radius = bubble * 1.4f,
            ),
            radius = bubble,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawFoam(owl: OwlGeometry) {
    val r = owl.radius
    val topY = owl.centerY - owl.ry * 0.95f
    listOf(-0.35f to 0f, 0f to -0.12f, 0.35f to 0f, -0.18f to -0.08f, 0.18f to -0.08f).forEach { (dx, dy) ->
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, Color(0xFFD8EEF9)),
                center = Offset(owl.centerX + dx * r - r * 0.03f, topY + dy * r - r * 0.03f),
                radius = r * 0.24f,
            ),
            radius = r * 0.2f,
            center = Offset(owl.centerX + dx * r, topY + dy * r),
        )
    }
}
