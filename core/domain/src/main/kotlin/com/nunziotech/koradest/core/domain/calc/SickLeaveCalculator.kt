package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.ContractType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class SickLeaveRegime {
    PERMANENT,
    FIXED_TERM,
    SHORT_SUBSTITUTION,
    UNKNOWN,
}

data class SickLeaveStats(
    val daysInWindow: Int,
    val daysAtFullPay: Int,
    val daysAtNinetyPercent: Int,
    val daysAtFiftyPercent: Int,
    val daysRemaining: Int,
    val progress: Float,
    val tiersApplicable: Boolean,
    val regime: SickLeaveRegime = if (tiersApplicable) SickLeaveRegime.PERMANENT else SickLeaveRegime.UNKNOWN,
    val ceilingDays: Int = SickLeaveCalculator.CeilingDays,
    val daysUnpaid: Int = 0,
    val daysInCurrentSchoolYear: Int = daysInWindow,
    val fullPayLimit: Int = SickLeaveCalculator.FullPayDays,
    val ninetyPercentLimit: Int = SickLeaveCalculator.NinetyPercentDays,
    val fiftyPercentLimit: Int = SickLeaveCalculator.FiftyPercentDays,
)

object SickLeaveCalculator {
    const val WindowYears = 3L
    const val FullPayDays = 270
    const val NinetyPercentDays = 90
    const val FiftyPercentDays = 180
    const val CeilingDays = FullPayDays + NinetyPercentDays + FiftyPercentDays

    const val FixedTermTrienniumCeiling = 270
    const val FixedTermFullPayYearDays = 30
    const val FixedTermFiftyPercentYearDays = 60
    const val FixedTermUnpaidTrienniumDays = 180

    const val ShortSubstitutionCeiling = 30

    fun schoolYearStart(today: LocalDate): LocalDate =
        LocalDate.of(if (today.monthValue >= 9) today.year else today.year - 1, 9, 1)

