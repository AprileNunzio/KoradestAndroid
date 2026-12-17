package com.nunziotech.koradest.feature.scopa.stage

import com.nunziotech.koradest.feature.scopa.ScopaCard
import com.nunziotech.koradest.feature.scopa.ScopaState

internal enum class CardZone { Deck, Table, PlayerHand, CpuHand, PlayerPile, CpuPile }

internal data class Pose(
    val x: Float,
    val y: Float,
    val rotation: Float = 0f,
    val flip: Float = 0f,
    val scale: Float = 1f,
    val lift: Float = 0f,
)

internal data class PlanEntry(
    val card: ScopaCard,
    val zone: CardZone,
    val index: Int,
    val count: Int,
    val faceUp: Boolean,
    val landingOf: Int? = null,
    val raised: Boolean = false,
    val dealOrder: Int = 0,
)

internal data class StagePlan(val entries: List<PlanEntry>)

internal class StageGeometry(val width: Float, val height: Float) {

    val cardWidth: Float = minOf(width * CardWidthByWidth, height * CardWidthByHeight)
    val cardHeight: Float = cardWidth * CardAspect
    private val centerX = width / 2f
    private val cpuY = height * CpuRow
    private val handY = height * HandRow
    private val columnStep = cardWidth * ColumnSpacing
    private val margin = cardWidth * PileMargin

    val deckPoint: Pair<Float, Float> = margin to cpuY
    val cpuPilePoint: Pair<Float, Float> = (width - margin) to cpuY
    val playerPilePoint: Pair<Float, Float> = (width - margin) to handY

    fun slotPoint(slot: Int): Pair<Float, Float> {
        val safe = slot.coerceAtLeast(0)
        val wrapped = safe % SlotCount
        val row = RowOrder[(wrapped / Columns) % RowOrder.size]
        val column = ColumnOrder[wrapped % Columns]
        val overflow = (safe / SlotCount) * cardWidth * OverflowShift
        val x = centerX + (column - (Columns - 1) / 2f) * columnStep + overflow
        val y = height * (TableTop + row * RowStep) + overflow
        return x to y
    }

    fun pose(entry: PlanEntry): Pose = when (entry.zone) {
        CardZone.Deck -> {
            val offset = entry.index * cardWidth * DeckThickness
            Pose(deckPoint.first + offset, deckPoint.second + offset * 1.4f, 0f, FlipBack)
        }
        CardZone.Table -> if (entry.landingOf != null) landingPose(entry.landingOf, entry.card) else {
            val (x, y) = slotPoint(entry.index)
            val jitter = jitterOf(entry.card) * TableJitterDegrees
            val raised = if (entry.raised) RaisedLift else 0f
            Pose(x, y, jitter, 0f, 1f, raised)
        }
        CardZone.PlayerHand -> {
            val offset = entry.index - (entry.count - 1) / 2f
            val spacing = cardWidth * HandScale * HandSpacing
            Pose(
                x = centerX + offset * spacing,
                y = handY + offset * offset * cardWidth * HandArc,
                rotation = offset * HandFanDegrees,
                flip = 0f,
                scale = HandScale,
            )
        }
        CardZone.CpuHand -> {
            val offset = entry.index - (entry.count - 1) / 2f
            Pose(
                x = centerX + offset * cardWidth * CpuSpacing,
                y = cpuY - offset * offset * cardWidth * HandArc,
                rotation = -offset * HandFanDegrees,
                flip = FlipBack,
            )
        }
        CardZone.PlayerPile -> pilePose(playerPilePoint, entry)
        CardZone.CpuPile -> pilePose(cpuPilePoint, entry)
    }

    fun landingPose(near: Int?, card: ScopaCard): Pose {
        val (x, y) = if (near != null) slotPoint(near) else (centerX to height * TableTop)
        return Pose(
            x = x + cardWidth * LandingShiftX,
            y = y + cardWidth * LandingShiftY,
            rotation = LandingDegrees + jitterOf(card) * TableJitterDegrees,
            flip = 0f,
            scale = 1f,
            lift = LandingLift,
        )
    }

    fun zOf(entry: PlanEntry): Float = when (entry.zone) {
        CardZone.Deck -> 1f - entry.index * 0.01f
        CardZone.PlayerPile, CardZone.CpuPile -> 6f + entry.index * 0.01f
        CardZone.Table -> if (entry.landingOf != null) 40f else 10f + entry.index * 0.01f
        CardZone.CpuHand -> 20f + entry.index
        CardZone.PlayerHand -> 30f + entry.index
    }

    private fun pilePose(point: Pair<Float, Float>, entry: PlanEntry): Pose {
        val jitter = jitterOf(entry.card)
        return Pose(
            x = point.first + jitter * cardWidth * PileJitter,
            y = point.second - (entry.index % PileStackCap) * cardWidth * PileThickness,
            rotation = jitter * PileJitterDegrees,
            flip = FlipBack,
        )
    }

