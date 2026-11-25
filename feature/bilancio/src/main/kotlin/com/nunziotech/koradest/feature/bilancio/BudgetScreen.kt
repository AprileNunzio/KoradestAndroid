package com.nunziotech.koradest.feature.bilancio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun BudgetRoute(modifier: Modifier = Modifier, viewModel: BudgetViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BudgetScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun BudgetScreen(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    val failureMessage = state.failure?.message()
    LaunchedEffect(state.failure) {
        if (failureMessage != null) {
            snackbar.showSnackbar(failureMessage)
            onEvent(BudgetEvent.FailureShown)
        }
    }
    ScreenScaffold(
        title = stringResource(R.string.budget_title),
        modifier = modifier,
        snackbarHostState = snackbar,
        actions = {
            IconButton(onClick = { onEvent(BudgetEvent.EditSalary) }) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.budget_salary_settings))
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (state.loading) LoadingState() else BudgetContent(state, onEvent)
        }
    }
    state.entryEditor?.let { EntryEditor(it, state.invalidFields, onEvent) }
    state.salaryEditor?.let { SalaryEditor(it, state.invalidFields, onEvent) }
    state.deleteCandidate?.let {
        ConfirmDialog(
            title = stringResource(R.string.budget_delete_title),
            message = stringResource(R.string.budget_delete_message),
            onConfirm = { onEvent(BudgetEvent.DeleteConfirmed) },
            onDismiss = { onEvent(BudgetEvent.DeleteDismissed) },
        )
    }
}

@Composable
private fun BudgetContent(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        item(key = "month") { MonthSwitcher(state.month, onEvent) }
        item(key = "kpi-balance") {
            KpiCard(
                label = stringResource(R.string.budget_balance),
                value = MoneyFormatter.format(state.summary.balanceCents),
                supporting = state.summary.savingsRateBasisPoints?.let {
                    stringResource(R.string.budget_savings_rate, MoneyFormatter.formatNumber(it.toLong()))
                },
                icon = Icons.Filled.Paid,
            )
        }
        item(key = "kpi-income") {
            KpiCard(label = stringResource(R.string.budget_income), value = MoneyFormatter.format(state.summary.incomeCents))
        }
        item(key = "kpi-expense") {
            KpiCard(label = stringResource(R.string.budget_expense), value = MoneyFormatter.format(state.summary.expenseCents))
        }
        state.salaryConfig?.let { config ->
            item(key = "kpi-available") {
                KpiCard(
                    label = stringResource(R.string.budget_available),
                    value = MoneyFormatter.format(config.availableNetMonthlyCents),
                    supporting = stringResource(R.string.budget_available_hint),
                )
            }
        }
        if (state.summary.expenseByCategory.isNotEmpty()) {
            item(key = "categories-header") { SectionHeader(stringResource(R.string.budget_by_category)) }
            items(state.summary.expenseByCategory.entries.toList(), key = { "cat-${it.key}" }) { (category, cents) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.M),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(category.labelRes()), style = MaterialTheme.typography.bodyLarge)
                    AmountText(cents = cents, type = category.type)
                }
            }
        }
        item(key = "add") {
            ExtendedFloatingActionButton(
                onClick = { onEvent(BudgetEvent.AddEntry) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.budget_add)) },
            )
        }
        if (state.entries.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Filled.Paid,
                    title = stringResource(R.string.budget_empty_title),
                    message = stringResource(R.string.budget_empty_message),
                )
            }
        } else {
            items(state.entries, key = { it.id }) { entry -> EntryRow(entry, onEvent) }
        }
    }
}

@Composable
private fun MonthSwitcher(month: YearMonth, onEvent: (BudgetEvent) -> Unit) {
    val label = remember(month) {
        month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.titlecase() } + " " + month.year
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onEvent(BudgetEvent.PreviousMonth) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.budget_previous_month))
        }
        Text(label, style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = { onEvent(BudgetEvent.NextMonth) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.budget_next_month))
        }
    }
}

