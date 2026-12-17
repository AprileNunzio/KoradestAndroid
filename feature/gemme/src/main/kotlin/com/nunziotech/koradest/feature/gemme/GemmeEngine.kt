package com.nunziotech.koradest.feature.gemme

import kotlin.random.Random

data class MatchResult(val indices: Set<Int>, val bonus: Int)

class GemmeEngine(seed: Long) {

    private val random = Random(seed)

    fun newBoard(types: Int): List<Int> {
        while (true) {
            val board = MutableList(Cells) { 0 }
            for (index in 0 until Cells) {
                val row = index / Size
                val col = index % Size
                val forbidden = buildSet {
                    if (col >= 2 && board[index - 1] == board[index - 2]) add(board[index - 1])
                    if (row >= 2 && board[index - Size] == board[index - 2 * Size]) add(board[index - Size])
                }
                val options = (1..types).filterNot { it in forbidden }
                board[index] = options.random(random)
            }
            if (hasMove(board)) return board
        }
    }

    fun collapse(board: List<Int>, cleared: Set<Int>, types: Int): List<Int> {
        val result = MutableList(Cells) { 0 }
        for (col in 0 until Size) {
            val kept = (Size - 1 downTo 0).map { row -> row * Size + col }
                .filterNot { it in cleared }
                .map { board[it] }
            for (row in Size - 1 downTo 0) {
                val position = Size - 1 - row
                result[row * Size + col] = if (position < kept.size) kept[position] else random.nextInt(1, types + 1)
            }
        }
        return result
    }

    companion object {
        const val Size = 8
        const val Cells = Size * Size
        private const val MinRun = 3
        private const val BonusPerExtraGem = 20
        private const val PointsPerGem = 10

        fun areAdjacent(a: Int, b: Int): Boolean {
            val rowA = a / Size
            val colA = a % Size
            val rowB = b / Size
            val colB = b % Size
            return kotlin.math.abs(rowA - rowB) + kotlin.math.abs(colA - colB) == 1
        }

        fun swap(board: List<Int>, a: Int, b: Int): List<Int> =
            board.toMutableList().also {
                val first = it[a]
                it[a] = it[b]
                it[b] = first
            }

        fun findMatches(board: List<Int>): MatchResult {
            val found = mutableSetOf<Int>()
            var bonus = 0
            for (row in 0 until Size) {
                var start = 0
                for (col in 1..Size) {
                    val sameAsPrevious = col < Size &&
                        board[row * Size + col] != 0 &&
                        board[row * Size + col] == board[row * Size + start]
                    if (!sameAsPrevious) {
                        val length = col - start
                        if (length >= MinRun && board[row * Size + start] != 0) {
                            for (c in start until col) found += row * Size + c
                            bonus += (length - MinRun) * BonusPerExtraGem
                        }
                        start = col
                    }
                }
            }
            for (col in 0 until Size) {
                var start = 0
                for (row in 1..Size) {
                    val sameAsPrevious = row < Size &&
                        board[row * Size + col] != 0 &&
                        board[row * Size + col] == board[start * Size + col]
                    if (!sameAsPrevious) {
                        val length = row - start
                        if (length >= MinRun && board[start * Size + col] != 0) {
                            for (r in start until row) found += r * Size + col
                            bonus += (length - MinRun) * BonusPerExtraGem
                        }
                        start = row
                    }
                }
            }
            return MatchResult(found, bonus)
        }

        fun hasMove(board: List<Int>): Boolean {
            for (index in 0 until Cells) {
                val row = index / Size
                val col = index % Size
                if (col + 1 < Size && findMatches(swap(board, index, index + 1)).indices.isNotEmpty()) return true
                if (row + 1 < Size && findMatches(swap(board, index, index + Size)).indices.isNotEmpty()) return true
            }
            return false
        }

        fun scoreFor(match: MatchResult, cascade: Int): Int =
            (match.indices.size * PointsPerGem + match.bonus) * cascade.coerceAtLeast(1)
    }
}
