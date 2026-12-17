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

/**
 * Animated deep-space 3D ambient backdrop with softly drifting aurora light orbs.
 */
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
        // Top-left cyan aurora orb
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
        // Mid-right violet nebula orb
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
        // Bottom emerald glow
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

/**
 * Interactive 3D beveled letter grid with 8-directional swipe gesture detection
 * and a live multi-layer neon beam trail connecting selected tiles.
 */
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

    // Outer 3D glassmorphic board tray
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
            // Touch gesture layer covering the entire board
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
                // 3D Tiles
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

                // Luminous 3D Neon Beam Trail drawn over tile centers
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
                            // Outer neon bloom
                            drawLine(
                                color = beamColor.copy(alpha = 0.28f),
                                start = a,
                                end = b,
                                strokeWidth = 22f,
                                cap = StrokeCap.Round,
                            )
                            // Mid glow
                            drawLine(
                                color = beamColor.copy(alpha = 0.65f),
                                start = a,
                                end = b,
                                strokeWidth = 10f,
                                cap = StrokeCap.Round,
                            )
                            // Bright laser core
                            drawLine(
                                color = Color.White.copy(alpha = 0.92f),
                                start = a,
                                end = b,
                                strokeWidth = 4f,
                                cap = StrokeCap.Round,
                            )
                        }
                        // Node halos at start and tip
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

@Composable
private fun Tile3D(
    tile: GameTile,
    tileSize: Dp,
    gridSize: Int,
    isSelected: Boolean,
    isHinted: Boolean,
    isFrozen: Boolean,
    hintPulse: Float,
    isGoldHighlight: Boolean,
    isEmeraldHighlight: Boolean,
    modifier: Modifier = Modifier,
) {
    val pressProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "tile_3d_press",
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
        label = "tile_3d_scale",
    )

    val slabDepthDp = if (gridSize >= 5) 5.dp else 6.dp
    val cornerDp = if (gridSize >= 5) 14.dp else 18.dp
    val letterFontSize = if (gridSize >= 5) 22.sp else 27.sp
    val scoreFontSize = if (gridSize >= 5) 9.sp else 10.sp

    val faceTopColor = when {
        isGoldHighlight -> GamePalette3D.TileGoldTop
        isEmeraldHighlight -> Color(0xFF10B981)
        isSelected -> GamePalette3D.TileSelectedTop
        isFrozen -> Color(0xFF38BDF8)
        else -> GamePalette3D.TileFaceTop
    }
    val faceBottomColor = when {
        isGoldHighlight -> GamePalette3D.TileGoldBottom
        isEmeraldHighlight -> Color(0xFF047857)
        isSelected -> GamePalette3D.TileSelectedBottom
        isFrozen -> Color(0xFF0369A1)
        else -> GamePalette3D.TileFaceBottom
    }
    val slabColor = when {
        isGoldHighlight -> GamePalette3D.TileGoldSlab
        isEmeraldHighlight -> Color(0xFF064E3B)
        isSelected -> GamePalette3D.TileSelectedSlab
        isFrozen -> Color(0xFF0C4A6E)
        else -> GamePalette3D.TileSlab
    }
    val rimColor = when {
        isGoldHighlight -> GamePalette3D.NeonGold
        isEmeraldHighlight -> GamePalette3D.NeonEmerald
        isSelected -> GamePalette3D.NeonCyan
        isFrozen -> Color(0xFFE0F2FE)
        isHinted -> GamePalette3D.NeonGold.copy(alpha = 0.45f + 0.55f * hintPulse)
        else -> Color.White.copy(alpha = 0.22f)
    }

    Box(
        modifier = modifier
            .size(tileSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        // Custom 3D extruded tile canvas (bottom slab + top beveled face + specular highlight)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cornerPx = cornerDp.toPx()
            val slabPx = slabDepthDp.toPx()
            val pressOffsetPx = slabPx * 0.68f * pressProgress
            val faceHeight = size.height - slabPx

            // Ambient glow when selected or hinted
            if (isSelected || isHinted) {
                val glowColor = when {
                    isGoldHighlight || isHinted -> GamePalette3D.NeonGold
                    isEmeraldHighlight -> GamePalette3D.NeonEmerald
                    else -> GamePalette3D.NeonCyan
                }
                drawRoundRect(
                    color = glowColor.copy(alpha = if (isSelected) 0.35f else 0.30f * hintPulse),
                    topLeft = Offset(-3f, -3f),
                    size = Size(size.width + 6f, size.height + 6f),
                    cornerRadius = CornerRadius(cornerPx + 4f, cornerPx + 4f),
                )
            }

            // 1. 3D Extruded Bottom Slab
            drawRoundRect(
                color = slabColor,
                topLeft = Offset(0f, slabPx),
                size = Size(size.width, faceHeight),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
            )

            // 2. Top Beveled Face
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(faceTopColor, faceBottomColor),
                    startY = pressOffsetPx,
                    endY = pressOffsetPx + faceHeight,
                ),
                topLeft = Offset(0f, pressOffsetPx),
                size = Size(size.width, faceHeight),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
            )

            // 3. Top Specular Glass Reflection
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isSelected) 0.34f else 0.22f),
                        Color.Transparent,
                    ),
                    startY = pressOffsetPx,
                    endY = pressOffsetPx + faceHeight * 0.48f,
                ),
                topLeft = Offset(2f, pressOffsetPx + 2f),
                size = Size(size.width - 4f, faceHeight * 0.45f),
                cornerRadius = CornerRadius(cornerPx - 2f, cornerPx - 2f),
            )

            // 4. Crisp 3D Rim Border
            drawRoundRect(
                color = rimColor,
                topLeft = Offset(1f, pressOffsetPx + 1f),
                size = Size(size.width - 2f, faceHeight - 2f),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = if (isSelected || isHinted) 2.5f else 1.4f),
            )
        }

        // Tile content shifted with 3D press offset
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = slabDepthDp)
                .graphicsLayer {
                    translationY = slabDepthDp.toPx() * 0.68f * pressProgress
                },
        ) {
            // Bonus multiplier badge (top-left)
            if (tile.bonus != TileBonus.NONE) {
                val badgeBg = when (tile.bonus) {
                    TileBonus.DOUBLE_LETTER -> Color(0xFF0284C7)
                    TileBonus.TRIPLE_LETTER -> Color(0xFF7C3AED)
                    TileBonus.DOUBLE_WORD -> Color(0xFFD97706)
                    TileBonus.TRIPLE_WORD -> Color(0xFFDB2777)
                    TileBonus.NONE -> Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 5.dp, top = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = tile.bonus.badge,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 10.sp,
                    )
                }
            }

            // Frozen crystal indicator (top-right)
            if (isFrozen) {
                Text(
                    text = "❄",
                    color = Color(0xFFE0F2FE),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 5.dp, top = 2.dp),
                )
            }

            // Center bold letter
            Text(
                text = tile.letter.toString(),
                color = GamePalette3D.TextPrimary,
                fontSize = letterFontSize,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.Center),
            )

            // Letter point value subscript (bottom-right)
            Text(
                text = KoraGameCatalog.letterScore(tile.letter).toString(),
                color = GamePalette3D.TextSecondary.copy(alpha = 0.8f),
                fontSize = scoreFontSize,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 3.dp),
            )
        }
    }
}

