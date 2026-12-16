package com.nunziotech.koradest.core.designsystem.rich

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion
import com.nunziotech.koradest.core.designsystem.theme.Spacing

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
 * Renders a compact animated owl button that expands into an accessible speech-bubble popup
 * with contextual tips and an optional call-to-action.
 */
@Composable
fun KoraAssistantOverlay(
    mood: KoraMood,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.padding(Spacing.M),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.widthIn(min = 240.dp, max = 330.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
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
                            size = 44.dp,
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
                }
            }
        }

        // Compact floating Kora launcher button
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .semantics {
                    contentDescription = if (expanded) {
                        "Chiudi assistente Kora"
                    } else {
                        "Apri consigli dell'assistente Kora"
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
