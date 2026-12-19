package com.nunziotech.koradest.core.domain.calc

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkingCalendarTest {

    @Test
    fun easterMondayIsComputed() {
        assertEquals(LocalDate.of(2026, 4, 6), WorkingCalendar.easterMonday(2026))
        assertEquals(LocalDate.of(2025, 4, 21), WorkingCalendar.easterMonday(2025))
    }

    @Test
    fun weekendsAndHolidaysAreNotWorkingDays() {
        assertFalse(WorkingCalendar.isWorkingDay(LocalDate.of(2026, 12, 19)))
        assertFalse(WorkingCalendar.isWorkingDay(LocalDate.of(2026, 12, 25)))
        assertFalse(WorkingCalendar.isWorkingDay(LocalDate.of(2026, 4, 6)))
        assertTrue(WorkingCalendar.isWorkingDay(LocalDate.of(2026, 12, 18)))
    }

    @Test
    fun previousWorkingDaySkipsWeekendAndHolidays() {
        assertEquals(LocalDate.of(2026, 12, 24), WorkingCalendar.previousWorkingDay(LocalDate.of(2026, 12, 27)))
        assertEquals(LocalDate.of(2026, 12, 18), WorkingCalendar.previousWorkingDay(LocalDate.of(2026, 12, 20)))
    }
}
