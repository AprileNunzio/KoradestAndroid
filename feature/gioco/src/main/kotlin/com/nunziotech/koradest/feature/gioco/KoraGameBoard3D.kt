package com.nunziotech.koradest.feature.gioco

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion
import kotlin.math.hypot
import kotlin.math.roundToInt

internal object GamePalette3D {
    val DeepSpaceTop = Color(0xFF070B1E)
    val DeepSpaceMid = Color(0xFF10193A)
    val DeepSpaceBottom = Color(0xFF0A2438)
    val GlassSurface = Color(0xFF16224A)
    val GlassBorder = Color(0x4D7DD3FC)
    val NeonCyan = Color(0xFF22D3EE)
    val NeonTeal = Color(0xFF14B8A6)
    val NeonEmerald = Color(0xFF34D399)
    val NeonGold = Color(0xFFFBBF24)
    val NeonAmber = Color(0xFFF59E0B)
    val NeonViolet = Color(0xFFA78BFA)
    val NeonMagenta = Color(0xFFF472B6)
    val NeonCoral = Color(0xFFFB7185)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TileFaceTop = Color(0xFF26386B)
    val TileFaceBottom = Color(0xFF162348)
    val TileSlab = Color(0xFF0B1229)
    val TileSelectedTop = Color(0xFF0891B2)
    val TileSelectedBottom = Color(0xFF0E7490)
    val TileSelectedSlab = Color(0xFF064E63)
    val TileGoldTop = Color(0xFFF59E0B)
    val TileGoldBottom = Color(0xFFD97706)
    val TileGoldSlab = Color(0xFF78350F)
}

@Composable
internal fun Kora3DAmbientBackdrop(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val driftState: State<Float>? = if (reduceMotion) {
        null
    } else {
        val transition = rememberInfiniteTransition(label = "kora_game_bg")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9_000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kora_bg_drift",
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val drift = driftState?.value ?: 0f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    GamePalette3D.DeepSpaceTop,
                    GamePalette3D.DeepSpaceMid,
                    GamePalette3D.DeepSpaceBottom,
                ),
            ),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GamePalette3D.NeonCyan.copy(alpha = 0.22f),
                    Color.Transparent,
                ),
                center = Offset(size.width * (0.15f + 0.08f * drift), size.height * (0.12f + 0.04f * drift)),
                radius = size.width * 0.65f,
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * (0.15f + 0.08f * drift), size.height * (0.12f + 0.04f * drift)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GamePalette3D.NeonViolet.copy(alpha = 0.20f),
                    Color.Transparent,
                ),
                center = Offset(size.width * (0.88f - 0.08f * drift), size.height * (0.48f - 0.05f * drift)),
                radius = size.width * 0.58f,
            ),
            radius = size.width * 0.58f,
            center = Offset(size.width * (0.88f - 0.08f * drift), size.height * (0.48f - 0.05f * drift)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GamePalette3D.NeonTeal.copy(alpha = 0.18f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * (0.92f - 0.04f * drift)),
                radius = size.width * 0.7f,
            ),
            radius = size.width * 0.7f,
            center = Offset(size.width * 0.5f, size.height * (0.92f - 0.04f * drift)),
        )
    }
}

