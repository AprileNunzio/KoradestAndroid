package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.ContractType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class SickLeaveStats(
    val daysInWindow: Int,
    val daysAtFullPay: Int,
    val daysAtNinetyPercent: Int,
    val daysAtFiftyPercent: Int,
    val daysRemaining: Int,
    val progress: Float,
    val tiersApplicable: Boolean,
)

object SickLeaveCalculator {
    const val WindowYears = 3L
    const val FullPayDays = 270
    const val NinetyPercentDays = 90
    const val FiftyPercentDays = 180
    const val CeilingDays = FullPayDays + NinetyPercentDays + FiftyPercentDays

    fun calculate(absences: List<Absence>, contractType: ContractType?, today: LocalDate): SickLeaveStats {
        val windowStart = today.minusYears(WindowYears).plusDays(1)
        val days = absences
            .filter { it.category.countsTowardSickLeaveCeiling }
            .sumOf { overlapDays(it, windowStart, today) }
        val applicable = contractType == ContractType.PERMANENT
        val full = days.coerceAtMost(FullPayDays)
        val ninety = (days - FullPayDays).coerceIn(0, NinetyPercentDays)
        val fifty = (days - FullPayDays - NinetyPercentDays).coerceIn(0, FiftyPercentDays)
        return SickLeaveStats(
            daysInWindow = days,
            daysAtFullPay = full,
            daysAtNinetyPercent = ninety,
            daysAtFiftyPercent = fifty,
            daysRemaining = (CeilingDays - days).coerceAtLeast(0),
            progress = (days.toFloat() / CeilingDays).coerceIn(0f, 1f),
            tiersApplicable = applicable,
        )
    }

    private fun overlapDays(absence: Absence, windowStart: LocalDate, windowEnd: LocalDate): Int {
        val start = maxOf(absence.startDate, windowStart)
        val end = minOf(absence.endDate, windowEnd)
        return if (end.isBefore(start)) 0 else (ChronoUnit.DAYS.between(start, end) + 1).toInt()
    }
}
