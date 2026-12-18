package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.EsperoProfile
import org.junit.Assert.assertEquals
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
        assertEquals(6_440L, result.annualTaxSavingCents)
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
        val employeeCapped2025 = (516_457L - 50_000L) * 35L / 100L
        assertEquals(employeeCapped2025, simulate(5_000_000L, high, 2025).annualTaxSavingCents)
    }
}
