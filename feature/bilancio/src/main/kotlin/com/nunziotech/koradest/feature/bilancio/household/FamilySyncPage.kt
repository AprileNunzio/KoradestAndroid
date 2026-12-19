package com.nunziotech.koradest.feature.bilancio.household

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ConnectedChoice
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.HouseholdSettlementReport
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.R
import com.nunziotech.koradest.feature.bilancio.ui.money

internal fun LazyListScope.familySyncPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val household = state.plan.household
    item(key = "family-hero") {
        FamilyHeroCard(state)
    }
    item(key = "mode-section") {
        ModeSection(household.mode, onEvent)
    }
    item(key = "share-section") {
        ShareSection(household.sharedKinds, onEvent)
    }
    item(key = "members-section") {
        MembersSection(household.members, state.amountsHidden, onEvent)
    }
    state.settlement?.takeIf { household.mode == HouseholdMode.SPLIT_EXPENSES && household.members.size >= 2 }?.let { report ->
        item(key = "settlement-section") {
            SettlementSection(report, state.amountsHidden, onEvent)
        }
    }
    if (household.pendingConflicts.isNotEmpty()) {
        item(key = "conflicts-section") {
            ConflictsSection(household.pendingConflicts, state.amountsHidden, onEvent)
        }
    }
    item(key = "p2p-sync-section") {
        P2pSyncSection(state, onEvent)
    }
}

@Composable
private fun FamilyHeroCard(state: BudgetUiState) {
    val household = state.plan.household
    val sync = state.syncState
    GradientCard(
        colors = Gradients.Hero,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.Group,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassBadge(Icons.Filled.Group)
                Text(
                    text = stringResource(R.string.household_hero_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = OnGradient,
                )
            }
            Text(
                text = stringResource(household.mode.label()),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = OnGradient,
            )
            GlassPill(
                text = stringResource(R.string.household_hero_members_count, household.members.size),
                icon = Icons.Filled.Person,
            )
            GlassPill(
                text = pluralStringResource(
                    if (sync.scanning) R.plurals.sync_scanner_active else R.plurals.sync_scanner_idle,
                    sync.discoveredPeers.size,
                    sync.discoveredPeers.size,
                ),
                icon = Icons.Filled.Wifi,
            )
            if (household.pendingConflicts.isNotEmpty()) {
                GlassPill(
                    text = pluralStringResource(
                        R.plurals.sync_conflicts_banner,
                        household.pendingConflicts.size,
                        household.pendingConflicts.size,
                    ),
                    icon = Icons.Filled.Warning,
                )
            }
        }
    }
}

@Composable
private fun ModeSection(selected: HouseholdMode, onEvent: (BudgetEvent) -> Unit) {
    val modes = HouseholdMode.entries
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        GroupTitle(stringResource(R.string.household_mode_title), Modifier.semantics { heading() })
        if (isLargeFontScale()) {
            ChoiceChips(
                options = modes,
                selected = selected,
                label = { stringResource(it.shortLabel()) },
                onSelected = { mode -> if (mode != selected) onEvent(BudgetEvent.HouseholdModeChanged(mode)) },
            )
        } else {
            ConnectedChoice(
                options = modes,
                selected = selected,
                label = { stringResource(it.shortLabel()) },
                onSelected = { mode -> onEvent(BudgetEvent.HouseholdModeChanged(mode)) },
            )
        }
        Explanation(stringResource(selected.description()))
    }
}

