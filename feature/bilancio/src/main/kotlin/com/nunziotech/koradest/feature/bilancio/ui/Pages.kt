package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.countingCents
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.calc.LedgerEntry
import com.nunziotech.koradest.core.domain.calc.LedgerOrigin
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetTab
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.R
import java.time.LocalDate
import java.time.YearMonth

private const val UpcomingShown = 5
private val BigButton = 72.dp

internal fun money(cents: Long, hidden: Boolean): String = if (hidden) HiddenAmount else MoneyFormatter.format(cents)

internal fun signed(cents: Long, type: MovementType, hidden: Boolean = false): String =
    if (hidden) HiddenAmount else (if (type == MovementType.INCOME) "+" else "−") + MoneyFormatter.format(cents)

@Composable
internal fun entryTitle(description: String, categoryName: String, label: Int): String =
    if (description == categoryName) stringResource(label) else description

internal fun LazyListScope.todayPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val picture = state.picture ?: return
    val current = picture.month == YearMonth.from(state.today)
    if (!current) {
        item(key = "back-to-today") {
            ExpressiveFilledTonalButton(
                onClick = { onEvent(BudgetEvent.MonthShifted(monthsBetween(picture.month, state.today))) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.budget_back_to_current)) }
        }
    }
    val excludedLiquidity = state.wallet?.takeIf { it.accounts.isNotEmpty() }?.excludedLiquidCents ?: 0L
    item(key = "sync-loading") {
        val sync = com.nunziotech.koradest.core.designsystem.rich.LocalNoipaSyncProgress.current
        if (sync.isLoadingPayments) {
            com.nunziotech.koradest.core.designsystem.rich.SectionLoadingCard(
                title = stringResource(R.string.budget_sync_loading_title),
                detail = stringResource(R.string.budget_sync_loading_detail),
            )
        }
    }
    item(key = "hero") { Hero(picture, current, excludedLiquidity, state.amountsHidden) }
    item(key = "actions") { QuickActions(onEvent) }
    item(key = "detail-toggle") { HomeDetailToggle(state.homeDetailed, onEvent, Modifier.appear(2)) }
    if (state.homeDetailed && current && (picture.expectedCents > 0L || picture.toPayCents > 0L)) {
        item(key = "real-vs-projected") { RealVsProjectedCard(picture, state.amountsHidden) }
    }
    state.spendingStats
        ?.takeIf { state.homeDetailed && it.totalRecommendedReserveCents > 0L }
        ?.let { stats ->
            item(key = "seasonal-reserve") { SeasonalReserveCard(stats, picture, state.amountsHidden) }
        }
    if (state.noipaToRecord.isNotEmpty()) {
        item(key = "noipa-credits-title") {
            GroupTitle(stringResource(R.string.budget_noipa_to_record), Modifier.semantics { heading() })
        }
        val credits = state.noipaToRecord.take(3)
        items(credits.size, key = { "noipa-rec-${credits[it].sourceId}" }) { index ->
            val proposal = credits[index]
            ListRow(
                icon = Icons.Filled.AccountBalanceWallet,
                accent = Accent.PRIMARY,
                title = proposal.description,
                subtitle = "${shortDate(proposal.date)} · ${signed(proposal.amountCents, MovementType.INCOME, state.amountsHidden)}",
                onClick = { onEvent(BudgetEvent.RecordNoipa(proposal.sourceId)) },
                stackTrailingOnLargeFont = true,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs), verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveFilledTonalButton(onClick = { onEvent(BudgetEvent.RecordNoipa(proposal.sourceId)) }) {
                            Text(stringResource(R.string.budget_noipa_record_action))
                        }
                        androidx.compose.material3.TextButton(
                            onClick = { onEvent(BudgetEvent.DismissNoipa(proposal.sourceId)) },
                        ) {
                            Text(stringResource(R.string.budget_noipa_ignore_action))
                        }
                    }
                },
            )
        }
    }
    if (state.ignoredNoipaCredits.isNotEmpty()) {
        item(key = "noipa-ignored-panel") {
            IgnoredNoipaCreditsPanel(
                ignored = state.ignoredNoipaCredits,
                hidden = state.amountsHidden,
                onEvent = onEvent,
            )
        }
    }
    if (state.upcoming.isNotEmpty()) {
        item(key = "upcoming-title") {
            GroupTitle(stringResource(R.string.budget_upcoming), Modifier.semantics { heading() })
        }
        val shown = state.upcoming.take(UpcomingShown)
        items(shown.size, key = { "due-$it" }) { index -> DueRow(shown[index], state.today, state.amountsHidden, onEvent) }
        if (state.upcoming.size > UpcomingShown) {
            item(key = "upcoming-more") {
                ExpressiveFilledTonalButton(
                    onClick = { onEvent(BudgetEvent.TabSelected(BudgetTab.PLAN)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.budget_see_plan)) }
            }
        }
    }
    state.advice.firstOrNull()?.let { advice ->
        item(key = "advice-title") { GroupTitle(stringResource(R.string.budget_mentor), Modifier.semantics { heading() }) }
        item(key = "advice") { BudgetAdviceCard(advice, state.amountsHidden, Modifier.appear(3)) }
    }
}

