package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.countingCents
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.CardStatus
import com.nunziotech.koradest.core.domain.calc.LoanPlan
import com.nunziotech.koradest.core.domain.calc.PayoffMethod
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.CardKind
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.FormKind
import com.nunziotech.koradest.feature.bilancio.PayoffChoice
import com.nunziotech.koradest.feature.bilancio.R
import java.time.YearMonth

private const val TransfersShown = 5
private const val HeavyHousing = 40
private const val ScheduleShown = 120
private val ExtraOptions = listOf(0L, 5_000L, 10_000L, 20_000L, 50_000L)

private fun AccountKind.icon(): ImageVector = when (this) {
    AccountKind.CHECKING -> Icons.Filled.AccountBalance
    AccountKind.SAVINGS -> Icons.Filled.Savings
    AccountKind.PREPAID -> Icons.Filled.CreditCard
    AccountKind.CASH -> Icons.Filled.Wallet
}

private fun LazyListScope.title(key: String, text: Int) {
    item(key = key) { GroupTitle(stringResource(text), Modifier.semantics { heading() }) }
}

private fun LazyListScope.addButton(key: String, text: Int, onClick: () -> Unit) {
    item(key = key) { ActionButton(stringResource(text), Icons.Filled.Add, onClick) }
}

@Composable
private fun ActionButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(text)
    }
}

@Composable
private fun Amount(text: String) {
    Text(text, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = OnGradient)
}

@Composable
private fun Header(icon: ImageVector, title: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs), verticalAlignment = Alignment.CenterVertically) {
        GlassBadge(icon)
        Text(title, style = MaterialTheme.typography.titleMedium, color = OnGradient)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Pills(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
    ) { content() }
}

@Composable
private fun Hero(
    colors: List<Color>,
    icon: ImageVector,
    title: String,
    cents: Long,
    pills: List<String>,
    hidden: Boolean,
) {
    GradientCard(colors = colors, modifier = Modifier.appear(0), watermark = icon) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Header(icon, title)
            val shown = countingCents(cents)
            Amount(if (hidden) HiddenAmount else MoneyFormatter.format(shown))
            Pills { pills.forEach { GlassPill(it) } }
        }
    }
}

