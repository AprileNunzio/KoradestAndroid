package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.module.scoring.legalstatus.LegalStatusResolver
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegalStatusResolverTest {

    @Test
    fun infersContractTypesAutomaticallyFromDatesWhenUnspecified() {
        val shortSub = ServicePeriod(
            id = "s1",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.SCHOOL_COLLABORATOR,
            start = LocalDate.of(2025, 10, 1),
            end = LocalDate.of(2025, 10, 20),
        )
        val untilJune = ServicePeriod(
            id = "s2",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.SCHOOL_COLLABORATOR,
            start = LocalDate.of(2025, 9, 10),
            end = LocalDate.of(2026, 6, 30),
        )
        val untilAugust = ServicePeriod(
            id = "s3",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.TECHNICAL_ASSISTANT,
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 8, 31),
        )

        assertEquals(ContractType.SHORT_SUBSTITUTION, LegalStatusResolver.inferContractType(shortSub))
        assertEquals(ContractType.FIXED_TERM_UNTIL_30_JUNE, LegalStatusResolver.inferContractType(untilJune))
        assertEquals(ContractType.FIXED_TERM_UNTIL_31_AUGUST, LegalStatusResolver.inferContractType(untilAugust))
    }

    @Test
    fun detectsArt70LeaveDuringSchoolYearAndAutomaticSummerReturnToTenure() {
        val csPermanent = ServicePeriod(
            id = "cs-ruolo",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.SCHOOL_COLLABORATOR,
            start = LocalDate.of(2023, 9, 1),
            end = LocalDate.of(2030, 8, 31),
            schoolName = "IC Manzoni",
            contract = ContractType.PERMANENT,
        )
        val atSupply = ServicePeriod(
            id = "at-art70",
            kind = ServiceKind.PROFILE_SPECIFIC,
            role = AtaProfile.TECHNICAL_ASSISTANT,
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            schoolName = "ITIS Marconi",
            contract = ContractType.FIXED_TERM_UNTIL_30_JUNE,
        )

        // Durante l'anno scolastico (marzo): stato Art. 70 attivo su AT, ruolo CS conservato, rientro 01/07
        val duringYear = LegalStatusResolver.resolve(listOf(csPermanent, atSupply), LocalDate.of(2026, 3, 15))!!
        assertTrue(duringYear.isArt70Leave)
        assertEquals(ContractType.FIXED_TERM_UNTIL_30_JUNE, duringYear.effectiveContract)
        assertEquals(AtaProfile.TECHNICAL_ASSISTANT, duringYear.activeRole)
        assertEquals("IC Manzoni", duringYear.keptTenurePeriod?.schoolName)
        assertEquals(LocalDate.of(2026, 7, 1), duringYear.returnsToTenureOn)
        assertTrue(duringYear.seniorVacationTier)

        // Nei mesi estivi (luglio): rientro automatico sul ruolo CS!
        val summer = LegalStatusResolver.resolve(listOf(csPermanent, atSupply), LocalDate.of(2026, 7, 15))!!
        assertFalse(summer.isArt70Leave)
        assertEquals(ContractType.PERMANENT, summer.effectiveContract)
        assertEquals(AtaProfile.SCHOOL_COLLABORATOR, summer.activeRole)
        assertNull(summer.returnsToTenureOn)
    }

    @Test
    fun unlocksSeniorVacationTierAfterThreeValidSchoolYearsForTemporaryStaff() {
        val services = listOf(
            ServicePeriod("y1", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2022, 9, 10), LocalDate.of(2023, 6, 30), contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            ServicePeriod("y2", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2023, 9, 10), LocalDate.of(2024, 6, 30), contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            ServicePeriod("y3", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2024, 9, 10), LocalDate.of(2025, 6, 30), contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
            ServicePeriod("y4", ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR, SchoolSector.STATE, LocalDate.of(2025, 9, 10), LocalDate.of(2026, 6, 30), contract = ContractType.FIXED_TERM_UNTIL_30_JUNE),
        )

        val secondYear = LegalStatusResolver.resolve(services.take(2), LocalDate.of(2024, 5, 1))!!
        assertFalse(secondYear.seniorVacationTier)

        val fourthYear = LegalStatusResolver.resolve(services, LocalDate.of(2025, 11, 1))!!
        assertTrue(fourthYear.seniorVacationTier)
        assertEquals(StaffCategory.ATA, fourthYear.staffCategory)
    }
}
