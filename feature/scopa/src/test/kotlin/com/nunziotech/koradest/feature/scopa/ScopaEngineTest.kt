package com.nunziotech.koradest.feature.scopa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScopaEngineTest {

    private fun card(suit: Suit, rank: Int) = ScopaCard(suit, rank)

    @Test
    fun fullDeckHasForty() {
        assertEquals(40, ScopaEngine.fullDeck().toSet().size)
    }

    @Test
    fun newMatchDealsTableAndHands() {
        val state = ScopaEngine(1L, 2).newMatch()
        assertEquals(4, state.table.size)
        assertEquals(3, state.playerHand.size)
        assertEquals(3, state.cpuHand.size)
        assertEquals(40 - 10, state.deck.size)
        assertEquals(40, (state.table + state.playerHand + state.cpuHand + state.deck).toSet().size)
    }

    @Test
    fun equalRankHasPriorityOverSums() {
        val table = listOf(card(Suit.Cups, 3), card(Suit.Swords, 1), card(Suit.Clubs, 2))
        val options = ScopaEngine.captureOptions(table, card(Suit.Coins, 3))
        assertEquals(listOf(listOf(card(Suit.Cups, 3))), options)
    }

    @Test
    fun sumCaptureIsFoundWhenNoEqualRank() {
        val table = listOf(card(Suit.Cups, 3), card(Suit.Swords, 1), card(Suit.Clubs, 2))
        val options = ScopaEngine.captureOptions(table, card(Suit.Coins, 6))
        assertEquals(1, options.size)
        assertEquals(3, options.first().size)
    }

    @Test
    fun noCaptureWhenNothingMatches() {
        val table = listOf(card(Suit.Cups, 9), card(Suit.Swords, 10))
        assertTrue(ScopaEngine.captureOptions(table, card(Suit.Coins, 2)).isEmpty())
    }

    @Test
    fun invalidMoveIsIgnored() {
        val engine = ScopaEngine(2L, 2)
        val state = engine.newMatch()
        val foreign = state.cpuHand.first()
        assertEquals(state, engine.play(state, foreign, emptyList()))
    }

    @Test
    fun scopaIsAwardedWhenTableIsCleared() {
        val engine = ScopaEngine(3L, 2)
        val base = engine.newMatch()
        val state = base.copy(
            table = listOf(card(Suit.Cups, 4)),
            playerHand = listOf(card(Suit.Coins, 4), card(Suit.Swords, 9)),
            cpuHand = listOf(card(Suit.Clubs, 1), card(Suit.Clubs, 2)),
            deck = ScopaEngine.fullDeck().take(6),
            turn = Side.Player,
        )
        val next = engine.play(state, card(Suit.Coins, 4), listOf(card(Suit.Cups, 4)))
        assertEquals(1, next.playerScope)
        assertEquals(Side.Cpu, next.turn)
        assertTrue(next.lastMove?.scopa == true)
    }

    @Test
    fun settebelloAndPrimieraAreScored() {
        val player = listOf(
            card(Suit.Coins, 7), card(Suit.Cups, 7), card(Suit.Swords, 6), card(Suit.Clubs, 1),
        )
        val cpu = listOf(card(Suit.Cups, 10), card(Suit.Swords, 2))
        val score = ScopaEngine.scoreRound(player, cpu, 1, 0)
        assertEquals(Side.Player, score.settebello)
        assertEquals(Side.Player, score.cardsPoint)
        assertEquals(Side.Player, score.coinsPoint)
        assertNull(ScopaEngine.primiera(cpu))
        assertEquals(Side.Player, score.primiera)
        assertEquals(5, score.playerPoints)
        assertEquals(0, score.cpuPoints)
    }

    @Test
    fun cpuAlwaysFindsALegalMove() {
        repeat(20) { seed ->
            val engine = ScopaEngine(seed.toLong(), 1 + seed % 3)
            var state = engine.newMatch()
            var guard = 0
            while (state.phase == ScopaPhase.Playing && guard++ < 200) {
                val move = if (state.turn == Side.Cpu) {
                    engine.chooseCpuMove(state)
                } else {
                    val card = state.playerHand.first()
                    val options = ScopaEngine.captureOptions(state.table, card)
                    card to (options.firstOrNull() ?: emptyList())
                }
                val (card, chosen) = checkNotNull(move)
                state = engine.play(state, card, chosen)
            }
            assertTrue(state.phase != ScopaPhase.Playing)
            assertTrue(guard < 200)
        }
    }

    @Test
    fun levelsScaleInDifficulty() {
        assertEquals(1, ScopaLevels.of(1).aiTier)
        assertEquals(3, ScopaLevels.of(10).aiTier)
        assertEquals(ScopaLevels.Count, ScopaLevels.of(99).number)
    }
}
