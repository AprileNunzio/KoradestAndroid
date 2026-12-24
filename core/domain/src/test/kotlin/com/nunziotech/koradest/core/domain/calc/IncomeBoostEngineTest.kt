package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.SideIncomeProfile
import com.nunziotech.koradest.core.model.SideJobKind
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncomeBoostEngineTest {

    @Test
    fun privateLessonsFlatTaxSavesMoneyComparedToOrdinaryIrpef() {
        val sim = IncomeBoostEngine.simulateSideJob(
            profile = SideIncomeProfile(
                kind = SideJobKind.PRIVATE_LESSONS_15,
                expectedAnnualGrossCents = 500_000L, // 5.000 €
            ),
            baseAnnualTaxableCents = 2_800_000L,
            taxYear = 2026,
        )

        assertTrue(sim.flatTaxSavingVsOrdinaryCents > 40_000L)
        assertTrue(sim.netAnnualCents == 425_000L)
        assertFalse(sim.forfettarioCapExceeded)
    }

    @Test
    fun forfettarioFlagsCapExceededAbove35kEmployeeIncome() {
        val sim = IncomeBoostEngine.simulateSideJob(
            profile = SideIncomeProfile(
                kind = SideJobKind.FORFETTARIO_PIVA,
                expectedAnnualGrossCents = 1_500_000L,
                profitabilityCoeffPct = 78,
                startupFivePercent = false,
                professionalFundRateBps = 1500,
            ),
            baseAnnualTaxableCents = 3_800_000L, // > 35.000 €
            taxYear = 2026,
        )

        assertTrue(sim.forfettarioCapExceeded)
        assertTrue(sim.monthlyTaxSetAsideCents > 0L)
    }

    @Test
    fun radarDetectsCartaDocenteHighRateLoanAndPreRoleReconstruction() {
        val report = IncomeBoostEngine.analyze(
            baseAnnualTaxableCents = 2_600_000L,
            staffCategory = StaffCategory.TEACHER,
            contractType = ContractType.FIXED_TERM_UNTIL_30_JUNE,
            preRoleYearsCount = 6,
            loans = listOf(
                Loan(
                    id = "loan_1",
                    name = "Prestito personale banca",
                    kind = LoanKind.PERSONAL,
                    originalCents = 1_500_000L,
                    residualCents = 1_000_000L,
                    rateBps = 890, // 8.90%
                    installmentCents = 30_000L,
                    nextDue = LocalDate.of(2027, 1, 15),
                ),
            ),
            tfrReport = null,
            sideIncome = SideIncomeProfile(kind = SideJobKind.SECOND_EMPLOYMENT_CU, expectedAnnualGrossCents = 600_000L),
            multiCuEstimatedDebtCents = 120_000L,
            taxYear = 2026,
        )

        val ids = report.opportunities.map { it.id }.toSet()
        assertTrue("career_reconstruction" in ids)
        assertTrue("carta_docente_precari" in ids)
        assertTrue("inps_loan_refinance" in ids)
        assertTrue(report.extraTaskRankings.isNotEmpty())
        assertTrue(report.multiCuRecommendedMonthlySetAsideCents >= 10_000L)
    }
}
