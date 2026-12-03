package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.ContractEntitlementsCalculator
import com.nunziotech.koradest.core.domain.calc.EntitlementKey
import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.domain.calc.compliance.AbsenceComplianceChecker
import com.nunziotech.koradest.core.domain.calc.compliance.ServiceCoverage
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.IssueCode
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComplianceCheckersTest {

    private val today = LocalDate.of(2026, 11, 15)

    @Test
    fun notInServiceProducesInfoIssue() {
        val ended = CurrentService(
            schoolName = "IC Passato",
            schoolCode = "RMIC800001",
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
            daysThisYear = 0,
        )
        assertFalse(ServiceCoverage.isInService(ended, today))
        val issues = AbsenceComplianceChecker.check(
            absences = emptyList(),
            current = ended,
            serviceIntervals = listOf(ended.start..ended.end),
            entitlements = null,
            sickLeave = null,
            today = today,
        )
        assertTrue(issues.any { it.code == IssueCode.NOT_IN_SERVICE && it.to == ended.end })
    }

    @Test
    fun proRataVacationScalesForShortSubstitution() {
        assertEquals(8, ContractEntitlementsCalculator.proRataQuota(30, 90))
        assertEquals(25, ContractEntitlementsCalculator.proRataQuota(30, 303))
        val summary = ContractEntitlementsCalculator.evaluate(
            contractType = ContractType.SHORT_SUBSTITUTION,
            staffCategory = StaffCategory.ATA,
            hasChildren = false,
            seniorVacationTier = false,
            absences = emptyList(),
            today = today,
            contractDaysInSchoolYear = 90,
        )
        val vacation = summary.entitlements.first { it.key == EntitlementKey.ANNUAL_VACATION }
        assertEquals(8, vacation.quotaValue)
    }

    @Test
    fun flagsAbsenceOutsideServiceAndQuotaExceeded() {
        val active = CurrentService(
            schoolName = "IC Attivo",
            schoolCode = "RMIC800002",
            start = LocalDate.of(2026, 9, 1),
            end = LocalDate.of(2027, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
            daysThisYear = 76,
        )
        val absences = listOf(
            Absence("1", AbsenceCategory.PERSONAL_LEAVE, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5), "", ""),
            Absence("2", AbsenceCategory.ANNUAL_LEAVE, LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 12), "", ""),
        )
        val entitlements = ContractEntitlementsCalculator.evaluate(
            contractType = active.contract,
            staffCategory = StaffCategory.ATA,
            hasChildren = false,
            seniorVacationTier = false,
            absences = absences,
            today = today,
            contractDaysInSchoolYear = 303,
        )
        val issues = AbsenceComplianceChecker.check(
            absences = absences,
            current = active,
            serviceIntervals = listOf(active.start..active.end),
            entitlements = entitlements,
            sickLeave = SickLeaveCalculator.calculate(absences, active.contract, today),
            today = today,
        )
        assertTrue(issues.any { it.code == IssueCode.ABSENCE_OUTSIDE_SERVICE })
        assertTrue(issues.any { it.code == IssueCode.QUOTA_EXCEEDED && it.category == AbsenceCategory.PERSONAL_LEAVE })
    }
}
