package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.AbsenceFinancialImpactCalculator
import com.nunziotech.koradest.core.domain.calc.SummerFinancialOutcome
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Payslip
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AbsenceFinancialImpactCalculatorTest {

    private val payslip = Payslip(
        id = "p1",
        indexName = "p1",
        referenceMonth = YearMonth.of(2026, 2),
        netCents = 150_000L,
        grossCents = 200_000L,
        deductionsCents = 50_000L,
        payableOn = LocalDate.of(2026, 2, 23),
        producedOn = LocalDate.of(2026, 2, 15),
        issueType = "Ordinaria",
        administration = "MIM",
        earnings = emptyList(),
        deductions = emptyList(),
        pdfStored = false,
    )
    private val snapshot = NoipaSnapshot(null, listOf(payslip), emptyList(), emptyList())

    @Test
    fun shortSubstitutionAppliesFiftyPercentSickDeductionAndUnpaidPersonalLeave() {
        val today = LocalDate.of(2026, 3, 20)
        val shortSub = CurrentService(
            schoolName = "IC Test",
            schoolCode = "NAIC000001",
            start = LocalDate.of(2026, 1, 10),
            end = LocalDate.of(2026, 4, 30),
            contract = ContractType.SHORT_SUBSTITUTION,
            daysThisYear = 70,
        )
        val absences = listOf(
            Absence("m1", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 4), "", ""),
            Absence("p1", AbsenceCategory.PERSONAL_LEAVE, LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 6), "", ""),
        )
        val impact = AbsenceFinancialImpactCalculator.evaluate(absences, shortSub, NoipaArchive(), snapshot, today)

        // Daily net = 1500.00 / 30 = 50.00 EUR (5000 cents)
        assertEquals(5_000L, impact.estimatedDailyNetCents)
        // 4 sick days at 50% = 4 * 25.00 EUR = 100.00 EUR (10_000 cents)
        assertEquals(10_000L, impact.sickTierDeductionCents)
        // 2 personal days unpaid on short sub = 2 * 50.00 EUR = 100.00 EUR (10_000 cents)
        assertEquals(10_000L, impact.unpaidLeaveDeductionCents)
        assertEquals(2, impact.seniorityInterruptedDays)
        assertEquals(SummerFinancialOutcome.CONTRACT_END_NASPI_AND_LEAVE, impact.summerOutcome)
        assertTrue(impact.estimatedMonetizableLeaveCents > 0L)
    }

    @Test
    fun art70LeaveProjectsReturnToTenureWithZeroLeaveMonetization() {
        val today = LocalDate.of(2026, 5, 15)
        val art70 = CurrentService(
            schoolName = "ITIS Volta",
            schoolCode = "BAIS000001",
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
            daysThisYear = 257,
            isArt70Leave = true,
            keptTenureSchoolName = "IC Galilei",
            returnsToTenureOn = LocalDate.of(2026, 7, 1),
            seniorVacationTier = true,
        )
        val impact = AbsenceFinancialImpactCalculator.evaluate(emptyList(), art70, NoipaArchive(), snapshot, today)

        assertEquals(SummerFinancialOutcome.RETURN_TO_TENURE, impact.summerOutcome)
        assertEquals(LocalDate.of(2026, 7, 1), impact.returnsToTenureOn)
        assertEquals(0L, impact.estimatedMonetizableLeaveCents)
    }
}
