package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import java.time.LocalDate
import java.time.YearMonth

data class NextPaymentForecast(
    val month: YearMonth,
    val expectedNetCents: Long,
    val minNetCents: Long,
    val maxNetCents: Long,
    val probabilityPercent: Int,
    val absenceDeductionCents: Long = 0L,
)

object NextPaymentForecaster {
    private const val Window = 6

    fun forecast(payslips: List<Payslip>, today: LocalDate, absenceDeductionCents: Long = 0L): NextPaymentForecast? {
        val recent = payslips
            .filter { it.netCents > 0L }
            .sortedBy { it.referenceMonth }
            .takeLast(Window)
        if (recent.size < 2) return null
        val nets = recent.map { it.netCents }.sorted()
        val median = nets[nets.size / 2]
        val spread = nets.last() - nets.first()
        val regularity = if (median == 0L) 0.0 else 1.0 - (spread.toDouble() / median).coerceIn(0.0, 1.0)
        val consecutive = recent.zipWithNext().count { (a, b) -> a.referenceMonth.plusMonths(1) == b.referenceMonth }
        val continuity = consecutive.toDouble() / (recent.size - 1)
        val probability = (30 + 40 * regularity + 25 * continuity).toInt().coerceIn(10, 95)
        val next = recent.last().referenceMonth.plusMonths(1)
        val upcoming = if (next.atDay(1).isBefore(today.withDayOfMonth(1))) YearMonth.from(today) else next
        val deduction = absenceDeductionCents.coerceAtLeast(0L)
        val adjustedProbability = if (deduction > 0L) (probability - 10).coerceAtLeast(10) else probability
        return NextPaymentForecast(
            upcoming,
            (median - deduction).coerceAtLeast(0L),
            (nets.first() - deduction).coerceAtLeast(0L),
            (nets.last() - deduction).coerceAtLeast(0L),
            adjustedProbability,
            deduction,
        )
    }
}
