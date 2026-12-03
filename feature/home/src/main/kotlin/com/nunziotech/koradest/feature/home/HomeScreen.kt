package com.nunziotech.koradest.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.home.summary.AppServiceCard
import com.nunziotech.koradest.feature.home.summary.BudgetCard
import com.nunziotech.koradest.feature.home.summary.CreditCard
import com.nunziotech.koradest.feature.home.summary.DueRow
import com.nunziotech.koradest.feature.home.summary.HeroCard
import com.nunziotech.koradest.feature.home.summary.ServiceCard
import com.nunziotech.koradest.feature.home.summary.SetupChecklistCard
import com.nunziotech.koradest.feature.home.summary.SickLeaveCard

@Composable
fun HomeRoute(
    onOpen: (HomeShortcut) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onOpen = onOpen,
        onToggleAmounts = viewModel::onToggleAmounts,
        onDismissChecklist = viewModel::onDismissChecklist,
        onDismissWelcome = viewModel::onDismissWelcome,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpen: (HomeShortcut) -> Unit,
    modifier: Modifier = Modifier,
    onToggleAmounts: () -> Unit = {},
    onDismissChecklist: () -> Unit = {},
    onDismissWelcome: () -> Unit = {},
) {
    val locale = LocalLocale.current.platformLocale
    val labelled = HomeApps.all.map { app -> app to stringResource(app.label) }
    val apps = labelled.sortedByLabel(locale) { it.second }
    val content = state as? HomeUiState.Content
    val dashboard = content?.dashboard
    val amountsHidden = content?.amountsHidden ?: false
    val biometricEnabled = content?.biometricEnabled ?: true
    val checklistDismissed = content?.checklistDismissed ?: false
    val welcomeDismissed = content?.welcomeDismissed ?: false
    val hasAmounts = dashboard != null && (
        dashboard.credits.next != null ||
            dashboard.credits.last != null ||
            dashboard.budgetStarted ||
            dashboard.dueSoon.isNotEmpty()
        )
    Scaffold(modifier = modifier) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val horizontalPadding = if (maxWidth >= Dimensions.MediumWidthLimit) Spacing.M else Spacing.S
            LazyColumn(
                modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth),
                contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = Spacing.S),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                item(key = "hero") {
                    HeroCard(
                        dashboard = dashboard,
                        amountsHidden = amountsHidden,
                        showAmountsToggle = hasAmounts,
                        onToggleAmounts = onToggleAmounts,
                        onOpenSearch = { onOpen(HomeShortcut.SEARCH) },
                    )
                }
                if (!welcomeDismissed) {
                    item(key = "guide") {
                        GuideCard(
                            guide = Guides.HOME,
                            onMarkRead = onDismissWelcome,
                        )
                    }
                }
                if (dashboard != null && !checklistDismissed) {
                    item(key = "setup") {
                        SetupChecklistCard(
                            dashboard = dashboard,
                            biometricEnabled = biometricEnabled,
                            onOpen = onOpen,
                            onDismiss = onDismissChecklist,
                        )
                    }
                }
                if (dashboard != null) {
                    item(key = "credit") { CreditCard(dashboard, amountsHidden, onOpen) }
                    item(key = "budget") { BudgetCard(dashboard, amountsHidden, onOpen) }
                }
                item(key = "autofill") {
                    ListRow(
                        icon = Icons.Filled.AutoFixHigh,
                        accent = Accent.PRIMARY,
                        title = stringResource(R.string.autofill_title),
                        subtitle = stringResource(R.string.autofill_hint),
                        onClick = { onOpen(HomeShortcut.AUTOFILL) },
                    )
                }
                item(key = "apps") { GroupTitle(stringResource(R.string.home_apps)) }
                apps.forEachIndexed { index, (app, label) ->
                    item(key = "app-${app.shortcut.name}") {
                        AppServiceCard(app = app, label = label, index = index, onOpen = onOpen)
                    }
                }
                if (dashboard != null) {
                    if (dashboard.dueSoon.isNotEmpty()) {
                        item(key = "due") { GroupTitle(stringResource(R.string.home_due_title)) }
                        dashboard.dueSoon.forEachIndexed { index, due ->
                            item(key = "due-$index") { DueRow(due, dashboard.now.toLocalDate(), amountsHidden, onOpen) }
                        }
                    }
                    item(key = "school-title") { GroupTitle(stringResource(R.string.home_school_title)) }
                    item(key = "school") { ServiceCard(dashboard, onOpen) }
                    item(key = "sick") { SickLeaveCard(dashboard, onOpen) }
                }
                item(key = "end") { Box(Modifier.padding(bottom = Spacing.M)) }
            }
        }
    }
}
