package com.nunziotech.koradest.feature.servizi.career.summary

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.ContractEntitlement
import com.nunziotech.koradest.core.domain.calc.ContractEntitlementsSummary
import com.nunziotech.koradest.core.domain.calc.EntitlementGroup
import com.nunziotech.koradest.core.domain.calc.EntitlementKey
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.feature.servizi.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EntitlementDetailDialog(
    item: ContractEntitlement,
    summary: ContractEntitlementsSummary,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = item.key.icon(),
                contentDescription = null,
                tint = if (item.paid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            )
        },
        title = {
            Text(
                text = stringResource(item.key.titleRes()),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Text(
                        text = entitlementQuotaBadge(item, summary),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.paid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                    )
                    Pill(text = stringResource(item.group.titleRes()), accent = Accent.NEUTRAL)
                }
                Text(
                    text = entitlementDescription(item, summary),
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Pill(
                        text = stringResource(if (item.paid) R.string.career_ent_paid else R.string.career_ent_unpaid),
                        accent = if (item.paid) Accent.PRIMARY else Accent.TERTIARY,
                    )
                    Pill(text = item.normReference, accent = Accent.NEUTRAL)
                    if (item.usedInYear > 0) {
                        Pill(
                            text = stringResource(R.string.career_ent_used_year, item.usedInYear),
                            accent = Accent.SECONDARY,
                        )
                    }
                }
                HorizontalDivider()
                Explanation(stringResource(R.string.career_ent_note))
            }
        },
        confirmButton = {
            ExpressiveTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.career_close))
            }
        },
    )
}

internal fun EntitlementGroup.titleRes(): Int = when (this) {
    EntitlementGroup.HEALTH -> R.string.career_ent_group_health
    EntitlementGroup.LEAVE_AND_PERMITS -> R.string.career_ent_group_leave
    EntitlementGroup.CIVIC_AND_STUDY -> R.string.career_ent_group_civic
    EntitlementGroup.FAMILY_AND_CHILDREN -> R.string.career_ent_group_children
}

internal fun EntitlementKey.titleRes(): Int = when (this) {
    EntitlementKey.SICK_LEAVE -> R.string.career_ent_sick_title
    EntitlementKey.MEDICAL_VISITS -> R.string.career_ent_visits_title
    EntitlementKey.WORK_INJURY_AND_SEVERE -> R.string.career_ent_injury_title
    EntitlementKey.ANNUAL_VACATION -> R.string.career_ent_vacation_title
    EntitlementKey.FORMER_HOLIDAYS -> R.string.career_ent_former_title
    EntitlementKey.PERSONAL_LEAVE -> R.string.career_ent_personal_title
    EntitlementKey.SHORT_PERMITS -> R.string.career_ent_short_permits_title
    EntitlementKey.BEREAVEMENT -> R.string.career_ent_bereavement_title
    EntitlementKey.MARRIAGE -> R.string.career_ent_marriage_title
    EntitlementKey.LAW_104 -> R.string.career_ent_104_title
    EntitlementKey.LAW_104_EXTRAORDINARY_LEAVE -> R.string.career_ent_104_extra_title
    EntitlementKey.BLOOD_DONATION -> R.string.career_ent_blood_title
    EntitlementKey.CONTESTS_AND_EXAMS -> R.string.career_ent_contests_title
    EntitlementKey.STUDY_AND_TRAINING -> R.string.career_ent_study_title
    EntitlementKey.PUBLIC_DUTY -> R.string.career_ent_duty_title
    EntitlementKey.CHILD_SICKNESS_UNDER_3 -> R.string.career_ent_child_u3_title
    EntitlementKey.CHILD_SICKNESS_3_TO_8 -> R.string.career_ent_child_3_8_title
    EntitlementKey.PARENTAL_LEAVE -> R.string.career_ent_parental_title
    EntitlementKey.MATERNITY_PATERNITY -> R.string.career_ent_maternity_title
    EntitlementKey.PATERNITY_LEAVE -> R.string.career_ent_paternity_title
    EntitlementKey.PREGNANCY_HIGH_RISK -> R.string.career_ent_pregnancy_risk_title
    EntitlementKey.PRENATAL_VISITS -> R.string.career_ent_prenatal_title
    EntitlementKey.DAILY_BREASTFEEDING_RESTS -> R.string.career_ent_breastfeeding_title
}

