package com.nunziotech.koradest.core.stage3d

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer

object StageTilt {
    const val DefaultDegrees = 18f
    const val DefaultDepth = 1.6f
    const val DefaultScale = 0.97f
}

fun Modifier.tiltedStage(
    degrees: Float = StageTilt.DefaultDegrees,
    depth: Float = StageTilt.DefaultDepth,
    scale: Float = StageTilt.DefaultScale,
    originY: Float = 0.55f,
): Modifier = graphicsLayer {
    rotationX = degrees
    cameraDistance = size.height * depth
    scaleX = scale
    scaleY = scale
    transformOrigin = TransformOrigin(0.5f, originY)
}
