package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.animation.AnimatedVisibility
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.core.domain.calc.MonthlyCategoryStat
import com.nunziotech.koradest.core.domain.calc.SeasonalExpenseForecast
import com.nunziotech.koradest.core.domain.calc.SpendingStatisticsSummary
import com.nunziotech.koradest.feature.bilancio.R
import java.time.YearMonth
import java.time.format.TextStyle

private const val ReserveItemsPreview = 4
private const val SeasonalItemsFull = 10
private const val MonthlyCategoriesShown = 8

@Composable
private fun monthNameOnly(month: YearMonth): String =
    month.month.getDisplayName(TextStyle.FULL_STANDALONE, LocalLocale.current.platformLocale)
        .replaceFirstChar { it.titlecase(LocalLocale.current.platformLocale) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SeasonalReserveCard(
    stats: SpendingStatisticsSummary,
    picture: MonthPicture,
    hidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val toSetAside = stats.seasonalForecasts.filter { it.recommendedReserveCents > 0L }
    if (toSetAside.isEmpty()) return
    val monthLabel = monthNameOnly(stats.targetMonth)
    var showAll by rememberSaveable(stats.targetMonth.toString()) { mutableStateOf(false) }
    val visible = if (showAll) toSetAside else toSetAside.take(ReserveItemsPreview)
    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.budget_seasonal_reserve_title, monthLabel),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
            }
            Explanation(
                stringResource(
                    R.string.budget_seasonal_reserve_hint,
                    monthLabel,
                    money(stats.totalRecommendedReserveCents, hidden),
                ),
            )
            Text(
                text = stringResource(R.string.budget_seasonal_expand_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            visible.forEach { item ->
                SeasonalRow(item, monthLabel, hidden)
            }
            if (toSetAside.size > ReserveItemsPreview) {
                ExpressiveTextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (showAll) stringResource(R.string.budget_seasonal_show_less)
                        else pluralStringResource(R.plurals.budget_seasonal_show_all, toSetAside.size, toSetAside.size),
                    )
                }
            }
            if (picture.remainingDays > 0 && picture.availableCents > 0L) {
                HorizontalDivider()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Pill(
                        stringResource(
                            R.string.budget_seasonal_prudent_total,
                            money(picture.prudentlyAvailableCents, hidden),
                        ),
                        if (picture.prudentlyAvailableCents < 0L) Accent.TERTIARY else Accent.PRIMARY,
                    )
                    if (picture.prudentDailyCents > 0L) {
                        Pill(
                            stringResource(
                                R.string.budget_seasonal_prudent_daily,
                                money(picture.prudentDailyCents, hidden),
                            ),
                            Accent.SECONDARY,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HistoricalStatisticsSection(
    stats: SpendingStatisticsSummary,
    hidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val monthLabel = monthNameOnly(stats.targetMonth)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        if (stats.hasSeasonalData) {
            SurfaceCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = stringResource(R.string.budget_stats_seasonal_title, monthLabel),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Explanation(
                        pluralStringResource(
                            R.plurals.budget_stats_seasonal_hint,
                            stats.priorSameMonthYears,
                            monthLabel,
                            stats.priorSameMonthYears,
                        ),
                    )
                    LabelValue(
                        stringResource(R.string.budget_stats_seasonal_avg_total, monthLabel),
                        money(stats.totalSeasonalAverageCents, hidden),
                    )
                    LabelValue(
                        stringResource(R.string.budget_stats_seasonal_reserve_total),
                        money(stats.totalRecommendedReserveCents, hidden),
                    )
                    HorizontalDivider()
                    stats.seasonalForecasts.take(SeasonalItemsFull).forEach { item ->
                        SeasonalRow(item, monthLabel, hidden)
                    }
                }
            }
        }
        if (stats.hasMonthlyStats) {
            SurfaceCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = stringResource(R.string.budget_stats_monthly_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Explanation(
                        pluralStringResource(
                            R.plurals.budget_stats_monthly_hint,
                            stats.priorMonthsSampled,
                            stats.priorMonthsSampled,
                        ),
                    )
                    LabelValue(
                        stringResource(R.string.budget_stats_monthly_overall_avg),
                        money(stats.overallMonthlyAverageCents, hidden),
                    )
                    HorizontalDivider()
                    stats.monthlyCategoryStats.take(MonthlyCategoriesShown).forEach { row ->
                        MonthlyStatRow(row, hidden)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeasonalRow(item: SeasonalExpenseForecast, monthLabel: String, hidden: Boolean) {
    val title = item.label.ifBlank { stringResource(item.category.style().label) }
    val yearsText = pluralStringResource(R.plurals.budget_stats_years, item.sampleYears, item.sampleYears)
    val canExpand = item.yearlyBreakdown.isNotEmpty()
    var expanded by rememberSaveable(item.key) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (canExpand) {
                    Modifier.heightIn(min = Dimensions.MinTouchTarget).clickable { expanded = !expanded }
                } else {
                    Modifier
                },
            )
            .padding(vertical = Spacing.Xxs),
        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
    ) {
        val largeFont = isLargeFontScale()
        val pillText = if (item.recommendedReserveCents > 0L) {
            stringResource(R.string.budget_stats_keep_aside, money(item.recommendedReserveCents, hidden))
        } else {
            stringResource(R.string.budget_stats_covered)
        }
        val pillAccent = if (item.recommendedReserveCents > 0L) Accent.SECONDARY else Accent.PRIMARY
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    text = stringResource(
                        R.string.budget_stats_seasonal_detail,
                        monthLabel,
                        yearsText,
                        money(item.averageCents, hidden),
                        money(item.spentThisMonthCents, hidden),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (largeFont) {
                    Pill(text = pillText, accent = pillAccent)
                }
            }
            if (!largeFont) {
                Pill(text = pillText, accent = pillAccent)
            }
            if (canExpand) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(visible = expanded && canExpand) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Xxs, bottom = Spacing.Xxs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    item.yearlyBreakdown.forEach { yearly ->
                        Pill(
                            text = stringResource(
                                R.string.budget_seasonal_year_entry,
                                yearly.year.toString(),
                                money(yearly.totalCents, hidden),
                            ),
                            accent = Accent.NEUTRAL,
                        )
                    }
                }
                if (item.sampleYears > 1) {
                    Text(
                        text = stringResource(
                            R.string.budget_seasonal_range,
                            money(item.minCents, hidden),
                            money(item.maxCents, hidden),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyStatRow(row: MonthlyCategoryStat, hidden: Boolean) {
    val label = stringResource(row.category.style().label)
    val deltaText = when {
        row.currentMonthCents == 0L -> stringResource(R.string.budget_stats_current_zero)
        row.deltaPercent > 0 -> "+${row.deltaPercent}%"
        else -> "${row.deltaPercent}%"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = stringResource(
                    R.string.budget_stats_monthly_row,
                    money(row.monthlyAverageCents, hidden),
                    money(row.currentMonthCents, hidden),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Pill(
            text = deltaText,
            accent = when {
                row.currentMonthCents == 0L -> Accent.NEUTRAL
                row.deltaPercent > 15 -> Accent.TERTIARY
                else -> Accent.PRIMARY
            },
        )
    }
}
