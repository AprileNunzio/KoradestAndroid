package com.nunziotech.koradest.module.profile

import com.nunziotech.koradest.core.model.ComplianceIssue
import com.nunziotech.koradest.core.model.IssueCode
import com.nunziotech.koradest.core.model.IssueSeverity
import java.time.LocalDate

/**
 * Controlli automatici di coerenza sul Profilo Personale (dati anagrafici, famiglia e documenti).
 */
object ProfileComplianceChecker {

    fun check(profile: PersonalProfile, today: LocalDate): List<ComplianceIssue> = buildList {
        val id = profile.identity
        val hasAnyData = id.firstName.isNotBlank() ||
            id.lastName.isNotBlank() ||
            id.fiscalCode.isNotBlank() ||
            id.birthDate != null ||
            profile.dependents.isNotEmpty() ||
            profile.familyCare != FamilyCareStatus()

        if (hasAnyData && id.sex == null) {
            add(ComplianceIssue(code = IssueCode.SEX_MISSING, severity = IssueSeverity.INFO))
        }

        if (id.fiscalCode.isNotBlank()) {
            val normalized = FiscalCode.normalize(id.fiscalCode)
            val valid = FiscalCode.isValid(normalized) &&
                FiscalCode.matches(id.copy(fiscalCode = normalized), today.year)
            if (!valid) {
                add(ComplianceIssue(code = IssueCode.FISCAL_CODE_MISMATCH, severity = IssueSeverity.ERROR))
            }
        }

        if (id.sex == Sex.FEMALE && profile.familyCare.isPregnant) {
            val due = profile.familyCare.expectedDueDate
            when {
                due == null -> add(
                    ComplianceIssue(
                        code = IssueCode.PREGNANCY_DUE_DATE_MISSING,
                        severity = IssueSeverity.WARNING,
                    ),
                )
                due.isBefore(today) -> add(
                    ComplianceIssue(
                        code = IssueCode.PREGNANCY_DUE_DATE_PAST,
                        severity = IssueSeverity.WARNING,
                        from = due,
                    ),
                )
            }
        }

        profile.documents
            .filter { it.expiresOn.isBefore(today) }
            .sortedBy { it.expiresOn }
            .forEach { doc ->
                val label = doc.number.ifBlank { doc.type.name }
                add(
                    ComplianceIssue(
                        code = IssueCode.DOCUMENT_EXPIRED,
                        severity = IssueSeverity.ERROR,
                        from = doc.expiresOn,
                        subject = label,
                    ),
                )
            }
    }
}
