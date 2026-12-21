package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.LeaseInsights
import com.nunziotech.koradest.core.domain.calc.LeasePaymentState
import com.nunziotech.koradest.core.domain.calc.LeaseStatus
import com.nunziotech.koradest.core.domain.calc.LeaseSummary
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.LeaseDepositStatus
import com.nunziotech.koradest.core.model.LeaseRole
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.R
import com.nunziotech.koradest.feature.bilancio.WalletForm

private val PaidBarColor = Color(0xFF2E7D32)
private val PartialBarColor = Color(0xFFF9A825)
private val LateBarColor = Color(0xFFC62828)
private val SkippedBarColor = Color(0xFF757575)
private val UpcomingBarColor = Color(0xFF1565C0)
private val NoneBarColor = Color(0x33757575)

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.leaseDetail(
    lease: Lease,
    state: BudgetUiState,
    onEvent: (BudgetEvent) -> Unit,
) {
    val hidden = state.amountsHidden
    val summary = LeaseInsights.summarize(lease, state.ledger, state.today, state.plan)
    val active = lease.endsOn?.let { !lease.nextDue.isAfter(it) } != false

    item(key = "lease-detail-hero") {
        LeaseDetailHero(lease, summary, state, active, hidden, onEvent)
    }

    item(key = "lease-detail-overview") {
        LeaseOverviewCard(lease, summary, hidden)
    }

    item(key = "lease-detail-chart") {
        LeaseChartCard(summary)
    }

    if (lease.depositCents > 0L) {
        item(key = "lease-detail-deposit") {
            LeaseDepositCard(lease, hidden, onEvent)
        }
    }

    item(key = "lease-detail-istat") {
        LeaseIstatCard(lease, summary, hidden, onEvent)
    }

    if (summary.utilities.isNotEmpty()) {
        item(key = "lease-detail-utilities") {
            LeaseUtilitiesCard(summary, hidden)
        }
    }

    item(key = "lease-detail-history-title") {
        GroupTitle(stringResource(R.string.budget_lease_history_title))
    }
    if (summary.history.isEmpty()) {
        item(key = "lease-detail-history-empty") {
            SurfaceCard {
                Text(
                    stringResource(R.string.budget_lease_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(Spacing.S),
                )
            }
        }
    } else {
        items(summary.history.size, key = { "lh-${summary.history[it].key}" }) { index ->
            val item = summary.history[index]
            SurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Text(shortDate(item.date), style = MaterialTheme.typography.titleSmall)
                        Text(money(item.amountCents, hidden), style = MaterialTheme.typography.bodyMedium)
                    }
                    Pill(
                        text = stringResource(item.state.label()),
                        accent = when (item.state) {
                            LeasePaymentState.PAID -> Accent.PRIMARY
                            LeasePaymentState.LATE -> Accent.TERTIARY
                            else -> Accent.SECONDARY
                        },
                    )
                }
            }
        }
    }

    item(key = "lease-detail-edit") {
        ExpressiveFilledTonalButton(
            onClick = { onEvent(BudgetEvent.EditItem(lease.id)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
            Text(stringResource(R.string.budget_edit_lease))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeaseDetailHero(
    lease: Lease,
    summary: LeaseSummary,
    state: BudgetUiState,
    active: Boolean,
    hidden: Boolean,
    onEvent: (BudgetEvent) -> Unit,
) {
    var paying by remember { mutableStateOf(false) }
    var postponing by remember { mutableStateOf(false) }

    if (paying) {
        LeasePaymentDialog(
            lease = lease,
            plan = state.plan,
            onConfirm = { parts ->
                onEvent(BudgetEvent.SettleParts("lease:${lease.id}", parts))
                paying = false
            },
            onSkip = {
                onEvent(BudgetEvent.SkipDue("lease:${lease.id}"))
                paying = false
            },
            onDismiss = { paying = false },
        )
    }
    if (postponing) {
        var newDate by remember { mutableStateOf(lease.nextDue.plusDays(7)) }
        AlertDialog(
            onDismissRequest = { postponing = false },
            title = { Text(stringResource(R.string.budget_lease_postpone)) },
            text = {
                DateField(
                    value = newDate,
                    onValueChange = { newDate = it },
                    label = stringResource(R.string.budget_lease_new_due_date),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                ExpressiveButton(
                    onClick = {
                        onEvent(BudgetEvent.LeasePostponed(lease.id, newDate))
                        postponing = false
                    },
                ) { Text(stringResource(R.string.budget_save)) }
            },
            dismissButton = {
                ExpressiveTextButton(onClick = { postponing = false }) {
                    Text(stringResource(R.string.budget_lease_cancel))
                }
            },
        )
    }

    GradientCard(colors = Gradients.Ocean, watermark = Icons.Filled.Home) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                Icon(Icons.Filled.Home, contentDescription = null, tint = OnGradient)
                Column {
                    Text(lease.name, style = MaterialTheme.typography.titleLarge, color = OnGradient)
                    if (lease.address.isNotBlank()) {
                        Text(lease.address, style = MaterialTheme.typography.bodySmall, color = OnGradient.copy(alpha = 0.85f))
                    }
                    if (lease.landlord.isNotBlank()) {
                        Text(lease.landlord, style = MaterialTheme.typography.bodySmall, color = OnGradient.copy(alpha = 0.8f))
                    }
                }
            }
            Text(money(lease.monthlyCents, hidden), style = MaterialTheme.typography.headlineMedium, color = OnGradient)
            summary.progressPercent?.let { percent ->
                ExpressiveLinearProgress(
                    wavy = false,
                    progress = { percent / 100f },
                    color = OnGradient,
                    trackColor = OnGradient.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                GlassPill(stringResource(lease.role.label()))
                GlassPill(stringResource(lease.paymentMethod.label()))
                if (lease.deductible730) GlassPill(stringResource(R.string.budget_lease_tag_730))
                if (lease.sharedWithMembers) GlassPill(stringResource(R.string.budget_lease_tag_shared))
                summary.monthsRemaining?.takeIf { summary.status != LeaseStatus.ENDED }?.let {
                    GlassPill(pluralStringResource(R.plurals.budget_lease_months_left, it.toInt(), it.toInt()))
                }
                if (active) {
                    GlassPill(
                        stringResource(
                            if (lease.nextDue.isBefore(state.today)) R.string.budget_overdue else R.string.budget_next_due,
                            shortDate(lease.nextDue),
                        ),
                    )
                }
            }
            if (active) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    ExpressiveFilledTonalButton(
                        onClick = { paying = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                        Text(stringResource(R.string.budget_mark_paid))
                    }
                    ExpressiveFilledTonalButton(
                        onClick = { postponing = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                        Text(stringResource(R.string.budget_lease_postpone))
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaseOverviewCard(lease: Lease, summary: LeaseSummary, hidden: Boolean) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.budget_lease_overview_title), style = MaterialTheme.typography.titleSmall)
            OverviewRow(stringResource(R.string.budget_field_rent), money(lease.rentCents, hidden))
            if (lease.chargesCents > 0L) {
                OverviewRow(stringResource(R.string.budget_field_charges), money(lease.chargesCents, hidden))
            }
            if (summary.monthlyAdjustmentReserveCents > 0L) {
                OverviewRow(
                    stringResource(R.string.budget_lease_adjustment_reserve),
                    money(summary.monthlyAdjustmentReserveCents, hidden),
                )
            }
            OverviewRow(stringResource(R.string.budget_lease_yearly_label), money(summary.totalCostPerYearCents, hidden))
            OverviewRow(stringResource(R.string.budget_lease_paid_year_label), money(summary.paidThisYearCents, hidden))
            summary.noticeDeadline?.let {
                OverviewRow(stringResource(R.string.budget_lease_notice_label), shortDate(it))
            }
            if (lease.role == LeaseRole.LANDLORD) {
                summary.annualFlatTaxCents?.let {
                    OverviewRow(stringResource(R.string.budget_lease_flat_tax_label), money(it, hidden))
                }
                summary.registrationTaxCents?.let {
                    OverviewRow(stringResource(R.string.budget_lease_reg_tax_label), money(it, hidden))
                }
            }
        }
    }
}

@Composable
private fun OverviewRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun LeaseChartCard(summary: LeaseSummary) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.budget_lease_chart_title), style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                summary.last12Months.forEach { point ->
                    val color = when (point.state) {
                        LeasePaymentState.PAID -> PaidBarColor
                        LeasePaymentState.PARTIAL -> PartialBarColor
                        LeasePaymentState.LATE -> LateBarColor
                        LeasePaymentState.SKIPPED -> SkippedBarColor
                        LeasePaymentState.UPCOMING -> UpcomingBarColor
                        LeasePaymentState.NONE -> NoneBarColor
                    }
                    val barHeight = when (point.state) {
                        LeasePaymentState.PAID -> 40.dp
                        LeasePaymentState.PARTIAL -> 26.dp
                        LeasePaymentState.LATE -> 32.dp
                        LeasePaymentState.SKIPPED -> 16.dp
                        LeasePaymentState.UPCOMING -> 22.dp
                        LeasePaymentState.NONE -> 10.dp
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeight)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color),
                        )
                        Text(
                            point.month.monthValue.toString(),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaseDepositCard(lease: Lease, hidden: Boolean, onEvent: (BudgetEvent) -> Unit) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.budget_field_deposit), style = MaterialTheme.typography.titleSmall)
            Text(money(lease.depositCents, hidden), style = MaterialTheme.typography.titleMedium)
            lease.depositDueOn?.let {
                Text(stringResource(R.string.budget_lease_deposit_due_label, shortDate(it)), style = MaterialTheme.typography.bodySmall)
            }
            ChoiceChips(
                options = LeaseDepositStatus.entries.map { it.name },
                selected = lease.effectiveDepositStatus.name,
                label = { stringResource(LeaseDepositStatus.valueOf(it).label()) },
                onSelected = { name ->
                    onEvent(BudgetEvent.LeaseDepositStatusChanged(lease.id, LeaseDepositStatus.valueOf(name)))
                },
            )
        }
    }
}

