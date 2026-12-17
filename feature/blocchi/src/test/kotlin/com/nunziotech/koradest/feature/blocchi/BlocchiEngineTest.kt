package com.nunziotech.koradest.feature.blocchi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlocchiEngineTest {

    private val width = BlocchiEngine.Width
    private val height = BlocchiEngine.Height

    private fun boardWithBottomRows(rows: Int, gapAt: Int? = null): List<Int> =
        List(width * height) { index ->
            val y = index / width
            val x = index % width
            if (y >= height - rows && x != gapAt) 1 else 0
        }

    @Test
    fun everyPieceHasFourCellsInAllRotations() {
        PieceType.entries.forEach { type ->
            repeat(PieceType.RotationCount) { rotation ->
                assertEquals(4, type.cells(rotation).distinct().size)
            }
        }
    }

    @Test
    fun sevenBagDealsEachPieceOncePerSevenSpawns() {
        val engine = BlocchiEngine(42L)
        var state = engine.newGame()
        val seen = mutableListOf(state.active!!.type)
        repeat(6) {
            state = engine.hardDrop(state.copy(board = List(width * height) { 0 }))
            seen += state.active!!.type
        }
        assertEquals(PieceType.entries.toSet(), seen.toSet())
    }

    @Test
    fun hardDropLandsOnFloorAndScoresDistance() {
        val engine = BlocchiEngine(1L)
        val start = engine.newGame()
        val landed = engine.hardDrop(start)
        assertTrue(landed.score > 0)
        assertTrue(landed.board.any { it != 0 })
    }

    @Test
    fun completedRowsAreClearedAndScored() {
        val engine = BlocchiEngine(7L)
        val prepared = engine.newGame().copy(
            board = boardWithBottomRows(1, gapAt = 0),
            active = ActivePiece(PieceType.Bar, 1, -2, 0),
        )
        val result = engine.hardDrop(prepared)
        assertEquals(1, result.lastClearedLines)
        assertEquals(1, result.lines)
        assertTrue(result.score >= BlocchiEngine.lineScore(1, 1))
        assertEquals(3, result.board.count { it != 0 })
    }

    @Test
    fun levelAndGravityProgressWithLines() {
        assertEquals(1, BlocchiEngine.levelFor(0))
        assertEquals(2, BlocchiEngine.levelFor(10))
        assertEquals(BlocchiEngine.MaxLevel, BlocchiEngine.levelFor(10_000))
        assertTrue(BlocchiEngine.gravityMillis(5) < BlocchiEngine.gravityMillis(1))
        assertEquals(400, BlocchiEngine.lineScore(4, 1) / 2)
        assertEquals(300, BlocchiEngine.lineScore(1, 3))
    }

    @Test
    fun rotationNearWallIsKickedInsideTheBoard() {
        val engine = BlocchiEngine(3L)
        val state = engine.newGame().copy(active = ActivePiece(PieceType.Bar, 0, -1, 5))
        val rotated = engine.rotate(state)
        assertTrue(BlocchiEngine.fits(rotated.board, rotated.active!!))
    }

    @Test
    fun stackedBoardEndsTheGame() {
        val engine = BlocchiEngine(5L)
        val blocked = List(width * height) { index -> if (index % width == 0) 0 else 1 }
        val over = engine.hardDrop(engine.newGame().copy(board = blocked))
        assertEquals(BlocchiPhase.GameOver, over.phase)
    }

    @Test
    fun lessonsCycleForEveryLevel() {
        (2..40).forEach { BlocchiLessons.forLevel(it) }
        assertEquals(BlocchiLessons.forLevel(2), BlocchiLessons.forLevel(2 + BlocchiLessons.count))
    }
}
