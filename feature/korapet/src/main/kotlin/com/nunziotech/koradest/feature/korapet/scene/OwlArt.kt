package com.nunziotech.koradest.feature.korapet.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.nunziotech.koradest.feature.korapet.PetAction
import com.nunziotech.koradest.feature.korapet.PetMood
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val BaseRadius = 0.16f
private const val RadiusPerStage = 0.025f
private const val BodyHeightRatio = 1.15f
private const val BlinkStart = 0.92f
private const val BlinkMid = 0.96f
private const val BlinkHalfWidth = 0.04f

internal class OwlGeometry(val centerX: Float, val baseY: Float, val radius: Float, val lift: Float) {
    val ry: Float get() = radius * BodyHeightRatio
    val centerY: Float get() = baseY - ry - lift
}

internal fun DrawScope.petBaseY(): Float {
    val horizon = size.height * HorizonFraction
    return horizon + (size.height - horizon) * 0.68f
}

internal fun DrawScope.owlGeometry(frame: SceneFrame): OwlGeometry {
    val radius = size.minDimension * (BaseRadius + RadiusPerStage * frame.growth)
    val bobSpeed = if (frame.activity == PetAction.Train) 6f else 2f
    val bob = (sin(frame.phase * TwoPi * bobSpeed) * 0.5f + 0.5f) * radius * 0.05f
    val jump = when (frame.activity) {
        PetAction.Train -> abs(sin(frame.progress * TwoPi * 3f)) * radius * 0.18f
        PetAction.Clean -> abs(sin(frame.progress * TwoPi * 2f)) * radius * 0.06f
        else -> 0f
    }
    val happy = if (frame.mood == PetMood.Joyful) abs(sin(frame.phase * TwoPi * 3f)) * radius * 0.06f else 0f
    return OwlGeometry(size.width / 2f, petBaseY(), radius, bob + jump + happy)
}

internal fun DrawScope.drawOwl(frame: SceneFrame, owl: OwlGeometry, eating: Float) {
    val r = owl.radius
    val tired = frame.mood == PetMood.Needy
    val asleep = frame.activity == PetAction.Hotel
    val baseColor = if (tired) lerp(OwlBase, OwlTired, 0.6f) else OwlBase
    val lightColor = if (tired) lerp(OwlLight, OwlTired, 0.5f) else OwlLight
    drawShadow(owl)
    drawFeet(owl)
    val flap = when {
        frame.activity == PetAction.Train -> sin(frame.progress * TwoPi * 6f)
        frame.mood == PetMood.Joyful -> sin(frame.phase * TwoPi * 3f) * 0.6f
        else -> sin(frame.phase * TwoPi * 2f) * 0.12f
    }
    drawWing(owl, left = true, angle = -18f - flap * 22f, color = OwlDark)
    drawWing(owl, left = false, angle = 18f + flap * 22f, color = OwlDark)
    val squash = 1f - abs(frame.yaw) * 0.05f
    val bodyWidth = r * 2f * squash
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(lightColor, baseColor, OwlDark),
            center = Offset(owl.centerX - r * 0.35f - frame.yaw * r * 0.2f, owl.centerY - owl.ry * 0.5f),
            radius = r * 2.1f,
        ),
        topLeft = Offset(owl.centerX - bodyWidth / 2f, owl.centerY - owl.ry),
        size = Size(bodyWidth, owl.ry * 2f),
    )
    if (frame.growth >= 1) drawTufts(owl, frame, baseColor)
    drawBelly(owl, frame)
    drawFace(owl, frame, asleep)
    drawBeak(owl, frame, eating)
    if (frame.growth >= 3) drawCap(owl, frame)
    if (tired) drawSweat(owl, frame)
    if (frame.mood == PetMood.Joyful && !asleep) drawSparkles(owl, frame)
}

private fun DrawScope.drawShadow(owl: OwlGeometry) {
    val lift = (owl.lift / owl.radius).coerceIn(0f, 0.5f)
    val rx = owl.radius * (1.05f - lift * 0.4f)
    val ry = rx * 0.28f
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent),
            center = Offset(owl.centerX, owl.baseY),
            radius = rx,
        ),
        topLeft = Offset(owl.centerX - rx, owl.baseY - ry),
        size = Size(rx * 2f, ry * 2f),
    )
}

private fun DrawScope.drawFeet(owl: OwlGeometry) {
    val r = owl.radius
    listOf(-1f, 1f).forEach { side ->
        val x = owl.centerX + side * r * 0.38f
        listOf(-0.16f, 0f, 0.16f).forEach { toe ->
            drawOval(
                brush = Brush.verticalGradient(
                    listOf(BeakLight, BeakDark),
                    startY = owl.baseY - r * 0.14f,
                    endY = owl.baseY + r * 0.06f,
                ),
                topLeft = Offset(x + toe * r - r * 0.07f, owl.baseY - r * 0.12f),
                size = Size(r * 0.14f, r * 0.2f),
            )
        }
    }
}

