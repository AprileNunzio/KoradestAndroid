package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.PayslipPdfCategory
import com.nunziotech.koradest.core.domain.calc.StructuredPayslipAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StructuredPayslipAnalysisTest {

    private val analysis = StructuredPayslipAnalysis.fromParsed(ParsedPayslipFixture.parsed(), listOf("avviso"))

    @Test
    fun mapsEachItemToItsCategory() {
        val byCategory = analysis.items.groupBy { it.category }
        assertEquals(150_000L, byCategory.getValue(PayslipPdfCategory.BASE_PAY).single().amountCents)
        assertEquals(10_000L, byCategory.getValue(PayslipPdfCategory.ALLOWANCE).single().amountCents)
        assertEquals(14_000L, byCategory.getValue(PayslipPdfCategory.SOCIAL_SECURITY).single().amountCents)
        assertEquals(20_000L, byCategory.getValue(PayslipPdfCategory.LOAN_OR_UNION).single().amountCents)
    }

    @Test
    fun reportsNetTaxAndCreditOnce() {
        assertEquals(5_000L, analysis.items.single { it.category == PayslipPdfCategory.IRPEF }.amountCents)
        assertEquals(25_000L, analysis.items.single { it.category == PayslipPdfCategory.TAX_CREDIT }.amountCents)
        assertEquals(120_500L, analysis.items.single { it.category == PayslipPdfCategory.NET }.amountCents)
    }

    @Test
    fun marksDebitedArrearsAsDeduction() {
        val arrears = analysis.items.single { it.category == PayslipPdfCategory.ARREARS }
        assertTrue(arrears.isDeduction)
        assertEquals(listOf("avviso"), analysis.messages)
    }
}
