package com.nunziotech.koradest.core.coins

object CoinRules {
    const val SecondsPerCoin = 30
    const val MinRoundSeconds = 10
    const val MaxRoundSeconds = 900
    const val WinBonus = 2
    const val DailyEarnCap = 240
    const val StartingBalance = 40
    const val MaxBalance = 9_999

    fun roundReward(playSeconds: Int, won: Boolean): Int {
        if (playSeconds < MinRoundSeconds) return 0
        val counted = playSeconds.coerceAtMost(MaxRoundSeconds)
        return counted / SecondsPerCoin + if (won) WinBonus else 0
    }
}
