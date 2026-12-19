package com.nunziotech.koradest.module.scoring

import java.time.LocalDate

object PreRoleRecognition {

    private const val ValidYearDays = 180
    private const val FullRecognitionYears = 4
    private const val MonthsPerYear = 12
    private const val ReducedMonthsPerYear = 8
    private const val DaysPerMonth = 30

    fun estimateMonths(input: ScoringProfile, tenureStart: LocalDate): Int {
        val days = input.services
            .filter { it.kind != ServiceKind.UNCLASSIFIED && it.start.isBefore(tenureStart) }
            .flatMap { period ->
                val last = minOf(period.end, tenureStart.minusDays(1))
                generateSequence(period.start) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.toList()
            }
            .toSet()
        val byYear = days.groupBy { if (it.monthValue >= 9) it.year else it.year - 1 }
        val validYears = byYear.filterValues { it.size >= ValidYearDays }
        val ata = input.services.any { it.role != null }
        val months = if (ata) {
            validYears.keys.sorted().withIndex().sumOf { (index, _) ->
                if (index < FullRecognitionYears) MonthsPerYear else ReducedMonthsPerYear
            }
        } else {
            validYears.values.sumOf { it.size } / DaysPerMonth
        }
        return months.coerceIn(0, Seniority.MaxRecognisedMonths)
    }
}
