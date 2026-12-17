package com.nunziotech.koradest.feature.scopa.stage

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.feature.scopa.ScopaCard
import com.nunziotech.koradest.feature.scopa.Suit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PaperLight = Color(0xFFFFFBF0)
private val PaperDark = Color(0xFFF0E1BF)
private val EdgeColor = Color(0xFF9C8250)
private val InkGold = Color(0xFF8A5A00)
private val CoinLight = Color(0xFFFFE6A0)
private val CoinMid = Color(0xFFE0A526)
private val CoinDark = Color(0xFF9A6A0A)
private val CupLight = Color(0xFFFF9C8F)
private val CupRed = Color(0xFFB3261E)
private val CupDark = Color(0xFF7A1410)
private val SteelLight = Color(0xFFF2F6FA)
private val SteelDark = Color(0xFF7C93A8)
private val SwordBlue = Color(0xFF123F8F)
private val ClubLight = Color(0xFFC79A5B)
private val ClubDark = Color(0xFF6B4423)
private val ClubGreen = Color(0xFF1F6B35)
private val SkinTone = Color(0xFFF1C9A0)
private val BackDeep = Color(0xFF0F2A5C)
private val BackLight = Color(0xFF2F63B8)
private val BackCream = Color(0xFFF6E9C6)

private const val CornerRatio = 0.09f
private const val ThicknessRatio = 0.03f
private const val SwordTilt = 35f
private const val ClubTilt = -25f
private const val LatticeStepRatio = 0.12f

private val PipLayouts: Map<Int, List<Pair<Float, Float>>> = mapOf(
    1 to listOf(0.5f to 0.5f),
    2 to listOf(0.5f to 0.3f, 0.5f to 0.7f),
    3 to listOf(0.5f to 0.24f, 0.5f to 0.5f, 0.5f to 0.76f),
    4 to listOf(0.3f to 0.28f, 0.7f to 0.28f, 0.3f to 0.72f, 0.7f to 0.72f),
    5 to listOf(0.3f to 0.28f, 0.7f to 0.28f, 0.5f to 0.5f, 0.3f to 0.72f, 0.7f to 0.72f),
    6 to listOf(0.3f to 0.25f, 0.7f to 0.25f, 0.3f to 0.5f, 0.7f to 0.5f, 0.3f to 0.75f, 0.7f to 0.75f),
    7 to listOf(0.3f to 0.25f, 0.7f to 0.25f, 0.5f to 0.375f, 0.3f to 0.5f, 0.7f to 0.5f, 0.3f to 0.75f, 0.7f to 0.75f),
)

private fun pipSize(rank: Int, width: Float): Float = when (rank) {
    1 -> width * 0.66f
    2, 3 -> width * 0.34f
    else -> width * 0.27f
}

private fun suitInk(suit: Suit): Color = when (suit) {
    Suit.Coins -> InkGold
    Suit.Cups -> CupRed
    Suit.Swords -> SwordBlue
    Suit.Clubs -> ClubGreen
}

internal fun DrawScope.drawCardFace(card: ScopaCard, measurer: TextMeasurer) {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(w * CornerRatio)
    val ink = suitInk(card.suit)
    drawRoundRect(EdgeColor, Offset(0f, w * ThicknessRatio), Size(w, h), corner)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(PaperLight, PaperDark)),
        size = Size(w, h),
        cornerRadius = corner,
    )
    drawRoundRect(
        color = EdgeColor,
        size = Size(w, h),
        cornerRadius = corner,
        style = Stroke(w * 0.012f),
    )
    val inset = w * 0.07f
    drawRoundRect(
        color = ink.copy(alpha = 0.55f),
        topLeft = Offset(inset, inset),
        size = Size(w - inset * 2f, h - inset * 2f),
        cornerRadius = CornerRadius(w * 0.05f),
        style = Stroke(w * 0.016f),
    )
    if (card.rank <= PipLayouts.size) {
        PipLayouts.getValue(card.rank).forEach { (nx, ny) ->
            drawSuit(card.suit, Offset(w * nx, h * ny), pipSize(card.rank, w))
        }
    } else {
        drawFigure(card, Offset(w * 0.5f, h * 0.5f), w)
    }
    drawIndex(card, measurer, ink)
}

