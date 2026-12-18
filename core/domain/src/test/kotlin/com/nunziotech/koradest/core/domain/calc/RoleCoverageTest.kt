package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RoleCoverageTest {

    private fun profile(role: String, category: StaffCategory) = SchoolProfile(
        schoolName = "Scuola",
        mechanographicCode = "NAIC000001",
        city = "",
        province = "",
        staffCategory = category,
        role = role,
        contractType = ContractType.PERMANENT,
        serviceStart = LocalDate.of(2020, 9, 1),
        contractEnd = null,
        weeklyHours = 36,
        campus = "",
        serviceProtocol = "",
        notes = "",
    )

    @Test
    fun detectsHeadTeacherAndDsga() {
        assertEquals(RoleKind.HEAD_TEACHER, RoleCoverage.detect(profile("Dirigente Scolastico", StaffCategory.TEACHER)))
        assertEquals(RoleKind.DSGA, RoleCoverage.detect(profile("DSGA", StaffCategory.ATA)))
    }

    @Test
    fun detectsAtaRoles() {
        assertEquals(RoleKind.ATA_CS, RoleCoverage.detect(profile("Collaboratore scolastico", StaffCategory.ATA)))
        assertEquals(RoleKind.ATA_AA_AT, RoleCoverage.detect(profile("Assistente amministrativo", StaffCategory.ATA)))
    }

    @Test
    fun headTeacherPayAuditIsNotSupported() {
        val coverage = RoleCoverage.coverage(profile("Dirigente scolastico", StaffCategory.TEACHER))
        assertEquals(CoverageLevel.NONE, coverage.payAudit)
    }
}
