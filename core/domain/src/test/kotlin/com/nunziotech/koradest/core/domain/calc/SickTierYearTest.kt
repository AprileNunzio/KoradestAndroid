package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class SickTierYearTest {

    private val today = LocalDate.of(2026, 12, 1)

    @Test
    fun daysOfPreviousYearsDoNotCountAsThisYearCost() {
        val absences = listOf(
            Absence("1", AbsenceCategory.SICK_LEAVE, LocalDate.of(2024, 10, 1), LocalDate.of(2025, 6, 30), "P", ""),
        )
        val (ninety, fifty) = SickLeaveCalculator.currentYearTierDays(absences, today)
        assertEquals(0, ninety)
        assertEquals(0, fifty)
    }

    @Test
    fun currentYearDaysFallInTheCorrectTier() {
        val absences = listOf(
            Absence("1", AbsenceCategory.SICK_LEAVE, LocalDate.of(2024, 10, 1), LocalDate.of(2025, 6, 30), "P", ""),
            Absence("2", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), "Q", ""),
        )
        val (ninety, fifty) = SickLeaveCalculator.currentYearTierDays(absences, today)
        assertEquals(30, ninety.coerceAtLeast(0) + fifty)
    }
}
