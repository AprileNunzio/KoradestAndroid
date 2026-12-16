package com.nunziotech.koradest.feature.bilancio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Frequency
import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.SplitRule
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.DraftTarget
import com.nunziotech.koradest.feature.bilancio.EntryDraft
import com.nunziotech.koradest.feature.bilancio.R
import java.time.LocalDate

private val TileWidth = 108.dp
private val KeyHeight = 56.dp
private val KeyRows = listOf("123", "456", "789", "${EntryDraft.Separator}0${EntryDraft.Erase}")
private val QuickAmountsEuros = listOf(5, 10, 20, 50, 100)

@Composable
internal fun QuickEntryScreen(
    draft: EntryDraft,
    today: LocalDate,
    plan: FamilyPlan,
    snackbar: SnackbarHostState,
    onEvent: (BudgetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onEvent(BudgetEvent.DraftDismissed) }
    val change: (EntryDraft) -> Unit = { onEvent(BudgetEvent.DraftChanged(it)) }
    val title = when {
        !draft.isNew -> R.string.budget_edit
        draft.target == DraftTarget.PLANNED -> R.string.budget_new_recurring
        draft.type == MovementType.INCOME -> R.string.budget_new_income
        else -> R.string.budget_new_expense
    }
    var showAdvanced by rememberSaveable(draft.id) {
        mutableStateOf(!draft.isNew || draft.target == DraftTarget.PLANNED)
    }
    ScreenScaffold(
        title = stringResource(title),
        modifier = modifier,
        onBack = { onEvent(BudgetEvent.DraftDismissed) },
        snackbarHostState = snackbar,
        actions = {
            if (!draft.isNew) {
                IconButton(onClick = { onEvent(BudgetEvent.DeleteRequested) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                TypeSwitch(draft.type) { type ->
                    val keeps = plan.accounts.any { it.id == draft.sourceId }
                    change(draft.copy(type = type, category = null, sourceId = if (keeps) draft.sourceId else ""))
                }
                AmountDisplay(draft)
                QuickAmountRow(
                    selected = draft.amount.toIntOrNull(),
                    onPick = { euros -> change(draft.copy(amount = euros.toString())) },
                )
                Keypad { change(draft.press(it)) }
                Text(stringResource(R.string.budget_pick_category), style = MaterialTheme.typography.titleMedium)
                CategoryGrid(draft.type, draft.category) { change(draft.copy(category = it)) }
                Source(draft, plan, change)
                MemberAttributionSection(draft, plan, change)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimensions.MinTouchTarget)
                        .clickable { showAdvanced = !showAdvanced }
                        .padding(vertical = Spacing.Xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.budget_advanced_options),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                        When(draft, today, change)
                        OutlinedTextField(
                            value = draft.note,
                            onValueChange = { change(draft.copy(note = it.take(NoteLength))) },
                            label = { Text(stringResource(R.string.budget_note)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (draft.type == MovementType.EXPENSE && draft.target == DraftTarget.ENTRY) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.budget_deductible_730),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                androidx.compose.material3.Switch(
                                    checked = draft.deductible730,
                                    onCheckedChange = { change(draft.copy(deductible730 = it)) },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.budget_cash_payment_730),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                androidx.compose.material3.Switch(
                                    checked = draft.cashPayment,
                                    onCheckedChange = { change(draft.copy(cashPayment = it)) },
                                )
                            }
                        }
                    }
                }
            }
            SaveBar(draft.isReady) { onEvent(BudgetEvent.SaveDraft) }
        }
    }
}

@Composable
private fun QuickAmountRow(selected: Int?, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        Text(
            text = stringResource(R.string.budget_quick_amounts),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ChoiceChips(
            options = QuickAmountsEuros,
            selected = selected,
            label = { "$it €" },
            onSelected = { it?.let(onPick) },
        )
    }
}

@Composable
private fun SaveBar(ready: Boolean, onSave: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            if (!ready) {
                Text(
                    stringResource(R.string.budget_save_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onSave, enabled = ready, modifier = Modifier.fillMaxWidth().heightIn(min = KeyHeight)) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.budget_save))
            }
        }
    }
}

private const val NoteLength = 80

