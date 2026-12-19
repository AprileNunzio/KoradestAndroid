package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.BudgetCalculator
import com.nunziotech.koradest.core.domain.calc.PayslipAnalytics
import com.nunziotech.koradest.core.domain.calc.ServiceCalculator
import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.ContractType
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorsTest {

    private val today = LocalDate.of(2027, 3, 1)

    @Test
    fun serviceCountsInclusiveDaysUpToToday() {
        val stats = ServiceCalculator.calculate(Fixtures.school(start = LocalDate.of(2027, 2, 1)), today)
        assertEquals(29, stats.daysServed)
        assertFalse(stats.fullYearRecognized)
        assertEquals(29f / 180f, stats.progress, 0.0001f)
    }

    @Test
    fun serviceStopsAtContractEnd() {
        val school = Fixtures.school(ContractType.FIXED_TERM_UNTIL_30_JUNE, LocalDate.of(2026, 9, 14), LocalDate.of(2027, 1, 31))
        val stats = ServiceCalculator.calculate(school, today)
        assertEquals(140, stats.daysServed)
        assertTrue(stats.contractEnded)
    }

    @Test
    fun serviceIsZeroBeforeStart() {
        val stats = ServiceCalculator.calculate(Fixtures.school(start = LocalDate.of(2027, 6, 1)), today)
        assertEquals(0, stats.daysServed)
        assertEquals(0f, stats.progress, 0f)
    }

    @Test
    fun serviceFromFebruaryToFinalScrutiniCountsAsFullYear() {
        val stats = ServiceCalculator.calculate(
            Fixtures.school(start = LocalDate.of(2027, 1, 10)),
            LocalDate.of(2027, 6, 30),
        )
        assertEquals(172, stats.daysServed)
        assertTrue(stats.fullYearRecognized)
    }

    @Test
    fun serviceRecognizesFullYearAtOneHundredEightyDays() {
        val stats = ServiceCalculator.calculate(Fixtures.school(start = today.minusDays(179)), today)
        assertEquals(180, stats.daysServed)
        assertTrue(stats.fullYearRecognized)
        assertEquals(1f, stats.progress, 0f)
    }

    @Test
    fun sickLeaveSplitsDaysIntoPayTiers() {
        val absence = Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, today.minusDays(399), today.minusDays(40))
        val stats = SickLeaveCalculator.calculate(listOf(absence), ContractType.PERMANENT, today)
        assertEquals(360, stats.daysInWindow)
        assertEquals(270, stats.daysAtFullPay)
        assertEquals(90, stats.daysAtNinetyPercent)
        assertEquals(0, stats.daysAtFiftyPercent)
        assertEquals(180, stats.daysRemaining)
        assertTrue(stats.tiersApplicable)
    }

    @Test
    fun sickLeaveIgnoresOtherCategoriesAndOldPeriods() {
        val absences = listOf(
            Fixtures.absence("a", AbsenceCategory.ANNUAL_LEAVE, today.minusDays(10), today.minusDays(1)),
            Fixtures.absence("b", AbsenceCategory.MEDICAL_VISIT, today.minusDays(5), today.minusDays(5)),
            Fixtures.absence("c", AbsenceCategory.SICK_LEAVE, today.minusYears(5), today.minusYears(5).plusDays(30)),
            Fixtures.absence("d", AbsenceCategory.SICK_LEAVE, today.minusDays(2), today.minusDays(1)),
        )
        val stats = SickLeaveCalculator.calculate(absences, ContractType.PERMANENT, today)
        assertEquals(2, stats.daysInWindow)
    }

    @Test
    fun sickLeaveClipsAbsencesOverlappingWindowStart() {
        val windowStart = today.minusYears(3).plusDays(1)
        val absence = Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, windowStart.minusDays(9), windowStart.plusDays(4))
        assertEquals(5, SickLeaveCalculator.calculate(listOf(absence), ContractType.PERMANENT, today).daysInWindow)
    }

    @Test
    fun sickLeaveCeilingCapsRemainingDaysAtZero() {
        val absence = Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, today.minusDays(599), today)
        val stats = SickLeaveCalculator.calculate(listOf(absence), ContractType.PERMANENT, today)
        assertEquals(0, stats.daysRemaining)
        assertEquals(1f, stats.progress, 0f)
        assertEquals(180, stats.daysAtFiftyPercent)
    }

    @Test
    fun fixedTermAppliesNineMonthsTrienniumAndThreePaidMonthsPerYear() {
        val absence = Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 19))
        val stats = SickLeaveCalculator.calculate(listOf(absence), ContractType.FIXED_TERM_UNTIL_30_JUNE, today)
        assertTrue(stats.tiersApplicable)
        assertEquals(com.nunziotech.koradest.core.domain.calc.SickLeaveRegime.FIXED_TERM, stats.regime)
        assertEquals(50, stats.daysInCurrentSchoolYear)
        assertEquals(30, stats.daysAtFullPay)
        assertEquals(0, stats.daysAtNinetyPercent)
        assertEquals(20, stats.daysAtFiftyPercent)
        assertEquals(220, stats.daysRemaining)
    }

    @Test
    fun shortSubstitutionAppliesThirtyDaysAtFiftyPercentPerYear() {
        val absence = Fixtures.absence("a", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 12))
        val stats = SickLeaveCalculator.calculate(listOf(absence), ContractType.SHORT_SUBSTITUTION, today)
        assertTrue(stats.tiersApplicable)
        assertEquals(com.nunziotech.koradest.core.domain.calc.SickLeaveRegime.SHORT_SUBSTITUTION, stats.regime)
        assertEquals(12, stats.daysInWindow)
        assertEquals(0, stats.daysAtFullPay)
        assertEquals(12, stats.daysAtFiftyPercent)
        assertEquals(18, stats.daysRemaining)
    }

    @Test
    fun tiersAreNotApplicableWithoutContract() {
        assertFalse(SickLeaveCalculator.calculate(emptyList(), null, today).tiersApplicable)
    }

    @Test
    fun budgetSummaryComputesBalanceRateAndCategoryOrder() {
        val entries = listOf(
            Fixtures.entry("1", 200_000, BudgetCategory.SALARY),
            Fixtures.entry("2", 50_000, BudgetCategory.HOUSING_UTILITIES),
            Fixtures.entry("3", 40_000, BudgetCategory.GROCERIES),
            Fixtures.entry("4", 20_000, BudgetCategory.GROCERIES),
        )
        val summary = BudgetCalculator.summarize(entries)
        assertEquals(200_000L, summary.incomeCents)
        assertEquals(110_000L, summary.expenseCents)
        assertEquals(90_000L, summary.balanceCents)
        assertEquals(4_500, summary.savingsRateBasisPoints)
        assertEquals(listOf(BudgetCategory.GROCERIES, BudgetCategory.HOUSING_UTILITIES), summary.expenseByCategory.keys.toList())
    }

    @Test
    fun budgetSavingsRateIsUndefinedWithoutIncomeAndClampedWhenOverspent() {
        assertNull(BudgetCalculator.summarize(listOf(Fixtures.entry("1", 100, BudgetCategory.GROCERIES))).savingsRateBasisPoints)
        val overspent = listOf(Fixtures.entry("1", 100, BudgetCategory.SALARY), Fixtures.entry("2", 900, BudgetCategory.GROCERIES))
        assertEquals(-10_000, BudgetCalculator.summarize(overspent).savingsRateBasisPoints)
    }

    @Test
    fun budgetFiltersByMonth() {
        val entries = listOf(
            Fixtures.entry("1", 1, BudgetCategory.GROCERIES, LocalDate.of(2026, 5, 31)),
            Fixtures.entry("2", 1, BudgetCategory.GROCERIES, LocalDate.of(2026, 6, 1)),
        )
        assertEquals(listOf("2"), BudgetCalculator.forMonth(entries, YearMonth.of(2026, 6)).map { it.id })
    }

    @Test
    fun payslipBreakdownAggregatesByYear() {
        val payslips = listOf(
            Fixtures.payslip("a", YearMonth.of(2026, 1), 150_000, 200_000),
            Fixtures.payslip("b", YearMonth.of(2026, 2), 150_000, 200_000),
            Fixtures.payslip("c", YearMonth.of(2025, 12), 100_000, 130_000),
        )
        assertEquals(listOf(2026, 2025), PayslipAnalytics.years(payslips))
        val breakdown = PayslipAnalytics.breakdown(payslips, 2026)
        assertEquals(2, breakdown.payslipCount)
        assertEquals(400_000L, breakdown.grossCents)
        assertEquals(300_000L, breakdown.netCents)
        assertEquals(100_000L, breakdown.deductionsCents)
        assertEquals(listOf("INPS", "IRPEF").sorted(), breakdown.topDeductions.map { it.first }.sorted())
    }
}
