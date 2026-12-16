package com.nunziotech.koradest.feature.home.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KoraGameCatalogTest {

    @Test
    fun allLevelsHaveValidProgressionAndLessons() {
        val levels = KoraGameCatalog.levels
        assertEquals(15, levels.size)
        levels.forEachIndexed { idx, level ->
            assertEquals(idx + 1, level.number)
            assertTrue(level.gridSize in 4..5)
            assertTrue(level.targetScore < level.twoStarScore)
            assertTrue(level.twoStarScore < level.threeStarScore)
            assertTrue(level.themeWords.isNotEmpty())
            assertTrue(level.lesson.title.isNotBlank())
            assertTrue(level.lesson.lawReference.isNotBlank())
            assertTrue(level.lesson.keyPoints.isNotEmpty())
            if (idx > 0) {
                assertTrue(
                    "Target score should increase progressively",
                    level.targetScore > levels[idx - 1].targetScore,
                )
            }
        }
    }

    @Test
    fun boardGeneratorEmbedsThemeWordsAlongAdjacentPaths() {
        KoraGameCatalog.levels.forEach { level ->
            val (tiles, paths) = KoraGameCatalog.generateBoard(level = level, seed = 42)
            assertEquals(level.gridSize * level.gridSize, tiles.size)
            assertTrue("Level ${level.number} should embed at least 3 theme words", paths.size >= 3)
            paths.forEach { (word, indices) ->
                assertEquals(word.length, indices.size)
                assertEquals(indices.size, indices.toSet().size)
                val spelled = indices.map { tiles[it].letter }.joinToString("")
                assertEquals(word, spelled)
                for (i in 0 until indices.lastIndex) {
                    assertTrue(
                        "Consecutive tiles in $word must be adjacent",
                        KoraGameCatalog.isAdjacent(tiles[indices[i]], tiles[indices[i + 1]]),
                    )
                }
            }
        }
    }

    @Test
    fun scoringAppliesBonusesThemeAndComboMultipliers() {
        val tiles = listOf(
            GameTile(0, 0, 0, 'N', TileBonus.DOUBLE_LETTER),
            GameTile(1, 0, 1, 'O', TileBonus.NONE),
            GameTile(2, 0, 2, 'I', TileBonus.NONE),
            GameTile(3, 0, 3, 'P', TileBonus.DOUBLE_WORD),
            GameTile(4, 0, 4, 'A', TileBonus.NONE),
        )
        val normal = KoraGameCatalog.computeWordPoints(tiles, isThemeWord = false, comboMultiplier = 1.0f)
        val theme = KoraGameCatalog.computeWordPoints(tiles, isThemeWord = true, comboMultiplier = 1.0f)
        val themeCombo = KoraGameCatalog.computeWordPoints(tiles, isThemeWord = true, comboMultiplier = 2.0f)
        assertTrue(normal > 0)
        assertEquals(normal * 2, theme)
        assertEquals(theme * 2, themeCombo)
    }
}