internal fun LazyListScope.accountsPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val wallet = state.wallet ?: return
    val hidden = state.amountsHidden
    item(key = "wallet-hero") {
        Hero(
            colors = Gradients.Ocean,
            icon = Icons.Filled.AccountBalance,
            title = stringResource(R.string.budget_liquidity),
            cents = wallet.liquidCents,
            pills = if (wallet.cardDebtCents > 0L) {
                listOf(
                    stringResource(R.string.budget_card_debt, money(wallet.cardDebtCents, hidden)),
                    stringResource(
                        R.string.budget_net_after_cards,
                        money(wallet.liquidCents - wallet.cardDebtCents, hidden),
                    ),
                )
            } else {
                emptyList()
            },
            hidden = hidden,
        )
    }
    if (wallet.unassigned > 0) {
        item(key = "unassigned") {
            Explanation(pluralStringResource(R.plurals.budget_unassigned, wallet.unassigned, wallet.unassigned))
        }
    }
    title("accounts-title", R.string.budget_accounts)
    if (wallet.accounts.isEmpty()) {
        item(key = "accounts-empty") { Explanation(stringResource(R.string.budget_accounts_empty)) }
    }
    items(wallet.accounts.size, key = { "account-" + wallet.accounts[it].account.id }) { index ->
        val row = wallet.accounts[index]
        val account = row.account
        val details = listOfNotNull(
            stringResource(account.kind.label()),
            account.bank.takeIf { it.isNotBlank() },
            account.lastFour.takeIf { it.isNotBlank() }?.let { "•••• $it" },
            if (account.receivesNoipa) stringResource(R.string.budget_receives_noipa) else null,
        )
        ListRow(
            icon = account.kind.icon(),
            accent = if (row.balanceCents < 0L) Accent.TERTIARY else Accent.PRIMARY,
            title = account.name,
            subtitle = details.joinToString(" · "),
            onClick = { onEvent(BudgetEvent.EditItem(account.id)) },
            trailing = {
                Text(
                    money(row.balanceCents, hidden),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
        )
    }
    addButton("account-add", R.string.budget_new_account) { onEvent(BudgetEvent.NewItem(FormKind.ACCOUNT)) }
    if (wallet.accounts.isEmpty()) return
    if (wallet.accounts.size > 1) {
        item(key = "transfer-add") {
            ActionButton(stringResource(R.string.budget_new_transfer), Icons.Filled.SwapHoriz) {
                onEvent(BudgetEvent.NewItem(FormKind.TRANSFER))
            }
        }
    }
    title("cards-title", R.string.budget_cards)
    items(wallet.cards.size, key = { "credit-" + wallet.cards[it].card.id }) { index ->
        CreditCardView(wallet.cards[index], hidden, onEvent)
    }
    val debit = state.plan.cards.filter { it.kind == CardKind.DEBIT }
    items(debit.size, key = { "debit-" + debit[it].id }) { index ->
        val card = debit[index]
        ListRow(
            icon = Icons.Filled.CreditCard,
            accent = Accent.SECONDARY,
            title = card.name,
            subtitle = listOfNotNull(
                stringResource(R.string.budget_card_debit),
                card.lastFour.takeIf { it.isNotBlank() }?.let { "•••• $it" },
                state.plan.accounts.firstOrNull { it.id == card.accountId }?.name,
            ).joinToString(" · "),
            onClick = { onEvent(BudgetEvent.EditItem(card.id)) },
        )
    }
    addButton("card-add", R.string.budget_new_card) { onEvent(BudgetEvent.NewItem(FormKind.CARD)) }
    val transfers = state.plan.transfers.sortedByDescending { it.date }.take(TransfersShown)
    if (transfers.isNotEmpty()) {
        title("transfers-title", R.string.budget_transfers)
        items(transfers.size, key = { "transfer-" + transfers[it].id }) { index ->
            val transfer = transfers[index]
            val names = state.plan.accounts.associate { it.id to it.name }
            ListRow(
                icon = Icons.Filled.SwapHoriz,
                accent = Accent.NEUTRAL,
                title = "${names[transfer.fromAccountId].orEmpty()} → ${names[transfer.toAccountId].orEmpty()}",
                subtitle = shortDate(transfer.date),
                onClick = { onEvent(BudgetEvent.EditItem(transfer.id)) },
                trailing = {
                    Text(money(transfer.amountCents, hidden), style = MaterialTheme.typography.titleMedium)
                },
            )
        }
    }
}

@Composable
private fun CreditCardView(status: CardStatus, hidden: Boolean, onEvent: (BudgetEvent) -> Unit) {
    val card = status.card
    GradientCard(
        colors = Gradients.Violet,
        watermark = Icons.Filled.CreditCard,
        onClick = { onEvent(BudgetEvent.EditItem(card.id)) },
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Header(
                Icons.Filled.CreditCard,
                listOfNotNull(card.name, card.lastFour.takeIf { it.isNotBlank() }?.let { "•••• $it" })
                    .joinToString("  "),
            )
            Text(stringResource(R.string.budget_card_used), style = MaterialTheme.typography.bodyMedium, color = OnGradient)
            Amount(money(status.debtCents, hidden))
            val percent = status.usedPercent
            val available = status.availableCents
            if (percent != null && available != null) {
                LinearProgressIndicator(
                    progress = { (percent / 100f).coerceIn(0f, 1f) },
                    color = OnGradient,
                    trackColor = OnGradient.copy(alpha = 0.25f),
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
                )
                GlassPill(stringResource(R.string.budget_card_available, money(available, hidden), percent))
            }
            GlassPill(
                stringResource(
                    R.string.budget_card_open,
                    money(status.openPurchasesCents, hidden),
                    shortDate(status.nextClosing),
                ),
            )
            if (status.monthlyInterestCents > 0L) {
                GlassPill(
                    stringResource(R.string.budget_card_interest, money(status.monthlyInterestCents, hidden)),
                )
            }
            status.statement?.let { statement ->
                Text(
                    stringResource(
                        R.string.budget_card_statement,
                        money(statement.chargeCents, hidden),
                        shortDate(statement.chargeOn),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = OnGradient,
                )
                ActionButton(stringResource(R.string.budget_card_pay), Icons.Filled.Check) {
                    onEvent(BudgetEvent.Settle("card:${card.id}"))
                }
            }
        }
    }
}

internal fun LazyListScope.debtsPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val hidden = state.amountsHidden
    val loans = state.loans
    val monthly = loans.filter { it.loan.residualCents > 0L }.sumOf { it.loan.installmentCents }
    val housing = state.plan.leases.sumOf { it.monthlyCents } +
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
        Hero(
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
    title("lease-title", R.string.budget_rent)
    items(state.plan.leases.size, key = { "lease-" + state.plan.leases[it].id }) { index ->
        LeaseView(state.plan.leases[index], state, onEvent)
    }
    addButton("lease-add", R.string.budget_new_lease) { onEvent(BudgetEvent.NewItem(FormKind.LEASE)) }
    title("loan-title", R.string.budget_loans)
    items(loans.size, key = { "loan-" + loans[it].loan.id }) { index -> LoanView(loans[index], hidden, onEvent) }
    addButton("loan-add", R.string.budget_new_loan) { onEvent(BudgetEvent.NewItem(FormKind.LOAN)) }
    payoffSection(state, onEvent)
}

@Composable
private fun LeaseView(lease: Lease, state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val hidden = state.amountsHidden
    GradientCard(
        colors = Gradients.Ocean,
        watermark = Icons.Filled.Home,
        onClick = { onEvent(BudgetEvent.EditItem(lease.id)) },
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Header(Icons.Filled.Home, lease.name)
            Amount(money(lease.monthlyCents, hidden))
            val active = lease.endsOn?.let { !lease.nextDue.isAfter(it) } != false
            Pills {
            if (active) {
                GlassPill(
                    stringResource(
                        if (lease.nextDue.isBefore(state.today)) R.string.budget_overdue else R.string.budget_next_due,
                        shortDate(lease.nextDue),
                    ),
                )
            }
            if (lease.chargesCents > 0L) {
                GlassPill(stringResource(R.string.budget_lease_charges, money(lease.chargesCents, hidden)))
            }
            GlassPill(stringResource(R.string.budget_lease_yearly, money(lease.monthlyCents * 12, hidden)))
            lease.endsOn?.let { GlassPill(stringResource(R.string.budget_lease_ends, shortDate(it))) }
            if (lease.depositCents > 0L) {
                GlassPill(stringResource(R.string.budget_lease_deposit, money(lease.depositCents, hidden)))
            }
            }
            if (active) {
                ActionButton(stringResource(R.string.budget_mark_paid), Icons.Filled.Check) {
                    onEvent(BudgetEvent.Settle("lease:${lease.id}"))
                }
            }
        }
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
            Header(Icons.Filled.Payments, loan.name)
            Amount(money(loan.residualCents, hidden))
            LinearProgressIndicator(
                progress = { plan.paidPercent / 100f },
                color = OnGradient,
                trackColor = OnGradient.copy(alpha = 0.25f),
                drawStopIndicator = {},
                modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
            )
            Pills {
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
                ActionButton(stringResource(R.string.budget_loan_pay), Icons.Filled.Check) {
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
    title("payoff-title", R.string.budget_payoff)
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
        ActionButton(stringResource(R.string.budget_edit_loan), Icons.Filled.Add) {
            onEvent(BudgetEvent.EditItem(plan.loan.id))
        }
    }
    title("schedule-title", R.string.budget_loan_schedule)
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
