package com.nunziotech.koradest.feature.blocchi

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.nunziotech.koradest.core.stage3d.drawBlock3D
import com.nunziotech.koradest.core.stage3d.drawSoftShadow
import com.nunziotech.koradest.core.stage3d.lighten
import kotlinx.coroutines.launch

private class PieceTrail {
    var previous: ActivePiece? = null
}

@Composable
internal fun BlocchiBoard(
    state: BlocchiState,
    ghost: ActivePiece?,
    reducedEffects: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    val trail = remember { PieceTrail() }
    val piece = state.active

    LaunchedEffect(piece, reducedEffects) {
        val before = trail.previous
        trail.previous = piece
        if (piece == null || before == null) {
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
            return@LaunchedEffect
        }
        if (reducedEffects || before.type != piece.type || piece.y < before.y) {
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
            return@LaunchedEffect
        }
        offsetX.snapTo(before.x - piece.x + offsetX.value)
        offsetY.snapTo(before.y - piece.y + offsetY.value)
        launch { offsetX.animateTo(0f, tween(SlideMillis, easing = FastOutSlowInEasing)) }
        offsetY.animateTo(0f, tween(SlideMillis, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(state.lines, reducedEffects) {
        if (state.lastClearedLines > 0 && !reducedEffects) {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(FlashMillis))
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val cell = size.width / BlocchiEngine.Width
                drawSoftShadow(
                    topLeft = Offset(cell * 0.1f, cell * 0.45f),
                    size = size,
                    cornerRadius = cell * WellCorner,
                    soft = !reducedEffects,
                    alpha = 0.14f,
                )
            }
            .semantics { contentDescription = description },
    ) {
        val cell = size.width / BlocchiEngine.Width
        drawWell(cell, reducedEffects)
        for (y in BlocchiEngine.Height - 1 downTo 0) {
            for (x in 0 until BlocchiEngine.Width) {
                val id = state.cellAt(x, y)
                if (id != 0) {
                    drawCell(x * cell, y * cell, cell, BlocchiPalette.forId(id), reducedEffects)
                }
            }
        }
        ghost?.cells()?.forEach { c ->
            if (c.y >= 0) {
                val inset = cell * InsetRatio + 2f
                drawRoundRect(
                    color = BlocchiPalette.forId(ghost.type.colorId).copy(alpha = GhostAlpha),
                    topLeft = Offset(c.x * cell + inset, c.y * cell + inset),
                    size = Size(cell - inset * 2f, cell - inset * 2f),
                    cornerRadius = CornerRadius(cell * 0.14f),
                    style = Stroke(width = cell * 0.07f),
                )
            }
        }
        piece?.let { active ->
            active.cells().sortedByDescending { it.y }.forEach { c ->
                if (c.y >= 0) {
                    drawCell(
                        left = (c.x + offsetX.value) * cell,
                        top = (c.y + offsetY.value) * cell,
                        cell = cell,
                        color = BlocchiPalette.forId(active.type.colorId),
                        flat = reducedEffects,
                    )
                }
            }
        }
        if (flash.value > 0f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = flash.value * 0.5f), Color.Transparent),
                ),
                size = size,
                cornerRadius = CornerRadius(cell * WellCorner),
            )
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
        cells.sortedByDescending { it.y }.forEach { c ->
            drawCell(
                left = (c.x + offsetX) * cell,
                top = (c.y - minY + offsetY) * cell,
                cell = cell,
                color = BlocchiPalette.forId(type.colorId),
                flat = reducedEffects,
            )
        }
    }
}

private fun DrawScope.drawWell(cell: Float, flat: Boolean) {
    val corner = CornerRadius(cell * WellCorner)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(WellTop, WellBottom)),
        size = size,
        cornerRadius = corner,
    )
    val line = Color.White.copy(alpha = if (flat) 0.16f else 0.07f)
    for (x in 1 until BlocchiEngine.Width) {
        drawLine(line, Offset(x * cell, 0f), Offset(x * cell, size.height), strokeWidth = 1f)
    }
    for (y in 1 until BlocchiEngine.Height) {
        drawLine(line, Offset(0f, y * cell), Offset(size.width, y * cell), strokeWidth = 1f)
    }
    if (!flat) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)),
            size = Size(size.width, size.height * 0.3f),
            cornerRadius = corner,
        )
    }
    drawRoundRect(
        color = WellTop.lighten(0.35f),
        size = size,
        cornerRadius = corner,
        style = Stroke(width = cell * 0.08f),
    )
}

private fun DrawScope.drawCell(left: Float, top: Float, cell: Float, color: Color, flat: Boolean) {
    val inset = cell * InsetRatio
    val side = cell - inset * 2f
    drawBlock3D(
        topLeft = Offset(left + inset, top + inset),
        side = side,
        depth = side * DepthRatio,
        color = color,
        flat = flat,
    )
}

private val WellTop = Color(0xFF1B2A47)
private val WellBottom = Color(0xFF0A1222)
private const val WellCorner = 0.35f
private const val PreviewCells = 4
private const val GhostAlpha = 0.6f
private const val InsetRatio = 0.03f
private const val DepthRatio = 0.2f
private const val SlideMillis = 90
private const val FlashMillis = 420
