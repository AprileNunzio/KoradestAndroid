package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.scoring.cross.CrossRoleScoringEngine
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossRoleScoringEngineTest {

    @Test
    fun convertsTeachingServiceAcrossAtaProfilesAndGps() {
        val teachingYear = ServicePeriod(
            id = "doc-1",
            kind = ServiceKind.OTHER_SCHOOL,
            role = null,
            sector = SchoolSector.STATE,
            start = LocalDate.of(2024, 9, 1),
            end = LocalDate.of(2025, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
            teachingClassCode = "A-46",
        )

        val conversion = CrossRoleScoringEngine.evaluateSingleService(
            period = teachingYear,
            profiles = listOf(
                AtaProfile.ADMINISTRATIVE_ASSISTANT,
                AtaProfile.TECHNICAL_ASSISTANT,
                AtaProfile.SCHOOL_COLLABORATOR,
            ),
        )

        // 10 mesi: 0,10/mese su AA/AT (= 1,00 pt), 0,15/mese su CS (= 1,50 pt), 12 pt GPS specifico / 6 pt aspecifico
        assertEquals(1000, conversion.ataPointsByProfileMilli[AtaProfile.ADMINISTRATIVE_ASSISTANT])
        assertEquals(1000, conversion.ataPointsByProfileMilli[AtaProfile.TECHNICAL_ASSISTANT])
        assertEquals(1500, conversion.ataPointsByProfileMilli[AtaProfile.SCHOOL_COLLABORATOR])
        assertEquals(12_000, conversion.gpsSpecificMilli)
        assertEquals(6_000, conversion.gpsAspecificMilli)
    }

    @Test
    fun simulatesArt70SubstitutionUnlocking24MonthsAndSummerReturn() {
        val base = ScoringProfile(
            services = listOf(
                ServicePeriod("cs-ruolo", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2022, 9, 1), LocalDate.of(2030, 8, 31), contract = ContractType.PERMANENT),
                ServicePeriod("at-1", ServiceKind.PROFILE_SPECIFIC, AtaProfile.TECHNICAL_ASSISTANT, SchoolSector.STATE, LocalDate.of(2023, 9, 1), LocalDate.of(2024, 6, 30), contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
                ServicePeriod("at-2", ServiceKind.PROFILE_SPECIFIC, AtaProfile.TECHNICAL_ASSISTANT, SchoolSector.STATE, LocalDate.of(2024, 9, 1), LocalDate.of(2025, 6, 30), contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            ),
        )
        val candidateAt3 = ServicePeriod(
            id = "at-3",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.TECHNICAL_ASSISTANT,
            sector = SchoolSector.STATE,
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
        )

        val sim = CrossRoleScoringEngine.simulateSubstitution(
            base = base,
            candidate = candidateAt3,
            profiles = listOf(AtaProfile.TECHNICAL_ASSISTANT, AtaProfile.SCHOOL_COLLABORATOR),
        )

        assertTrue(sim.triggersArt70Leave)
        assertEquals(LocalDate.of(2026, 7, 1), sim.returnsToTenureOn)
        assertEquals(ContractType.FIXED_TERM_UNTIL_30_JUNE, sim.effectiveContract)
        assertTrue(sim.reaches24MonthsWithContract)
        // 10 mesi AT (5,00 pt) sostituiscono 10 mesi CS 'altro servizio' (1,00 pt) -> delta netto +4,00 pt
        assertEquals(4000, sim.scoreDeltaByProfileMilli[AtaProfile.TECHNICAL_ASSISTANT])
    }
}