@Composable
private fun EntryRow(entry: BudgetEntry, onEvent: (BudgetEvent) -> Unit) {
    val formatter = remember { DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) }
    Card(
        onClick = { onEvent(BudgetEvent.EditEntry(entry)) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .semantics { role = Role.Button },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.M, top = Spacing.S, bottom = Spacing.S, end = Spacing.Xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(entry.description, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.budget_entry_meta, entry.date.format(formatter), stringResource(entry.category.labelRes())),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AmountText(cents = entry.amountCents, type = entry.type)
            IconButton(onClick = { onEvent(BudgetEvent.DeleteRequested(entry)) }) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryEditor(form: EntryForm, invalid: Set<String>, onEvent: (BudgetEvent) -> Unit) {
    ModalBottomSheet(onDismissRequest = { onEvent(BudgetEvent.EntryEditorDismissed) }) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            KoradestTextField(
                value = form.description,
                onValueChange = { onEvent(BudgetEvent.EntryChanged(form.copy(description = it))) },
                label = stringResource(R.string.budget_description),
                errorMessage = stringResource(R.string.budget_error_required).takeIf { "description" in invalid },
            )
            KoradestTextField(
                value = form.amount,
                onValueChange = { onEvent(BudgetEvent.EntryChanged(form.copy(amount = it))) },
                label = stringResource(R.string.budget_amount),
                errorMessage = stringResource(R.string.budget_error_amount).takeIf { "amountCents" in invalid },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            ChoiceField(
                value = form.category,
                options = BudgetCategory.entries,
                optionLabel = { stringResource(it.labelRes()) },
                onSelect = { onEvent(BudgetEvent.EntryChanged(form.copy(category = it))) },
                label = stringResource(R.string.budget_category),
            )
            DateField(
                value = form.date,
                onValueChange = { onEvent(BudgetEvent.EntryChanged(form.copy(date = it))) },
                label = stringResource(R.string.budget_date),
            )
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.budget_recurring))
                Switch(checked = form.recurring, onCheckedChange = { onEvent(BudgetEvent.EntryChanged(form.copy(recurring = it))) })
            }
            KoradestTextField(
                value = form.notes,
                onValueChange = { onEvent(BudgetEvent.EntryChanged(form.copy(notes = it))) },
                label = stringResource(R.string.budget_notes),
                singleLine = false,
            )
            Button(
                onClick = { onEvent(BudgetEvent.SaveEntry) },
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) { Text(stringResource(R.string.budget_save)) }
            OutlinedButton(
                onClick = { onEvent(BudgetEvent.EntryEditorDismissed) },
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) { Text(stringResource(R.string.budget_cancel)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SalaryEditor(form: SalaryForm, invalid: Set<String>, onEvent: (BudgetEvent) -> Unit) {
    val decimal = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    val error = stringResource(R.string.budget_error_amount).takeIf { "amountCents" in invalid }
    ModalBottomSheet(onDismissRequest = { onEvent(BudgetEvent.SalaryEditorDismissed) }) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            KoradestTextField(
                value = form.grossAnnual,
                onValueChange = { onEvent(BudgetEvent.SalaryChanged(form.copy(grossAnnual = it))) },
                label = stringResource(R.string.budget_gross_annual),
                keyboardOptions = decimal,
                errorMessage = error,
            )
            KoradestTextField(
                value = form.estimatedNetMonthly,
                onValueChange = { onEvent(BudgetEvent.SalaryChanged(form.copy(estimatedNetMonthly = it))) },
                label = stringResource(R.string.budget_net_monthly),
                keyboardOptions = decimal,
            )
            KoradestTextField(
                value = form.loanInstallment,
                onValueChange = { onEvent(BudgetEvent.SalaryChanged(form.copy(loanInstallment = it))) },
                label = stringResource(R.string.budget_loan),
                keyboardOptions = decimal,
            )
            KoradestTextField(
                value = form.tan,
                onValueChange = { onEvent(BudgetEvent.SalaryChanged(form.copy(tan = it))) },
                label = stringResource(R.string.budget_tan),
                supportingText = stringResource(R.string.budget_bp_hint),
                keyboardOptions = decimal,
            )
            KoradestTextField(
                value = form.taeg,
                onValueChange = { onEvent(BudgetEvent.SalaryChanged(form.copy(taeg = it))) },
                label = stringResource(R.string.budget_taeg),
                keyboardOptions = decimal,
            )
            KoradestTextField(
                value = form.payDay,
                onValueChange = { onEvent(BudgetEvent.SalaryChanged(form.copy(payDay = it.filter(Char::isDigit).take(2)))) },
                label = stringResource(R.string.budget_pay_day),
                errorMessage = stringResource(R.string.budget_error_pay_day).takeIf { "payDayOfMonth" in invalid },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Button(
                onClick = { onEvent(BudgetEvent.SaveSalary) },
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) { Text(stringResource(R.string.budget_save)) }
        }
    }
}

private fun BudgetCategory.labelRes(): Int = when (this) {
    BudgetCategory.SALARY -> R.string.budget_cat_salary
    BudgetCategory.EXTRA_INCOME -> R.string.budget_cat_extra
    BudgetCategory.HOUSING_UTILITIES -> R.string.budget_cat_housing
    BudgetCategory.GROCERIES -> R.string.budget_cat_groceries
    BudgetCategory.TRANSPORT -> R.string.budget_cat_transport
    BudgetCategory.LOAN_INSTALLMENT -> R.string.budget_cat_loan
    BudgetCategory.HEALTH -> R.string.budget_cat_health
    BudgetCategory.LEISURE -> R.string.budget_cat_leisure
    BudgetCategory.OTHER_EXPENSE -> R.string.budget_cat_other
}
