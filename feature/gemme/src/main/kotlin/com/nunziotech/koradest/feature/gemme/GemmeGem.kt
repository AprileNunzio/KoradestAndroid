package com.nunziotech.koradest.feature.gemme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.nunziotech.koradest.core.stage3d.darken
import com.nunziotech.koradest.core.stage3d.drawExtruded
import com.nunziotech.koradest.core.stage3d.lighten
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal object GemmePalette {

    private val colors = listOf(
        Color(0xFFE53935),
        Color(0xFF1E88E5),
        Color(0xFF43A047),
        Color(0xFFFDD835),
        Color(0xFF8E24AA),
        Color(0xFFFB8C00),
    )

    fun forType(type: Int): Color = colors[(type - 1).coerceIn(0, colors.lastIndex)]
}

@Composable
internal fun GemView(
    type: Int,
    selected: Boolean,
    highlighted: Boolean,
    reducedEffects: Boolean,
    selectionColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (type == 0) return@Canvas
        val base = GemmePalette.forType(type)
        val radius = size.minDimension * GemRadiusRatio
        val depth = radius * DepthRatio
        val center = Offset(size.width / 2f, size.height / 2f - depth * 0.5f)
        val fill = if (highlighted) base.lighten(HighlightMix) else base
        val path = shapePath(type, center, radius)
        if (!reducedEffects) {
            drawOval(
                color = Color.Black.copy(alpha = GroundShadowAlpha),
                topLeft = Offset(center.x - radius * 0.9f, center.y + radius * 0.75f + depth),
                size = Size(radius * 1.8f, radius * 0.5f),
            )
        }
        drawExtruded(
            path = path,
            depth = depth,
            sideColor = fill.darken(SideShade),
            faceBrush = Brush.radialGradient(
                colors = listOf(fill.lighten(FaceLight), fill, fill.darken(ShadeMix)),
                center = Offset(center.x - radius * ShineOffset, center.y - radius * ShineOffset),
                radius = radius * 2f,
            ),
            flat = reducedEffects,
        )
        if (!reducedEffects) {
            drawPath(path, fill.darken(EdgeMix), style = Stroke(width = radius * EdgeWidthRatio))
            val facet = shapePath(type, center, radius * FacetRatio)
            drawPath(
                facet,
                Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = FacetAlpha), Color.Transparent),
                    start = Offset(center.x - radius, center.y - radius),
                    end = Offset(center.x + radius, center.y + radius),
                ),
            )
            drawPath(facet, Color.White.copy(alpha = FacetEdgeAlpha), style = Stroke(width = radius * FacetEdgeWidth))
            drawCircle(
                Color.White.copy(alpha = ShineAlpha),
                radius * ShineRadiusRatio,
                Offset(center.x - radius * ShineOffset, center.y - radius * ShineOffset),
            )
        }
        if (selected) {
            drawCircle(
                selectionColor,
                size.minDimension * SelectionRatio,
                Offset(size.width / 2f, size.height / 2f),
                style = Stroke(width = size.minDimension * SelectionWidthRatio),
            )
        }
    }
}

private fun DrawScope.shapePath(type: Int, center: Offset, radius: Float): Path = Path().apply {
    when (type) {
        1 -> addOval(androidx.compose.ui.geometry.Rect(center, radius))
        2 -> polygon(center, radius, sides = 4, rotation = 0.0)
        3 -> addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                androidx.compose.ui.geometry.Rect(center, radius * SquareRatio),
                androidx.compose.ui.geometry.CornerRadius(radius * SquareCorner),
            ),
        )
        4 -> polygon(center, radius * TriangleRatio, sides = 3, rotation = -PI / 2)
        5 -> polygon(center, radius, sides = 6, rotation = 0.0)
        else -> star(center, radius)
    }
}

private fun Path.polygon(center: Offset, radius: Float, sides: Int, rotation: Double) {
    for (i in 0 until sides) {
        val angle = rotation + 2.0 * PI * i / sides - if (sides == 4) PI / 2 else 0.0
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun Path.star(center: Offset, radius: Float) {
    val points = StarPoints * 2
    for (i in 0 until points) {
        val r = if (i % 2 == 0) radius else radius * StarInner
        val angle = -PI / 2 + PI * i / StarPoints
        val x = center.x + r * cos(angle).toFloat()
        val y = center.y + r * sin(angle).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private const val GemRadiusRatio = 0.4f
private const val HighlightMix = 0.55f
private const val FaceLight = 0.5f
private const val SideShade = 0.42f
private const val DepthRatio = 0.3f
private const val GroundShadowAlpha = 0.28f
private const val FacetRatio = 0.6f
private const val FacetAlpha = 0.5f
private const val FacetEdgeAlpha = 0.35f
private const val FacetEdgeWidth = 0.03f
private const val ShadeMix = 0.35f
private const val EdgeMix = 0.45f
private const val EdgeWidthRatio = 0.08f
private const val ShineOffset = 0.35f
private const val ShineAlpha = 0.5f
private const val ShineRadiusRatio = 0.18f
private const val SelectionRatio = 0.47f
private const val SelectionWidthRatio = 0.06f
private const val SquareRatio = 0.82f
private const val SquareCorner = 0.25f
private const val TriangleRatio = 1.1f
private const val StarPoints = 5
private const val StarInner = 0.5f
