package com.nunziotech.koradest.feature.famiglia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyTransaction
import com.nunziotech.koradest.module.family.MoneyFlow
import com.nunziotech.koradest.module.family.PaymentLogic
import com.nunziotech.koradest.module.family.PaymentMethod
import com.nunziotech.koradest.module.family.PaymentSplit
import com.nunziotech.koradest.module.family.PaymentStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

private val MoneyKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
internal fun PaymentsDialog(
    transaction: FamilyTransaction,
    ledger: FamilyLedger,
    today: LocalDate,
    onEvent: (FamigliaEvent) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val flow = transaction.category.flow
    val remaining = PaymentLogic.remainingCents(transaction)
    FormDialog(
        title = transaction.description,
        onConfirm = null,
        dismissLabel = stringResource(R.string.famiglia_close),
        onDismiss = onDismiss,
    ) {
        Text(
            stringResource(
                R.string.famiglia_paid_summary,
                MoneyFormatter.format(PaymentLogic.paidCents(transaction)),
                MoneyFormatter.format(transaction.amountCents),
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (remaining > 0L) {
            Text(
                stringResource(R.string.famiglia_remaining, MoneyFormatter.format(remaining)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (PaymentLogic.isOverdue(transaction, today)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (transaction.estimated) {
            Text(stringResource(R.string.famiglia_estimated_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
        }
        HelpedLabel(R.string.famiglia_status, R.string.famiglia_status_help_body, R.string.famiglia_status_help_why)
        ChoiceField(
            value = transaction.status,
            options = PaymentStatus.entries,
            optionLabel = { stringResource(statusLabel(it, flow)) },
            onSelect = { onEvent(FamigliaEvent.SetStatus(transaction.id, it)) },
            label = stringResource(R.string.famiglia_status),
        )
        HelpedLabel(R.string.famiglia_payments, R.string.famiglia_payments_help_body, R.string.famiglia_payments_help_why)
        PaymentList(transaction, ledger, onEvent)
        if (remaining > 0L && transaction.status != PaymentStatus.SKIPPED) {
            AddPaymentForm(transaction, ledger, remaining, today, onEvent)
        }
        if (flow == MoneyFlow.EXPENSE && remaining > 0L && transaction.status != PaymentStatus.SKIPPED) {
            ReserveForm(transaction, remaining, onEvent)
        }
        ExpressiveOutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.famiglia_edit)) }
        ExpressiveOutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.famiglia_delete))
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.famiglia_delete),
            message = stringResource(R.string.famiglia_delete_message),
            onConfirm = {
                onEvent(FamigliaEvent.RemoveTransaction(transaction.id))
                confirmDelete = false
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun PaymentList(transaction: FamilyTransaction, ledger: FamilyLedger, onEvent: (FamigliaEvent) -> Unit) {
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    if (transaction.splits.isEmpty()) {
        Text(
            stringResource(if (transaction.status == PaymentStatus.PAID) R.string.famiglia_payment_implied else R.string.famiglia_payments_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    transaction.splits.forEach { split ->
        val accountName = ledger.accounts.firstOrNull { it.id == split.accountId }?.name
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(stringResource(methodLabel(split.method)), accountName).joinToString(", "),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    (split.paidOn ?: transaction.date).format(dateFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AmountText(cents = split.amountCents)
            }
            ExpressiveIconButton(onClick = { onEvent(FamigliaEvent.RemovePayment(transaction.id, split.id)) }) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.famiglia_remove_payment))
            }
        }
    }
}

@Composable
private fun AddPaymentForm(
    transaction: FamilyTransaction,
    ledger: FamilyLedger,
    remaining: Long,
    today: LocalDate,
    onEvent: (FamigliaEvent) -> Unit,
) {
    var method by remember { mutableStateOf(PaymentMethod.CARD) }
    var account by remember { mutableStateOf(ledger.accounts.firstOrNull { it.id == transaction.accountId }) }
    var amount by remember(remaining) { mutableStateOf(formatCents(remaining)) }
    var date by remember { mutableStateOf<LocalDate?>(today) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    HelpedLabel(R.string.famiglia_add_payment, R.string.famiglia_add_payment_help_body, R.string.famiglia_add_payment_help_why)
    ChoiceField(
        value = method,
        options = PaymentMethod.entries,
        optionLabel = { stringResource(methodLabel(it)) },
        onSelect = { method = it },
        label = stringResource(R.string.famiglia_payment_method),
    )
    ChoiceField(
        value = account,
        options = listOf<FamilyAccount?>(null) + ledger.accounts,
        optionLabel = { it?.name ?: stringResource(R.string.famiglia_account_undefined) },
        onSelect = { account = it },
        label = stringResource(R.string.famiglia_account),
    )
    KoradestTextField(
        amount,
        { amount = moneyInput(it) },
        stringResource(R.string.famiglia_payment_amount),
        errorMessage = error.takeIf { parseCents(amount)?.let { v -> v in 1..remaining } != true },
        keyboardOptions = MoneyKeyboard,
    )
    DateField(date, { date = it }, stringResource(R.string.famiglia_payment_date), errorMessage = error.takeIf { date == null })
    ExpressiveButton(
        onClick = {
            val cents = parseCents(amount)
            val day = date
            if (cents == null || day == null || cents !in 1..remaining) {
                invalid = true
            } else {
                invalid = false
                onEvent(FamigliaEvent.AddPayment(transaction.id, PaymentSplit(UUID.randomUUID().toString(), method, cents, account?.id, day)))
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.famiglia_add_payment)) }
}

@Composable
private fun ReserveForm(transaction: FamilyTransaction, remaining: Long, onEvent: (FamigliaEvent) -> Unit) {
    var reserved by remember(transaction.reservedCents) { mutableStateOf(formatCents(transaction.reservedCents)) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    HelpedLabel(R.string.famiglia_reserved, R.string.famiglia_reserved_help_body, R.string.famiglia_reserved_help_why)
    KoradestTextField(
        reserved,
        { reserved = moneyInput(it) },
        stringResource(R.string.famiglia_reserved_amount),
        errorMessage = error.takeIf { parseCents(reserved)?.let { v -> v in 0..remaining } != true },
        keyboardOptions = MoneyKeyboard,
    )
    ExpressiveOutlinedButton(
        onClick = {
            val cents = parseCents(reserved)
            if (cents == null || cents !in 0..remaining) invalid = true else {
                invalid = false
                onEvent(FamigliaEvent.SetReserved(transaction.id, cents))
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.famiglia_save_reserved)) }
    ExpressiveOutlinedButton(
        onClick = { onEvent(FamigliaEvent.SetReserved(transaction.id, remaining)) },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.famiglia_reserve_all)) }
}
