package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ForecastReason { STABLE, VARIABLE, FEW_DATA, GAPS, EXTRAS_EXCLUDED, ABSENCES }

data class NextPaymentForecast(
    val month: YearMonth,
    val expectedNetCents: Long,
    val minNetCents: Long,
    val maxNetCents: Long,
    val probabilityPercent: Int,
    val absenceDeductionCents: Long = 0L,
    val expectedDate: LocalDate? = null,
    val reason: ForecastReason = ForecastReason.STABLE,
    val typicalErrorPercent: Int? = null,
)

object NextPaymentForecaster {
    private const val Window = 6
    private const val MaxStaleMonths = 3L
    private const val ExtraFactor = 1.5
    private const val BacktestSamples = 4
    private const val MinHistoryForBacktest = 3
    private const val FewDataLimit = 4
    private const val RegularityLimit = 0.9

    fun forecast(payslips: List<Payslip>, today: LocalDate, absenceDeductionCents: Long = 0L): NextPaymentForecast? {
        val sorted = payslips.filter { it.netCents > 0L }.sortedBy { it.referenceMonth }
        val recentAll = sorted.takeLast(Window)
        if (recentAll.size < 2) return null
        val last = recentAll.last().referenceMonth
        if (ChronoUnit.MONTHS.between(last, YearMonth.from(today)) > MaxStaleMonths) return null
        val rawMedian = median(recentAll.map { it.netCents })
        val recent = recentAll.filter { it.netCents <= rawMedian * ExtraFactor }
        if (recent.size < 2) return null
        val excluded = recentAll.size - recent.size
        val nets = recent.map { it.netCents }.sorted()
        val median = median(nets)
        val spread = nets.last() - nets.first()
        val regularity = if (median == 0L) 0.0 else 1.0 - (spread.toDouble() / median).coerceIn(0.0, 1.0)
        val consecutive = recent.zipWithNext().count { (a, b) -> a.referenceMonth.plusMonths(1) == b.referenceMonth }
        val continuity = consecutive.toDouble() / (recent.size - 1)
        val probability = (30 + 40 * regularity + 25 * continuity).toInt().coerceIn(10, 95)
        val next = last.plusMonths(1)
        val upcoming = if (next.atDay(1).isBefore(today.withDayOfMonth(1))) YearMonth.from(today) else next
        val deduction = absenceDeductionCents.coerceAtLeast(0L)
        val adjustedProbability = if (deduction > 0L) (probability - 10).coerceAtLeast(10) else probability
        val days = recent.mapNotNull { it.payableOn?.dayOfMonth }.sorted()
        val expectedDate = days.takeIf { it.isNotEmpty() }
            ?.let { upcoming.atDay(it[it.size / 2].coerceAtMost(upcoming.lengthOfMonth())) }
        val reason = when {
            deduction > 0L -> ForecastReason.ABSENCES
            excluded > 0 -> ForecastReason.EXTRAS_EXCLUDED
            recent.size < FewDataLimit -> ForecastReason.FEW_DATA
            continuity < 1.0 -> ForecastReason.GAPS
            regularity < RegularityLimit -> ForecastReason.VARIABLE
            else -> ForecastReason.STABLE
        }
        return NextPaymentForecast(
            upcoming,
            (median - deduction).coerceAtLeast(0L),
            (nets.first() - deduction).coerceAtLeast(0L),
            (nets.last() - deduction).coerceAtLeast(0L),
            adjustedProbability,
            deduction,
            expectedDate,
            reason,
            typicalError(sorted),
        )
    }

    private fun median(values: List<Long>): Long = values.sorted().let { it[it.size / 2] }

    private fun typicalError(sorted: List<Payslip>): Int? {
        if (sorted.size < MinHistoryForBacktest) return null
        val errors = (2 until sorted.size).map { index ->
            val history = sorted.subList(0, index).takeLast(Window).map { it.netCents }
            val actual = sorted[index].netCents
            abs(median(history) - actual).toDouble() / actual
        }.takeLast(BacktestSamples)
        return (errors.average() * 100).roundToInt()
    }
}