private fun monthsBetween(shown: YearMonth, today: LocalDate): Long {
    val current = YearMonth.from(today)
    return (current.year - shown.year) * 12L + (current.monthValue - shown.monthValue)
}

@Composable
private fun Hero(picture: MonthPicture, current: Boolean, excludedLiquidity: Long, hidden: Boolean) {
    val short = picture.availableCents < 0L
    GradientCard(
        colors = if (short) Gradients.Sunset else Gradients.Hero,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.AccountBalanceWallet,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                GlassBadge(Icons.Filled.AccountBalanceWallet)
                Text(
                    text = stringResource(
                        when {
                            short -> R.string.budget_missing_in
                            current -> R.string.budget_real_available_in
                            else -> R.string.budget_available_in
                        },
                        monthTitle(picture.month),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = OnGradient,
                )
            }
            val shown = countingCents(kotlin.math.abs(picture.availableCents))
            FittedSingleLineText(
                text = if (hidden) HiddenAmount else MoneyFormatter.format(shown),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = OnGradient,
            )
            if (current && !short) {
                GlassPill(
                    pluralStringResource(R.plurals.budget_per_day, picture.remainingDays, money(picture.dailyCents, hidden), picture.remainingDays),
                    icon = Icons.Filled.Schedule,
                )
            }
            if (current && picture.accountBased) {
                GlassPill(
                    stringResource(R.string.budget_hero_liquid, money(picture.accountsPoolCents, hidden)),
                    icon = Icons.Filled.AccountBalance,
                )
                if (picture.includedCardExpenseCents > 0L) {
                    GlassPill(
                        stringResource(R.string.budget_hero_cards_included, money(picture.includedCardExpenseCents, hidden)),
                        icon = Icons.Filled.ArrowUpward,
                    )
                }
                if (excludedLiquidity > 0L) {
                    GlassPill(
                        stringResource(R.string.budget_hero_excluded, money(excludedLiquidity, hidden)),
                        icon = Icons.Filled.AccountBalance,
                    )
                }
            }
            if (picture.expectedCents > 0L) {
                val forecastText = picture.nextExpectedIncomeDate?.let { date ->
                    stringResource(
                        R.string.budget_hero_forecast_with_date,
                        money(picture.expectedCents, hidden),
                        shortDate(date),
                        money(picture.projectedEndOfMonthCents, hidden),
                    )
                } ?: stringResource(
                    R.string.budget_hero_forecast,
                    money(picture.expectedCents, hidden),
                    money(picture.projectedEndOfMonthCents, hidden),
                )
                GlassPill(forecastText, icon = Icons.Filled.Schedule)
            }
            GlassPill(
                stringResource(R.string.budget_hero_income, money(picture.receivedCents, hidden)),
                icon = Icons.Filled.ArrowDownward,
            )
            GlassPill(
                stringResource(R.string.budget_hero_expense, money(picture.spentCents + picture.toPayCents, hidden)),
                icon = Icons.Filled.ArrowUpward,
            )
            Text(
                stringResource(
                    if (current && picture.accountBased) R.string.budget_hero_explain_accounts else R.string.budget_hero_explain,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = OnGradient,
            )
        }
    }
}

