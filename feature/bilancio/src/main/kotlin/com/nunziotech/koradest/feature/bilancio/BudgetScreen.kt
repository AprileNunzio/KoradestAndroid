package com.nunziotech.koradest.feature.bilancio

import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.feature.bilancio.household.familySyncPage
import com.nunziotech.koradest.feature.bilancio.ui.LeasePaymentDialog
import com.nunziotech.koradest.feature.bilancio.ui.LimitDialog
import com.nunziotech.koradest.feature.bilancio.ui.MovementDueDialog
import com.nunziotech.koradest.feature.bilancio.ui.QuickEntryScreen
import com.nunziotech.koradest.feature.bilancio.ui.WalletFormScreen
import com.nunziotech.koradest.feature.bilancio.ui.accountsPage
import com.nunziotech.koradest.feature.bilancio.ui.analysisPage
import com.nunziotech.koradest.feature.bilancio.ui.debtsPage
import com.nunziotech.koradest.feature.bilancio.ui.leaseDetail
import com.nunziotech.koradest.feature.bilancio.ui.loanDetail
import com.nunziotech.koradest.feature.bilancio.ui.movementsPage
import com.nunziotech.koradest.feature.bilancio.ui.planPage
import com.nunziotech.koradest.feature.bilancio.ui.todayPage
import com.nunziotech.koradest.feature.bilancio.wealth.wealthPage

private val FabClearance = 96.dp

