package com.nunziotech.koradest.feature.korapet.scene

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.nunziotech.koradest.feature.korapet.PetAction
import kotlin.math.pow
import kotlin.math.sin

internal const val HorizonFraction = 0.5f
private const val PlankCount = 7
private const val SeamCount = 7
private const val VanishRise = 0.42f

internal fun DrawScope.drawRoom(palette: ScenePalette, frame: SceneFrame) {
    val horizon = size.height * HorizonFraction
    drawRect(
        brush = Brush.verticalGradient(listOf(palette.wallTop, palette.wallBottom), startY = 0f, endY = horizon),
        size = Size(size.width, horizon),
    )
    drawWindow(palette, frame, horizon)
    drawFrameOnWall(palette, horizon)
    drawFloor(palette, horizon)
    drawLightBeam(frame, horizon)
    drawRect(
        color = palette.baseboard,
        topLeft = Offset(0f, horizon - size.height * 0.03f),
        size = Size(size.width, size.height * 0.03f),
    )
    drawRug(palette, horizon)
}

private fun DrawScope.drawFloor(palette: ScenePalette, horizon: Float) {
    val h = size.height
    val w = size.width
    drawRect(
        brush = Brush.verticalGradient(listOf(palette.floorFar, palette.floorNear), startY = horizon, endY = h),
        topLeft = Offset(0f, horizon),
        size = Size(w, h - horizon),
    )
    val vanishY = horizon - h * VanishRise
    val centerX = w / 2f
    for (i in -PlankCount..PlankCount) {
        val bottomX = centerX + i * w / PlankCount.toFloat()
        val t = (horizon - vanishY) / (h - vanishY)
        val topX = centerX + (bottomX - centerX) * t
        drawLine(
            color = palette.seam.copy(alpha = 0.22f),
            start = Offset(topX, horizon),
            end = Offset(bottomX, h),
            strokeWidth = size.minDimension * 0.004f,
        )
    }
    for (k in 1..SeamCount) {
        val y = horizon + (h - horizon) * (k / SeamCount.toFloat()).pow(1.8f)
        drawLine(
            color = palette.seam.copy(alpha = 0.12f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = size.minDimension * 0.003f,
        )
    }
}

private fun DrawScope.drawWindow(palette: ScenePalette, frame: SceneFrame, horizon: Float) {
    val w = size.width
    val windowW = w * 0.26f
    val windowH = horizon * 0.62f
    val left = w * 0.08f
    val top = horizon * 0.14f
    val corner = CornerRadius(windowW * 0.08f)
    drawRoundRect(
        color = palette.frame,
        topLeft = Offset(left - windowW * 0.05f, top - windowW * 0.05f),
        size = Size(windowW * 1.1f, windowH + windowW * 0.1f),
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(palette.skyTop, palette.skyBottom), startY = top, endY = top + windowH),
        topLeft = Offset(left, top),
        size = Size(windowW, windowH),
        cornerRadius = corner,
    )
    if (frame.dark || frame.activity == PetAction.Hotel) {
        drawCircle(
            color = Color(0xFFFFF3C4),
            radius = windowW * 0.16f,
            center = Offset(left + windowW * 0.68f, top + windowH * 0.3f),
        )
        drawCircle(
            color = palette.skyTop,
            radius = windowW * 0.13f,
            center = Offset(left + windowW * 0.74f, top + windowH * 0.27f),
        )
    } else {
        val drift = sin(frame.phase * TwoPi) * windowW * 0.04f
        drawOval(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(left + windowW * 0.12f + drift, top + windowH * 0.2f),
            size = Size(windowW * 0.44f, windowH * 0.14f),
        )
    }
    drawLine(
        color = palette.frame,
        start = Offset(left + windowW / 2f, top),
        end = Offset(left + windowW / 2f, top + windowH),
        strokeWidth = windowW * 0.04f,
    )
    drawLine(
        color = palette.frame,
        start = Offset(left, top + windowH / 2f),
        end = Offset(left + windowW, top + windowH / 2f),
        strokeWidth = windowW * 0.04f,
    )
}

private fun DrawScope.drawFrameOnWall(palette: ScenePalette, horizon: Float) {
    val w = size.width
    val boxW = w * 0.2f
    val boxH = horizon * 0.46f
    val left = w * 0.7f
    val top = horizon * 0.2f
    drawRoundRect(
        color = palette.frame,
        topLeft = Offset(left, top),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(boxW * 0.06f),
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFFFFD08A), Color(0xFFF08A5D)),
            start = Offset(left, top),
            end = Offset(left + boxW, top + boxH),
        ),
        topLeft = Offset(left + boxW * 0.08f, top + boxW * 0.08f),
        size = Size(boxW * 0.84f, boxH - boxW * 0.16f),
        cornerRadius = CornerRadius(boxW * 0.04f),
    )
    drawCircle(
        color = Color(0xFFFFF1C9),
        radius = boxW * 0.16f,
        center = Offset(left + boxW * 0.5f, top + boxH * 0.38f),
    )
}

private fun DrawScope.drawLightBeam(frame: SceneFrame, horizon: Float) {
    val w = size.width
    val h = size.height
    val shift = sin(frame.phase * TwoPi) * w * 0.01f
    val path = Path().apply {
        moveTo(w * 0.08f + shift, horizon)
        lineTo(w * 0.34f + shift, horizon)
        lineTo(w * 0.72f + shift, h)
        lineTo(w * 0.2f + shift, h)
        close()
    }
    val alpha = if (frame.dark) 0.05f else 0.16f
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = alpha), Color.Transparent),
            startY = horizon,
            endY = h,
        ),
    )
}

private fun DrawScope.drawRug(palette: ScenePalette, horizon: Float) {
    val w = size.width
    val h = size.height
    val centerY = horizon + (h - horizon) * 0.62f
    val rx = w * 0.4f
    val ry = (h - horizon) * 0.3f
    drawOval(
        color = Color.Black.copy(alpha = 0.18f),
        topLeft = Offset(w / 2f - rx, centerY - ry + ry * 0.08f),
        size = Size(rx * 2f, ry * 2f),
    )
    drawOval(
        brush = Brush.radialGradient(
            listOf(palette.rug.copy(alpha = 0.95f), palette.rug.copy(alpha = 0.75f)),
            center = Offset(w / 2f, centerY),
            radius = rx,
        ),
        topLeft = Offset(w / 2f - rx, centerY - ry),
        size = Size(rx * 2f, ry * 2f),
    )
    drawOval(
        color = palette.rugRing.copy(alpha = 0.8f),
        topLeft = Offset(w / 2f - rx * 0.82f, centerY - ry * 0.82f),
        size = Size(rx * 1.64f, ry * 1.64f),
        style = Stroke(width = size.minDimension * 0.012f),
    )
}
