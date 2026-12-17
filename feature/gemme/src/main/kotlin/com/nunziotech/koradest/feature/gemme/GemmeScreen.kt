package com.nunziotech.koradest.feature.gemme

import androidx.compose.animation.core.Animatable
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
    val reduced = reducedEffects || LocalReduceMotion.current
    ScreenScaffold(
        title = stringResource(R.string.gemme_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = Spacing.S, vertical = Spacing.Xs),
        ) {
            val wide = maxWidth > maxHeight && maxWidth >= WideLayoutWidth
            if (wide) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    BoardStage(state, reduced, onTap, onSwipe, Modifier.weight(1f).fillMaxHeight())
                    Column(
                        modifier = Modifier.width(WidePanelWidth).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.CenterVertically),
                    ) {
                        Header(state)
                        Hint()
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    Header(state)
                    BoardStage(state, reduced, onTap, onSwipe, Modifier.weight(1f).fillMaxWidth())
                    Hint()
                }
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
private fun Hint() {
    Text(
        text = stringResource(R.string.gemme_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = HintMaxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun Header(state: GemmeState) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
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
private fun BoardStage(
    state: GemmeState,
    reducedEffects: Boolean,
    onTap: (Int) -> Unit,
    onSwipe: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        Box(modifier = Modifier.size(side).tiltedStage(degrees = TiltDegrees)) {
            Board(state, reducedEffects, side, onTap, onSwipe)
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
            .drawBehind { drawWell(reducedEffects) }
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
                        val horizontal = abs(dragX) >= abs(dragY)
                        val target = when {
                            horizontal && dragX >= threshold && col + 1 < GemmeEngine.Size -> from + 1
                            horizontal && dragX <= -threshold && col > 0 -> from - 1
                            !horizontal && dragY >= threshold && row + 1 < GemmeEngine.Size -> from + GemmeEngine.Size
                            !horizontal && dragY <= -threshold && row > 0 -> from - GemmeEngine.Size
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
                    val partner = state.swap?.let { (a, b) ->
                        when (index) {
                            a -> b
                            b -> a
                            else -> null
                        }
                    }
                    GemCell(
                        type = gem,
                        index = index,
                        partner = partner,
                        swapToken = state.swapToken,
                        selected = state.selected == index,
                        highlighted = index in state.highlight,
                        reducedEffects = reducedEffects,
                        selectionColor = selectionColor,
                        modifier = Modifier
                            .size(cell)
                            .semantics {
                                contentDescription = description
                                selected = state.selected == index
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) { onTap(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GemCell(
    type: Int,
    index: Int,
    partner: Int?,
    swapToken: Int,
    selected: Boolean,
    highlighted: Boolean,
    reducedEffects: Boolean,
    selectionColor: Color,
    modifier: Modifier = Modifier,
) {
    val shiftX = remember { Animatable(0f) }
    val shiftY = remember { Animatable(0f) }
    val tracker = remember { CellTracker(type) }
    val emphasis by animateFloatAsState(
        targetValue = when {
            reducedEffects -> 1f
            highlighted -> HighlightScale
            selected -> SelectedScale
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "gemEmphasis",
    )

    LaunchedEffect(type) {
        val previous = tracker.type
        tracker.type = type
        if (type == previous || type == 0 || reducedEffects) {
            shiftX.snapTo(0f)
            shiftY.snapTo(0f)
            return@LaunchedEffect
        }
        val swapped = partner != null && swapToken != tracker.handledToken
        if (swapped && partner != null) {
            tracker.handledToken = swapToken
            val size = GemmeEngine.Size
            shiftX.snapTo(((partner % size) - (index % size)).toFloat())
            shiftY.snapTo(((partner / size) - (index / size)).toFloat())
            launch { shiftX.animateTo(0f, tween(SwapMillis, easing = FastOutSlowInEasing)) }
            shiftY.animateTo(0f, tween(SwapMillis, easing = FastOutSlowInEasing))
        } else {
            shiftX.snapTo(0f)
            shiftY.snapTo(-FallCells)
            shiftY.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    Box(modifier = modifier) {
        GemView(
            type = type,
            selected = selected,
            highlighted = highlighted,
            reducedEffects = reducedEffects,
            selectionColor = selectionColor,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = shiftX.value * size.width
                    translationY = shiftY.value * size.height
                    scaleX = emphasis
                    scaleY = emphasis
                },
        )
    }
}

private class CellTracker(var type: Int) {
    var handledToken: Int = 0
}

private fun DrawScope.drawWell(flat: Boolean) {
    val corner = size.width * WellCorner
    drawSoftShadow(
        topLeft = Offset(size.width * 0.02f, size.width * 0.05f),
        size = size,
        cornerRadius = corner,
        soft = !flat,
        alpha = 0.14f,
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(WellTop, WellBottom)),
        size = size,
        cornerRadius = CornerRadius(corner),
    )
    val cell = size.width / GemmeEngine.Size
    for (row in 0 until GemmeEngine.Size) {
        for (col in 0 until GemmeEngine.Size) {
            if ((row + col) % 2 == 0) {
                drawRect(
                    color = Color.White.copy(alpha = if (flat) 0.1f else 0.05f),
                    topLeft = Offset(col * cell, row * cell),
                    size = Size(cell, cell),
                )
            }
        }
    }
    drawRoundRect(
        color = WellTop.lighten(0.35f),
        size = size,
        cornerRadius = CornerRadius(corner),
        style = Stroke(width = cell * 0.08f),
    )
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

private val WideLayoutWidth = 720.dp
private val WidePanelWidth = 320.dp
private val WellTop = Color(0xFF2A1B4D)
private val WellBottom = Color(0xFF120A26)
private const val WellCorner = 0.04f
private const val TiltDegrees = 14f
private const val HintMaxLines = 3
private const val HighlightScale = 1.22f
private const val SelectedScale = 1.12f
private const val SwapMillis = 160
private const val FallCells = 1.6f
private const val NoCell = -1f
private const val SwipeThreshold = 0.45f
private const val StarMax = 3