    companion object {
        const val FlipBack = 180f
        const val Columns = 6
        const val CardAspect = 1.5f
        private const val CardWidthByWidth = 0.135f
        private const val CardWidthByHeight = 0.097f
        private const val CpuRow = 0.095f
        private const val HandRow = 0.865f
        private const val TableTop = 0.31f
        private const val RowStep = 0.16f
        private const val ColumnSpacing = 1.22f
        private const val PileMargin = 0.85f
        private const val HandScale = 1.15f
        private const val HandSpacing = 1.12f
        private const val HandFanDegrees = 4f
        private const val HandArc = 0.06f
        private const val CpuSpacing = 1.1f
        private const val DeckThickness = 0.035f
        private const val PileThickness = 0.012f
        private const val PileStackCap = 14
        private const val PileJitter = 0.06f
        private const val PileJitterDegrees = 6f
        private const val TableJitterDegrees = 2.5f
        private const val LandingShiftX = 0.3f
        private const val LandingShiftY = 0.22f
        private const val LandingDegrees = 8f
        private const val LandingLift = 0.55f
        private const val RaisedLift = 0.25f
        private const val OverflowShift = 0.25f
        private val RowOrder = intArrayOf(1, 0, 2)
        private val ColumnOrder = intArrayOf(2, 3, 1, 4, 0, 5)
        private val SlotCount = RowOrder.size * Columns

        fun jitterOf(card: ScopaCard): Float {
            val seed = (card.suit.ordinal * 31 + card.rank * 17) % 13
            return (seed - 6) / 6f
        }
    }
}

internal class SlotAllocator {

    private var slots: Map<ScopaCard, Int> = emptyMap()

    fun current(): Map<ScopaCard, Int> = slots

    fun allocate(cards: List<ScopaCard>): Map<ScopaCard, Int> {
        val kept = slots.filterKeys { it in cards }.toMutableMap()
        val used = kept.values.toMutableSet()
        var free = 0
        cards.forEach { card ->
            if (card !in kept) {
                while (free in used) free++
                kept[card] = free
                used += free
            }
        }
        slots = kept
        return kept
    }
}

internal class StageModel {

    private val allocator = SlotAllocator()
    private var swept: Set<ScopaCard> = emptySet()
    private var cachedGame: ScopaState? = null
    private var cachedLanding = false
    private var cachedPlan = StagePlan(emptyList())

    fun plan(game: ScopaState, landing: Boolean): StagePlan {
        if (game == cachedGame && landing == cachedLanding) return cachedPlan
        val effectiveLanding = landing && game.lastMove?.captured?.isNotEmpty() == true &&
            allocator.current().isNotEmpty()
        val plan = if (effectiveLanding) landingPlan(game) else settledPlan(game)
        cachedGame = game
        cachedLanding = landing
        cachedPlan = plan
        return plan
    }

    private fun landingPlan(game: ScopaState): StagePlan {
        val move = game.lastMove ?: return settledPlan(game)
        val previous = allocator.current()
        val entries = mutableListOf<PlanEntry>()
        val placed = mutableSetOf<ScopaCard>()
        previous.forEach { (card, slot) ->
            entries += PlanEntry(
                card = card,
                zone = CardZone.Table,
                index = slot,
                count = previous.size,
                faceUp = true,
                raised = card in move.captured,
            )
            placed += card
        }
        val near = move.captured.firstNotNullOfOrNull { previous[it] }
        entries += PlanEntry(
            card = move.played,
            zone = CardZone.Table,
            index = near ?: 0,
            count = previous.size + 1,
            faceUp = true,
            landingOf = near ?: 0,
        )
        placed += move.played
        return StagePlan(entries + stationary(game, placed, includeSwept = false))
    }

    private fun settledPlan(game: ScopaState): StagePlan {
        val previous = allocator.current().keys
        val slots = allocator.allocate(game.table)
        swept = previous - game.table.toSet()
        val entries = mutableListOf<PlanEntry>()
        val placed = mutableSetOf<ScopaCard>()
        game.table.forEach { card ->
            entries += PlanEntry(card, CardZone.Table, slots.getValue(card), game.table.size, faceUp = true)
            placed += card
        }
        return StagePlan(entries + stationary(game, placed, includeSwept = true))
    }

    private fun stationary(game: ScopaState, placed: Set<ScopaCard>, includeSwept: Boolean): List<PlanEntry> {
        val entries = mutableListOf<PlanEntry>()
        val skip = placed.toMutableSet()
        game.playerHand.forEachIndexed { i, card ->
            if (skip.add(card)) entries += PlanEntry(card, CardZone.PlayerHand, i, game.playerHand.size, true, dealOrder = i * 2)
        }
        game.cpuHand.forEachIndexed { i, card ->
            if (skip.add(card)) entries += PlanEntry(card, CardZone.CpuHand, i, game.cpuHand.size, false, dealOrder = i * 2 + 1)
        }
        entries += pileEntries(game.playerCaptured, CardZone.PlayerPile, skip, includeSwept)
        entries += pileEntries(game.cpuCaptured, CardZone.CpuPile, skip, includeSwept)
        game.deck.take(DeckVisible).forEachIndexed { i, card ->
            if (skip.add(card)) entries += PlanEntry(card, CardZone.Deck, i, game.deck.size, false)
        }
        return entries
    }

    private fun pileEntries(
        captured: List<ScopaCard>,
        zone: CardZone,
        skip: MutableSet<ScopaCard>,
        includeSwept: Boolean,
    ): List<PlanEntry> {
        val result = mutableListOf<PlanEntry>()
        captured.forEachIndexed { i, card ->
            val visible = i >= captured.size - PileVisible || (includeSwept && card in swept)
            if (visible && skip.add(card)) result += PlanEntry(card, zone, i, captured.size, false)
        }
        return result
    }

    companion object {
        const val DeckVisible = 4
        const val PileVisible = 3
    }
}
