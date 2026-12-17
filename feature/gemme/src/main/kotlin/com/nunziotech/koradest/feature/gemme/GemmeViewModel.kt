package com.nunziotech.koradest.feature.gemme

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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class GemmePhase { Playing, Resolving, Won, Lost }

data class GemmeState(
    val level: GemmeLevel,
    val board: List<Int>,
    val selected: Int? = null,
    val highlight: Set<Int> = emptySet(),
    val score: Int = 0,
    val movesLeft: Int = level.moves,
    val phase: GemmePhase = GemmePhase.Playing,
    val stars: Int = 0,
    val highestUnlocked: Int = 1,
    val swap: Pair<Int, Int>? = null,
    val swapToken: Int = 0,
)

@HiltViewModel
class GemmeViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val stats: GameStatsRepository,
    settings: GameSettingsRepository,
) : ViewModel() {

    private val prefs: SharedPreferences = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    private var engine = GemmeEngine(System.nanoTime())
    private var startedAtMillis = System.currentTimeMillis()
    private var resolveJob: Job? = null

    private val mutableState = MutableStateFlow(freshState(prefs.getInt(KeyHighest, 1).coerceIn(1, GemmeLevels.Count)))
    val state: StateFlow<GemmeState> = mutableState.asStateFlow()

    val reducedEffects: StateFlow<Boolean> = settings.settings
        .map { it.reducedEffects }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), settings.settings.value.reducedEffects)

    fun onCellTapped(index: Int) {
        val current = mutableState.value
        if (current.phase != GemmePhase.Playing) return
        val selected = current.selected
        when {
            selected == null -> mutableState.value = current.copy(selected = index)
            selected == index -> mutableState.value = current.copy(selected = null)
            GemmeEngine.areAdjacent(selected, index) -> attemptSwap(selected, index)
            else -> mutableState.value = current.copy(selected = index)
        }
    }

    fun onSwipe(from: Int, to: Int) {
        val current = mutableState.value
        if (current.phase != GemmePhase.Playing || !GemmeEngine.areAdjacent(from, to)) return
        attemptSwap(from, to)
    }

    fun retryLevel() = openLevel(mutableState.value.level.number)

    fun nextLevel() {
        val next = (mutableState.value.level.number + 1).coerceAtMost(GemmeLevels.Count)
        openLevel(next)
    }

    private fun openLevel(number: Int) {
        resolveJob?.cancel()
        engine = GemmeEngine(System.nanoTime())
        startedAtMillis = System.currentTimeMillis()
        mutableState.value = freshState(number)
    }

    private fun freshState(number: Int): GemmeState {
        val level = GemmeLevels.of(number)
        return GemmeState(
            level = level,
            board = engine.newBoard(level.gemTypes),
            highestUnlocked = prefs.getInt(KeyHighest, 1).coerceIn(1, GemmeLevels.Count),
        )
    }

    private fun attemptSwap(a: Int, b: Int) {
        val current = mutableState.value
        val swapped = GemmeEngine.swap(current.board, a, b)
        val first = GemmeEngine.findMatches(swapped)
        if (first.indices.isEmpty()) {
            mutableState.value = current.copy(selected = null)
            return
        }
        mutableState.value = current.copy(
            board = swapped,
            selected = null,
            movesLeft = current.movesLeft - 1,
            phase = GemmePhase.Resolving,
            swap = a to b,
            swapToken = current.swapToken + 1,
        )
        resolveJob?.cancel()
        resolveJob = viewModelScope.launch { resolve(first) }
    }

    private suspend fun resolve(initial: MatchResult) {
        var match = initial
        var cascade = 1
        while (match.indices.isNotEmpty()) {
            val before = mutableState.value
            mutableState.value = before.copy(highlight = match.indices)
            delay(HighlightMillis)
            val collapsed = engine.collapse(before.board, match.indices, before.level.gemTypes)
            mutableState.value = mutableState.value.copy(
                board = collapsed,
                highlight = emptySet(),
                score = before.score + GemmeEngine.scoreFor(match, cascade),
            )
            delay(FallMillis)
            match = GemmeEngine.findMatches(collapsed)
            cascade++
        }
        finishMove()
    }

    private fun finishMove() {
        var current = mutableState.value
        if (!GemmeEngine.hasMove(current.board)) {
            current = current.copy(board = engine.newBoard(current.level.gemTypes))
        }
        val won = current.score >= current.level.targetScore
        val lost = !won && current.movesLeft <= 0
        when {
            won -> {
                val stars = current.level.starsFor(current.score)
                val unlocked = maxOf(current.highestUnlocked, (current.level.number + 1).coerceAtMost(GemmeLevels.Count))
                saveHighest(unlocked)
                recordRound(current.score, true)
                mutableState.value = current.copy(phase = GemmePhase.Won, stars = stars, highestUnlocked = unlocked)
            }
            lost -> {
                recordRound(current.score, false)
                mutableState.value = current.copy(phase = GemmePhase.Lost)
            }
            else -> mutableState.value = current.copy(phase = GemmePhase.Playing)
        }
    }

    private fun saveHighest(level: Int) {
        prefs.edit().apply {
            putInt(KeyHighest, level)
            apply()
        }
    }

    private fun recordRound(score: Int, won: Boolean) {
        val seconds = ((System.currentTimeMillis() - startedAtMillis) / MillisPerSecond).toInt()
        stats.record(gameId = GameIds.MatchThree, score = score, won = won, playSeconds = seconds)
    }

    private companion object {
        const val PrefsName = "koradest_gemme"
        const val KeyHighest = "highest_level"
        const val StopTimeoutMillis = 5_000L
        const val HighlightMillis = 220L
        const val FallMillis = 170L
        const val MillisPerSecond = 1_000L
    }
}