@Composable
internal fun Kora3DWordGrid(
    gridSize: Int,
    tiles: List<GameTile>,
    selectedIndices: List<Int>,
    hintIndices: Set<Int>,
    frozenIndices: Set<Int>,
    isCurrentWordTheme: Boolean,
    isCurrentWordValid: Boolean,
    onSwipeStart: (Int) -> Unit,
    onSwipeEnter: (Int) -> Unit,
    onSwipeEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestSelected by rememberUpdatedState(selectedIndices)
    val latestOnStart by rememberUpdatedState(onSwipeStart)
    val latestOnEnter by rememberUpdatedState(onSwipeEnter)
    val latestOnEnd by rememberUpdatedState(onSwipeEnd)

    val reduceMotion = LocalReduceMotion.current
    val hintPulse = if (reduceMotion || hintIndices.isEmpty()) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "hint_pulse")
        val value by transition.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hint_alpha",
        )
        value
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xCC111C3D),
                        Color(0xCC0A132B),
                    ),
                ),
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        GamePalette3D.NeonCyan.copy(alpha = 0.45f),
                        GamePalette3D.NeonViolet.copy(alpha = 0.30f),
                        GamePalette3D.NeonTeal.copy(alpha = 0.40f),
                    ),
                ),
                shape = RoundedCornerShape(28.dp),
            )
            .padding(12.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boardWidthPx = with(density) { maxWidth.toPx() }
            val spacingDp = if (gridSize >= 5) 7.dp else 10.dp
            val spacingPx = with(density) { spacingDp.toPx() }
            val cellSizePx = ((boardWidthPx - spacingPx * (gridSize - 1)) / gridSize).coerceAtLeast(1f)
            val cellSizeDp = with(density) { cellSizePx.toDp() }
            val hitRadiusPx = cellSizePx * 0.44f

            fun findTileAt(pos: Offset): Int? {
                for (r in 0 until gridSize) {
                    for (c in 0 until gridSize) {
                        val centerX = c * (cellSizePx + spacingPx) + cellSizePx * 0.5f
                        val centerY = r * (cellSizePx + spacingPx) + cellSizePx * 0.5f
                        if (hypot(pos.x - centerX, pos.y - centerY) <= hitRadiusPx) {
                            return r * gridSize + c
                        }
                    }
                }
                return null
            }

            fun tileCenter(index: Int): Offset {
                val r = index / gridSize
                val c = index % gridSize
                return Offset(
                    x = c * (cellSizePx + spacingPx) + cellSizePx * 0.5f,
                    y = r * (cellSizePx + spacingPx) + cellSizePx * 0.5f,
                )
            }

            val confirmLabel = stringResource(R.string.kora_a11y_confirm_word)
            val tileLabelSelected = stringResource(R.string.kora_a11y_tile_selected)
            fun tileLabel(letter: String, selected: Boolean) = if (selected) "$letter, $tileLabelSelected" else letter
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(gridSize, boardWidthPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startTile = findTileAt(down.position)
                            if (startTile != null) {
                                down.consume()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnStart(startTile)
                            }
                            var lastHit = startTile
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    latestOnEnd()
                                    break
                                }
                                change.consume()
                                val hit = findTileAt(change.position)
                                if (hit != null && hit != lastHit) {
                                    val prevSize = latestSelected.size
                                    latestOnEnter(hit)
                                    if (latestSelected.size != prevSize) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    lastHit = hit
                                }
                            }
                        }
                    },
            ) {
                tiles.forEach { tile ->
                    val xPx = tile.col * (cellSizePx + spacingPx)
                    val yPx = tile.row * (cellSizePx + spacingPx)
                    val isSelected = tile.index in selectedIndices
                    val isHinted = tile.index in hintIndices
                    val isFrozen = tile.index in frozenIndices

                    Tile3D(
                        tile = tile,
                        tileSize = cellSizeDp,
                        gridSize = gridSize,
                        isSelected = isSelected,
                        isHinted = isHinted,
                        isFrozen = isFrozen,
                        hintPulse = hintPulse,
                        isGoldHighlight = isSelected && isCurrentWordTheme,
                        isEmeraldHighlight = isSelected && isCurrentWordValid && !isCurrentWordTheme,
                        modifier = Modifier
                            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                            .semantics {
                                contentDescription = tileLabel(tile.letter.toString(), isSelected)
                                role = Role.Button
                                onClick {
                                    if (latestSelected.isEmpty()) latestOnStart(tile.index) else latestOnEnter(tile.index)
                                    true
                                }
                                customActions = listOf(
                                    CustomAccessibilityAction(confirmLabel) {
                                        latestOnEnd()
                                        true
                                    },
                                )
                            },
                    )
                }

                if (selectedIndices.isNotEmpty()) {
                    val beamColor = when {
                        isCurrentWordTheme -> GamePalette3D.NeonGold
                        isCurrentWordValid -> GamePalette3D.NeonEmerald
                        else -> GamePalette3D.NeonCyan
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        for (i in 0 until selectedIndices.lastIndex) {
                            val a = tileCenter(selectedIndices[i])
                            val b = tileCenter(selectedIndices[i + 1])
                            drawLine(
                                color = beamColor.copy(alpha = 0.28f),
                                start = a,
                                end = b,
                                strokeWidth = 22f,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = beamColor.copy(alpha = 0.65f),
                                start = a,
                                end = b,
                                strokeWidth = 10f,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.92f),
                                start = a,
                                end = b,
                                strokeWidth = 4f,
                                cap = StrokeCap.Round,
                            )
                        }
                        val tip = tileCenter(selectedIndices.last())
                        drawCircle(
                            color = beamColor.copy(alpha = 0.45f),
                            radius = 16f,
                            center = tip,
                        )
                    }
                }
            }
        }
    }
}
