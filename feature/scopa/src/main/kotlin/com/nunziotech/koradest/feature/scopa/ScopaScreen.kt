package com.nunziotech.koradest.feature.scopa

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ExitGuard
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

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
    ScreenScaffold(
        title = stringResource(R.string.scopa_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            Header(state)
            CpuHand(game.cpuHand.size)
            TableArea(game.table)
            Text(
                text = lastMoveText(game.lastMove) ?: stringResource(R.string.scopa_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (state.cpuThinking || game.turn == Side.Cpu) {
                    stringResource(R.string.scopa_cpu_turn)
                } else {
                    stringResource(R.string.scopa_your_turn)
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            PlayerHand(
                hand = game.playerHand,
                enabled = game.turn == Side.Player && !state.cpuThinking && game.phase == ScopaPhase.Playing,
                onCard = onCard,
            )
            Text(
                text = stringResource(R.string.scopa_captured_line, game.playerCaptured.size, game.cpuCaptured.size),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(R.string.scopa_scope_line, game.playerScope, game.cpuScope),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    val pending = state.pending
    if (pending != null) {
        ChoiceDialog(pending, onOption, onCancelChoice)
    }
    when (game.phase) {
        ScopaPhase.RoundOver -> RoundDialog(game, onNextRound)
        ScopaPhase.MatchOver -> MatchDialog(state, onNextLevel, onRetry, onBack)
        ScopaPhase.Playing -> Unit
    }
}

@Composable
private fun Header(state: ScopaUiState) {
    val game = state.game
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
        }
    }
}

@Composable
private fun CpuHand(count: Int) {
    val label = stringResource(R.string.scopa_cpu_hand, count)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .semantics { contentDescription = label },
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            repeat(count) { CardBack() }
        }
    }
}

@Composable
private fun TableArea(table: List<ScopaCard>) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = FeltColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(
                text = stringResource(R.string.scopa_table),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
            )
            if (table.isEmpty()) {
                Text(
                    text = stringResource(R.string.scopa_table_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.heightIn(min = CardHeight),
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    table.forEach { CardFace(it, onClick = null) }
                }
            }
        }
    }
}

@Composable
private fun PlayerHand(hand: List<ScopaCard>, enabled: Boolean, onCard: (ScopaCard) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        hand.forEach { card ->
            CardFace(card, onClick = if (enabled) ({ onCard(card) }) else null)
        }
    }
}

@Composable
private fun cardName(card: ScopaCard): String = stringResource(
    R.string.scopa_card_description,
    stringResource(rankRes(card.rank)),
    stringResource(suitRes(card.suit)),
)

@Composable
private fun CardFace(card: ScopaCard, onClick: (() -> Unit)?) {
    val description = cardName(card)
    val shape = RoundedCornerShape(CardCorner)
    val base = Modifier
        .size(CardWidth, CardHeight)
        .shadow(CardElevation, shape)
        .background(Brush.verticalGradient(listOf(Color.White, CardPaper)), shape)
        .border(BorderStroke(1.dp, CardEdge), shape)
    val interactive = if (onClick != null) {
        base.clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
    } else {
        base
    }
    Box(
        modifier = interactive
            .heightIn(min = Dimensions.MinTouchTarget)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Text(
            text = card.rank.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = suitColor(card.suit),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = Spacing.Xs, top = Spacing.Xxs)
                .clearAndSetSemantics { },
        )
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .size(SuitSize)
                .clearAndSetSemantics { },
        ) {
            drawSuit(card.suit)
        }
    }
}

@Composable
private fun CardBack() {
    val shape = RoundedCornerShape(CardCorner)
    Box(
        modifier = Modifier
            .size(CardBackWidth, CardBackHeight)
            .shadow(CardElevation, shape)
            .background(Brush.linearGradient(listOf(BackDark, BackLight)), shape)
            .border(BorderStroke(2.dp, Color.White), shape)
            .clearAndSetSemantics { },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.width / BackLines
            repeat(BackLines) { index ->
                drawLine(
                    color = Color.White.copy(alpha = BackAlpha),
                    start = Offset(index * step, 0f),
                    end = Offset(0f, index * step),
                    strokeWidth = 2f,
                )
            }
        }
    }
}