private fun DrawScope.drawIndex(card: ScopaCard, measurer: TextMeasurer, ink: Color) {
    val w = size.width
    val h = size.height
    val layout = measurer.measure(
        text = card.rank.toString(),
        style = TextStyle(
            fontSize = (w * 0.19f).toSp(),
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            color = ink,
        ),
    )
    val margin = w * 0.1f
    drawText(layout, topLeft = Offset(margin, margin * 0.7f))
    rotate(180f, pivot = Offset(w / 2f, h / 2f)) {
        drawText(layout, topLeft = Offset(margin, margin * 0.7f))
    }
}

internal fun DrawScope.drawCardBack() {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(w * CornerRatio)
    drawRoundRect(EdgeColor, Offset(0f, w * ThicknessRatio), Size(w, h), corner)
    drawRoundRect(BackCream, size = Size(w, h), cornerRadius = corner)
    val inset = w * 0.07f
    val innerSize = Size(w - inset * 2f, h - inset * 2f)
    drawRoundRect(
        brush = Brush.linearGradient(listOf(BackDeep, BackLight, BackDeep)),
        topLeft = Offset(inset, inset),
        size = innerSize,
        cornerRadius = CornerRadius(w * 0.05f),
    )
    clipRect(inset, inset, w - inset, h - inset) {
        val step = w * LatticeStepRatio
        var k = -h
        while (k < w + h) {
            drawLine(BackCream.copy(alpha = 0.28f), Offset(k, 0f), Offset(k + h, h), w * 0.012f)
            drawLine(BackCream.copy(alpha = 0.28f), Offset(k + h, 0f), Offset(k, h), w * 0.012f)
            k += step * 2f
        }
    }
    val center = Offset(w / 2f, h / 2f)
    drawCircle(BackCream, w * 0.27f, center)
    drawCircle(CoinMid, w * 0.27f, center, style = Stroke(w * 0.025f))
    drawCircle(BackDeep, w * 0.19f, center)
    drawStar(center, w * 0.17f, CoinLight)
    drawRoundRect(
        color = BackCream,
        topLeft = Offset(inset, inset),
        size = innerSize,
        cornerRadius = CornerRadius(w * 0.05f),
        style = Stroke(w * 0.014f),
    )
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val points = 8
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) radius else radius * 0.45f
        val angle = (PI * i / points).toFloat() - (PI / 2).toFloat()
        val x = center.x + r * cos(angle)
        val y = center.y + r * sin(angle)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

internal fun DrawScope.drawSuit(suit: Suit, center: Offset, size: Float) {
    when (suit) {
        Suit.Coins -> drawCoin(center, size)
        Suit.Cups -> drawCup(center, size)
        Suit.Swords -> rotate(SwordTilt, pivot = center) { drawSword(center, size) }
        Suit.Clubs -> rotate(ClubTilt, pivot = center) { drawClub(center, size) }
    }
}

private fun DrawScope.drawCoin(c: Offset, s: Float) {
    val r = s / 2f
    drawCircle(Color.Black.copy(alpha = 0.18f), r, c + Offset(s * 0.02f, s * 0.04f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(CoinLight, CoinMid, CoinDark),
            center = c - Offset(r * 0.3f, r * 0.3f),
            radius = r * 1.5f,
        ),
        radius = r,
        center = c,
    )
    drawCircle(CoinDark, r, c, style = Stroke(s * 0.05f))
    drawCircle(CoinDark.copy(alpha = 0.8f), r * 0.72f, c, style = Stroke(s * 0.025f))
    repeat(12) { i ->
        val angle = (2.0 * PI * i / 12).toFloat()
        drawCircle(CoinDark.copy(alpha = 0.85f), s * 0.02f, c + Offset(cos(angle), sin(angle)) * (r * 0.86f))
    }
    drawStar(c, r * 0.5f, CoinDark.copy(alpha = 0.75f))
}

