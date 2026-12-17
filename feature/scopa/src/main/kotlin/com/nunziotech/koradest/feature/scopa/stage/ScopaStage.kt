package com.nunziotech.koradest.feature.scopa.stage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.zIndex
import com.nunziotech.koradest.feature.scopa.R
import com.nunziotech.koradest.feature.scopa.ScopaCard
import com.nunziotech.koradest.feature.scopa.ScopaState
import com.nunziotech.koradest.feature.scopa.rankRes
import com.nunziotech.koradest.feature.scopa.suitRes
import kotlin.math.hypot

private const val TiltDegrees = 26f
private const val StageScale = 0.95f
private const val StageDepth = 1.3f
private const val CameraFactor = 9f
private const val LiftScale = 0.3f
private const val DealMillis = 460
private const val MoveMillis = 420
private const val DealStagger = 110
private const val TableStagger = 85
private const val HopFar = 0.9f
private const val HopNear = 0.25f
private const val FarCards = 1.5f

private val WoodLight = Color(0xFF6B4527)
private val WoodDark = Color(0xFF2C190C)
private val FeltCenter = Color(0xFF23855A)
private val FeltEdge = Color(0xFF0C4630)
private val Stitch = Color(0xFFE9D9A6)

@Composable
internal fun ScopaStage(
    game: ScopaState,
    dealKey: Int,
    landing: Boolean,
    interactive: Boolean,
    reducedEffects: Boolean,
    onCard: (ScopaCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val model = remember(dealKey) { StageModel() }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationX = TiltDegrees
                cameraDistance = size.height * StageDepth
                scaleX = StageScale
                scaleY = StageScale
                transformOrigin = TransformOrigin(0.5f, 0.55f)
            },
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val geometry = remember(width, height) { StageGeometry(width, height) }
        val plan = model.plan(game, landing)
        TableSurface(geometry, reducedEffects)
        plan.entries.forEach { entry ->
            key(dealKey, entry.card) {
                ScopaCardView(
                    entry = entry,
                    geometry = geometry,
                    landing = landing,
                    enabled = interactive,
                    reducedEffects = reducedEffects,
                    measurer = measurer,
                    onCard = onCard,
                )
            }
        }
    }
}

@Composable
private fun ScopaCardView(
    entry: PlanEntry,
    geometry: StageGeometry,
    landing: Boolean,
    enabled: Boolean,
    reducedEffects: Boolean,
    measurer: TextMeasurer,
    onCard: (ScopaCard) -> Unit,
) {
    val target = geometry.pose(entry)
    val spawn = remember { geometry.pose(PlanEntry(entry.card, CardZone.Deck, 0, 1, false)) }
    val motion = remember { CardMotion(if (entry.zone == CardZone.Deck) target else spawn) }
    LaunchedEffect(target, reducedEffects) {
        val fresh = motion.consumeFresh()
        val dealt = (fresh || motion.zone == CardZone.Deck) && entry.zone != CardZone.Deck
        motion.zone = entry.zone
        val before = motion.current()
        val distance = hypot(target.x - before.x, target.y - before.y)
        val hop = if (reducedEffects) 0f else if (distance > geometry.cardWidth * FarCards) HopFar else HopNear
        val duration = when {
            reducedEffects -> 0
            dealt -> DealMillis
            else -> MoveMillis
        }
        val delayMillis = if (dealt && !reducedEffects) {
            val base = if (landing) LandingDealOffset else 0
            base + entry.dealOrder * DealStagger + if (entry.zone == CardZone.Table) entry.index * TableStagger else 0
        } else {
            0
        }
        motion.moveTo(target, delayMillis, duration, hop)
    }
    val density = LocalDensity.current
    val widthDp = with(density) { geometry.cardWidth.toDp() }
    val heightDp = with(density) { geometry.cardHeight.toDp() }
    val showBack by remember { derivedStateOf { motion.current().flip > FlipHalf } }
    val named = entry.faceUp && (entry.zone == CardZone.Table || entry.zone == CardZone.PlayerHand)
    val description = if (named) {
        stringResource(
            R.string.scopa_card_description,
            stringResource(rankRes(entry.card.rank)),
            stringResource(suitRes(entry.card.suit)),
        )
    } else {
        ""
    }
    val playable = enabled && entry.zone == CardZone.PlayerHand
    val base = Modifier
        .zIndex(geometry.zOf(entry))
        .size(widthDp, heightDp)
        .graphicsLayer {
            val pose = motion.current()
            translationX = pose.x - size.width / 2f
            translationY = pose.y - size.height / 2f
            rotationZ = pose.rotation
            rotationY = pose.flip
            val s = pose.scale * (1f + LiftScale * pose.lift)
            scaleX = s
            scaleY = s
            cameraDistance = size.width * CameraFactor
        }
        .drawBehind { drawCardShadow(motion.current().lift, !reducedEffects) }
    val accessible = when {
        !named -> base.clearAndSetSemantics { }
        playable -> base
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable(role = Role.Button, onClickLabel = description) { onCard(entry.card) }
        else -> base.semantics(mergeDescendants = true) { contentDescription = description }
    }
    Box(modifier = accessible) {
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { }) {
            if (showBack) drawCardBack() else drawCardFace(entry.card, measurer)
        }
    }
}

@Composable
private fun TableSurface(geometry: StageGeometry, reducedEffects: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawTable(geometry, reducedEffects)
    }
}

private fun DrawScope.drawTable(geometry: StageGeometry, reducedEffects: Boolean) {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(w * 0.06f)
    drawRoundRect(
        brush = Brush.linearGradient(listOf(WoodLight, WoodDark), Offset.Zero, Offset(w, h)),
        size = size,
        cornerRadius = corner,
    )
    val rim = w * 0.035f
    val feltTopLeft = Offset(rim, rim)
    val feltSize = Size(w - rim * 2f, h - rim * 2f)
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(FeltCenter, FeltEdge),
            center = Offset(w / 2f, h * 0.5f),
            radius = h * 0.75f,
        ),
        topLeft = feltTopLeft,
        size = feltSize,
        cornerRadius = CornerRadius(w * 0.04f),
    )
    if (!reducedEffects) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent, Color.Black.copy(alpha = 0.22f)),
            ),
            topLeft = feltTopLeft,
            size = feltSize,
            cornerRadius = CornerRadius(w * 0.04f),
        )
    }
    val dash = PathEffect.dashPathEffect(floatArrayOf(w * 0.02f, w * 0.015f))
    drawRoundRect(
        color = Stitch.copy(alpha = 0.5f),
        topLeft = Offset(rim * 1.9f, rim * 1.9f),
        size = Size(w - rim * 3.8f, h - rim * 3.8f),
        cornerRadius = CornerRadius(w * 0.03f),
        style = Stroke(w * 0.004f, pathEffect = dash),
    )
    listOf(geometry.deckPoint, geometry.cpuPilePoint, geometry.playerPilePoint).forEach { (x, y) ->
        drawRoundRect(
            color = Stitch.copy(alpha = 0.35f),
            topLeft = Offset(x - geometry.cardWidth / 2f, y - geometry.cardHeight / 2f),
            size = Size(geometry.cardWidth, geometry.cardHeight),
            cornerRadius = CornerRadius(geometry.cardWidth * 0.09f),
            style = Stroke(w * 0.004f, pathEffect = dash),
        )
    }
}

private const val FlipHalf = 90f
private const val LandingDealOffset = 600
