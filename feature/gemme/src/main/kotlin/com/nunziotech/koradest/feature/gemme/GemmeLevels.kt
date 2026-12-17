package com.nunziotech.koradest.feature.gemme

data class GemmeLevel(
    val number: Int,
    val gemTypes: Int,
    val moves: Int,
    val targetScore: Int,
) {
    fun starsFor(score: Int): Int = when {
        score >= targetScore * ThreeStarFactor -> 3
        score >= targetScore * TwoStarFactor -> 2
        score >= targetScore -> 1
        else -> 0
    }

    private companion object {
        const val TwoStarFactor = 1.25
        const val ThreeStarFactor = 1.6
    }
}

object GemmeLevels {

    const val Count = 30

    fun of(number: Int): GemmeLevel {
        val level = number.coerceIn(1, Count)
        val types = when {
            level <= 3 -> 4
            level <= 10 -> 5
            else -> 6
        }
        val moves = (BaseMoves - level / MovesDropEvery).coerceAtLeast(MinMoves)
        val target = BaseTarget + level * TargetStep + (level / 5) * TargetJump
        return GemmeLevel(level, types, moves, target)
    }

    private const val BaseMoves = 24
    private const val MinMoves = 14
    private const val MovesDropEvery = 3
    private const val BaseTarget = 400
    private const val TargetStep = 260
    private const val TargetJump = 300
}
