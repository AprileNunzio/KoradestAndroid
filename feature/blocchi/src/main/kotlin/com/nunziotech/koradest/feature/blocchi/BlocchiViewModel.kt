package com.nunziotech.koradest.feature.blocchi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.games.GameIds
import com.nunziotech.koradest.core.games.GameSettingsRepository
import com.nunziotech.koradest.core.games.GameStatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class BlocchiViewModel @Inject constructor(
    private val stats: GameStatsRepository,
    settings: GameSettingsRepository,
) : ViewModel() {

    private var engine = BlocchiEngine(System.nanoTime())
    private val mutableState = MutableStateFlow(engine.newGame())
    val state: StateFlow<BlocchiState> = mutableState.asStateFlow()

    val bestScore: StateFlow<Int> = stats.stats
        .map { it[GameIds.Tetris]?.bestScore ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), stats.stats.value[GameIds.Tetris]?.bestScore ?: 0)

    val reducedEffects: StateFlow<Boolean> = settings.settings
        .map { it.reducedEffects }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), settings.settings.value.reducedEffects)

    private var loop: Job? = null
    private var playedMillis = 0L
    private var recorded = false

    init {
        startLoop()
    }

    fun moveLeft() = step { engine.moveHorizontal(it, -1) }

    fun moveRight() = step { engine.moveHorizontal(it, 1) }

    fun rotate() = step { engine.rotate(it) }

    fun softDrop() = step { engine.softDrop(it) }

    fun hardDrop() = step { engine.hardDrop(it) }

    fun togglePause() = step {
        if (it.phase == BlocchiPhase.Paused) engine.resume(it) else engine.pause(it)
    }

    fun dismissLesson() = step { engine.dismissLesson(it) }

    fun restart() {
        engine = BlocchiEngine(System.nanoTime())
        playedMillis = 0L
        recorded = false
        mutableState.value = engine.newGame()
        startLoop()
    }

    fun pauseIfPlaying() = step { engine.pause(it) }

    private inline fun step(transform: (BlocchiState) -> BlocchiState) {
        mutableState.value = transform(mutableState.value).also(::recordIfOver)
    }

    private fun recordIfOver(next: BlocchiState) {
        if (next.phase != BlocchiPhase.GameOver || recorded) return
        recorded = true
        stats.record(
            gameId = GameIds.Tetris,
            score = next.score,
            won = next.level >= WinLevel,
            playSeconds = (playedMillis / MillisPerSecond).toInt(),
        )
    }

    private fun startLoop() {
        loop?.cancel()
        loop = viewModelScope.launch {
            while (isActive) {
                val wait = BlocchiEngine.gravityMillis(mutableState.value.level)
                delay(wait)
                val current = mutableState.value
                if (current.phase != BlocchiPhase.Playing) continue
                playedMillis += wait
                step { engine.gravityStep(it) }
            }
        }
    }

    override fun onCleared() {
        val last = mutableState.value
        if (!recorded && last.score > 0) {
            recorded = true
            stats.record(
                gameId = GameIds.Tetris,
                score = last.score,
                won = false,
                playSeconds = (playedMillis / MillisPerSecond).toInt(),
            )
        }
    }

    private companion object {
        const val StopTimeoutMillis = 5_000L
        const val MillisPerSecond = 1_000L
        const val WinLevel = 2
    }
}
