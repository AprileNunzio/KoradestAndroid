package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.calc.LedgerEntry
import com.nunziotech.koradest.core.domain.calc.LedgerOrigin
import com.nunziotech.koradest.core.domain.calc.Tax730Calculator
import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.designsystem.help.AdaptiveDetailChip
import com.nunziotech.koradest.core.designsystem.help.SemanticStatusPill
import com.nunziotech.koradest.core.designsystem.theme.SemanticColors
import com.nunziotech.koradest.core.designsystem.theme.shouldStackForAccessibility
import com.nunziotech.koradest.core.designsystem.theme.tabular
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.R
import java.time.LocalDate

internal object MovementPalette {
    val IncomeGradient: List<Color> = SemanticColors.IncomeGradient
    val ExpenseGradient: List<Color> = SemanticColors.ExpenseGradient

    @Composable
    fun incomeAccent(): Color = SemanticColors.income()

    @Composable
    fun incomeContainer(): Color = SemanticColors.incomeContainer()

    @Composable
    fun expenseAccent(): Color = SemanticColors.expense()

    @Composable
    fun expenseContainer(): Color = SemanticColors.expenseContainer()
}

private data class ResolvedSource(
    val name: String,
    val isCard: Boolean,
)

internal fun LazyListScope.movementsPage(
    state: BudgetUiState,
    onEvent: (BudgetEvent) -> Unit,
    onImportCsv: () -> Unit,
    onOpenDue: (DueItem) -> Unit,
) {
    val incomeDues = state.monthDues.filter { it.category.type == MovementType.INCOME }
    val expenseDues = state.monthDues.filter { it.category.type == MovementType.EXPENSE }
    val allEntries = state.monthEntries
    val incomeEntries = allEntries.filter { it.entry.type == MovementType.INCOME }
    val expenseEntries = allEntries.filter { it.entry.type == MovementType.EXPENSE }

    val receivedCents = incomeEntries.filterNot { it.expected }.sumOf { it.entry.amountCents }
    val toReceiveCents = incomeDues.sumOf { it.amountCents } + incomeEntries.filter { it.expected }.sumOf { it.entry.amountCents }
    val totalIncomeCents = receivedCents + toReceiveCents

    val paidCents = expenseEntries.filterNot { it.expected }.sumOf { it.entry.amountCents }
    val toPayCents = expenseDues.sumOf { it.amountCents } + expenseEntries.filter { it.expected }.sumOf { it.entry.amountCents }
    val totalExpenseCents = paidCents + toPayCents
    val netCents = totalIncomeCents - totalExpenseCents

    val incomeCount = incomeDues.size + incomeEntries.size
    val expenseCount = expenseDues.size + expenseEntries.size

    item(key = "month") { MonthSelector(state.month, onEvent) }
    item(key = "summary-split") {
        MovementsSummarySplit(
            receivedCents = receivedCents,
            toReceiveCents = toReceiveCents,
            incomeCount = incomeCount,
            paidCents = paidCents,
            toPayCents = toPayCents,
            expenseCount = expenseCount,
            netCents = netCents,
            hidden = state.amountsHidden,
            onFilterIncome = { onEvent(BudgetEvent.FilterSelected(MovementType.INCOME)) },
            onFilterExpense = { onEvent(BudgetEvent.FilterSelected(MovementType.EXPENSE)) },
        )
    }
    item(key = "search-and-import") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { onEvent(BudgetEvent.SearchChanged(it)) },
                label = { Text(stringResource(R.string.budget_search_movements)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ExpressiveFilledTonalButton(
                onClick = onImportCsv,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.Xs))
                Text(stringResource(R.string.budget_import_csv))
            }
        }
    }
    item(key = "filter") {
        ChoiceChips(
            options = listOf(null, MovementType.INCOME, MovementType.EXPENSE),
            selected = state.filter,
            label = {
                stringResource(
                    when (it) {
                        null -> R.string.budget_all
                        MovementType.INCOME -> R.string.budget_incomes
                        MovementType.EXPENSE -> R.string.budget_expenses
                    },
                )
            },
            onSelected = { onEvent(BudgetEvent.FilterSelected(it)) },
        )
    }
    if (state.plan.household.members.size >= 2) {
        item(key = "member-filter") {
            ChoiceChips(
                options = listOf<String?>(null) + state.plan.household.members.map { it.id },
                selected = state.memberFilter,
                label = { id ->
                    if (id == null) stringResource(R.string.household_all_members)
                    else state.plan.household.memberName(id)
                },
                onSelected = { onEvent(BudgetEvent.MemberFilterSelected(it)) },
            )
        }
    }

    val showIncomes = state.filter == null || state.filter == MovementType.INCOME
    val showExpenses = state.filter == null || state.filter == MovementType.EXPENSE

    if (showIncomes) {
        item(key = "section-incomes") {
            MovementsSectionHeader(
                title = stringResource(R.string.budget_mov_section_incomes),
                totalCents = totalIncomeCents,
                count = incomeCount,
                isIncome = true,
                hidden = state.amountsHidden,
            )
        }
        if (incomeDues.isEmpty() && incomeEntries.isEmpty()) {
            item(key = "incomes-empty") {
                Explanation(stringResource(R.string.budget_mov_no_incomes))
            }
        } else {
            items(
                count = incomeDues.size,
                key = { i -> "in-due-$i-${incomeDues[i].plannedId}-${incomeDues[i].date}" },
            ) { index ->
                val due = incomeDues[index]
                DetailedDueCard(
                    due = due,
                    plan = state.plan,
                    today = state.today,
                    hidden = state.amountsHidden,
                    onClick = { if (due.plannedId != null) onOpenDue(due) },
                    onQuickSettle = { if (due.plannedId != null) onOpenDue(due) },
                    onSkip = { due.plannedId?.let { onEvent(BudgetEvent.SkipDue(it)) } },
                )
            }
            items(
                count = incomeEntries.size,
                key = { i -> "in-entry-${incomeEntries[i].entry.id}" },
            ) { index ->
                DetailedMovementCard(
                    item = incomeEntries[index],
                    plan = state.plan,
                    hidden = state.amountsHidden,
                    onClick = { onEvent(BudgetEvent.EditEntry(incomeEntries[index].entry.id)) },
                )
            }
        }
    }

    if (showExpenses) {
        item(key = "section-expenses") {
            MovementsSectionHeader(
                title = stringResource(R.string.budget_mov_section_expenses),
                totalCents = totalExpenseCents,
                count = expenseCount,
                isIncome = false,
                hidden = state.amountsHidden,
            )
        }
        if (expenseDues.isEmpty() && expenseEntries.isEmpty()) {
            item(key = "expenses-empty") {
                Explanation(stringResource(R.string.budget_mov_no_expenses))
            }
        } else {
            items(
                count = expenseDues.size,
                key = { i -> "out-due-$i-${expenseDues[i].plannedId}-${expenseDues[i].date}" },
            ) { index ->
                val due = expenseDues[index]
                DetailedDueCard(
                    due = due,
                    plan = state.plan,
                    today = state.today,
                    hidden = state.amountsHidden,
                    onClick = { if (due.plannedId != null) onOpenDue(due) },
                    onQuickSettle = { if (due.plannedId != null) onOpenDue(due) },
                    onSkip = { due.plannedId?.let { onEvent(BudgetEvent.SkipDue(it)) } },
                )
            }
            items(
                count = expenseEntries.size,
                key = { i -> "out-entry-${expenseEntries[i].entry.id}" },
            ) { index ->
                DetailedMovementCard(
                    item = expenseEntries[index],
                    plan = state.plan,
                    hidden = state.amountsHidden,
                    onClick = { onEvent(BudgetEvent.EditEntry(expenseEntries[index].entry.id)) },
                )
            }
        }
    }
}

