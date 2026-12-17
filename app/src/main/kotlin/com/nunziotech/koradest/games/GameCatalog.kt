package com.nunziotech.koradest.games

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Style
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.games.GameIds
import com.nunziotech.koradest.feature.giochi.GameEntry

@Composable
internal fun rememberGameCatalog(): List<GameEntry> = remember { buildGameCatalog() }

internal fun buildGameCatalog(): List<GameEntry> = listOf(
    GameEntry(
        id = GameIds.KoraParole,
        title = R.string.game_kora_parole_title,
        description = R.string.game_kora_parole_description,
        icon = Icons.Filled.SportsEsports,
    ),
    GameEntry(
        id = GameIds.Scopa,
        title = R.string.game_scopa_title,
        description = R.string.game_scopa_description,
        icon = Icons.Filled.Style,
        available = false,
    ),
    GameEntry(
        id = GameIds.Tetris,
        title = R.string.game_blocchi_title,
        description = R.string.game_blocchi_description,
        icon = Icons.Filled.GridView,
        available = false,
    ),
    GameEntry(
        id = GameIds.MatchThree,
        title = R.string.game_gemme_title,
        description = R.string.game_gemme_description,
        icon = Icons.Filled.Diamond,
        available = false,
    ),
    GameEntry(
        id = GameIds.Tamagotchi,
        title = R.string.game_pet_title,
        description = R.string.game_pet_description,
        icon = Icons.Filled.Pets,
        available = false,
    ),
)
