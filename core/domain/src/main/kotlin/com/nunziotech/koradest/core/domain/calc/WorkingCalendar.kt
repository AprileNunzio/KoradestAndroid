package com.nunziotech.koradest.core.domain.calc

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay

object WorkingCalendar {

    private val FixedHolidays = setOf(
        MonthDay.of(1, 1),
        MonthDay.of(1, 6),
        MonthDay.of(4, 25),
        MonthDay.of(5, 1),
        MonthDay.of(6, 2),
        MonthDay.of(8, 15),
        MonthDay.of(11, 1),
        MonthDay.of(12, 8),
        MonthDay.of(12, 25),
        MonthDay.of(12, 26),
    )

    fun isWorkingDay(date: LocalDate): Boolean =
        date.dayOfWeek != DayOfWeek.SATURDAY &&
            date.dayOfWeek != DayOfWeek.SUNDAY &&
            MonthDay.from(date) !in FixedHolidays &&
            date != easterMonday(date.year)

    fun previousWorkingDay(date: LocalDate): LocalDate {
        var day = date
        while (!isWorkingDay(day)) day = day.minusDays(1)
        return day
    }

    fun easterMonday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate.of(year, month, day).plusDays(1)
    }
}
