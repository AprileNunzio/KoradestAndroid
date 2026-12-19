package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.PaymentPart
import com.nunziotech.koradest.feature.bilancio.R
import com.nunziotech.koradest.feature.bilancio.WalletForm
import java.math.BigDecimal

private data class PartSource(val id: String, val name: String)

private data class PartRow(val sourceId: String, val amount: String)

private fun editable(cents: Long): String = BigDecimal.valueOf(cents, 2).toPlainString().replace('.', ',')

private const val MaxParts = 6

@Composable
internal fun LeasePaymentDialog(
    lease: Lease,
    plan: FamilyPlan,
    onConfirm: (List<PaymentPart>) -> Unit,
    onSkip: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sources = remember(plan) {
        listOf(PartSource("", "")) + plan.accounts.map { PartSource(it.id, it.name) } + plan.cards.map { PartSource(it.id, it.name) }
    }
    val remaining = lease.remainingCents
    var rows by remember { mutableStateOf(listOf(PartRow(lease.accountId, editable(remaining)))) }
    val amounts = rows.map { WalletForm.cents(it.amount.trim()) }
    val valid = amounts.all { it != null && it > 0L }
    val total = amounts.sumOf { it ?: 0L }
    val ready = valid && total in 1..remaining
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lease.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(stringResource(R.string.budget_lease_pay_hint), style = MaterialTheme.typography.bodyMedium)
                if (lease.partialPaidCents > 0L) {
                    Text(
                        stringResource(R.string.budget_lease_already_paid, MoneyFormatter.format(lease.partialPaidCents)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                Text(
                    stringResource(R.string.budget_lease_to_pay, MoneyFormatter.format(remaining)),
                    style = MaterialTheme.typography.titleMedium,
                )
                rows.forEachIndexed { index, row ->
                    ChoiceField(
                        value = sources.firstOrNull { it.id == row.sourceId } ?: sources.first(),
                        options = sources,
                        optionLabel = { it.name.ifBlank { stringResource(R.string.budget_lease_source_undefined) } },
                        onSelect = { picked -> rows = rows.mapIndexed { i, r -> if (i == index) r.copy(sourceId = picked.id) else r } },
                        label = stringResource(R.string.budget_lease_part_source),
                    )
                    KoradestTextField(
                        value = row.amount,
                        onValueChange = { text ->
                            val clean = text.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12)
                            rows = rows.mapIndexed { i, r -> if (i == index) r.copy(amount = clean) else r }
                        },
                        label = stringResource(R.string.budget_lease_part_amount),
                        errorMessage = stringResource(R.string.budget_lease_part_invalid).takeIf { amounts[index]?.let { v -> v <= 0L } != false },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
                if (rows.size < MaxParts) {
                    ExpressiveOutlinedButton(
                        onClick = {
                            val left = (remaining - total).coerceAtLeast(0L)
                            rows = rows + PartRow("", if (left > 0L) editable(left) else "")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.budget_lease_add_part)) }
                }
                Text(
                    when {
                        !valid -> stringResource(R.string.budget_lease_part_invalid)
                        total > remaining -> stringResource(R.string.budget_lease_over, MoneyFormatter.format(total - remaining))
                        total < remaining -> stringResource(R.string.budget_lease_partial, MoneyFormatter.format(remaining - total))
                        else -> stringResource(R.string.budget_lease_full)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ready) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
                ExpressiveOutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.budget_lease_skip))
                }
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = { onConfirm(rows.mapIndexed { i, r -> PaymentPart(r.sourceId, amounts[i] ?: 0L) }) },
                enabled = ready,
            ) { Text(stringResource(R.string.budget_lease_register)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_lease_cancel)) } },
    )
}
