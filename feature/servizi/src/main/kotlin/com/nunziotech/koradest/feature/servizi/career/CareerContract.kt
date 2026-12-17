package com.nunziotech.koradest.feature.servizi.career

import com.nunziotech.koradest.core.domain.calc.ContractEntitlementsSummary
import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.module.schools.School
import com.nunziotech.koradest.module.scoring.ApplicationStatus
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerApplication
import com.nunziotech.koradest.module.scoring.CareerChecklistStatus
import com.nunziotech.koradest.module.scoring.GradeFraction
import com.nunziotech.koradest.module.scoring.PermanentRequirement
import com.nunziotech.koradest.module.scoring.PermanentScore
import com.nunziotech.koradest.module.scoring.RankingType
import com.nunziotech.koradest.module.scoring.RuleSource
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ScorePoint
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.TeacherScoringSummary
import com.nunziotech.koradest.module.scoring.ThirdBandResult
import com.nunziotech.koradest.module.scoring.Title
import com.nunziotech.koradest.module.scoring.TitleCategory
import com.nunziotech.koradest.module.scoring.TitleKind
import com.nunziotech.koradest.module.scoring.decrees.DecreeId
import java.time.LocalDate

enum class CareerTab { HOME, SUMMARY, APPLICATIONS, SERVICES, TITLES, ABSENCES, SCORES, FUTURE }

enum class ServiceNature { ATA, SCHOOL, ADMINISTRATION }

data class ServiceForm(
    val id: String,
    val isNew: Boolean,
    val nature: ServiceNature = ServiceNature.ATA,
    val role: AtaProfile,
    val sector: SchoolSector = SchoolSector.STATE,
    val start: LocalDate? = null,
    val end: LocalDate? = null,
    val schoolName: String = "",
    val schoolCode: String = "",
    val results: List<School> = emptyList(),
    val school: School? = null,
    val branches: List<School> = emptyList(),
    val contract: ContractType? = null,
    val weeklyHours: String = "36",
    val fullHours: String = "36",
    val protocol: String = "",
    val signedOn: LocalDate? = null,
    val notes: String = "",
    val teachingClassCode: String = "",
) {
    private val hoursValid: Boolean
        get() {
            val full = fullHours.toIntOrNull() ?: return false
            val worked = weeklyHours.toIntOrNull() ?: return false
            return full in 1..48 && worked in 1..full
        }

    val isReady: Boolean
        get() = start != null && end != null && !end.isBefore(start) && hoursValid

    fun toPeriod(): ServicePeriod? {
        val from = start ?: return null
        val to = end ?: return null
        if (to.isBefore(from) || !hoursValid) return null
        return ServicePeriod(
            id = id,
            kind = when (nature) {
                ServiceNature.ATA -> ServiceKind.PROFILE_SPECIFIC
                ServiceNature.SCHOOL -> ServiceKind.OTHER_SCHOOL
                ServiceNature.ADMINISTRATION -> ServiceKind.STATE_ADMINISTRATION
            },
            role = role.takeIf { nature == ServiceNature.ATA },
            sector = if (nature == ServiceNature.ADMINISTRATION) SchoolSector.STATE else sector,
            start = from,
            end = to,
            schoolCode = schoolCode,
            schoolName = schoolName.trim(),
            contract = contract,
            weeklyHours = weeklyHours.toInt(),
            fullHours = fullHours.toInt(),
            protocol = protocol.trim(),
            signedOn = signedOn,
            notes = notes.trim(),
            teachingClassCode = if (nature == ServiceNature.SCHOOL) teachingClassCode.trim() else "",
        )
    }

    companion object {
        fun of(period: ServicePeriod, target: AtaProfile): ServiceForm = ServiceForm(
            id = period.id,
            isNew = false,
            nature = when {
                period.kind == ServiceKind.UNCLASSIFIED -> ServiceNature.ATA
                period.role != null -> ServiceNature.ATA
                period.kind == ServiceKind.STATE_ADMINISTRATION -> ServiceNature.ADMINISTRATION
                else -> ServiceNature.SCHOOL
            },
            role = period.role ?: target,
            sector = period.sector,
            start = period.start,
            end = period.end,
            schoolName = period.schoolName,
            schoolCode = period.schoolCode,
            contract = period.contract,
            weeklyHours = period.weeklyHours.toString(),
            fullHours = period.fullHours.toString(),
            protocol = period.protocol,
            signedOn = period.signedOn,
            notes = period.notes,
            teachingClassCode = period.teachingClassCode,
        )
    }
}