@Composable
private fun QuickActions(onEvent: (BudgetEvent) -> Unit) {
    ResponsiveRowOrColumn(
        first = { itemModifier ->
            Button(
                onClick = { onEvent(BudgetEvent.NewEntry(MovementType.EXPENSE)) },
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(containerColor = Gradients.Berry.last(), contentColor = OnGradient),
                modifier = itemModifier.heightIn(min = BigButton).appear(1),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.budget_add_expense), style = MaterialTheme.typography.titleMedium)
            }
        },
        second = { itemModifier ->
            Button(
                onClick = { onEvent(BudgetEvent.NewEntry(MovementType.INCOME)) },
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(containerColor = Gradients.Emerald.last(), contentColor = OnGradient),
                modifier = itemModifier.heightIn(min = BigButton).appear(2),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.budget_add_income), style = MaterialTheme.typography.titleMedium)
            }
        },
    )
}

@Composable
internal fun DueRow(due: DueItem, today: LocalDate, hidden: Boolean, onEvent: (BudgetEvent) -> Unit) {
    val style = due.category.style()
    val income = due.category.type == MovementType.INCOME
    val whenText = when {
        due.date.isBefore(today) -> stringResource(R.string.budget_overdue, shortDate(due.date))
        due.date == today -> stringResource(R.string.budget_today)
        else -> shortDate(due.date)
    }
    ListRow(
        icon = style.icon,
        accent = if (income) Accent.PRIMARY else Accent.TERTIARY,
        title = entryTitle(due.description, due.category.name, style.label),
        highlight = whenText,
        subtitle = signed(due.amountCents, due.category.type, hidden),
        onClick = due.plannedId?.let { id -> { onEvent(BudgetEvent.EditPlanned(id)) } },
        stackTrailingOnLargeFont = true,
    ) {
        val id = due.plannedId
        if (id != null && due.settleable) {
            Column(horizontalAlignment = Alignment.End) {
                ExpressiveFilledTonalButton(onClick = { onEvent(BudgetEvent.Settle(id)) }) {
                    Text(stringResource(if (income) R.string.budget_mark_received else R.string.budget_mark_paid))
                }
                val skippable = !id.startsWith("loan:") && !id.startsWith("card:")
                if (skippable) {
                    com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton(
                        onClick = { onEvent(BudgetEvent.SkipDue(id)) },
                    ) { Text(stringResource(R.string.budget_due_skip)) }
                }
            }
        } else if (id == null) {
            Pill(stringResource(R.string.budget_expected), Accent.PRIMARY)
        }
    }
}

@Composable
internal fun MonthSelector(month: YearMonth, onEvent: (BudgetEvent) -> Unit) {
    SurfaceCard {
        Row(modifier = Modifier.padding(Spacing.Xs), verticalAlignment = Alignment.CenterVertically) {
            ExpressiveIconButton(onClick = { onEvent(BudgetEvent.MonthShifted(-1)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.budget_previous_month))
            }
            Text(
                monthTitle(month),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).padding(horizontal = Spacing.S),
            )
            ExpressiveIconButton(onClick = { onEvent(BudgetEvent.MonthShifted(1)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.budget_next_month))
            }
        }
    }
}

