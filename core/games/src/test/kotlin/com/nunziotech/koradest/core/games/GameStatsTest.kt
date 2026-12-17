package com.nunziotech.koradest.core.games

import org.junit.Assert.assertEquals
import org.junit.Test

class GameStatsTest {

    @Test
    fun roundsAccumulateAndRoundTripThroughEncoding() {
        val stats = GameStats("kora")
            .withRound(score = 120, won = true, playSeconds = 45, nowEpochMillis = 1_000L)
            .withRound(score = 80, won = false, playSeconds = 30, nowEpochMillis = 2_000L)

        assertEquals(2, stats.plays)
        assertEquals(1, stats.wins)
        assertEquals(120, stats.bestScore)
        assertEquals(100, stats.averageScore)
        assertEquals(50, stats.winRatePercent)
        assertEquals(75L, stats.totalPlaySeconds)
        assertEquals(stats, GameStats.decode("kora", stats.encode()))
    }

    @Test
    fun corruptedPayloadFallsBackToEmptyStats() {
        assertEquals(GameStats("kora"), GameStats.decode("kora", "1|2|x|4|5|6"))
        assertEquals(GameStats("kora"), GameStats.decode("kora", "1|2|3"))
        assertEquals(GameStats("kora"), GameStats.decode("kora", "-1|0|0|0|0|0"))
        assertEquals(GameStats("kora"), GameStats.decode("kora", null))
    }

    @Test
    fun negativeInputsAreClamped() {
        val stats = GameStats("kora").withRound(score = -50, won = false, playSeconds = -9, nowEpochMillis = 5L)
        assertEquals(0, stats.bestScore)
        assertEquals(0L, stats.totalPlaySeconds)
    }
}
