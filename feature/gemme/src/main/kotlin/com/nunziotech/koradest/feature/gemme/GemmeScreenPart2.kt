package com.nunziotech.koradest.feature.gemme

import androidx.compose.animation.core.Animatable
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ExitGuard
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.stage3d.drawSoftShadow
import com.nunziotech.koradest.core.stage3d.lighten
import com.nunziotech.koradest.core.stage3d.tiltedStage
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
internal fun WonDialog(state: GemmeState, onNext: () -> Unit, onBack: () -> Unit) {
    val lesson = GemmeLessons.forLevel(state.level.number)
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.gemme_won_title, state.level.number)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Stars(state.stars)
                Text(
                    text = stringResource(R.string.gemme_lesson_heading),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(lesson.title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(text = stringResource(lesson.body), style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            ExpressiveButton(onClick = onNext, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.gemme_next_level))
            }
        },
        dismissButton = {
            ExpressiveOutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.gemme_back))
            }
        },
    )
}

@Composable
internal fun LostDialog(state: GemmeState, onRetry: () -> Unit, onBack: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.gemme_lost_title)) },
        text = { Text(stringResource(R.string.gemme_lost_message, state.score, state.level.targetScore)) },
        confirmButton = {
            ExpressiveButton(onClick = onRetry, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.gemme_retry))
            }
        },
        dismissButton = {
            ExpressiveOutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.gemme_back))
            }
        },
    )
}

internal val WideLayoutWidth = 720.dp
internal val WidePanelWidth = 320.dp
internal val WellTop = Color(0xFF2A1B4D)
internal val WellBottom = Color(0xFF120A26)
internal const val WellCorner = 0.04f
internal const val TiltDegrees = 14f
internal const val HintMaxLines = 3
internal const val HighlightScale = 1.22f
internal const val SelectedScale = 1.12f
internal const val SwapMillis = 160
internal const val FallCells = 1.6f
internal const val NoCell = -1f
internal const val SwipeThreshold = 0.45f
internal const val StarMax = 3
