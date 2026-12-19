package com.nunziotech.koradest.feature.famiglia

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.component.LabeledProgress
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.module.family.BudgetStatus
import com.nunziotech.koradest.module.family.FamilyCategory
import com.nunziotech.koradest.module.family.FamilyDashboard
import com.nunziotech.koradest.module.family.MoneyFlow
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun FamigliaRoute(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: FamigliaViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FamigliaScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun FamigliaScreen(
    state: FamigliaUiState,
    onEvent: (FamigliaEvent) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val noticeText = state.notice?.let { notice ->
        when (notice) {
            Notice.SalaryImported -> stringResource(R.string.famiglia_salary_imported)
            Notice.NoNewSalary -> stringResource(R.string.famiglia_no_new_salary)
            is Notice.RecurringApplied -> pluralStringResource(R.plurals.famiglia_recurring_applied, notice.count, notice.count)
        }
    }
    val failureText = state.failure?.message()
    LaunchedEffect(noticeText) {
        if (noticeText != null) {
            snackbar.showSnackbar(noticeText)
            onEvent(FamigliaEvent.FeedbackShown)
        }
    }
    LaunchedEffect(failureText) {
        if (failureText != null) {
            snackbar.showSnackbar(failureText)
            onEvent(FamigliaEvent.FeedbackShown)
        }
    }
    ScreenScaffold(
        title = stringResource(R.string.famiglia_title),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
    ) { padding ->
        val dashboard = state.dashboard
        if (state.loading || dashboard == null) {
            LoadingState(Modifier.padding(padding))
        } else {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                FamigliaContent(state, dashboard, onEvent)
            }
        }
    }
}

