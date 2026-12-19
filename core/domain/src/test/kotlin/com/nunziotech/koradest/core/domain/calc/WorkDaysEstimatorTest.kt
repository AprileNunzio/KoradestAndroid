package com.nunziotech.koradest.core.domain.calc

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkDaysEstimatorTest {

    @Test
    fun permanentStaffAlwaysCountsTheFullYear() {
        assertEquals(365, WorkDaysEstimator.estimate(2025, true, emptySet(), null, null))
    }

    @Test
    fun shortContractCountsOnlyItsOwnDays() {
        val days = WorkDaysEstimator.estimate(2025, false, emptySet(), LocalDate.of(2025, 2, 1), LocalDate.of(2025, 5, 31))
        assertEquals(120, days)
    }

    @Test
    fun overlappingPayslipMonthsAndServiceCountEachDayOnce() {
        val months = setOf(YearMonth.of(2025, 2), YearMonth.of(2025, 3))
        val days = WorkDaysEstimator.estimate(2025, false, months, LocalDate.of(2025, 3, 1), LocalDate.of(2025, 4, 30))
        assertEquals(28 + 31 + 30, days)
    }

    @Test
    fun contractCrossingTheYearOnlyCountsThatYear() {
        val days = WorkDaysEstimator.estimate(2025, false, emptySet(), LocalDate.of(2024, 9, 1), LocalDate.of(2025, 6, 30))
        assertEquals(181, days)
    }

    @Test
    fun withoutAnyInformationItFallsBackToTheFullYear() {
        assertEquals(365, WorkDaysEstimator.estimate(2025, false, emptySet(), null, null))
    }

    @Test
    fun shortContractDeductionIsLimitedByTheMinimumFloor() {
        val days = WorkDaysEstimator.estimate(2025, false, emptySet(), LocalDate.of(2025, 2, 1), LocalDate.of(2025, 5, 31))
        assertEquals(138_000L, FiscalRules.employmentDeductionCents(900_000L, days, true))
        assertEquals(69_000L, FiscalRules.employmentDeductionCents(900_000L, days, false))
    }

    @Test
    fun separateServiceIntervalsInTheSameYearAreSummed() {
        val intervals = listOf(
            LocalDate.of(2024, 1, 1)..LocalDate.of(2024, 3, 31),
            LocalDate.of(2024, 5, 1)..LocalDate.of(2024, 7, 31),
            LocalDate.of(2024, 9, 1)..LocalDate.of(2024, 12, 31),
        )
        assertEquals(305, WorkDaysEstimator.estimate(2024, false, emptySet(), null, null, intervals))
    }
}
