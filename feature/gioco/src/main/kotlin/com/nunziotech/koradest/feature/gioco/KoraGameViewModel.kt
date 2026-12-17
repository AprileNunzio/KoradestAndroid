package com.nunziotech.koradest.feature.gioco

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KoraGamePhase {
    LEVEL_MAP,
    PLAYING,
    VICTORY,
    TIME_UP,
}

enum class WordFeedbackKind {
    THEME_WORD,
    VALID_WORD,
    ALREADY_FOUND,
    TOO_SHORT,
    INVALID,
}

data class WordFeedback(
    val id: Long,
    val text: String,
    val subtext: String? = null,
    val kind: WordFeedbackKind,
)

data class ActiveRoundState(
    val level: GameLevel,
    val tiles: List<GameTile>,
    val embeddedPaths: Map<String, List<Int>>,
    val selectedIndices: List<Int> = emptyList(),
    val frozenIndices: Set<Int> = emptySet(),
    val foundWords: List<FoundWord> = emptyList(),
    val score: Int = 0,
    val remainingSeconds: Int = level.timeLimitSeconds,
    val comboCount: Int = 0,
    val lastWordTimestampMs: Long = 0L,
    val hintsRemaining: Int = level.hintsAllowed,
    val shufflesRemaining: Int = level.shufflesAllowed,
    val highlightedHintIndices: Set<Int> = emptySet(),
    val feedback: WordFeedback? = null,
    val boardSeed: Int = 1,
    val earnedStars: Int = 0,
    val earnedXp: Int = 0,
    val unlockedNewLesson: Boolean = false,
) {
    val currentWord: String
        get() = buildString(selectedIndices.size) {
            selectedIndices.forEach { idx ->
                tiles.getOrNull(idx)?.let { append(it.letter) }
            }
        }

    val foundWordSet: Set<String>
        get() = foundWords.mapTo(HashSet()) { it.word }

    val foundThemeWordsCount: Int
        get() = foundWords.count { it.isThemeWord }

    val themeRequirementMet: Boolean
        get() = foundThemeWordsCount >= level.requiredThemeWords

    val currentStars: Int
        get() = if (!themeRequirementMet) {
            0
        } else {
            when {
                score >= level.threeStarScore -> 3
                score >= level.twoStarScore -> 2
                score >= level.targetScore -> 1
                else -> 0
            }
        }

    val comboMultiplier: Float
        get() = if (level.challenge == LevelChallenge.COMBO_FEVER) {
            when {
                comboCount >= 5 -> 3.0f
                comboCount >= 4 -> 2.5f
                comboCount >= 3 -> 2.0f
                comboCount >= 2 -> 1.6f
                comboCount == 1 -> 1.25f
                else -> 1.0f
            }
        } else {
            when {
                comboCount >= 5 -> 2.5f
                comboCount >= 3 -> 2.0f
                comboCount >= 2 -> 1.5f
                comboCount == 1 -> 1.2f
                else -> 1.0f
            }
        }
}

data class KoraGameUiState(
    val phase: KoraGamePhase = KoraGamePhase.LEVEL_MAP,
    val progress: PlayerGameProgress = PlayerGameProgress(),
    val round: ActiveRoundState? = null,
    val selectedLessonForReview: GameLevel? = null,
)

