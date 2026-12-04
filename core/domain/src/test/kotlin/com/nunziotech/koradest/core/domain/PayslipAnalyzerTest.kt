package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.PayslipAnalyzer
import com.nunziotech.koradest.core.domain.calc.PayslipPdfCategory
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PayslipAnalyzerTest {

    @Test
    fun parsesPdfLinesIntoStructuredPayrollCategories() {
        val text = """
            STIPENDIO TABELLARE 1.480,50
            COMPENSO INDIV. ACCESSORIO C.I.A. 84,30
            RITENUTE PREVIDENZIALI INPS 142,10
            IRPEF ORDINARIA 235,40
            ADDIZIONALE REGIONALE 24,50
            ADDIZIONALE COMUNALE 11,20
            DETRAZIONI LAVORO DIPENDENTE 118,00
            NETTO A PAGARE 1.269,60
        """.trimIndent()
        val analysis = PayslipAnalyzer.analyzeText(text)
        val byCat = analysis.items.associateBy { it.category }
        assertEquals(148_050L, byCat[PayslipPdfCategory.BASE_PAY]?.amountCents)
        assertEquals(8_430L, byCat[PayslipPdfCategory.ALLOWANCE]?.amountCents)
        assertEquals(23_540L, byCat[PayslipPdfCategory.IRPEF]?.amountCents)
        assertEquals(126_960L, byCat[PayslipPdfCategory.NET]?.amountCents)
        assertTrue(byCat[PayslipPdfCategory.IRPEF]?.isDeduction == true)
    }

    @Test
    fun comparesPayslipWithPreviousMonthAndHighlightsDrivers() {
        val prev = Payslip(
            id = "p1",
            indexName = "p1",
            referenceMonth = YearMonth.of(2026, 9),
            netCents = 135_000L,
            grossCents = 175_000L,
            deductionsCents = 40_000L,
            payableOn = LocalDate.of(2026, 9, 23),
            producedOn = LocalDate.of(2026, 9, 15),
            issueType = "Ordinaria",
            administration = "MIM",
            earnings = listOf(PayslipLine("001", "Stipendio tabellare", 175_000L)),
            deductions = listOf(PayslipLine("900", "IRPEF", 40_000L)),
            pdfStored = false,
        )
        val curr = prev.copy(
            id = "p2",
            referenceMonth = YearMonth.of(2026, 10),
            netCents = 148_000L,
            grossCents = 190_000L,
            deductionsCents = 42_000L,
            earnings = listOf(
                PayslipLine("001", "Stipendio tabellare", 175_000L),
                PayslipLine("050", "Arretrati", 15_000L),
            ),
            deductions = listOf(PayslipLine("900", "IRPEF", 42_000L)),
        )
        val lastYear = prev.copy(
            id = "p0",
            referenceMonth = YearMonth.of(2025, 10),
            netCents = 130_000L,
        )
        assertEquals("p1", PayslipAnalyzer.previousOf(curr, listOf(lastYear, prev, curr))?.id)
        assertEquals("p0", PayslipAnalyzer.sameMonthLastYearOf(curr, listOf(lastYear, prev, curr))?.id)
        val comparison = PayslipAnalyzer.compare(curr, prev)
        assertEquals(135_000L, comparison.previousNetCents)
        assertEquals(13_000L, comparison.netDeltaCents)
        assertEquals("Arretrati", comparison.topChanges.first().description)
        assertEquals(15_000L, comparison.topChanges.first().deltaCents)
        val yearComparison = PayslipAnalyzer.compare(curr, lastYear)
        assertEquals(130_000L, yearComparison.previousNetCents)
        assertEquals(18_000L, yearComparison.netDeltaCents)
    }

    @Test
    fun extractsNoipaMessagesFromPdfText() {
        val text = """
            STIPENDIO TABELLARE 1.480,50
            NETTO A PAGARE 1.269,60
            MESSAGGI
            Trattenuta per recupero debito conguaglio fiscale anno precedente
            Eventuali comunicazioni sono disponibili sul portale NoiPA
            TOTALE NETTO 1.269,60
        """.trimIndent()
        val analysis = PayslipAnalyzer.analyzeText(text)
        assertEquals(2, analysis.messages.size)
        assertTrue(analysis.messages.first().contains("conguaglio fiscale"))
    }
}
