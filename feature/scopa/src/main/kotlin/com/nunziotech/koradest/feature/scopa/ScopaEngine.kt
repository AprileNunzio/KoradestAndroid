package com.nunziotech.koradest.feature.scopa

import kotlin.random.Random

class ScopaEngine(seed: Long, private val aiTier: Int) {

    private val random = Random(seed)

    fun newMatch(target: Int = DefaultTarget): ScopaState = deal(
        ScopaState(targetPoints = target, dealer = Side.Cpu),
        freshDeck = true,
    )

    fun play(state: ScopaState, card: ScopaCard, chosen: List<ScopaCard>): ScopaState {
        if (state.phase != ScopaPhase.Playing) return state
        val side = state.turn
        val hand = if (side == Side.Player) state.playerHand else state.cpuHand
        if (card !in hand) return state
        val options = captureOptions(state.table, card)
        if (options.isNotEmpty() && chosen !in options) return state
        if (options.isEmpty() && chosen.isNotEmpty()) return state

        val newHand = hand - card
        var table = state.table
        var playerCaptured = state.playerCaptured
        var cpuCaptured = state.cpuCaptured
        var playerScope = state.playerScope
        var cpuScope = state.cpuScope
        var lastCapturer = state.lastCapturer
        var scopa = false

        if (chosen.isNotEmpty()) {
            table = table - chosen.toSet()
            val gained = chosen + card
            if (side == Side.Player) playerCaptured = playerCaptured + gained else cpuCaptured = cpuCaptured + gained
            lastCapturer = side
            val lastPlayOfRound = state.deck.isEmpty() && newHand.isEmpty() &&
                (if (side == Side.Player) state.cpuHand else state.playerHand).isEmpty()
            if (table.isEmpty() && !lastPlayOfRound) {
                scopa = true
                if (side == Side.Player) playerScope++ else cpuScope++
            }
        } else {
            table = table + card
        }

        val next = state.copy(
            table = table,
            playerHand = if (side == Side.Player) newHand else state.playerHand,
            cpuHand = if (side == Side.Cpu) newHand else state.cpuHand,
            playerCaptured = playerCaptured,
            cpuCaptured = cpuCaptured,
            playerScope = playerScope,
            cpuScope = cpuScope,
            lastCapturer = lastCapturer,
            turn = if (side == Side.Player) Side.Cpu else Side.Player,
            lastMove = LastMove(side, card, chosen, scopa),
        )
        return advance(next)
    }

    fun startNextRound(state: ScopaState): ScopaState {
        if (state.phase != ScopaPhase.RoundOver) return state
        val cleared = state.copy(
            table = emptyList(),
            playerCaptured = emptyList(),
            cpuCaptured = emptyList(),
            playerScope = 0,
            cpuScope = 0,
            lastCapturer = null,
            lastMove = null,
            roundScore = null,
            round = state.round + 1,
            dealer = other(state.dealer),
            phase = ScopaPhase.Playing,
        )
        return deal(cleared, freshDeck = true)
    }

    fun chooseCpuMove(state: ScopaState): Pair<ScopaCard, List<ScopaCard>>? {
        if (state.phase != ScopaPhase.Playing || state.turn != Side.Cpu || state.cpuHand.isEmpty()) return null
        val moves = state.cpuHand.flatMap { card ->
            val options = captureOptions(state.table, card)
            if (options.isEmpty()) listOf(card to emptyList<ScopaCard>()) else options.map { card to it }
        }
        if (aiTier <= 1) return moves.random(random)
        return moves.maxByOrNull { (card, chosen) -> evaluate(state, card, chosen) }
    }

    private fun evaluate(state: ScopaState, card: ScopaCard, chosen: List<ScopaCard>): Int {
        var score = 0
        if (chosen.isNotEmpty()) {
            val gained = chosen + card
            score += gained.size * CardPoints
            score += gained.count { it.suit == Suit.Coins } * CoinPoints
            if (gained.any { it.isSettebello }) score += SettebelloPoints
            score += gained.count { it.rank == ScopaCard.SettebelloRank } * SevenPoints
            val remaining = state.table - chosen.toSet()
            val lastPlay = state.deck.isEmpty() && state.cpuHand.size == 1 && state.playerHand.isEmpty()
            if (remaining.isEmpty() && !lastPlay) score += ScopaPoints
        } else {
            if (card.isSettebello) score -= SettebelloLoss
            if (card.rank == ScopaCard.SettebelloRank) score -= SevenLoss
            if (card.suit == Suit.Coins) score -= CoinLoss
            score -= card.rank
            if (aiTier >= 3) {
                val tableAfter = state.table + card
                if (tableAfter.sumOf { it.rank } <= ScopaCard.MaxRank) score -= ScopaRisk
            }
        }
        return score
    }

    private fun advance(state: ScopaState): ScopaState {
        if (state.playerHand.isNotEmpty() || state.cpuHand.isNotEmpty()) return state
        if (state.deck.isNotEmpty()) return dealHands(state)
        return finishRound(state)
    }

