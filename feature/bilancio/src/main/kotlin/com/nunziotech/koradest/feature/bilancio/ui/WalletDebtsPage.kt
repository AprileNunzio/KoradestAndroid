package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.LoanPlan
import com.nunziotech.koradest.core.domain.calc.PayoffMethod
import com.nunziotech.koradest.core.domain.calc.LeaseInsights
import com.nunziotech.koradest.core.domain.calc.LeaseStatus
import com.nunziotech.koradest.core.domain.calc.LeaseSummary
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.LeaseContractType
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.FormKind
import com.nunziotech.koradest.feature.bilancio.PayoffChoice
import com.nunziotech.koradest.feature.bilancio.R
import java.time.YearMonth

private const val HeavyHousing = 40
private const val ScheduleShown = 120
private val ExtraOptions = listOf(0L, 5_000L, 10_000L, 20_000L, 50_000L)

internal fun LazyListScope.debtsPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val hidden = state.amountsHidden
    val loans = state.loans
    val monthly = loans.filter { it.loan.residualCents > 0L }.sumOf { it.loan.installmentCents }
    val housing = state.plan.leases
        .filter { lease -> lease.endsOn == null || !lease.nextDue.isAfter(lease.endsOn) }
        .sumOf { it.monthlyCents } +
        loans.filter { it.loan.kind == LoanKind.MORTGAGE && it.loan.residualCents > 0L }
            .sumOf { it.loan.installmentCents }
    val picture = state.picture
    val income = picture?.let { it.receivedCents + it.expectedCents } ?: 0L
    item(key = "debt-hero") {
        val pills = ArrayList<String>()
        if (monthly > 0L) pills += stringResource(R.string.budget_monthly_installments, money(monthly, hidden))
        if (housing > 0L && income > 0L) {
            pills += stringResource(R.string.budget_housing_weight, (housing * 100 / income).toInt())
        }
        WalletHero(
            colors = Gradients.Slate,
            icon = Icons.Filled.Payments,
            title = stringResource(R.string.budget_residual_debt),
            cents = loans.sumOf { it.loan.residualCents },
            pills = pills,
            hidden = hidden,
        )
    }
    if (income > 0L && housing * 100 / income > HeavyHousing) {
        item(key = "housing-warning") { Explanation(stringResource(R.string.budget_housing_heavy)) }
    }
    walletSectionTitle("lease-title", R.string.budget_rent)
    items(state.plan.leases.size, key = { "lease-" + state.plan.leases[it].id }) { index ->
        LeaseView(state.plan.leases[index], state, onEvent)
    }
    walletAddButton("lease-add", R.string.budget_new_lease) { onEvent(BudgetEvent.NewItem(FormKind.LEASE)) }
    walletSectionTitle("loan-title", R.string.budget_loans)
    items(loans.size, key = { "loan-" + loans[it].loan.id }) { index -> LoanView(loans[index], hidden, onEvent) }
    walletAddButton("loan-add", R.string.budget_new_loan) { onEvent(BudgetEvent.NewItem(FormKind.LOAN)) }
    payoffSection(state, onEvent)
}

