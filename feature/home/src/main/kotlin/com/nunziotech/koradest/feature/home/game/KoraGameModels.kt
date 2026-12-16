package com.nunziotech.koradest.feature.home.game

enum class TileBonus(val badge: String, val letterMultiplier: Int, val wordMultiplier: Int) {
    NONE("", 1, 1),
    DOUBLE_LETTER("2L", 2, 1),
    TRIPLE_LETTER("3L", 3, 1),
    DOUBLE_WORD("2W", 1, 2),
    TRIPLE_WORD("3W", 1, 3),
}

data class GameTile(
    val index: Int,
    val row: Int,
    val col: Int,
    val letter: Char,
    val bonus: TileBonus = TileBonus.NONE,
)

data class SchoolLesson(
    val title: String,
    val lawReference: String,
    val summary: String,
    val keyPoints: List<String>,
    val proTip: String,
)

data class GameLevel(
    val number: Int,
    val title: String,
    val subtitle: String,
    val difficultyLabel: String,
    val gridSize: Int,
    val timeLimitSeconds: Int,
    val minWordLength: Int,
    val targetScore: Int,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val themeWords: List<String>,
    val lesson: SchoolLesson,
)

data class FoundWord(
    val word: String,
    val points: Int,
    val isThemeWord: Boolean,
    val comboMultiplier: Float,
)

data class PlayerGameProgress(
    val highestUnlockedLevel: Int = 1,
    val levelStars: Map<Int, Int> = emptyMap(),
    val levelBestScores: Map<Int, Int> = emptyMap(),
    val totalXp: Int = 0,
    val totalWordsFound: Int = 0,
    val bestCombo: Int = 0,
) {
    val totalStars: Int get() = levelStars.values.sum()

    val rankTitle: String
        get() = when {
            totalXp >= 15_000 -> "Leggenda della Scuola"
            totalXp >= 9_000 -> "Dirigente Illuminato"
            totalXp >= 5_000 -> "Maestro ARAN"
            totalXp >= 2_500 -> "Esperto CCNL"
            totalXp >= 900 -> "Docente di Ruolo"
            else -> "Supplente Curioso"
        }

    val nextRankXp: Int
        get() = when {
            totalXp >= 15_000 -> 20_000
            totalXp >= 9_000 -> 15_000
            totalXp >= 5_000 -> 9_000
            totalXp >= 2_500 -> 5_000
            totalXp >= 900 -> 2_500
            else -> 900
        }
}
