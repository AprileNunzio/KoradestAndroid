package com.nunziotech.koradest.core.designsystem.rich

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ComplianceIssue
import com.nunziotech.koradest.core.model.IssueCode
import com.nunziotech.koradest.core.model.IssueSeverity

/**
 * Riquadro unico delle segnalazioni normative (CCNL Scuola / ARAN): le anomalie sono ordinate
 * per gravità e ciascuna spiega cosa non va e come correggerla.
 */
@Composable
fun ComplianceIssuesCard(
    issues: List<ComplianceIssue>,
    modifier: Modifier = Modifier,
    categoryLabel: @Composable (AbsenceCategory) -> String = { stringResource(it.dsLabelRes()) },
) {
    if (issues.isEmpty()) return
    val worst = issues.maxOf { it.severity }
    val container = when (worst) {
        IssueSeverity.ERROR -> MaterialTheme.colorScheme.errorContainer
        IssueSeverity.WARNING -> MaterialTheme.colorScheme.tertiaryContainer
        IssueSeverity.INFO -> MaterialTheme.colorScheme.secondaryContainer
    }
    val content = when (worst) {
        IssueSeverity.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        IssueSeverity.WARNING -> MaterialTheme.colorScheme.onTertiaryContainer
        IssueSeverity.INFO -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                text = pluralStringResource(R.plurals.ds_issues_title, issues.size, issues.size),
                style = MaterialTheme.typography.titleMedium,
            )
            issues.sortedByDescending { it.severity }.forEach { issue ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = when (issue.severity) {
                            IssueSeverity.ERROR -> Icons.Filled.Error
                            IssueSeverity.WARNING -> Icons.Filled.Warning
                            IssueSeverity.INFO -> Icons.Filled.Info
                        },
                        contentDescription = null,
                    )
                    Text(
                        text = issueMessage(issue, categoryLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                text = stringResource(R.string.ds_issues_footer),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun issueMessage(issue: ComplianceIssue, categoryLabel: @Composable (AbsenceCategory) -> String): String {
    val category = issue.category?.let { categoryLabel(it) }.orEmpty()
    val from = issue.from?.let(::shortDate).orEmpty()
    val to = issue.to?.let(::shortDate).orEmpty()
    val used = issue.used ?: 0
    val quota = issue.quota ?: 0
    return when (issue.code) {
        IssueCode.NOT_IN_SERVICE -> if (issue.to != null) {
            stringResource(R.string.ds_issue_not_in_service_since, to)
        } else {
            stringResource(R.string.ds_issue_not_in_service)
        }
        IssueCode.ABSENCE_OUTSIDE_SERVICE -> stringResource(R.string.ds_issue_absence_outside, category, from, to)
        IssueCode.QUOTA_EXCEEDED -> stringResource(R.string.ds_issue_quota_exceeded, category, used, quota)
        IssueCode.UNPAID_FOR_CONTRACT -> stringResource(R.string.ds_issue_unpaid, category, used)
        IssueCode.SICK_LEAVE_UNPAID_DAYS -> pluralStringResource(R.plurals.ds_issue_sick_unpaid, used, used)
        IssueCode.SICK_LEAVE_CEILING_REACHED -> stringResource(R.string.ds_issue_sick_ceiling, used, quota)
        IssueCode.OVERLAPPING_SERVICES -> stringResource(R.string.ds_issue_overlap, from, to, issue.subject)
        IssueCode.SEX_MISSING -> stringResource(R.string.ds_issue_sex_missing)
        IssueCode.PREGNANCY_DUE_DATE_MISSING -> stringResource(R.string.ds_issue_due_date_missing)
        IssueCode.PREGNANCY_DUE_DATE_PAST -> stringResource(R.string.ds_issue_due_date_past, from)
        IssueCode.FISCAL_CODE_MISMATCH -> stringResource(R.string.ds_issue_fiscal_code)
        IssueCode.DOCUMENT_EXPIRED -> stringResource(R.string.ds_issue_document_expired, issue.subject, from)
    }
}

private fun AbsenceCategory.dsLabelRes(): Int = when (this) {
    AbsenceCategory.SICK_LEAVE -> R.string.ds_abs_cat_sick
    AbsenceCategory.MEDICAL_VISIT -> R.string.ds_abs_cat_visit
    AbsenceCategory.ANNUAL_LEAVE -> R.string.ds_abs_cat_annual
    AbsenceCategory.PERSONAL_LEAVE -> R.string.ds_abs_cat_personal
    AbsenceCategory.LAW_104 -> R.string.ds_abs_cat_104
    AbsenceCategory.PARENTAL_LEAVE -> R.string.ds_abs_cat_parental
    AbsenceCategory.TRAINING -> R.string.ds_abs_cat_training
    AbsenceCategory.UNPAID_LEAVE -> R.string.ds_abs_cat_unpaid
    AbsenceCategory.WORK_INJURY -> R.string.ds_abs_cat_injury
    AbsenceCategory.MATERNITY -> R.string.ds_abs_cat_maternity
    AbsenceCategory.CHILD_SICKNESS -> R.string.ds_abs_cat_child
    AbsenceCategory.DISABILITY_LEAVE -> R.string.ds_abs_cat_disability
    AbsenceCategory.STUDY_LEAVE -> R.string.ds_abs_cat_study
    AbsenceCategory.BEREAVEMENT -> R.string.ds_abs_cat_bereavement
    AbsenceCategory.MARRIAGE -> R.string.ds_abs_cat_marriage
    AbsenceCategory.BLOOD_DONATION -> R.string.ds_abs_cat_blood
    AbsenceCategory.PUBLIC_DUTY -> R.string.ds_abs_cat_duty
    AbsenceCategory.FORMER_HOLIDAYS -> R.string.ds_abs_cat_former
    AbsenceCategory.STRIKE -> R.string.ds_abs_cat_strike
    AbsenceCategory.OTHER -> R.string.ds_abs_cat_other
}