@Composable
private fun FamigliaContent(state: FamigliaUiState, dashboard: FamilyDashboard, onEvent: (FamigliaEvent) -> Unit) {
    val monthFormatter = remember { DateTimeFormatter.ofPattern("LLLL yyyy") }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    Column(
        modifier = Modifier
            .widthIn(max = Dimensions.ContentMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        MonthSelector(dashboard.month.format(monthFormatter), onEvent)
        if (state.ledger.accounts.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.AccountBalanceWallet,
                title = stringResource(R.string.famiglia_empty_title),
                message = stringResource(R.string.famiglia_empty_message),
            )
        }
        KpiCard(
            label = stringResource(R.string.famiglia_income),
            value = MoneyFormatter.format(dashboard.summary.incomeCents),
        )
        KpiCard(
            label = stringResource(R.string.famiglia_expense),
            value = MoneyFormatter.format(dashboard.summary.expenseCents),
        )
        KpiCard(
            label = stringResource(R.string.famiglia_balance),
            value = MoneyFormatter.format(dashboard.summary.balanceCents),
            supporting = dashboard.summary.savingsRateBasisPoints?.let { stringResource(R.string.famiglia_savings_rate, it / 100) },
        )
        KpiCard(
            label = stringResource(R.string.famiglia_net_worth),
            value = MoneyFormatter.format(dashboard.netWorthCents),
        )
        dashboard.salary?.let { salary ->
            KpiCard(
                label = stringResource(R.string.famiglia_noipa_salary),
                value = MoneyFormatter.format(salary.netCents),
                supporting = salary.month.format(monthFormatter),
            )
        }

        HelpHeader(stringResource(R.string.famiglia_forecast), HelpText(stringResource(R.string.famiglia_forecast), stringResource(R.string.famiglia_forecast_help_body), stringResource(R.string.famiglia_forecast_help_why)))
        KpiCard(
            label = stringResource(R.string.famiglia_forecast_balance),
            value = MoneyFormatter.format(dashboard.forecast.projectedBalanceCents),
            supporting = stringResource(
                R.string.famiglia_forecast_detail,
                MoneyFormatter.format(dashboard.forecast.projectedIncomeCents),
                MoneyFormatter.format(dashboard.forecast.projectedExpenseCents),
            ),
        )
        val probability = dashboard.solvency.probabilityWithinIncome
        if (probability != null) {
            LabeledProgress(
                label = stringResource(R.string.famiglia_probability),
                valueText = stringResource(R.string.famiglia_percent, (probability * 100).toInt()),
                progress = probability.toFloat(),
            )
            Text(
                text = pluralStringResource(
                    R.plurals.famiglia_probability_basis,
                    dashboard.solvency.monthsObserved,
                    dashboard.solvency.monthsObserved,
                    MoneyFormatter.format(dashboard.solvency.meanExpenseCents),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = stringResource(R.string.famiglia_probability_missing),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (dashboard.usage.isNotEmpty()) {
            HelpHeader(stringResource(R.string.famiglia_budgets), HelpText(stringResource(R.string.famiglia_budgets), stringResource(R.string.famiglia_budgets_help_body), stringResource(R.string.famiglia_budgets_help_why)))
            dashboard.usage.forEach { usage ->
                LabeledProgress(
                    label = stringResource(categoryLabel(usage.category)),
                    valueText = stringResource(
                        R.string.famiglia_budget_value,
                        MoneyFormatter.format(usage.spentCents),
                        MoneyFormatter.format(usage.limitCents),
                        statusText(usage.status),
                    ),
                    progress = usage.usageBasisPoints / 10_000f,
                )
            }
        }

        val largeFont = isLargeFontScale()
        if (state.ledger.accounts.isNotEmpty()) {
            HelpHeader(stringResource(R.string.famiglia_accounts), HelpText(stringResource(R.string.famiglia_accounts), stringResource(R.string.famiglia_accounts_help_body), stringResource(R.string.famiglia_accounts_help_why)))
            state.ledger.accounts.forEach { account ->
                val balance = dashboard.balances[account.id] ?: account.openingBalanceCents
                if (largeFont) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Text(account.name, style = MaterialTheme.typography.bodyLarge)
                        AmountText(cents = balance)
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(account.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        AmountText(cents = balance)
                    }
                }
            }
        }

        if (dashboard.goals.isNotEmpty()) {
            HelpHeader(stringResource(R.string.famiglia_goals), HelpText(stringResource(R.string.famiglia_goals), stringResource(R.string.famiglia_goals_help_body), stringResource(R.string.famiglia_goals_help_why)))
            dashboard.goals.forEach { progress ->
                LabeledProgress(
                    label = progress.goal.name,
                    valueText = stringResource(
                        R.string.famiglia_goal_value,
                        MoneyFormatter.format(progress.goal.savedCents),
                        MoneyFormatter.format(progress.goal.targetCents),
                    ),
                    progress = progress.progressBasisPoints / 10_000f,
                )
                val eta = progress.monthsToCompletion
                Text(
                    text = if (eta == null) {
                        stringResource(R.string.famiglia_goal_no_saving)
                    } else {
                        pluralStringResource(R.plurals.famiglia_goal_eta, eta, eta)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HelpHeader(stringResource(R.string.famiglia_cashflow), HelpText(stringResource(R.string.famiglia_cashflow), stringResource(R.string.famiglia_cashflow_help_body), stringResource(R.string.famiglia_cashflow_help_why)))
        state.cashflow.forEach { point ->
            if (largeFont) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text(point.month.format(monthFormatter), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.famiglia_cashflow_net, MoneyFormatter.format(point.netCents)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AmountText(cents = point.closingBalanceCents)
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(point.month.format(monthFormatter), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.famiglia_cashflow_net, MoneyFormatter.format(point.netCents)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AmountText(cents = point.closingBalanceCents)
                }
            }
        }

        HelpHeader(stringResource(R.string.famiglia_movements), HelpText(stringResource(R.string.famiglia_movements), stringResource(R.string.famiglia_movements_help_body), stringResource(R.string.famiglia_movements_help_why)))
        val movements = state.ledger.transactions
            .filter { YearMonth.from(it.date) == dashboard.month }
            .sortedByDescending { it.date }
        movements.forEach { transaction ->
            val movementType = if (transaction.category.flow == MoneyFlow.INCOME) MovementType.INCOME else MovementType.EXPENSE
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Column(Modifier.weight(1f)) {
                    Text(transaction.description, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.famiglia_movement_line, stringResource(categoryLabel(transaction.category)), transaction.date.format(dateFormatter)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (largeFont) {
                        AmountText(
                            cents = transaction.amountCents,
                            type = movementType,
                        )
                    }
                }
                if (!largeFont) {
                    AmountText(
                        cents = transaction.amountCents,
                        type = movementType,
                    )
                }
                ExpressiveIconButton(onClick = { onEvent(FamigliaEvent.RemoveTransaction(transaction.id)) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.famiglia_delete))
                }
            }
        }

        Actions(state, onEvent)
    }
}

@Composable
private fun MonthSelector(label: String, onEvent: (FamigliaEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        ExpressiveIconButton(onClick = { onEvent(FamigliaEvent.PreviousMonth) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.famiglia_previous_month))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ExpressiveIconButton(onClick = { onEvent(FamigliaEvent.NextMonth) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.famiglia_next_month))
        }
    }
}

private enum class Sheet { TRANSACTION, ACCOUNT, BUDGET, GOAL }

@Composable
private fun Actions(state: FamigliaUiState, onEvent: (FamigliaEvent) -> Unit) {
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    val hasAccounts = state.ledger.accounts.isNotEmpty()
    ExpressiveButton(onClick = { sheet = Sheet.TRANSACTION }, enabled = hasAccounts, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_add_transaction))
    }
    ExpressiveOutlinedButton(onClick = { sheet = Sheet.ACCOUNT }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_add_account))
    }
    ExpressiveOutlinedButton(onClick = { sheet = Sheet.BUDGET }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_set_budget))
    }
    ExpressiveOutlinedButton(onClick = { sheet = Sheet.GOAL }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_add_goal))
    }
    ExpressiveOutlinedButton(onClick = { onEvent(FamigliaEvent.ImportSalary) }, enabled = hasAccounts, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_import_salary))
    }
    ExpressiveOutlinedButton(onClick = { onEvent(FamigliaEvent.ApplyRecurring) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.famiglia_apply_recurring))
    }
    val close = { sheet = null }
    when (sheet) {
        Sheet.TRANSACTION -> TransactionDialog(state.ledger, state.month, close) { onEvent(FamigliaEvent.AddTransaction(it)); close() }
        Sheet.ACCOUNT -> AccountDialog(close) { onEvent(FamigliaEvent.AddAccount(it)); close() }
        Sheet.BUDGET -> BudgetDialog(close) { onEvent(FamigliaEvent.SetBudget(it)); close() }
        Sheet.GOAL -> GoalDialog(close) { onEvent(FamigliaEvent.AddGoal(it)); close() }
        null -> Unit
    }
}

