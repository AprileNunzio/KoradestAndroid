package com.nunziotech.koradest.feature.scopa

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
internal fun ChoiceDialog(pending: PendingChoice, onOption: (Int) -> Unit, onCancel: () -> Unit) {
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
                    ExpressiveOutlinedButton(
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
            ExpressiveTextButton(onClick = onCancel, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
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
internal fun RoundDialog(game: ScopaState, onNext: () -> Unit) {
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
            ExpressiveButton(onClick = onNext, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.scopa_next_round))
            }
        },
    )
}

@Composable
internal fun MatchDialog(state: ScopaUiState, onNext: () -> Unit, onRetry: () -> Unit, onBack: () -> Unit) {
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
            ExpressiveButton(
                onClick = if (won) onNext else onRetry,
                modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Text(stringResource(if (won) R.string.scopa_next_level else R.string.scopa_retry))
            }
        },
        dismissButton = {
            ExpressiveOutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
                Text(stringResource(R.string.scopa_close))
            }
        },
    )
}

@Composable
internal fun cardName(card: ScopaCard): String = stringResource(
    R.string.scopa_card_description,
    stringResource(rankRes(card.rank)),
    stringResource(suitRes(card.suit)),
)

internal fun suitRes(suit: Suit): Int = when (suit) {
    Suit.Coins -> R.string.scopa_suit_coins
    Suit.Cups -> R.string.scopa_suit_cups
    Suit.Swords -> R.string.scopa_suit_swords
    Suit.Clubs -> R.string.scopa_suit_clubs
}

internal fun rankRes(rank: Int): Int = when (rank) {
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
internal fun lastMoveText(move: LastMove?): String? {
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
