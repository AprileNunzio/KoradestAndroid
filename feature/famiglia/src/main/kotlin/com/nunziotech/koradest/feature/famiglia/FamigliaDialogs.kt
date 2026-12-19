package com.nunziotech.koradest.feature.famiglia

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.family.AccountType
import com.nunziotech.koradest.module.family.CategoryBudget
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyCategory
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyTransaction
import com.nunziotech.koradest.module.family.FamilyValidator
import com.nunziotech.koradest.module.family.MoneyFlow
import com.nunziotech.koradest.module.family.SavingsGoal
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

private val MoneyKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
private fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) { content() }
        },
        confirmButton = { ExpressiveTextButton(onClick = onConfirm) { Text(stringResource(R.string.famiglia_confirm)) } },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.famiglia_cancel)) } },
    )
}

@Composable
internal fun TransactionDialog(
    ledger: FamilyLedger,
    month: YearMonth,
    onDismiss: () -> Unit,
    onConfirm: (FamilyTransaction) -> Unit,
) {
    var category by remember { mutableStateOf(FamilyCategory.GROCERIES) }
    var account by remember { mutableStateOf(ledger.accounts.first()) }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(month.atDay(1).coerceAtMost(LocalDate.now())) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.famiglia_add_transaction),
        onDismiss = onDismiss,
        onConfirm = {
            val cents = parseCents(amount)
            val day = date
            val candidate = if (cents != null && day != null) {
                FamilyTransaction(UUID.randomUUID().toString(), day, account.id, null, category, cents, description.trim())
            } else {
                null
            }
            if (candidate == null || FamilyValidator.transaction(candidate, ledger) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        ChoiceField(
            value = category,
            options = FamilyCategory.entries,
            optionLabel = { stringResource(categoryLabel(it)) },
            onSelect = { category = it },
            label = stringResource(R.string.famiglia_category),
        )
        ChoiceField(
            value = account,
            options = ledger.accounts,
            optionLabel = { it.name },
            onSelect = { account = it },
            label = stringResource(R.string.famiglia_account),
        )
        KoradestTextField(description, { description = it.take(200) }, stringResource(R.string.famiglia_description), errorMessage = error.takeIf { description.isBlank() })
        KoradestTextField(amount, { amount = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12) }, stringResource(R.string.famiglia_amount), errorMessage = error.takeIf { parseCents(amount) == null }, keyboardOptions = MoneyKeyboard)
        DateField(date, { date = it }, stringResource(R.string.famiglia_date), errorMessage = error.takeIf { date == null })
    }
}

@Composable
internal fun AccountDialog(onDismiss: () -> Unit, onConfirm: (FamilyAccount) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.CHECKING) }
    var balance by remember { mutableStateOf("0") }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.famiglia_add_account),
        onDismiss = onDismiss,
        onConfirm = {
            val cents = parseCents(balance)
            val candidate = cents?.let { FamilyAccount(UUID.randomUUID().toString(), name.trim(), type, it) }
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
        KoradestTextField(balance, { balance = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12) }, stringResource(R.string.famiglia_opening_balance), errorMessage = error.takeIf { parseCents(balance) == null }, keyboardOptions = MoneyKeyboard)
    }
}

@Composable
internal fun BudgetDialog(onDismiss: () -> Unit, onConfirm: (CategoryBudget) -> Unit) {
    var category by remember { mutableStateOf(FamilyCategory.GROCERIES) }
    var limit by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.famiglia_set_budget),
        onDismiss = onDismiss,
        onConfirm = {
            val cents = parseCents(limit)
            val candidate = cents?.let { CategoryBudget(category, it) }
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
        KoradestTextField(limit, { limit = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12) }, stringResource(R.string.famiglia_monthly_limit), errorMessage = error.takeIf { parseCents(limit)?.let { v -> v > 0 } != true }, keyboardOptions = MoneyKeyboard)
    }
}

@Composable
internal fun GoalDialog(onDismiss: () -> Unit, onConfirm: (SavingsGoal) -> Unit) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf("0") }
    var deadline by remember { mutableStateOf<LocalDate?>(null) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(R.string.famiglia_add_goal),
        onDismiss = onDismiss,
        onConfirm = {
            val targetCents = parseCents(target)
            val savedCents = parseCents(saved)
            val candidate = if (targetCents != null && savedCents != null) {
                SavingsGoal(UUID.randomUUID().toString(), name.trim(), targetCents, savedCents, deadline)
            } else {
                null
            }
            if (candidate == null || FamilyValidator.goal(candidate) != null) invalid = true else onConfirm(candidate)
        },
    ) {
        KoradestTextField(name, { name = it.take(60) }, stringResource(R.string.famiglia_goal_name), errorMessage = error.takeIf { name.isBlank() })
        KoradestTextField(target, { target = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12) }, stringResource(R.string.famiglia_goal_target), errorMessage = error.takeIf { parseCents(target)?.let { v -> v > 0 } != true }, keyboardOptions = MoneyKeyboard)
        KoradestTextField(saved, { saved = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12) }, stringResource(R.string.famiglia_goal_saved), errorMessage = error.takeIf { parseCents(saved) == null }, keyboardOptions = MoneyKeyboard)
        DateField(deadline, { deadline = it }, stringResource(R.string.famiglia_goal_deadline))
    }
}

private fun accountTypeLabel(type: AccountType): Int = when (type) {
    AccountType.CHECKING -> R.string.famiglia_acc_checking
    AccountType.SAVINGS -> R.string.famiglia_acc_savings
    AccountType.CASH -> R.string.famiglia_acc_cash
    AccountType.CREDIT_CARD -> R.string.famiglia_acc_credit_card
    AccountType.PREPAID -> R.string.famiglia_acc_prepaid
}