private fun DrawScope.drawCup(c: Offset, s: Float) {
    fun p(x: Float, y: Float) = Offset(c.x + x * s, c.y + y * s)
    val bowl = Path().apply {
        moveTo(p(-0.4f, -0.46f).x, p(-0.4f, -0.46f).y)
        lineTo(p(0.4f, -0.46f).x, p(0.4f, -0.46f).y)
        cubicTo(p(0.4f, -0.1f).x, p(0.4f, -0.1f).y, p(0.2f, 0.1f).x, p(0.2f, 0.1f).y, p(0.06f, 0.16f).x, p(0.06f, 0.16f).y)
        lineTo(p(-0.06f, 0.16f).x, p(-0.06f, 0.16f).y)
        cubicTo(p(-0.2f, 0.1f).x, p(-0.2f, 0.1f).y, p(-0.4f, -0.1f).x, p(-0.4f, -0.1f).y, p(-0.4f, -0.46f).x, p(-0.4f, -0.46f).y)
        close()
    }
    drawPath(bowl, Brush.verticalGradient(listOf(CupLight, CupRed, CupDark), p(0f, -0.46f).y, p(0f, 0.16f).y))
    drawPath(bowl, CupDark, style = Stroke(s * 0.03f))
    drawLine(CoinLight, p(-0.38f, -0.32f), p(0.38f, -0.32f), s * 0.035f)
    drawRect(CoinMid, p(-0.05f, 0.16f), Size(s * 0.1f, s * 0.18f))
    drawCircle(CoinMid, s * 0.085f, p(0f, 0.25f))
    drawRoundRect(CoinMid, p(-0.27f, 0.33f), Size(s * 0.54f, s * 0.1f), CornerRadius(s * 0.05f))
    drawRoundRect(CoinDark, p(-0.27f, 0.33f), Size(s * 0.54f, s * 0.1f), CornerRadius(s * 0.05f), style = Stroke(s * 0.02f))
}

private fun DrawScope.drawSword(c: Offset, s: Float) {
    fun p(x: Float, y: Float) = Offset(c.x + x * s, c.y + y * s)
    val blade = Path().apply {
        moveTo(p(0f, -0.5f).x, p(0f, -0.5f).y)
        cubicTo(p(0.17f, -0.3f).x, p(0.17f, -0.3f).y, p(0.13f, 0.08f).x, p(0.13f, 0.08f).y, p(0.07f, 0.2f).x, p(0.07f, 0.2f).y)
        lineTo(p(-0.07f, 0.2f).x, p(-0.07f, 0.2f).y)
        cubicTo(p(-0.1f, 0.05f).x, p(-0.1f, 0.05f).y, p(-0.1f, -0.3f).x, p(-0.1f, -0.3f).y, p(0f, -0.5f).x, p(0f, -0.5f).y)
        close()
    }
    drawPath(blade, Brush.horizontalGradient(listOf(SteelDark, SteelLight, SteelDark), p(-0.1f, 0f).x, p(0.13f, 0f).x))
    drawPath(blade, SwordBlue, style = Stroke(s * 0.025f))
    drawLine(SteelDark, p(0.01f, -0.4f), p(0.01f, 0.16f), s * 0.02f)
    drawRoundRect(CoinMid, p(-0.27f, 0.2f), Size(s * 0.54f, s * 0.07f), CornerRadius(s * 0.035f))
    drawRoundRect(CoinDark, p(-0.27f, 0.2f), Size(s * 0.54f, s * 0.07f), CornerRadius(s * 0.035f), style = Stroke(s * 0.018f))
    drawRect(SwordBlue, p(-0.04f, 0.27f), Size(s * 0.08f, s * 0.15f))
    drawCircle(CoinMid, s * 0.06f, p(0f, 0.46f))
    drawCircle(CoinDark, s * 0.06f, p(0f, 0.46f), style = Stroke(s * 0.018f))
}

