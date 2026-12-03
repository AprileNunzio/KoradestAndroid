@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.LocalDateSerializer
import com.nunziotech.koradest.module.scoring.decrees.DecreeId
import com.nunziotech.koradest.module.scoring.mobility.MobilityKind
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

enum class ServiceKind { PROFILE_SPECIFIC, OTHER_SCHOOL, STATE_ADMINISTRATION, UNCLASSIFIED }

enum class SchoolSector { STATE, NON_STATE }

enum class TitleCategory {
    ACADEMIC,
    DIGITAL,
    QUALIFICATION,
    COMPETITION_AND_TRAINING,
}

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
    val mobilityKind: MobilityKind = MobilityKind.NONE,
    val teachingClassCode: String = "",
) {
    val isClassified: Boolean
        get() = kind != ServiceKind.UNCLASSIFIED

    companion object {
        const val FullTimeHours = 36
    }
}

enum class TitleKind(
    val culture: CultureItem?,
    val category: TitleCategory,
    val selectable: Boolean = true,
) {
    ACCESS_DIPLOMA(null, TitleCategory.ACADEMIC, selectable = false),
    DIPLOMA(CultureItem.DIPLOMA, TitleCategory.ACADEMIC),
    PROFESSIONAL_DIPLOMA(CultureItem.DIPLOMA, TitleCategory.ACADEMIC),
    SHORT_DEGREE(CultureItem.DEGREE, TitleCategory.ACADEMIC),
    DEGREE(CultureItem.DEGREE, TitleCategory.ACADEMIC),
    POSTGRADUATE(CultureItem.DEGREE, TitleCategory.ACADEMIC),
    DIGITAL_LITERACY(null, TitleCategory.DIGITAL),
    DIGITAL_CERTIFICATION(CultureItem.DIGITAL_CERTIFICATION, TitleCategory.DIGITAL),
    OFFICE_QUALIFICATION(CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE, TitleCategory.QUALIFICATION),
    TYPING(CultureItem.TYPING_CERTIFICATE, TitleCategory.QUALIFICATION),
    SOCIAL_CARE(CultureItem.SOCIAL_CARE_QUALIFICATION, TitleCategory.QUALIFICATION),
    LANGUAGE(null, TitleCategory.QUALIFICATION),
    CONTEST(CultureItem.CONTEST_ELIGIBILITY, TitleCategory.COMPETITION_AND_TRAINING),
    TRAINING_COURSE(null, TitleCategory.COMPETITION_AND_TRAINING),
    OTHER(null, TitleCategory.COMPETITION_AND_TRAINING),
    ;

    val isAcademic: Boolean
        get() = category == TitleCategory.ACADEMIC

    companion object {
        val Selectable: List<TitleKind> = entries.filter { it.selectable }
    }
}

@Serializable
data class Title(
    val id: String,
    val kind: TitleKind,
    val name: String,
    val obtainedOn: LocalDate,
    val issuer: String = "",
    val grade: String = "",
    val gradeScale: Int? = null,
    val honors: Boolean = false,
    val hours: Int? = null,
    val certificateCode: String = "",
    val expiresOn: LocalDate? = null,
    val notes: String = "",
    val firstDeclaredDecreeByProfile: Map<AtaProfile, DecreeId> = emptyMap(),
    val validatedScoreOverrideMilli: Map<AtaProfile, Int> = emptyMap(),
) {
    fun parsedGradeFraction(): GradeFraction? {
        val raw = grade.trim()
        if (raw.isEmpty()) return null
        val slash = raw.indexOf('/')
        val valuePart: String
        val scale: Int
        if (slash > 0) {
            valuePart = raw.substring(0, slash).trim()
            scale = raw.substring(slash + 1).trim().takeWhile(Char::isDigit).toIntOrNull() ?: return null
        } else {
            valuePart = raw
            scale = gradeScale ?: return null
        }
        if (scale !in 1..1000) return null
        val normalized = valuePart.replace(',', '.')
        if (!GradePattern.matches(normalized)) return null
        val whole = normalized.substringBefore('.').toIntOrNull() ?: return null
        val fraction = normalized.substringAfter('.', "").padEnd(2, '0').toIntOrNull() ?: return null
        val parsed = GradeFraction(whole * 100 + fraction, scale * 100)
        return parsed.takeIf { ScoringValidator.grade(it) == null }
    }

    private companion object {
        val GradePattern = Regex("^\\d{1,3}(\\.\\d{1,2})?$")
    }
}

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
    val applications: List<CareerApplication> = emptyList(),
)

data class CultureLine(
    val item: CultureItem,
    val milli: Int,
    val decreeId: DecreeId = DecreeId.LatestThirdBand,
    val safeguardedFrom: DecreeId? = null,
)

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
    val decreeId: DecreeId = DecreeId.LatestThirdBand,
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
