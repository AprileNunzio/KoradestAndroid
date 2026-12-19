package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.clickable
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContactMail
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ExplainCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.IconBadge
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SummaryCard
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.domain.calc.SeveranceFile
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.feature.noipa.NoipaAnalysis
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.delegations.CollectingContractsCard
import com.nunziotech.koradest.feature.noipa.delegations.DelegationsCard
import com.nunziotech.koradest.feature.noipa.label
import com.nunziotech.koradest.feature.noipa.security.AccountSecurityCard
import com.nunziotech.koradest.feature.noipa.support.SupportRequestsCard
import java.time.LocalDate
import java.time.Month
import java.time.temporal.ChronoUnit

private fun schoolYear(date: LocalDate): String {
    val first = if (date.month >= Month.SEPTEMBER) date.year else date.year - 1
    return "$first/${first + 1}"
}

internal fun contractsContent(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit): LazyListScope.() -> Unit = {
    val contracts = state.derived.contracts
    if (contracts.isEmpty()) {
        emptySection(NoipaSection.CONTRACTS)
    } else {
        item(key = "summary") {
            val active = contracts.count { it.isActive(state.today) }
            SummaryCard(
                label = stringResource(R.string.noipa_contracts_total),
                value = contracts.size.toString(),
                colors = Gradients.Berry,
                icon = Icons.Filled.School,
                supporting = stringResource(R.string.noipa_contracts_active, active),
            )
        }
        item(key = "analysis") { AnalysisButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.CONTRACTS)) } }
        contracts.groupBy { schoolYear(it.start) }.forEach { (year, entries) ->
            item(key = "year-$year") { GroupTitle(stringResource(R.string.noipa_school_year, year)) }
            items(entries.size, key = { "contract-$year-$it" }) { index ->
                val contract = entries[index]
                ContractCard(
                    contract = contract,
                    today = state.today,
                    onClick = contract.detailId.takeIf { it.isNotBlank() }?.let { id ->
                        { onEvent(NoipaEvent.ContractSelected(id)) }
                    },
                )
            }
        }
    }
}

