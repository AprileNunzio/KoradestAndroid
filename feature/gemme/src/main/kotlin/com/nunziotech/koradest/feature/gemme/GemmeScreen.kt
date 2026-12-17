package com.nunziotech.koradest.feature.gemme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ExitGuard
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
fun GemmeRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GemmeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reduced by viewModel.reducedEffects.collectAsStateWithLifecycle()
    ExitGuard(
        enabled = state.movesLeft < state.level.moves && state.phase != GemmePhase.Won && state.phase != GemmePhase.Lost,
        onExit = onBack,
    )
    GemmeScreen(
        state = state,
        reducedEffects = reduced,
        onBack = onBack,
        onTap = viewModel::onCellTapped,
        onSwipe = viewModel::onSwipe,
        onRetry = viewModel::retryLevel,
        onNext = viewModel::nextLevel,
        modifier = modifier,
    )
}

@Composable
fun GemmeScreen(
    state: GemmeState,
    reducedEffects: Boolean,
    onBack: () -> Unit,
    onTap: (Int) -> Unit,
    onSwipe: (Int, Int) -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(
        title = stringResource(R.string.gemme_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.padding(padding).fillMaxSize()) {
            val boardSize = (maxWidth - Spacing.M * 2).coerceAtMost(MaxBoardSize)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.M),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Header(state, boardSize)
                Board(state, reducedEffects, boardSize, onTap, onSwipe)
                Text(
                    text = stringResource(R.string.gemme_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = boardSize),
                )
            }
        }
    }
    when (state.phase) {
        GemmePhase.Won -> WonDialog(state, onNext, onBack)
        GemmePhase.Lost -> LostDialog(state, onRetry, onBack)
        else -> Unit
    }
}

@Composable
private fun Header(state: GemmeState, width: Dp) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.widthIn(max = width).fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.gemme_level, state.level.number),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = pluralStringResource(R.plurals.gemme_moves, state.movesLeft, state.movesLeft),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            val progress = (state.score.toFloat() / state.level.targetScore).coerceIn(0f, 1f)
            val progressLabel = stringResource(R.string.gemme_score, state.score, state.level.targetScore)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = progressLabel },
            )
            Text(text = progressLabel, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Board(
    state: GemmeState,
    reducedEffects: Boolean,
    boardSize: Dp,
    onTap: (Int) -> Unit,
    onSwipe: (Int, Int) -> Unit,
) {
    val cell = boardSize / GemmeEngine.Size
    val latestSwipe by rememberUpdatedState(onSwipe)
    val selectionColor = MaterialTheme.colorScheme.primary
    var dragFrom by remember { mutableFloatStateOf(NoCell) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    Column(
        modifier = Modifier
            .size(boardSize)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.shapes.large)
            .pointerInput(boardSize) {
                val cellPx = size.width.toFloat() / GemmeEngine.Size
                detectDragGestures(
                    onDragStart = { offset ->
                        val col = (offset.x / cellPx).toInt().coerceIn(0, GemmeEngine.Size - 1)
                        val row = (offset.y / cellPx).toInt().coerceIn(0, GemmeEngine.Size - 1)
                        dragFrom = (row * GemmeEngine.Size + col).toFloat()
                        dragX = 0f
                        dragY = 0f
                    },
                    onDragEnd = { dragFrom = NoCell },
                    onDragCancel = { dragFrom = NoCell },
                    onDrag = { change, amount ->
                        change.consume()
                        if (dragFrom == NoCell) return@detectDragGestures
                        dragX += amount.x
                        dragY += amount.y
                        val threshold = cellPx * SwipeThreshold
                        val from = dragFrom.toInt()
                        val row = from / GemmeEngine.Size
                        val col = from % GemmeEngine.Size
                        val target = when {
                            kotlin.math.abs(dragX) >= kotlin.math.abs(dragY) && dragX >= threshold && col + 1 < GemmeEngine.Size -> from + 1
                            kotlin.math.abs(dragX) >= kotlin.math.abs(dragY) && dragX <= -threshold && col > 0 -> from - 1
                            kotlin.math.abs(dragY) > kotlin.math.abs(dragX) && dragY >= threshold && row + 1 < GemmeEngine.Size -> from + GemmeEngine.Size
                            kotlin.math.abs(dragY) > kotlin.math.abs(dragX) && dragY <= -threshold && row > 0 -> from - GemmeEngine.Size
                            else -> null
                        }
                        if (target != null) {
                            dragFrom = NoCell
                            latestSwipe(from, target)
                        }
                    },
                )
            },
    ) {
        for (row in 0 until GemmeEngine.Size) {
            Row {
                for (col in 0 until GemmeEngine.Size) {
                    val index = row * GemmeEngine.Size + col
                    val gem = state.board[index]
                    val name = stringResource(gemName(gem))
                    val description = stringResource(R.string.gemme_cell, name, row + 1, col + 1)
                    Box(
                        modifier = Modifier
                            .size(cell)
                            .semantics {
                                contentDescription = description
                                selected = state.selected == index
                            }
                            .clickable(role = Role.Button) { onTap(index) },
                    ) {
                        GemView(
                            type = gem,
                            selected = state.selected == index,
                            highlighted = index in state.highlight,
                            reducedEffects = reducedEffects,
                            selectionColor = selectionColor,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

private fun gemName(type: Int): Int = when (type) {
    1 -> R.string.gemme_gem_red
    2 -> R.string.gemme_gem_blue
    3 -> R.string.gemme_gem_green
    4 -> R.string.gemme_gem_yellow
    5 -> R.string.gemme_gem_purple
    else -> R.string.gemme_gem_orange
}

@Composable
private fun Stars(count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        repeat(StarMax) { index ->
            Icon(
                imageVector = if (index < count) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun WonDialog(state: GemmeState, onNext: () -> Unit, onBack: () -> Unit) {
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
            Button(onClick = onNext, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.gemme_next_level))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.gemme_back))
            }
        },
    )
}

@Composable
private fun LostDialog(state: GemmeState, onRetry: () -> Unit, onBack: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.gemme_lost_title)) },
        text = { Text(stringResource(R.string.gemme_lost_message, state.score, state.level.targetScore)) },
        confirmButton = {
            Button(onClick = onRetry, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.gemme_retry))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.gemme_back))
            }
        },
    )
}

private val MaxBoardSize = 420.dp
private const val NoCell = -1f
private const val SwipeThreshold = 0.45f
private const val StarMax = 3