private fun DrawScope.drawWing(owl: OwlGeometry, left: Boolean, angle: Float, color: Color) {
    val r = owl.radius
    val side = if (left) -1f else 1f
    val pivot = Offset(owl.centerX + side * r * 0.9f, owl.centerY - owl.ry * 0.1f)
    rotate(degrees = angle, pivot = pivot) {
        drawOval(
            brush = Brush.horizontalGradient(
                colors = if (left) listOf(Color.Black.copy(alpha = 0.3f), color) else listOf(color, Color.Black.copy(alpha = 0.3f)),
                startX = pivot.x - r * 0.3f,
                endX = pivot.x + r * 0.3f,
            ),
            topLeft = Offset(pivot.x - r * 0.28f, pivot.y - owl.ry * 0.1f),
            size = Size(r * 0.56f, owl.ry * 1.05f),
        )
    }
}

private fun DrawScope.drawTufts(owl: OwlGeometry, frame: SceneFrame, color: Color) {
    val r = owl.radius
    val sizeFactor = if (frame.growth == 1) 0.7f else 1f
    listOf(-1f, 1f).forEach { side ->
        val baseX = owl.centerX + side * r * 0.6f
        val baseY = owl.centerY - owl.ry * 0.86f
        val path = Path().apply {
            moveTo(baseX - side * r * 0.22f, baseY + r * 0.1f)
            lineTo(baseX + side * r * 0.12f * sizeFactor, baseY - r * 0.42f * sizeFactor)
            lineTo(baseX + side * r * 0.18f, baseY + r * 0.2f)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(OwlDark, color), startY = baseY - r * 0.4f, endY = baseY + r * 0.2f))
    }
}

private fun DrawScope.drawBelly(owl: OwlGeometry, frame: SceneFrame) {
    val r = owl.radius
    val shift = frame.yaw * r * 0.08f
    val width = r * 1.25f
    val height = owl.ry * 1.25f
    val left = owl.centerX - width / 2f + shift
    val top = owl.centerY + owl.ry * 0.05f
    drawOval(
        brush = Brush.radialGradient(
            listOf(BellyLight, BellyShade),
            center = Offset(owl.centerX + shift - r * 0.15f, top + height * 0.3f),
            radius = width * 0.8f,
        ),
        topLeft = Offset(left, top),
        size = Size(width, height),
    )
    for (row in 0..2) {
        val y = top + height * (0.22f + row * 0.22f)
        val count = 3 - row % 2
        for (i in 0 until count) {
            val x = owl.centerX + shift + (i - (count - 1) / 2f) * r * 0.36f
            drawArc(
                color = BellyShade.copy(alpha = 0.75f),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(x - r * 0.14f, y - r * 0.12f),
                size = Size(r * 0.28f, r * 0.24f),
                style = Stroke(width = r * 0.035f, cap = StrokeCap.Round),
            )
        }
    }
}

private fun DrawScope.drawFace(owl: OwlGeometry, frame: SceneFrame, asleep: Boolean) {
    val r = owl.radius
    val parallax = frame.yaw * r * 0.12f
    val eyeY = owl.centerY - owl.ry * 0.38f
    val ringRadius = r * 0.4f
    listOf(-1f, 1f).forEach { side ->
        val x = owl.centerX + side * r * 0.4f + parallax
        drawCircle(
            brush = Brush.radialGradient(
                listOf(OwlDark.copy(alpha = 0.55f), OwlDark.copy(alpha = 0f)),
                center = Offset(x, eyeY),
                radius = ringRadius * 1.25f,
            ),
            radius = ringRadius * 1.25f,
            center = Offset(x, eyeY),
        )
        if (asleep) {
            drawArc(
                color = OwlDark,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(x - r * 0.2f, eyeY - r * 0.12f),
                size = Size(r * 0.4f, r * 0.26f),
                style = Stroke(width = r * 0.06f, cap = StrokeCap.Round),
            )
        } else {
            drawEye(x, eyeY, r, frame, side)
        }
    }
}

