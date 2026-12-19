package com.nunziotech.koradest.feature.famiglia

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.family.CategoryBudget
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyMember
import com.nunziotech.koradest.module.family.SavingsGoal
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private sealed interface Sheet {
    data object NewTransfer : Sheet
    data class Account(val value: FamilyAccount?) : Sheet
    data class Budget(val value: CategoryBudget?) : Sheet
    data class Goal(val value: SavingsGoal?) : Sheet
    data class Member(val value: FamilyMember?) : Sheet
}

@Composable
internal fun ManageSection(state: FamigliaUiState, month: YearMonth, onEvent: (FamigliaEvent) -> Unit) {
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    val ledger = state.ledger
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    HelpHeader(stringResource(R.string.famiglia_transfers), help(R.string.famiglia_transfers, R.string.famiglia_transfers_help_body, R.string.famiglia_transfers_help_why))
    ledger.transfers.filter { YearMonth.from(it.date) == month }.sortedByDescending { it.date }.forEach { transfer ->
        val from = ledger.accounts.firstOrNull { it.id == transfer.fromAccountId }?.name.orEmpty()
        val to = ledger.accounts.firstOrNull { it.id == transfer.toAccountId }?.name.orEmpty()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.famiglia_transfer_line, from, to), style = MaterialTheme.typography.bodyLarge)
                Text(transfer.date.format(dateFormatter), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AmountText(cents = transfer.amountCents)
            }
            ExpressiveIconButton(onClick = { onEvent(FamigliaEvent.RemoveTransfer(transfer.id)) }) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.famiglia_delete_transfer))
            }
        }
    }
    ExpressiveOutlinedButton(onClick = { sheet = Sheet.NewTransfer }, enabled = ledger.accounts.size >= 2, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_add_transfer))
    }

    HelpHeader(stringResource(R.string.famiglia_manage), help(R.string.famiglia_manage, R.string.famiglia_manage_help_body, R.string.famiglia_manage_help_why))
    EditRow(R.string.famiglia_accounts, ledger.accounts.map { it.name to stringResource(accountTypeLabel(it.type)) }) { index ->
        sheet = Sheet.Account(ledger.accounts[index])
    }
    EditRow(R.string.famiglia_members, ledger.members.map { it.name to stringResource(roleLabel(it.role)) }) { index ->
        sheet = Sheet.Member(ledger.members[index])
    }
    EditRow(R.string.famiglia_budgets, ledger.budgets.map { stringResource(categoryLabel(it.category)) to MoneyFormatter.format(it.monthlyLimitCents) }) { index ->
        sheet = Sheet.Budget(ledger.budgets[index])
    }
    EditRow(R.string.famiglia_goals, ledger.goals.map { it.name to MoneyFormatter.format(it.targetCents) }) { index ->
        sheet = Sheet.Goal(ledger.goals[index])
    }

    ExpressiveOutlinedButton(onClick = { sheet = Sheet.Account(null) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.famiglia_add_account)) }
    ExpressiveOutlinedButton(onClick = { sheet = Sheet.Member(null) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.famiglia_add_member)) }
    ExpressiveOutlinedButton(onClick = { sheet = Sheet.Budget(null) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.famiglia_set_budget)) }
    ExpressiveOutlinedButton(onClick = { sheet = Sheet.Goal(null) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.famiglia_add_goal)) }

    val close = { sheet = null }
    when (val open = sheet) {
        Sheet.NewTransfer -> TransferDialog(ledger, close) { onEvent(FamigliaEvent.AddTransfer(it)); close() }
        is Sheet.Account -> AccountDialog(open.value, close, { onEvent(FamigliaEvent.AddAccount(it)); close() }, open.value?.let { v -> { onEvent(FamigliaEvent.RemoveAccount(v.id)) } })
        is Sheet.Budget -> BudgetDialog(open.value, close, { onEvent(FamigliaEvent.SetBudget(it)); close() }, open.value?.let { v -> { onEvent(FamigliaEvent.RemoveBudget(v.category)) } })
        is Sheet.Goal -> GoalDialog(open.value, close, { onEvent(FamigliaEvent.AddGoal(it)); close() }, open.value?.let { v -> { onEvent(FamigliaEvent.RemoveGoal(v.id)) } })
        is Sheet.Member -> MemberDialog(open.value, close, { onEvent(FamigliaEvent.SaveMember(it)); close() }, open.value?.let { v -> { onEvent(FamigliaEvent.RemoveMember(v.id)) } })
        null -> Unit
    }
}

@Composable
private fun EditRow(@androidx.annotation.StringRes title: Int, items: List<Pair<String, String>>, onEdit: (Int) -> Unit) {
    if (items.isEmpty()) return
    Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    items.forEachIndexed { index, (name, detail) ->
        Row(
            Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget).clickable { onEdit(index) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun AddTransactionAction(state: FamigliaUiState, onEvent: (FamigliaEvent) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExpressiveButton(onClick = { open = true }, enabled = state.ledger.accounts.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_add_transaction))
    }
    if (open) {
        TransactionDialog(state.ledger, state.month, null, { open = false }) {
            onEvent(FamigliaEvent.AddTransaction(it))
            open = false
        }
    }
}
