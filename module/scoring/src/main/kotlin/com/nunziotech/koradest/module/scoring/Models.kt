@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.LocalDateSerializer
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class AtaProfile(val annex: String) {
    ADMINISTRATIVE_ASSISTANT("A/1"),
    TECHNICAL_ASSISTANT("A/2"),
    COOK("A/2"),
    NURSE("A/2"),
    WARDROBE_KEEPER("A/3"),
    FARM_OPERATOR("A/4"),
    SCHOOL_COLLABORATOR("A/5"),
    SCHOOL_OPERATOR("A/6"),
}

enum class CultureItem {
    DEGREE,
    DIPLOMA,
    PROFESSIONAL_QUALIFICATION_OFFICE,
    TYPING_CERTIFICATE,
    CONTEST_ELIGIBILITY,
    SOCIAL_CARE_QUALIFICATION,
    DIGITAL_CERTIFICATION,
}

enum class ServiceKind { PROFILE_SPECIFIC, OTHER_SCHOOL, STATE_ADMINISTRATION }

enum class SchoolSector { STATE, NON_STATE }

@Serializable
data class GradeFraction(val numerator: Int, val denominator: Int)

@Serializable
data class ServicePeriod(
    val id: String,
    val kind: ServiceKind,
    val role: AtaProfile? = null,
    val sector: SchoolSector = SchoolSector.STATE,
    val start: LocalDate,
    val end: LocalDate,
    val schoolCode: String = "",
    val schoolName: String = "",
    val contract: ContractType? = null,
    val weeklyHours: Int = FullTimeHours,
    val fullHours: Int = FullTimeHours,
    val protocol: String = "",
    val signedOn: LocalDate? = null,
    val notes: String = "",
) {
    companion object {
        const val FullTimeHours = 36
    }
}

enum class TitleKind(val culture: CultureItem?) {
    ACCESS_DIPLOMA(null),
    DEGREE(CultureItem.DEGREE),
    SHORT_DEGREE(CultureItem.DEGREE),
    DIPLOMA(CultureItem.DIPLOMA),
    OFFICE_QUALIFICATION(CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE),
    TYPING(CultureItem.TYPING_CERTIFICATE),
    CONTEST(CultureItem.CONTEST_ELIGIBILITY),
    SOCIAL_CARE(CultureItem.SOCIAL_CARE_QUALIFICATION),
    DIGITAL_CERTIFICATION(CultureItem.DIGITAL_CERTIFICATION),
    DIGITAL_LITERACY(null),
    TRAINING_COURSE(null),
    LANGUAGE(null),
    OTHER(null),
}

@Serializable
data class Title(
    val id: String,
    val kind: TitleKind,
    val name: String,
    val obtainedOn: LocalDate,
    val issuer: String = "",
    val grade: String = "",
)

@Serializable
data class SenioritySettings(
    val tenureStart: LocalDate? = null,
    val recognisedMonths: Int = 0,
    val excludeYear2013: Boolean = true,
)

@Serializable
data class ScoringProfile(
    val target: AtaProfile = AtaProfile.SCHOOL_COLLABORATOR,
    val grade: GradeFraction? = null,
    val culture: Set<CultureItem> = emptySet(),
    val services: List<ServicePeriod> = emptyList(),
    val titles: List<Title> = emptyList(),
    val seniority: SenioritySettings = SenioritySettings(),
)

data class CultureLine(val item: CultureItem, val milli: Int)

data class ServiceLine(
    val schoolYear: Int,
    val kind: ServiceKind,
    val sector: SchoolSector,
    val days: Int,
    val months: Int,
    val milli: Int,
    val capped: Boolean,
)

data class YearTotal(val schoolYear: Int, val milli: Int, val capped: Boolean)

data class ThirdBandResult(
    val profile: AtaProfile,
    val gradeMilli: Int,
    val culture: List<CultureLine>,
    val services: List<ServiceLine>,
    val years: List<YearTotal>,
    val discardedOverlapDays: Int,
    val totalMilli: Int,
) {
    val cultureMilli: Int get() = gradeMilli + culture.sumOf { it.milli }
    val serviceMilli: Int get() = years.sumOf { it.milli }
    val totalCentesimi: Int get() = (totalMilli + 5) / 10
}

data class WhatIf(val before: ThirdBandResult, val after: ThirdBandResult) {
    val deltaMilli: Int get() = after.totalMilli - before.totalMilli
}

data class RuleSource(
    val title: String,
    val reference: String,
    val verifiedAgainstOfficialText: Boolean,
    val notes: List<String>,
)