@Composable
internal fun Star3DRow(
    stars: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 24.dp,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 1..3) {
            val earned = i <= stars
            val scale by animateFloatAsState(
                targetValue = if (earned) 1f else 0.85f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = 360f),
                label = "star_scale_$i",
            )
            Icon(
                imageVector = if (earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (earned) GamePalette3D.NeonGold else Color.White.copy(alpha = 0.28f),
                modifier = Modifier
                    .size(starSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

@Composable
internal fun ScoreProgress3DBar(
    score: Int,
    targetScore: Int,
    twoStarScore: Int,
    threeStarScore: Int,
    modifier: Modifier = Modifier,
) {
    val fraction = (score.toFloat() / threeStarScore.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "score_bar_progress",
    )
    val m1 = (targetScore.toFloat() / threeStarScore.toFloat()).coerceIn(0.15f, 0.85f)
    val m2 = (twoStarScore.toFloat() / threeStarScore.toFloat()).coerceIn(m1 + 0.1f, 0.95f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape)
                .background(Color(0x99081026))
                .border(1.dp, GamePalette3D.GlassBorder, CircleShape),
        ) {
            // Gradient fill
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                GamePalette3D.NeonCyan,
                                GamePalette3D.NeonEmerald,
                                GamePalette3D.NeonGold,
                            ),
                        ),
                    ),
            )
            // Milestone markers for 1★ and 2★
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x1 = size.width * m1
                val x2 = size.width * m2
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(x1, 2f),
                    end = Offset(x1, size.height - 2f),
                    strokeWidth = 2.5f,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(x2, 2f),
                    end = Offset(x2, size.height - 2f),
                    strokeWidth = 2.5f,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "1★ $targetScore",
                color = if (score >= targetScore) GamePalette3D.NeonEmerald else GamePalette3D.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "2★ $twoStarScore",
                color = if (score >= twoStarScore) GamePalette3D.NeonCyan else GamePalette3D.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "3★ $threeStarScore",
                color = if (score >= threeStarScore) GamePalette3D.NeonGold else GamePalette3D.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