internal fun LazyListScope.movementsPage(
    state: BudgetUiState,
    onEvent: (BudgetEvent) -> Unit,
    onImportCsv: () -> Unit,
) {
    item(key = "month") { MonthSelector(state.month, onEvent) }
    item(key = "search") {
        androidx.compose.material3.OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { onEvent(BudgetEvent.SearchChanged(it)) },
            label = { Text(stringResource(R.string.budget_search_movements)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    item(key = "import-csv") {
        ExpressiveFilledTonalButton(
            onClick = onImportCsv,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.budget_import_csv))
        }
    }
    item(key = "filter") {
        ChoiceChips(
            options = listOf(null, MovementType.EXPENSE, MovementType.INCOME),
            selected = state.filter,
            label = {
                stringResource(
                    when (it) {
                        null -> R.string.budget_all
                        MovementType.EXPENSE -> R.string.budget_expenses
                        MovementType.INCOME -> R.string.budget_incomes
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
    val monthDues = state.monthDues.filter { state.filter == null || it.category.type == state.filter }
    if (monthDues.isNotEmpty()) {
        item(key = "month-dues-title") {
            GroupTitle(stringResource(R.string.budget_month_dues), Modifier.semantics { heading() })
        }
        items(monthDues.size, key = { "month-due-$it-${monthDues[it].plannedId}-${monthDues[it].date}" }) { index ->
            DueRow(monthDues[index], state.today, state.amountsHidden, onEvent)
        }
    }
    val entries = state.monthEntries
    if (entries.isEmpty() && monthDues.isEmpty()) {
        item(key = "empty") { Explanation(stringResource(R.string.budget_no_movements)) }
    }
    entries.groupBy { it.entry.date }.forEach { (date, ofDay) ->
        item(key = "day-$date") {
            GroupTitle(shortDate(date), trailing = dayTotal(ofDay, state.amountsHidden))
        }
        items(ofDay.size, key = { "entry-${ofDay[it].entry.id}" }) { index ->
            val entry = ofDay[index]
            val memberName = if (state.plan.household.members.size >= 2) {
                val attrId = state.plan.household.entryAttributions[entry.entry.id]?.memberId.orEmpty()
                state.plan.household.memberName(attrId)
            } else {
                ""
            }
            MovementRow(entry, memberName, state.amountsHidden, onEvent)
        }
    }
}

private fun dayTotal(entries: List<LedgerEntry>, hidden: Boolean): String {
    if (hidden) return HiddenAmount
    val total = entries.sumOf { it.entry.signedAmountCents }
    return (if (total > 0L) "+" else "") + MoneyFormatter.format(total)
}

@Composable
private fun MovementRow(item: LedgerEntry, memberName: String, hidden: Boolean, onEvent: (BudgetEvent) -> Unit) {
    val entry = item.entry
    val style = entry.category.style()
    val category = stringResource(style.label)
    ListRow(
        icon = style.icon,
        accent = if (entry.type == MovementType.INCOME) Accent.PRIMARY else Accent.SECONDARY,
        title = entryTitle(entry.description, entry.category.name, style.label),
        highlight = when {
            item.origin == LedgerOrigin.NOIPA && item.expected -> stringResource(R.string.budget_from_noipa_expected)
            item.origin == LedgerOrigin.NOIPA -> stringResource(R.string.budget_from_noipa)
            item.expected -> stringResource(R.string.budget_expected)
            else -> null
        },
        subtitle = if (memberName.isNotBlank()) "$category · $memberName" else category,
        onClick = { onEvent(BudgetEvent.EditEntry(entry.id)) },
    ) {
        Text(signed(entry.amountCents, entry.type, hidden), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun IgnoredNoipaCreditsPanel(
    ignored: List<com.nunziotech.koradest.core.domain.calc.NoipaCreditProposal>,
    hidden: Boolean,
    onEvent: (BudgetEvent) -> Unit,
) {
    val expanded = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        androidx.compose.material3.OutlinedButton(
            onClick = { expanded.value = !expanded.value },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (expanded.value) {
                    stringResource(R.string.budget_noipa_ignored_hide)
                } else {
                    pluralStringResource(R.plurals.budget_noipa_ignored_show, ignored.size, ignored.size)
                },
            )
        }
        androidx.compose.animation.AnimatedVisibility(visible = expanded.value) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                ignored.forEach { proposal ->
                    ListRow(
                        icon = Icons.Filled.AccountBalanceWallet,
                        accent = Accent.SECONDARY,
                        title = proposal.description,
                        subtitle = "${shortDate(proposal.date)} · ${signed(proposal.amountCents, MovementType.INCOME, hidden)}",
                        stackTrailingOnLargeFont = true,
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs), verticalAlignment = Alignment.CenterVertically) {
                                ExpressiveFilledTonalButton(onClick = { onEvent(BudgetEvent.RecordNoipa(proposal.sourceId)) }) {
                                    Text(stringResource(R.string.budget_noipa_record_action))
                                }
                                androidx.compose.material3.TextButton(
                                    onClick = { onEvent(BudgetEvent.RestoreIgnoredNoipa(proposal.sourceId)) },
                                ) {
                                    Text(stringResource(R.string.budget_noipa_restore_action))
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
