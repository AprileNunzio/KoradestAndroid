package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.ContractEntitlementsCalculator
import com.nunziotech.koradest.core.domain.calc.EntitlementKey
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractEntitlementsTest {

    private val today = LocalDate.of(2026, 10, 15)

    @Test
    fun shortSubstitutionGetsOneMonthSickLeaveAndUnpaidPersonalLeave() {
        val summary = ContractEntitlementsCalculator.evaluate(
            contractType = ContractType.SHORT_SUBSTITUTION,
            staffCategory = StaffCategory.ATA,
            hasChildren = false,
            seniorVacationTier = false,
            absences = emptyList(),
            today = today,
        )
        val sick = summary.entitlements.first { it.key == EntitlementKey.SICK_LEAVE }
        assertEquals(1, sick.quotaValue)
        assertEquals(30, sick.secondaryValue)

        val personal = summary.entitlements.first { it.key == EntitlementKey.PERSONAL_LEAVE }
        assertFalse(personal.paid)
        assertEquals(6, personal.quotaValue)

        val bereavement = summary.entitlements.first { it.key == EntitlementKey.BEREAVEMENT }
        assertTrue(bereavement.paid)
        assertEquals(3, bereavement.quotaValue)

        val blood = summary.entitlements.first { it.key == EntitlementKey.BLOOD_DONATION }
        assertTrue(blood.paid)
        assertEquals(1, blood.quotaValue)

        assertTrue(summary.entitlements.none { it.forChildren })
    }

    @Test
    fun fixedTermGetsThreePaidSickMonthsAndThreePaidPersonalDays() {
        val summary = ContractEntitlementsCalculator.evaluate(
            contractType = ContractType.FIXED_TERM_UNTIL_30_JUNE,
            staffCategory = StaffCategory.ATA,
            hasChildren = true,
            seniorVacationTier = false,
            absences = emptyList(),
            today = today,
        )
        val sick = summary.entitlements.first { it.key == EntitlementKey.SICK_LEAVE }
        assertEquals(3, sick.quotaValue)
        assertEquals(9, sick.secondaryValue)

        val personal = summary.entitlements.first { it.key == EntitlementKey.PERSONAL_LEAVE }
        assertTrue(personal.paid)
        assertEquals(3, personal.quotaValue)
        assertEquals(18, personal.secondaryValue)

        val visits = summary.entitlements.first { it.key == EntitlementKey.MEDICAL_VISITS }
        assertEquals(18, visits.quotaValue)

        assertTrue(summary.entitlements.any { it.key == EntitlementKey.CHILD_SICKNESS_UNDER_3 && it.quotaValue == 30 })
        assertTrue(summary.entitlements.any { it.key == EntitlementKey.CHILD_SICKNESS_3_TO_8 && it.quotaValue == 5 })
        assertTrue(summary.entitlements.any { it.key == EntitlementKey.PARENTAL_LEAVE })
    }

    @Test
    fun permanentTeacherGetsEighteenMonthsAndPaidContests() {
        val summary = ContractEntitlementsCalculator.evaluate(
            contractType = ContractType.PERMANENT,
            staffCategory = StaffCategory.TEACHER,
            hasChildren = false,
            seniorVacationTier = true,
            absences = emptyList(),
            today = today,
        )
        val sick = summary.entitlements.first { it.key == EntitlementKey.SICK_LEAVE }
        assertEquals(18, sick.quotaValue)
        assertEquals(540, sick.secondaryValue)

        val contests = summary.entitlements.first { it.key == EntitlementKey.CONTESTS_AND_EXAMS }
        assertTrue(contests.paid)
        assertEquals(8, contests.quotaValue)

        val training = summary.entitlements.first { it.key == EntitlementKey.STUDY_AND_TRAINING }
        assertEquals(150, training.quotaValue)
        assertEquals(5, training.secondaryValue)
    }
}
