package com.nunziotech.koradest.core.domain.rules

import com.nunziotech.koradest.core.domain.calc.FiscalRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiscalYearRulesTest {

    @Test
    fun exposesVerifiedParametersForEachSupportedYear() {
        assertEquals(listOf(2022, 2023, 2024, 2025, 2026), FiscalYearRulesRegistry.supportedYears)
        assertEquals(35L, FiscalYearRulesRegistry.forYear(2025).secondRatePercent)
        assertEquals(33L, FiscalYearRulesRegistry.forYear(2026).secondRatePercent)
        assertEquals(516_457L, FiscalYearRulesRegistry.forYear(2025).pensionFundDeductionCapCents)
        assertEquals(530_000L, FiscalYearRulesRegistry.forYear(2026).pensionFundDeductionCapCents)
        assertEquals(145_672L, FiscalYearRulesRegistry.forYear(2026).naspiThresholdCents)
        assertEquals(158_470L, FiscalYearRulesRegistry.forYear(2026).naspiCapCents)
        assertTrue(FiscalYearRulesRegistry.supportedYears.all { FiscalYearRulesRegistry.forYear(it).source.isNotBlank() })
    }

    @Test
    fun clampsUnsupportedYearsToTheNearestSupportedOne() {
        assertFalse(FiscalYearRulesRegistry.isSupported(2030))
        assertEquals(2026, FiscalYearRulesRegistry.forYear(2030).year)
        assertEquals(2022, FiscalYearRulesRegistry.forYear(2019).year)
    }

    @Test
    fun grossIrpefFollowsTheRulesOfTheTaxYear() {
        assertEquals(889_000L, FiscalRules.grossIrpefCents(3_500_000L, 2025))
        assertEquals(875_000L, FiscalRules.grossIrpefCents(3_500_000L, 2026))
        assertEquals(35, FiscalRules.marginalRatePercent(3_500_000L, 2025))
        assertEquals(33, FiscalRules.marginalRatePercent(3_500_000L, 2026))
        assertEquals(43, FiscalRules.marginalRatePercent(6_000_000L, 2026))
        assertEquals(0L, FiscalRules.grossIrpefCents(0L, 2026))
    }

    @Test
    fun educationAndPensionFundCapsDependOnTheYear() {
        assertEquals(80_000L, FiscalRules.educationCapPerChildCents(2024))
        assertEquals(100_000L, FiscalRules.educationCapPerChildCents(2025))
        assertEquals(516_457L, FiscalRules.pensionFundDeductionCapCents(2025))
        assertEquals(530_000L, FiscalRules.pensionFundDeductionCapCents(2026))
    }

    @Test
    fun fourBracketsApplyBefore2024() {
        assertEquals(345_000L, FiscalRules.grossIrpefCents(1_500_000L, 2023))
        assertEquals(470_000L, FiscalRules.grossIrpefCents(2_000_000L, 2023))
        assertEquals(25, FiscalRules.marginalRatePercent(2_000_000L, 2022))
        assertEquals(43, FiscalRules.marginalRatePercent(6_000_000L, 2022))
    }

    @Test
    fun childDeductionFollowsAgeLimitFrom2025() {
        assertTrue(FiscalRules.childDeductionEligible(25, 2025, false))
        assertFalse(FiscalRules.childDeductionEligible(30, 2025, false))
        assertTrue(FiscalRules.childDeductionEligible(32, 2025, true))
        assertTrue(FiscalRules.childDeductionEligible(32, 2024, false))
        assertFalse(FiscalRules.childDeductionEligible(20, 2024, false))
    }

    @Test
    fun renovationRateFollowsYearAndResidence() {
        assertEquals(50, FiscalRules.renovationRatePercent(2024, false))
        assertEquals(36, FiscalRules.renovationRatePercent(2026, false))
        assertEquals(50, FiscalRules.renovationRatePercent(2026, true))
        assertEquals(30, FiscalRules.renovationRatePercent(2027, false))
    }

    @Test
    fun spouseDeductionHasIncomeBandSupplements() {
        assertEquals(69_000L, FiscalRules.spouseDeductionCents(2_000_000L))
        assertEquals(70_000L, FiscalRules.spouseDeductionCents(2_910_000L))
        assertEquals(72_000L, FiscalRules.spouseDeductionCents(3_480_000L))
    }
}