@Composable
private fun MembersSection(
    members: List<HouseholdMember>,
    hidden: Boolean,
    onEvent: (BudgetEvent) -> Unit,
) {
    var editing by remember { mutableStateOf<HouseholdMember?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    val largeFont = isLargeFontScale()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        GroupTitle(stringResource(R.string.household_members_title), Modifier.semantics { heading() })
        if (members.isEmpty()) {
            Explanation(stringResource(R.string.household_members_empty))
        } else {
            members.forEach { member ->
                SurfaceCard {
                    if (largeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            Text(member.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (member.isLocalOwner) {
                                Pill(stringResource(R.string.household_owner_badge), Accent.PRIMARY)
                            }
                            if (member.monthlyIncomeCents > 0L) {
                                Text(
                                    text = stringResource(
                                        R.string.household_member_income_label,
                                        money(member.monthlyIncomeCents, hidden),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ExpressiveOutlinedButton(onClick = { editing = member }) {
                                    Text(stringResource(R.string.budget_edit))
                                }
                                ExpressiveIconButton(onClick = { onEvent(BudgetEvent.DeleteHouseholdMember(member.id)) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(member.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    if (member.isLocalOwner) {
                                        Pill(stringResource(R.string.household_owner_badge), Accent.PRIMARY)
                                    }
                                }
                                if (member.monthlyIncomeCents > 0L) {
                                    Text(
                                        text = stringResource(
                                            R.string.household_member_income_label,
                                            money(member.monthlyIncomeCents, hidden),
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row {
                                ExpressiveOutlinedButton(onClick = { editing = member }) {
                                    Text(stringResource(R.string.budget_edit))
                                }
                                ExpressiveIconButton(onClick = { onEvent(BudgetEvent.DeleteHouseholdMember(member.id)) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                                }
                            }
                        }
                    }
                }
            }
        }
        ExpressiveFilledTonalButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
            Text(stringResource(R.string.household_member_add))
        }
    }
    if (showAdd || editing != null) {
        HouseholdMemberDialog(
            existing = editing,
            nextAccentIndex = members.size,
            hasOwner = members.any { it.isLocalOwner },
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { member ->
                onEvent(BudgetEvent.SaveHouseholdMember(member))
                showAdd = false
                editing = null
            },
        )
    }
}

@Composable
private fun SettlementSection(
    report: HouseholdSettlementReport,
    hidden: Boolean,
    onEvent: (BudgetEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        GroupTitle(
            text = stringResource(R.string.household_settlement_title),
            modifier = Modifier.semantics { heading() },
            trailing = money(report.totalSharedExpensesCents, hidden),
        )
        report.members.forEach { summary ->
            SurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(summary.member.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = stringResource(
                                R.string.household_member_paid_vs_owed,
                                money(summary.paidSharedCents, hidden),
                                money(summary.owedSharedCents, hidden),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = (if (summary.netSettlementCents >= 0L) "+" else "") + money(summary.netSettlementCents, hidden),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        if (report.transfers.isEmpty()) {
            Explanation(stringResource(R.string.household_settlement_even))
        } else {
            val largeFont = isLargeFontScale()
            report.transfers.forEach { transfer ->
                SurfaceCard {
                    val onMarkSettled: () -> Unit = {
                        onEvent(
                            BudgetEvent.MarkSettlementPaid(
                                transfer.fromMember.id,
                                transfer.toMember.id,
                                transfer.amountCents,
                            ),
                        )
                    }
                    if (largeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.household_transfer_label,
                                    transfer.fromMember.name,
                                    transfer.toMember.name,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = money(transfer.amountCents, hidden),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            ExpressiveFilledTonalButton(
                                onClick = onMarkSettled,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                                Text(stringResource(R.string.household_mark_settled))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        R.string.household_transfer_label,
                                        transfer.fromMember.name,
                                        transfer.toMember.name,
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = money(transfer.amountCents, hidden),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            ExpressiveFilledTonalButton(onClick = onMarkSettled) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                                Text(stringResource(R.string.household_mark_settled))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun HouseholdMode.label(): Int = when (this) {
    HouseholdMode.SINGLE -> R.string.household_mode_single
    HouseholdMode.SHARED_POOL -> R.string.household_mode_shared
    HouseholdMode.SPLIT_EXPENSES -> R.string.household_mode_split
}

private fun HouseholdMode.shortLabel(): Int = when (this) {
    HouseholdMode.SINGLE -> R.string.household_mode_single_short
    HouseholdMode.SHARED_POOL -> R.string.household_mode_shared_short
    HouseholdMode.SPLIT_EXPENSES -> R.string.household_mode_split_short
}

private fun HouseholdMode.description(): Int = when (this) {
    HouseholdMode.SINGLE -> R.string.household_mode_single_desc
    HouseholdMode.SHARED_POOL -> R.string.household_mode_shared_desc
    HouseholdMode.SPLIT_EXPENSES -> R.string.household_mode_split_desc
}
