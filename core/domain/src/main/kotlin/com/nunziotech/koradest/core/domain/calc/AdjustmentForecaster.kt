package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import java.time.YearMonth

enum class ForecastConfidence { LOW, MEDIUM, HIGH }

data class AdjustmentForecast(
    val year: Int,
    val monthsObserved: Int,
    val projectedGrossCents: Long,
    val expectedIrpefCents: Long,
    val projectedWithheldCents: Long,
    val adjustmentCents: Long,
    val confidence: ForecastConfidence,
)

object AdjustmentForecaster {
    private val TaxMarkers = listOf("irpef", "ritenut", "imposta")
    private val LocalMarkers = listOf("addizional")

    fun forecast(
        year: Int,
        payslips: List<Payslip>,
        socialBasisPoints: Int = GrossNetCalculator.DefaultSocialBasisPoints,
        workDays: Int = 365,
        fixedTerm: Boolean = false,
    ): AdjustmentForecast? {
        val ordinary = payslips
            .filter { it.referenceMonth.year == year && it.grossCents > 0L }
            .groupBy { it.referenceMonth }
            .mapValues { (_, slips) -> slips.maxBy { it.grossCents } }
        if (ordinary.isEmpty()) return null
        val months = ordinary.size
        val gross = ordinary.values.sumOf { it.grossCents }
        val withheld = ordinary.values.sumOf { slip ->
            slip.deductions
                .filter { line ->
                    val text = line.description.lowercase()
                    TaxMarkers.any { it in text } && LocalMarkers.none { it in text }
                }
                .sumOf { it.amountCents }
        }
        val projectedGross = gross * 12L / months
        val projectedWithheld = withheld * 12L / months
        val expected = GrossNetCalculator.annual(projectedGross, year, socialBasisPoints, 0, workDays, fixedTerm).irpefCents
        val confidence = when {
            months >= 9 && withheld > 0L -> ForecastConfidence.HIGH
            months >= 4 && withheld > 0L -> ForecastConfidence.MEDIUM
            else -> ForecastConfidence.LOW
        }
        return AdjustmentForecast(year, months, projectedGross, expected, projectedWithheld, expected - projectedWithheld, confidence)
    }

    fun observedMonths(payslips: List<Payslip>, year: Int): List<YearMonth> =
        payslips.filter { it.referenceMonth.year == year }.map { it.referenceMonth }.distinct().sorted()
}