    fun calculate(absences: List<Absence>, contractType: ContractType?, today: LocalDate): SickLeaveStats {
        val sick = absences.filter { it.category.countsTowardSickLeaveCeiling }
        val syStart = schoolYearStart(today)
        val syEnd = LocalDate.of(syStart.year + 1, 8, 31)
        val yearDays = sick.sumOf { overlapDays(it, syStart, minOf(today, syEnd)) }
        val rollingStart = today.minusYears(WindowYears).plusDays(1)
        val rollingDays = sick.sumOf { overlapDays(it, rollingStart, today) }

        return when (contractType) {
            ContractType.PERMANENT -> {
                val full = rollingDays.coerceAtMost(FullPayDays)
                val ninety = (rollingDays - FullPayDays).coerceIn(0, NinetyPercentDays)
                val fifty = (rollingDays - FullPayDays - NinetyPercentDays).coerceIn(0, FiftyPercentDays)
                SickLeaveStats(
                    daysInWindow = rollingDays,
                    daysAtFullPay = full,
                    daysAtNinetyPercent = ninety,
                    daysAtFiftyPercent = fifty,
                    daysRemaining = (CeilingDays - rollingDays).coerceAtLeast(0),
                    progress = (rollingDays.toFloat() / CeilingDays).coerceIn(0f, 1f),
                    tiersApplicable = true,
                    regime = SickLeaveRegime.PERMANENT,
                    ceilingDays = CeilingDays,
                    daysUnpaid = 0,
                    daysInCurrentSchoolYear = yearDays,
                    fullPayLimit = FullPayDays,
                    ninetyPercentLimit = NinetyPercentDays,
                    fiftyPercentLimit = FiftyPercentDays,
                )
            }
            ContractType.FIXED_TERM_UNTIL_31_AUGUST, ContractType.FIXED_TERM_UNTIL_30_JUNE -> {
                val trienniumStart = syStart.minusYears(2)
                val trienniumDays = sick.sumOf { overlapDays(it, trienniumStart, today) }
                val full = yearDays.coerceAtMost(FixedTermFullPayYearDays)
                val fifty = (yearDays - FixedTermFullPayYearDays).coerceIn(0, FixedTermFiftyPercentYearDays)
                val unpaid = (yearDays - FixedTermFullPayYearDays - FixedTermFiftyPercentYearDays)
                    .coerceAtLeast(0)
                    .coerceAtMost((FixedTermTrienniumCeiling - full - fifty).coerceAtLeast(0))
                SickLeaveStats(
                    daysInWindow = trienniumDays,
                    daysAtFullPay = full,
                    daysAtNinetyPercent = 0,
                    daysAtFiftyPercent = fifty,
                    daysRemaining = (FixedTermTrienniumCeiling - trienniumDays).coerceAtLeast(0),
                    progress = (trienniumDays.toFloat() / FixedTermTrienniumCeiling).coerceIn(0f, 1f),
                    tiersApplicable = true,
                    regime = SickLeaveRegime.FIXED_TERM,
                    ceilingDays = FixedTermTrienniumCeiling,
                    daysUnpaid = unpaid,
                    daysInCurrentSchoolYear = yearDays,
                    fullPayLimit = FixedTermFullPayYearDays,
                    ninetyPercentLimit = 0,
                    fiftyPercentLimit = FixedTermFiftyPercentYearDays,
                )
            }
            ContractType.SHORT_SUBSTITUTION -> {
                val fifty = yearDays.coerceAtMost(ShortSubstitutionCeiling)
                SickLeaveStats(
                    daysInWindow = yearDays,
                    daysAtFullPay = 0,
                    daysAtNinetyPercent = 0,
                    daysAtFiftyPercent = fifty,
                    daysRemaining = (ShortSubstitutionCeiling - yearDays).coerceAtLeast(0),
                    progress = (yearDays.toFloat() / ShortSubstitutionCeiling).coerceIn(0f, 1f),
                    tiersApplicable = true,
                    regime = SickLeaveRegime.SHORT_SUBSTITUTION,
                    ceilingDays = ShortSubstitutionCeiling,
                    daysUnpaid = 0,
                    daysInCurrentSchoolYear = yearDays,
                    fullPayLimit = 0,
                    ninetyPercentLimit = 0,
                    fiftyPercentLimit = ShortSubstitutionCeiling,
                )
            }
            null -> SickLeaveStats(
                daysInWindow = rollingDays,
                daysAtFullPay = 0,
                daysAtNinetyPercent = 0,
                daysAtFiftyPercent = 0,
                daysRemaining = (CeilingDays - rollingDays).coerceAtLeast(0),
                progress = (rollingDays.toFloat() / CeilingDays).coerceIn(0f, 1f),
                tiersApplicable = false,
                regime = SickLeaveRegime.UNKNOWN,
                ceilingDays = CeilingDays,
                daysUnpaid = 0,
                daysInCurrentSchoolYear = yearDays,
                fullPayLimit = 0,
                ninetyPercentLimit = 0,
                fiftyPercentLimit = 0,
            )
        }
    }

    fun currentYearTierDays(absences: List<Absence>, today: LocalDate): Pair<Int, Int> {
        val sick = absences.filter { it.category.countsTowardSickLeaveCeiling }
        val syStart = schoolYearStart(today)
        val rollingStart = today.minusYears(WindowYears).plusDays(1)
        val yearDays = sick.sumOf { overlapDays(it, syStart, today) }
        val windowDays = sick.sumOf { overlapDays(it, rollingStart, today) }
        val prior = (windowDays - yearDays).coerceAtLeast(0)
        val end = prior + yearDays
        val ninety = rangeOverlap(prior, end, FullPayDays, FullPayDays + NinetyPercentDays)
        val fifty = rangeOverlap(prior, end, FullPayDays + NinetyPercentDays, FullPayDays + NinetyPercentDays + FiftyPercentDays)
        return ninety to fifty
    }

    private fun rangeOverlap(from: Int, to: Int, tierFrom: Int, tierTo: Int): Int =
        (minOf(to, tierTo) - maxOf(from, tierFrom)).coerceAtLeast(0)

    private fun overlapDays(absence: Absence, windowStart: LocalDate, windowEnd: LocalDate): Int {
        val start = maxOf(absence.startDate, windowStart)
        val end = minOf(absence.endDate, windowEnd)
        return if (end.isBefore(start)) 0 else (ChronoUnit.DAYS.between(start, end) + 1).toInt()
    }
}
