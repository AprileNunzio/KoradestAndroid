package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForecastersTest {

    private fun slip(month: YearMonth, gross: Long, net: Long, tax: Long) = Payslip(
        id = month.toString(),
        indexName = "",
        referenceMonth = month,
        netCents = net,
        grossCents = gross,
        deductionsCents = gross - net,
        issueType = "",
        administration = "",
        producedOn = null,
        payableOn = null,
        earnings = emptyList(),
        deductions = listOf(PayslipLine("1", "IRPEF", tax)),
        pdfStored = false,
    )

    @Test
    fun segmentsUnionOverlappingDays() {
        val result = AnnualSegments.summarize(
            2024,
            listOf(
                ProfileSegment("Docente", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 3, 31), 600_000L, true),
                ProfileSegment("Assistente tecnico", LocalDate.of(2024, 5, 1), LocalDate.of(2024, 7, 31), 600_000L, true),
                ProfileSegment("Collaboratore", LocalDate.of(2024, 9, 1), LocalDate.of(2024, 12, 31), 800_000L, true),
            ),
        )
        assertEquals(91 + 92 + 122, result.workDays)
        assertEquals(2_000_000L, result.totalGrossCents)
        assertEquals(3, result.shares.size)
        assertTrue(result.fixedTerm)
    }

    @Test
    fun segmentsOutsideYearAreIgnored() {
        val result = AnnualSegments.summarize(
            2024,
            listOf(ProfileSegment("X", LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 1), 100L, false)),
        )
        assertEquals(0, result.workDays)
        assertTrue(result.shares.isEmpty())
    }

    @Test
    fun adjustmentForecastNeedsData() {
        assertNull(AdjustmentForecaster.forecast(2026, emptyList()))
    }

    @Test
    fun adjustmentForecastProjectsYear() {
        val slips = (1..10).map { slip(YearMonth.of(2026, it), 200_000L, 150_000L, 20_000L) }
        val forecast = AdjustmentForecaster.forecast(2026, slips)
        assertNotNull(forecast)
        assertEquals(2_400_000L, forecast!!.projectedGrossCents)
        assertEquals(240_000L, forecast.projectedWithheldCents)
        assertEquals(ForecastConfidence.HIGH, forecast.confidence)
        assertEquals(forecast.expectedIrpefCents - 240_000L, forecast.adjustmentCents)
    }

    @Test
    fun nextPaymentRegularHistoryIsLikely() {
        val slips = (1..6).map { slip(YearMonth.of(2026, it), 200_000L, 150_000L, 20_000L) }
        val forecast = NextPaymentForecaster.forecast(slips, LocalDate.of(2026, 6, 20))
        assertNotNull(forecast)
        assertEquals(YearMonth.of(2026, 7), forecast!!.month)
        assertEquals(150_000L, forecast.expectedNetCents)
        assertTrue(forecast.probabilityPercent >= 90)
    }

    @Test
    fun nextPaymentIrregularIsLessLikely() {
        val slips = listOf(
            slip(YearMonth.of(2026, 1), 200_000L, 150_000L, 0L),
            slip(YearMonth.of(2026, 4), 200_000L, 60_000L, 0L),
        )
        val forecast = NextPaymentForecaster.forecast(slips, LocalDate.of(2026, 5, 2))!!
        assertTrue(forecast.probabilityPercent < 60)
    }

    @Test
    fun nextPaymentNeedsHistory() {
        assertNull(NextPaymentForecaster.forecast(emptyList(), LocalDate.of(2026, 5, 2)))
    }

    @Test
    fun absenceDeductionLowersNextPaymentForecast() {
        val slips = (1..4).map { slip(YearMonth.of(2026, it), 250_000L, 200_000L, 30_000L) }
        val today = LocalDate.of(2026, 5, 10)
        val base = NextPaymentForecaster.forecast(slips, today)!!
        val reduced = NextPaymentForecaster.forecast(slips, today, 10_000L)!!
        assertEquals(base.expectedNetCents - 10_000L, reduced.expectedNetCents)
        assertTrue(reduced.probabilityPercent < base.probabilityPercent)
    }

    @Test
    fun nextPaymentExpectedDateUsesMedianPayDay() {
        val slips = (1..4).map { slip(YearMonth.of(2024, it), 300_000L, 200_000L, 40_000L).copy(payableOn = LocalDate.of(2024, it, 23)) }
        val forecast = NextPaymentForecaster.forecast(slips, LocalDate.of(2024, 4, 28))
        assertEquals(LocalDate.of(2024, 5, 23), forecast?.expectedDate)
    }

    @Test
    fun nextPaymentIgnoresExtraordinaryPayslips() {
        val slips = listOf(200_000L, 200_000L, 200_000L, 420_000L, 200_000L).mapIndexed { index, net ->
            slip(YearMonth.of(2026, index + 1), 300_000L, net, 30_000L)
        }
        val forecast = NextPaymentForecaster.forecast(slips, LocalDate.of(2026, 5, 20))!!
        assertEquals(200_000L, forecast.expectedNetCents)
        assertEquals(ForecastReason.EXTRAS_EXCLUDED, forecast.reason)
    }

    @Test
    fun nextPaymentIsHiddenWhenHistoryIsStale() {
        val slips = (1..4).map { slip(YearMonth.of(2025, it), 300_000L, 200_000L, 30_000L) }
        assertNull(NextPaymentForecaster.forecast(slips, LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun nextPaymentReportsTypicalError() {
        val slips = listOf(200_000L, 200_000L, 220_000L, 200_000L, 200_000L).mapIndexed { index, net ->
            slip(YearMonth.of(2026, index + 1), 300_000L, net, 30_000L)
        }
        val forecast = NextPaymentForecaster.forecast(slips, LocalDate.of(2026, 5, 20))!!
        assertNotNull(forecast.typicalErrorPercent)
        assertTrue(forecast.typicalErrorPercent!! in 0..10)
    }
}
