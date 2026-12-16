package com.nunziotech.koradest.feature.gioco

enum class TileBonus(val badge: String, val letterMultiplier: Int, val wordMultiplier: Int) {
    NONE("", 1, 1),
    DOUBLE_LETTER("2L", 2, 1),
    TRIPLE_LETTER("3L", 3, 1),
    DOUBLE_WORD("2W", 1, 2),
    TRIPLE_WORD("3W", 1, 3),
}

enum class LevelChallenge(val label: String, val shortRule: String) {
    CLASSIC("Sfida Classica", "Forma parole per raggiungere l'obiettivo"),
    SPEED_BLITZ("Corsa al Tempo", "Timer serrato · +5s per ogni parola da 5+ lettere"),
    THEME_HUNTER("Caccia Scuola", "Trova le parole chiave della scuola (×2,5 punti)"),
    LONG_WORDS("Parole Lunghe", "Solo parole lunghe · bonus lunghezza maggiorati"),
    COMBO_FEVER("Febbre Combo", "Catena rapida fino a ×3,0 punti!"),
    FROZEN_TILES("Ghiaccio 3D", "Spezza le tessere ghiacciate (+40 pt ciascuna)"),
    NO_HINTS("Senza Rete", "Zero indizi · +40% XP bonus!"),
    BOSS_EXAM("Esame Finale", "Livello Boss: ghiaccio, parole chiave e 2× XP!"),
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

data class GameChapter(
    val number: Int,
    val title: String,
    val subtitle: String,
)

data class GameLevel(
    val number: Int,
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val difficultyLabel: String,
    val challenge: LevelChallenge,
    val gridSize: Int,
    val timeLimitSeconds: Int,
    val minWordLength: Int,
    val targetScore: Int,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val requiredThemeWords: Int,
    val frozenTileCount: Int,
    val hintsAllowed: Int,
    val shufflesAllowed: Int,
    val themeWords: List<String>,
    val lesson: SchoolLesson,
) {
    val isBossLevel: Boolean get() = challenge == LevelChallenge.BOSS_EXAM
}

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
            totalXp >= 90_000 -> "Ministro Onorario"
            totalXp >= 60_000 -> "Leggenda della Scuola"
            totalXp >= 35_000 -> "Dirigente Illuminato"
            totalXp >= 18_000 -> "Maestro ARAN"
            totalXp >= 8_000 -> "Esperto CCNL"
            totalXp >= 3_000 -> "Docente di Ruolo"
            totalXp >= 900 -> "Supplente Esperto"
            else -> "Supplente Curioso"
        }

    val nextRankXp: Int
        get() = when {
            totalXp >= 90_000 -> 120_000
            totalXp >= 60_000 -> 90_000
            totalXp >= 35_000 -> 60_000
            totalXp >= 18_000 -> 35_000
            totalXp >= 8_000 -> 18_000
            totalXp >= 3_000 -> 8_000
            totalXp >= 900 -> 3_000
            else -> 900
        }
}
