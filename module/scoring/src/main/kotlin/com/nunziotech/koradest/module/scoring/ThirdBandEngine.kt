package com.nunziotech.koradest.module.scoring

import java.time.LocalDate

object ThirdBandEngine {
    fun schoolYearOf(date: LocalDate): Int = if (date.monthValue >= 9) date.year else date.year - 1

    fun gradeMilli(grade: GradeFraction?): Int {
        if (grade == null || grade.denominator <= 0 || grade.numerator < 0 || grade.numerator > grade.denominator) return 0
        val scaled = grade.numerator.toLong() * 1000L
        val centesimi = (scaled * 2 + grade.denominator) / (2L * grade.denominator)
        return (centesimi * 10).toInt()
    }

    fun evaluate(profile: AtaProfile, input: ScoringProfile): ThirdBandResult {
        val grade = gradeMilli(input.grade)
        val culture = ThirdBandRules.applicableCulture(profile)
            .filter { it in input.culture }
            .map { CultureLine(it, requireNotNull(ThirdBandRules.cultureMilli(profile, it))) }
        val applicable = input.services
            .filter { it.kind != ServiceKind.PROFILE_SPECIFIC || it.role == profile }
            .filterNot { it.end.isBefore(it.start) }
        val claimed = HashSet<Long>()
        val buckets = HashMap<Triple<Int, ServiceKind, SchoolSector>, Int>()
        var discarded = 0
        val ordered = applicable.sortedWith(
            compareByDescending<ServicePeriod> {
                ThirdBandRules.effectiveMonthlyMilli(ThirdBandRules.serviceRate(profile, it.kind), it.kind, it.sector)
            }.thenBy { it.start },
        )
        for (period in ordered) {
            var day = period.start.toEpochDay()
            val last = period.end.toEpochDay()
            while (day <= last) {
                if (claimed.add(day)) {
                    val key = Triple(schoolYearOf(LocalDate.ofEpochDay(day)), period.kind, period.sector)
                    buckets.merge(key, 1, Int::plus)
                } else {
                    discarded++
                }
                day++
            }
        }
        val lines = buckets.entries
            .sortedWith(compareBy({ it.key.first }, { it.key.second }, { it.key.third }))
            .map { (key, days) ->
                val (year, kind, sector) = key
                val rate = ThirdBandRules.serviceRate(profile, kind)
                val months = monthsOf(days)
                val raw = months * ThirdBandRules.effectiveMonthlyMilli(rate, kind, sector)
                val milli = minOf(raw, rate.yearCapMilli)
                ServiceLine(year, kind, sector, days, months, milli, raw > rate.yearCapMilli)
            }
        val years = lines.groupBy { it.schoolYear }.map { (year, items) ->
            val sum = items.sumOf { it.milli }
            val ceiling = items.maxOf { ThirdBandRules.serviceRate(profile, it.kind).yearCapMilli }
            YearTotal(year, minOf(sum, ceiling), sum > ceiling)
        }.sortedBy { it.schoolYear }
        val total = grade + culture.sumOf { it.milli } + years.sumOf { it.milli }
        return ThirdBandResult(profile, grade, culture, lines, years, discarded, total)
    }

    fun whatIf(profile: AtaProfile, base: ScoringProfile, extra: ScoringProfile): WhatIf {
        val merged = base.copy(
            grade = extra.grade ?: base.grade,
            culture = base.culture + extra.culture,
            services = base.services + extra.services,
        )
        return WhatIf(evaluate(profile, base), evaluate(profile, merged))
    }

    internal fun monthsOf(days: Int): Int {
        val full = days / ThirdBandRules.DaysPerMonth
        val rest = days % ThirdBandRules.DaysPerMonth
        return minOf(full + if (rest > ThirdBandRules.FractionThresholdDays) 1 else 0, ThirdBandRules.MaxMonthsPerYear)
    }
}
