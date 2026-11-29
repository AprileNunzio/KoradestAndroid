package com.nunziotech.koradest.boot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.theme.rememberReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val BootMillis = 3800
private const val StillMillis = 1800L
private const val Title = "KORADEST"
private const val Initials = "KOADEST"
private const val FullTurn = 360f
private const val Sparks = 26

private val Deep = Color(0xFF00100D)
private val Night = Color(0xFF00382F)
private val Abyss = Color(0xFF061A33)
private val Mint = Color(0xFF5CF2C9)
private val Sky = Color(0xFF58A6FF)
private val Soft = Color(0xFFD9FFF4)

private fun stage(progress: Float, from: Float, to: Float): Float = ((progress - from) / (to - from)).coerceIn(0f, 1f)

@Composable
fun BootScreen(ready: Boolean, onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val still = rememberReduceMotion()
    val progress = remember { Animatable(if (still) 1f else 0f) }
    var done by remember { mutableStateOf(false) }
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(still) {
        if (still) {
            progress.snapTo(1f)
            delay(StillMillis)
        } else {
            progress.animateTo(1f, tween(BootMillis, easing = LinearEasing))
        }
        done = true
    }
    LaunchedEffect(done, ready) { if (done && ready) finish() }
    BootContent(progress.value, still, onSkip = { done = true }, modifier = modifier)
}

@Composable
internal fun BootContent(progress: Float, still: Boolean, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val expansion = stringResource(R.string.boot_expansion)
    val author = stringResource(R.string.boot_author)
    val company = stringResource(R.string.boot_company)
    val skip = stringResource(R.string.boot_skip)
    val spoken = "$Title. $expansion. $author, $company. $skip"
    val turn = if (still) {
        0f
    } else {
        val loop = rememberInfiniteTransition(label = "boot")
        val angle by loop.animateFloat(
            initialValue = 0f,
            targetValue = FullTurn,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
            label = "orbit",
        )
        angle
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Deep, Night, Abyss)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onSkip)
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        Canvas(Modifier.fillMaxSize()) { sparks(progress, turn) }
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Canvas(Modifier.size(220.dp)) { kernel(progress, turn) }
            Spacer(Modifier.height(28.dp))
            Row {
                Title.forEachIndexed { index, letter ->
                    val shown = stage(progress, 0.2f + index * 0.035f, 0.32f + index * 0.035f)
                    Text(
                        text = letter.toString(),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        color = Color.White,
                        modifier = Modifier.graphicsLayer {
                            alpha = shown
                            translationY = (1f - shown) * 40.dp.toPx()
                            scaleX = 0.6f + 0.4f * shown
                            scaleY = 0.6f + 0.4f * shown
                        },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = highlighted(expansion),
                style = MaterialTheme.typography.titleMedium,
                color = Soft,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        val shown = stage(progress, 0.5f, 0.68f)
                        alpha = shown
                        translationY = (1f - shown) * 24.dp.toPx()
                    },
            )
            Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier.alpha(stage(progress, 0.64f, 0.8f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(author, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                Text(
                    text = company,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    color = Mint,
                )
            }
            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.width(180.dp).height(4.dp),
                color = Mint,
                trackColor = Color.White.copy(alpha = 0.15f),
                drawStopIndicator = {},
            )
        }
    }
}

private fun highlighted(text: String) = buildAnnotatedString {
    var pending = Initials
    var wordStart = true
    text.forEach { letter ->
        if (wordStart && pending.isNotEmpty() && letter == pending.first()) {
            withStyle(SpanStyle(color = Mint, fontWeight = FontWeight.Black)) { append(letter) }
            pending = pending.drop(1)
        } else {
            append(letter)
        }
        wordStart = letter == ' ' || letter == '\'' || letter == '’'
    }
}

private fun DrawScope.sparks(progress: Float, turn: Float) {
    val appear = stage(progress, 0f, 0.4f)
    repeat(Sparks) { index ->
        val seed = index * 137.508f
        val x = (index * 0.754877f % 1f) * size.width
        val drift = (turn / FullTurn + index / Sparks.toFloat()) % 1f
        val y = ((index * 0.569840f % 1f + 1f - drift * 0.35f) % 1f) * size.height
        val pulse = 0.35f + 0.65f * ((sin((turn * 4f + seed) * PI.toFloat() / 180f) + 1f) / 2f)
        drawCircle(
            color = (if (index % 3 == 0) Sky else Mint).copy(alpha = 0.5f * pulse * appear),
            radius = (1.5f + index % 4) * density,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.kernel(progress: Float, turn: Float) {
    val centre = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f
    val core = stage(progress, 0f, 0.22f)
    drawCircle(
        Brush.radialGradient(listOf(Mint.copy(alpha = 0.45f * core), Color.Transparent), centre, radius),
        radius,
        centre,
    )
    listOf(Triple(0.96f, 1f, Mint), Triple(0.8f, -1.6f, Sky), Triple(0.64f, 2.4f, Mint)).forEachIndexed { index, ring ->
        val (scale, speed, color) = ring
        val reveal = stage(progress, 0.04f * index, 0.34f + 0.04f * index)
        val ringRadius = radius * scale
        rotate(turn * speed + index * 70f, centre) {
            val corner = Offset(centre.x - ringRadius, centre.y - ringRadius)
            val box = Size(ringRadius * 2f, ringRadius * 2f)
            val stroke = Stroke((3 - index).coerceAtLeast(1) * density, cap = StrokeCap.Round)
            drawArc(color.copy(alpha = 0.85f), 0f, 110f * reveal, false, corner, box, style = stroke)
            drawArc(color.copy(alpha = 0.45f), 180f, 70f * reveal, false, corner, box, style = stroke)
            drawCircle(color, 4f * density * reveal, Offset(centre.x + ringRadius, centre.y))
        }
    }
    val hexagon = Path().apply {
        repeat(6) { index ->
            val angle = PI.toFloat() / 3f * index - PI.toFloat() / 2f
            val point = Offset(centre.x + cos(angle) * radius * 0.46f * core, centre.y + sin(angle) * radius * 0.46f * core)
            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        }
        close()
    }
    drawPath(hexagon, Brush.linearGradient(listOf(Color(0xFF00796B), Color(0xFF1456A8))))
    drawPath(hexagon, Mint.copy(alpha = core), style = Stroke(2f * density, join = StrokeJoin.Round))
    val letter = stage(progress, 0.16f, 0.36f)
    val unit = radius * 0.0092f
    fun at(x: Float, y: Float) = Offset(centre.x + (x - 55f) * unit * letter, centre.y + (y - 54f) * unit * letter)
    val glyph = Path().apply {
        val points = listOf(
            38f to 30f, 46f to 30f, 46f to 49f, 62f to 30f, 72.5f to 30f, 55.5f to 50f, 73.5f to 78f, 63f to 78f,
            49.5f to 57.5f, 46f to 61.5f, 46f to 78f, 38f to 78f,
        )
        points.forEachIndexed { index, (x, y) ->
            val point = at(x, y)
            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        }
        close()
    }
    drawPath(glyph, Color.White.copy(alpha = letter))
}
