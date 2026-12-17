package com.nunziotech.koradest.feature.blocchi

import kotlin.random.Random

class BlocchiEngine(seed: Long) {

    private val random = Random(seed)
    private val bag = ArrayDeque<PieceType>()

    fun newGame(): BlocchiState {
        val first = nextFromBag()
        val second = nextFromBag()
        return spawn(BlocchiState(next = second), first)
    }

    fun moveHorizontal(state: BlocchiState, dx: Int): BlocchiState {
        val piece = state.active ?: return state
        if (state.phase != BlocchiPhase.Playing) return state
        val moved = piece.copy(x = piece.x + dx)
        return if (fits(state.board, moved)) state.copy(active = moved) else state
    }

    fun rotate(state: BlocchiState): BlocchiState {
        val piece = state.active ?: return state
        if (state.phase != BlocchiPhase.Playing) return state
        val turned = piece.copy(rotation = (piece.rotation + 1) % PieceType.RotationCount)
        val kicked = KickOffsets.asSequence()
            .map { turned.copy(x = turned.x + it) }
            .firstOrNull { fits(state.board, it) }
        return if (kicked != null) state.copy(active = kicked) else state
    }

    fun softDrop(state: BlocchiState): BlocchiState {
        val piece = state.active ?: return state
        if (state.phase != BlocchiPhase.Playing) return state
        val lowered = piece.copy(y = piece.y + 1)
        return if (fits(state.board, lowered)) {
            state.copy(active = lowered, score = state.score + SoftDropPoints)
        } else {
            lock(state)
        }
    }

    fun gravityStep(state: BlocchiState): BlocchiState {
        val piece = state.active ?: return state
        if (state.phase != BlocchiPhase.Playing) return state
        val lowered = piece.copy(y = piece.y + 1)
        return if (fits(state.board, lowered)) state.copy(active = lowered) else lock(state)
    }

    fun hardDrop(state: BlocchiState): BlocchiState {
        val piece = state.active ?: return state
        if (state.phase != BlocchiPhase.Playing) return state
        val landing = landingPiece(state.board, piece)
        val distance = landing.y - piece.y
        return lock(state.copy(active = landing, score = state.score + distance * HardDropPoints))
    }

    fun dismissLesson(state: BlocchiState): BlocchiState =
        if (state.phase == BlocchiPhase.Lesson) state.copy(phase = BlocchiPhase.Playing, lessonLevel = null) else state

    fun pause(state: BlocchiState): BlocchiState =
        if (state.phase == BlocchiPhase.Playing) state.copy(phase = BlocchiPhase.Paused) else state

    fun resume(state: BlocchiState): BlocchiState =
        if (state.phase == BlocchiPhase.Paused) state.copy(phase = BlocchiPhase.Playing) else state

    private fun lock(state: BlocchiState): BlocchiState {
        val piece = state.active ?: return state
        val board = state.board.toMutableList()
        piece.cells().forEach { cell ->
            if (cell.y in 0 until Height && cell.x in 0 until Width) {
                board[cell.y * Width + cell.x] = piece.type.colorId
            }
        }
        val (clearedBoard, cleared) = clearLines(board)
        val lines = state.lines + cleared
        val level = levelFor(lines)
        val leveledUp = level > state.level
        val score = state.score + lineScore(cleared, state.level)
        val base = state.copy(
            board = clearedBoard,
            active = null,
            score = score,
            lines = lines,
            level = level,
            lastClearedLines = cleared,
            phase = if (leveledUp) BlocchiPhase.Lesson else state.phase,
            lessonLevel = if (leveledUp) level else state.lessonLevel,
        )
        val upcoming = base.next
        val following = nextFromBag()
        return spawn(base.copy(next = following), upcoming)
    }

    private fun spawn(state: BlocchiState, type: PieceType): BlocchiState {
        val cells = type.cells(0)
        val width = cells.maxOf { it.x } + 1
        val top = cells.minOf { it.y }
        val piece = ActivePiece(type, 0, (Width - width) / 2, -top)
        return if (fits(state.board, piece)) {
            state.copy(active = piece)
        } else {
            state.copy(active = piece, phase = BlocchiPhase.GameOver)
        }
    }

    private fun clearLines(board: List<Int>): Pair<List<Int>, Int> {
        val rows = (0 until Height).map { y -> board.subList(y * Width, (y + 1) * Width) }
        val remaining = rows.filterNot { row -> row.all { it != 0 } }
        val cleared = Height - remaining.size
        val padding = List(cleared) { List(Width) { 0 } }
        return (padding + remaining).flatten() to cleared
    }

    private fun nextFromBag(): PieceType {
        if (bag.isEmpty()) bag.addAll(PieceType.entries.shuffled(random))
        return bag.removeFirst()
    }

    companion object {
        const val Width = 10
        const val Height = 20
        const val LinesPerLevel = 10
        const val MaxLevel = 15
        private const val SoftDropPoints = 1
        private const val HardDropPoints = 2
        private const val BaseGravityMillis = 800L
        private const val GravityStepMillis = 55L
        private const val MinGravityMillis = 90L
        private val KickOffsets = listOf(0, -1, 1, -2, 2)
        private val LineScores = intArrayOf(0, 100, 300, 500, 800)

        fun ghost(state: BlocchiState): ActivePiece? =
            state.active?.let { landingPiece(state.board, it) }

        private fun landingPiece(board: List<Int>, piece: ActivePiece): ActivePiece {
            var current = piece
            while (true) {
                val lowered = current.copy(y = current.y + 1)
                if (!fits(board, lowered)) return current
                current = lowered
            }
        }

        fun fits(board: List<Int>, piece: ActivePiece): Boolean = piece.cells().all { cell ->
            cell.x in 0 until Width &&
                cell.y < Height &&
                (cell.y < 0 || board[cell.y * Width + cell.x] == 0)
        }

        fun levelFor(lines: Int): Int = (lines / LinesPerLevel + 1).coerceAtMost(MaxLevel)

        fun lineScore(cleared: Int, level: Int): Int = LineScores[cleared.coerceIn(0, LineScores.lastIndex)] * level

        fun gravityMillis(level: Int): Long =
            (BaseGravityMillis - (level - 1) * GravityStepMillis).coerceAtLeast(MinGravityMillis)
    }
}
