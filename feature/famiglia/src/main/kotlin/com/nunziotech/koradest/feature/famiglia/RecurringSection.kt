package com.nunziotech.koradest.feature.famiglia

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyCategory
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyValidator
import com.nunziotech.koradest.module.family.MoneyFlow
import com.nunziotech.koradest.module.family.RecurringRule
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

private val NumberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number)
private val MoneyKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
internal fun RecurringSection(ledger: FamilyLedger, onEvent: (FamigliaEvent) -> Unit) {
    var editing by remember { mutableStateOf<RecurringRule?>(null) }
    var creating by remember { mutableStateOf(false) }
    HelpHeader(stringResource(R.string.famiglia_recurring), help(R.string.famiglia_recurring, R.string.famiglia_recurring_help_body, R.string.famiglia_recurring_help_why))
    if (ledger.rules.isEmpty()) {
        Text(
            stringResource(R.string.famiglia_recurring_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    ledger.rules.forEach { rule ->
        val accountName = ledger.accounts.firstOrNull { it.id == rule.accountId }?.name
        Row(
            Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget).clickable { editing = rule },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Column(Modifier.weight(1f)) {
                Text(rule.description, style = MaterialTheme.typography.bodyLarge)
                Text(
                    pluralStringResource(R.plurals.famiglia_rule_every_months, rule.everyMonths, rule.everyMonths, rule.dayOfMonth),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    accountName ?: stringResource(R.string.famiglia_rule_method_later),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!rule.active) {
                    Text(stringResource(R.string.famiglia_rule_paused), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                }
            }
            AmountText(
                cents = rule.amountCents,
                type = if (rule.category.flow == MoneyFlow.INCOME) MovementType.INCOME else MovementType.EXPENSE,
            )
        }
    }
    ExpressiveOutlinedButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_add_recurring))
    }
    if (creating) {
        RuleDialog(ledger, null, { creating = false }, { onEvent(FamigliaEvent.SaveRule(it)); creating = false }, null)
    }
    editing?.let { rule ->
        RuleDialog(ledger, rule, { editing = null }, { onEvent(FamigliaEvent.SaveRule(it)); editing = null }) {
            onEvent(FamigliaEvent.RemoveRule(rule.id))
            editing = null
        }
    }
}

@Composable
private fun RuleDialog(
    ledger: FamilyLedger,
    initial: RecurringRule?,
    onDismiss: () -> Unit,
    onConfirm: (RecurringRule) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var category by remember { mutableStateOf(initial?.category ?: FamilyCategory.RENT_MORTGAGE) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var amount by remember { mutableStateOf(initial?.let { formatCents(it.amountCents) }.orEmpty()) }
    var day by remember { mutableStateOf(initial?.dayOfMonth?.toString() ?: "1") }
    var every by remember { mutableStateOf(initial?.everyMonths?.toString() ?: "1") }
    var start by remember { mutableStateOf<LocalDate?>((initial?.startMonth ?: YearMonth.now()).atDay(1)) }
    var end by remember { mutableStateOf<LocalDate?>(initial?.endMonth?.atDay(1)) }
    var account by remember { mutableStateOf(ledger.accounts.firstOrNull { it.id == initial?.accountId }) }
    var autoPay by remember { mutableStateOf(initial?.autoPay ?: false) }
    var estimated by remember { mutableStateOf(initial?.estimated ?: false) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var invalid by remember { mutableStateOf(false) }
    val error = stringResource(R.string.famiglia_error_invalid).takeIf { invalid }
    FormDialog(
        title = stringResource(if (initial == null) R.string.famiglia_add_recurring else R.string.famiglia_edit_recurring),
        confirmLabel = stringResource(if (initial == null) R.string.famiglia_confirm else R.string.famiglia_save),
        onDismiss = onDismiss,
        onConfirm = {
            val cents = parseCents(amount)
            val startDay = start
            val candidate = if (cents != null && startDay != null) {
                RecurringRule(
                    id = initial?.id ?: UUID.randomUUID().toString(),
                    description = description.trim(),
                    category = category,
                    amountCents = cents,
                    dayOfMonth = day.toIntOrNull() ?: 0,
                    accountId = account?.id,
                    memberId = initial?.memberId,
                    startMonth = YearMonth.from(startDay),
                    endMonth = end?.let { YearMonth.from(it) },
                    everyMonths = every.toIntOrNull() ?: 0,
                    active = active,
                    autoPay = autoPay && account != null && !estimated,
                    estimated = estimated,
                    notes = notes.trim(),
                )
            } else {
                null
            }
            if (candidate == null || FamilyValidator.rule(candidate, ledger) != null) invalid = true else onConfirm(candidate)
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
        KoradestTextField(amount, { amount = moneyInput(it) }, stringResource(R.string.famiglia_amount), errorMessage = error.takeIf { parseCents(amount)?.let { v -> v > 0 } != true }, keyboardOptions = MoneyKeyboard)
        HelpedLabel(R.string.famiglia_rule_day, R.string.famiglia_rule_day_help_body, R.string.famiglia_rule_day_help_why)
        KoradestTextField(day, { day = it.filter(Char::isDigit).take(2) }, stringResource(R.string.famiglia_rule_day), errorMessage = error.takeIf { day.toIntOrNull() !in 1..31 }, keyboardOptions = NumberKeyboard)
        HelpedLabel(R.string.famiglia_rule_every, R.string.famiglia_rule_every_help_body, R.string.famiglia_rule_every_help_why)
        KoradestTextField(every, { every = it.filter(Char::isDigit).take(2) }, stringResource(R.string.famiglia_rule_every), errorMessage = error.takeIf { every.toIntOrNull() !in 1..24 }, keyboardOptions = NumberKeyboard)
        DateField(start, { start = it }, stringResource(R.string.famiglia_rule_start), errorMessage = error.takeIf { start == null })
        DateField(end, { end = it }, stringResource(R.string.famiglia_rule_end), supportingText = stringResource(R.string.famiglia_rule_end_hint))
        HelpedLabel(R.string.famiglia_account_optional, R.string.famiglia_rule_account_help_body, R.string.famiglia_rule_account_help_why)
        ChoiceField(
            value = account,
            options = listOf<FamilyAccount?>(null) + ledger.accounts,
            optionLabel = { it?.name ?: stringResource(R.string.famiglia_account_undefined) },
            onSelect = { account = it; if (it == null) autoPay = false },
            label = stringResource(R.string.famiglia_account),
        )
        SwitchRow(R.string.famiglia_rule_estimated, R.string.famiglia_rule_estimated_help_body, R.string.famiglia_rule_estimated_help_why, estimated) { estimated = it }
        if (account != null && !estimated) {
            SwitchRow(R.string.famiglia_rule_autopay, R.string.famiglia_rule_autopay_help_body, R.string.famiglia_rule_autopay_help_why, autoPay) { autoPay = it }
        }
        SwitchRow(R.string.famiglia_rule_active, R.string.famiglia_rule_active_help_body, R.string.famiglia_rule_active_help_why, active) { active = it }
        KoradestTextField(notes, { notes = it.take(500) }, stringResource(R.string.famiglia_notes), singleLine = false)
        if (onDelete != null) {
            ExpressiveOutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.famiglia_delete_recurring)) }
        }
    }
}