@HiltViewModel
class KoraGameViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val gameStats: GameStatsRepository,
    settings: GameSettingsRepository,
) : ViewModel() {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        KoraGameUiState(progress = loadProgress()),
    )
    val state: StateFlow<KoraGameUiState> = _state.asStateFlow()

    val reducedEffects: StateFlow<Boolean> = settings.settings
        .map { it.reducedEffects }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), settings.settings.value.reducedEffects)

    private var timerJob: Job? = null
    private var feedbackCounter = 0L

    fun startLevel(levelNumber: Int) {
        val level = KoraGameCatalog.levels.firstOrNull { it.number == levelNumber } ?: return
        if (level.number > _state.value.progress.highestUnlockedLevel) return
        val seed = (System.currentTimeMillis() % 10_000L).toInt().coerceAtLeast(1)
        val (tiles, paths) = KoraGameCatalog.generateBoard(level = level, seed = seed)
        val frozen = KoraGameCatalog.pickFrozenIndices(level = level, seed = seed)
        _state.update {
            it.copy(
                phase = KoraGamePhase.PLAYING,
                selectedLessonForReview = null,
                round = ActiveRoundState(
                    level = level,
                    tiles = tiles,
                    embeddedPaths = paths,
                    frozenIndices = frozen,
                    remainingSeconds = level.timeLimitSeconds,
                    hintsRemaining = level.hintsAllowed,
                    shufflesRemaining = level.shufflesAllowed,
                    boardSeed = seed,
                ),
            )
        }
        startTimer()
    }

    fun returnToMap() {
        timerJob?.cancel()
        _state.update {
            it.copy(
                phase = KoraGamePhase.LEVEL_MAP,
                round = null,
            )
        }
    }

    fun pauseTimer() {
        if (_state.value.phase == KoraGamePhase.PLAYING) timerJob?.cancel()
    }

    fun resumeTimer() {
        val current = _state.value
        if (current.phase == KoraGamePhase.PLAYING && current.round != null && timerJob?.isActive != true) {
            startTimer()
        }
    }

    fun openLessonReview(level: GameLevel) {
        _state.update { it.copy(selectedLessonForReview = level) }
    }

    fun closeLessonReview() {
        _state.update { it.copy(selectedLessonForReview = null) }
    }

    fun onTileSwipeStart(tileIndex: Int) {
        _state.update { current ->
            val round = current.round ?: return@update current
            if (current.phase != KoraGamePhase.PLAYING) return@update current
            if (tileIndex !in round.tiles.indices) return@update current
            current.copy(
                round = round.copy(
                    selectedIndices = listOf(tileIndex),
                ),
            )
        }
    }

    fun onTileSwipeEnter(tileIndex: Int) {
        _state.update { current ->
            val round = current.round ?: return@update current
            if (current.phase != KoraGamePhase.PLAYING) return@update current
            if (tileIndex !in round.tiles.indices) return@update current
            val selected = round.selectedIndices
            if (selected.isEmpty()) {
                return@update current.copy(round = round.copy(selectedIndices = listOf(tileIndex)))
            }
            val lastIdx = selected.last()
            if (tileIndex == lastIdx) return@update current

            // Backtrack if player drags back to the penultimate tile
            if (selected.size >= 2 && selected[selected.lastIndex - 1] == tileIndex) {
                return@update current.copy(
                    round = round.copy(selectedIndices = selected.dropLast(1)),
                )
            }

            if (tileIndex in selected) return@update current
            val lastTile = round.tiles[lastIdx]
            val nextTile = round.tiles[tileIndex]
            if (!KoraGameCatalog.isAdjacent(lastTile, nextTile)) return@update current

            current.copy(
                round = round.copy(selectedIndices = selected + tileIndex),
            )
        }
    }

    fun onTileSwipeEnd() {
        val current = _state.value
        val round = current.round ?: return
        if (current.phase != KoraGamePhase.PLAYING) return
        val selectedIndices = round.selectedIndices
        if (selectedIndices.isEmpty()) return

        val selectedTiles = selectedIndices.mapNotNull { round.tiles.getOrNull(it) }
        val word = selectedTiles.map { it.letter }.joinToString("").uppercase()
        val level = round.level
        val now = System.currentTimeMillis()
        feedbackCounter++

        if (word.length < level.minWordLength) {
            _state.update {
                it.copy(
                    round = round.copy(
                        selectedIndices = emptyList(),
                        feedback = if (word.length >= 2) {
                            WordFeedback(
                                id = feedbackCounter,
                                text = "Minimo ${level.minWordLength} lettere",
                                kind = WordFeedbackKind.TOO_SHORT,
                            )
                        } else {
                            null
                        },
                    ),
                )
            }
            return
        }

        if (word in round.foundWordSet) {
            _state.update {
                it.copy(
                    round = round.copy(
                        selectedIndices = emptyList(),
                        feedback = WordFeedback(
                            id = feedbackCounter,
                            text = "$word già trovata",
                            kind = WordFeedbackKind.ALREADY_FOUND,
                        ),
                    ),
                )
            }
            return
        }

        val isThemeWord = level.themeWords.any { it.equals(word, ignoreCase = true) }
        val isValid = isThemeWord || KoraGameCatalog.isValidWord(word, level)
        if (!isValid) {
            _state.update {
                it.copy(
                    round = round.copy(
                        selectedIndices = emptyList(),
                        comboCount = 0,
                        feedback = WordFeedback(
                            id = feedbackCounter,
                            text = "$word non riconosciuta",
                            kind = WordFeedbackKind.INVALID,
                        ),
                    ),
                )
            }
            return
        }

        val comboWindow = if (level.challenge == LevelChallenge.COMBO_FEVER) 7_000L else COMBO_WINDOW_MS
        val nextCombo = if (round.lastWordTimestampMs > 0L && now - round.lastWordTimestampMs <= comboWindow) {
            round.comboCount + 1
        } else {
            1
        }
        val tempRound = round.copy(comboCount = nextCombo)
        val multiplier = tempRound.comboMultiplier
        val shattered = selectedIndices.filter { it in round.frozenIndices }
        val iceBonus = shattered.size * 40
        val points = KoraGameCatalog.computeWordPoints(
            tiles = selectedTiles,
            isThemeWord = isThemeWord,
            comboMultiplier = multiplier,
            challenge = level.challenge,
        ) + iceBonus

        val timeBonusSeconds = if (level.challenge == LevelChallenge.SPEED_BLITZ && word.length >= 5) 5 else 0
        val found = FoundWord(
            word = word,
            points = points,
            isThemeWord = isThemeWord,
            comboMultiplier = multiplier,
        )
        val newScore = round.score + points
        val newFoundWords = listOf(found) + round.foundWords
        val updatedRound = round.copy(
            selectedIndices = emptyList(),
            frozenIndices = round.frozenIndices - shattered.toSet(),
            foundWords = newFoundWords,
            score = newScore,
            remainingSeconds = (round.remainingSeconds + timeBonusSeconds).coerceAtMost(level.timeLimitSeconds + 30),
            comboCount = nextCombo,
            lastWordTimestampMs = now,
            highlightedHintIndices = emptySet(),
            feedback = WordFeedback(
                id = feedbackCounter,
                text = "+$points · $word",
                subtext = when {
                    shattered.isNotEmpty() -> "GHIACCIO SPEZZATO +$iceBonus!"
                    timeBonusSeconds > 0 -> "+${timeBonusSeconds}s TEMPO BONUS!"
                    isThemeWord -> "PAROLA SCUOLA BONUS!"
                    multiplier >= 1.5f -> "COMBO ×${multiplier}!"
                    else -> null
                },
                kind = if (isThemeWord || shattered.isNotEmpty()) WordFeedbackKind.THEME_WORD else WordFeedbackKind.VALID_WORD,
            ),
        )

        _state.update { it.copy(round = updatedRound) }

        // Auto-complete with instant celebration if 3 stars AND all theme words found
        val allThemeFound = level.themeWords.all { tw ->
            newFoundWords.any { it.word.equals(tw, ignoreCase = true) }
        }
        if (updatedRound.currentStars == 3 && allThemeFound && updatedRound.frozenIndices.isEmpty()) {
            finishRoundEarly()
        }
    }

    fun useHint() {
        _state.update { current ->
            val round = current.round ?: return@update current
            if (current.phase != KoraGamePhase.PLAYING || round.hintsRemaining <= 0) return@update current
            val foundSet = round.foundWordSet
            val nextThemeEntry = round.embeddedPaths.entries.firstOrNull { (word, _) ->
                word !in foundSet
            }
            if (nextThemeEntry == null) {
                feedbackCounter++
                return@update current.copy(
                    round = round.copy(
                        feedback = WordFeedback(
                            id = feedbackCounter,
                            text = "Tutte le parole tema trovate!",
                            kind = WordFeedbackKind.THEME_WORD,
                        ),
                    ),
                )
            }
            val path = nextThemeEntry.value
            val reveal = path.take(2).toSet()
            feedbackCounter++
            current.copy(
                round = round.copy(
                    hintsRemaining = round.hintsRemaining - 1,
                    highlightedHintIndices = reveal,
                    feedback = WordFeedback(
                        id = feedbackCounter,
                        text = "Indizio: inizia con \"${nextThemeEntry.key.take(2)}...\"",
                        subtext = "${nextThemeEntry.key.length} lettere",
                        kind = WordFeedbackKind.THEME_WORD,
                    ),
                ),
            )
        }
    }

    fun shuffleBoard() {
        _state.update { current ->
            val round = current.round ?: return@update current
            if (current.phase != KoraGamePhase.PLAYING || round.shufflesRemaining <= 0) return@update current
            val unfoundThemeWords = round.level.themeWords.filter { it.uppercase() !in round.foundWordSet }
            val nextSeed = round.boardSeed + 37
            val (tiles, paths) = KoraGameCatalog.generateBoard(
                level = round.level,
                seed = nextSeed,
                priorityWords = unfoundThemeWords.ifEmpty { round.level.themeWords },
            )
            feedbackCounter++
            current.copy(
                round = round.copy(
                    tiles = tiles,
                    embeddedPaths = paths,
                    selectedIndices = emptyList(),
                    shufflesRemaining = round.shufflesRemaining - 1,
                    highlightedHintIndices = emptySet(),
                    boardSeed = nextSeed,
                    feedback = WordFeedback(
                        id = feedbackCounter,
                        text = "Griglia mescolata!",
                        kind = WordFeedbackKind.VALID_WORD,
                    ),
                ),
            )
        }
    }

    fun finishRoundEarly() {
        val current = _state.value
        val round = current.round ?: return
        if (current.phase != KoraGamePhase.PLAYING) return
        concludeRound(round)
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val current = _state.value
                val round = current.round ?: break
                if (current.phase != KoraGamePhase.PLAYING) break
                val nextSeconds = round.remainingSeconds - 1
                if (nextSeconds <= 0) {
                    concludeRound(round.copy(remainingSeconds = 0))
                    break
                } else {
                    _state.update { state ->
                        val active = state.round ?: return@update state
                        state.copy(round = active.copy(remainingSeconds = nextSeconds))
                    }
                }
            }
        }
    }

    private fun concludeRound(round: ActiveRoundState) {
        timerJob?.cancel()
        val stars = round.currentStars
        val passed = stars >= 1
        val currentProgress = _state.value.progress
        gameStats.record(
            gameId = GameIds.KoraParole,
            score = round.score,
            won = passed,
            playSeconds = round.level.timeLimitSeconds - round.remainingSeconds,
        )

        if (!passed) {
            _state.update {
                it.copy(
                    phase = KoraGamePhase.TIME_UP,
                    round = round.copy(selectedIndices = emptyList(), earnedStars = 0, earnedXp = 0),
                )
            }
            return
        }

        val timeBonusXp = round.remainingSeconds * 3
        val starBonusXp = stars * 120
        val themeBonusXp = round.foundThemeWordsCount * 45
        val baseXp = (round.score / 2) + timeBonusXp + starBonusXp + themeBonusXp
        val challengeXpMult = when (round.level.challenge) {
            LevelChallenge.BOSS_EXAM -> 2.0f
            LevelChallenge.NO_HINTS -> 1.4f
            else -> 1.0f
        }
        val earnedXp = (baseXp * challengeXpMult).toInt()

        val prevStars = currentProgress.levelStars[round.level.number] ?: 0
        val unlockedNewLesson = prevStars == 0
        val nextUnlockedLevel = (round.level.number + 1)
            .coerceAtMost(KoraGameCatalog.levels.size)
            .coerceAtLeast(currentProgress.highestUnlockedLevel)

        val updatedProgress = currentProgress.copy(
            highestUnlockedLevel = nextUnlockedLevel,
            levelStars = currentProgress.levelStars + (round.level.number to maxOf(prevStars, stars)),
            levelBestScores = currentProgress.levelBestScores + (
                round.level.number to maxOf(currentProgress.levelBestScores[round.level.number] ?: 0, round.score)
            ),
            totalXp = currentProgress.totalXp + earnedXp,
            totalWordsFound = currentProgress.totalWordsFound + round.foundWords.size,
            bestCombo = maxOf(currentProgress.bestCombo, round.comboCount),
        )
        saveProgress(updatedProgress)

        _state.update {
            it.copy(
                phase = KoraGamePhase.VICTORY,
                progress = updatedProgress,
                round = round.copy(
                    selectedIndices = emptyList(),
                    earnedStars = stars,
                    earnedXp = earnedXp,
                    unlockedNewLesson = unlockedNewLesson,
                ),
            )
        }
    }

    private fun loadProgress(): PlayerGameProgress {
        val highest = prefs.getInt(KEY_HIGHEST_LEVEL, 1).coerceIn(1, KoraGameCatalog.levels.size)
        val totalXp = prefs.getInt(KEY_TOTAL_XP, 0)
        val totalWords = prefs.getInt(KEY_TOTAL_WORDS, 0)
        val bestCombo = prefs.getInt(KEY_BEST_COMBO, 0)
        val stars = buildMap {
            KoraGameCatalog.levels.forEach { lvl ->
                val s = prefs.getInt("level_stars_${lvl.number}", 0)
                if (s > 0) put(lvl.number, s)
            }
        }
        val scores = buildMap {
            KoraGameCatalog.levels.forEach { lvl ->
                val sc = prefs.getInt("level_best_${lvl.number}", 0)
                if (sc > 0) put(lvl.number, sc)
            }
        }
        return PlayerGameProgress(
            highestUnlockedLevel = highest,
            levelStars = stars,
            levelBestScores = scores,
            totalXp = totalXp,
            totalWordsFound = totalWords,
            bestCombo = bestCombo,
        )
    }

    private fun saveProgress(progress: PlayerGameProgress) {
        prefs.edit().apply {
            putInt(KEY_HIGHEST_LEVEL, progress.highestUnlockedLevel)
            putInt(KEY_TOTAL_XP, progress.totalXp)
            putInt(KEY_TOTAL_WORDS, progress.totalWordsFound)
            putInt(KEY_BEST_COMBO, progress.bestCombo)
            progress.levelStars.forEach { (lvl, s) -> putInt("level_stars_$lvl", s) }
            progress.levelBestScores.forEach { (lvl, sc) -> putInt("level_best_$lvl", sc) }
            apply()
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
    }

    companion object {
        private const val PREFS_NAME = "koradest_kora_lexicon_game"
        private const val KEY_HIGHEST_LEVEL = "highest_unlocked_level"
        private const val KEY_TOTAL_XP = "total_xp"
        private const val KEY_TOTAL_WORDS = "total_words_found"
        private const val KEY_BEST_COMBO = "best_combo"
        private const val COMBO_WINDOW_MS = 8_500L
    }
}
