package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomicPositionAndGrossNetTest {

    private fun payslip(month: YearMonth, lines: List<PayslipLine>) = Payslip(
        id = month.toString(),
        indexName = "",
        referenceMonth = month,
        netCents = 100_000L,
        grossCents = 150_000L,
        deductionsCents = 50_000L,
        issueType = "",
        administration = "",
        producedOn = null,
        payableOn = null,
        earnings = lines,
        deductions = emptyList(),
        pdfStored = false,
    )

    @Test
    fun detectsPositionFromEarnings() {
        val slips = listOf(
            payslip(YearMonth.of(2026, 11), listOf(PayslipLine("1", "POSIZIONE ECONOMICA", 6_000L))),
            payslip(YearMonth.of(2026, 12), listOf(PayslipLine("1", "Posizione economica", 6_000L))),
        )
        val found = EconomicPositionTracker.detect(slips)
        assertNotNull(found)
        assertEquals(6_000L, found!!.monthlyCents)
        assertEquals(2, found.monthsSeen)
    }

    @Test
    fun noPositionWhenAbsent() {
        val slips = listOf(payslip(YearMonth.of(2026, 12), listOf(PayslipLine("1", "STIPENDIO", 100_000L))))
        assertNull(EconomicPositionTracker.detect(slips))
    }

    @Test
    fun fiveYearsExcludeCurrentYear() {
        val today = LocalDate.of(2026, 12, 18)
        val full = EconomicPositionTracker.eligibility(
            listOf(ServicePeriod(LocalDate.of(2021, 1, 1), LocalDate.of(2026, 12, 31))),
            today,
        )
        assertEquals(60, full.monthsServed)
        assertTrue(full.eligible)
        val short = EconomicPositionTracker.eligibility(
            listOf(ServicePeriod(LocalDate.of(2022, 1, 1), LocalDate.of(2026, 12, 31))),
            today,
        )
        assertEquals(48, short.monthsServed)
        assertEquals(12, short.monthsMissing)
        assertFalse(short.eligible)
    }

    @Test
    fun overlappingPeriodsCountOnce() {
        val result = EconomicPositionTracker.eligibility(
            listOf(
                ServicePeriod(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
                ServicePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 12, 31)),
            ),
            LocalDate.of(2026, 1, 10),
        )
        assertEquals(12, result.monthsServed)
    }

    @Test
    fun extraGrossGivesLessNet() {
        val extra = GrossNetCalculator.extraNetCents(2_000_000L, 100_000L, 2026)
        assertTrue(extra in 40_000L..90_000L)
        val annual = GrossNetCalculator.annual(2_000_000L, 2026)
        assertEquals(annual.taxableCents - annual.irpefCents - annual.surchargeCents, annual.netCents)
    }
}
