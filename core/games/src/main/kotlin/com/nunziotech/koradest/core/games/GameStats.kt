package com.nunziotech.koradest.core.games

data class GameStats(
    val gameId: String,
    val plays: Int = 0,
    val wins: Int = 0,
    val bestScore: Int = 0,
    val totalScore: Long = 0L,
    val totalPlaySeconds: Long = 0L,
    val lastPlayedEpochMillis: Long = 0L,
) {
    val averageScore: Int
        get() = if (plays == 0) 0 else (totalScore / plays).toInt()

    val winRatePercent: Int
        get() = if (plays == 0) 0 else (wins * 100) / plays

    fun withRound(
        score: Int,
        won: Boolean,
        playSeconds: Int,
        nowEpochMillis: Long,
    ): GameStats {
        val safeScore = score.coerceAtLeast(0)
        return copy(
            plays = plays + 1,
            wins = if (won) wins + 1 else wins,
            bestScore = maxOf(bestScore, safeScore),
            totalScore = totalScore + safeScore,
            totalPlaySeconds = totalPlaySeconds + playSeconds.coerceAtLeast(0),
            lastPlayedEpochMillis = nowEpochMillis,
        )
    }

    fun encode(): String =
        listOf(plays, wins, bestScore, totalScore, totalPlaySeconds, lastPlayedEpochMillis).joinToString(Separator)

    companion object {
        private const val Separator = "|"
        private const val FieldCount = 6

        fun decode(gameId: String, raw: String?): GameStats {
            if (raw.isNullOrBlank()) return GameStats(gameId)
            val parts = raw.split(Separator)
            if (parts.size != FieldCount) return GameStats(gameId)
            val numbers = parts.map { it.toLongOrNull() ?: return GameStats(gameId) }
            if (numbers.any { it < 0L }) return GameStats(gameId)
            return GameStats(
                gameId = gameId,
                plays = numbers[0].coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                wins = numbers[1].coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                bestScore = numbers[2].coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                totalScore = numbers[3],
                totalPlaySeconds = numbers[4],
                lastPlayedEpochMillis = numbers[5],
            )
        }
    }
}
