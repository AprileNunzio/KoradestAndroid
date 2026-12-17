package com.nunziotech.koradest.feature.scopa

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ExitGuard
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.scopa.stage.ScopaStage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val LandMillis = 650L
private const val ReducedLandMillis = 200L
private const val SweepMillis = 600L
private const val BannerMillis = 1500L
private const val SparkCount = 28
private const val SparkMillis = 1000

@Composable
fun ScopaRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScopaViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ExitGuard(enabled = state.game.phase != ScopaPhase.MatchOver, onExit = onBack)
    ScopaScreen(
        state = state,
        onBack = onBack,
        onCard = viewModel::onCardSelected,
        onOption = viewModel::onOptionChosen,
        onCancelChoice = viewModel::cancelChoice,
        onNextRound = viewModel::nextRound,
        onNextLevel = viewModel::nextLevel,
        onRetry = viewModel::retryLevel,
        modifier = modifier,
    )
}

@Composable
fun ScopaScreen(
    state: ScopaUiState,
    onBack: () -> Unit,
    onCard: (ScopaCard) -> Unit,
    onOption: (Int) -> Unit,
    onCancelChoice: () -> Unit,
    onNextRound: () -> Unit,
    onNextLevel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = state.game
    val reduced = state.reducedEffects || LocalReduceMotion.current
    var settledGame by remember { mutableStateOf<ScopaState?>(null) }
    var readyGame by remember { mutableStateOf<ScopaState?>(null) }
    var banner by remember { mutableStateOf<Int?>(null) }
    val move = game.lastMove
    val capture = move != null && move.captured.isNotEmpty()
    val landing = capture && settledGame != game
    val ready = move == null || readyGame == game

    LaunchedEffect(game) {
        banner = null
        val landMillis = if (reduced) ReducedLandMillis else LandMillis
        if (capture) delay(landMillis)
        settledGame = game
        val announcement = bannerOf(move)
        banner = announcement
        delay(if (reduced) 0L else SweepMillis)
        readyGame = game
        if (announcement != null) {
            delay(BannerMillis)
            banner = null
        }
    }

    ScreenScaffold(
        title = stringResource(R.string.scopa_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Hud(state, ready)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ScopaStage(
                    game = game,
                    dealKey = state.matchId * DealKeyStride + game.round,
                    landing = landing,
                    interactive = ready && game.turn == Side.Player && !state.cpuThinking &&
                        game.phase == ScopaPhase.Playing && state.pending == null,
                    reducedEffects = reduced,
                    onCard = onCard,
                )
                banner?.let { BannerOverlay(it, game, reduced) }
            }
            Footer(game)
        }
    }
    val pending = state.pending
    if (pending != null) {
        ChoiceDialog(pending, onOption, onCancelChoice)
    }
    if (ready) {
        when (game.phase) {
            ScopaPhase.RoundOver -> RoundDialog(game, onNextRound)
            ScopaPhase.MatchOver -> MatchDialog(state, onNextLevel, onRetry, onBack)
            ScopaPhase.Playing -> Unit
        }
    }
}

private const val DealKeyStride = 1000

private fun bannerOf(move: LastMove?): Int? = when {
    move == null -> null
    move.scopa -> R.string.scopa_banner_scopa
    move.captured.isNotEmpty() && (move.captured + move.played).any { it.isSettebello } -> R.string.scopa_banner_settebello
    else -> null
}

@Composable
private fun Hud(state: ScopaUiState, ready: Boolean) {
    val game = state.game
    val cpuTurn = state.cpuThinking || game.turn == Side.Cpu
    val status = lastMoveText(game.lastMove).takeIf { ready && !cpuTurn } ?: stringResource(R.string.scopa_hint)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.scopa_level, state.level.number),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.scopa_round, game.round),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = stringResource(R.string.scopa_score_line, game.playerTotal, game.cpuTotal, game.targetPoints),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = if (cpuTurn) stringResource(R.string.scopa_cpu_turn) else stringResource(R.string.scopa_your_turn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun Footer(game: ScopaState) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.Xs)) {
        Text(
            text = stringResource(R.string.scopa_captured_line, game.playerCaptured.size, game.cpuCaptured.size),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = stringResource(R.string.scopa_scope_line, game.playerScope, game.cpuScope),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = stringResource(R.string.scopa_deck_line, game.deck.size),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun BannerOverlay(text: Int, game: ScopaState, reduced: Boolean) {
    val progress = remember(game) { Animatable(0f) }
    val sparks = remember(game) { Animatable(0f) }
    LaunchedEffect(game, reduced) {
        if (reduced) {
            progress.snapTo(1f)
            sparks.snapTo(1f)
        } else {
            progress.animateTo(1f, tween(PopMillis))
            sparks.animateTo(1f, tween(SparkMillis))
        }
    }
    val label = stringResource(text)
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (!reduced) {
            Canvas(modifier = Modifier.fillMaxSize().clearAndSetSemantics { }) {
                val t = sparks.value
                val reach = size.minDimension * 0.45f
                repeat(SparkCount) { i ->
                    val angle = (2.0 * PI * i / SparkCount).toFloat()
                    val distance = reach * t * (0.55f + 0.45f * ((i % 3) / 2f))
                    drawCircle(
                        color = SparkColors[i % SparkColors.size].copy(alpha = (1f - t).coerceIn(0f, 1f)),
                        radius = size.minDimension * 0.012f * (1f - t * 0.6f),
                        center = Offset(size.width / 2f + cos(angle) * distance, size.height / 2f + sin(angle) * distance),
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(BannerCorner),
            color = Color(0xE6101A14),
            modifier = Modifier
                .graphicsLayer {
                    val s = 0.6f + 0.4f * progress.value
                    scaleX = s
                    scaleY = s
                    alpha = progress.value
                },
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFD866),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Spacing.L, vertical = Spacing.S),
            )
        }
    }
}

private val BannerCorner = Spacing.M
private const val PopMillis = 320
private val SparkColors = listOf(Color(0xFFFFD866), Color(0xFFFF8A65), Color(0xFF81D4FA), Color(0xFFA5D6A7))
