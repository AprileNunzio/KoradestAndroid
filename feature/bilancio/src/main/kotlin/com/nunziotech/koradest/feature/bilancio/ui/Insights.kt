package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.DonutChart
import com.nunziotech.koradest.core.designsystem.rich.ExplainCard
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.FlowChart
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.PairedBars
import com.nunziotech.koradest.core.designsystem.rich.PairedValue
import com.nunziotech.koradest.core.designsystem.rich.Slice
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.rich.shortMonth
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.BudgetAdvice
import com.nunziotech.koradest.core.domain.calc.BudgetAdviceKind
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.core.domain.calc.SpendingGroup
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.PlannedItem
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.DraftTarget
import com.nunziotech.koradest.feature.bilancio.R

private const val SlicesShown = 6
private const val NeedsTarget = 50
private const val WantsTarget = 30
private const val SavingsTarget = 20

@Composable
internal fun BudgetAdviceCard(advice: BudgetAdvice, hidden: Boolean, modifier: Modifier = Modifier) {
    val money = money(advice.amountCents, hidden)
    val category = advice.category?.let { stringResource(it.style().label) }.orEmpty()
    val (icon, accent) = when (advice.kind) {
        BudgetAdviceKind.START -> Icons.Filled.Lightbulb to Accent.PRIMARY
        BudgetAdviceKind.SHORTFALL -> Icons.Filled.ErrorOutline to Accent.TERTIARY
        BudgetAdviceKind.OVERDUE -> Icons.Filled.EventBusy to Accent.TERTIARY
        BudgetAdviceKind.LIMIT_EXCEEDED -> Icons.Filled.Warning to Accent.TERTIARY
        BudgetAdviceKind.LIMIT_CLOSE -> Icons.Filled.Warning to Accent.SECONDARY
        BudgetAdviceKind.SAVING_WELL -> Icons.AutoMirrored.Filled.TrendingUp to Accent.PRIMARY
        BudgetAdviceKind.SAVING_LOW -> Icons.Filled.Savings to Accent.SECONDARY
        BudgetAdviceKind.NEEDS_HEAVY -> Icons.Filled.AccountBalanceWallet to Accent.SECONDARY
        BudgetAdviceKind.SUBSCRIPTIONS -> Icons.Filled.Subscriptions to Accent.SECONDARY
        BudgetAdviceKind.LOANS_HEAVY -> Icons.Filled.CreditScore to Accent.TERTIARY
        BudgetAdviceKind.EMERGENCY_FUND -> Icons.Filled.Shield to Accent.PRIMARY
        BudgetAdviceKind.SET_ASIDE -> Icons.Filled.Savings to Accent.PRIMARY
    }
    val title: String
    val message: String
    val more: String
    when (advice.kind) {
        BudgetAdviceKind.START -> {
            title = stringResource(R.string.budget_advice_start_title)
            message = stringResource(R.string.budget_advice_start)
            more = stringResource(R.string.budget_advice_start_more)
        }
        BudgetAdviceKind.SHORTFALL -> {
            title = stringResource(R.string.budget_advice_shortfall_title)
            message = stringResource(R.string.budget_advice_shortfall, money)
            more = stringResource(R.string.budget_advice_shortfall_more)
        }
        BudgetAdviceKind.OVERDUE -> {
            title = stringResource(R.string.budget_advice_overdue_title)
            message = stringResource(R.string.budget_advice_overdue, advice.number, money)
            more = stringResource(R.string.budget_advice_overdue_more)
        }
        BudgetAdviceKind.LIMIT_EXCEEDED -> {
            title = stringResource(R.string.budget_advice_over_title, category)
            message = stringResource(R.string.budget_advice_over, money)
            more = stringResource(R.string.budget_advice_limit_more)
        }
        BudgetAdviceKind.LIMIT_CLOSE -> {
            title = stringResource(R.string.budget_advice_close_title, category)
            message = stringResource(R.string.budget_advice_close, advice.number, money)
            more = stringResource(R.string.budget_advice_limit_more)
        }
        BudgetAdviceKind.SAVING_WELL -> {
            title = stringResource(R.string.budget_advice_well_title)
            message = stringResource(R.string.budget_advice_well, advice.number, money)
            more = stringResource(R.string.budget_advice_well_more)
        }
        BudgetAdviceKind.SAVING_LOW -> {
            title = stringResource(R.string.budget_advice_low_title)
            message = stringResource(R.string.budget_advice_low, advice.number, money)
            more = stringResource(R.string.budget_advice_low_more)
        }
        BudgetAdviceKind.NEEDS_HEAVY -> {
            title = stringResource(R.string.budget_advice_needs_title)
            message = stringResource(R.string.budget_advice_needs, advice.number)
            more = stringResource(R.string.budget_advice_needs_more)
        }
        BudgetAdviceKind.SUBSCRIPTIONS -> {
            title = stringResource(R.string.budget_advice_subs_title)
            message = stringResource(R.string.budget_advice_subs, advice.number, money)
            more = stringResource(R.string.budget_advice_subs_more)
        }
        BudgetAdviceKind.LOANS_HEAVY -> {
            title = stringResource(R.string.budget_advice_loans_title)
            message = stringResource(R.string.budget_advice_loans, advice.number)
            more = stringResource(R.string.budget_advice_loans_more)
        }
        BudgetAdviceKind.SET_ASIDE -> {
            title = stringResource(R.string.budget_advice_aside_title)
            message = pluralStringResource(R.plurals.budget_advice_aside, advice.number, advice.number, money)
            more = stringResource(R.string.budget_advice_aside_more)
        }
        BudgetAdviceKind.EMERGENCY_FUND -> {
            title = stringResource(R.string.budget_advice_fund_title)
            message = stringResource(R.string.budget_advice_fund, money, advice.number)
            more = stringResource(R.string.budget_advice_fund_more)
        }
    }
    ExplainCard(icon, accent, title, message, more, modifier)
}

