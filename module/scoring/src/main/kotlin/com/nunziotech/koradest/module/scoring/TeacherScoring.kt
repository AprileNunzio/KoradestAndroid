package com.nunziotech.koradest.module.scoring

import java.time.LocalDate

data class TeacherYearSummary(
    val schoolYear: Int,
    val days: Int,
    val validYear: Boolean,
    val februaryContinuity: Boolean,
    val specificMilli: Int,
    val aspecificMilli: Int,
)

data class TeacherScoringSummary(
    val years: List<TeacherYearSummary>,
    val validYears: Int,
    val totalDays: Int,
    val specificTotalMilli: Int,
    val aspecificTotalMilli: Int,
)

object TeacherScoring {

    const val ValidYearDays = 180
    private const val MaxYearSpecificMilli = 12_000

    fun evaluate(services: List<ServicePeriod>, asOf: LocalDate = LocalDate.MAX): TeacherScoringSummary {
        val teaching = services
            .filter { it.kind == ServiceKind.OTHER_SCHOOL && !it.start.isAfter(asOf) }
            .map { period ->
                val clippedEnd = minOf(period.end, asOf)
                period.start..clippedEnd
            }
            .filterNot { it.endInclusive.isBefore(it.start) }

        val daysByYear = mutableMapOf<Int, MutableSet<Long>>()
        for (interval in teaching) {
            var day = interval.start.toEpochDay()
            val end = interval.endInclusive.toEpochDay()
            while (day <= end) {
                val date = LocalDate.ofEpochDay(day)
                val schoolYear = ThirdBandEngine.schoolYearOf(date)
                daysByYear.getOrPut(schoolYear) { HashSet() }.add(day)
                day++
            }
        }

        val summaries = daysByYear.entries
            .sortedByDescending { it.key }
            .map { (schoolYear, daysSet) ->
                val days = daysSet.size
                val continuity = hasFebruaryContinuity(schoolYear, daysSet)
                val valid = days >= ValidYearDays || continuity
                val specific = if (continuity) MaxYearSpecificMilli else specificPointsMilli(days)
                val aspecific = specific / 2
                TeacherYearSummary(
                    schoolYear = schoolYear,
                    days = days,
                    validYear = valid,
                    februaryContinuity = continuity,
                    specificMilli = specific,
                    aspecificMilli = aspecific,
                )
            }

        return TeacherScoringSummary(
            years = summaries,
            validYears = summaries.count { it.validYear },
            totalDays = summaries.sumOf { it.days },
            specificTotalMilli = summaries.sumOf { it.specificMilli },
            aspecificTotalMilli = summaries.sumOf { it.aspecificMilli },
        )
    }

    internal fun specificPointsMilli(days: Int): Int = when {
        days >= 166 -> 12_000
        days >= 136 -> 10_000
        days >= 106 -> 8_000
        days >= 76 -> 6_000
        days >= 46 -> 4_000
        days >= 16 -> 2_000
        else -> 0
    }

    private fun hasFebruaryContinuity(schoolYear: Int, daysSet: Set<Long>): Boolean {
        val feb1 = LocalDate.of(schoolYear + 1, 2, 1).toEpochDay()
        val june10 = LocalDate.of(schoolYear + 1, 6, 10).toEpochDay()
        var day = feb1
        while (day <= june10) {
            if (day !in daysSet) return false
            day++
        }
        return true
    }
}
