package com.nunziotech.koradest.feature.bilancio.ui

import androidx.activity.compose.BackHandler
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.CardKind
import com.nunziotech.koradest.core.model.LeaseContractType
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.Field
import com.nunziotech.koradest.feature.bilancio.FieldType
import com.nunziotech.koradest.feature.bilancio.FormKind
import com.nunziotech.koradest.feature.bilancio.R
import com.nunziotech.koradest.feature.bilancio.WalletForm

private const val TextLength = 60
private val ButtonHeight = 56.dp

@Composable
internal fun WalletFormScreen(
    form: WalletForm,
    accounts: List<Account>,
    snackbar: SnackbarHostState,
    onEvent: (BudgetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onEvent(BudgetEvent.FormDismissed) }
    val invalid = form.invalid
    ScreenScaffold(
        title = stringResource(form.kind.title(form.isNew)),
        modifier = modifier,
        onBack = { onEvent(BudgetEvent.FormDismissed) },
        snackbarHostState = snackbar,
        actions = {
            if (!form.isNew) {
                ExpressiveIconButton(onClick = { onEvent(BudgetEvent.DeleteRequested) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            form.kind.hint()?.let { Explanation(stringResource(it)) }
            form.fields.forEach { field ->
                FieldInput(form, field, accounts, field in invalid && form[field].isNotBlank()) {
                    onEvent(BudgetEvent.FormChanged(form.with(field, it)))
                }
            }
            if (invalid.isNotEmpty()) Explanation(stringResource(R.string.budget_form_missing))
            ExpressiveButton(
                onClick = { onEvent(BudgetEvent.FormSaved) },
                enabled = invalid.isEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = ButtonHeight),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.budget_save))
            }
        }
    }
}