private fun DrawScope.drawClub(c: Offset, s: Float) {
    fun p(x: Float, y: Float) = Offset(c.x + x * s, c.y + y * s)
    val club = Path().apply {
        moveTo(p(-0.06f, 0.5f).x, p(-0.06f, 0.5f).y)
        cubicTo(p(-0.1f, 0.2f).x, p(-0.1f, 0.2f).y, p(-0.17f, -0.05f).x, p(-0.17f, -0.05f).y, p(-0.18f, -0.3f).x, p(-0.18f, -0.3f).y)
        cubicTo(p(-0.19f, -0.56f).x, p(-0.19f, -0.56f).y, p(0.19f, -0.56f).x, p(0.19f, -0.56f).y, p(0.18f, -0.3f).x, p(0.18f, -0.3f).y)
        cubicTo(p(0.17f, -0.05f).x, p(0.17f, -0.05f).y, p(0.1f, 0.2f).x, p(0.1f, 0.2f).y, p(0.06f, 0.5f).x, p(0.06f, 0.5f).y)
        close()
    }
    drawPath(club, Brush.horizontalGradient(listOf(ClubDark, ClubLight, ClubDark), p(-0.19f, 0f).x, p(0.19f, 0f).x))
    drawPath(club, ClubDark, style = Stroke(s * 0.03f))
    drawCircle(ClubDark, s * 0.035f, p(-0.04f, -0.12f))
    drawCircle(ClubDark, s * 0.03f, p(0.05f, 0.12f))
    drawCircle(ClubDark, s * 0.03f, p(0.0f, -0.38f))
    drawLine(ClubGreen, p(-0.17f, -0.02f), p(-0.3f, -0.12f), s * 0.035f)
    drawLine(ClubGreen, p(0.14f, 0.1f), p(0.28f, 0.0f), s * 0.035f)
}

private fun DrawScope.drawFigure(card: ScopaCard, center: Offset, w: Float) {
    val ink = suitInk(card.suit)
    val frame = Size(w * 0.72f, w * 1.2f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(ink.copy(alpha = 0.16f), ink.copy(alpha = 0.04f))),
        topLeft = Offset(center.x - frame.width / 2f, center.y - frame.height / 2f),
        size = frame,
        cornerRadius = CornerRadius(w * 0.04f),
    )
    fun p(x: Float, y: Float) = Offset(center.x + x * w, center.y + y * w)
    when (card.rank) {
        8 -> drawPage(::p, w, ink)
        9 -> drawKnight(::p, w, ink)
        else -> drawKing(::p, w, ink)
    }
    drawSuit(card.suit, p(0f, 0.47f), w * 0.15f)
}

