package com.nunziotech.koradest.feature.scopa

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.games.GameIds
import com.nunziotech.koradest.core.games.GameSettingsRepository
import com.nunziotech.koradest.core.games.GameStatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingChoice(val card: ScopaCard, val options: List<List<ScopaCard>>)

data class ScopaUiState(
    val game: ScopaState,
    val level: ScopaLevel,
    val pending: PendingChoice? = null,
    val cpuThinking: Boolean = false,
    val highestUnlocked: Int = 1,
    val reducedEffects: Boolean = false,
    val matchId: Int = 0,
)

@HiltViewModel
class ScopaViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val stats: GameStatsRepository,
    settings: GameSettingsRepository,
) : ViewModel() {

    private val prefs: SharedPreferences = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    private var engine: ScopaEngine
    private var startedAtMillis = System.currentTimeMillis()
    private var recorded = false
    private var cpuJob: Job? = null
    private var matchCounter = 0

    private val mutableState: MutableStateFlow<ScopaUiState>
    val state: StateFlow<ScopaUiState>

    init {
        val unlocked = prefs.getInt(KeyHighest, 1).coerceIn(1, ScopaLevels.Count)
        val level = ScopaLevels.of(unlocked)
        engine = ScopaEngine(System.nanoTime(), level.aiTier)
        mutableState = MutableStateFlow(
            ScopaUiState(
                game = engine.newMatch(level.targetPoints),
                level = level,
                highestUnlocked = unlocked,
                reducedEffects = settings.settings.value.reducedEffects,
            ),
        )
        state = mutableState.asStateFlow()
        viewModelScope.launch {
            settings.settings.map { it.reducedEffects }.distinctUntilChanged().collect { reduced ->
                mutableState.update { it.copy(reducedEffects = reduced) }
            }
        }
        maybeStartCpu()
    }

    fun onCardSelected(card: ScopaCard) {
        val current = mutableState.value
        val game = current.game
        if (game.phase != ScopaPhase.Playing || game.turn != Side.Player || current.cpuThinking) return
        if (card !in game.playerHand) return
        val options = ScopaEngine.captureOptions(game.table, card)
        when {
            options.isEmpty() -> applyPlayerMove(card, emptyList())
            options.size == 1 -> applyPlayerMove(card, options.first())
            else -> mutableState.value = current.copy(pending = PendingChoice(card, options))
        }
    }

    fun onOptionChosen(index: Int) {
        val pending = mutableState.value.pending ?: return
        val option = pending.options.getOrNull(index) ?: return
        applyPlayerMove(pending.card, option)
    }

    fun cancelChoice() {
        mutableState.value = mutableState.value.copy(pending = null)
    }

    fun nextRound() {
        val current = mutableState.value
        mutableState.value = current.copy(game = engine.startNextRound(current.game))
        maybeStartCpu()
    }

    fun nextLevel() = openLevel((mutableState.value.level.number + 1).coerceAtMost(ScopaLevels.Count))

    fun retryLevel() = openLevel(mutableState.value.level.number)

    private fun openLevel(number: Int) {
        cpuJob?.cancel()
        val level = ScopaLevels.of(number)
        engine = ScopaEngine(System.nanoTime(), level.aiTier)
        startedAtMillis = System.currentTimeMillis()
        recorded = false
        matchCounter += 1
        mutableState.value = ScopaUiState(
            game = engine.newMatch(level.targetPoints),
            level = level,
            highestUnlocked = prefs.getInt(KeyHighest, 1).coerceIn(1, ScopaLevels.Count),
            reducedEffects = mutableState.value.reducedEffects,
            matchId = matchCounter,
        )
        maybeStartCpu()
    }

    private fun applyPlayerMove(card: ScopaCard, chosen: List<ScopaCard>) {
        val current = mutableState.value
        val next = engine.play(current.game, card, chosen)
        mutableState.value = current.copy(game = next, pending = null)
        afterMove()
    }

    private fun afterMove() {
        val current = mutableState.value
        if (current.game.phase == ScopaPhase.MatchOver) {
            finishMatch()
        } else {
            maybeStartCpu()
        }
    }

    private fun maybeStartCpu() {
        val current = mutableState.value
        if (current.game.phase != ScopaPhase.Playing || current.game.turn != Side.Cpu) return
        mutableState.value = current.copy(cpuThinking = true)
        cpuJob?.cancel()
        cpuJob = viewModelScope.launch {
            delay(ThinkMillis)
            val now = mutableState.value
            val move = engine.chooseCpuMove(now.game)
            if (move == null) {
                mutableState.value = now.copy(cpuThinking = false)
                return@launch
            }
            mutableState.value = now.copy(game = engine.play(now.game, move.first, move.second), cpuThinking = false)
            afterMove()
        }
    }

    private fun finishMatch() {
        val current = mutableState.value
        val won = current.game.playerTotal > current.game.cpuTotal
        if (won) {
            val unlocked = maxOf(current.highestUnlocked, (current.level.number + 1).coerceAtMost(ScopaLevels.Count))
            prefs.edit().apply {
                putInt(KeyHighest, unlocked)
                apply()
            }
            mutableState.value = current.copy(highestUnlocked = unlocked)
        }
        if (!recorded) {
            recorded = true
            stats.record(
                gameId = GameIds.Scopa,
                score = current.game.playerTotal,
                won = won,
                playSeconds = ((System.currentTimeMillis() - startedAtMillis) / MillisPerSecond).toInt(),
            )
        }
    }

    private companion object {
        const val PrefsName = "koradest_scopa"
        const val KeyHighest = "highest_level"
        const val ThinkMillis = 1300L
        const val MillisPerSecond = 1_000L
    }
}
