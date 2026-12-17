package com.nunziotech.koradest.core.designsystem.rich

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import kotlin.math.roundToInt

/**
 * Emotional state for Kora, Koradest's original teal-owl financial & school mentor.
 */
enum class KoraMood {
    HAPPY,
    THINKING,
    CONCERNED,
    CELEBRATING,
}

@DrawableRes
private fun KoraMood.drawableRes(): Int = when (this) {
    KoraMood.HAPPY -> R.drawable.mascot_kora_happy
    KoraMood.THINKING -> R.drawable.mascot_kora_thinking
    KoraMood.CONCERNED -> R.drawable.mascot_kora_concerned
    KoraMood.CELEBRATING -> R.drawable.mascot_kora_celebrating
}

/**
 * Animated Kora owl avatar with gentle floating/breathing motion.
 * Automatically disables animation when [LocalReduceMotion] is enabled.
 */
@Composable
fun KoraMascotAvatar(
    mood: KoraMood,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    contentDescription: String? = "Assistente Kora",
) {
    val reduceMotion = LocalReduceMotion.current
    val bobOffset: Float
    val breatheScale: Float
    val tiltDegrees: Float

    if (reduceMotion) {
        bobOffset = 0f
        breatheScale = 1f
        tiltDegrees = 0f
    } else {
        val transition = rememberInfiniteTransition(label = "kora_motion")
        val duration = when (mood) {
            KoraMood.CELEBRATING -> 1_100
            KoraMood.CONCERNED -> 2_200
            KoraMood.THINKING -> 2_000
            KoraMood.HAPPY -> 1_800
        }
        val bob by transition.animateFloat(
            initialValue = -3.5f,
            targetValue = 3.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kora_bob",
        )
        val scale by transition.animateFloat(
            initialValue = 0.98f,
            targetValue = if (mood == KoraMood.CELEBRATING) 1.05f else 1.025f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kora_scale",
        )
        val tilt by transition.animateFloat(
            initialValue = if (mood == KoraMood.CELEBRATING) -4f else -1.5f,
            targetValue = if (mood == KoraMood.CELEBRATING) 4f else 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration + 400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kora_tilt",
        )
        bobOffset = bob
        breatheScale = scale
        tiltDegrees = tilt
    }

    Image(
        painter = painterResource(mood.drawableRes()),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = bobOffset
                scaleX = breatheScale
                scaleY = breatheScale
                rotationZ = tiltDegrees
            },
    )
}

/**
 * Floating contextual Kora assistant overlay.
 * Renders a compact animated owl button that can be freely dragged anywhere on screen
 * and expands into an accessible speech-bubble card with contextual tips, an optional
 * section action, and a "Gioca" button for the built-in school word challenge.
 */
@Composable
fun KoraAssistantOverlay(
    mood: KoraMood,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    playLabel: String = "Gioca con Kora",
    onPlay: (() -> Unit)? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var posXFraction by rememberSaveable { mutableFloatStateOf(1f) }
    var posYFraction by rememberSaveable { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val buttonSize = 64.dp
    val edgeMargin = Spacing.M
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "kora_drag_scale",
    )
    val dragElevation by animateDpAsState(
        targetValue = if (isDragging) 14.dp else 6.dp,
        label = "kora_drag_elevation",
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val buttonSizePx = with(density) { buttonSize.toPx() }
        val marginPx = with(density) { edgeMargin.toPx() }

        val maxOffsetX = (containerWidthPx - buttonSizePx - marginPx * 2f).coerceAtLeast(0f)
        val maxOffsetY = (containerHeightPx - buttonSizePx - marginPx * 2f).coerceAtLeast(0f)

        val currentX = marginPx + posXFraction.coerceIn(0f, 1f) * maxOffsetX
        val currentY = marginPx + posYFraction.coerceIn(0f, 1f) * maxOffsetY

        // Dismiss scrim + centered popup card when expanded
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { expanded = false }
                    .padding(Spacing.M),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 8.dp,
                    shadowElevation = 14.dp,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .widthIn(min = 260.dp, max = 360.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* consume click inside card */ },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(Spacing.M),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KoraMascotAvatar(
                                mood = mood,
                                size = 48.dp,
                                contentDescription = null,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kora · Consulente",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            IconButton(
                                onClick = { expanded = false },
                                modifier = Modifier.size(Dimensions.MinTouchTarget),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Chiudi consiglio di Kora",
                                )
                            }
                        }
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (actionLabel != null && onAction != null) {
                            FilledTonalButton(
                                onClick = {
                                    expanded = false
                                    onAction()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Dimensions.MinTouchTarget),
                            ) {
                                Text(actionLabel)
                            }
                        }
                        if (onPlay != null) {
                            Button(
                                onClick = {
                                    expanded = false
                                    onPlay()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Dimensions.MinTouchTarget),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SportsEsports,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(Spacing.Xs))
                                Text(
                                    text = playLabel,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            text = "Suggerimento: tieni premuto e trascina Kora ovunque sullo schermo.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                    }
                }
            }
        }

        // Compact freely-draggable floating Kora launcher button
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            tonalElevation = 6.dp,
            shadowElevation = dragElevation,
            border = BorderStroke(
                width = if (isDragging) 2.5.dp else 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary,
                    ),
                ),
            ),
            modifier = Modifier
                .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
                .graphicsLayer {
                    scaleX = dragScale
                    scaleY = dragScale
                }
                .size(buttonSize)
                .clip(CircleShape)
                .pointerInput(maxOffsetX, maxOffsetY) {
                    detectDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (maxOffsetX > 0f) {
                                val nextX = (posXFraction * maxOffsetX + dragAmount.x).coerceIn(0f, maxOffsetX)
                                posXFraction = nextX / maxOffsetX
                            }
                            if (maxOffsetY > 0f) {
                                val nextY = (posYFraction * maxOffsetY + dragAmount.y).coerceIn(0f, maxOffsetY)
                                posYFraction = nextY / maxOffsetY
                            }
                        },
                    )
                }
                .semantics {
                    contentDescription = if (expanded) {
                        "Chiudi assistente Kora"
                    } else {
                        "Apri consigli dell'assistente Kora (trascinabile)"
                    }
                }
                .clickable(role = Role.Button) { expanded = !expanded },
        ) {
            Box(contentAlignment = Alignment.Center) {
                KoraMascotAvatar(
                    mood = mood,
                    size = 52.dp,
                    contentDescription = null,
                )
                if (!expanded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}
