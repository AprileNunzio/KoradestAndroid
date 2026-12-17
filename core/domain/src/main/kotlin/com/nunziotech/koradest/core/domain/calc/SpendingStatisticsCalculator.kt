package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.MovementType
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

data class YearlySpend(
    val year: Int,
    val totalCents: Long,
)

data class SeasonalExpenseForecast(
    val key: String,
    val label: String,
    val category: BudgetCategory,
    val isSpecificItem: Boolean,
    val averageCents: Long,
    val spentThisMonthCents: Long,
    val recommendedReserveCents: Long,
    val minCents: Long,
    val maxCents: Long,
    val sampleYears: Int,
    val lastYearCents: Long,
    val yearlyBreakdown: List<YearlySpend> = emptyList(),
)

data class MonthlyCategoryStat(
    val category: BudgetCategory,
    val monthlyAverageCents: Long,
    val currentMonthCents: Long,
    val minMonthCents: Long,
    val maxMonthCents: Long,
    val monthsSampled: Int,
) {
    val deltaPercent: Int
        get() = if (monthlyAverageCents <= 0L) 0 else (((currentMonthCents - monthlyAverageCents) * 100) / monthlyAverageCents).toInt()
}

data class SpendingStatisticsSummary(
    val targetMonth: YearMonth,
    val seasonalForecasts: List<SeasonalExpenseForecast>,
    val totalRecommendedReserveCents: Long,
    val totalSeasonalAverageCents: Long,
    val priorSameMonthYears: Int,
    val monthlyCategoryStats: List<MonthlyCategoryStat>,
    val overallMonthlyAverageCents: Long,
    val priorMonthsSampled: Int,
) {
    val hasSeasonalData: Boolean get() = seasonalForecasts.isNotEmpty()
    val hasMonthlyStats: Boolean get() = monthlyCategoryStats.isNotEmpty()
}

object SpendingStatisticsCalculator {

    private val NonAlnum = Regex("[^a-z0-9àèéìòù\\s]+")
    private val MultiSpace = Regex("\\s+")

    fun analyze(
        ledger: List<LedgerEntry>,
        targetMonth: YearMonth,
        today: LocalDate,
        pendingDueItems: List<DueItem> = emptyList(),
    ): SpendingStatisticsSummary {
        val realizedExpenses = ledger.filter { item ->
            !item.expected &&
                item.entry.type == MovementType.EXPENSE &&
                !item.entry.date.isAfter(today) &&
                item.entry.amountCents > 0L
        }

        val currentMonthExpenses = realizedExpenses.filter { YearMonth.from(it.entry.date) == targetMonth }
        val priorSameMonthExpenses = realizedExpenses.filter {
            it.entry.date.month == targetMonth.month && it.entry.date.year < targetMonth.year
        }
        val priorMonthsExpenses = realizedExpenses.filter { YearMonth.from(it.entry.date) < targetMonth }

        val targetPendingExpenses = pendingDueItems.filter {
            it.category.type == MovementType.EXPENSE &&
                it.amountCents > 0L &&
                YearMonth.from(it.date) == targetMonth
        }
        val seasonalForecasts = buildSeasonalForecasts(priorSameMonthExpenses, currentMonthExpenses, targetPendingExpenses)
        val priorSameMonthYears = priorSameMonthExpenses.map { it.entry.date.year }.distinct().size

        val monthlyByMonth = priorMonthsExpenses.groupBy { YearMonth.from(it.entry.date) }
        val priorMonthsCount = monthlyByMonth.size
        val overallMonthlyAverage = if (priorMonthsCount > 0) {
            monthlyByMonth.values.sumOf { monthList -> monthList.sumOf { it.entry.amountCents } } / priorMonthsCount
        } else {
            0L
        }
        val currentByCategory = currentMonthExpenses
            .groupBy { it.entry.category }
            .mapValues { (_, items) -> items.sumOf { it.entry.amountCents } }
        val monthlyCategoryStats = buildMonthlyCategoryStats(priorMonthsExpenses, currentByCategory)

        return SpendingStatisticsSummary(
            targetMonth = targetMonth,
            seasonalForecasts = seasonalForecasts,
            totalRecommendedReserveCents = seasonalForecasts.sumOf { it.recommendedReserveCents },
            totalSeasonalAverageCents = seasonalForecasts.sumOf { it.averageCents },
            priorSameMonthYears = priorSameMonthYears,
            monthlyCategoryStats = monthlyCategoryStats,
            overallMonthlyAverageCents = overallMonthlyAverage,
            priorMonthsSampled = priorMonthsCount,
        )
    }

