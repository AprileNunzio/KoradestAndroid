package com.nunziotech.koradest.feature.blocchi

import androidx.compose.foundation.gestures.detectTapGestures
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ExitGuard
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.stage3d.tiltedStage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BlocchiRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BlocchiViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val best by viewModel.bestScore.collectAsStateWithLifecycle()
    val reduced by viewModel.reducedEffects.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.pauseIfPlaying() }
    ExitGuard(
        enabled = state.phase != BlocchiPhase.GameOver,
        onExit = onBack,
        onAsked = viewModel::pauseIfPlaying,
    )
    BlocchiScreen(
        state = state,
        ghost = BlocchiEngine.ghost(state),
        bestScore = best,
        reducedEffects = reduced,
        onBack = onBack,
        onLeft = viewModel::moveLeft,
        onRight = viewModel::moveRight,
        onRotate = viewModel::rotate,
        onSoftDrop = viewModel::softDrop,
        onHardDrop = viewModel::hardDrop,
        onTogglePause = viewModel::togglePause,
        onDismissLesson = viewModel::dismissLesson,
        onRestart = viewModel::restart,
        modifier = modifier,
    )
}

@Composable
fun BlocchiScreen(
    state: BlocchiState,
    ghost: ActivePiece?,
    bestScore: Int,
    reducedEffects: Boolean,
    onBack: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onRotate: () -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
    onTogglePause: () -> Unit,
    onDismissLesson: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = reducedEffects || LocalReduceMotion.current
    ScreenScaffold(
        title = stringResource(R.string.blocchi_title),
        modifier = modifier,
        onBack = onBack,
        actions = {
            val paused = state.phase == BlocchiPhase.Paused
            ExpressiveIconButton(
                onClick = onTogglePause,
                modifier = Modifier.defaultMinSize(Dimensions.MinTouchTarget, Dimensions.MinTouchTarget),
            ) {
                Icon(
                    imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = stringResource(if (paused) R.string.blocchi_resume else R.string.blocchi_pause),
                )
            }
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = Spacing.S, vertical = Spacing.Xs),
        ) {
            val wide = maxWidth > maxHeight && maxWidth >= WideLayoutWidth
            val boardDescription = stringResource(R.string.blocchi_board_description, state.score, state.level) +
                " " + stringResource(R.string.blocchi_hint)
            val board: @Composable ColumnScope.() -> Unit = {
                BoardStage(
                    state = state,
                    ghost = ghost,
                    reducedEffects = reduced,
                    description = boardDescription,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                ) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) { board() }
                    Column(
                        modifier = Modifier.width(WidePanelWidth).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.CenterVertically),
                    ) {
                        InfoPanel(state, bestScore, reduced)
                        Controls(onLeft, onRight, onRotate, onSoftDrop, onHardDrop)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    InfoPanel(state, bestScore, reduced)
                    board()
                    Controls(onLeft, onRight, onRotate, onSoftDrop, onHardDrop)
                }
            }
        }
    }
    when (state.phase) {
        BlocchiPhase.Lesson -> state.lessonLevel?.let { LessonDialog(it, onDismissLesson) }
        BlocchiPhase.Paused -> PausedDialog(onResume = onTogglePause, onBack = onBack)
        BlocchiPhase.GameOver -> GameOverDialog(state, onRestart, onBack)
        BlocchiPhase.Playing -> Unit
    }
}

@Composable
private fun BoardStage(
    state: BlocchiState,
    ghost: ActivePiece?,
    reducedEffects: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val ratio = BlocchiEngine.Width.toFloat() / BlocchiEngine.Height.toFloat()
        val boardWidth = minOf(maxWidth, maxHeight * ratio)
        Box(modifier = Modifier.size(boardWidth, boardWidth / ratio).tiltedStage()) {
            BlocchiBoard(
                state = state,
                ghost = ghost,
                reducedEffects = reducedEffects,
                description = description,
            )
        }
    }
}

@Composable
private fun InfoPanel(state: BlocchiState, bestScore: Int, reducedEffects: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Stat(stringResource(R.string.blocchi_score), state.score.toString(), Modifier.weight(1f))
                    Stat(stringResource(R.string.blocchi_level), state.level.toString(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Stat(stringResource(R.string.blocchi_lines), state.lines.toString(), Modifier.weight(1f))
                    Stat(stringResource(R.string.blocchi_best), maxOf(bestScore, state.score).toString(), Modifier.weight(1f))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.blocchi_next),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BlocchiPreview(
                    type = state.next,
                    reducedEffects = reducedEffects,
                    modifier = Modifier.size(PreviewSize),
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Controls(
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onRotate: () -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RepeatButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.blocchi_left), onLeft)
        RepeatButton(Icons.AutoMirrored.Filled.RotateRight, stringResource(R.string.blocchi_rotate), onRotate, repeat = false)
        RepeatButton(Icons.Filled.KeyboardArrowDown, stringResource(R.string.blocchi_soft_drop), onSoftDrop)
        RepeatButton(Icons.Filled.VerticalAlignBottom, stringResource(R.string.blocchi_hard_drop), onHardDrop, repeat = false)
        RepeatButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.blocchi_right), onRight)
    }
}

@Composable
private fun RepeatButton(
    icon: ImageVector,
    description: String,
    onAction: () -> Unit,
    repeat: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(onAction)
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .size(ControlSize)
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick {
                    latest()
                    true
                }
            }
            .pointerInput(repeat) {
                detectTapGestures(
                    onPress = {
                        val job = scope.launch {
                            latest()
                            if (repeat) {
                                delay(RepeatDelayMillis)
                                while (true) {
                                    latest()
                                    delay(RepeatIntervalMillis)
                                }
                            }
                        }
                        try {
                            awaitRelease()
                        } finally {
                            job.cancel()
                        }
                    },
                )
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(IconSize))
        }
    }
}

@Composable
private fun LessonDialog(level: Int, onContinue: () -> Unit) {
    val lesson = BlocchiLessons.forLevel(level)
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.blocchi_lesson_heading, level - 1)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = stringResource(lesson.title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(text = stringResource(lesson.body), style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            ExpressiveButton(onClick = onContinue, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.blocchi_lesson_continue))
            }
        },
    )
}

@Composable
private fun PausedDialog(onResume: () -> Unit, onBack: () -> Unit) {
    AlertDialog(
        onDismissRequest = onResume,
        title = { Text(stringResource(R.string.blocchi_paused_title)) },
        text = { Text(stringResource(R.string.blocchi_hint)) },
        confirmButton = {
            ExpressiveButton(onClick = onResume, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.blocchi_resume))
            }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.blocchi_back))
            }
        },
    )
}

@Composable
private fun GameOverDialog(state: BlocchiState, onRestart: () -> Unit, onBack: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.blocchi_game_over_title)) },
        text = { Text(stringResource(R.string.blocchi_game_over_message, state.score, state.level)) },
        confirmButton = {
            ExpressiveButton(onClick = onRestart, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.blocchi_new_game))
            }
        },
        dismissButton = {
            ExpressiveOutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.blocchi_back))
            }
        },
    )
}

private val WideLayoutWidth = 720.dp
private val WidePanelWidth = 340.dp
private val PreviewSize = 64.dp
private val ControlSize = 56.dp
private val IconSize = 30.dp
private const val RepeatDelayMillis = 260L
private const val RepeatIntervalMillis = 75L
