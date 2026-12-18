package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.SchoolProfile

enum class CoverageLevel { FULL, PARTIAL, NONE }

data class RoleCoverageResult(
    val role: RoleKind,
    val payAudit: CoverageLevel,
    val withholdings: CoverageLevel,
    val economicPositions: CoverageLevel,
)

enum class RoleKind { TEACHER, ATA_CS, ATA_AA_AT, DSGA, HEAD_TEACHER, UNKNOWN }

object RoleCoverage {

    fun detect(profile: SchoolProfile?): RoleKind {
        val role = profile?.role?.lowercase().orEmpty()
        return when {
            role.isBlank() -> RoleKind.UNKNOWN
            "dirigente scolastico" in role || role.containsWord("ds") || "preside" in role -> RoleKind.HEAD_TEACHER
            "dsga" in role || "direttore dei servizi" in role || "funzionar" in role -> RoleKind.DSGA
            "collaboratore" in role || role.containsWord("cs") -> RoleKind.ATA_CS
            "amministrativ" in role || "tecnic" in role || role.containsWord("aa") || role.containsWord("at") -> RoleKind.ATA_AA_AT
            "docent" in role || "insegnant" in role -> RoleKind.TEACHER
            else -> RoleKind.UNKNOWN
        }
    }

    fun coverage(profile: SchoolProfile?): RoleCoverageResult = when (val kind = detect(profile)) {
        RoleKind.TEACHER -> RoleCoverageResult(kind, CoverageLevel.FULL, CoverageLevel.FULL, CoverageLevel.NONE)
        RoleKind.ATA_CS, RoleKind.ATA_AA_AT ->
            RoleCoverageResult(kind, CoverageLevel.FULL, CoverageLevel.FULL, CoverageLevel.FULL)
        RoleKind.DSGA -> RoleCoverageResult(kind, CoverageLevel.PARTIAL, CoverageLevel.FULL, CoverageLevel.NONE)
        RoleKind.HEAD_TEACHER -> RoleCoverageResult(kind, CoverageLevel.NONE, CoverageLevel.FULL, CoverageLevel.NONE)
        RoleKind.UNKNOWN -> RoleCoverageResult(kind, CoverageLevel.PARTIAL, CoverageLevel.FULL, CoverageLevel.NONE)
    }
}