    private fun buildSeasonalForecasts(
        priorSameMonth: List<LedgerEntry>,
        currentMonth: List<LedgerEntry>,
        pendingDueItems: List<DueItem>,
    ): List<SeasonalExpenseForecast> {
        if (priorSameMonth.isEmpty()) return emptyList()

        val priorByGroup = priorSameMonth.groupBy { seasonalGroupKey(it.entry.category, it.entry.description) }
        val currentByGroup = currentMonth.groupBy { seasonalGroupKey(it.entry.category, it.entry.description) }
            .mapValues { (_, items) -> items.sumOf { it.entry.amountCents } }
        val pendingByGroup = pendingDueItems.groupBy { seasonalGroupKey(it.category, it.description) }
            .mapValues { (_, items) -> items.sumOf { it.amountCents } }

        return priorByGroup.map { (group, entries) ->
            val yearlyTotals = entries
                .groupBy { it.entry.date.year }
                .mapValues { (_, list) -> list.sumOf { it.entry.amountCents } }
            val years = yearlyTotals.keys.sorted()
            val totals = years.map { yearlyTotals.getValue(it) }
            val average = totals.sum() / totals.size
            val lastYear = yearlyTotals.getValue(years.last())
            val spentNow = currentByGroup[group] ?: 0L
            val plannedInToPay = pendingByGroup[group] ?: 0L
            val reserve = (average - spentNow - plannedInToPay).coerceAtLeast(0L)
            val displayLabel = entries
                .sortedByDescending { it.entry.date }
                .first()
                .entry.description
                .trim()

            SeasonalExpenseForecast(
                key = "${group.category.name}:${group.normalizedName}",
                label = if (group.isSpecificItem) displayLabel else "",
                category = group.category,
                isSpecificItem = group.isSpecificItem,
                averageCents = average,
                spentThisMonthCents = spentNow,
                recommendedReserveCents = reserve,
                minCents = totals.min(),
                maxCents = totals.max(),
                sampleYears = years.size,
                lastYearCents = lastYear,
                yearlyBreakdown = years.reversed().map { y -> YearlySpend(y, yearlyTotals.getValue(y)) },
            )
        }.sortedWith(
            compareByDescending<SeasonalExpenseForecast> { it.recommendedReserveCents }
                .thenByDescending { it.averageCents },
        )
    }

    private fun buildMonthlyCategoryStats(
        priorExpenses: List<LedgerEntry>,
        currentByCategory: Map<BudgetCategory, Long>,
    ): List<MonthlyCategoryStat> {
        if (priorExpenses.isEmpty()) return emptyList()
        return priorExpenses
            .groupBy { it.entry.category }
            .map { (category, entries) ->
                val byMonth = entries
                    .groupBy { YearMonth.from(it.entry.date) }
                    .mapValues { (_, items) -> items.sumOf { it.entry.amountCents } }
                val values = byMonth.values
                MonthlyCategoryStat(
                    category = category,
                    monthlyAverageCents = values.sum() / values.size,
                    currentMonthCents = currentByCategory[category] ?: 0L,
                    minMonthCents = values.min(),
                    maxMonthCents = values.max(),
                    monthsSampled = values.size,
                )
            }
            .sortedByDescending { it.monthlyAverageCents }
    }

    private data class SeasonalGroup(
        val category: BudgetCategory,
        val normalizedName: String,
        val isSpecificItem: Boolean,
    )

    private fun seasonalGroupKey(category: BudgetCategory, description: String): SeasonalGroup {
        val raw = description.trim()
        val generic = raw.isEmpty() || raw.equals(category.name, ignoreCase = true)
        if (generic) {
            return SeasonalGroup(category, "", isSpecificItem = false)
        }
        val normalized = normalizeLabel(raw)
        return if (normalized.length >= 2) {
            SeasonalGroup(category, normalized, isSpecificItem = true)
        } else {
            SeasonalGroup(category, "", isSpecificItem = false)
        }
    }

    private fun normalizeLabel(raw: String): String = raw
        .lowercase(Locale.ITALIAN)
        .replace(NonAlnum, " ")
        .replace(MultiSpace, " ")
        .trim()
}