@Composable
private fun ChartCard(title: String, hint: String, content: @Composable () -> Unit) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Explanation(hint)
            content()
        }
    }
}

@Composable
private fun Meter(label: String, value: String, progress: Float, color: Color) {
    val entrance = entranceProgress(label)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        if (isLargeFontScale()) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(label)
                Text(value, style = MaterialTheme.typography.titleSmall)
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                Text(label, modifier = Modifier.weight(1f))
                Text(value, style = MaterialTheme.typography.titleSmall)
            }
        }
        ExpressiveLinearProgress(
            progress = { progress.coerceIn(0f, 1f) * entrance },
            modifier = Modifier.fillMaxWidth(),
            color = color,
        )
    }
}

@Composable
private fun Distribution(picture: MonthPicture, hidden: Boolean) {
    val total = picture.byCategory.values.sum()
    ChartCard(stringResource(R.string.budget_where_title), stringResource(R.string.budget_where_hint)) {
        val rows = picture.byCategory.entries.toList()
        val slices = rows.take(SlicesShown).map { Slice(it.value, it.key.style().gradient.last()) } +
            Slice(rows.drop(SlicesShown).sumOf { it.value }, MaterialTheme.colorScheme.outline)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            DonutChart(slices, stringResource(R.string.budget_where_spoken, money(total, hidden))) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.budget_expenses), style = MaterialTheme.typography.labelLarge)
                    Text(money(total, hidden), style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
        rows.forEach { (category, cents) ->
            Meter(
                stringResource(category.style().label) + " · " + (cents * 100 / total.coerceAtLeast(1L)) + "%",
                money(cents, hidden),
                cents.toFloat() / total.coerceAtLeast(1L),
                category.style().gradient.last(),
            )
        }
    }
}

