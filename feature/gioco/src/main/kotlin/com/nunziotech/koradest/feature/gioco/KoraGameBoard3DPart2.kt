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

@Composable
internal fun Tile3D(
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
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cornerPx = cornerDp.toPx()
            val slabPx = slabDepthDp.toPx()
            val pressOffsetPx = slabPx * 0.68f * pressProgress
            val faceHeight = size.height - slabPx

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

            drawRoundRect(
                color = slabColor,
                topLeft = Offset(0f, slabPx),
                size = Size(size.width, faceHeight),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
            )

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

            drawRoundRect(
                color = rimColor,
                topLeft = Offset(1f, pressOffsetPx + 1f),
                size = Size(size.width - 2f, faceHeight - 2f),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = if (isSelected || isHinted) 2.5f else 1.4f),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = slabDepthDp)
                .graphicsLayer {
                    translationY = slabDepthDp.toPx() * 0.68f * pressProgress
                },
        ) {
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

            Text(
                text = tile.letter.toString(),
                color = GamePalette3D.TextPrimary,
                fontSize = letterFontSize,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.Center),
            )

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