@Composable
private fun ContractCard(contract: SchoolContract, today: LocalDate, onClick: (() -> Unit)? = null) {
    val active = contract.isActive(today)
    val days = ChronoUnit.DAYS.between(contract.start, contract.end) + 1
    val largeFont = isLargeFontScale()
    SurfaceCard(
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.School, Accent.SECONDARY)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text(
                        text = contract.kind.ifBlank { stringResource(R.string.noipa_contract) },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.noipa_period, shortDate(contract.start), shortDate(contract.end)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (active && largeFont) Pill(stringResource(R.string.noipa_active_now), Accent.PRIMARY)
                }
                if (active && !largeFont) Pill(stringResource(R.string.noipa_active_now), Accent.PRIMARY)
                if (onClick != null) Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
            if (active) {
                val elapsed = ChronoUnit.DAYS.between(contract.start, today) + 1
                val share = (elapsed.toFloat() / days).coerceIn(0f, 1f)
                val entrance = entranceProgress(contract.start)
                ExpressiveLinearProgress(
                    wavy = false,
                    progress = { share * entrance },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                )
                Text(
                    text = stringResource(R.string.noipa_days_left, (days - elapsed).toInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LabelValue(stringResource(R.string.noipa_duration), pluralStringResource(R.plurals.noipa_days, days.toInt(), days.toInt()))
            if (contract.schoolCode.isNotBlank()) {
                LabelValue(stringResource(R.string.noipa_school_code), contract.schoolCode)
            }
            if (contract.weeklyHours.isNotBlank()) {
                LabelValue(stringResource(R.string.noipa_weekly_hours), contract.weeklyHours)
            }
            if (contract.status.isNotBlank()) LabelValue(stringResource(R.string.noipa_status), contract.status)
        }
    }
}

internal fun severanceContent(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit): LazyListScope.() -> Unit = {
    val files = state.derived.severance
    if (files.isEmpty()) {
        emptySection(NoipaSection.SEVERANCE)
    } else {
        item(key = "help") {
            ExplainCard(
                icon = Icons.Filled.Lightbulb,
                accent = Accent.SECONDARY,
                title = stringResource(R.string.noipa_help_tfr_title),
                message = stringResource(R.string.noipa_help_tfr),
                more = stringResource(R.string.noipa_help_tfr_more),
            )
        }
        items(files.size, key = { "severance-$it" }) { index ->
            val file = files[index]
            SeveranceCard(
                file = file,
                onClick = file.detailId.takeIf { it.isNotBlank() }?.let { id ->
                    { onEvent(NoipaEvent.SeveranceSelected(id)) }
                },
            )
        }
    }
}

@Composable
private fun SeveranceCard(file: SeveranceFile, onClick: (() -> Unit)? = null) {
    SurfaceCard(
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.Savings, Accent.TERTIARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.noipa_period, shortDate(file.start), shortDate(file.end)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (file.model.isNotBlank()) Text(file.model, style = MaterialTheme.typography.bodyMedium)
                }
                if (onClick != null) Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
            file.details.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

private fun NoipaRecordKind.icon(): ImageVector = when (this) {
    NoipaRecordKind.IDENTITY -> Icons.Filled.Person
    NoipaRecordKind.EMPLOYMENT -> Icons.Filled.Work
    NoipaRecordKind.RESIDENCE -> Icons.Filled.Home
    NoipaRecordKind.DOMICILE -> Icons.Filled.LocationOn
    NoipaRecordKind.CONTACTS -> Icons.Filled.ContactMail
    NoipaRecordKind.WITHHOLDINGS -> Icons.Filled.Percent
}

internal fun personalContent(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit): LazyListScope.() -> Unit = {
    val records = state.archive.records
        .filter { it.kind != NoipaRecordKind.WITHHOLDINGS }
        .sortedBy { it.kind.ordinal }
    state.snapshot.profile?.let { profile ->
        item(key = "identity") {
            ListRow(
                icon = NoipaSection.PERSONAL.style().icon,
                accent = Accent.PRIMARY,
                title = profile.displayName,
                subtitle = profile.qualification,
            )
        }
    }
    val hasSupportData = state.archive.supportRequests.isNotEmpty() ||
        state.archive.supportTaxonomy.requestTypes.isNotEmpty() ||
        state.archive.supportTaxonomy.administrations.isNotEmpty()
    if (records.isEmpty() &&
        state.archive.accountSecurity == null &&
        !hasSupportData &&
        state.archive.collectingContracts.isEmpty() &&
        state.archive.delegations.isEmpty()
    ) {
        emptySection(NoipaSection.PERSONAL)
    }
    items(records.size, key = { "record-$it" }) { index -> RecordCard(records[index]) }
    if (state.archive.collectingContracts.isNotEmpty()) {
        item(key = "collecting-contracts") { CollectingContractsCard(state.archive.collectingContracts) }
    }
    if (state.archive.delegations.isNotEmpty()) {
        item(key = "profile-delegations") { DelegationsCard(state.archive.delegations, state.amountsHidden) }
    }
    state.archive.accountSecurity?.let { security ->
        item(key = "account-security") { AccountSecurityCard(security) }
    }
    if (hasSupportData) {
        item(key = "support-requests") {
            SupportRequestsCard(
                requests = state.archive.supportRequests,
                taxonomy = state.archive.supportTaxonomy,
                hidden = state.amountsHidden,
            )
        }
    }
    if (state.session is SessionState.Active) {
        item(key = "sign-out") {
            ExpressiveOutlinedButton(
                onClick = { onEvent(NoipaEvent.SignOutClicked) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.noipa_sign_out))
            }
        }
    }
}

@Composable
private fun RecordCard(record: NoipaRecord) {
    val kind = stringResource(record.kind.label())
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(record.kind.icon(), Accent.NEUTRAL)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(kind, style = MaterialTheme.typography.titleMedium)
                    if (record.title.isNotBlank()) Text(record.title, style = MaterialTheme.typography.bodyMedium)
                }
            }
            record.fields.forEach { field ->
                LabelValue(
                    label = stringResource(field.key.label()),
                    value = field.amountCents?.let { MoneyFormatter.format(it) } ?: field.value,
                )
            }
        }
    }
}
