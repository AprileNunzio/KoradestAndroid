package com.nunziotech.koradest.feature.famiglia

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.module.family.AccountTransfer
import com.nunziotech.koradest.module.family.AccountType
import com.nunziotech.koradest.module.family.CategoryBudget
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyCategory
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyMember
import com.nunziotech.koradest.module.family.FamilyValidator
import com.nunziotech.koradest.module.family.MemberRole
import com.nunziotech.koradest.module.family.MoneyFlow
import com.nunziotech.koradest.module.family.SavingsGoal
import java.time.LocalDate
import java.util.UUID

private val MoneyKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
private fun DeleteButton(onDelete: (() -> Unit)?, onDone: () -> Unit) {
    if (onDelete != null) {
        ExpressiveOutlinedButton(onClick = { onDelete(); onDone() }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.famiglia_delete_item))
        }
    }
}

@Composable
internal fun AccountDialog(initial: FamilyAccount?, onDismiss: () -> Unit, onConfirm: (FamilyAccount) -> Unit, onDelete: (() -> Unit)?) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember { mutableStateOf(initial?.type ?: AccountType.CHECKING) }
    var balance by remember { mutableStateOf(initial?.let { formatCents(it.openingBalanceCents) } ?: "0") }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(if (initial == null) R.string.famiglia_add_account else R.string.famiglia_edit_account),
        confirmLabel = stringResource(if (initial == null) R.string.famiglia_confirm else R.string.famiglia_save),
        onDismiss = onDismiss,
        onConfirm = {
            val cents = parseCents(balance)
            val candidate = cents?.let { FamilyAccount(initial?.id ?: UUID.randomUUID().toString(), name.trim(), type, it) }
            if (candidate == null || FamilyValidator.account(candidate) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        KoradestTextField(name, { name = it.take(60) }, stringResource(R.string.famiglia_account_name), errorMessage = error.takeIf { name.isBlank() }, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        ChoiceField(
            value = type,
            options = AccountType.entries,
            optionLabel = { stringResource(accountTypeLabel(it)) },
            onSelect = { type = it },
            label = stringResource(R.string.famiglia_account_type),
        )
        KoradestTextField(balance, { balance = moneyInput(it) }, stringResource(R.string.famiglia_opening_balance), errorMessage = error.takeIf { parseCents(balance) == null }, keyboardOptions = MoneyKeyboard)
        DeleteButton(onDelete, onDismiss)
    }
}

@Composable
internal fun BudgetDialog(initial: CategoryBudget?, onDismiss: () -> Unit, onConfirm: (CategoryBudget) -> Unit, onDelete: (() -> Unit)?) {
    var category by remember { mutableStateOf(initial?.category ?: FamilyCategory.GROCERIES) }
    var limit by remember { mutableStateOf(initial?.let { formatCents(it.monthlyLimitCents) }.orEmpty()) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.famiglia_set_budget),
        confirmLabel = stringResource(if (initial == null) R.string.famiglia_confirm else R.string.famiglia_save),
        onDismiss = onDismiss,
        onConfirm = {
            val candidate = parseCents(limit)?.let { CategoryBudget(category, it) }
            if (candidate == null || FamilyValidator.budget(candidate) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        ChoiceField(
            value = category,
            options = FamilyCategory.entries.filter { it.flow == MoneyFlow.EXPENSE },
            optionLabel = { stringResource(categoryLabel(it)) },
            onSelect = { category = it },
            label = stringResource(R.string.famiglia_category),
        )
        KoradestTextField(limit, { limit = moneyInput(it) }, stringResource(R.string.famiglia_monthly_limit), errorMessage = error.takeIf { parseCents(limit)?.let { v -> v > 0 } != true }, keyboardOptions = MoneyKeyboard)
        DeleteButton(onDelete, onDismiss)
    }
}

@Composable
internal fun GoalDialog(initial: SavingsGoal?, onDismiss: () -> Unit, onConfirm: (SavingsGoal) -> Unit, onDelete: (() -> Unit)?) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var target by remember { mutableStateOf(initial?.let { formatCents(it.targetCents) }.orEmpty()) }
    var saved by remember { mutableStateOf(initial?.let { formatCents(it.savedCents) } ?: "0") }
    var deadline by remember { mutableStateOf<LocalDate?>(initial?.deadline) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(if (initial == null) R.string.famiglia_add_goal else R.string.famiglia_edit_goal),
        confirmLabel = stringResource(if (initial == null) R.string.famiglia_confirm else R.string.famiglia_save),
        onDismiss = onDismiss,
        onConfirm = {
            val targetCents = parseCents(target)
            val savedCents = parseCents(saved)
            val candidate = if (targetCents != null && savedCents != null) {
                SavingsGoal(initial?.id ?: UUID.randomUUID().toString(), name.trim(), targetCents, savedCents, deadline)
            } else {
                null
            }
            if (candidate == null || FamilyValidator.goal(candidate) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        KoradestTextField(name, { name = it.take(60) }, stringResource(R.string.famiglia_goal_name), errorMessage = error.takeIf { name.isBlank() })
        KoradestTextField(target, { target = moneyInput(it) }, stringResource(R.string.famiglia_goal_target), errorMessage = error.takeIf { parseCents(target)?.let { v -> v > 0 } != true }, keyboardOptions = MoneyKeyboard)
        KoradestTextField(saved, { saved = moneyInput(it) }, stringResource(R.string.famiglia_goal_saved), errorMessage = error.takeIf { parseCents(saved) == null }, keyboardOptions = MoneyKeyboard)
        DateField(deadline, { deadline = it }, stringResource(R.string.famiglia_goal_deadline))
        DeleteButton(onDelete, onDismiss)
    }
}

@Composable
internal fun MemberDialog(initial: FamilyMember?, onDismiss: () -> Unit, onConfirm: (FamilyMember) -> Unit, onDelete: (() -> Unit)?) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var role by remember { mutableStateOf(initial?.role ?: MemberRole.HOLDER) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(if (initial == null) R.string.famiglia_add_member else R.string.famiglia_edit_member),
        confirmLabel = stringResource(if (initial == null) R.string.famiglia_confirm else R.string.famiglia_save),
        onDismiss = onDismiss,
        onConfirm = {
            val candidate = FamilyMember(initial?.id ?: UUID.randomUUID().toString(), name.trim(), role)
            if (FamilyValidator.member(candidate) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        KoradestTextField(name, { name = it.take(60) }, stringResource(R.string.famiglia_member_name), errorMessage = error.takeIf { name.isBlank() }, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        ChoiceField(
            value = role,
            options = MemberRole.entries,
            optionLabel = { stringResource(roleLabel(it)) },
            onSelect = { role = it },
            label = stringResource(R.string.famiglia_member_role),
        )
        DeleteButton(onDelete, onDismiss)
    }
}

@Composable
internal fun TransferDialog(ledger: FamilyLedger, onDismiss: () -> Unit, onConfirm: (AccountTransfer) -> Unit) {
    var from by remember { mutableStateOf(ledger.accounts.firstOrNull()) }
    var to by remember { mutableStateOf(ledger.accounts.getOrNull(1)) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(LocalDate.now()) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.famiglia_add_transfer),
        onDismiss = onDismiss,
        onConfirm = {
            val cents = parseCents(amount)
            val day = date
            val source = from
            val target = to
            val candidate = if (cents != null && day != null && source != null && target != null) {
                AccountTransfer(UUID.randomUUID().toString(), day, source.id, target.id, cents, note.trim())
            } else {
                null
            }
            if (candidate == null || FamilyValidator.transfer(candidate, ledger) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        HelpedLabel(R.string.famiglia_add_transfer, R.string.famiglia_transfer_help_body, R.string.famiglia_transfer_help_why)
        ChoiceField(
            value = from,
            options = ledger.accounts,
            optionLabel = { it?.name.orEmpty() },
            onSelect = { from = it },
            label = stringResource(R.string.famiglia_transfer_from),
        )
        ChoiceField(
            value = to,
            options = ledger.accounts,
            optionLabel = { it?.name.orEmpty() },
            onSelect = { to = it },
            label = stringResource(R.string.famiglia_transfer_to),
        )
        KoradestTextField(amount, { amount = moneyInput(it) }, stringResource(R.string.famiglia_amount), errorMessage = error.takeIf { parseCents(amount)?.let { v -> v > 0 } != true || from?.id == to?.id }, keyboardOptions = MoneyKeyboard)
        DateField(date, { date = it }, stringResource(R.string.famiglia_date), errorMessage = error.takeIf { date == null })
        KoradestTextField(note, { note = it.take(200) }, stringResource(R.string.famiglia_notes))
    }
}

@androidx.annotation.StringRes
internal fun roleLabel(role: MemberRole): Int = when (role) {
    MemberRole.HOLDER -> R.string.famiglia_role_holder
    MemberRole.PARTNER -> R.string.famiglia_role_partner
    MemberRole.CHILD -> R.string.famiglia_role_child
    MemberRole.PARENT -> R.string.famiglia_role_parent
    MemberRole.OTHER -> R.string.famiglia_role_other
}
