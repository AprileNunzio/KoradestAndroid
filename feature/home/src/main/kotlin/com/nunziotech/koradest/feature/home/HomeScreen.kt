package com.nunziotech.koradest.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.AdaptiveGrid
import com.nunziotech.koradest.core.designsystem.component.AppCard
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.component.LabeledProgress
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeRoute(
    onOpen: (HomeShortcut) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(state = state, onOpen = onOpen, modifier = modifier)
}

@Composable
fun HomeScreen(state: HomeUiState, onOpen: (HomeShortcut) -> Unit, modifier: Modifier = Modifier) {
    ScreenScaffold(title = stringResource(R.string.home_title), modifier = modifier) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            when (state) {
                HomeUiState.Loading -> LoadingState()
                is HomeUiState.Content -> HomeContent(state.dashboard, onOpen)
            }
        }
    }
}

@Composable
private fun HomeContent(dashboard: Dashboard, onOpen: (HomeShortcut) -> Unit) {
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    AdaptiveGrid {
        val school = dashboard.school
        if (school == null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    icon = Icons.Filled.School,
                    title = stringResource(R.string.home_no_school_title),
                    message = stringResource(R.string.home_no_school_message),
                    actionLabel = stringResource(R.string.home_no_school_action),
                    onAction = { onOpen(HomeShortcut.SCHOOL) },
                )
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                KpiCard(
                    label = stringResource(R.string.home_school),
                    value = school.schoolName,
                    supporting = stringResource(R.string.home_school_code, school.mechanographicCode),
                    icon = Icons.Filled.School,
                )
            }
            dashboard.service?.let { service ->
                item {
                    LabeledProgress(
                        label = stringResource(R.string.home_service),
                        valueText = stringResource(R.string.home_service_value, service.daysServed, service.daysRequired),
                        progress = service.progress,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item {
            KpiCard(
                label = stringResource(R.string.home_sick),
                value = pluralStringResource(R.plurals.home_days, dashboard.sickLeave.daysInWindow, dashboard.sickLeave.daysInWindow),
                supporting = if (dashboard.sickLeave.tiersApplicable) {
                    pluralStringResource(R.plurals.home_days_left, dashboard.sickLeave.daysRemaining, dashboard.sickLeave.daysRemaining)
                } else {
                    stringResource(R.string.home_sick_not_applicable)
                },
                icon = Icons.Filled.EventBusy,
            )
        }
        item {
            KpiCard(
                label = stringResource(R.string.home_balance),
                value = MoneyFormatter.format(dashboard.budget.balanceCents),
                supporting = stringResource(R.string.home_balance_support, MoneyFormatter.format(dashboard.budget.incomeCents), MoneyFormatter.format(dashboard.budget.expenseCents)),
                icon = Icons.Filled.AccountBalanceWallet,
            )
        }
        dashboard.nextPayment?.let { payment ->
            item {
                KpiCard(
                    label = stringResource(R.string.home_next_payment),
                    value = MoneyFormatter.format(payment.netCents),
                    supporting = payment.payableOn?.format(dateFormatter),
                    icon = Icons.Filled.Paid,
                )
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader(stringResource(R.string.home_shortcuts)) }
        item {
            AppCard(
                title = stringResource(R.string.home_open_school),
                subtitle = stringResource(R.string.home_open_school_subtitle),
                icon = Icons.Filled.School,
                onClick = { onOpen(HomeShortcut.SCHOOL) },
            )
        }
        item {
            AppCard(
                title = stringResource(R.string.home_open_absences),
                subtitle = pluralStringResource(R.plurals.home_records, dashboard.absenceCount, dashboard.absenceCount),
                icon = Icons.Filled.EventBusy,
                onClick = { onOpen(HomeShortcut.ABSENCES) },
            )
        }
        item {
            AppCard(
                title = stringResource(R.string.home_open_budget),
                subtitle = pluralStringResource(R.plurals.home_records, dashboard.entryCount, dashboard.entryCount),
                icon = Icons.Filled.AccountBalanceWallet,
                onClick = { onOpen(HomeShortcut.BUDGET) },
            )
        }
        item {
            AppCard(
                title = stringResource(R.string.home_open_noipa),
                subtitle = stringResource(R.string.home_open_noipa_subtitle),
                icon = Icons.Filled.Work,
                onClick = { onOpen(HomeShortcut.NOIPA) },
            )
        }
        item {
            AppCard(
                title = stringResource(R.string.home_open_profile),
                subtitle = stringResource(R.string.home_open_profile_subtitle),
                icon = Icons.Filled.Person,
                onClick = { onOpen(HomeShortcut.PROFILE) },
            )
        }
        item {
            AppCard(
                title = stringResource(R.string.home_open_family),
                subtitle = stringResource(R.string.home_open_family_subtitle),
                icon = Icons.Filled.FamilyRestroom,
                onClick = { onOpen(HomeShortcut.FAMILY) },
            )
        }
        item {
            AppCard(
                title = stringResource(R.string.home_open_services),
                subtitle = stringResource(R.string.home_open_services_subtitle),
                icon = Icons.Filled.Calculate,
                onClick = { onOpen(HomeShortcut.SERVICES) },
            )
        }
    }
}
