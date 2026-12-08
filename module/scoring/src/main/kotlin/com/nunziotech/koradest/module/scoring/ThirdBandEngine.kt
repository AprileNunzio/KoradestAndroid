package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.module.scoring.decrees.DecreeId
import com.nunziotech.koradest.module.scoring.decrees.DecreeRegistry
import com.nunziotech.koradest.module.scoring.decrees.HistoricalTitleResolver
import java.time.LocalDate

object ThirdBandEngine {
    fun schoolYearOf(date: LocalDate): Int = if (date.monthValue >= 9) date.year else date.year - 1

    fun gradeMilli(grade: GradeFraction?): Int {
        if (grade == null || grade.denominator <= 0 || grade.numerator < 0 || grade.numerator > grade.denominator) return 0
        val scaled = grade.numerator.toLong() * 1000L
        val centesimi = (scaled * 2 + grade.denominator) / (2L * grade.denominator)
        return (centesimi * 10).toInt()
    }

    fun evaluate(
        profile: AtaProfile,
        input: ScoringProfile,
        decreeId: DecreeId = DecreeId.LatestThirdBand,
        asOf: LocalDate = LocalDate.MAX,
    ): ThirdBandResult {
        val table = DecreeRegistry.table(decreeId)
        val grade = gradeMilli(input.grade)
        val culture = HistoricalTitleResolver.resolveCultureLines(
            profile = profile,
            input = input,
            decreeId = decreeId,
            asOf = asOf,
        )
        val applicable = input.services
            .filter { it.isClassified && (it.kind != ServiceKind.PROFILE_SPECIFIC || it.role == profile) }
            .filterNot { it.end.isBefore(it.start) }
        val claimed = HashSet<Long>()
        val buckets = HashMap<Triple<Int, ServiceKind, SchoolSector>, Int>()
        var discarded = 0
        val ordered = applicable.sortedWith(
            compareByDescending<ServicePeriod> {
                table.serviceRate(profile, it.kind).effectiveMonthlyMilli(it.sector)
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
                val rate = table.serviceRate(profile, kind)
                val months = monthsOf(days, table.daysPerMonth, table.fractionThresholdDays, table.maxMonthsPerYear)
                val raw = months * rate.effectiveMonthlyMilli(sector)
                val milli = minOf(raw, rate.yearCapMilli)
                ServiceLine(year, kind, sector, days, months, milli, raw > rate.yearCapMilli)
            }
        val years = lines.groupBy { it.schoolYear }.map { (year, items) ->
            val sum = items.sumOf { it.milli }
            val ceiling = items.maxOf { table.serviceRate(profile, it.kind).yearCapMilli }
            YearTotal(year, minOf(sum, ceiling), sum > ceiling)
        }.sortedBy { it.schoolYear }
        val total = grade + culture.sumOf { it.milli } + years.sumOf { it.milli }
        return ThirdBandResult(profile, grade, culture, lines, years, discarded, total, decreeId = decreeId)
    }

    fun whatIf(
        profile: AtaProfile,
        base: ScoringProfile,
        extra: ScoringProfile,
        decreeId: DecreeId = DecreeId.LatestThirdBand,
    ): WhatIf {
        val merged = base.copy(
            grade = extra.grade ?: base.grade,
            culture = base.culture + extra.culture,
            services = base.services + extra.services,
            titles = base.titles + extra.titles,
        )
        return WhatIf(evaluate(profile, base, decreeId), evaluate(profile, merged, decreeId))
    }

    internal fun monthsOf(
        days: Int,
        daysPerMonth: Int = ThirdBandRules.DaysPerMonth,
        fractionThresholdDays: Int = ThirdBandRules.FractionThresholdDays,
        maxMonthsPerYear: Int = ThirdBandRules.MaxMonthsPerYear,
    ): Int {
        val full = days / daysPerMonth
        val rest = days % daysPerMonth
        return minOf(full + if (rest > fractionThresholdDays) 1 else 0, maxMonthsPerYear)
    }
}
