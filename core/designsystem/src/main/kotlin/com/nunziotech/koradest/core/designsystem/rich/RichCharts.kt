package com.nunziotech.koradest.core.designsystem.rich

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.theme.Spacing

private val ChartHeight = 140.dp
private const val MinimumBar = 0.04f
private const val FullCircle = 360f
private const val TopAngle = -90f
private const val SegmentGap = 2f

data class Bar(
    val key: String,
    val label: String,
    val spoken: String,
    val value: Long,
)

@Composable
fun BarChart(bars: List<Bar>, selectedKey: String?, onSelected: (String) -> Unit, modifier: Modifier = Modifier) {
    val highest = bars.maxOfOrNull { it.value }?.coerceAtLeast(1L) ?: return
    val entrance = entranceProgress(bars.size)
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val scrollable = fontScale >= com.nunziotech.koradest.core.designsystem.theme.LargeFontScaleThreshold && bars.size > 4
    val minBarWidth = (36f * fontScale.coerceAtLeast(1f)).dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .let { if (scrollable) it.horizontalScroll(rememberScrollState()) else it },
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { bar ->
            val selected = bar.key == selectedKey
            val fraction by animateFloatAsState(
                targetValue = (bar.value.toFloat() / highest).coerceIn(MinimumBar, 1f),
                label = "bar",
            )
            Column(
                modifier = Modifier
                    .let { if (scrollable) it.widthIn(min = minBarWidth) else it.weight(1f) }
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelected(bar.key) })
                    .semantics { contentDescription = bar.spoken },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                Box(
                    modifier = Modifier.height(ChartHeight).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 28.dp)
                            .fillMaxWidth()
                            .fillMaxHeight((fraction * entrance).coerceAtLeast(MinimumBar))
                            .background(
                                Brush.verticalGradient(
                                    if (selected) listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary)
                                    else listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.secondaryContainer,
                                    ),
                                ),
                                MaterialTheme.shapes.small,
                            ),
                    )
                }
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

data class Slice(
    val value: Long,
    val color: Color,
)

@Composable
fun DonutChart(slices: List<Slice>, description: String, modifier: Modifier = Modifier, center: @Composable () -> Unit) {
    val total = slices.sumOf { it.value.coerceAtLeast(0L) }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val entrance = entranceProgress(total)
    val placeCenterBelow = com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale()
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = if (placeCenterBelow) 200.dp else 260.dp)
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize().padding(Spacing.S)) {
                val width = size.minDimension / 8f
                val arcSize = Size(size.width - width, size.height - width)
                val corner = Offset(width / 2f, width / 2f)
                drawArc(track, 0f, FullCircle, false, corner, arcSize, style = Stroke(width))
                if (total > 0L) {
                    var start = TopAngle
                    slices.filter { it.value > 0L }.forEach { slice ->
                        val sweep = FullCircle * slice.value / total * entrance
                        drawArc(
                            color = slice.color,
                            startAngle = start,
                            sweepAngle = (sweep - SegmentGap).coerceAtLeast(SegmentGap / 2f),
                            useCenter = false,
                            topLeft = corner,
                            size = arcSize,
                            style = Stroke(width, cap = StrokeCap.Butt),
                        )
                        start += sweep
                    }
                }
            }
            if (!placeCenterBelow) {
                center()
            }
        }
        if (placeCenterBelow) {
            center()
        }
    }
}
