package com.nunziotech.koradest.feature.giochi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.games.GameSettings
import com.nunziotech.koradest.core.games.GameSettingsRepository
import com.nunziotech.koradest.core.games.GameStats
import com.nunziotech.koradest.core.games.GameStatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class GiochiUiState(
    val stats: Map<String, GameStats> = emptyMap(),
    val settings: GameSettings = GameSettings(),
) {
    val totalPlays: Int get() = stats.values.sumOf { it.plays }
    val totalWins: Int get() = stats.values.sumOf { it.wins }
    val totalPlayMinutes: Int get() = (stats.values.sumOf { it.totalPlaySeconds } / SecondsPerMinute).toInt()
    val playedGames: Int get() = stats.values.count { it.plays > 0 }

    private companion object {
        const val SecondsPerMinute = 60L
    }
}

@HiltViewModel
class GiochiViewModel @Inject constructor(
    private val statsRepository: GameStatsRepository,
    private val settingsRepository: GameSettingsRepository,
) : ViewModel() {

    val state: StateFlow<GiochiUiState> = combine(
        statsRepository.stats,
        settingsRepository.settings,
    ) { stats, settings -> GiochiUiState(stats = stats, settings = settings) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(StopTimeoutMillis),
            initialValue = GiochiUiState(
                stats = statsRepository.stats.value,
                settings = settingsRepository.settings.value,
            ),
        )

    fun onRemindersChanged(enabled: Boolean) = settingsRepository.setRemindersEnabled(enabled)

    fun onReminderTimeChanged(hour: Int, minute: Int) = settingsRepository.setReminderTime(hour, minute)

    fun onReducedEffectsChanged(enabled: Boolean) = settingsRepository.setReducedEffects(enabled)

    private companion object {
        const val StopTimeoutMillis = 5_000L
    }
}
