package com.nunziotech.koradest.core.domain.calc.compliance

import com.nunziotech.koradest.core.domain.calc.ContractEntitlementsSummary
import com.nunziotech.koradest.core.domain.calc.EntitlementKey
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ComplianceIssue
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.IssueCode
import com.nunziotech.koradest.core.model.IssueSeverity
import java.time.LocalDate

/**
 * Verifica automatica delle assenze rispetto al contratto in essere (CCNL Scuola / ARAN):
 * copertura del servizio, massimali annui, retribuzione e comporto per malattia.
 */
object AbsenceComplianceChecker {

    /**
     * Voci con massimale annuo univoco (giorni, o ore per le visite ATA) confrontabile
     * direttamente con quanto registrato nell'anno scolastico.
     */
    private val annualQuotaKeys: Map<EntitlementKey, AbsenceCategory> = mapOf(
        EntitlementKey.ANNUAL_VACATION to AbsenceCategory.ANNUAL_LEAVE,
        EntitlementKey.FORMER_HOLIDAYS to AbsenceCategory.FORMER_HOLIDAYS,
        EntitlementKey.PERSONAL_LEAVE to AbsenceCategory.PERSONAL_LEAVE,
        EntitlementKey.MARRIAGE to AbsenceCategory.MARRIAGE,
        EntitlementKey.CONTESTS_AND_EXAMS to AbsenceCategory.STUDY_LEAVE,
        EntitlementKey.MEDICAL_VISITS to AbsenceCategory.MEDICAL_VISIT,
    )

    fun check(
        absences: List<Absence>,
        current: CurrentService?,
        serviceIntervals: List<ClosedRange<LocalDate>>,
        entitlements: ContractEntitlementsSummary?,
        sickLeave: SickLeaveStats?,
        today: LocalDate,
    ): List<ComplianceIssue> = buildList {
        if (!ServiceCoverage.isInService(current, today)) {
            add(ComplianceIssue(IssueCode.NOT_IN_SERVICE, IssueSeverity.INFO, to = current?.end))
        }
        if (serviceIntervals.isNotEmpty()) {
            absences
                .filterNot { ServiceCoverage.covers(serviceIntervals, it.startDate, it.endDate) }
                .sortedBy { it.startDate }
                .forEach {
                    add(
                        ComplianceIssue(
                            code = IssueCode.ABSENCE_OUTSIDE_SERVICE,
                            severity = IssueSeverity.WARNING,
                            category = it.category,
                            from = it.startDate,
                            to = it.endDate,
                        ),
                    )
                }
        }
        entitlements?.entitlements?.forEach { entitlement ->
            val category = annualQuotaKeys[entitlement.key] ?: return@forEach
            val quota = entitlement.quotaValue
            if (quota != null && entitlement.usedInYear > quota) {
                add(
                    ComplianceIssue(
                        code = IssueCode.QUOTA_EXCEEDED,
                        severity = IssueSeverity.ERROR,
                        category = category,
                        used = entitlement.usedInYear,
                        quota = quota,
                    ),
                )
            }
            if (!entitlement.paid && entitlement.usedInYear > 0) {
                add(
                    ComplianceIssue(
                        code = IssueCode.UNPAID_FOR_CONTRACT,
                        severity = IssueSeverity.WARNING,
                        category = category,
                        used = entitlement.usedInYear,
                    ),
                )
            }
        }
        sickLeave?.let { stats ->
            if (stats.daysInWindow > 0 && stats.daysRemaining <= 0) {
                add(
                    ComplianceIssue(
                        code = IssueCode.SICK_LEAVE_CEILING_REACHED,
                        severity = IssueSeverity.ERROR,
                        category = AbsenceCategory.SICK_LEAVE,
                        used = stats.daysInWindow,
                        quota = stats.ceilingDays,
                    ),
                )
            } else if (stats.daysUnpaid > 0) {
                add(
                    ComplianceIssue(
                        code = IssueCode.SICK_LEAVE_UNPAID_DAYS,
                        severity = IssueSeverity.WARNING,
                        category = AbsenceCategory.SICK_LEAVE,
                        used = stats.daysUnpaid,
                    ),
                )
            }
        }
    }
}
