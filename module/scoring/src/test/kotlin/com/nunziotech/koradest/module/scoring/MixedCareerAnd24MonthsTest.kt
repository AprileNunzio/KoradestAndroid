package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.scoring.milestone.Milestone24MonthsTracker
import com.nunziotech.koradest.module.scoring.milestone.Milestone24Status
import com.nunziotech.koradest.module.scoring.mobility.MixedCareerTimelineEngine
import com.nunziotech.koradest.module.scoring.mobility.MobilityKind
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MixedCareerAnd24MonthsTest {

    @Test
    fun modelsFullMixedCareerFromCsShortSubstitutionsToArt70AtAndRoleTransition() {
        val services = listOf(
            // 1. Supplenze brevi come CS
            ServicePeriod("cs-b1", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2019, 10, 1), LocalDate.of(2019, 12, 20), contract = ContractType.SHORT_SUBSTITUTION),
            ServicePeriod("cs-b2", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2020, 1, 8), LocalDate.of(2020, 6, 10), contract = ContractType.SHORT_SUBSTITUTION),
            // 2. Contratti al 30/06 come CS fino a raggiungere i 24 mesi
            ServicePeriod("cs-td1", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2020, 9, 1), LocalDate.of(2021, 6, 30), contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            ServicePeriod("cs-td2", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2021, 9, 1), LocalDate.of(2022, 6, 30), contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            // 3. Immissione in ruolo CS (con trasferimento)
            ServicePeriod("cs-ruolo", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2022, 9, 1), LocalDate.of(2030, 8, 31), schoolName = "IC Galilei", contract = ContractType.PERMANENT, mobilityKind = MobilityKind.TRANSFER),
            // 4. Supplenze AT al 30/06 ex art. 70 (rientrando come CS nei mesi estivi luglio-agosto)
            ServicePeriod("at-s1", ServiceKind.PROFILE_SPECIFIC, AtaProfile.TECHNICAL_ASSISTANT, SchoolSector.STATE, LocalDate.of(2023, 9, 1), LocalDate.of(2024, 6, 30), schoolName = "ITIS Volta", contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            ServicePeriod("at-s2", ServiceKind.PROFILE_SPECIFIC, AtaProfile.TECHNICAL_ASSISTANT, SchoolSector.STATE, LocalDate.of(2024, 9, 1), LocalDate.of(2025, 6, 30), schoolName = "ITIS Volta", contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            ServicePeriod("at-s3", ServiceKind.PROFILE_SPECIFIC, AtaProfile.TECHNICAL_ASSISTANT, SchoolSector.STATE, LocalDate.of(2025, 9, 1), LocalDate.of(2026, 6, 30), schoolName = "ITIS Volta", contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            // 5. Passaggio di ruolo definitivo come AT
            ServicePeriod("at-ruolo", ServiceKind.PROFILE_SPECIFIC, AtaProfile.TECHNICAL_ASSISTANT, SchoolSector.STATE, LocalDate.of(2026, 9, 1), LocalDate.of(2035, 8, 31), schoolName = "ITIS Volta", contract = ContractType.PERMANENT, mobilityKind = MobilityKind.ROLE_TRANSITION),
        )

        // A marzo 2026: ruolo CS + 3° anno AT ex art. 70 -> AT ha già superato i 24 mesi!
        val profile = ScoringProfile(services = services)
        val milestonesSpring2026 = Milestone24MonthsTracker.evaluateAll(profile, LocalDate.of(2026, 3, 15))
        val csMilestone = milestonesSpring2026.first { it.profile == AtaProfile.SCHOOL_COLLABORATOR }
        val atMilestone = milestonesSpring2026.first { it.profile == AtaProfile.TECHNICAL_ASSISTANT }

        assertEquals(Milestone24Status.PERMANENT_ROLE, csMilestone.status)
        assertEquals(Milestone24Status.REACHED, atMilestone.status)
        assertTrue(atMilestone.days >= CareerEngine.RequiredDays)

        // Verifica la segmentazione della timeline mista fino a ottobre 2026
        val timeline = MixedCareerTimelineEngine.build(services, asOf = LocalDate.of(2026, 10, 1))
        assertEquals(3, timeline.art70Windows.size)
        assertEquals(LocalDate.of(2024, 7, 1), timeline.art70Windows[0].summerReturnOn)
        assertEquals(LocalDate.of(2025, 7, 1), timeline.art70Windows[1].summerReturnOn)
        assertEquals(LocalDate.of(2026, 7, 1), timeline.art70Windows[2].summerReturnOn)

        // Passaggio di ruolo definitivo CS -> AT rilevato al 01/09/2026
        assertEquals(1, timeline.roleTransitions.size)
        assertEquals(AtaProfile.SCHOOL_COLLABORATOR, timeline.roleTransitions.single().fromRole)
        assertEquals(AtaProfile.TECHNICAL_ASSISTANT, timeline.roleTransitions.single().toRole)
        assertEquals(LocalDate.of(2026, 9, 1), timeline.roleTransitions.single().effectiveDate)

        // Verifica che i rientri estivi CS (01/07-31/08) siano presenti e il ruolo CS si chiuda al 31/08/2026
        val csPermanentSegments = timeline.segments.filter {
            it.isPermanent && it.role == AtaProfile.SCHOOL_COLLABORATOR
        }
        assertTrue(csPermanentSegments.any { it.start == LocalDate.of(2024, 7, 1) && it.end == LocalDate.of(2024, 8, 31) })
        assertTrue(csPermanentSegments.any { it.start == LocalDate.of(2025, 7, 1) && it.end == LocalDate.of(2025, 8, 31) })
        assertTrue(csPermanentSegments.any { it.start == LocalDate.of(2026, 7, 1) && it.end == LocalDate.of(2026, 8, 31) })
        assertTrue(csPermanentSegments.all { !it.end.isAfter(LocalDate.of(2026, 8, 31)) })
    }
}
