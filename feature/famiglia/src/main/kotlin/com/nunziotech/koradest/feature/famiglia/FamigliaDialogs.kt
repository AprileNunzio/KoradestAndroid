package com.nunziotech.koradest.feature.famiglia

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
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
import com.nunziotech.koradest.core.designsystem.component.ConnectedChoice
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.module.family.AccountType
import com.nunziotech.koradest.module.family.CategoryBudget
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyCategory
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyMember
import com.nunziotech.koradest.module.family.FamilyTransaction
import com.nunziotech.koradest.module.family.FamilyValidator
import com.nunziotech.koradest.module.family.MoneyFlow
import com.nunziotech.koradest.module.family.PaymentLogic
import com.nunziotech.koradest.module.family.PaymentSplit
import com.nunziotech.koradest.module.family.PaymentStatus
import com.nunziotech.koradest.module.family.SavingsGoal
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

private val MoneyKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
internal fun TransactionDialog(
    ledger: FamilyLedger,
    month: YearMonth,
    initial: FamilyTransaction?,
    onDismiss: () -> Unit,
    onConfirm: (FamilyTransaction) -> Unit,
) {
    var category by remember { mutableStateOf(initial?.category ?: FamilyCategory.GROCERIES) }
    var account by remember { mutableStateOf(ledger.accounts.firstOrNull { it.id == initial?.accountId } ?: ledger.accounts.firstOrNull().takeIf { initial == null }) }
    var amount by remember { mutableStateOf(initial?.let { formatCents(it.amountCents) }.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var goal by remember { mutableStateOf(ledger.goals.firstOrNull { it.id == initial?.goalId }) }
    var member by remember { mutableStateOf(ledger.members.firstOrNull { it.id == initial?.memberId }) }
    var paid by remember { mutableStateOf(true) }
    var date by remember { mutableStateOf<LocalDate?>(initial?.date ?: month.atDay(1).coerceAtMost(LocalDate.now())) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(if (initial == null) R.string.famiglia_add_transaction else R.string.famiglia_edit_transaction),
        confirmLabel = stringResource(if (initial == null) R.string.famiglia_confirm else R.string.famiglia_save),
        onDismiss = onDismiss,
        onConfirm = {
            val cents = parseCents(amount)
            val day = date
            val candidate = if (cents != null && day != null) {
                buildTransaction(initial, category, account, member?.id, goal?.id.takeIf { category == FamilyCategory.SAVINGS_TRANSFER }, cents, description.trim(), notes.trim(), day, paid)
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
        KoradestTextField(description, { description = it.take(200) }, stringResource(R.string.famiglia_description), errorMessage = error.takeIf { description.isBlank() })
        KoradestTextField(amount, { amount = moneyInput(it) }, stringResource(R.string.famiglia_amount), errorMessage = error.takeIf { parseCents(amount) == null }, keyboardOptions = MoneyKeyboard)
        DateField(
            date,
            { date = it },
            stringResource(R.string.famiglia_date_due),
            errorMessage = error.takeIf { date == null },
            supportingText = stringResource(R.string.famiglia_date_due_hint),
        )
        HelpedLabel(R.string.famiglia_account_optional, R.string.famiglia_account_optional_help_body, R.string.famiglia_account_optional_help_why)
        ChoiceField(
            value = account,
            options = listOf<FamilyAccount?>(null) + ledger.accounts,
            optionLabel = { it?.name ?: stringResource(R.string.famiglia_account_undefined) },
            onSelect = { account = it },
            label = stringResource(R.string.famiglia_account),
        )
        if (initial == null) {
            HelpedLabel(R.string.famiglia_new_status, R.string.famiglia_new_status_help_body, R.string.famiglia_new_status_help_why)
            ConnectedChoice(
                options = listOf(true, false),
                selected = paid,
                label = { stringResource(if (it) R.string.famiglia_already_paid else R.string.famiglia_pay_to_pay) },
                onSelected = { paid = it },
            )
            if (paid && account == null) {
                Text(stringResource(R.string.famiglia_paid_needs_account), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (category == FamilyCategory.SAVINGS_TRANSFER && ledger.goals.isNotEmpty()) {
            HelpedLabel(R.string.famiglia_goal_link, R.string.famiglia_goal_link_help_body, R.string.famiglia_goal_link_help_why)
            ChoiceField(
                value = goal,
                options = listOf<SavingsGoal?>(null) + ledger.goals,
                optionLabel = { it?.name ?: stringResource(R.string.famiglia_goal_none) },
                onSelect = { goal = it },
                label = stringResource(R.string.famiglia_goal_link),
            )
        }
        if (ledger.members.isNotEmpty()) {
            ChoiceField(
                value = member,
                options = listOf<FamilyMember?>(null) + ledger.members,
                optionLabel = { it?.name ?: stringResource(R.string.famiglia_member_none) },
                onSelect = { member = it },
                label = stringResource(R.string.famiglia_member),
            )
        }
        KoradestTextField(notes, { notes = it.take(500) }, stringResource(R.string.famiglia_notes), singleLine = false)
    }
}

private fun buildTransaction(
    initial: FamilyTransaction?,
    category: FamilyCategory,
    account: FamilyAccount?,
    memberId: String?,
    goalId: String?,
    cents: Long,
    description: String,
    notes: String,
    date: LocalDate,
    paid: Boolean,
): FamilyTransaction {
    if (initial != null) {
        return PaymentLogic.normalized(
            initial.copy(
                category = category,
                accountId = account?.id,
                memberId = memberId,
                goalId = goalId,
                estimated = initial.estimated && cents == initial.amountCents,
                amountCents = cents,
                description = description,
                notes = notes,
                date = date,
                reservedCents = initial.reservedCents.coerceAtMost(cents),
            ),
        )
    }
    val id = UUID.randomUUID().toString()
    val splits = if (paid && account != null) {
        listOf(PaymentSplit(UUID.randomUUID().toString(), PaymentLogic.methodFor(account.type), cents, account.id, date))
    } else {
        emptyList()
    }
    return FamilyTransaction(
        id = id,
        date = date,
        accountId = account?.id,
        memberId = memberId,
        goalId = goalId,
        category = category,
        amountCents = cents,
        description = description,
        status = if (paid && account != null) PaymentStatus.PAID else PaymentStatus.TO_PAY,
        splits = splits,
        notes = notes,
    )
}

internal fun accountTypeLabel(type: AccountType): Int = when (type) {
    AccountType.CHECKING -> R.string.famiglia_acc_checking
    AccountType.SAVINGS -> R.string.famiglia_acc_savings
    AccountType.CASH -> R.string.famiglia_acc_cash
    AccountType.CREDIT_CARD -> R.string.famiglia_acc_credit_card
    AccountType.PREPAID -> R.string.famiglia_acc_prepaid
}
