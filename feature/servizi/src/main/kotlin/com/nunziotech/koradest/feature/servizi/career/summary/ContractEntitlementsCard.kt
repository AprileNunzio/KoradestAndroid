package com.nunziotech.koradest.feature.servizi.career.summary

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SentimentVeryDissatisfied
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.ContractEntitlement
import com.nunziotech.koradest.core.domain.calc.ContractEntitlementsSummary
import com.nunziotech.koradest.core.domain.calc.EntitlementKey
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.contractLabel

private val TileMinHeight = 112.dp

@Composable
internal fun ContractEntitlementsCard(
    summary: ContractEntitlementsSummary,
    onToggleChildren: (Boolean) -> Unit,
) {
    var selected by remember { mutableStateOf<ContractEntitlement?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        SurfaceCard {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                Text(
                    text = stringResource(R.string.career_entitlements_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                val staffText = stringResource(
                    if (summary.staffCategory == StaffCategory.ATA) R.string.career_staff_ata else R.string.career_staff_teacher,
                )
                if (summary.contractType == null) {
                    Explanation(stringResource(R.string.career_entitlements_no_contract))
                } else {
                    Text(
                        text = stringResource(
                            R.string.career_entitlements_subtitle,
                            stringResource(contractLabel(summary.contractType)),
                            staffText,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = stringResource(R.string.career_entitlements_tap_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimensions.MinTouchTarget)
                        .toggleable(
                            value = summary.hasChildren,
                            role = Role.Switch,
                            onValueChange = onToggleChildren,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.career_has_children_label), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(R.string.career_has_children_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ExpressiveSwitch(checked = summary.hasChildren, onCheckedChange = null)
                }
            }
        }

        val columns = if (isLargeFontScale()) 1 else 2
        summary.entitlements.chunked(columns).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                pair.forEach { entitlement ->
                    EntitlementTileCard(
                        item = entitlement,
                        summary = summary,
                        onClick = { selected = entitlement },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (columns == 2 && pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Text(
            text = stringResource(R.string.career_entitlements_source, summary.normativeSource),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    selected?.let { item ->
        EntitlementDetailDialog(
            item = item,
            summary = summary,
            onDismiss = { selected = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntitlementTileCard(
    item: ContractEntitlement,
    summary: ContractEntitlementsSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val largeFont = isLargeFontScale()
    val pillText = if (item.usedInYear > 0) {
        stringResource(R.string.career_ent_used_short, item.usedInYear)
    } else {
        stringResource(if (item.paid) R.string.career_ent_paid else R.string.career_ent_unpaid)
    }
    val pillAccent = when {
        item.usedInYear > 0 -> Accent.SECONDARY
        item.paid -> Accent.PRIMARY
        else -> Accent.TERTIARY
    }
    val iconTint = if (item.paid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    SurfaceCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TileMinHeight)
                .padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            if (largeFont) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Icon(
                        imageVector = item.key.icon(),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                    Pill(text = pillText, accent = pillAccent)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = item.key.icon(),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                    Pill(text = pillText, accent = pillAccent)
                }
            }
            Text(
                text = entitlementQuotaBadge(item, summary),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = iconTint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(item.key.titleRes()),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (largeFont) 4 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun EntitlementKey.icon(): ImageVector = when (this) {
    EntitlementKey.SICK_LEAVE -> Icons.Filled.LocalHospital
    EntitlementKey.MEDICAL_VISITS -> Icons.Filled.MedicalServices
    EntitlementKey.WORK_INJURY_AND_SEVERE -> Icons.Filled.HealthAndSafety
    EntitlementKey.ANNUAL_VACATION -> Icons.Filled.BeachAccess
    EntitlementKey.FORMER_HOLIDAYS -> Icons.Filled.Event
    EntitlementKey.PERSONAL_LEAVE -> Icons.Filled.Person
    EntitlementKey.SHORT_PERMITS -> Icons.Filled.Schedule
    EntitlementKey.BEREAVEMENT -> Icons.Filled.SentimentVeryDissatisfied
    EntitlementKey.MARRIAGE -> Icons.Filled.Favorite
    EntitlementKey.LAW_104 -> Icons.AutoMirrored.Filled.Accessible
    EntitlementKey.LAW_104_EXTRAORDINARY_LEAVE -> Icons.AutoMirrored.Filled.Accessible
    EntitlementKey.BLOOD_DONATION -> Icons.Filled.Bloodtype
    EntitlementKey.CONTESTS_AND_EXAMS -> Icons.Filled.Quiz
    EntitlementKey.STUDY_AND_TRAINING -> Icons.AutoMirrored.Filled.MenuBook
    EntitlementKey.PUBLIC_DUTY -> Icons.Filled.Gavel
    EntitlementKey.CHILD_SICKNESS_UNDER_3 -> Icons.Filled.ChildCare
    EntitlementKey.CHILD_SICKNESS_3_TO_8 -> Icons.Filled.ChildCare
    EntitlementKey.PARENTAL_LEAVE -> Icons.Filled.FamilyRestroom
    EntitlementKey.MATERNITY_PATERNITY -> Icons.Filled.FamilyRestroom
    EntitlementKey.PATERNITY_LEAVE -> Icons.Filled.FamilyRestroom
    EntitlementKey.PREGNANCY_HIGH_RISK -> Icons.Filled.HealthAndSafety
    EntitlementKey.PRENATAL_VISITS -> Icons.Filled.MedicalServices
    EntitlementKey.DAILY_BREASTFEEDING_RESTS -> Icons.Filled.ChildCare
}

@Composable
internal fun entitlementQuotaBadge(item: ContractEntitlement, summary: ContractEntitlementsSummary): String {
    val contract = summary.contractType ?: ContractType.SHORT_SUBSTITUTION
    val isPermanent = contract == ContractType.PERMANENT
    val isFixed = contract == ContractType.FIXED_TERM_UNTIL_31_AUGUST || contract == ContractType.FIXED_TERM_UNTIL_30_JUNE
    val isAta = summary.staffCategory == StaffCategory.ATA
    return when (item.key) {
        EntitlementKey.SICK_LEAVE -> {
            val months = item.quotaValue ?: 1
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_months, months, months)
        }
        EntitlementKey.MEDICAL_VISITS -> if (isAta) {
            val hours = item.quotaValue ?: 18
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_hours, hours, hours)
        } else {
            stringResource(R.string.career_ent_badge_cert)
        }
        EntitlementKey.WORK_INJURY_AND_SEVERE -> "100%"
        EntitlementKey.ANNUAL_VACATION -> {
            val days = item.quotaValue ?: 30
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.FORMER_HOLIDAYS -> {
            val days = item.quotaValue ?: 4
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.PERSONAL_LEAVE -> {
            val days = item.quotaValue ?: 3
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.SHORT_PERMITS -> if (isAta) {
            val hours = item.quotaValue ?: 36
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_hours, hours, hours)
        } else {
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_hours_day, 2, 2)
        }
        EntitlementKey.BEREAVEMENT -> {
            val days = item.quotaValue ?: 3
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.MARRIAGE -> {
            val days = item.quotaValue ?: 15
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.LAW_104 -> {
            val days = item.quotaValue ?: 3
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days_month, days, days)
        }
        EntitlementKey.LAW_104_EXTRAORDINARY_LEAVE -> {
            val years = item.quotaValue ?: 2
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_years, years, years)
        }
        EntitlementKey.BLOOD_DONATION -> {
            val days = item.quotaValue ?: 1
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.CONTESTS_AND_EXAMS -> {
            val days = item.quotaValue ?: 8
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.STUDY_AND_TRAINING -> if (isPermanent || isFixed) {
            val hours = item.quotaValue ?: 150
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_hours, hours, hours)
        } else {
            stringResource(R.string.career_ent_badge_exams)
        }
        EntitlementKey.PUBLIC_DUTY -> "100%"
        EntitlementKey.CHILD_SICKNESS_UNDER_3 -> {
            val days = item.quotaValue ?: 30
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.CHILD_SICKNESS_3_TO_8 -> {
            val days = item.quotaValue ?: 5
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days, days, days)
        }
        EntitlementKey.PARENTAL_LEAVE -> {
            val days = item.quotaValue ?: 30
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days_100, days, days)
        }
        EntitlementKey.MATERNITY_PATERNITY -> stringResource(R.string.career_ent_badge_maternity)
        EntitlementKey.PATERNITY_LEAVE -> {
            val days = item.quotaValue ?: 10
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_days_100, days, days)
        }
        EntitlementKey.PREGNANCY_HIGH_RISK -> "100%"
        EntitlementKey.PRENATAL_VISITS -> "100%"
        EntitlementKey.DAILY_BREASTFEEDING_RESTS -> {
            val hours = item.quotaValue ?: 2
            androidx.compose.ui.res.pluralStringResource(R.plurals.career_ent_badge_hours_day, hours, hours)
        }
    }
}
