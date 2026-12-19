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