data class TitleForm(
    val id: String,
    val isNew: Boolean,
    val kind: TitleKind = TitleKind.DIPLOMA,
    val name: String = "",
    val date: LocalDate? = null,
    val issuer: String = "",
    val grade: String = "",
    val gradeScale: Int? = 100,
    val honors: Boolean = false,
    val hours: String = "",
    val certificateCode: String = "",
    val expiresOn: LocalDate? = null,
    val notes: String = "",
    val firstDeclaredDecreeByProfile: Map<AtaProfile, DecreeId> = emptyMap(),
) {
    private val hoursValid: Boolean
        get() = hours.isBlank() || (hours.toIntOrNull()?.let { it in 1..5000 } == true)

    val isReady: Boolean
        get() = name.isNotBlank() && date != null && hoursValid

    fun toTitle(): Title? {
        val obtained = date?.takeIf { name.isNotBlank() && hoursValid } ?: return null
        return Title(
            id = id,
            kind = kind,
            name = name.trim(),
            obtainedOn = obtained,
            issuer = issuer.trim(),
            grade = grade.trim(),
            gradeScale = gradeScale.takeIf { kind.isAcademic },
            honors = honors && kind.isAcademic,
            hours = hours.toIntOrNull(),
            certificateCode = certificateCode.trim(),
            expiresOn = expiresOn,
            notes = notes.trim(),
            firstDeclaredDecreeByProfile = firstDeclaredDecreeByProfile,
        )
    }

    companion object {
        fun of(title: Title): TitleForm {
            val normalizedKind = if (title.kind == TitleKind.ACCESS_DIPLOMA) TitleKind.DIPLOMA else title.kind
            return TitleForm(
                id = title.id,
                isNew = false,
                kind = normalizedKind,
                name = title.name,
                date = title.obtainedOn,
                issuer = title.issuer,
                grade = title.grade,
                gradeScale = title.gradeScale ?: if (normalizedKind.isAcademic) 100 else null,
                honors = title.honors,
                hours = title.hours?.toString().orEmpty(),
                certificateCode = title.certificateCode,
                expiresOn = title.expiresOn,
                notes = title.notes,
                firstDeclaredDecreeByProfile = title.firstDeclaredDecreeByProfile,
            )
        }
    }
}

data class ApplicationForm(
    val id: String,
    val isNew: Boolean,
    val rankingType: RankingType = RankingType.THIRD_BAND_ATA,
    val title: String = "",
    val periodLabel: String = "2024/2027",
    val province: String = "",
    val submittedOn: LocalDate? = null,
    val protocol: String = "",
    val profiles: Set<AtaProfile> = emptySet(),
    val accessTitleId: String? = null,
    val attachedTitleIds: Set<String> = emptySet(),
    val status: ApplicationStatus = ApplicationStatus.SUBMITTED,
    val notes: String = "",
    val decreeId: DecreeId? = null,
) {
    val isReady: Boolean
        get() = title.isNotBlank()

    fun toApplication(): CareerApplication? {
        if (title.isBlank()) return null
        return CareerApplication(
            id = id,
            rankingType = rankingType,
            title = title.trim(),
            periodLabel = periodLabel.trim(),
            province = province.trim(),
            submittedOn = submittedOn,
            protocol = protocol.trim(),
            profiles = profiles,
            accessTitleId = accessTitleId,
            attachedTitleIds = attachedTitleIds,
            status = status,
            notes = notes.trim(),
            decreeId = decreeId,
        )
    }

    companion object {
        fun of(application: CareerApplication) = ApplicationForm(
            id = application.id,
            isNew = false,
            rankingType = application.rankingType,
            title = application.title,
            periodLabel = application.periodLabel,
            province = application.province,
            submittedOn = application.submittedOn,
            protocol = application.protocol,
            profiles = application.profiles,
            accessTitleId = application.accessTitleId,
            attachedTitleIds = application.attachedTitleIds,
            status = application.status,
            notes = application.notes,
            decreeId = application.decreeId,
        )
    }
}

data class ProfileScore(
    val profile: AtaProfile,
    val todayMilli: Int,
    val endOfYearMilli: Int,
    val requirementDays: Int,
)

enum class Scenario { ONE_MONTH, SIX_MONTHS, ONE_YEAR, DIGITAL, DEGREE }

data class ScenarioResult(
    val scenario: Scenario,
    val totalMilli: Int,
    val deltaMilli: Int,
)

data class PolisPreview(
    val services: List<ServicePeriod>,
    val titles: List<Title>,
)

