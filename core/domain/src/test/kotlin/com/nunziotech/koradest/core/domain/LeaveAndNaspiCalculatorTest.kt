package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.LeaveAndNaspiCalculator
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaveAndNaspiCalculatorTest {

    @Test
    fun calculatesAccruedLeaveBrunettaAndNaspiForFixedTermContract() {
        val today = LocalDate.of(2026, 5, 15)
        val service = CurrentService(
            schoolName = "IC Prova",
            schoolCode = "NAIC000001",
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
            daysThisYear = 257,
        )
        val absences = listOf(
            Absence("1", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2025, 12, 27), LocalDate.of(2025, 12, 30), "", ""),
            Absence("2", AbsenceCategory.PERSONAL_LEAVE, LocalDate.of(2026, 2, 10), LocalDate.of(2026, 2, 10), "", ""),
            Absence("3", AbsenceCategory.LAW_104, LocalDate.of(2026, 5, 4), LocalDate.of(2026, 5, 5), "", ""),
            Absence("4", AbsenceCategory.SICK_LEAVE, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 14), "PROT1", ""),
        )
        val leave = LeaveAndNaspiCalculator.leaveSummary(absences, service, NoipaArchive(), today)
        assertEquals(25, leave.accruedVacationDays)
        assertEquals(4, leave.usedVacationDays)
        assertEquals(21, leave.remainingVacationDays)
        assertEquals(1, leave.personalLeaveUsed)
        assertEquals(2, leave.law104MonthDays)
        assertEquals(10, leave.brunettaDaysThisYear)
        assertTrue(leave.monetizableLeavePossible)

        val payslip = Payslip(
            id = "p1",
            indexName = "p1",
            referenceMonth = YearMonth.of(2026, 4),
            netCents = 135_000L,
            grossCents = 180_000L,
            deductionsCents = 45_000L,
            payableOn = LocalDate.of(2026, 4, 23),
            producedOn = LocalDate.of(2026, 4, 15),
            issueType = "Ordinaria",
            administration = "MIM",
            earnings = emptyList(),
            deductions = emptyList(),
            pdfStored = false,
        )
        val naspi = LeaveAndNaspiCalculator.naspiEstimate(
            service,
            NoipaArchive(),
            NoipaSnapshot(null, listOf(payslip), emptyList(), emptyList()),
            today,
        )
        assertNotNull(naspi)
        assertEquals(46L, naspi!!.daysUntilEnd)
        assertEquals(LocalDate.of(2026, 7, 8), naspi.optimalDeadline)
        assertEquals(LocalDate.of(2026, 9, 6), naspi.finalDeadline)
        assertTrue(naspi.estimatedDurationWeeks > 0)
        assertTrue((naspi.estimatedMonthlyCents ?: 0L) in 100_000L..156_282L)
    }

    @Test
    fun art70LeaveDisablesNaspiAndMonetizationAndUses32DayTier() {
        val today = LocalDate.of(2026, 5, 15)
        val art70Service = CurrentService(
            schoolName = "ITIS Marconi",
            schoolCode = "BAIS000001",
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
            daysThisYear = 257,
            isArt70Leave = true,
            keptTenureSchoolName = "IC Manzoni",
            returnsToTenureOn = LocalDate.of(2026, 7, 1),
            seniorVacationTier = true,
        )
        val leave = LeaveAndNaspiCalculator.leaveSummary(emptyList(), art70Service, NoipaArchive(), today)
        assertEquals(27, leave.accruedVacationDays)
        org.junit.Assert.assertFalse(leave.monetizableLeavePossible)
        assertTrue(leave.isArt70Leave)
        assertEquals(LocalDate.of(2026, 7, 1), leave.returnsToTenureOn)

        val naspi = LeaveAndNaspiCalculator.naspiEstimate(
            art70Service,
            NoipaArchive(),
            NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
            today,
        )
        org.junit.Assert.assertNull(naspi)
    }

    @Test
    fun buildsNaspiDecalageScheduleFromMonthSixOrEight() {
        val standard = LeaveAndNaspiCalculator.buildDecalageSchedule(100_000L, durationWeeks = 32, over55 = false)
        assertEquals(8, standard.size)
        assertEquals(100_000L, standard[4].amountCents)
        assertEquals(false, standard[4].decalageApplied)
        assertEquals(97_000L, standard[5].amountCents)
        assertEquals(true, standard[5].decalageApplied)

        val over55 = LeaveAndNaspiCalculator.buildDecalageSchedule(100_000L, durationWeeks = 32, over55 = true)
        assertEquals(100_000L, over55[6].amountCents)
        assertEquals(97_000L, over55[7].amountCents)
    }
}
