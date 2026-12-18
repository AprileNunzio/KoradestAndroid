package com.nunziotech.koradest.core.model

import java.time.LocalDate

enum class IssueSeverity { INFO, WARNING, ERROR }

enum class IssueCode {
    NOT_IN_SERVICE,

    ABSENCE_OUTSIDE_SERVICE,

    QUOTA_EXCEEDED,

    UNPAID_FOR_CONTRACT,

    SICK_LEAVE_UNPAID_DAYS,

    SICK_LEAVE_CEILING_REACHED,

    OVERLAPPING_SERVICES,

    SEX_MISSING,

    PREGNANCY_DUE_DATE_MISSING,

    PREGNANCY_DUE_DATE_PAST,

    FISCAL_CODE_MISMATCH,

    DOCUMENT_EXPIRED,
}

data class ComplianceIssue(
    val code: IssueCode,
    val severity: IssueSeverity,
    val category: AbsenceCategory? = null,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val used: Int? = null,
    val quota: Int? = null,
    val subject: String = "",
)
