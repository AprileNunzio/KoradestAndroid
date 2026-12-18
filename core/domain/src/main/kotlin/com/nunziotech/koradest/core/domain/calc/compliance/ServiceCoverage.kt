package com.nunziotech.koradest.core.domain.calc.compliance

import com.nunziotech.koradest.core.model.CurrentService
import java.time.LocalDate

object ServiceCoverage {

    fun isInService(current: CurrentService?, today: LocalDate): Boolean = current?.isRunning(today) == true

    fun contractDaysInSchoolYear(
        current: CurrentService?,
        today: LocalDate,
        intervals: List<ClosedRange<LocalDate>> = emptyList(),
    ): Int? {
        if (current == null) return null
        val syStart = LocalDate.of(if (today.monthValue >= 9) today.year else today.year - 1, 9, 1)
        val syEnd = syStart.plusYears(1).minusDays(1)
        val ranges = intervals.ifEmpty { listOf(current.start..current.end) }
            .mapNotNull { range ->
                val start = maxOf(range.start, syStart)
                val end = minOf(range.endInclusive, syEnd)
                if (end.isBefore(start)) null else start to end
            }
            .sortedBy { it.first }
        var total = 0L
        var cursor: LocalDate? = null
        for ((start, end) in ranges) {
            val from = cursor?.let { maxOf(start, it) } ?: start
            if (!end.isBefore(from)) total += java.time.temporal.ChronoUnit.DAYS.between(from, end) + 1
            cursor = maxOf(cursor ?: end.plusDays(1), end.plusDays(1))
        }
        return total.toInt()
    }

    fun covers(intervals: List<ClosedRange<LocalDate>>, start: LocalDate, end: LocalDate): Boolean {
        if (end.isBefore(start)) return false
        var cursor = start
        val sorted = intervals.sortedBy { it.start }
        for (range in sorted) {
            if (range.start.isAfter(cursor)) return false
            if (!range.endInclusive.isBefore(cursor)) cursor = range.endInclusive.plusDays(1)
            if (cursor.isAfter(end)) return true
        }
        return cursor.isAfter(end)
    }
}