data class CareerUiState(
    val today: LocalDate,
    val loading: Boolean = true,
    val tab: CareerTab = CareerTab.HOME,
    val scoring: ScoringProfile = ScoringProfile(),
    val effectiveTarget: AtaProfile = AtaProfile.SCHOOL_COLLABORATOR,
    val activeProfiles: List<AtaProfile> = AtaProfile.entries,
    val hasDeclaredProfiles: Boolean = false,
    val latestApplication: CareerApplication? = null,
    val currentService: com.nunziotech.koradest.core.model.CurrentService? = null,
    val inService: Boolean = false,
    val complianceIssues: List<com.nunziotech.koradest.core.model.ComplianceIssue> = emptyList(),
    val summaryGuideDismissed: Boolean = false,
    val titlesInApplications: Set<String> = emptySet(),
    val titleCategoryFilter: TitleCategory? = null,
    val entitlements: ContractEntitlementsSummary? = null,
    val milestones24Months: List<com.nunziotech.koradest.module.scoring.milestone.Profile24MonthsMilestone> = emptyList(),
    val hasChildren: Boolean = false,
    val requirement: PermanentRequirement? = null,
    val checklist: CareerChecklistStatus? = null,
    val teacherSummary: TeacherScoringSummary? = null,
    val scoreToday: ThirdBandResult? = null,
    val permanentToday: PermanentScore? = null,
    val scoreEndOfYear: ThirdBandResult? = null,
    val endOfYear: LocalDate = today,
    val projection: List<ScorePoint> = emptyList(),
    val profiles: List<ProfileScore> = emptyList(),
    val futureDate: LocalDate = today,
    val future: ScorePoint? = null,
    val scenarios: List<ScenarioResult> = emptyList(),
    val unpaidDays: Int = 0,
    val plannedAbsences: Int = 0,
    val importable: List<SchoolContract> = emptyList(),
    val importFallbackRole: AtaProfile = AtaProfile.ADMINISTRATIVE_ASSISTANT,
    val importOpen: Boolean = false,
    val polisBusy: Boolean = false,
    val polisPreview: PolisPreview? = null,
    val polisEmpty: Boolean = false,
    val pdfExported: Boolean = false,
    val serviceForm: ServiceForm? = null,
    val titleForm: TitleForm? = null,
    val applicationForm: ApplicationForm? = null,
    val deletePrompt: Boolean = false,
    val rules: RuleSource? = null,
    val failure: AppError? = null,
    val imported: Int? = null,
)

sealed interface CareerEvent {
    data class TabSelected(val tab: CareerTab) : CareerEvent
    data class TargetChanged(val profile: AtaProfile) : CareerEvent
    data class TitleCategorySelected(val category: TitleCategory?) : CareerEvent
    data class HasChildrenToggled(val hasChildren: Boolean) : CareerEvent
    data object DismissSummaryGuide : CareerEvent
    data object NewService : CareerEvent
    data class EditService(val id: String) : CareerEvent
    data class ServiceChanged(val form: ServiceForm) : CareerEvent
    data class SchoolQueryChanged(val text: String) : CareerEvent
    data object NewTitle : CareerEvent
    data class EditTitle(val id: String) : CareerEvent
    data class TitleChanged(val form: TitleForm) : CareerEvent
    data object NewApplication : CareerEvent
    data class EditApplication(val id: String) : CareerEvent
    data class ApplicationChanged(val form: ApplicationForm) : CareerEvent
    data object FormSaved : CareerEvent
    data object FormDismissed : CareerEvent
    data object DeleteRequested : CareerEvent
    data object DeleteConfirmed : CareerEvent
    data object DeleteDismissed : CareerEvent
    data class FutureDateSelected(val date: LocalDate) : CareerEvent
    data class ImportToggled(val open: Boolean) : CareerEvent
    data object ImportConfirmed : CareerEvent
    data object ReclassifyUnclassified : CareerEvent
    data class PolisPdfChosen(val uri: String?) : CareerEvent
    data object PolisConfirmed : CareerEvent
    data object PolisDismissed : CareerEvent
    data class ExportCareerPdf(val uri: String?) : CareerEvent
    data object FeedbackShown : CareerEvent
}

object GradeParser {
    const val DefaultScale = 10
    val Scales = listOf(10, 60, 100, 110)
    private val Pattern = Regex("^\\d{1,3}([.,]\\d{1,2})?$")

    fun parse(text: String, scale: Int): GradeFraction? {
        val trimmed = text.trim()
        if (!Pattern.matches(trimmed)) return null
        val normalised = trimmed.replace(',', '.')
        val whole = normalised.substringBefore('.').toInt()
        val fraction = normalised.substringAfter('.', "").padEnd(2, '0').toInt()
        return GradeFraction(whole * 100 + fraction, scale * 100)
    }

    fun format(grade: GradeFraction?, scale: Int): String {
        if (grade == null) return ""
        val value = grade.numerator.toLong() * scale * 100 / grade.denominator
        val fraction = value % 100
        val whole = value / 100
        return if (fraction == 0L) whole.toString() else "$whole,${fraction.toString().padStart(2, '0')}"
    }
}

object PointsFormatter {
    fun format(milli: Int): String {
        val centesimi = (milli + 5) / 10
        return "${centesimi / 100},${(centesimi % 100).toString().padStart(2, '0')}"
    }
}
