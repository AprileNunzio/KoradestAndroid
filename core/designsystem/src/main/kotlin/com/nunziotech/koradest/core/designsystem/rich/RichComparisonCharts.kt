package com.nunziotech.koradest.core.designsystem.rich

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.theme.Spacing

private val PairHeight = 140.dp

data class PairedValue(
    val label: String,
    val spoken: String,
    val first: Long,
    val second: Long,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PairedBars(values: List<PairedValue>, firstName: String, secondName: String, modifier: Modifier = Modifier) {
    val highest = values.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1L) ?: return
    val entrance = entranceProgress(values.size)
    val firstColor = MaterialTheme.colorScheme.outlineVariant
    val secondColor = MaterialTheme.colorScheme.primary
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val scrollable = fontScale >= com.nunziotech.koradest.core.designsystem.theme.LargeFontScaleThreshold && values.size > 4
    val minColWidth = (42f * fontScale.coerceAtLeast(1f)).dp
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Legend(firstName, firstColor)
            Legend(secondName, secondColor)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (scrollable) it.horizontalScroll(rememberScrollState()) else it },
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            values.forEach { value ->
                Column(
                    modifier = Modifier
                        .let { if (scrollable) it.widthIn(min = minColWidth) else it.weight(1f) }
                        .semantics(mergeDescendants = true) { contentDescription = value.spoken },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.height(PairHeight).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        listOf(value.first to firstColor, value.second to secondColor).forEach { (amount, color) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight((amount.toFloat() / highest * entrance).coerceIn(0f, 1f))
                                    .background(color, MaterialTheme.shapes.extraSmall),
                            )
                        }
                    }
                    Text(value.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
fun Legend(label: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).background(color, MaterialTheme.shapes.extraSmall))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun FlowChart(points: List<Long>, description: String, modifier: Modifier = Modifier) {
    if (points.size < 2) return
    val highest = points.max().coerceAtLeast(1L)
    val line = MaterialTheme.colorScheme.primary
    val entrance = entranceProgress(points.size)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(PairHeight)
            .padding(Spacing.Xs)
            .semantics { contentDescription = description },
    ) {
        val step = size.width / (points.size - 1)
        val places = points.mapIndexed { index, value ->
            Offset(index * step, size.height - size.height * (value.toFloat() / highest) * entrance)
        }
        val stroke = Path().apply {
            moveTo(places.first().x, places.first().y)
            places.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val area = Path().apply {
            addPath(stroke)
            lineTo(places.last().x, size.height)
            lineTo(places.first().x, size.height)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(line.copy(alpha = 0.35f), Color.Transparent)))
        drawPath(stroke, line, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
        places.forEach { drawCircle(line, 4.dp.toPx(), it) }
    }
}
