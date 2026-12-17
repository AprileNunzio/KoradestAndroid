package com.nunziotech.koradest.feature.gemme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GemmeEngineTest {

    private val size = GemmeEngine.Size

    private fun emptyBoard(): MutableList<Int> = MutableList(GemmeEngine.Cells) { index -> (index % 2) + 1 + (index / size % 2) * 2 }

    @Test
    fun freshBoardHasNoMatchesAndAtLeastOneMove() {
        repeat(25) { seed ->
            val board = GemmeEngine(seed.toLong()).newBoard(4)
            assertTrue(GemmeEngine.findMatches(board).indices.isEmpty())
            assertTrue(GemmeEngine.hasMove(board))
            assertTrue(board.all { it in 1..4 })
        }
    }

    @Test
    fun detectsHorizontalAndVerticalRunsWithBonus() {
        val board = emptyBoard()
        for (c in 0..3) board[c] = 9
        val horizontal = GemmeEngine.findMatches(board)
        assertEquals(setOf(0, 1, 2, 3), horizontal.indices)
        assertEquals(20, horizontal.bonus)

        val vertical = emptyBoard()
        for (r in 0..2) vertical[r * size + 7] = 9
        assertEquals(setOf(7, 15, 23), GemmeEngine.findMatches(vertical).indices)
    }

    @Test
    fun adjacencyAndSwap() {
        assertTrue(GemmeEngine.areAdjacent(0, 1))
        assertTrue(GemmeEngine.areAdjacent(0, size))
        assertFalse(GemmeEngine.areAdjacent(0, size + 1))
        assertFalse(GemmeEngine.areAdjacent(size - 1, size))
        val board = listOf(1, 2) + List(GemmeEngine.Cells - 2) { 3 }
        val swapped = GemmeEngine.swap(board, 0, 1)
        assertEquals(2, swapped[0])
        assertEquals(1, swapped[1])
    }

    @Test
    fun collapseDropsGemsAndRefillsFromTop() {
        val engine = GemmeEngine(11L)
        val board = MutableList(GemmeEngine.Cells) { 1 }
        board[size * (size - 1)] = 2
        board[size * (size - 2)] = 3
        val result = engine.collapse(board, setOf(size * (size - 1)), 4)
        assertEquals(3, result[size * (size - 1)])
        assertTrue(result.all { it in 1..4 })
    }

    @Test
    fun scoreGrowsWithCascade() {
        val match = MatchResult(setOf(0, 1, 2), 0)
        assertEquals(30, GemmeEngine.scoreFor(match, 1))
        assertEquals(90, GemmeEngine.scoreFor(match, 3))
    }

    @Test
    fun levelsGetHarder() {
        val first = GemmeLevels.of(1)
        val last = GemmeLevels.of(GemmeLevels.Count)
        assertTrue(last.targetScore > first.targetScore)
        assertTrue(last.gemTypes > first.gemTypes)
        assertTrue(last.moves <= first.moves)
        assertEquals(3, first.starsFor(first.targetScore * 2))
        assertEquals(0, first.starsFor(0))
        (1..GemmeLevels.Count).forEach { GemmeLessons.forLevel(it) }
    }
}