@Composable
private fun FieldInput(
    form: WalletForm,
    field: Field,
    accounts: List<Account>,
    wrong: Boolean,
    change: (String) -> Unit,
) {
    val label = stringResource(field.label(form.kind))
    val value = form[field]
    when (field.type) {
        FieldType.TEXT, FieldType.MONEY, FieldType.RATE, FieldType.DAY, FieldType.INTERVAL, FieldType.DIGITS -> OutlinedTextField(
            value = value,
            onValueChange = { change(it.take(TextLength)) },
            label = { Text(label) },
            isError = wrong,
            singleLine = true,
            suffix = {
                if (field.type == FieldType.MONEY) Text("€")
                if (field.type == FieldType.RATE) Text("%")
            },
            keyboardOptions = KeyboardOptions(
                capitalization = if (field.type == FieldType.TEXT) {
                    KeyboardCapitalization.Sentences
                } else {
                    KeyboardCapitalization.None
                },
                keyboardType = when (field.type) {
                    FieldType.MONEY, FieldType.RATE -> KeyboardType.Decimal
                    FieldType.DAY, FieldType.INTERVAL, FieldType.DIGITS -> KeyboardType.Number
                    else -> KeyboardType.Text
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        FieldType.DATE, FieldType.OPTIONAL_DATE -> Column {
            DateField(
                value = WalletForm.date(value),
                onValueChange = { change(it.toString()) },
                label = label,
                modifier = Modifier.fillMaxWidth(),
            )
            if (field.type == FieldType.OPTIONAL_DATE && value.isNotEmpty()) {
                ExpressiveTextButton(onClick = { change("") }) { Text(stringResource(R.string.budget_clear_date)) }
            }
        }
        FieldType.ACCOUNT -> Choices(label) {
            if (accounts.isEmpty() && !(field == Field.ACCOUNT && form.kind == FormKind.LEASE)) {
                Explanation(stringResource(R.string.budget_need_account))
            } else {
                val optional = field == Field.ACCOUNT && form.kind != FormKind.CARD
                ChoiceChips(
                    options = (if (optional) listOf("") else emptyList()) + accounts.map { it.id },
                    selected = value,
                    label = { id ->
                        accounts.firstOrNull { it.id == id }?.name ?: stringResource(R.string.budget_no_account)
                    },
                    onSelected = change,
                )
            }
        }
        FieldType.ACCOUNT_KIND -> Choices(label) {
            ChoiceChips(AccountKind.entries.map { it.name }, value, { stringResource(AccountKind.valueOf(it).label()) }, change)
        }
        FieldType.CARD_KIND -> Choices(label) {
            ChoiceChips(CardKind.entries.map { it.name }, value, { stringResource(CardKind.valueOf(it).label()) }, change)
        }
        FieldType.LOAN_KIND -> Choices(label) {
            ChoiceChips(LoanKind.entries.map { it.name }, value, { stringResource(LoanKind.valueOf(it).label()) }, change)
        }
        FieldType.CONTRACT_KIND -> Choices(label) {
            ChoiceChips(LeaseContractType.entries.map { it.name }, value, { stringResource(LeaseContractType.valueOf(it).label()) }, change)
        }
        FieldType.TOGGLE -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimensions.MinTouchTarget)
                .toggleable(value = value.toBoolean(), role = Role.Switch) { change(it.toString()) },
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            ExpressiveSwitch(checked = value.toBoolean(), onCheckedChange = null)
        }
    }
}

@Composable
private fun Choices(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

private fun FormKind.title(isNew: Boolean): Int = when (this) {
    FormKind.ACCOUNT -> if (isNew) R.string.budget_new_account else R.string.budget_edit_account
    FormKind.CARD -> if (isNew) R.string.budget_new_card else R.string.budget_edit_card
    FormKind.TRANSFER -> if (isNew) R.string.budget_new_transfer else R.string.budget_edit_transfer
    FormKind.LOAN -> if (isNew) R.string.budget_new_loan else R.string.budget_edit_loan
    FormKind.LEASE -> if (isNew) R.string.budget_new_lease else R.string.budget_edit_lease
}

private fun FormKind.hint(): Int? = when (this) {
    FormKind.ACCOUNT -> R.string.budget_hint_account
    FormKind.CARD -> R.string.budget_hint_card
    FormKind.TRANSFER -> null
    FormKind.LOAN -> R.string.budget_hint_loan
    FormKind.LEASE -> R.string.budget_hint_lease
}

internal fun AccountKind.label(): Int = when (this) {
    AccountKind.CHECKING -> R.string.budget_account_checking
    AccountKind.SAVINGS -> R.string.budget_account_savings
    AccountKind.PREPAID -> R.string.budget_account_prepaid
    AccountKind.CASH -> R.string.budget_account_cash
}

internal fun CardKind.label(): Int =
    if (this == CardKind.CREDIT) R.string.budget_card_credit else R.string.budget_card_debit

internal fun LoanKind.label(): Int = when (this) {
    LoanKind.MORTGAGE -> R.string.budget_loan_mortgage
    LoanKind.PERSONAL -> R.string.budget_loan_personal
    LoanKind.CAR -> R.string.budget_loan_car
    LoanKind.SALARY_BACKED -> R.string.budget_loan_salary
    LoanKind.OTHER -> R.string.budget_loan_other
}

private fun Field.label(kind: FormKind): Int = when (this) {
    Field.NAME -> R.string.budget_field_name
    Field.ACCOUNT_TYPE, Field.CARD_TYPE, Field.LOAN_TYPE -> R.string.budget_field_type
    Field.BANK -> R.string.budget_field_bank
    Field.LENDER -> R.string.budget_field_lender
    Field.LANDLORD -> R.string.budget_field_landlord
    Field.LAST_FOUR -> R.string.budget_field_last_four
    Field.OPENING -> R.string.budget_field_opening
    Field.OPENING_DATE -> R.string.budget_field_opening_date
    Field.RECEIVES_NOIPA -> R.string.budget_field_noipa
    Field.INCLUDE_IN_BUDGET -> if (kind == FormKind.CARD) {
        R.string.budget_field_include_card
    } else {
        R.string.budget_field_include_account
    }
    Field.ACCOUNT -> if (kind == FormKind.CARD) R.string.budget_field_linked else R.string.budget_field_paid_from
    Field.FROM -> R.string.budget_field_from
    Field.TO -> R.string.budget_field_to
    Field.AMOUNT -> R.string.budget_field_amount
    Field.DATE -> R.string.budget_date
    Field.LIMIT -> R.string.budget_field_limit
    Field.CLOSING_DAY -> R.string.budget_field_closing
    Field.CHARGE_DAY -> R.string.budget_field_charge
    Field.INSTALLMENT -> if (kind == FormKind.CARD) R.string.budget_field_card_installment else R.string.budget_field_installment
    Field.RATE -> R.string.budget_field_rate
    Field.OPENING_DEBT -> R.string.budget_field_opening_debt
    Field.ORIGINAL -> R.string.budget_field_original
    Field.RESIDUAL -> R.string.budget_field_residual
    Field.NEXT_DUE -> R.string.budget_field_next_due
    Field.RENT -> R.string.budget_field_rent
    Field.CHARGES -> R.string.budget_field_charges
    Field.DEPOSIT -> R.string.budget_field_deposit
    Field.ENDS_ON -> R.string.budget_field_ends
    Field.EVERY_MONTHS -> R.string.budget_field_every_months
    Field.START_ON -> R.string.budget_field_starts
    Field.CONTRACT_TYPE -> R.string.budget_field_contract_type
    Field.NOTICE_MONTHS -> R.string.budget_field_notice_months
    Field.ANNUAL_INCREASE -> R.string.budget_field_annual_increase
    Field.DEPOSIT_RETURNED -> R.string.budget_field_deposit_returned
}

internal fun LeaseContractType.label(): Int = when (this) {
    LeaseContractType.OTHER -> R.string.budget_contract_other
    LeaseContractType.FOUR_PLUS_FOUR -> R.string.budget_contract_4_4
    LeaseContractType.THREE_PLUS_TWO -> R.string.budget_contract_3_2
    LeaseContractType.TRANSITORY -> R.string.budget_contract_transitory
    LeaseContractType.STUDENT -> R.string.budget_contract_student
}
