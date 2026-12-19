package com.nunziotech.koradest.feature.giochi

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.games.GameStats

@Composable
fun GiochiRoute(
    games: List<GameEntry>,
    onOpenGame: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GiochiViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GiochiScreen(
        games = games,
        state = state,
        onOpenGame = onOpenGame,
        onOpenSettings = onOpenSettings,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun GiochiScreen(
    games: List<GameEntry>,
    state: GiochiUiState,
    onOpenGame: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(
        title = stringResource(R.string.giochi_title),
        modifier = modifier,
        onBack = onBack,
        actions = {
            ExpressiveIconButton(
                onClick = onOpenSettings,
                modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.giochi_open_settings),
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth).fillMaxWidth(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                item(key = "summary") { SummaryCard(state) }
                item(key = "games-title") {
                    GroupTitle(
                        text = stringResource(R.string.giochi_list_title),
                        modifier = Modifier.semantics { heading() },
                    )
                }
                items(games, key = { it.id }) { game ->
                    GameRow(
                        game = game,
                        stats = state.stats[game.id],
                        onOpen = { onOpenGame(game.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(state: GiochiUiState) {
    GradientCard(
        colors = Gradients.Violet,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.SportsEsports,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text(
                text = stringResource(R.string.giochi_summary_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                StatChip(pluralStringResource(R.plurals.giochi_stat_plays, state.totalPlays, state.totalPlays))
                StatChip(pluralStringResource(R.plurals.giochi_stat_wins, state.totalWins, state.totalWins))
                StatChip(pluralStringResource(R.plurals.giochi_stat_minutes, state.totalPlayMinutes, state.totalPlayMinutes))
                StatChip(pluralStringResource(R.plurals.giochi_stat_games, state.playedGames, state.playedGames))
            }
        }
    }
}

@Composable
private fun StatChip(text: String) {
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(text, color = OnGradient) },
        modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
    )
}

@Composable
private fun GameRow(game: GameEntry, stats: GameStats?, onOpen: () -> Unit) {
    val description = stringResource(game.description)
    val subtitle = when {
        !game.available -> stringResource(R.string.giochi_coming_soon_hint, description)
        stats == null || stats.plays == 0 -> description
        else -> stringResource(
            R.string.giochi_game_stats,
            description,
            stats.plays,
            stats.wins,
            stats.bestScore,
        )
    }
    ListRow(
        icon = if (game.available) game.icon else Icons.Filled.Lock,
        accent = if (game.available) Accent.PRIMARY else Accent.NEUTRAL,
        title = stringResource(game.title),
        subtitle = subtitle,
        highlight = if (game.available) null else stringResource(R.string.giochi_coming_soon),
        onClick = if (game.available) onOpen else null,
        modifier = Modifier.fillMaxWidth(),
        trailing = {
            if (game.available) Icon(Icons.Filled.ChevronRight, contentDescription = null)
        },
    )
}
