package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YearRuleFixesTest {

    private fun profile(role: String, category: StaffCategory, contract: ContractType = ContractType.FIXED_TERM_UNTIL_30_JUNE) = SchoolProfile(
        schoolName = "IC Roma",
        mechanographicCode = "RMIC000001",
        city = "Roma",
        province = "RM",
        staffCategory = category,
        role = role,
        contractType = contract,
        serviceStart = LocalDate.of(2025, 9, 1),
        contractEnd = LocalDate.of(2026, 6, 30),
        weeklyHours = 36,
        campus = "",
        serviceProtocol = "",
        notes = "",
    )

    @Test
    fun schoolJanitorIsNotMistakenForAdministrativeOrTechnicalStaff() {
        assertEquals(AranRoleGroup.ATA_CS, AranPayTableAuditor.detectRoleGroup(profile("Collaboratore scolastico", StaffCategory.ATA)))
        assertEquals(AranRoleGroup.ATA_AA_AT, AranPayTableAuditor.detectRoleGroup(profile("Assistente amministrativo", StaffCategory.ATA)))
        assertEquals(AranRoleGroup.ATA_AA_AT, AranPayTableAuditor.detectRoleGroup(profile("AT", StaffCategory.ATA)))
        assertEquals(AranRoleGroup.ATA_DSGA, AranPayTableAuditor.detectRoleGroup(profile("DSGA", StaffCategory.ATA)))
    }

    @Test
    fun wordMatchingIgnoresLettersInsideOtherWords() {
        assertTrue("compenso cia ata".containsWord("cia"))
        assertFalse("assistenza sociale".containsWord("cia"))
        assertFalse("collaboratore".containsWord("at"))
        assertTrue("profilo AT".containsWord("at"))
    }

    @Test
    fun naspiWindowAfterJuneEndStaysInTheSameSummer() {
        val person = FiscalPersonContext(schoolProfile = profile("Docente", StaffCategory.TEACHER))
        val july = FiscalDeadlinesAndIsee.upcomingDeadlines(LocalDate.of(2026, 7, 15), person, FamilyPlan(), false)
        assertEquals(LocalDate.of(2026, 9, 6), july.first { it.id == "dl_naspi_68d" }.dueDate)
        val october = FiscalDeadlinesAndIsee.upcomingDeadlines(LocalDate.of(2026, 10, 15), person, FamilyPlan(), false)
        assertEquals(LocalDate.of(2027, 9, 6), october.first { it.id == "dl_naspi_68d" }.dueDate)
    }
}
