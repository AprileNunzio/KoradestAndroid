package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.payslip.Reliability
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayslipBreakdownMapperTest {

    private fun remote(net: Long = 120_500L) = Payslip(
        id = "p1",
        indexName = "i",
        referenceMonth = YearMonth.of(2026, 11),
        netCents = net,
        grossCents = net,
        deductionsCents = 0L,
        issueType = "Ordinaria",
        administration = "MIM",
        producedOn = null,
        payableOn = null,
        earnings = emptyList(),
        deductions = emptyList(),
        pdfStored = true,
    )

    @Test
    fun fillsGrossDeductionsAndLinesFromReliableParse() {
        val enriched = checkNotNull(PayslipBreakdownMapper.enrich(remote(), ParsedPayslipFixture.parsed()))
        assertEquals(160_000L, enriched.grossCents)
        assertEquals(39_500L, enriched.deductionsCents)
        assertEquals(listOf(150_000L, 10_000L), enriched.earnings.map { it.amountCents })
        assertEquals(listOf(14_000L, 5_000L, 500L, 20_000L), enriched.deductions.map { it.amountCents })
        assertEquals(enriched.deductionsCents, enriched.deductions.sumOf { it.amountCents })
        assertEquals(enriched.netCents, enriched.grossCents - enriched.deductionsCents)
        assertTrue(enriched.hasBreakdown)
    }

    @Test
    fun rejectsUnreliableOrMismatchedNet() {
        assertNull(PayslipBreakdownMapper.enrich(remote(), ParsedPayslipFixture.parsed(Reliability.LOW)))
        assertNull(PayslipBreakdownMapper.enrich(remote(net = 199_999L), ParsedPayslipFixture.parsed()))
        assertNull(PayslipBreakdownMapper.enrich(remote(), null))
    }
}