@Composable
private fun MovementsSummarySplit(
    receivedCents: Long,
    toReceiveCents: Long,
    incomeCount: Int,
    paidCents: Long,
    toPayCents: Long,
    expenseCount: Int,
    netCents: Long,
    hidden: Boolean,
    onFilterIncome: () -> Unit,
    onFilterExpense: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        ResponsiveRowOrColumn(
            first = { mod ->
                GradientCard(
                    colors = MovementPalette.IncomeGradient,
                    modifier = mod.appear(0),
                    onClick = onFilterIncome,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            GlassBadge(Icons.Filled.ArrowDownward)
                            Column {
                                Text(
                                    stringResource(R.string.budget_mov_income_summary),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = OnGradient,
                                )
                                Text(
                                    pluralStringResource(R.plurals.budget_mov_count, incomeCount, incomeCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnGradient.copy(alpha = 0.85f),
                                )
                            }
                        }
                        FittedSingleLineText(
                            text = if (hidden) money(0L, true) else "+${MoneyFormatter.format(receivedCents + toReceiveCents)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = OnGradient,
                        )
                        Text(
                            text = stringResource(R.string.budget_mov_received_sub, money(receivedCents, hidden)),
                            style = MaterialTheme.typography.labelSmall,
                            color = OnGradient.copy(alpha = 0.9f),
                        )
                        if (toReceiveCents > 0L) {
                            Text(
                                text = stringResource(R.string.budget_mov_to_receive, money(toReceiveCents, hidden)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OnGradient,
                            )
                        }
                    }
                }
            },
            second = { mod ->
                GradientCard(
                    colors = MovementPalette.ExpenseGradient,
                    modifier = mod.appear(1),
                    onClick = onFilterExpense,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            GlassBadge(Icons.Filled.ArrowUpward)
                            Column {
                                Text(
                                    stringResource(R.string.budget_mov_expense_summary),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = OnGradient,
                                )
                                Text(
                                    pluralStringResource(R.plurals.budget_mov_count, expenseCount, expenseCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnGradient.copy(alpha = 0.85f),
                                )
                            }
                        }
                        FittedSingleLineText(
                            text = if (hidden) money(0L, true) else "−${MoneyFormatter.format(paidCents + toPayCents)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = OnGradient,
                        )
                        Text(
                            text = stringResource(R.string.budget_mov_paid_sub, money(paidCents, hidden)),
                            style = MaterialTheme.typography.labelSmall,
                            color = OnGradient.copy(alpha = 0.9f),
                        )
                        if (toPayCents > 0L) {
                            Text(
                                text = stringResource(R.string.budget_mov_to_pay, money(toPayCents, hidden)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OnGradient,
                            )
                        }
                    }
                }
            },
        )
        val positive = netCents >= 0L
        val accent = if (positive) MovementPalette.incomeAccent() else MovementPalette.expenseAccent()
        val container = if (positive) MovementPalette.incomeContainer() else MovementPalette.expenseContainer()
        Surface(
            color = container,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.Xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.budget_mov_net_balance),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = when {
                        hidden -> money(0L, true)
                        netCents > 0L -> "+${MoneyFormatter.format(netCents)}"
                        netCents < 0L -> "−${MoneyFormatter.format(kotlin.math.abs(netCents))}"
                        else -> MoneyFormatter.format(0L)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun MovementsSectionHeader(
    title: String,
    totalCents: Long,
    count: Int,
    isIncome: Boolean,
    hidden: Boolean,
) {
    val accent = if (isIncome) MovementPalette.incomeAccent() else MovementPalette.expenseAccent()
    val container = if (isIncome) MovementPalette.incomeContainer() else MovementPalette.expenseContainer()
    Surface(
        color = container,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.Xs)
            .semantics { heading() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Text(
                    text = pluralStringResource(R.plurals.budget_mov_count, count, count),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.copy(alpha = 0.85f),
                )
            }
            Text(
                text = signed(totalCents, if (isIncome) MovementType.INCOME else MovementType.EXPENSE, hidden),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailedDueCard(
    due: DueItem,
    plan: FamilyPlan,
    today: LocalDate,
    hidden: Boolean,
    onClick: () -> Unit,
    onQuickSettle: () -> Unit,
    onSkip: () -> Unit,
) {
    val isIncome = due.category.type == MovementType.INCOME
    val accent = if (isIncome) MovementPalette.incomeAccent() else MovementPalette.expenseAccent()
    val container = if (isIncome) MovementPalette.incomeContainer() else MovementPalette.expenseContainer()
    val style = due.category.style()
    val dueId = due.plannedId
    val prefix = dueId?.substringBefore(':', "").orEmpty()
    val rawId = dueId?.substringAfter(':').orEmpty()
    val lease = if (prefix == SettleDueUseCase.LeasePrefix) plan.leases.firstOrNull { it.id == rawId } else null
    val loan = if (prefix == SettleDueUseCase.LoanPrefix) plan.loans.firstOrNull { it.id == rawId } else null
    val isCard = prefix == SettleDueUseCase.CardPrefix
    val isPartial = lease != null && lease.partialPaidCents > 0L
    val isOverdue = due.date.isBefore(today)

    val source = resolveDueSource(dueId, plan)
    val originLabel = stringResource(
        when (prefix) {
            SettleDueUseCase.LeasePrefix -> R.string.budget_mov_origin_lease
            SettleDueUseCase.LoanPrefix -> R.string.budget_mov_origin_loan
            SettleDueUseCase.CardPrefix -> R.string.budget_mov_origin_card
            else -> if (dueId != null) R.string.budget_mov_origin_recurring else R.string.budget_mov_origin_noipa
        },
    )
    val statusLabel = stringResource(
        when {
            dueId == null -> R.string.budget_mov_status_expected
            isPartial -> R.string.budget_mov_status_partial
            isOverdue -> R.string.budget_mov_status_overdue
            isIncome -> R.string.budget_mov_status_to_receive
            else -> R.string.budget_mov_status_to_pay
        },
    )
    val dateLabel = when {
        isOverdue -> stringResource(R.string.budget_overdue, shortDate(due.date))
        due.date == today -> stringResource(R.string.budget_today)
        else -> shortDate(due.date)
    }

    Surface(
        onClick = onClick,
        enabled = dueId != null,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isOverdue) 0.55f else 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accent),
            )
            Column(
                modifier = Modifier.weight(1f).padding(Spacing.S),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                val stack = shouldStackForAccessibility()
                if (stack) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(container),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(style.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entryTitle(due.description, due.category.name, style.label),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${stringResource(style.label)} · $originLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = signed(due.amountCents, due.category.type, hidden),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                            )
                            StatusPill(
                                text = statusLabel,
                                icon = if (isOverdue) Icons.Filled.ErrorOutline else Icons.Filled.Schedule,
                                contentColor = accent,
                                containerColor = container,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(container),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(style.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entryTitle(due.description, due.category.name, style.label),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stringResource(style.label)} · $originLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = signed(due.amountCents, due.category.type, hidden),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                            )
                            StatusPill(
                                text = statusLabel,
                                icon = if (isOverdue) Icons.Filled.ErrorOutline else Icons.Filled.Schedule,
                                contentColor = accent,
                                containerColor = container,
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    DetailChip(icon = Icons.Filled.CalendarToday, text = dateLabel, emphasized = isOverdue, accent = accent)
                    DetailChip(
                        icon = when {
                            source?.isCard == true -> Icons.Filled.CreditCard
                            source != null -> Icons.Filled.AccountBalance
                            else -> Icons.Filled.Warning
                        },
                        text = source?.name ?: stringResource(R.string.budget_mov_source_missing),
                    )
                    if (lease != null && lease.partialPaidCents > 0L) {
                        DetailChip(
                            icon = Icons.Filled.Payments,
                            text = stringResource(R.string.budget_lease_already_paid, money(lease.partialPaidCents, hidden)),
                        )
                    }
                    if (loan?.withheldFromPay == true) {
                        DetailChip(icon = Icons.AutoMirrored.Filled.ReceiptLong, text = stringResource(R.string.budget_mov_origin_noipa))
                    }
                    if (lease?.deductible730 == true) {
                        DetailChip(icon = Icons.AutoMirrored.Filled.ReceiptLong, text = stringResource(R.string.budget_mov_tag_730))
                    }
                }
                if (dueId != null && due.settleable) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!isCard && prefix != SettleDueUseCase.LoanPrefix) {
                            ExpressiveTextButton(onClick = onSkip) {
                                Text(stringResource(R.string.budget_due_skip))
                            }
                        }
                        ExpressiveFilledTonalButton(onClick = onQuickSettle) {
                            Text(stringResource(R.string.budget_mov_due_action_manage))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailedMovementCard(
    item: LedgerEntry,
    plan: FamilyPlan,
    hidden: Boolean,
    onClick: () -> Unit,
) {
    val entry = item.entry
    val isIncome = entry.type == MovementType.INCOME
    val accent = if (isIncome) MovementPalette.incomeAccent() else MovementPalette.expenseAccent()
    val container = if (isIncome) MovementPalette.incomeContainer() else MovementPalette.expenseContainer()
    val style = entry.category.style()
    val source = resolveEntrySource(entry.id, plan)
    val lowerNotes = entry.notes.lowercase()
    val is730 = Tax730Calculator.Tag730 in lowerNotes
    val isCash = Tax730Calculator.TagCash in lowerNotes
    val cleanNotes = entry.notes
        .replace(Tax730Calculator.Tag730, "", ignoreCase = true)
        .replace(Tax730Calculator.TagCash, "", ignoreCase = true)
        .trim()

    val originLabel = stringResource(
        when {
            item.origin == LedgerOrigin.NOIPA -> R.string.budget_mov_origin_noipa
            entry.id.startsWith("${SettleDueUseCase.LeasePrefix}:") -> R.string.budget_mov_origin_lease
            entry.id.startsWith("${SettleDueUseCase.LoanPrefix}:") -> R.string.budget_mov_origin_loan
            entry.id.startsWith("${SettleDueUseCase.CardPrefix}:") -> R.string.budget_mov_origin_card
            entry.recurring -> R.string.budget_mov_origin_recurring
            else -> R.string.budget_mov_origin_manual
        },
    )
    val statusLabel = stringResource(
        when {
            item.expected -> R.string.budget_mov_status_expected
            isIncome -> R.string.budget_mov_status_received
            else -> R.string.budget_mov_status_paid
        },
    )
    val memberName = if (plan.household.members.size >= 2) {
        val attrId = plan.household.entryAttributions[entry.id]?.memberId.orEmpty()
        plan.household.memberName(attrId)
    } else {
        ""
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accent.copy(alpha = if (item.expected) 0.55f else 1f)),
            )
            Column(
                modifier = Modifier.weight(1f).padding(Spacing.S),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                val stack = shouldStackForAccessibility()
                if (stack) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(container),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(style.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entryTitle(entry.description, entry.category.name, style.label),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${stringResource(style.label)} · $originLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = signed(entry.amountCents, entry.type, hidden),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                            )
                            StatusPill(
                                text = statusLabel,
                                icon = if (item.expected) Icons.Filled.Schedule else Icons.Filled.CheckCircle,
                                contentColor = accent,
                                containerColor = container,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(container),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(style.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entryTitle(entry.description, entry.category.name, style.label),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stringResource(style.label)} · $originLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = signed(entry.amountCents, entry.type, hidden),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                            )
                            StatusPill(
                                text = statusLabel,
                                icon = if (item.expected) Icons.Filled.Schedule else Icons.Filled.CheckCircle,
                                contentColor = accent,
                                containerColor = container,
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    DetailChip(icon = Icons.Filled.CalendarToday, text = shortDate(entry.date))
                    DetailChip(
                        icon = when {
                            isCash -> Icons.Filled.Payments
                            source?.isCard == true -> Icons.Filled.CreditCard
                            source != null -> Icons.Filled.AccountBalance
                            else -> Icons.Filled.Warning
                        },
                        text = when {
                            isCash && source == null -> stringResource(R.string.budget_mov_tag_cash)
                            source != null -> source.name
                            else -> stringResource(R.string.budget_mov_source_missing)
                        },
                    )
                    if (entry.recurring) {
                        DetailChip(icon = Icons.Filled.EventRepeat, text = stringResource(R.string.budget_mov_origin_recurring))
                    }
                    if (memberName.isNotBlank()) {
                        DetailChip(icon = Icons.Filled.Person, text = memberName)
                    }
                    if (is730) {
                        DetailChip(icon = Icons.AutoMirrored.Filled.ReceiptLong, text = stringResource(R.string.budget_mov_tag_730))
                    }
                    if (isCash && source != null) {
                        DetailChip(icon = Icons.Filled.Payments, text = stringResource(R.string.budget_mov_tag_cash))
                    }
                }
                if (cleanNotes.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Notes,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = cleanNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    icon: ImageVector,
    contentColor: Color,
    containerColor: Color,
) {
    SemanticStatusPill(
        text = text,
        icon = icon,
        contentColor = contentColor,
        containerColor = containerColor,
    )
}

@Composable
private fun DetailChip(
    icon: ImageVector,
    text: String,
    emphasized: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    AdaptiveDetailChip(
        icon = icon,
        text = text,
        emphasized = emphasized,
        accent = accent,
    )
}

private fun resolveEntrySource(entryId: String, plan: FamilyPlan): ResolvedSource? {
    val sourceId = plan.sources[entryId].orEmpty()
    return resolveSourceById(sourceId, plan)
}

private fun resolveDueSource(dueId: String?, plan: FamilyPlan): ResolvedSource? {
    if (dueId == null) return null
    val prefix = dueId.substringBefore(':', "")
    val rawId = dueId.substringAfter(':')
    val sourceId = when (prefix) {
        SettleDueUseCase.LeasePrefix -> plan.leases.firstOrNull { it.id == rawId }?.accountId.orEmpty()
        SettleDueUseCase.LoanPrefix -> plan.loans.firstOrNull { it.id == rawId }?.accountId.orEmpty()
        SettleDueUseCase.CardPrefix -> rawId
        else -> plan.items.firstOrNull { it.id == dueId }?.sourceId.orEmpty()
    }
    return resolveSourceById(sourceId, plan)
}

private fun resolveSourceById(sourceId: String, plan: FamilyPlan): ResolvedSource? {
    if (sourceId.isBlank()) return null
    plan.accounts.firstOrNull { it.id == sourceId }?.let { return ResolvedSource(it.name, isCard = false) }
    plan.cards.firstOrNull { it.id == sourceId }?.let { return ResolvedSource(it.name, isCard = true) }
    return null
}
