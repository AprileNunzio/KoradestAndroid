package com.nunziotech.koradest.boot

import androidx.compose.animation.core.Animatable
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.nunziotech.koradest.BuildConfig
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.theme.rememberReduceMotion
import kotlinx.coroutines.delay

private const val BootMillis = 3800
private const val StillMillis = 1800L
private const val Title = "KORADEST"
private const val Initials = "KOADEST"

@Composable
fun BootScreen(
    ready: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    versionName: String = BuildConfig.VERSION_NAME,
) {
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
    BootContent(
        progress = progress.value,
        still = still,
        versionName = versionName,
        onSkip = { done = true },
        modifier = modifier,
    )
}

@Composable
internal fun BootContent(
    progress: Float,
    still: Boolean,
    versionName: String,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val expansion = stringResource(R.string.boot_expansion)
    val author = stringResource(R.string.boot_author)
    val company = stringResource(R.string.boot_company)
    val versionLabel = stringResource(R.string.boot_version, versionName)
    val skip = stringResource(R.string.boot_skip)
    val spoken = "$Title. $expansion. $author, $company. $versionLabel. $skip"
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
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BootDeep, BootNight, BootAbyss)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onSkip)
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val compactHeight = maxHeight < 640.dp || fontScale > 1.2f
        val kernelSize = if (compactHeight) 140.dp else 210.dp
        val baseTitleSp = if (maxWidth < 360.dp || compactHeight) 32f else 42f
        val titleFontSize = (baseTitleSp / fontScale.coerceAtLeast(1f) * fontScale.coerceAtMost(1.15f)).sp
        Canvas(Modifier.fillMaxSize()) { drawBootSparks(progress, turn) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .let { if (compactHeight) it.verticalScroll(rememberScrollState()) else it }
                .padding(horizontal = 24.dp, vertical = if (compactHeight) 16.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!compactHeight) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(16.dp))
            Canvas(Modifier.size(kernelSize)) { drawBootKernel(progress, turn) }
            Spacer(Modifier.height(if (compactHeight) 16.dp else 26.dp))
            Row {
                Title.forEachIndexed { index, letter ->
                    val shown = bootStage(progress, 0.2f + index * 0.035f, 0.32f + index * 0.035f)
                    Text(
                        text = letter.toString(),
                        fontSize = titleFontSize,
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
            Spacer(Modifier.height(12.dp))
            Text(
                text = highlighted(expansion),
                style = MaterialTheme.typography.titleMedium,
                color = BootSoft,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        val shown = bootStage(progress, 0.5f, 0.68f)
                        alpha = shown
                        translationY = (1f - shown) * 24.dp.toPx()
                    },
            )
            if (!compactHeight) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(24.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = company,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    color = BootMint,
                )
                Text(
                    text = versionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = BootSoft.copy(alpha = 0.85f),
                )
            }
            Spacer(Modifier.height(16.dp))
            ExpressiveLinearProgress(
                wavy = false,
                progress = { progress },
                modifier = Modifier.width(180.dp).height(4.dp),
                color = BootMint,
                trackColor = Color.White.copy(alpha = 0.15f),
            )
        }
    }
}

private fun highlighted(text: String) = buildAnnotatedString {
    var pending = Initials
    var wordStart = true
    text.forEach { letter ->
        if (wordStart && pending.isNotEmpty() && letter == pending.first()) {
            withStyle(SpanStyle(color = BootMint, fontWeight = FontWeight.Black)) { append(letter) }
            pending = pending.drop(1)
        } else {
            append(letter)
        }
        wordStart = letter == ' ' || letter == '\'' || letter == '’'
    }
}
