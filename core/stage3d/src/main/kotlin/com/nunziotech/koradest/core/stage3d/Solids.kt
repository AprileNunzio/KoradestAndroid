package com.nunziotech.koradest.core.stage3d

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate

fun DrawScope.drawSoftShadow(
    topLeft: Offset,
    size: Size,
    cornerRadius: Float,
    soft: Boolean,
    alpha: Float = 0.11f,
    spread: Float = 0.035f,
) {
    val layers = if (soft) ShadowLayers else 1
    repeat(layers) { i ->
        val grow = size.minDimension * spread * i
        drawRoundRect(
            color = Color.Black.copy(alpha = if (soft) alpha else alpha * 2.4f),
            topLeft = Offset(topLeft.x - grow, topLeft.y - grow),
            size = Size(size.width + grow * 2f, size.height + grow * 2f),
            cornerRadius = CornerRadius(cornerRadius + grow),
        )
    }
}

fun DrawScope.drawBlock3D(
    topLeft: Offset,
    side: Float,
    depth: Float,
    color: Color,
    flat: Boolean,
    alpha: Float = 1f,
) {
    val front = side - depth
    val frontTop = Offset(topLeft.x, topLeft.y + depth)
    val radius = CornerRadius(front * FrontCorner)
    if (flat) {
        drawRoundRect(color.copy(alpha = alpha), frontTop, Size(front, front), radius)
        return
    }
    val topFace = Path().apply {
        moveTo(frontTop.x, frontTop.y)
        lineTo(frontTop.x + depth, topLeft.y)
        lineTo(frontTop.x + front + depth, topLeft.y)
        lineTo(frontTop.x + front, frontTop.y)
        close()
    }
    val sideFace = Path().apply {
        moveTo(frontTop.x + front, frontTop.y)
        lineTo(frontTop.x + front + depth, topLeft.y)
        lineTo(frontTop.x + front + depth, topLeft.y + front)
        lineTo(frontTop.x + front, frontTop.y + front)
        close()
    }
    drawPath(sideFace, color.darken(SideDarken).copy(alpha = alpha))
    drawPath(topFace, color.lighten(TopLighten).copy(alpha = alpha))
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(color.lighten(FrontLighten), color, color.darken(FrontDarken)),
            start = frontTop,
            end = Offset(frontTop.x + front, frontTop.y + front),
        ),
        topLeft = frontTop,
        size = Size(front, front),
        cornerRadius = radius,
        alpha = alpha,
    )
    val inset = front * BevelInset
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = BevelAlpha), Color.Transparent),
            startY = frontTop.y,
            endY = frontTop.y + front * 0.6f,
        ),
        topLeft = Offset(frontTop.x + inset, frontTop.y + inset),
        size = Size(front - inset * 2f, front * 0.45f),
        cornerRadius = CornerRadius(front * BevelCorner),
        alpha = alpha,
    )
}

fun DrawScope.drawExtruded(
    path: Path,
    depth: Float,
    sideColor: Color,
    faceBrush: Brush,
    flat: Boolean,
) {
    if (!flat) {
        val steps = DepthSteps
        for (i in steps downTo 1) {
            translate(left = 0f, top = depth * i / steps) {
                drawPath(path, sideColor)
            }
        }
    }
    drawPath(path, faceBrush)
}

private const val ShadowLayers = 4
private const val FrontCorner = 0.16f
private const val SideDarken = 0.38f
private const val TopLighten = 0.42f
private const val FrontLighten = 0.2f
private const val FrontDarken = 0.18f
private const val BevelInset = 0.1f
private const val BevelCorner = 0.1f
private const val BevelAlpha = 0.28f
private const val DepthSteps = 6
