package com.nunziotech.koradest.feature.scopa

enum class Suit { Coins, Cups, Swords, Clubs }

data class ScopaCard(val suit: Suit, val rank: Int) {
    val isSettebello: Boolean get() = suit == Suit.Coins && rank == SettebelloRank

    val primieraValue: Int
        get() = when (rank) {
            7 -> 21
            6 -> 18
            1 -> 16
            5 -> 15
            4 -> 14
            3 -> 13
            2 -> 12
            else -> 10
        }

    companion object {
        const val SettebelloRank = 7
        const val MaxRank = 10
    }
}

enum class Side { Player, Cpu }

enum class ScopaPhase { Playing, RoundOver, MatchOver }

data class RoundScore(
    val playerCards: Int,
    val cpuCards: Int,
    val playerCoins: Int,
    val cpuCoins: Int,
    val settebello: Side?,
    val primiera: Side?,
    val cardsPoint: Side?,
    val coinsPoint: Side?,
    val playerScope: Int,
    val cpuScope: Int,
    val playerPoints: Int,
    val cpuPoints: Int,
)

data class LastMove(
    val side: Side,
    val played: ScopaCard,
    val captured: List<ScopaCard>,
    val scopa: Boolean,
)

data class ScopaState(
    val deck: List<ScopaCard> = emptyList(),
    val table: List<ScopaCard> = emptyList(),
    val playerHand: List<ScopaCard> = emptyList(),
    val cpuHand: List<ScopaCard> = emptyList(),
    val playerCaptured: List<ScopaCard> = emptyList(),
    val cpuCaptured: List<ScopaCard> = emptyList(),
    val playerScope: Int = 0,
    val cpuScope: Int = 0,
    val turn: Side = Side.Player,
    val lastCapturer: Side? = null,
    val playerTotal: Int = 0,
    val cpuTotal: Int = 0,
    val round: Int = 1,
    val dealer: Side = Side.Cpu,
    val phase: ScopaPhase = ScopaPhase.Playing,
    val lastMove: LastMove? = null,
    val roundScore: RoundScore? = null,
    val targetPoints: Int = ScopaEngine.DefaultTarget,
)
