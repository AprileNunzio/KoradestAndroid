package com.nunziotech.koradest.feature.servizi.career

import com.nunziotech.koradest.core.domain.calc.ContractEntitlementsCalculator
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerApplications
import com.nunziotech.koradest.module.scoring.CareerChecklist
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.Interval
import com.nunziotech.koradest.module.scoring.NoipaServiceClassifier
import com.nunziotech.koradest.module.scoring.PermanentRanking
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ScorePoint
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.TeacherScoring
import com.nunziotech.koradest.module.scoring.ThirdBandRules
import com.nunziotech.koradest.module.scoring.Title
import com.nunziotech.koradest.module.scoring.TitleKind
import java.time.LocalDate

private const val ScenarioMonthDays = 30L

internal object CareerProjector {

    fun project(
        current: CareerUiState,
        scoring: ScoringProfile,
        absences: List<Absence>,
        unpaid: List<Interval>,
        archive: NoipaArchive,
        profileQualification: String,
        currentService: CurrentService?,
        hasChildren: Boolean,
        today: LocalDate,
        endOfYear: LocalDate,
        familyContext: com.nunziotech.koradest.core.domain.calc.FamilyEntitlementContext =
            com.nunziotech.koradest.core.domain.calc.FamilyEntitlementContext(),
    ): CareerUiState {
        val activeProfiles = CareerApplications.activeProfiles(scoring)
        val target = CareerApplications.effectiveTarget(scoring)
        val known = scoring.services.map { it.start to it.end }.toSet()
        val requirement = CareerEngine.requirement(target, scoring, today, unpaid)
        val inService = com.nunziotech.koradest.core.domain.calc.compliance.ServiceCoverage
            .isInService(currentService, today)
        val serviceIntervals = scoring.services.map { it.start..it.end }
        val seniorTier = currentService?.seniorVacationTier == true ||
            com.nunziotech.koradest.module.scoring.legalstatus.LegalStatusResolver
                .hasThreeValidServiceYears(scoring.services, today)
        val entitlements = if (inService) {
            ContractEntitlementsCalculator.evaluate(
                contractType = currentService?.contract,
                staffCategory = currentService?.staffCategory ?: StaffCategory.ATA,
                hasChildren = hasChildren,
                seniorVacationTier = seniorTier,
                absences = absences,
                today = today,
                familyContext = familyContext,
                contractDaysInSchoolYear = com.nunziotech.koradest.core.domain.calc.compliance.ServiceCoverage
                    .contractDaysInSchoolYear(currentService, today, serviceIntervals),
            )
        } else {
            null
        }
        val sickLeave = if (inService) {
            com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
                .calculate(absences, currentService?.contract, today)
        } else {
            null
        }
        val overlapIssues = com.nunziotech.koradest.module.scoring.legalstatus.ServiceOverlapDetector
            .detect(scoring.services)
            .map { overlap ->
                com.nunziotech.koradest.core.model.ComplianceIssue(
                    code = com.nunziotech.koradest.core.model.IssueCode.OVERLAPPING_SERVICES,
                    severity = com.nunziotech.koradest.core.model.IssueSeverity.ERROR,
                    from = overlap.from,
                    to = overlap.to,
                    subject = listOf(overlap.first.schoolName, overlap.second.schoolName)
                        .filter { it.isNotBlank() }
                        .joinToString(" / ")
                        .ifBlank { "—" },
                )
            }
        val absenceIssues = com.nunziotech.koradest.core.domain.calc.compliance.AbsenceComplianceChecker.check(
            absences = absences,
            current = currentService,
            serviceIntervals = serviceIntervals,
            entitlements = entitlements,
            sickLeave = sickLeave,
            today = today,
        )
        val scoreToday = CareerEngine.score(target, scoring, today, unpaid)
        return current.copy(
            loading = false,
            scoring = scoring,
            effectiveTarget = target,
            activeProfiles = activeProfiles,
            hasDeclaredProfiles = CareerApplications.hasDeclaredProfiles(scoring),
            latestApplication = CareerApplications.latestApplicationWithProfiles(scoring)
                ?: CareerApplications.latestApplication(scoring),
            currentService = currentService,
            inService = inService,
            complianceIssues = overlapIssues + absenceIssues,
            titlesInApplications = CareerApplications.titlesUsedInApplications(scoring),
            entitlements = entitlements,
            milestones24Months = com.nunziotech.koradest.module.scoring.milestone.Milestone24MonthsTracker
                .evaluateAll(scoring, today, unpaid),
            hasChildren = hasChildren,
            requirement = requirement,
            checklist = CareerChecklist.evaluate(scoring, requirement),
            teacherSummary = TeacherScoring.evaluate(scoring.services, today).takeIf { it.years.isNotEmpty() },
            scoreToday = scoreToday,
            rules = ThirdBandRules.sourceFor(scoreToday.decreeId),
            permanentToday = PermanentRanking.score(target, scoring, today, unpaid),
            scoreEndOfYear = CareerEngine.score(target, scoring, endOfYear, unpaid),
            projection = CareerEngine.projection(target, scoring, today, unpaid),
            profiles = activeProfiles.map { profile ->
                ProfileScore(
                    profile = profile,
                    todayMilli = CareerEngine.score(profile, scoring, today, unpaid).totalMilli,
                    endOfYearMilli = CareerEngine.score(profile, scoring, endOfYear, unpaid).totalMilli,
                    requirementDays = CareerEngine.requirementDays(profile, scoring, today, unpaid),
                )
            }.sortedByDescending { it.endOfYearMilli },
            future = scorePoint(target, scoring, current.futureDate, unpaid),
            scenarios = scenarios(target, scoring, current.futureDate, unpaid),
            importable = SchoolRecords.contracts(archive.school).filterNot { (it.start to it.end) in known },
            importFallbackRole = NoipaServiceClassifier.defaultRole(archive, profileQualification, target),
        )
    }