private fun DrawScope.drawEye(x: Float, y: Float, r: Float, frame: SceneFrame, side: Float) {
    val k = (frame.phase * 2f) % 1f
    val blink = if (k > BlinkStart) max(0f, 1f - abs((k - BlinkMid) / BlinkHalfWidth)) else 0f
    val open = 1f - blink * 0.92f
    val eyeRadius = r * 0.27f
    val tired = frame.mood == PetMood.Needy
    val heightFactor = open * if (tired) 0.72f else 1f
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color.White, Color(0xFFE3EEF0)),
            center = Offset(x - eyeRadius * 0.2f, y - eyeRadius * 0.3f),
            radius = eyeRadius * 1.3f,
        ),
        topLeft = Offset(x - eyeRadius, y - eyeRadius * heightFactor),
        size = Size(eyeRadius * 2f, eyeRadius * 2f * heightFactor),
    )
    val lookX = frame.yaw * eyeRadius * 0.35f + sin(frame.phase * TwoPi) * eyeRadius * 0.08f
    val pupil = eyeRadius * 0.52f
    val pupilCenter = Offset(x + lookX, y + if (tired) eyeRadius * 0.12f else 0f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFF4A3520), Color(0xFF120A05)),
            center = pupilCenter,
            radius = pupil,
        ),
        topLeft = Offset(pupilCenter.x - pupil, pupilCenter.y - pupil * heightFactor),
        size = Size(pupil * 2f, pupil * 2f * heightFactor),
    )
    if (blink < 0.5f) {
        drawCircle(
            color = Color.White,
            radius = pupil * 0.3f,
            center = Offset(pupilCenter.x - pupil * 0.35f, pupilCenter.y - pupil * 0.4f * heightFactor),
        )
    }
    if (tired) {
        drawLine(
            color = OwlDark,
            start = Offset(x - side * eyeRadius * 1.1f, y - eyeRadius * 1.15f),
            end = Offset(x + side * eyeRadius * 0.9f, y - eyeRadius * 1.5f),
            strokeWidth = r * 0.05f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawBeak(owl: OwlGeometry, frame: SceneFrame, eating: Float) {
    val r = owl.radius
    val x = owl.centerX + frame.yaw * r * 0.16f
    val y = owl.centerY - owl.ry * 0.12f
    val upper = Path().apply {
        moveTo(x - r * 0.14f, y)
        lineTo(x + r * 0.14f, y)
        lineTo(x, y + r * 0.26f)
        close()
    }
    drawPath(upper, Brush.verticalGradient(listOf(BeakLight, BeakDark), startY = y, endY = y + r * 0.26f))
    if (eating > 0f) {
        val open = eating * r * 0.12f
        val lower = Path().apply {
            moveTo(x - r * 0.1f, y + r * 0.2f + open)
            lineTo(x + r * 0.1f, y + r * 0.2f + open)
            lineTo(x, y + r * 0.34f + open)
            close()
        }
        drawPath(lower, BeakDark)
    }
}

private fun DrawScope.drawCap(owl: OwlGeometry, frame: SceneFrame) {
    val r = owl.radius
    val topY = owl.centerY - owl.ry * 0.98f
    val x = owl.centerX + frame.yaw * r * 0.06f
    val board = Path().apply {
        moveTo(x - r * 0.62f, topY)
        lineTo(x, topY - r * 0.26f)
        lineTo(x + r * 0.62f, topY)
        lineTo(x, topY + r * 0.2f)
        close()
    }
    drawPath(board, Brush.linearGradient(listOf(Color(0xFF39445E), Color(0xFF151B2B)), Offset(x - r * 0.6f, topY), Offset(x + r * 0.6f, topY)))
    drawLine(Gold, Offset(x + r * 0.5f, topY + r * 0.02f), Offset(x + r * 0.55f, topY + r * 0.34f), strokeWidth = r * 0.04f, cap = StrokeCap.Round)
    drawCircle(Gold, r * 0.05f, Offset(x + r * 0.55f, topY + r * 0.36f))
}

private fun DrawScope.drawSweat(owl: OwlGeometry, frame: SceneFrame) {
    val r = owl.radius
    val t = (frame.phase * 2f) % 1f
    val x = owl.centerX + r * 0.85f
    val y = owl.centerY - owl.ry * 0.7f + t * r * 0.5f
    val drop = Path().apply {
        moveTo(x, y - r * 0.12f)
        lineTo(x - r * 0.07f, y + r * 0.02f)
        lineTo(x + r * 0.07f, y + r * 0.02f)
        close()
    }
    drawPath(drop, Color(0xFF7CC8FF).copy(alpha = 1f - t * 0.6f))
    drawCircle(Color(0xFF7CC8FF).copy(alpha = 1f - t * 0.6f), r * 0.07f, Offset(x, y + r * 0.02f))
}

private fun DrawScope.drawSparkles(owl: OwlGeometry, frame: SceneFrame) {
    val r = owl.radius
    for (i in 0 until 4) {
        val angle = (frame.phase * 2f + i / 4f) * TwoPi
        val x = owl.centerX + cos(angle) * r * 1.35f
        val y = owl.centerY - owl.ry * 0.2f + sin(angle) * owl.ry * 0.9f
        val pulse = 0.6f + 0.4f * sin((frame.phase * 3f + i * 0.25f) * TwoPi)
        drawStar(Offset(x, y), r * 0.12f * pulse, Gold)
    }
}

internal fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.25f, center.y - radius * 0.25f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.25f, center.y + radius * 0.25f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.25f, center.y + radius * 0.25f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.25f, center.y - radius * 0.25f)
        close()
    }
    drawPath(path, color)
}
