package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Tax730InsuranceTest {

    private fun entry(description: String, category: BudgetCategory, notes: String = "") =
        BudgetEntry("x", LocalDate.of(2026, 3, 1), description, 50_000L, category, false, notes, null)

    @Test
    fun carLiabilityInsuranceIsNotDeductible() {
        assertFalse(Tax730Calculator.isDeductible(entry("RC auto", BudgetCategory.INSURANCE)))
    }

    @Test
    fun lifeInsuranceIsDeductible() {
        assertTrue(Tax730Calculator.isDeductible(entry("Polizza vita", BudgetCategory.INSURANCE)))
    }

    @Test
    fun explicitTagOverridesFilter() {
        assertTrue(Tax730Calculator.isDeductible(entry("Polizza casa", BudgetCategory.INSURANCE, "#730")))
    }

    @Test
    fun healthStaysDeductible() {
        assertTrue(Tax730Calculator.isDeductible(entry("Visita", BudgetCategory.HEALTH)))
    }
}

class Tax730InsuranceCapTest {

    private fun entry(description: String, cents: Long) =
        BudgetEntry("x", LocalDate.of(2026, 3, 1), description, cents, BudgetCategory.INSURANCE, false, "", null)

    @Test
    fun longTermCareHasItsOwnCap() {
        val summary = Tax730Calculator.summarize(
            entries = listOf(entry("Polizza vita", 80_000L), entry("Polizza non autosufficienza", 200_000L)),
            plan = com.nunziotech.koradest.core.model.FamilyPlan(),
            certificates = emptyList(),
            taxYear = 2026,
        )
        org.junit.Assert.assertEquals(53_000L + 129_114L, summary.insuranceCents)
    }
}
