package com.nunziotech.koradest.core.designsystem.rich

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

enum class Accent { PRIMARY, SECONDARY, TERTIARY, NEUTRAL }

@Composable
fun Accent.container(): Color = when (this) {
    Accent.PRIMARY -> MaterialTheme.colorScheme.primaryContainer
    Accent.SECONDARY -> MaterialTheme.colorScheme.secondaryContainer
    Accent.TERTIARY -> MaterialTheme.colorScheme.tertiaryContainer
    Accent.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHighest
}

@Composable
fun Accent.content(): Color = when (this) {
    Accent.PRIMARY -> MaterialTheme.colorScheme.onPrimaryContainer
    Accent.SECONDARY -> MaterialTheme.colorScheme.onSecondaryContainer
    Accent.TERTIARY -> MaterialTheme.colorScheme.onTertiaryContainer
    Accent.NEUTRAL -> MaterialTheme.colorScheme.onSurface
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IconBadge(icon: ImageVector, accent: Accent, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(44.dp).background(accent.container(), MaterialShapes.Cookie9Sided.toShape()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = accent.content())
    }
}

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable () -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = color)
    if (onClick == null) {
        Card(
            modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            shape = MaterialTheme.shapes.large,
            colors = colors,
        ) { content() }
    } else {
        Card(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = Dimensions.MinTouchTarget)
                .semantics(mergeDescendants = true) { role = Role.Button },
            shape = MaterialTheme.shapes.large,
            colors = colors,
        ) { content() }
    }
}

@Composable
fun ListRow(
    icon: ImageVector,
    accent: Accent,
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    highlight: String? = null,
    onClick: (() -> Unit)? = null,
    stackTrailingOnLargeFont: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val stackTrailing = stackTrailingOnLargeFont && com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale()
    SurfaceCard(modifier = modifier, onClick = onClick) {
        if (stackTrailing) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leading != null) leading() else IconBadge(icon, accent)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        if (highlight != null) {
                            Pill(highlight, Accent.PRIMARY)
                        }
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    trailing()
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) leading() else IconBadge(icon, accent)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    if (highlight != null) {
                        Pill(highlight, Accent.PRIMARY)
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                trailing()
            }
        }
    }
}

@Composable
fun Pill(text: String, accent: Accent, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.large, color = accent.container()) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = accent.content(),
            modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xxs),
        )
    }
}

@Composable
fun SummaryCard(
    label: String,
    value: String,
    colors: List<Color>,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    GradientCard(colors = colors, modifier = modifier.appear(1), watermark = icon) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = OnGradient)
            com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
            )
            if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodyMedium, color = OnGradient)
        }
    }
}

@Composable
fun MonthBadge(month: YearMonth, colors: List<Color>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .background(Brush.linearGradient(colors), MaterialTheme.shapes.large)
            .padding(horizontal = Spacing.Xs, vertical = Spacing.Xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = shortMonth(month).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = OnGradient,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = (month.year % 100).toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelSmall,
            color = OnGradient,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun Explanation(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = Spacing.Xxs),
    )
}

@Composable
fun GroupTitle(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    if (trailing != null && com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale()) {
        Column(
            modifier = modifier.fillMaxWidth().padding(top = Spacing.Xxs, start = Spacing.Xxs, end = Spacing.Xxs),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(trailing, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth().padding(top = Spacing.Xxs, start = Spacing.Xxs, end = Spacing.Xxs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (trailing != null) {
                Text(trailing, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun <T> ChoiceChips(options: List<T>, selected: T, label: @Composable (T) -> String, onSelected: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        options.forEach { option ->
            ExpressiveFilterChip(
                selected = option == selected,
                onClick = { onSelected(option) },
                label = { Text(label(option)) },
                modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
            )
        }
    }
}

@Composable
fun LabelValue(label: String, value: String, modifier: Modifier = Modifier) {
    val valueStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
    if (com.nunziotech.koradest.core.designsystem.theme.shouldStackForAccessibility()) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = valueStyle,
                fontWeight = FontWeight.Bold,
            )
        }
    } else {
        Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = valueStyle,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

fun monthTitle(month: YearMonth, locale: Locale = Locale.getDefault()): String =
    month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) } + " " + month.year

fun shortMonth(month: YearMonth, locale: Locale = Locale.getDefault()): String =
    month.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale).take(3).replaceFirstChar { it.titlecase(locale) }

fun shortDate(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

data class Stat(val label: String, val value: String)

@Composable
fun StatGrid(stats: List<Stat>, modifier: Modifier = Modifier) {
    val columns = if (com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale()) 1 else StatColumns
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        stats.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                row.forEach { stat ->
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxHeight().semantics(mergeDescendants = true) {},
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(modifier = Modifier.padding(Spacing.Xs)) {
                            Text(stat.value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                stat.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val StatColumns = 2