@Composable
fun BudgetRoute(modifier: Modifier = Modifier, viewModel: BudgetViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BudgetScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun BudgetScreen(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    Feedback(state, snackbar, onEvent)
    val draft = state.draft
    val form = state.form
    val loan = state.loans.firstOrNull { it.loan.id == state.openLoanId }
    val lease = state.plan.leases.firstOrNull { it.id == state.openLeaseId }
    if (form != null) {
        WalletFormScreen(form, state.plan.accounts, snackbar, onEvent, modifier)
    } else if (draft != null) {
        QuickEntryScreen(draft, state.today, state.plan, snackbar, onEvent, modifier)
    } else if (lease != null) {
        BackHandler { onEvent(BudgetEvent.LeaseOpened(null)) }
        ScreenScaffold(
            title = lease.name,
            modifier = modifier,
            onBack = { onEvent(BudgetEvent.LeaseOpened(null)) },
            snackbarHostState = snackbar,
            actions = {
                AmountsToggleAction(
                    hidden = state.amountsHidden,
                    onToggle = { onEvent(BudgetEvent.AmountsToggled) },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(Spacing.S),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) { leaseDetail(lease, state, onEvent) }
        }
    } else if (loan != null) {
        BackHandler { onEvent(BudgetEvent.LoanOpened(null)) }
        ScreenScaffold(
            title = loan.loan.name,
            modifier = modifier,
            onBack = { onEvent(BudgetEvent.LoanOpened(null)) },
            snackbarHostState = snackbar,
            actions = {
                AmountsToggleAction(
                    hidden = state.amountsHidden,
                    onToggle = { onEvent(BudgetEvent.AmountsToggled) },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(Spacing.S),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) { loanDetail(loan, state.amountsHidden, onEvent) }
        }
    } else {
        Pages(state, snackbar, onEvent, modifier)
    }
    if (state.deletePrompt) {
        ConfirmDialog(
            title = stringResource(R.string.budget_delete_title),
            message = stringResource(R.string.budget_delete_message),
            onConfirm = { onEvent(BudgetEvent.DeleteConfirmed) },
            onDismiss = { onEvent(BudgetEvent.DeleteDismissed) },
        )
    }
    state.limitEditor?.let { category ->
        LimitDialog(
            category = category,
            current = state.plan.limits.firstOrNull { it.category == category }?.monthlyCents ?: 0L,
            onSave = { onEvent(BudgetEvent.LimitSaved(it)) },
            onDismiss = { onEvent(BudgetEvent.LimitDismissed) },
        )
    }
}

@Composable
private fun AmountsToggleAction(hidden: Boolean, onToggle: () -> Unit) {
    ExpressiveIconButton(onClick = onToggle) {
        Icon(
            imageVector = if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
            contentDescription = stringResource(
                if (hidden) R.string.budget_show_amounts else R.string.budget_hide_amounts,
            ),
        )
    }
}

@Composable
private fun Feedback(state: BudgetUiState, snackbar: SnackbarHostState, onEvent: (BudgetEvent) -> Unit) {
    val failure = state.failure?.message()
    val csv = state.csvImported?.let {
        if (it == 0) stringResource(R.string.budget_csv_empty)
        else androidx.compose.ui.res.pluralStringResource(R.plurals.budget_csv_imported, it, it)
    }
    val notice = state.notice?.let {
        stringResource(
            when (it) {
                BudgetNotice.SAVED -> R.string.budget_notice_saved
                BudgetNotice.DELETED -> R.string.budget_notice_deleted
                BudgetNotice.SETTLED -> R.string.budget_notice_settled
                BudgetNotice.FROM_NOIPA -> R.string.budget_notice_noipa
                BudgetNotice.ACCOUNT_IN_USE -> R.string.budget_notice_account_in_use
                BudgetNotice.SYNCED -> R.string.budget_notice_synced
                BudgetNotice.PAIRED -> R.string.budget_notice_paired
                BudgetNotice.CONFLICT_RESOLVED -> R.string.budget_notice_conflict_resolved
            },
        )
    }
    LaunchedEffect(failure, notice, csv) {
        val text = failure ?: csv ?: notice ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        onEvent(BudgetEvent.FeedbackShown)
    }
}

private fun BudgetTab.label(): Int = when (this) {
    BudgetTab.TODAY -> R.string.budget_tab_today
    BudgetTab.MOVEMENTS -> R.string.budget_tab_movements
    BudgetTab.WEALTH -> R.string.budget_tab_wealth
    BudgetTab.ACCOUNTS -> R.string.budget_tab_accounts
    BudgetTab.DEBTS -> R.string.budget_tab_debts
    BudgetTab.ANALYSIS -> R.string.budget_tab_analysis
    BudgetTab.PLAN -> R.string.budget_tab_plan
    BudgetTab.FAMILY_SYNC -> R.string.budget_tab_family_sync
}

@Composable
private fun Pages(state: BudgetUiState, snackbar: SnackbarHostState, onEvent: (BudgetEvent) -> Unit, modifier: Modifier) {
    val saved = rememberSaveableStateHolder()
    var selectedDue by remember { mutableStateOf<DueItem?>(null) }
    var splitLease by remember { mutableStateOf<Lease?>(null) }
    val csvPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        onEvent(BudgetEvent.CsvChosen(uri?.toString()))
    }
    BackHandler(enabled = state.tab != BudgetTab.TODAY) { onEvent(BudgetEvent.TabSelected(BudgetTab.TODAY)) }
    ScreenScaffold(
        title = stringResource(if (state.plan.household.mode == HouseholdMode.SINGLE) R.string.budget_title_personal else R.string.budget_title),
        modifier = modifier,
        snackbarHostState = snackbar,
        actions = {
            if (!state.loading) {
                AmountsToggleAction(
                    hidden = state.amountsHidden,
                    onToggle = { onEvent(BudgetEvent.AmountsToggled) },
                )
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    PrimaryScrollableTabRow(selectedTabIndex = state.tab.ordinal, edgePadding = Spacing.Xs) {
                        BudgetTab.entries.forEach { tab ->
                            Tab(
                                selected = tab == state.tab,
                                onClick = { onEvent(BudgetEvent.TabSelected(tab)) },
                                text = { Text(stringResource(tab.label()), maxLines = 1) },
                            )
                        }
                    }
                    AnimatedContent(
                        targetState = state.tab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.weight(1f),
                        label = "budget-tab",
                    ) { tab ->
                        saved.SaveableStateProvider(tab.name) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = Dimensions.ContentMaxWidth),
                                    contentPadding = PaddingValues(
                                        start = Spacing.S, end = Spacing.S, top = Spacing.Xs, bottom = FabClearance,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                                ) {
                                    item(key = "guide") {
                                        GuideCard(
                                            when (tab) {
                                                BudgetTab.TODAY -> Guides.TODAY
                                                BudgetTab.MOVEMENTS -> Guides.MOVEMENTS
                                                BudgetTab.WEALTH -> Guides.WEALTH
                                                BudgetTab.ACCOUNTS -> Guides.ACCOUNTS
                                                BudgetTab.DEBTS -> Guides.DEBTS
                                                BudgetTab.ANALYSIS -> Guides.ANALYSIS
                                                BudgetTab.PLAN -> Guides.PLAN
                                                BudgetTab.FAMILY_SYNC -> Guides.FAMILY_SYNC
                                            },
                                        )
                                    }
                                    when (tab) {
                                        BudgetTab.TODAY -> todayPage(state, onEvent)
                                        BudgetTab.MOVEMENTS -> movementsPage(
                                            state = state,
                                            onEvent = onEvent,
                                            onImportCsv = {
                                                csvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                                            },
                                            onOpenDue = { due -> selectedDue = due },
                                        )
                                        BudgetTab.WEALTH -> wealthPage(state, onEvent)
                                        BudgetTab.ACCOUNTS -> accountsPage(state, onEvent)
                                        BudgetTab.DEBTS -> debtsPage(state, onEvent)
                                        BudgetTab.ANALYSIS -> analysisPage(state, onEvent)
                                        BudgetTab.PLAN -> planPage(state, onEvent)
                                        BudgetTab.FAMILY_SYNC -> familySyncPage(state, onEvent)
                                    }
                                }
                            }
                        }
                    }
                }
                if (state.tab !in setOf(BudgetTab.TODAY, BudgetTab.WEALTH, BudgetTab.ACCOUNTS, BudgetTab.DEBTS, BudgetTab.FAMILY_SYNC)) {
                    ExtendedFloatingActionButton(
                        onClick = { onEvent(BudgetEvent.NewEntry(MovementType.EXPENSE)) },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.budget_add)) },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(Spacing.M),
                    )
                }
            }
        }
    }
    selectedDue?.let { due ->
        MovementDueDialog(
            due = due,
            plan = state.plan,
            today = state.today,
            amountsHidden = state.amountsHidden,
            onSettleWithSource = { dueId, sourceId ->
                selectedDue = null
                onEvent(BudgetEvent.SettleWithSource(dueId, sourceId))
            },
            onSkip = { dueId ->
                selectedDue = null
                onEvent(BudgetEvent.SkipDue(dueId))
            },
            onSplitLease = { lease ->
                selectedDue = null
                splitLease = lease
            },
            onOpenContractEdit = { dueId ->
                selectedDue = null
                onEvent(BudgetEvent.EditPlanned(dueId))
            },
            onDismiss = { selectedDue = null },
        )
    }
    splitLease?.let { lease ->
        LeasePaymentDialog(
            lease = lease,
            plan = state.plan,
            onConfirm = { parts ->
                splitLease = null
                onEvent(BudgetEvent.SettleParts("${SettleDueUseCase.LeasePrefix}:${lease.id}", parts))
            },
            onSkip = {
                splitLease = null
                onEvent(BudgetEvent.SkipDue("${SettleDueUseCase.LeasePrefix}:${lease.id}"))
            },
            onDismiss = { splitLease = null },
        )
    }
}
