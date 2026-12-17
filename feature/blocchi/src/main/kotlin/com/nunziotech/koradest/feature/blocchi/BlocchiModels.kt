package com.nunziotech.koradest.feature.blocchi

data class Cell(val x: Int, val y: Int)

enum class PieceType(private val size: Int, private val rows: List<String>) {
    Bar(4, listOf("....", "XXXX", "....", "....")),
    Square(2, listOf("XX", "XX")),
    Tee(3, listOf(".X.", "XXX", "...")),
    SlideRight(3, listOf(".XX", "XX.", "...")),
    SlideLeft(3, listOf("XX.", ".XX", "...")),
    HookLeft(3, listOf("X..", "XXX", "...")),
    HookRight(3, listOf("..X", "XXX", "..."));

    private val baseCells: List<Cell> = buildList {
        rows.forEachIndexed { y, row -> row.forEachIndexed { x, ch -> if (ch == 'X') add(Cell(x, y)) } }
    }

    fun cells(rotation: Int): List<Cell> {
        var current = baseCells
        repeat(((rotation % RotationCount) + RotationCount) % RotationCount) {
            current = current.map { Cell(size - 1 - it.y, it.x) }
        }
        return current
    }

    val colorId: Int get() = ordinal + 1

    companion object {
        const val RotationCount = 4
    }
}

data class ActivePiece(
    val type: PieceType,
    val rotation: Int,
    val x: Int,
    val y: Int,
) {
    fun cells(): List<Cell> = type.cells(rotation).map { Cell(x + it.x, y + it.y) }
}

enum class BlocchiPhase { Playing, Paused, Lesson, GameOver }

data class BlocchiState(
    val board: List<Int> = List(BlocchiEngine.Width * BlocchiEngine.Height) { 0 },
    val active: ActivePiece? = null,
    val next: PieceType = PieceType.Tee,
    val score: Int = 0,
    val lines: Int = 0,
    val level: Int = 1,
    val phase: BlocchiPhase = BlocchiPhase.Playing,
    val lessonLevel: Int? = null,
    val lastClearedLines: Int = 0,
) {
    fun cellAt(x: Int, y: Int): Int = board[y * BlocchiEngine.Width + x]
}