private fun DrawScope.drawSuit(suit: Suit) {
    val color = suitColor(suit)
    val w = size.width
    val h = size.height
    when (suit) {
        Suit.Coins -> {
            drawCircle(brush = Brush.radialGradient(listOf(CoinLight, CoinDark)), radius = w / 2f)
            drawCircle(color = CoinEdge, radius = w / 2f, style = Stroke(width = w * 0.06f))
            drawCircle(color = CoinEdge, radius = w * 0.28f, style = Stroke(width = w * 0.05f))
        }
        Suit.Cups -> {
            val path = Path().apply {
                moveTo(w * 0.1f, h * 0.1f)
                lineTo(w * 0.9f, h * 0.1f)
                lineTo(w * 0.7f, h * 0.55f)
                lineTo(w * 0.3f, h * 0.55f)
                close()
            }
            drawPath(path, Brush.verticalGradient(listOf(CupLight, color)))
            drawRect(color, Offset(w * 0.45f, h * 0.55f), Size(w * 0.1f, h * 0.25f))
            drawRect(color, Offset(w * 0.25f, h * 0.8f), Size(w * 0.5f, h * 0.1f))
        }
        Suit.Swords -> rotate(SwordAngle, pivot = center) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, SwordSteel)), Offset(w * 0.44f, 0f), Size(w * 0.12f, h * 0.75f))
            drawRect(color, Offset(w * 0.2f, h * 0.72f), Size(w * 0.6f, h * 0.08f))
            drawRect(color, Offset(w * 0.45f, h * 0.8f), Size(w * 0.1f, h * 0.2f))
        }
        Suit.Clubs -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(ClubLight, color)),
                topLeft = Offset(w * 0.38f, h * 0.02f),
                size = Size(w * 0.24f, h * 0.96f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.12f),
            )
            rotate(ClubAngle, pivot = center) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.38f, h * 0.1f),
                    size = Size(w * 0.24f, h * 0.8f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.12f),
                )
            }
        }
    }
}

private fun suitColor(suit: Suit): Color = when (suit) {
    Suit.Coins -> CoinEdge
    Suit.Cups -> CupRed
    Suit.Swords -> SwordBlue
    Suit.Clubs -> ClubGreen
}

private fun suitRes(suit: Suit): Int = when (suit) {
    Suit.Coins -> R.string.scopa_suit_coins
    Suit.Cups -> R.string.scopa_suit_cups
    Suit.Swords -> R.string.scopa_suit_swords
    Suit.Clubs -> R.string.scopa_suit_clubs
}

private fun rankRes(rank: Int): Int = when (rank) {
    1 -> R.string.scopa_rank_1
    2 -> R.string.scopa_rank_2
    3 -> R.string.scopa_rank_3
    4 -> R.string.scopa_rank_4
    5 -> R.string.scopa_rank_5
    6 -> R.string.scopa_rank_6
    7 -> R.string.scopa_rank_7
    8 -> R.string.scopa_rank_8
    9 -> R.string.scopa_rank_9
    else -> R.string.scopa_rank_10
}

@Composable
private fun lastMoveText(move: LastMove?): String? {
    if (move == null) return null
    val player = move.side == Side.Player
    return when {
        move.scopa -> stringResource(if (player) R.string.scopa_last_player_scopa else R.string.scopa_last_cpu_scopa)
        move.captured.isNotEmpty() -> stringResource(
            if (player) R.string.scopa_last_player_capture else R.string.scopa_last_cpu_capture,
            move.captured.size + 1,
        )
        else -> stringResource(if (player) R.string.scopa_last_player_drop else R.string.scopa_last_cpu_drop)
    }
}