    private fun deal(state: ScopaState, freshDeck: Boolean): ScopaState {
        val deck = if (freshDeck) fullDeck().shuffled(random) else state.deck
        val table = deck.take(TableCards)
        val remaining = deck.drop(TableCards)
        val first = if (state.dealer == Side.Cpu) Side.Player else Side.Cpu
        return dealHands(state.copy(deck = remaining, table = table, turn = first))
    }

    private fun dealHands(state: ScopaState): ScopaState {
        val playerHand = state.deck.take(HandSize)
        val cpuHand = state.deck.drop(HandSize).take(HandSize)
        return state.copy(
            deck = state.deck.drop(HandSize * 2),
            playerHand = playerHand,
            cpuHand = cpuHand,
        )
    }

    private fun finishRound(state: ScopaState): ScopaState {
        var playerCaptured = state.playerCaptured
        var cpuCaptured = state.cpuCaptured
        if (state.lastCapturer == Side.Cpu) cpuCaptured = cpuCaptured + state.table else playerCaptured = playerCaptured + state.table
        val score = scoreRound(playerCaptured, cpuCaptured, state.playerScope, state.cpuScope)
        val playerTotal = state.playerTotal + score.playerPoints
        val cpuTotal = state.cpuTotal + score.cpuPoints
        val over = (playerTotal >= state.targetPoints || cpuTotal >= state.targetPoints) && playerTotal != cpuTotal
        return state.copy(
            table = emptyList(),
            playerCaptured = playerCaptured,
            cpuCaptured = cpuCaptured,
            playerTotal = playerTotal,
            cpuTotal = cpuTotal,
            roundScore = score,
            phase = if (over) ScopaPhase.MatchOver else ScopaPhase.RoundOver,
        )
    }

    companion object {
        const val DefaultTarget = 11
        private const val HandSize = 3
        private const val TableCards = 4
        private const val CardPoints = 3
        private const val CoinPoints = 8
        private const val SettebelloPoints = 60
        private const val SevenPoints = 6
        private const val ScopaPoints = 100
        private const val SettebelloLoss = 200
        private const val SevenLoss = 30
        private const val CoinLoss = 10
        private const val ScopaRisk = 40

        fun fullDeck(): List<ScopaCard> = Suit.entries.flatMap { suit ->
            (1..ScopaCard.MaxRank).map { ScopaCard(suit, it) }
        }

        fun other(side: Side): Side = if (side == Side.Player) Side.Cpu else Side.Player

        fun captureOptions(table: List<ScopaCard>, card: ScopaCard): List<List<ScopaCard>> {
            val equal = table.filter { it.rank == card.rank }
            if (equal.isNotEmpty()) return equal.map { listOf(it) }
            val results = mutableListOf<List<ScopaCard>>()
            fun search(start: Int, current: List<ScopaCard>, sum: Int) {
                if (sum == card.rank && current.size >= 2) {
                    results += current
                    return
                }
                if (sum >= card.rank) return
                for (i in start until table.size) search(i + 1, current + table[i], sum + table[i].rank)
            }
            search(0, emptyList(), 0)
            return results
        }

        fun primiera(cards: List<ScopaCard>): Int? {
            val perSuit = Suit.entries.map { suit -> cards.filter { it.suit == suit }.maxOfOrNull { it.primieraValue } }
            return if (perSuit.any { it == null }) null else perSuit.sumOf { it ?: 0 }
        }

        fun scoreRound(
            playerCaptured: List<ScopaCard>,
            cpuCaptured: List<ScopaCard>,
            playerScope: Int,
            cpuScope: Int,
        ): RoundScore {
            val playerCoins = playerCaptured.count { it.suit == Suit.Coins }
            val cpuCoins = cpuCaptured.count { it.suit == Suit.Coins }
            val cardsPoint = winner(playerCaptured.size, cpuCaptured.size)
            val coinsPoint = winner(playerCoins, cpuCoins)
            val settebello = when {
                playerCaptured.any { it.isSettebello } -> Side.Player
                cpuCaptured.any { it.isSettebello } -> Side.Cpu
                else -> null
            }
            val playerPrime = primiera(playerCaptured)
            val cpuPrime = primiera(cpuCaptured)
            val primiera = when {
                playerPrime != null && cpuPrime != null -> winner(playerPrime, cpuPrime)
                playerPrime != null -> Side.Player
                cpuPrime != null -> Side.Cpu
                else -> null
            }
            val sides = listOf(cardsPoint, coinsPoint, settebello, primiera)
            return RoundScore(
                playerCards = playerCaptured.size,
                cpuCards = cpuCaptured.size,
                playerCoins = playerCoins,
                cpuCoins = cpuCoins,
                settebello = settebello,
                primiera = primiera,
                cardsPoint = cardsPoint,
                coinsPoint = coinsPoint,
                playerScope = playerScope,
                cpuScope = cpuScope,
                playerPoints = sides.count { it == Side.Player } + playerScope,
                cpuPoints = sides.count { it == Side.Cpu } + cpuScope,
            )
        }

        private fun winner(player: Int, cpu: Int): Side? = when {
            player > cpu -> Side.Player
            cpu > player -> Side.Cpu
            else -> null
        }
    }
}