private fun DrawScope.drawPolygon(color: Color, points: List<Offset>) {
    val path = Path()
    points.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawPage(p: (Float, Float) -> Offset, w: Float, ink: Color) {
    drawPolygon(ink, listOf(p(-0.19f, 0.2f), p(-0.12f, -0.17f), p(0.12f, -0.17f), p(0.19f, 0.2f)))
    drawPolygon(ink.copy(alpha = 0.7f), listOf(p(-0.1f, 0.2f), p(-0.1f, 0.4f), p(-0.02f, 0.4f), p(-0.02f, 0.2f)))
    drawPolygon(ink.copy(alpha = 0.7f), listOf(p(0.02f, 0.2f), p(0.02f, 0.4f), p(0.1f, 0.4f), p(0.1f, 0.2f)))
    drawLine(CoinMid, p(-0.16f, 0.02f), p(0.16f, 0.02f), w * 0.03f)
    drawCircle(SkinTone, w * 0.09f, p(0f, -0.27f))
    drawCircle(ink.copy(alpha = 0.8f), w * 0.09f, p(0f, -0.27f), style = Stroke(w * 0.012f))
    drawPolygon(ink, listOf(p(-0.12f, -0.33f), p(0f, -0.52f), p(0.12f, -0.33f)))
    drawLine(CoinMid, p(0.02f, -0.5f), p(0.17f, -0.4f), w * 0.025f)
}

private fun DrawScope.drawKnight(p: (Float, Float) -> Offset, w: Float, ink: Color) {
    val horse = Color(0xFF6B4A2B)
    drawOval(horse, p(-0.3f, -0.02f), Size(w * 0.56f, w * 0.28f))
    drawPolygon(horse, listOf(p(0.16f, 0.0f), p(0.2f, -0.28f), p(0.3f, -0.3f), p(0.38f, -0.18f), p(0.3f, -0.1f), p(0.28f, 0.04f)))
    drawPolygon(horse, listOf(p(-0.24f, 0.2f), p(-0.18f, 0.2f), p(-0.2f, 0.4f), p(-0.26f, 0.4f)))
    drawPolygon(horse, listOf(p(-0.1f, 0.2f), p(-0.04f, 0.2f), p(-0.06f, 0.4f), p(-0.12f, 0.4f)))
    drawPolygon(horse, listOf(p(0.06f, 0.2f), p(0.12f, 0.2f), p(0.1f, 0.4f), p(0.04f, 0.4f)))
    drawPolygon(horse, listOf(p(0.16f, 0.2f), p(0.22f, 0.2f), p(0.2f, 0.4f), p(0.14f, 0.4f)))
    drawLine(Color(0xFF3A2814), p(-0.3f, 0.04f), p(-0.4f, 0.22f), w * 0.04f)
    drawPolygon(ink, listOf(p(-0.1f, -0.02f), p(-0.07f, -0.2f), p(0.05f, -0.2f), p(0.08f, -0.02f)))
    drawCircle(SkinTone, w * 0.07f, p(-0.01f, -0.28f))
    drawPolygon(ink, listOf(p(-0.07f, -0.33f), p(-0.01f, -0.45f), p(0.06f, -0.33f)))
    drawLine(CoinMid, p(0.07f, -0.14f), p(0.2f, -0.34f), w * 0.02f)
}

private fun DrawScope.drawKing(p: (Float, Float) -> Offset, w: Float, ink: Color) {
    drawPolygon(ink, listOf(p(-0.27f, 0.36f), p(-0.15f, -0.15f), p(0.15f, -0.15f), p(0.27f, 0.36f)))
    drawPolygon(PaperLight, listOf(p(-0.27f, 0.36f), p(-0.25f, 0.27f), p(0.25f, 0.27f), p(0.27f, 0.36f)))
    repeat(5) { i -> drawCircle(Color(0xFF2B2B2B), w * 0.012f, p(-0.2f + i * 0.1f, 0.32f)) }
    drawCircle(SkinTone, w * 0.095f, p(0f, -0.26f))
    drawCircle(ink.copy(alpha = 0.8f), w * 0.095f, p(0f, -0.26f), style = Stroke(w * 0.012f))
    drawPolygon(Color(0xFFE8E3D6), listOf(p(-0.085f, -0.24f), p(0.085f, -0.24f), p(0f, -0.07f)))
    drawPolygon(
        CoinMid,
        listOf(p(-0.12f, -0.34f), p(-0.12f, -0.5f), p(-0.06f, -0.43f), p(0f, -0.54f), p(0.06f, -0.43f), p(0.12f, -0.5f), p(0.12f, -0.34f)),
    )
    drawLine(CoinDark, p(-0.12f, -0.34f), p(0.12f, -0.34f), w * 0.018f)
    drawLine(CoinDark, p(0.22f, -0.1f), p(0.22f, 0.3f), w * 0.025f)
    drawCircle(CoinMid, w * 0.04f, p(0.22f, -0.12f))
}

internal fun DrawScope.drawCardShadow(lift: Float, soft: Boolean) {
    val w = size.width
    val h = size.height
    val dx = w * (0.05f + 0.22f * lift)
    val dy = w * (0.07f + 0.32f * lift)
    val layers = if (soft) 4 else 1
    repeat(layers) { i ->
        val grow = w * 0.035f * i
        drawRoundRect(
            color = Color.Black.copy(alpha = if (soft) 0.11f else 0.3f),
            topLeft = Offset(dx - grow, dy - grow),
            size = Size(w + grow * 2f, h + grow * 2f),
            cornerRadius = CornerRadius(w * CornerRatio + grow),
        )
    }
}