@Composable
private fun LeaseView(lease: Lease, state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val hidden = state.amountsHidden
    var paying by remember { mutableStateOf(false) }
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
    GradientCard(
        colors = Gradients.Ocean,
        watermark = Icons.Filled.Home,
        onClick = { onEvent(BudgetEvent.LeaseOpened(lease.id)) },
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            WalletCardHeader(Icons.Filled.Home, lease.name)
            WalletAmount(money(lease.monthlyCents, hidden))
            val summary = remember(lease, state.ledger, state.today) {
                LeaseInsights.summarize(lease, state.ledger, state.today)
            }
            summary.progressPercent?.let { percent ->
                ExpressiveLinearProgress(
                    wavy = false,
                    progress = { percent / 100f },
                    color = OnGradient,
                    trackColor = OnGradient.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
                )
            }
            val active = lease.endsOn?.let { !lease.nextDue.isAfter(it) } != false
            WalletPills {
                LeaseStatusPill(summary, lease)
                if (active) {
                    GlassPill(
                        stringResource(
                            if (lease.nextDue.isBefore(state.today)) R.string.budget_overdue else R.string.budget_next_due,
                            shortDate(lease.nextDue),
                        ),
                    )
                }
                if (lease.partialPaidCents > 0L) {
                    GlassPill(stringResource(R.string.budget_lease_already_paid, money(lease.partialPaidCents, hidden)))
                }
                if (lease.everyMonths > 1) {
                    GlassPill(pluralStringResource(R.plurals.budget_lease_every, lease.everyMonths, lease.everyMonths))
                }
                if (lease.chargesCents > 0L) {
                    GlassPill(stringResource(R.string.budget_lease_charges, money(lease.chargesCents, hidden)))
                }
                GlassPill(stringResource(R.string.budget_lease_yearly, money(lease.monthlyCents * 12, hidden)))
                lease.endsOn?.let { GlassPill(stringResource(R.string.budget_lease_ends, shortDate(it))) }
                if (lease.depositCents > 0L) {
                    GlassPill(
                        stringResource(
                            if (lease.depositReturned) R.string.budget_lease_deposit_returned else R.string.budget_lease_deposit,
                            money(lease.depositCents, hidden),
                        ),
                    )
                }
                if (lease.contractType != LeaseContractType.OTHER) GlassPill(stringResource(lease.contractType.label()))
                summary.noticeDeadline?.takeIf { summary.status == LeaseStatus.ACTIVE }?.let {
                    GlassPill(stringResource(R.string.budget_lease_notice_by, shortDate(it)))
                }
                summary.nextIncreaseOn?.let { on ->
                    summary.rentAfterIncreaseCents?.let { cents ->
                        GlassPill(stringResource(R.string.budget_lease_increase, shortDate(on), money(cents, hidden)))
                    }
                }
                if (summary.paidThisYearCents > 0L) {
                    GlassPill(stringResource(R.string.budget_lease_paid_year, money(summary.paidThisYearCents, hidden)))
                }
            }
            if (active) {
                WalletActionButton(stringResource(R.string.budget_mark_paid), Icons.Filled.Check) {
                    paying = true
                }
            }
        }
    }
}

@Composable
private fun LeaseStatusPill(summary: LeaseSummary, lease: Lease) {
    when (summary.status) {
        LeaseStatus.NOT_STARTED -> lease.startsOn?.let { GlassPill(stringResource(R.string.budget_lease_not_started, shortDate(it))) }
        LeaseStatus.ENDING_SOON -> summary.daysToEnd?.let {
            GlassPill(pluralStringResource(R.plurals.budget_lease_ending_in, it.toInt(), it.toInt()))
        }
        LeaseStatus.NOTICE_WINDOW -> summary.noticeDeadline?.let { GlassPill(stringResource(R.string.budget_lease_notice_passed, shortDate(it))) }
        LeaseStatus.ENDED -> GlassPill(stringResource(R.string.budget_lease_ended))
        LeaseStatus.ACTIVE -> Unit
    }
}

@Composable
private fun LoanView(plan: LoanPlan, hidden: Boolean, onEvent: (BudgetEvent) -> Unit) {
    val loan = plan.loan
    GradientCard(
        colors = if (loan.kind == LoanKind.MORTGAGE) Gradients.Emerald else Gradients.Berry,
        watermark = Icons.Filled.Payments,
        onClick = { onEvent(BudgetEvent.LoanOpened(loan.id)) },
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            WalletCardHeader(Icons.Filled.Payments, loan.name)
            WalletAmount(money(loan.residualCents, hidden))
            ExpressiveLinearProgress(
                wavy = false,
                progress = { plan.paidPercent / 100f },
                color = OnGradient,
                trackColor = OnGradient.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
            )
            WalletPills {
                GlassPill(stringResource(R.string.budget_loan_paid, plan.paidPercent))
                GlassPill(
                    stringResource(
                        R.string.budget_loan_installment,
                        money(loan.installmentCents, hidden),
                        shortDate(loan.nextDue),
                    ),
                )
                plan.endsOn?.let { GlassPill(stringResource(R.string.budget_loan_ends, monthTitle(YearMonth.from(it)))) }
                if (loan.withheldFromPay) GlassPill(stringResource(R.string.budget_loan_withheld))
            }
            if (plan.neverEnds) {
                Text(
                    stringResource(R.string.budget_loan_never),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient,
                )
            }
            if (plan.installments.isNotEmpty()) {
                WalletActionButton(stringResource(R.string.budget_loan_pay), Icons.Filled.Check) {
                    onEvent(BudgetEvent.Settle("loan:${loan.id}"))
                }
            }
        }
    }
}

