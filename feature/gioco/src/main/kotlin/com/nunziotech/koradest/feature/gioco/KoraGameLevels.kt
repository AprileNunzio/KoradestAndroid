package com.nunziotech.koradest.feature.gioco

/**
 * Progressive 100-level Italian school campaign organized into 10 themed chapters.
 * Every level combines a distinct school law/topic with escalating difficulty and
 * rotating challenge modifiers (Speed Blitz, Theme Hunter, Frozen 3D Tiles, Combo Fever,
 * Long Words, No Hints, and Chapter Boss Exams).
 */
internal object KoraGameLevels {

    val chapters: List<GameChapter> = listOf(
        GameChapter(1, "Primi Passi & NoiPA", "Cedolino, RPD/CIA, conguagli e CU"),
        GameChapter(2, "CCNL & Orario", "Lezioni, 40+40h, ATA e diritti"),
        GameChapter(3, "GPS & Concorsi", "Punteggi, 150 preferenze e ruolo"),
        GameChapter(4, "Ferie & Legge 104", "Riposi, permessi e tutele familiari"),
        GameChapter(5, "Fisco, 730 & ISEE", "Detrazioni 19%, mutuo e doppia CU"),
        GameChapter(6, "Espero & Carriera", "Previdenza, fasce ARAN e riscatto"),
        GameChapter(7, "Salute & Famiglia", "Malattia, visite fiscali e congedi"),
        GameChapter(8, "Didattica & Inclusione", "PTOF, PEI, PDP, Carta Docente"),
        GameChapter(9, "Mobilità & Sicurezza", "Vincoli, deroghe, GDPR e vigilanza"),
        GameChapter(10, "RSU & Pensione", "Sindacato, FIS, pensione e Gran Finale"),
    )

    val all: List<GameLevel> by lazy {
        (KoraGameChapters1to5.seeds + KoraGameChapters6to10.seeds).map(::buildLevel)
    }

    private fun buildLevel(seed: LevelSeed): GameLevel {
        val n = seed.number
        val difficultyLabel = when {
            n <= 15 -> "Apprendista"
            n <= 35 -> "Esperto"
            n <= 60 -> "Maestro"
            n <= 80 -> "Dirigente"
            else -> "Leggenda"
        }

        // Grid grows from 4x4 to 5x5 from level 25+ (and on every Boss level!)
        val gridSize = when {
            seed.challenge == LevelChallenge.BOSS_EXAM -> 5
            n >= 25 -> 5
            else -> 4
        }

        // Minimum word length scales up on LONG_WORDS challenges and high levels
        val minWordLength = when {
            seed.challenge == LevelChallenge.LONG_WORDS && n >= 55 -> 4
            seed.challenge == LevelChallenge.LONG_WORDS -> 4
            n >= 70 -> 4
            else -> 3
        }

        // Progressive target score curve across 100 levels
        val baseTarget = 240 + (n - 1) * 20 + (if (seed.challenge == LevelChallenge.BOSS_EXAM) 180 else 0)
        val targetScore = (baseTarget / 10) * 10
        val twoStarScore = ((targetScore * 1.48f).toInt() / 10) * 10
        val threeStarScore = ((targetScore * 2.05f).toInt() / 10) * 10

        // Countdown timer tuned to challenge type and level tier
        val baseTime = when {
            n <= 20 -> 120
            n <= 50 -> 115
            n <= 80 -> 110
            else -> 105
        }
        val timeLimitSeconds = when (seed.challenge) {
            LevelChallenge.SPEED_BLITZ -> (baseTime - 30).coerceAtLeast(65)
            LevelChallenge.BOSS_EXAM -> baseTime + 10
            LevelChallenge.LONG_WORDS -> baseTime + 5
            else -> baseTime
        }

        val requiredThemeWords = when (seed.challenge) {
            LevelChallenge.THEME_HUNTER -> if (n >= 50) 3 else 2
            LevelChallenge.BOSS_EXAM -> if (n >= 60) 3 else 2
            else -> 0
        }

        val frozenTileCount = when (seed.challenge) {
            LevelChallenge.FROZEN_TILES -> (2 + n / 25).coerceAtMost(5)
            LevelChallenge.BOSS_EXAM -> (2 + n / 30).coerceAtMost(5)
            else -> 0
        }

        val hintsAllowed = when (seed.challenge) {
            LevelChallenge.NO_HINTS -> 0
            LevelChallenge.BOSS_EXAM -> 2
            else -> 3
        }

        val shufflesAllowed = when (seed.challenge) {
            LevelChallenge.NO_HINTS -> 1
            else -> 2
        }

        return GameLevel(
            number = n,
            chapter = seed.chapter,
            title = seed.title,
            subtitle = seed.subtitle,
            difficultyLabel = difficultyLabel,
            challenge = seed.challenge,
            gridSize = gridSize,
            timeLimitSeconds = timeLimitSeconds,
            minWordLength = minWordLength,
            targetScore = targetScore,
            twoStarScore = twoStarScore,
            threeStarScore = threeStarScore,
            requiredThemeWords = requiredThemeWords,
            frozenTileCount = frozenTileCount,
            hintsAllowed = hintsAllowed,
            shufflesAllowed = shufflesAllowed,
            themeWords = seed.themeWords,
            lesson = SchoolLesson(
                title = seed.lessonTitle,
                lawReference = seed.lawRef,
                summary = seed.summary,
                keyPoints = seed.points,
                proTip = seed.tip,
            ),
        )
    }
}
