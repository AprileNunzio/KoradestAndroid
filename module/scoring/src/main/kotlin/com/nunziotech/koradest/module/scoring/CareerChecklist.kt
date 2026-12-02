package com.nunziotech.koradest.module.scoring

data class CareerChecklistStatus(
    val hasServices: Boolean,
    val hasAccessGrade: Boolean,
    val hasCiad: Boolean,
    val ciadRequired: Boolean,
    val has24Months: Boolean,
    val allSchoolsCoded: Boolean,
) {
    val readyForThirdBand: Boolean get() = hasAccessGrade && (!ciadRequired || hasCiad)
    val readyForPermanent: Boolean get() = has24Months && readyForThirdBand
}

object CareerChecklist {

    fun evaluate(profile: ScoringProfile, requirement: PermanentRequirement?): CareerChecklistStatus =
        CareerChecklistStatus(
            hasServices = profile.services.isNotEmpty(),
            hasAccessGrade = profile.grade != null,
            hasCiad = profile.titles.any { it.kind == TitleKind.DIGITAL_LITERACY },
            ciadRequired = profile.target != AtaProfile.SCHOOL_COLLABORATOR,
            has24Months = requirement?.reached == true,
            allSchoolsCoded = profile.services.isNotEmpty() && profile.services.all { it.schoolCode.isNotBlank() },
        )
}
