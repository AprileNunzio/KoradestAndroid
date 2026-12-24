package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.feature.bilancio.R
import java.time.LocalDate

private data class DueSourceOption(val id: String, val label: String)

@Composable
internal fun MovementDueDialog(
    due: DueItem,
    plan: FamilyPlan,
    today: LocalDate,
    amountsHidden: Boolean,
    onSettleWithSource: (String, String) -> Unit,
    onSkip: (String) -> Unit,
    onSplitLease: (Lease) -> Unit,
    onOpenContractEdit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val dueId = due.plannedId ?: return
    val prefix = dueId.substringBefore(':', "")
    val rawId = dueId.substringAfter(':')
    val income = due.category.type == MovementType.INCOME
    val isLease = prefix == SettleDueUseCase.LeasePrefix
    val isLoan = prefix == SettleDueUseCase.LoanPrefix
    val isCard = prefix == SettleDueUseCase.CardPrefix
    val lease = if (isLease) plan.leases.firstOrNull { it.id == rawId } else null
    val loan = if (isLoan) plan.loans.firstOrNull { it.id == rawId } else null
    val planned = if (!isLease && !isLoan && !isCard) plan.items.firstOrNull { it.id == dueId } else null

    val initialSourceId = remember(dueId, plan) {
        when {
            lease != null -> lease.accountId
            loan != null -> loan.accountId
            isCard -> rawId
            planned != null -> planned.sourceId
            else -> ""
        }
    }
    val cardBadge = stringResource(R.string.budget_mov_due_card_badge)
    val accountBadge = stringResource(R.string.budget_mov_due_account_badge)
    val undefinedLabel = stringResource(R.string.budget_lease_source_undefined)
    val sourceOptions = remember(plan, cardBadge, accountBadge, undefinedLabel) {
        listOf(DueSourceOption("", undefinedLabel)) +
            plan.accounts.map { DueSourceOption(it.id, "${it.name} · $accountBadge") } +
            plan.cards.map { DueSourceOption(it.id, "${it.name} · $cardBadge") }
    }
    var selectedSourceId by remember(dueId, initialSourceId) { mutableStateOf(initialSourceId) }

    val overdue = due.date.isBefore(today)
    val statusText = when {
        lease != null && lease.partialPaidCents > 0L -> stringResource(R.string.budget_mov_status_partial)
        overdue -> stringResource(R.string.budget_mov_status_overdue)
        income -> stringResource(R.string.budget_mov_status_to_receive)
        else -> stringResource(R.string.budget_mov_status_to_pay)
    }
    val title = entryTitle(due.description, due.category.name, due.category.style().label)
    val skippable = !isLoan && !isCard

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(
                    text = stringResource(
                        if (income) R.string.budget_mov_due_dialog_title_income else R.string.budget_mov_due_dialog_title_expense,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (income) MovementPalette.incomeAccent() else MovementPalette.expenseAccent(),
                )
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                LabelValue(stringResource(R.string.budget_mov_due_dialog_status_label), statusText)
                LabelValue(stringResource(R.string.budget_mov_due_dialog_date_label), shortDate(due.date))
                LabelValue(
                    stringResource(R.string.budget_mov_due_dialog_amount_label),
                    signed(due.amountCents, due.category.type, amountsHidden),
                )
                if (lease != null && lease.partialPaidCents > 0L) {
                    Text(
                        text = stringResource(R.string.budget_lease_already_paid, money(lease.partialPaidCents, amountsHidden)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                if (due.settleable) {
                    when {
                        loan?.withheldFromPay == true -> {
                            Text(
                                text = stringResource(R.string.budget_mov_due_dialog_withheld),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        isCard -> {
                            Text(
                                text = stringResource(R.string.budget_mov_due_dialog_card_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        else -> {
                            ChoiceField(
                                value = sourceOptions.firstOrNull { it.id == selectedSourceId } ?: sourceOptions.first(),
                                options = sourceOptions,
                                optionLabel = { it.label },
                                onSelect = { selectedSourceId = it.id },
                                label = stringResource(R.string.budget_mov_due_dialog_source_label),
                            )
                        }
                    }
                    if (lease != null) {
                        ExpressiveOutlinedButton(
                            onClick = { onSplitLease(lease) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.budget_mov_due_dialog_split_lease))
                        }
                    }
                    if (skippable) {
                        ExpressiveOutlinedButton(
                            onClick = { onSkip(dueId) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.budget_lease_skip))
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.budget_mov_due_dialog_not_settleable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                    ExpressiveTextButton(onClick = { onOpenContractEdit(dueId) }) {
                        Text(
                            stringResource(
                                if (isLease || isLoan || isCard) {
                                    R.string.budget_mov_due_dialog_edit_contract
                                } else {
                                    R.string.budget_mov_due_dialog_edit_planned
                                },
                            ),
                        )
                    }
                }
            }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = onDismiss) {
                Text(
                    stringResource(
                        if (income) R.string.budget_mov_due_dialog_keep_pending_income
                        else R.string.budget_mov_due_dialog_keep_pending,
                    ),
                )
            }
        },
        confirmButton = {
            if (due.settleable) {
                ExpressiveTextButton(
                    onClick = { onSettleWithSource(dueId, selectedSourceId) },
                ) {
                    Text(
                        stringResource(
                            if (income) R.string.budget_mark_received else R.string.budget_mark_paid,
                        ),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
    )
}