@Composable
private fun statusText(status: BudgetStatus): String = stringResource(
    when (status) {
        BudgetStatus.ON_TRACK -> R.string.famiglia_status_ok
        BudgetStatus.WARNING -> R.string.famiglia_status_warning
        BudgetStatus.EXCEEDED -> R.string.famiglia_status_exceeded
    },
)

@StringRes
internal fun categoryLabel(category: FamilyCategory): Int = when (category) {
    FamilyCategory.SALARY -> R.string.famiglia_cat_salary
    FamilyCategory.BENEFITS -> R.string.famiglia_cat_benefits
    FamilyCategory.OTHER_INCOME -> R.string.famiglia_cat_other_income
    FamilyCategory.RENT_MORTGAGE -> R.string.famiglia_cat_rent
    FamilyCategory.UTILITIES -> R.string.famiglia_cat_utilities
    FamilyCategory.GROCERIES -> R.string.famiglia_cat_groceries
    FamilyCategory.TRANSPORT -> R.string.famiglia_cat_transport
    FamilyCategory.HEALTH -> R.string.famiglia_cat_health
    FamilyCategory.EDUCATION -> R.string.famiglia_cat_education
    FamilyCategory.CHILDREN -> R.string.famiglia_cat_children
    FamilyCategory.LOANS -> R.string.famiglia_cat_loans
    FamilyCategory.INSURANCE -> R.string.famiglia_cat_insurance
    FamilyCategory.TAXES -> R.string.famiglia_cat_taxes
    FamilyCategory.LEISURE -> R.string.famiglia_cat_leisure
    FamilyCategory.SAVINGS_TRANSFER -> R.string.famiglia_cat_savings
    FamilyCategory.OTHER_EXPENSE -> R.string.famiglia_cat_other_expense
}