private fun LazyListScope.payoffSection(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val hidden = state.amountsHidden
    val strategy = state.payoff
    val choice = state.payoffChoice
    val hasDebts = state.loans.any { it.loan.residualCents > 0L } || state.wallet?.cards.orEmpty()
        .any { it.card.paysInInstallments && it.debtCents > 0L }
    if (!hasDebts) return
    walletSectionTitle("payoff-title", R.string.budget_payoff)
    item(key = "payoff-choice") { PayoffControls(choice, onEvent) }
    if (strategy == null) {
        item(key = "payoff-empty") { Explanation(stringResource(R.string.budget_payoff_only_mortgage)) }
        return
    }
    item(key = "payoff-result") {
        SurfaceCard {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                val outcome = strategy.with
                LabelValue(
                    stringResource(R.string.budget_payoff_free),
                    if (outcome.complete) {
                        monthTitle(YearMonth.from(state.today).plusMonths(outcome.months.toLong()))
                    } else {
                        stringResource(R.string.budget_payoff_never)
                    },
                )
                LabelValue(stringResource(R.string.budget_payoff_interest), money(outcome.interestCents, hidden))
                strategy.savedMonths?.let {
                    LabelValue(
                        stringResource(R.string.budget_payoff_saved_time),
                        pluralStringResource(R.plurals.budget_months, it, it),
                    )
                }
                strategy.savedInterestCents?.let {
                    LabelValue(stringResource(R.string.budget_payoff_saved_money), money(it, hidden))
                }
            }
        }
    }
    items(strategy.order.size, key = { "payoff-" + strategy.order[it].debt.id }) { index ->
        val step = strategy.order[index]
        ListRow(
            icon = Icons.Filled.Payments,
            accent = if (index == 0) Accent.PRIMARY else Accent.NEUTRAL,
            title = "${index + 1}. ${step.debt.name}",
            subtitle = step.month?.let {
                stringResource(
                    R.string.budget_payoff_done_in,
                    monthTitle(YearMonth.from(state.today).plusMonths(it.toLong())),
                )
            } ?: stringResource(R.string.budget_payoff_never),
            trailing = {
                Text(money(step.debt.balanceCents, hidden), style = MaterialTheme.typography.titleMedium)
            },
        )
    }
}

@Composable
private fun PayoffControls(choice: PayoffChoice, onEvent: (BudgetEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        Explanation(stringResource(R.string.budget_payoff_hint))
        ChoiceChips(
            options = ExtraOptions,
            selected = choice.extraCents,
            label = { "+" + MoneyFormatter.format(it) },
            onSelected = { onEvent(BudgetEvent.PayoffChanged(choice.copy(extraCents = it))) },
        )
        ChoiceChips(
            options = PayoffMethod.entries,
            selected = choice.method,
            label = {
                stringResource(
                    if (it == PayoffMethod.AVALANCHE) R.string.budget_avalanche else R.string.budget_snowball,
                )
            },
            onSelected = { onEvent(BudgetEvent.PayoffChanged(choice.copy(method = it))) },
        )
        ChoiceChips(
            options = listOf(false, true),
            selected = choice.includeMortgage,
            label = {
                stringResource(if (it) R.string.budget_with_mortgage else R.string.budget_without_mortgage)
            },
            onSelected = { onEvent(BudgetEvent.PayoffChanged(choice.copy(includeMortgage = it))) },
        )
    }
}

internal fun LazyListScope.loanDetail(plan: LoanPlan, hidden: Boolean, onEvent: (BudgetEvent) -> Unit) {
    item(key = "loan-card") { LoanView(plan, hidden, onEvent) }
    item(key = "loan-summary") {
        SurfaceCard {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                LabelValue(stringResource(R.string.budget_field_type), stringResource(plan.loan.kind.label()))
                LabelValue(stringResource(R.string.budget_field_original), money(plan.loan.originalCents, hidden))
                LabelValue(stringResource(R.string.budget_loan_remaining), plan.installments.size.toString())
                LabelValue(
                    stringResource(R.string.budget_loan_future_interest),
                    money(plan.futureInterestCents, hidden),
                )
            }
        }
    }
    item(key = "loan-edit") {
        WalletActionButton(stringResource(R.string.budget_edit_loan), Icons.Filled.Add) {
            onEvent(BudgetEvent.EditItem(plan.loan.id))
        }
    }
    walletSectionTitle("schedule-title", R.string.budget_loan_schedule)
    val rows = plan.installments.take(ScheduleShown)
    items(rows.size, key = { "row-$it" }) { index ->
        val row = rows[index]
        ListRow(
            icon = Icons.Filled.Payments,
            accent = Accent.NEUTRAL,
            title = "${row.number}. ${shortDate(row.date)}",
            subtitle = stringResource(
                R.string.budget_loan_row,
                money(row.capitalCents, hidden),
                money(row.interestCents, hidden),
                money(row.residualCents, hidden),
            ),
            trailing = {
                Text(money(row.amountCents, hidden), style = MaterialTheme.typography.titleMedium)
            },
        )
    }
}
