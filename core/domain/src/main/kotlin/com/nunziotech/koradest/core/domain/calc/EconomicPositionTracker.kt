package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class DetectedEconomicPosition(
    val monthlyCents: Long,
    val monthsSeen: Int,
    val sinceMonth: YearMonth,
)

data class ServicePeriod(val start: LocalDate, val end: LocalDate)

data class EconomicPositionEligibility(
    val monthsServed: Int,
    val monthsRequired: Int,
    val monthsMissing: Int,
    val eligible: Boolean,
    val eligibleFrom: LocalDate?,
)

object EconomicPositionTracker {
    const val YearsRequired = 5
    private val Marker = Regex("posizione\\s+economica", RegexOption.IGNORE_CASE)

    fun detect(payslips: List<Payslip>): DetectedEconomicPosition? {
        val hits = payslips.mapNotNull { payslip ->
            val amount = payslip.earnings
                .filter { Marker.containsMatchIn(it.description) && it.amountCents > 0L }
                .sumOf { it.amountCents }
            if (amount > 0L) payslip.referenceMonth to amount else null
        }.sortedBy { it.first }
        if (hits.isEmpty()) return null
        val latest = hits.last().second
        return DetectedEconomicPosition(
            monthlyCents = latest,
            monthsSeen = hits.map { it.first }.distinct().size,
            sinceMonth = hits.first().first,
        )
    }

    fun eligibility(periods: List<ServicePeriod>, today: LocalDate): EconomicPositionEligibility {
        val cutoff = LocalDate.of(today.year - 1, 12, 31)
        val months = periods
            .filter { !it.end.isBefore(it.start) }
            .map { ServicePeriod(it.start, minOf(it.end, cutoff)) }
            .filter { !it.end.isBefore(it.start) }
            .flatMap { monthsBetween(it) }
            .toSet()
        val required = YearsRequired * 12
        val served = months.size
        val missing = (required - served).coerceAtLeast(0)
        val from = if (missing == 0) null else LocalDate.of(today.year, 1, 1).plusMonths(missing.toLong())
        return EconomicPositionEligibility(served, required, missing, missing == 0, from)
    }

    private fun monthsBetween(period: ServicePeriod): List<YearMonth> {
        val first = YearMonth.from(period.start)
        val count = ChronoUnit.MONTHS.between(first, YearMonth.from(period.end)).toInt()
        return (0..count).filter { offset ->
            val month = first.plusMonths(offset.toLong())
            val from = maxOf(period.start, month.atDay(1))
            val to = minOf(period.end, month.atEndOfMonth())
            ChronoUnit.DAYS.between(from, to) + 1 >= 15 || (offset == 0 && period.start.dayOfMonth == 1)
        }.map { first.plusMonths(it.toLong()) }
    }
}
