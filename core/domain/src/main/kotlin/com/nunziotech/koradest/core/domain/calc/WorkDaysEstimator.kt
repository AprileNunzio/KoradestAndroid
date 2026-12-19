package com.nunziotech.koradest.core.domain.calc

import java.time.LocalDate
import java.time.YearMonth

object WorkDaysEstimator {

    private const val FullYearDays = 365

    fun estimate(
        year: Int,
        permanent: Boolean,
        payslipMonths: Set<YearMonth>,
        serviceStart: LocalDate?,
        serviceEnd: LocalDate?,
        extraIntervals: List<ClosedRange<LocalDate>> = emptyList(),
    ): Int {
        if (permanent) return FullYearDays
        val yearStart = LocalDate.of(year, 1, 1)
        val yearEnd = LocalDate.of(year, 12, 31)
        val days = HashSet<LocalDate>()
        payslipMonths.filter { it.year == year }.forEach { month ->
            var day = month.atDay(1)
            val last = month.atEndOfMonth()
            while (!day.isAfter(last)) {
                days.add(day)
                day = day.plusDays(1)
            }
        }
        if (serviceStart != null && serviceEnd != null && !serviceEnd.isBefore(serviceStart)) {
            var day = maxOf(serviceStart, yearStart)
            val last = minOf(serviceEnd, yearEnd)
            while (!day.isAfter(last)) {
                days.add(day)
                day = day.plusDays(1)
            }
        }
        extraIntervals.forEach { range ->
            var day = maxOf(range.start, yearStart)
            val last = minOf(range.endInclusive, yearEnd)
            while (!day.isAfter(last)) {
                days.add(day)
                day = day.plusDays(1)
            }
        }
        return if (days.isEmpty()) FullYearDays else days.size.coerceAtMost(FullYearDays)
    }
}
