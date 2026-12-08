package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.LedgerEntry
import com.nunziotech.koradest.core.domain.calc.LedgerOrigin
import com.nunziotech.koradest.core.domain.calc.SpendingStatisticsCalculator
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendingStatisticsCalculatorTest {

    private fun expense(
        id: String,
        date: LocalDate,
        description: String,
        cents: Long,
        category: BudgetCategory,
    ) = LedgerEntry(
        entry = BudgetEntry(
            id = id,
            date = date,
            description = description,
            amountCents = cents,
            category = category,
            recurring = false,
            notes = "",
            sourcePayslipId = null,
        ),
        origin = LedgerOrigin.MANUAL,
        expected = false,
    )

    @Test
    fun computesMultiYearDecemberElectricityAverageAndReserve() {
        val today = LocalDate.of(2026, 12, 3)
        val ledger = listOf(
            expense("e1", LocalDate.of(2024, 12, 12), "Corrente", 40_000L, BudgetCategory.HOUSING_UTILITIES),
            expense("e2", LocalDate.of(2025, 12, 14), "Corrente", 30_000L, BudgetCategory.HOUSING_UTILITIES),
            expense("e3", LocalDate.of(2025, 11, 10), "Spesa", 20_000L, BudgetCategory.GROCERIES),
        )

        val stats = SpendingStatisticsCalculator.analyze(ledger, YearMonth.of(2026, 12), today)

        assertTrue(stats.hasSeasonalData)
        assertEquals(2, stats.priorSameMonthYears)
        assertEquals(35_000L, stats.totalSeasonalAverageCents)
        assertEquals(35_000L, stats.totalRecommendedReserveCents)
        val electricity = stats.seasonalForecasts.single()
        assertEquals("Corrente", electricity.label)
        assertEquals(35_000L, electricity.averageCents)
        assertEquals(0L, electricity.spentThisMonthCents)
        assertEquals(35_000L, electricity.recommendedReserveCents)
        assertEquals(30_000L, electricity.minCents)
        assertEquals(40_000L, electricity.maxCents)
        assertEquals(2, electricity.sampleYears)
        assertEquals(2, electricity.yearlyBreakdown.size)
        assertEquals(2025, electricity.yearlyBreakdown[0].year)
        assertEquals(30_000L, electricity.yearlyBreakdown[0].totalCents)
        assertEquals(2024, electricity.yearlyBreakdown[1].year)
        assertEquals(40_000L, electricity.yearlyBreakdown[1].totalCents)
    }

    @Test
    fun reducesRecommendedReserveOnceAlreadyPaidInCurrentMonth() {
        val today = LocalDate.of(2026, 12, 15)
        val ledger = listOf(
            expense("e1", LocalDate.of(2024, 12, 12), "Corrente", 40_000L, BudgetCategory.HOUSING_UTILITIES),
            expense("e2", LocalDate.of(2025, 12, 14), "Corrente", 30_000L, BudgetCategory.HOUSING_UTILITIES),
            expense("e3", LocalDate.of(2026, 12, 10), "corrente", 20_000L, BudgetCategory.HOUSING_UTILITIES),
        )

        val stats = SpendingStatisticsCalculator.analyze(ledger, YearMonth.of(2026, 12), today)
        val electricity = stats.seasonalForecasts.single()

        assertEquals(35_000L, electricity.averageCents)
        assertEquals(20_000L, electricity.spentThisMonthCents)
        assertEquals(15_000L, electricity.recommendedReserveCents)
    }

    @Test
    fun computesHistoricalMonthlyAveragesAndDeltaAcrossPriorMonths() {
        val today = LocalDate.of(2026, 12, 10)
        val ledger = listOf(
            expense("m1", LocalDate.of(2026, 10, 5), "Supermercato", 30_000L, BudgetCategory.GROCERIES),
            expense("m2", LocalDate.of(2026, 11, 5), "Supermercato", 50_000L, BudgetCategory.GROCERIES),
            expense("m3", LocalDate.of(2026, 12, 4), "Supermercato", 44_000L, BudgetCategory.GROCERIES),
        )

        val stats = SpendingStatisticsCalculator.analyze(ledger, YearMonth.of(2026, 12), today)

        assertTrue(stats.hasMonthlyStats)
        assertEquals(2, stats.priorMonthsSampled)
        assertEquals(40_000L, stats.overallMonthlyAverageCents)
        val groceries = stats.monthlyCategoryStats.single()
        assertEquals(BudgetCategory.GROCERIES, groceries.category)
        assertEquals(40_000L, groceries.monthlyAverageCents)
        assertEquals(44_000L, groceries.currentMonthCents)
        assertEquals(10, groceries.deltaPercent)
    }
}
