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
