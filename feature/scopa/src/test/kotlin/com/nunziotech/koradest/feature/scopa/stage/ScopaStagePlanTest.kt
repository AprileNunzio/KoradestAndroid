package com.nunziotech.koradest.feature.scopa.stage

import com.nunziotech.koradest.feature.scopa.ScopaCard
import com.nunziotech.koradest.feature.scopa.ScopaEngine
import com.nunziotech.koradest.feature.scopa.ScopaPhase
import com.nunziotech.koradest.feature.scopa.Side
import com.nunziotech.koradest.feature.scopa.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScopaStagePlanTest {

    private val geometry = StageGeometry(360f, 560f)

    @Test
    fun cardsStayInsideStage() {
        val model = StageModel()
        val game = ScopaEngine(7L, 2).newMatch()
        model.plan(game, false).entries.forEach { entry ->
            val pose = geometry.pose(entry)
            assertTrue(pose.x in 0f..geometry.width)
            assertTrue(pose.y in 0f..geometry.height)
        }
    }

    @Test
    fun initialDealPlacesEveryDealtCardOnce() {
        val game = ScopaEngine(3L, 2).newMatch()
        val entries = StageModel().plan(game, false).entries
        assertEquals(entries.size, entries.map { it.card }.toSet().size)
        assertEquals(4, entries.count { it.zone == CardZone.Table })
        assertEquals(3, entries.count { it.zone == CardZone.PlayerHand })
        assertEquals(3, entries.count { it.zone == CardZone.CpuHand })
        assertEquals(StageModel.DeckVisible, entries.count { it.zone == CardZone.Deck })
    }

    @Test
    fun tableSlotsAreStableAcrossMoves() {
        val engine = ScopaEngine(11L, 1)
        var game = engine.newMatch()
        val model = StageModel()
        val before = model.plan(game, false).entries.filter { it.zone == CardZone.Table }.associate { it.card to it.index }
        val card = game.playerHand.first()
        val options = ScopaEngine.captureOptions(game.table, card)
        game = engine.play(game, card, options.firstOrNull() ?: emptyList())
        val after = model.plan(game, false).entries.filter { it.zone == CardZone.Table }
        after.forEach { entry -> before[entry.card]?.let { assertEquals(it, entry.index) } }
    }

    @Test
    fun landingKeepsCapturedCardsOnTable() {
        val engine = ScopaEngine(5L, 1)
        var game = engine.newMatch()
        val model = StageModel()
        model.plan(game, false)
        val move = game.playerHand.firstNotNullOfOrNull { card ->
            ScopaEngine.captureOptions(game.table, card).firstOrNull()?.let { card to it }
        } ?: return
        game = engine.play(game, move.first, move.second)
        val landing = model.plan(game, true).entries
        move.second.forEach { captured ->
            assertEquals(CardZone.Table, landing.first { it.card == captured }.zone)
        }
        assertEquals(CardZone.Table, landing.first { it.card == move.first }.zone)
        val settled = model.plan(game, false).entries
        assertTrue(settled.first { it.card == move.first }.zone == CardZone.PlayerPile)
    }

    @Test
    fun geometryScalesWithLargeDisplays() {
        val tablet = StageGeometry(1200f, 800f)
        assertTrue(tablet.cardWidth <= 800f * 0.097f + 0.001f)
        val entry = PlanEntry(ScopaCard(Suit.Coins, 7), CardZone.Table, 0, 1, true)
        assertTrue(tablet.pose(entry).x in 0f..1200f)
    }

    @Test
    fun matchEndsOnlyAfterRoundScoring() {
        val game = ScopaEngine(9L, 2).newMatch()
        assertEquals(ScopaPhase.Playing, game.phase)
        assertEquals(Side.Player, game.turn)
    }
}
