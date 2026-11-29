package com.nunziotech.koradest.feature.bilancio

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.feature.bilancio.ui.LimitDialog
import com.nunziotech.koradest.feature.bilancio.ui.QuickEntryScreen
import com.nunziotech.koradest.feature.bilancio.ui.analysisPage
import com.nunziotech.koradest.feature.bilancio.ui.movementsPage
import com.nunziotech.koradest.feature.bilancio.ui.planPage
import com.nunziotech.koradest.feature.bilancio.ui.todayPage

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
    if (draft != null) {
        QuickEntryScreen(draft = draft, today = state.today, snackbar = snackbar, onEvent = onEvent, modifier = modifier)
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
private fun Feedback(state: BudgetUiState, snackbar: SnackbarHostState, onEvent: (BudgetEvent) -> Unit) {
    val failure = state.failure?.message()
    val notice = state.notice?.let {
        stringResource(
            when (it) {
                BudgetNotice.SAVED -> R.string.budget_notice_saved
                BudgetNotice.DELETED -> R.string.budget_notice_deleted
                BudgetNotice.SETTLED -> R.string.budget_notice_settled
                BudgetNotice.FROM_NOIPA -> R.string.budget_notice_noipa
            },
        )
    }
    LaunchedEffect(failure, notice) {
        val text = failure ?: notice ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        onEvent(BudgetEvent.FeedbackShown)
    }
}

private fun BudgetTab.icon(): ImageVector = when (this) {
    BudgetTab.TODAY -> Icons.Filled.Home
    BudgetTab.MOVEMENTS -> Icons.AutoMirrored.Filled.ReceiptLong
    BudgetTab.ANALYSIS -> Icons.Filled.DonutLarge
    BudgetTab.PLAN -> Icons.Filled.EventRepeat
}

private fun BudgetTab.label(): Int = when (this) {
    BudgetTab.TODAY -> R.string.budget_tab_today
    BudgetTab.MOVEMENTS -> R.string.budget_tab_movements
    BudgetTab.ANALYSIS -> R.string.budget_tab_analysis
    BudgetTab.PLAN -> R.string.budget_tab_plan
}

@Composable
private fun Pages(state: BudgetUiState, snackbar: SnackbarHostState, onEvent: (BudgetEvent) -> Unit, modifier: Modifier) {
    val saved = rememberSaveableStateHolder()
    BackHandler(enabled = state.tab != BudgetTab.TODAY) { onEvent(BudgetEvent.TabSelected(BudgetTab.TODAY)) }
    ScreenScaffold(title = stringResource(R.string.budget_title), modifier = modifier, snackbarHostState = snackbar) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    PrimaryTabRow(selectedTabIndex = state.tab.ordinal) {
                        BudgetTab.entries.forEach { tab ->
                            Tab(
                                selected = tab == state.tab,
                                onClick = { onEvent(BudgetEvent.TabSelected(tab)) },
                                icon = { Icon(tab.icon(), contentDescription = null) },
                                text = { Text(stringResource(tab.label()), maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = Spacing.M, end = Spacing.M, top = Spacing.M, bottom = FabClearance,
                                ),
                                verticalArrangement = Arrangement.spacedBy(Spacing.M),
                            ) {
                                when (tab) {
                                    BudgetTab.TODAY -> todayPage(state, onEvent)
                                    BudgetTab.MOVEMENTS -> movementsPage(state, onEvent)
                                    BudgetTab.ANALYSIS -> analysisPage(state, onEvent)
                                    BudgetTab.PLAN -> planPage(state, onEvent)
                                }
                            }
                        }
                    }
                }
                if (state.tab != BudgetTab.TODAY) {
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
}
