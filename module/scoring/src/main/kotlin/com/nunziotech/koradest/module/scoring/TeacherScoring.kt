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

enum class TeacherTitleKind(val milliPoints: Int) {
    HABILITATION(12_000),
    TFA_SUPPORT(9_000),
    PHD(12_000),
    CLIL(3_000),
    LANGUAGE_B2(3_000),
    LANGUAGE_C1(4_000),
    LANGUAGE_C2(6_000),
    MASTER_1500H(1_000),
    DIGITAL_CERT(500),
}

data class TeacherClassScore(
    val classCode: String,
    val specificMilli: Int,
    val aspecificMilli: Int,
    val titlesMilli: Int,
    val validYears: Int,
    val years: List<TeacherYearSummary>,
) {
    val totalMilli: Int get() = specificMilli + aspecificMilli + titlesMilli
}

object TeacherScoring {

    const val ValidYearDays = 180
    private const val MaxYearSpecificMilli = 12_000
    private const val MaxDigitalCerts = 4

    fun evaluate(
        services: List<ServicePeriod>,
        asOf: LocalDate = LocalDate.MAX,
        scrutinyDatesByYear: Map<Int, LocalDate> = emptyMap(),
    ): TeacherScoringSummary {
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
                val continuity = hasFebruaryContinuity(schoolYear, daysSet, scrutinyDatesByYear[schoolYear])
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

    fun evaluateByClass(
        services: List<ServicePeriod>,
        targetClassCode: String,
        teacherTitles: List<TeacherTitleKind> = emptyList(),
        asOf: LocalDate = LocalDate.MAX,
        scrutinyDatesByYear: Map<Int, LocalDate> = emptyMap(),
    ): TeacherClassScore {
        val normalizedTarget = targetClassCode.trim().uppercase()
        val teaching = services.filter { it.kind == ServiceKind.OTHER_SCHOOL && !it.start.isAfter(asOf) }
        val specificServices = teaching.filter {
            val code = it.teachingClassCode.trim().uppercase()
            code.isEmpty() || code == normalizedTarget
        }
        val aspecificServices = teaching.filter {
            val code = it.teachingClassCode.trim().uppercase()
            code.isNotEmpty() && code != normalizedTarget
        }
        val specificSummary = evaluate(specificServices, asOf, scrutinyDatesByYear)
        val aspecificSummary = evaluate(aspecificServices, asOf, scrutinyDatesByYear)
        val titlesMilli = evaluateTitles(teacherTitles)
        return TeacherClassScore(
            classCode = normalizedTarget,
            specificMilli = specificSummary.specificTotalMilli,
            aspecificMilli = aspecificSummary.aspecificTotalMilli,
            titlesMilli = titlesMilli,
            validYears = (specificSummary.years.filter { it.validYear }.map { it.schoolYear } +
                aspecificSummary.years.filter { it.validYear }.map { it.schoolYear }).toSet().size,
            years = specificSummary.years,
        )
    }

    fun evaluateTitles(titles: List<TeacherTitleKind>): Int {
        var total = 0
        var digitalCount = 0
        var highestLang = 0
        for (title in titles) {
            when (title) {
                TeacherTitleKind.DIGITAL_CERT -> {
                    if (digitalCount < MaxDigitalCerts) {
                        total += title.milliPoints
                        digitalCount++
                    }
                }
                TeacherTitleKind.LANGUAGE_B2,
                TeacherTitleKind.LANGUAGE_C1,
                TeacherTitleKind.LANGUAGE_C2 -> {
                    if (title.milliPoints > highestLang) highestLang = title.milliPoints
                }
                else -> total += title.milliPoints
            }
        }
        return total + highestLang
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

    private fun hasFebruaryContinuity(
        schoolYear: Int,
        daysSet: Set<Long>,
        customScrutinyDate: LocalDate? = null,
    ): Boolean {
        val feb1 = LocalDate.of(schoolYear + 1, 2, 1).toEpochDay()
        val scrutiny = (customScrutinyDate ?: LocalDate.of(schoolYear + 1, 6, 10)).toEpochDay()
        if (scrutiny < feb1) return false
        var day = feb1
        while (day <= scrutiny) {
            if (day !in daysSet) return false
            day++
        }
        return true
    }
}
