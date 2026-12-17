package com.nunziotech.koradest.core.coins

data class CoinLedger(
    val balance: Int,
    val epochDay: Long,
    val earnedToday: Int,
) {
    val remainingToday: Int get() = (CoinRules.DailyEarnCap - earnedToday).coerceAtLeast(0)

    fun earn(amount: Int, today: Long): Pair<CoinLedger, Int> {
        val current = rolled(today)
        val granted = minOf(
            amount.coerceAtLeast(0),
            current.remainingToday,
            CoinRules.MaxBalance - current.balance,
        ).coerceAtLeast(0)
        if (granted == 0) return current to 0
        return current.copy(
            balance = current.balance + granted,
            earnedToday = current.earnedToday + granted,
        ) to granted
    }

    fun spend(cost: Int, today: Long): CoinLedger? {
        if (cost <= 0 || cost > balance) return null
        return rolled(today).copy(balance = balance - cost)
    }

    fun rolled(today: Long): CoinLedger =
        if (today > epochDay) copy(epochDay = today, earnedToday = 0) else this

    fun encode(): String = listOf(Version, balance, epochDay, earnedToday).joinToString(Separator)

    companion object {
        private const val Version = "v1"
        private const val Separator = "|"
        private const val FieldCount = 4

        fun starting(today: Long) = CoinLedger(CoinRules.StartingBalance, today, 0)

        fun decode(raw: String?, today: Long): CoinLedger {
            if (raw.isNullOrBlank()) return starting(today)
            val parts = raw.split(Separator)
            if (parts.size != FieldCount || parts[0] != Version) return empty(today)
            val balance = parts[1].toIntOrNull() ?: return empty(today)
            val day = parts[2].toLongOrNull() ?: return empty(today)
            val earned = parts[3].toIntOrNull() ?: return empty(today)
            if (balance !in 0..CoinRules.MaxBalance || earned !in 0..CoinRules.DailyEarnCap || day < 0L) {
                return empty(today)
            }
            return CoinLedger(balance, day, earned)
        }

        private fun empty(today: Long) = CoinLedger(0, today, 0)
    }
}