@Composable
internal fun entitlementDescription(item: ContractEntitlement, summary: ContractEntitlementsSummary): String {
    val contract = summary.contractType ?: ContractType.SHORT_SUBSTITUTION
    val isPermanent = contract == ContractType.PERMANENT
    val isFixed = contract == ContractType.FIXED_TERM_UNTIL_31_AUGUST || contract == ContractType.FIXED_TERM_UNTIL_30_JUNE
    val isAta = summary.staffCategory == StaffCategory.ATA
    return when (item.key) {
        EntitlementKey.SICK_LEAVE -> stringResource(
            when {
                isPermanent -> R.string.career_ent_sick_perm
                isFixed -> R.string.career_ent_sick_fixed
                else -> R.string.career_ent_sick_short
            },
        )
        EntitlementKey.MEDICAL_VISITS -> stringResource(
            if (isAta) R.string.career_ent_visits_ata else R.string.career_ent_visits_teacher,
        )
        EntitlementKey.WORK_INJURY_AND_SEVERE -> stringResource(R.string.career_ent_injury_desc)
        EntitlementKey.ANNUAL_VACATION -> {
            val days = item.quotaValue ?: 30
            if (isPermanent) {
                pluralStringResource(R.plurals.career_ent_vacation_perm, days, days)
            } else {
                stringResource(R.string.career_ent_vacation_temp, days)
            }
        }
        EntitlementKey.FORMER_HOLIDAYS -> stringResource(R.string.career_ent_former_desc)
        EntitlementKey.PERSONAL_LEAVE -> stringResource(
            when {
                isPermanent && isAta -> R.string.career_ent_personal_perm_ata
                isPermanent -> R.string.career_ent_personal_perm_teacher
                isFixed && isAta -> R.string.career_ent_personal_fixed_ata
                isFixed -> R.string.career_ent_personal_fixed_teacher
                else -> R.string.career_ent_personal_short
            },
        )
        EntitlementKey.SHORT_PERMITS -> stringResource(
            if (isAta) R.string.career_ent_short_permits_ata else R.string.career_ent_short_permits_teacher,
        )
        EntitlementKey.BEREAVEMENT -> stringResource(R.string.career_ent_bereavement_desc)
        EntitlementKey.MARRIAGE -> stringResource(R.string.career_ent_marriage_desc)
        EntitlementKey.LAW_104 -> stringResource(
            if (isAta) R.string.career_ent_104_ata else R.string.career_ent_104_teacher,
        )
        EntitlementKey.LAW_104_EXTRAORDINARY_LEAVE -> stringResource(R.string.career_ent_104_extra_desc)
        EntitlementKey.BLOOD_DONATION -> stringResource(R.string.career_ent_blood_desc)
        EntitlementKey.CONTESTS_AND_EXAMS -> stringResource(
            if (isPermanent) R.string.career_ent_contests_perm else R.string.career_ent_contests_temp,
        )
        EntitlementKey.STUDY_AND_TRAINING -> stringResource(
            when {
                !isPermanent && !isFixed -> R.string.career_ent_study_short
                isAta -> R.string.career_ent_study_ata
                else -> R.string.career_ent_study_teacher
            },
        )
        EntitlementKey.PUBLIC_DUTY -> stringResource(R.string.career_ent_duty_desc)
        EntitlementKey.CHILD_SICKNESS_UNDER_3 -> stringResource(R.string.career_ent_child_u3_desc)
        EntitlementKey.CHILD_SICKNESS_3_TO_8 -> stringResource(R.string.career_ent_child_3_8_desc)
        EntitlementKey.PARENTAL_LEAVE -> stringResource(R.string.career_ent_parental_desc)
        EntitlementKey.MATERNITY_PATERNITY -> stringResource(R.string.career_ent_maternity_desc)
        EntitlementKey.PATERNITY_LEAVE -> stringResource(R.string.career_ent_paternity_desc)
        EntitlementKey.PREGNANCY_HIGH_RISK -> stringResource(R.string.career_ent_pregnancy_risk_desc)
        EntitlementKey.PRENATAL_VISITS -> stringResource(R.string.career_ent_prenatal_desc)
        EntitlementKey.DAILY_BREASTFEEDING_RESTS -> stringResource(R.string.career_ent_breastfeeding_desc)
    }
}
