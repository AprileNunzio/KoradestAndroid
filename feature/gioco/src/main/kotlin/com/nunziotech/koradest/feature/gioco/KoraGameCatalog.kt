package com.nunziotech.koradest.feature.gioco

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

object KoraGameCatalog {

    val chapters: List<GameChapter> = KoraGameLevels.chapters

    val levels: List<GameLevel> = KoraGameLevels.all

    val validWords: Set<String> by lazy {
        buildSet {
            levels.forEach { level ->
                level.themeWords.forEach { add(it.uppercase()) }
            }
            KoraWordBank.chunks.forEach { chunk ->
                addAll(chunk.split(' '))
            }
        }
    }

    fun letterScore(letter: Char): Int = KoraWordBank.letterScore(letter)

    fun isAdjacent(a: GameTile, b: GameTile): Boolean {
        if (a.index == b.index) return false
        return abs(a.row - b.row) <= 1 && abs(a.col - b.col) <= 1
    }

    fun isValidWord(word: String, level: GameLevel): Boolean {
        val clean = word.uppercase()
        if (clean.length < level.minWordLength) return false
        return clean in validWords
    }

    fun computeWordPoints(
        tiles: List<GameTile>,
        isThemeWord: Boolean,
        comboMultiplier: Float,
        challenge: LevelChallenge = LevelChallenge.CLASSIC,
    ): Int {
        var base = 0
        var wordMult = 1
        tiles.forEach { tile ->
            base += letterScore(tile.letter) * tile.bonus.letterMultiplier
            wordMult *= tile.bonus.wordMultiplier
        }
        val lengthBonus = when {
            tiles.size >= 8 -> 220
            tiles.size == 7 -> 150
            tiles.size == 6 -> 100
            tiles.size == 5 -> 55
            tiles.size == 4 -> 22
            else -> 0
        } * if (challenge == LevelChallenge.LONG_WORDS) 2 else 1
        val themeMult = when {
            isThemeWord && challenge == LevelChallenge.THEME_HUNTER -> 2.5f
            isThemeWord -> 2.0f
            else -> 1.0f
        }
        return ((base * wordMult + lengthBonus) * themeMult * comboMultiplier).roundToInt()
    }

    fun pickFrozenIndices(level: GameLevel, seed: Int): Set<Int> {
        if (level.frozenTileCount <= 0) return emptySet()
        val total = level.gridSize * level.gridSize
        val rng = Random(level.number * 4999 + seed * 31)
        return (0 until total).shuffled(rng).take(level.frozenTileCount).toSet()
    }

    /**
     * Generates a playable board for [level] with all unfound [priorityWords] embedded along
     * valid 8-directional adjacent paths (reusing intersecting letters where possible).
     */
    fun generateBoard(
        level: GameLevel,
        seed: Int,
        priorityWords: List<String> = level.themeWords,
    ): Pair<List<GameTile>, Map<String, List<Int>>> {
        val size = level.gridSize
        val total = size * size
        val rng = Random(level.number * 1009 + seed * 7919)
        val wordsToPlace = priorityWords
            .map { it.uppercase() }
            .distinct()

        var bestGrid = CharArray(total) { '\u0000' }
        var bestPaths = LinkedHashMap<String, List<Int>>()

        for (attempt in 0 until 12) {
            val attemptRng = Random(level.number * 1009 + seed * 7919 + attempt * 3571)
            val candidateGrid = CharArray(total) { '\u0000' }
            val candidatePaths = LinkedHashMap<String, List<Int>>()
            val orderedWords = when {
                attempt == 0 -> wordsToPlace.sortedByDescending { it.length }
                attempt == 1 -> wordsToPlace.sortedBy { it.length }
                else -> wordsToPlace.shuffled(attemptRng)
            }
            for (word in orderedWords) {
                val path = tryPlaceWord(candidateGrid, size, word, attemptRng)
                if (path != null) {
                    word.forEachIndexed { i, ch -> candidateGrid[path[i]] = ch }
                    candidatePaths[word] = path
                }
            }
            if (candidatePaths.size > bestPaths.size) {
                bestGrid = candidateGrid
                bestPaths = candidatePaths
                if (bestPaths.size == wordsToPlace.size) break
            }
        }

        // Fill remaining empty cells with Italian-weighted letters
        for (i in 0 until total) {
            if (bestGrid[i] == '\u0000') {
                bestGrid[i] = KoraWordBank.ITALIAN_FILLER_POOL[rng.nextInt(KoraWordBank.ITALIAN_FILLER_POOL.length)]
            }
        }

        // Assign strategic bonus tiles (more bonuses on higher levels for big combos)
        val bonusMap = assignBonuses(size, level.number, rng)
        val tiles = List(total) { index ->
            GameTile(
                index = index,
                row = index / size,
                col = index % size,
                letter = bestGrid[index],
                bonus = bonusMap[index] ?: TileBonus.NONE,
            )
        }
        return tiles to bestPaths
    }

    private fun tryPlaceWord(
        grid: CharArray,
        size: Int,
        word: String,
        rng: Random,
    ): List<Int>? {
        val total = size * size
        val startOrder = (0 until total).shuffled(rng)
        // Prefer starting cells that already match word[0] to maximize intersections
        val sortedStarts = startOrder.sortedByDescending { idx ->
            when (grid[idx]) {
                word[0] -> 2
                '\u0000' -> 1
                else -> 0
            }
        }
        val used = BooleanArray(total)
        val path = IntArray(word.length)

        fun dfs(pos: Int, cell: Int): Boolean {
            val existing = grid[cell]
            if (existing != '\u0000' && existing != word[pos]) return false
            used[cell] = true
            path[pos] = cell
            if (pos == word.lastIndex) return true

            val r = cell / size
            val c = cell % size
            val neighbors = ArrayList<Int>(8)
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until size && nc in 0 until size) {
                        val nIdx = nr * size + nc
                        if (!used[nIdx]) {
                            val ch = grid[nIdx]
                            if (ch == '\u0000' || ch == word[pos + 1]) {
                                neighbors.add(nIdx)
                            }
                        }
                    }
                }
            }
            neighbors.shuffle(rng)
            // Prefer intersecting existing matching letters
            neighbors.sortByDescending { if (grid[it] == word[pos + 1]) 1 else 0 }
            for (next in neighbors) {
                if (dfs(pos + 1, next)) return true
            }
            used[cell] = false
            return false
        }

        for (start in sortedStarts) {
            if (grid[start] == '\u0000' || grid[start] == word[0]) {
                used.fill(false)
                if (dfs(0, start)) {
                    return path.toList()
                }
            }
        }
        return null
    }

    private fun assignBonuses(size: Int, levelNumber: Int, rng: Random): Map<Int, TileBonus> {
        val total = size * size
        val indices = (0 until total).shuffled(rng)
        val result = HashMap<Int, TileBonus>()
        var cursor = 0
        fun put(bonus: TileBonus, count: Int) {
            repeat(count) {
                if (cursor < indices.size) {
                    result[indices[cursor++]] = bonus
                }
            }
        }
        put(TileBonus.DOUBLE_LETTER, if (size == 4) 2 else 3)
        put(TileBonus.DOUBLE_WORD, if (size == 4) 1 else 2)
        if (levelNumber >= 3) put(TileBonus.TRIPLE_LETTER, 1)
        if (levelNumber >= 6) put(TileBonus.TRIPLE_WORD, 1)
        return result
    }
}
