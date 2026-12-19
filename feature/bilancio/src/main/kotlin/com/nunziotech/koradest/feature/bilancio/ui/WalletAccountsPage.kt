package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.CardStatus
import com.nunziotech.koradest.core.model.CardKind
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.FormKind
import com.nunziotech.koradest.feature.bilancio.R

private const val TransfersShown = 5

internal fun LazyListScope.accountsPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val wallet = state.wallet ?: return
    val hidden = state.amountsHidden
    item(key = "wallet-hero") {
        val pills = buildList {
            add(stringResource(R.string.budget_liquidity_budget_pool, money(wallet.budgetLiquidCents, hidden)))
            if (wallet.excludedLiquidCents != 0L) {
                add(stringResource(R.string.budget_liquidity_excluded, money(wallet.excludedLiquidCents, hidden)))
            }
            if (wallet.cardDebtCents > 0L) {
                add(stringResource(R.string.budget_card_debt, money(wallet.cardDebtCents, hidden)))
                add(
                    stringResource(
                        R.string.budget_net_after_cards,
                        money(wallet.liquidCents - wallet.cardDebtCents, hidden),
                    ),
                )
            }
        }
        WalletHero(
            colors = Gradients.Ocean,
            icon = Icons.Filled.AccountBalance,
            title = stringResource(R.string.budget_liquidity),
            cents = wallet.liquidCents,
            pills = pills,
            hidden = hidden,
        )
    }
    if (wallet.unassigned > 0) {
        item(key = "unassigned") {
            Explanation(pluralStringResource(R.plurals.budget_unassigned, wallet.unassigned, wallet.unassigned))
        }
    }
    walletSectionTitle("accounts-title", R.string.budget_accounts)
    if (wallet.accounts.isEmpty()) {
        item(key = "accounts-empty") { Explanation(stringResource(R.string.budget_accounts_empty)) }
    }
    items(wallet.accounts.size, key = { "account-" + wallet.accounts[it].account.id }) { index ->
        val row = wallet.accounts[index]
        val account = row.account
        val details = listOfNotNull(
            stringResource(account.kind.label()),
            stringResource(
                if (account.countsInMonthlyBudget) R.string.budget_flag_included else R.string.budget_flag_excluded,
            ),
            account.bank.takeIf { it.isNotBlank() },
            account.lastFour.takeIf { it.isNotBlank() }?.let { "•••• $it" },
            if (account.receivesNoipa) stringResource(R.string.budget_receives_noipa) else null,
        )
        ListRow(
            icon = account.kind.icon(),
            accent = when {
                row.balanceCents < 0L -> Accent.TERTIARY
                !account.countsInMonthlyBudget -> Accent.NEUTRAL
                else -> Accent.PRIMARY
            },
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
    walletAddButton("account-add", R.string.budget_new_account) { onEvent(BudgetEvent.NewItem(FormKind.ACCOUNT)) }
    if (wallet.accounts.isEmpty()) return
    if (wallet.accounts.size > 1) {
        item(key = "transfer-add") {
            WalletActionButton(stringResource(R.string.budget_new_transfer), Icons.Filled.SwapHoriz) {
                onEvent(BudgetEvent.NewItem(FormKind.TRANSFER))
            }
        }
    }
    walletSectionTitle("cards-title", R.string.budget_cards)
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
    walletAddButton("card-add", R.string.budget_new_card) { onEvent(BudgetEvent.NewItem(FormKind.CARD)) }
    val transfers = state.plan.transfers.sortedByDescending { it.date }.take(TransfersShown)
    if (transfers.isNotEmpty()) {
        walletSectionTitle("transfers-title", R.string.budget_transfers)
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
            WalletCardHeader(
                Icons.Filled.CreditCard,
                listOfNotNull(card.name, card.lastFour.takeIf { it.isNotBlank() }?.let { "•••• $it" })
                    .joinToString("  "),
            )
            Text(stringResource(R.string.budget_card_used), style = MaterialTheme.typography.bodyMedium, color = OnGradient)
            WalletAmount(money(status.debtCents, hidden))
            val percent = status.usedPercent
            val available = status.availableCents
            if (percent != null && available != null) {
                ExpressiveLinearProgress(
                    wavy = false,
                    progress = { (percent / 100f).coerceIn(0f, 1f) },
                    color = OnGradient,
                    trackColor = OnGradient.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
                )
            }
            WalletPills {
                GlassPill(
                    stringResource(
                        if (card.countsInMonthlyBudget) R.string.budget_flag_card_included else R.string.budget_flag_card_excluded,
                    ),
                )
                if (percent != null && available != null) {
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
                WalletActionButton(stringResource(R.string.budget_card_pay), Icons.Filled.Check) {
                    onEvent(BudgetEvent.Settle("card:${card.id}"))
                }
            }
        }
    }
}