@Composable
private fun ChoiceDialog(pending: PendingChoice, onOption: (Int) -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.scopa_choice_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                pending.options.forEachIndexed { index, option ->
                    val names = option.map { cardName(it) }.joinToString()
                    OutlinedButton(
                        onClick = { onOption(index) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Text(text = stringResource(R.string.scopa_choice_option, names), textAlign = TextAlign.Start)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.scopa_choice_cancel))
            }
        },
    )
}

@Composable
private fun sideName(side: Side?): String = stringResource(
    when (side) {
        Side.Player -> R.string.scopa_round_winner_player
        Side.Cpu -> R.string.scopa_round_winner_cpu
        null -> R.string.scopa_round_winner_none
    },
)

@Composable
private fun RoundDialog(game: ScopaState, onNext: () -> Unit) {
    val score = game.roundScore
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.scopa_round_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                if (score != null) {
                    Text(stringResource(R.string.scopa_round_cards, score.playerCards, score.cpuCards))
                    Text(stringResource(R.string.scopa_round_coins, score.playerCoins, score.cpuCoins))
                    Text(stringResource(R.string.scopa_round_cards_point, sideName(score.cardsPoint)))
                    Text(stringResource(R.string.scopa_round_coins_point, sideName(score.coinsPoint)))
                    Text(stringResource(R.string.scopa_round_settebello_point, sideName(score.settebello)))
                    Text(stringResource(R.string.scopa_round_primiera_point, sideName(score.primiera)))
                    Text(stringResource(R.string.scopa_round_scope, score.playerScope, score.cpuScope))
                    Text(
                        text = stringResource(R.string.scopa_round_points, score.playerPoints, score.cpuPoints),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(stringResource(R.string.scopa_round_total, game.playerTotal, game.cpuTotal))
            }
        },
        confirmButton = {
            Button(onClick = onNext, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.scopa_next_round))
            }
        },
    )
}

@Composable
private fun MatchDialog(state: ScopaUiState, onNext: () -> Unit, onRetry: () -> Unit, onBack: () -> Unit) {
    val won = state.game.playerTotal > state.game.cpuTotal
    val lesson = ScopaLessons.forLevel(state.level.number)
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(if (won) R.string.scopa_won_title else R.string.scopa_lost_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(stringResource(R.string.scopa_round_total, state.game.playerTotal, state.game.cpuTotal))
                if (won) {
                    Text(
                        text = stringResource(R.string.scopa_lesson_heading),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(lesson.title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(text = stringResource(lesson.body), style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(text = stringResource(R.string.scopa_lost_message), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = if (won) onNext else onRetry,
                modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Text(stringResource(if (won) R.string.scopa_next_level else R.string.scopa_retry))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.scopa_close))
            }
        },
    )
}

private val CardWidth = 64.dp
private val CardHeight = 96.dp
private val CardBackWidth = 44.dp
private val CardBackHeight = 66.dp
private val CardCorner = 10.dp
private val CardElevation = 4.dp
private val SuitSize = 36.dp
private const val SwordAngle = 35f
private const val ClubAngle = 90f
private const val BackLines = 12
private const val BackAlpha = 0.35f
private val FeltColor = Color(0xFF14573A)
private val CardPaper = Color(0xFFF6EBD2)
private val CardEdge = Color(0xFF8A6D3B)
private val BackDark = Color(0xFF1E3A8A)
private val BackLight = Color(0xFF3B82F6)
private val CoinLight = Color(0xFFFFE08A)
private val CoinDark = Color(0xFFC8921B)
private val CoinEdge = Color(0xFF8A5A00)
private val CupLight = Color(0xFFFF8A80)
private val CupRed = Color(0xFFB71C1C)
private val SwordSteel = Color(0xFF90A4AE)
private val SwordBlue = Color(0xFF0D47A1)
private val ClubLight = Color(0xFF81C784)
private val ClubGreen = Color(0xFF1B5E20)
