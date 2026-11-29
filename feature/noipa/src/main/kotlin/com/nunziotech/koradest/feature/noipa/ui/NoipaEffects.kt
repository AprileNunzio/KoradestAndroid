package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.LocalReduceMotion

private const val AppearMillis = 450
private const val StaggerMillis = 55
private const val MaxStagger = 8
private const val CountMillis = 900
private const val GlowAlpha = 0.12f
private const val WatermarkAlpha = 0.16f

internal val OnGradient = Color.White

internal object Gradients {
    val Hero = listOf(Color(0xFF00382F), Color(0xFF00695C), Color(0xFF1456A8))
    val Emerald = listOf(Color(0xFF004D40), Color(0xFF00796B))
    val Ocean = listOf(Color(0xFF0D3C7A), Color(0xFF1E66C1))
    val Violet = listOf(Color(0xFF3F1D78), Color(0xFF7440C0))
    val Sunset = listOf(Color(0xFF7C2D12), Color(0xFFC2410C))
    val Berry = listOf(Color(0xFF831843), Color(0xFFBE185D))
    val Forest = listOf(Color(0xFF14532D), Color(0xFF15803D))
    val Slate = listOf(Color(0xFF1E293B), Color(0xFF475569))
}

@Composable
internal fun Modifier.appear(index: Int): Modifier {
    val reduce = LocalReduceMotion.current
    var shown by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown || reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            progress.animateTo(1f, tween(AppearMillis, index.coerceIn(0, MaxStagger) * StaggerMillis, FastOutSlowInEasing))
        }
        shown = true
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 32.dp.toPx()
    }
}

@Composable
internal fun entranceProgress(key: Any): Float {
    val reduce = LocalReduceMotion.current
    val progress = remember(key) { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(key) { progress.animateTo(1f, tween(CountMillis, easing = FastOutSlowInEasing)) }
    return progress.value
}

@Composable
internal fun countingCents(target: Long): Long {
    val progress = entranceProgress(target)
    return if (progress >= 1f) target else (target * progress.toDouble()).toLong()
}

@Composable
internal fun GradientCard(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    watermark: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val body: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors))
                .drawBehind {
                    drawCircle(Color.White.copy(alpha = GlowAlpha), size.width * 0.38f, Offset(size.width * 0.94f, 0f))
                    drawCircle(Color.White.copy(alpha = GlowAlpha / 2f), size.width * 0.26f, Offset(size.width * 0.7f, size.height))
                },
        ) {
            if (watermark != null) {
                Icon(
                    imageVector = watermark,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = WatermarkAlpha),
                    modifier = Modifier.align(Alignment.BottomEnd).offset(14.dp, 14.dp).size(96.dp),
                )
            }
            content()
        }
    }
    val shape = MaterialTheme.shapes.extraLarge
    val elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    val cardColors = CardDefaults.cardColors(containerColor = colors.first(), contentColor = OnGradient)
    if (onClick == null) {
        Card(
            modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            shape = shape,
            colors = cardColors,
            elevation = elevation,
        ) { body() }
    } else {
        Card(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = Dimensions.MinTouchTarget)
                .semantics(mergeDescendants = true) { role = Role.Button },
            shape = shape,
            colors = cardColors,
            elevation = elevation,
        ) { body() }
    }
}

@Composable
internal fun GlassBadge(icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.size(48.dp), shape = MaterialTheme.shapes.large, color = Color.White.copy(alpha = 0.2f)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = OnGradient)
        }
    }
}

@Composable
internal fun GlassPill(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.large, color = Color.White.copy(alpha = 0.2f)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = OnGradient, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = OnGradient)
        }
    }
}
