package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.EsperoProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FondoEsperoTaxSavingTest {

    private fun simulate(gross: Long, employeeBps: Int, year: Int) = FondoEsperoSimulator.simulate(
        annualGrossCents = gross,
        payslipEsperoAnnualCents = 0L,
        profile = EsperoProfile(
            enrolled = true,
            employeePercentBps = employeeBps,
            compartment = EsperoCompartment.CRESCITA,
            hiredAfter2019 = true,
            yearsToRetirement = 25,
        ),
        taxYear = year,
    )

    @Test
    fun taxSavingIsComputedOnTheEmployeeShareOnly() {
        val result = simulate(2_800_000L, 100, 2026)
        assertEquals(28_000L, result.annualEmployeeContributionCents)
        assertEquals(28_000L, result.annualEmployerFreeMatchCents)
        val expected = FiscalRules.netIrpefCents(2_800_000L, 2026) - FiscalRules.netIrpefCents(2_772_000L, 2026)
        assertEquals(expected, result.annualTaxSavingCents)
        assertTrue(result.annualTaxSavingCents > 6_440L)
    }

    @Test
    fun employerShareReducesTheDeductionHeadroom() {
        val result = simulate(2_800_000L, 100, 2026)
        assertEquals(530_000L - 56_000L, result.remainingDeductibleHeadroomCents)
    }

    @Test
    fun deductionCapFollowsTheTaxYear() {
        val high = 10_000
        assertEquals(0L, simulate(5_000_000L, high, 2026).remainingDeductibleHeadroomCents)
        val employeeCapped2025 = FiscalRules.netIrpefCents(5_000_000L, 2025) - FiscalRules.netIrpefCents(5_000_000L - 466_457L, 2025)
        assertEquals(employeeCapped2025, simulate(5_000_000L, high, 2025).annualTaxSavingCents)
    }
}
