package com.nunziotech.koradest.feature.blocchi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
internal fun BlocchiBoard(
    state: BlocchiState,
    ghost: ActivePiece?,
    reducedEffects: Boolean,
    gridColor: Color,
    backgroundColor: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(BlocchiEngine.Width.toFloat() / BlocchiEngine.Height.toFloat())
            .semantics { contentDescription = description },
    ) {
        val cell = size.width / BlocchiEngine.Width
        drawRect(color = backgroundColor, size = size)
        for (x in 1 until BlocchiEngine.Width) {
            drawLine(gridColor, Offset(x * cell, 0f), Offset(x * cell, size.height), strokeWidth = 1f)
        }
        for (y in 1 until BlocchiEngine.Height) {
            drawLine(gridColor, Offset(0f, y * cell), Offset(size.width, y * cell), strokeWidth = 1f)
        }
        for (y in 0 until BlocchiEngine.Height) {
            for (x in 0 until BlocchiEngine.Width) {
                val id = state.cellAt(x, y)
                if (id != 0) drawBlock(x, y, cell, BlocchiPalette.forId(id), reducedEffects)
            }
        }
        ghost?.cells()?.forEach { c ->
            if (c.y >= 0) {
                drawRoundRect(
                    color = BlocchiPalette.forId(ghost.type.colorId).copy(alpha = GhostAlpha),
                    topLeft = Offset(c.x * cell + 2f, c.y * cell + 2f),
                    size = Size(cell - 4f, cell - 4f),
                    cornerRadius = CornerRadius(cell * 0.12f),
                    style = Stroke(width = 2f),
                )
            }
        }
        state.active?.let { piece ->
            piece.cells().forEach { c ->
                if (c.y >= 0) drawBlock(c.x, c.y, cell, BlocchiPalette.forId(piece.type.colorId), reducedEffects)
            }
        }
    }
}

@Composable
internal fun BlocchiPreview(type: PieceType, reducedEffects: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.aspectRatio(1f)) {
        val cell = size.width / PreviewCells
        val cells = type.cells(0)
        val width = cells.maxOf { it.x } + 1
        val height = cells.maxOf { it.y } + 1
        val minY = cells.minOf { it.y }
        val offsetX = (PreviewCells - width) / 2f
        val offsetY = (PreviewCells - height) / 2f
        cells.forEach { c ->
            drawBlock(
                x = 0,
                y = 0,
                cell = cell,
                color = BlocchiPalette.forId(type.colorId),
                reduced = reducedEffects,
                originX = (c.x + offsetX) * cell,
                originY = (c.y - minY + offsetY) * cell,
            )
        }
    }
}

private fun DrawScope.drawBlock(
    x: Int,
    y: Int,
    cell: Float,
    color: Color,
    reduced: Boolean,
    originX: Float = x * cell,
    originY: Float = y * cell,
) {
    val inset = cell * InsetRatio
    val side = cell - inset * 2f
    val radius = CornerRadius(cell * CornerRatio)
    val topLeft = Offset(originX + inset, originY + inset)
    if (reduced) {
        drawRoundRect(color = color, topLeft = topLeft, size = Size(side, side), cornerRadius = radius)
        return
    }
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(lighten(color, LightenAmount), color, darken(color, DarkenAmount)),
            start = topLeft,
            end = Offset(topLeft.x + side, topLeft.y + side),
        ),
        topLeft = topLeft,
        size = Size(side, side),
        cornerRadius = radius,
    )
    val face = side * FaceRatio
    val faceOffset = (side - face) / 2f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(darken(color, FaceDarken), lighten(color, FaceLighten)),
            start = Offset(topLeft.x + faceOffset, topLeft.y + faceOffset),
            end = Offset(topLeft.x + faceOffset + face, topLeft.y + faceOffset + face),
        ),
        topLeft = Offset(topLeft.x + faceOffset, topLeft.y + faceOffset),
        size = Size(face, face),
        cornerRadius = CornerRadius(cell * FaceCornerRatio),
    )
}

private fun lighten(color: Color, amount: Float): Color = Color(
    red = color.red + (1f - color.red) * amount,
    green = color.green + (1f - color.green) * amount,
    blue = color.blue + (1f - color.blue) * amount,
    alpha = color.alpha,
)

private fun darken(color: Color, amount: Float): Color = Color(
    red = color.red * (1f - amount),
    green = color.green * (1f - amount),
    blue = color.blue * (1f - amount),
    alpha = color.alpha,
)

private const val PreviewCells = 4
private const val GhostAlpha = 0.55f
private const val InsetRatio = 0.04f
private const val CornerRatio = 0.14f
private const val FaceRatio = 0.62f
private const val FaceCornerRatio = 0.08f
private const val LightenAmount = 0.35f
private const val DarkenAmount = 0.3f
private const val FaceDarken = 0.12f
private const val FaceLighten = 0.18f