    fun scorePoint(
        target: AtaProfile,
        scoring: ScoringProfile,
        date: LocalDate,
        unpaid: List<Interval>,
    ): ScorePoint = ScorePoint(
        date = date,
        result = CareerEngine.score(target, scoring, date, unpaid),
        requirementDays = CareerEngine.requirementDays(target, scoring, date, unpaid),
    )

    fun scenarios(
        target: AtaProfile,
        scoring: ScoringProfile,
        date: LocalDate,
        unpaid: List<Interval>,
    ): List<ScenarioResult> {
        val base = CareerEngine.score(target, scoring, date, unpaid).totalMilli
        val lastBusy = scoring.services.maxOfOrNull { it.end }?.takeIf { it.isAfter(date) } ?: date
        return Scenario.entries.map { scenario ->
            val months = when (scenario) {
                Scenario.ONE_MONTH -> 1L
                Scenario.SIX_MONTHS -> 6L
                Scenario.ONE_YEAR -> 12L
                else -> 0L
            }
            val changed = if (months > 0L) {
                val start = lastBusy.plusDays(1)
                val extra = ServicePeriod(
                    id = "scenario",
                    kind = ServiceKind.PROFILE_SPECIFIC,
                    role = target,
                    sector = SchoolSector.STATE,
                    start = start,
                    end = start.plusDays(months * ScenarioMonthDays - 1),
                )
                CareerEngine.score(target, scoring.copy(services = scoring.services + extra), extra.end, unpaid)
            } else {
                val kind = if (scenario == Scenario.DEGREE) TitleKind.DEGREE else TitleKind.DIGITAL_CERTIFICATION
                val extra = Title("scenario", kind, "scenario", date)
                CareerEngine.score(target, scoring.copy(titles = scoring.titles + extra), date, unpaid)
            }
            ScenarioResult(scenario, changed.totalMilli, changed.totalMilli - base)
        }
    }
}