@Composable
private fun Balance(picture: MonthPicture, hidden: Boolean) {
    val income = picture.receivedCents + picture.expectedCents
    if (income <= 0L) return
    val needs = picture.byGroup[SpendingGroup.NEEDS] ?: 0L
    val wants = picture.byGroup[SpendingGroup.WANTS] ?: 0L
    val saved = (income - needs - wants).coerceAtLeast(0L)
    ChartCard(stringResource(R.string.budget_rule_title), stringResource(R.string.budget_rule_hint)) {
        listOf(
            Triple(R.string.budget_rule_needs, needs, NeedsTarget),
            Triple(R.string.budget_rule_wants, wants, WantsTarget),
            Triple(R.string.budget_rule_savings, saved, SavingsTarget),
        ).forEach { (label, cents, target) ->
            val percent = (cents * 100 / income).toInt()
            val good = if (target == SavingsTarget) percent >= target else percent <= target
            Meter(
                stringResource(label, target),
                "$percent% · " + money(cents, hidden),
                percent / 100f,
                if (good) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
    }
}

internal fun LazyListScope.analysisPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val picture = state.picture ?: return
    val hidden = state.amountsHidden
    item(key = "month") { MonthSelector(state.month, onEvent) }
    if (picture.expectedCents > 0L || picture.toPayCents > 0L) {
        item(key = "real-vs-projected") { RealVsProjectedCard(picture, hidden) }
    }
    if (picture.byCategory.isEmpty()) {
        item(key = "empty") { Explanation(stringResource(R.string.budget_analysis_empty)) }
    } else {
        item(key = "distribution") { Distribution(picture, hidden) }
        item(key = "rule") { Balance(picture, hidden) }
    }
    state.spendingStats?.takeIf { it.hasSeasonalData || it.hasMonthlyStats }?.let { stats ->
        item(key = "historical-stats") { HistoricalStatisticsSection(stats, hidden) }
    }
    state.tax730?.takeIf { it.itemCount > 0 || it.mortgageInterestCents > 0L || it.certificate != null }?.let { tax ->
        item(key = "tax730") { Tax730Card(tax, hidden) }
    }
    state.summerFund?.let { summer ->
        item(key = "summer-fund") { SummerFundCard(summer, hidden) }
    }
    if (state.history.any { it.incomeCents > 0L || it.expenseCents > 0L }) {
        item(key = "history") {
            ChartCard(stringResource(R.string.budget_history_title), stringResource(R.string.budget_history_hint)) {
                PairedBars(
                    values = state.history.map { flow ->
                        PairedValue(
                            label = shortMonth(flow.month).take(1),
                            spoken = stringResource(
                                R.string.budget_history_spoken,
                                monthTitle(flow.month),
                                money(flow.incomeCents, hidden),
                                money(flow.expenseCents, hidden),
                            ),
                            first = flow.incomeCents,
                            second = flow.expenseCents,
                        )
                    },
                    firstName = stringResource(R.string.budget_incomes),
                    secondName = stringResource(R.string.budget_expenses),
                )
                val balance = state.history.sumOf { it.balanceCents }
                LabelValue(stringResource(R.string.budget_history_balance), money(balance, hidden))
            }
        }
        val running = state.history.runningFold(0L) { sum, flow -> sum + flow.balanceCents }.drop(1)
        if (running.all { it >= 0L } && running.any { it > 0L }) {
            item(key = "flow") {
                ChartCard(stringResource(R.string.budget_flow_title), stringResource(R.string.budget_flow_hint)) {
                    FlowChart(running, stringResource(R.string.budget_flow_spoken, money(running.last(), hidden)))
                }
            }
        }
    }
}

@Composable
private fun RecurringRow(item: PlannedItem, hidden: Boolean, onEvent: (BudgetEvent) -> Unit) {
    val style = item.category.style()
    ListRow(
        icon = style.icon,
        accent = if (item.type == MovementType.INCOME) Accent.PRIMARY else Accent.TERTIARY,
        title = entryTitle(item.description, item.category.name, style.label),
        highlight = item.nextDue?.let { stringResource(R.string.budget_next_due, shortDate(it)) },
        subtitle = stringResource(R.string.budget_monthly_equivalent, money(item.monthlyCents, hidden)),
        onClick = { onEvent(BudgetEvent.EditPlanned(item.id)) },
    ) {
        Text(signed(item.amountCents, item.type, hidden), style = MaterialTheme.typography.titleMedium)
    }
}

internal fun LazyListScope.planPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val hidden = state.amountsHidden
    item(key = "noipa") {
        SurfaceCard {
            Row(
                modifier = Modifier.padding(Spacing.M),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.budget_noipa_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.budget_noipa_hint), style = MaterialTheme.typography.bodyMedium)
                }
                ExpressiveSwitch(
                    checked = state.plan.noipaIncome,
                    onCheckedChange = { onEvent(BudgetEvent.NoipaIncomeToggled(it)) },
                )
            }
        }
    }
    item(key = "recurring-title") { HelpHeader(stringResource(R.string.budget_recurring_title), HelpText(stringResource(R.string.budget_recurring_title), stringResource(R.string.budget_recurring_title_help_body), stringResource(R.string.budget_recurring_title_help_why))) }
    item(key = "recurring-hint") {
        val fixed = state.plan.items.filter { it.type == MovementType.EXPENSE }.sumOf { it.monthlyCents }
        Explanation(stringResource(R.string.budget_recurring_hint, money(fixed, hidden)))
    }
    val items = state.plan.items.sortedBy { it.nextDue }
    items(items.size, key = { "planned-${items[it].id}" }) { index -> RecurringRow(items[index], hidden, onEvent) }
    item(key = "recurring-add") {
        ExpressiveFilledTonalButton(
            onClick = { onEvent(BudgetEvent.NewEntry(MovementType.EXPENSE, DraftTarget.PLANNED)) },
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
            Text(stringResource(R.string.budget_new_recurring))
        }
    }
    item(key = "limits-title") { HelpHeader(stringResource(R.string.budget_limits_title), HelpText(stringResource(R.string.budget_limits_title), stringResource(R.string.budget_limits_title_help_body), stringResource(R.string.budget_limits_title_help_why))) }
    item(key = "limits-hint") { Explanation(stringResource(R.string.budget_limits_hint)) }
    val limits = state.picture?.limits.orEmpty()
    items(limits.size, key = { "limit-${limits[it].category}" }) { index ->
        val status = limits[index]
        SurfaceCard(onClick = { onEvent(BudgetEvent.LimitRequested(status.category)) }) {
            Column(modifier = Modifier.padding(Spacing.M)) {
                Meter(
                    stringResource(status.category.style().label) + " · ${status.percent}%",
                    money(status.spentCents, hidden) + " / " + money(status.limitCents, hidden),
                    status.percent / 100f,
                    if (status.exceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
    item(key = "limits-add") {
        val used = state.plan.limits.map { it.category }.toSet()
        val free: List<BudgetCategory> = BudgetCategory.entries.filter { it.type == MovementType.EXPENSE && it !in used }
        ChoiceChips(
            options = free,
            selected = null as BudgetCategory?,
            label = { category -> category?.let { "+ " + stringResource(it.style().label) }.orEmpty() },
            onSelected = { category -> category?.let { onEvent(BudgetEvent.LimitRequested(it)) } },
        )
    }
    item(key = "advice-title") { GroupTitle(stringResource(R.string.budget_mentor)) }
    items(state.advice.size, key = { "advice-$it" }) { index ->
        BudgetAdviceCard(state.advice[index], hidden, Modifier.appear(index))
    }
    item(key = "disclaimer") { Explanation(stringResource(R.string.budget_disclaimer)) }
}

@Composable
internal fun LimitDialog(category: BudgetCategory, current: Long, onSave: (Long) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(if (current > 0L) (current / 100L).toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.budget_limit_for, stringResource(category.style().label))) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { value -> text = value.filter(Char::isDigit).take(7) },
                label = { Text(stringResource(R.string.budget_limit_amount)) },
                supportingText = { Text(stringResource(R.string.budget_limit_zero)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
        },
        confirmButton = {
            ExpressiveTextButton(onClick = { onSave((text.toLongOrNull() ?: 0L) * 100L) }) {
                Text(stringResource(R.string.budget_save))
            }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}