@Composable
private fun LeaseIstatCard(
    lease: Lease,
    summary: LeaseSummary,
    hidden: Boolean,
    onEvent: (BudgetEvent) -> Unit,
) {
    var istatInput by remember(lease.id) { mutableStateOf("") }
    val indexBps = WalletForm.rate(istatInput.trim()) ?: 0
    val simulated = LeaseInsights.simulateIstat(lease.rentCents, indexBps)
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null)
                Text(stringResource(R.string.budget_lease_istat_title), style = MaterialTheme.typography.titleSmall)
            }
            summary.nextIncreaseOn?.let { on ->
                summary.rentAfterIncreaseCents?.let { cents ->
                    Text(stringResource(R.string.budget_lease_increase, shortDate(on), money(cents, hidden)), style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedTextField(
                value = istatInput,
                onValueChange = { istatInput = it.take(8) },
                label = { Text(stringResource(R.string.budget_lease_istat_index)) },
                suffix = { Text("%") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (indexBps > 0 && simulated > lease.rentCents) {
                Text(
                    stringResource(R.string.budget_lease_istat_preview, money(simulated, hidden)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                ExpressiveFilledTonalButton(
                    onClick = {
                        onEvent(BudgetEvent.LeaseIstatApplied(lease.id, simulated))
                        istatInput = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.budget_lease_istat_apply))
                }
            }
        }
    }
}

@Composable
private fun LeaseUtilitiesCard(summary: LeaseSummary, hidden: Boolean) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.budget_lease_utilities_title), style = MaterialTheme.typography.titleSmall)
            summary.utilities.forEach { utility ->
                OverviewRow(utility.description, money(utility.monthlyCents, hidden))
            }
            OverviewRow(
                stringResource(R.string.budget_lease_total_housing),
                money(summary.totalHousingMonthlyCents, hidden),
            )
        }
    }
}

private fun LeasePaymentState.label(): Int = when (this) {
    LeasePaymentState.PAID -> R.string.budget_lease_state_paid
    LeasePaymentState.PARTIAL -> R.string.budget_lease_state_partial
    LeasePaymentState.SKIPPED -> R.string.budget_lease_state_skipped
    LeasePaymentState.LATE -> R.string.budget_lease_state_late
    LeasePaymentState.UPCOMING -> R.string.budget_lease_state_upcoming
    LeasePaymentState.NONE -> R.string.budget_lease_state_none
}
