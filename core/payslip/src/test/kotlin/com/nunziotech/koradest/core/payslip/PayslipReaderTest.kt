package com.nunziotech.koradest.core.payslip

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

class PayslipReaderTest {

    @Test
    fun readsOrdinaryPayslipWithThirteenth() {
        val parsed = checkNotNull(PayslipReader.read(SyntheticPayslips.december()))
        assertEquals(YearMonth.of(2026, 12), parsed.header.period)
        assertEquals("TEST0001", parsed.header.payslipId)
        assertEquals(SeveranceRegime.TFR, parsed.header.severanceRegime)
        assertEquals("KA43", parsed.header.qualification)
        assertEquals("Tempo indeterminato", parsed.header.contractType)
        assertEquals(LocalDate.of(2026, 12, 23).month, parsed.header.payableOn?.month)
        assertEquals(25_000L, parsed.familyDeductions?.totalCents)
        assertEquals(329_000L, parsed.totals.earningsCents)
        assertEquals(93_778L, parsed.totals.deductionsCents)
        assertEquals(235_222L, parsed.totals.netCents)
        assertEquals(25_000L, parsed.totals.cessionableFifthCents)
        assertEquals(36_504L, parsed.subtotals.socialSecurityCents)
        assertEquals(42_274L, parsed.subtotals.taxNetCents)
        assertEquals(1_800_000L, parsed.progressives.taxableCurrentYearCents)
        assertEquals(2_300, parsed.progressives.maximumRateBasisPoints)
        assertEquals(Reliability.HIGH, parsed.reliability)
        assertTrue(parsed.checks.all { it.passed })
    }

    @Test
    fun classifiesItemsByCode() {
        val parsed = checkNotNull(PayslipReader.read(SyntheticPayslips.december()))
        val byCategory = parsed.items.groupBy { it.category }
        assertEquals(110_000L, byCategory.getValue(PayslipCategory.BASE_SALARY).single().amountCents)
        assertEquals(50_000L, byCategory.getValue(PayslipCategory.INTEGRATIVE_INDEMNITY).single().amountCents)
        assertEquals(160_000L, byCategory.getValue(PayslipCategory.THIRTEENTH).single().amountCents)
        val loan = byCategory.getValue(PayslipCategory.LOAN_ASSIGNMENT).single()
        assertEquals(15_000L, loan.amountCents)
        assertEquals("10/2035", loan.dueLabel)
        val severance = byCategory.getValue(PayslipCategory.SEVERANCE_CONTRIBUTION).single()
        assertEquals(250, severance.rateBasisPoints)
        assertEquals(80, severance.rateOnPercent)
        assertEquals(320_000L, severance.baseCents)
    }

    @Test
    fun readsAdjustmentsAndDebitedArrears() {
        val parsed = checkNotNull(PayslipReader.read(SyntheticPayslips.november()))
        assertEquals(YearMonth.of(2026, 11), parsed.header.period)
        assertEquals(107_374L, parsed.totals.netCents)
        val adjustments = parsed.items.filter { it.section == PayslipSection.ADJUSTMENTS }
        assertEquals(3, adjustments.size)
        assertEquals(18_000L, adjustments.sumOf { it.amountCents })
        assertTrue(adjustments.all { it.column == AmountColumn.DEDUCTION && it.dueLabel == "11/2026" })
        assertEquals(PayslipCategory.TAX_RETURN_BALANCE, adjustments.last().category)
        val arrears = parsed.items.single { it.category == PayslipCategory.CURRENT_YEAR_DIFFERENCES }
        assertEquals(AmountColumn.DEDUCTION, arrears.column)
        assertEquals(500L, arrears.amountCents)
        assertEquals(Reliability.HIGH, parsed.reliability)
    }

    @Test
    fun flagsPayslipThatDoesNotAddUp() {
        val parsed = checkNotNull(PayslipReader.read(SyntheticPayslips.december(tamperedNet = "2.400,00")))
        assertEquals(Reliability.LOW, parsed.reliability)
        assertTrue(parsed.checks.any { it.id == "net_identity" && !it.passed })
    }

    @Test
    fun keepsUnknownItemsAndLowersReliability() {
        val parsed = checkNotNull(PayslipReader.read(SyntheticPayslips.december(unknownCode = true)))
        val unknown = parsed.items.single { it.category == PayslipCategory.UNCLASSIFIED }
        assertEquals("999/ZZ9", unknown.code)
        assertEquals(9_000L, unknown.amountCents)
        assertEquals(Reliability.MEDIUM, parsed.reliability)
    }

    @Test
    fun returnsNullForDocumentsWithoutText() {
        assertNull(PayslipReader.read(ByteArray(0)))
        assertNull(PayslipReader.read("%PDF-1.4\n%%EOF".toByteArray()))
    }
}