@Composable
private fun TypeSwitch(selected: MovementType, onSelected: (MovementType) -> Unit) {
    val options = listOf(MovementType.EXPENSE, MovementType.INCOME)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, type ->
            SegmentedButton(
                selected = type == selected,
                onClick = { if (type != selected) onSelected(type) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Text(
                    text = stringResource(if (type == MovementType.INCOME) R.string.budget_income else R.string.budget_expense),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AmountDisplay(draft: EntryDraft) {
    val colors = if (draft.type == MovementType.INCOME) Gradients.Emerald else Gradients.Berry
    GradientCard(colors = colors) {
        FittedSingleLineText(
            text = draft.amount.ifEmpty { "0" } + " €",
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.ExtraBold,
            color = OnGradient,
            textAlign = TextAlign.Center,
            minFontSize = 20.sp,
            modifier = Modifier.fillMaxWidth().padding(Spacing.L),
        )
    }
}

@Composable
private fun Keypad(onKey: (Char) -> Unit) {
    val erase = stringResource(R.string.budget_erase)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        KeyRows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                row.forEach { key ->
                    FilledTonalButton(
                        onClick = { onKey(key) },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = KeyHeight)
                            .semantics { if (key == EntryDraft.Erase) contentDescription = erase },
                    ) {
                        if (key == EntryDraft.Erase) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null)
                        } else {
                            Text(key.toString(), style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryGrid(type: MovementType, selected: BudgetCategory?, onSelected: (BudgetCategory) -> Unit) {
    val tileWidth = TileWidth * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        BudgetCategory.entries.filter { it.type == type }.forEach { category ->
            val style = category.style()
            val chosen = category == selected
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .width(tileWidth)
                    .selectable(selected = chosen, role = Role.RadioButton, onClick = { onSelected(category) }),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.Xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Surface(shape = MaterialTheme.shapes.large, color = style.gradient.last()) {
                        Icon(
                            style.icon,
                            contentDescription = null,
                            tint = OnGradient,
                            modifier = Modifier.background(Brush.linearGradient(style.gradient)).padding(Spacing.S),
                        )
                    }
                    Text(
                        stringResource(style.label),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun Source(draft: EntryDraft, plan: FamilyPlan, change: (EntryDraft) -> Unit) {
    if (plan.accounts.isEmpty()) return
    val expense = draft.type == MovementType.EXPENSE
    val allowCards = expense || draft.category == BudgetCategory.REFUND
    val names = plan.accounts.associate { it.id to it.name } +
        if (allowCards) plan.cards.associate { it.id to it.name } else emptyMap()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        Text(
            stringResource(if (expense) R.string.budget_paid_with else R.string.budget_received_on),
            style = MaterialTheme.typography.titleMedium,
        )
        ChoiceChips(
            options = listOf("") + names.keys,
            selected = draft.sourceId,
            label = { names[it] ?: stringResource(R.string.budget_no_account) },
            onSelected = { change(draft.copy(sourceId = it)) },
        )
    }
}

private fun Frequency.label(): Int = when (this) {
    Frequency.ONCE -> R.string.budget_freq_once
    Frequency.WEEKLY -> R.string.budget_freq_weekly
    Frequency.MONTHLY -> R.string.budget_freq_monthly
    Frequency.BIMONTHLY -> R.string.budget_freq_bimonthly
    Frequency.QUARTERLY -> R.string.budget_freq_quarterly
    Frequency.SEMIANNUAL -> R.string.budget_freq_semiannual
    Frequency.ANNUAL -> R.string.budget_freq_annual
}

@Composable
private fun When(draft: EntryDraft, today: LocalDate, change: (EntryDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        ChoiceChips(
            options = listOf(today, today.minusDays(1), today.plusDays(1)),
            selected = draft.date,
            label = {
                stringResource(
                    when (it) {
                        today -> R.string.budget_today
                        today.minusDays(1) -> R.string.budget_yesterday
                        else -> R.string.budget_tomorrow
                    },
                )
            },
            onSelected = { change(draft.copy(date = it)) },
        )
        DateField(
            value = draft.date,
            onValueChange = { change(draft.copy(date = it)) },
            label = stringResource(R.string.budget_date),
            modifier = Modifier.fillMaxWidth(),
        )
        if (draft.isNew || draft.target == DraftTarget.PLANNED) {
            Text(stringResource(R.string.budget_repeat), style = MaterialTheme.typography.titleMedium)
            ChoiceChips(
                options = Frequency.entries.filter { draft.target == DraftTarget.ENTRY || it != Frequency.ONCE },
                selected = draft.frequency,
                label = { stringResource(it.label()) },
                onSelected = { change(draft.copy(frequency = it)) },
            )
        }
    }
}

@Composable
private fun MemberAttributionSection(draft: EntryDraft, plan: FamilyPlan, change: (EntryDraft) -> Unit) {
    val members = plan.household.members
    if (members.size < 2 || draft.target != DraftTarget.ENTRY) return
    val expense = draft.type == MovementType.EXPENSE
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        Text(
            stringResource(if (expense) R.string.household_entry_paid_by else R.string.household_entry_received_by),
            style = MaterialTheme.typography.titleMedium,
        )
        ChoiceChips(
            options = members.map { it.id },
            selected = draft.memberId.ifBlank { members.first().id },
            label = { id -> members.firstOrNull { it.id == id }?.name.orEmpty() },
            onSelected = { id -> change(draft.copy(memberId = id, paidByMemberId = id)) },
        )
        if (expense && plan.household.mode == HouseholdMode.SPLIT_EXPENSES) {
            Text(stringResource(R.string.household_split_rule_title), style = MaterialTheme.typography.titleMedium)
            ChoiceChips(
                options = listOf(
                    SplitRule.EQUAL_50_50,
                    SplitRule.PROPORTIONAL_INCOME,
                    SplitRule.CUSTOM_PERCENT,
                    SplitRule.PERSONAL_100,
                ),
                selected = draft.splitRule,
                label = { rule ->
                    stringResource(
                        when (rule) {
                            SplitRule.EQUAL_50_50 -> R.string.household_split_equal
                            SplitRule.PROPORTIONAL_INCOME -> R.string.household_split_proportional
                            SplitRule.CUSTOM_PERCENT -> R.string.household_split_custom
                            SplitRule.PERSONAL_100 -> R.string.household_split_personal
                        },
                    )
                },
                onSelected = { change(draft.copy(splitRule = it)) },
            )
            if (draft.splitRule == SplitRule.CUSTOM_PERCENT) {
                Text(stringResource(R.string.household_split_custom_share), style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = listOf(2_000, 3_000, 4_000, 5_000, 6_000, 7_000, 8_000),
                    selected = draft.ownerShareBps,
                    label = { bps -> "${bps / 100}%" },
                    onSelected = { bps -> change(draft.copy(ownerShareBps = bps)) },
                )
            }
        }
    }
}
