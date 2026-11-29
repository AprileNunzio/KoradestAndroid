package com.nunziotech.koradest.feature.noipa

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.feature.noipa.payroll.SchoolPayrollRoute
import com.nunziotech.koradest.feature.noipa.salary.AnnualSalaryRoute

@Composable
fun NoipaRoute(modifier: Modifier = Modifier, viewModel: NoipaViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NoipaScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
internal fun NoipaScreen(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit, modifier: Modifier = Modifier) {
    val payslip = state.selectedPayslip
    val certificate = state.selectedCertificate
    when {
        state.pane == NoipaPane.LOGIN -> LoginScreen(
            provider = state.provider,
            busy = state.busy,
            failure = state.failure,
            onPageReached = { onEvent(NoipaEvent.LoginPageReached) },
            onFeedbackShown = { onEvent(NoipaEvent.FeedbackShown) },
            onCompleted = { onEvent(NoipaEvent.LoginCompleted) },
            onCancelled = { onEvent(NoipaEvent.LoginCancelled) },
            modifier = modifier,
        )
        payslip != null -> {
            BackHandler { onEvent(NoipaEvent.PayslipSelected(null)) }
            PayslipDetailRoute(payslip = payslip, onBack = { onEvent(NoipaEvent.PayslipSelected(null)) }, modifier = modifier)
        }
        certificate != null -> {
            BackHandler { onEvent(NoipaEvent.CertificateSelected(null)) }
            CertificateRoute(
                certificate = certificate,
                onBack = { onEvent(NoipaEvent.CertificateSelected(null)) },
                modifier = modifier,
            )
        }
        else -> HubScreen(state = state, onEvent = onEvent, modifier = modifier)
    }
    state.consentPrompt?.let {
        ConfirmDialog(
            title = stringResource(R.string.noipa_consent_title),
            message = stringResource(R.string.noipa_consent_message),
            confirmLabel = stringResource(R.string.noipa_consent_grant),
            onConfirm = { onEvent(NoipaEvent.ConsentAnswered(true)) },
            onDismiss = { onEvent(NoipaEvent.ConsentAnswered(false)) },
        )
    }
    if (state.signOutPrompt) {
        ConfirmDialog(
            title = stringResource(R.string.noipa_signout_title),
            message = stringResource(R.string.noipa_signout_message),
            onConfirm = { onEvent(NoipaEvent.SignOutConfirmed) },
            onDismiss = { onEvent(NoipaEvent.SignOutDismissed) },
        )
    }
}

@Composable
private fun HubScreen(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    val failure = state.failure?.message()
    val synced = stringResource(R.string.noipa_synced)
    LaunchedEffect(state.failure, state.syncedNotice) {
        when {
            failure != null -> snackbar.showSnackbar(failure)
            state.syncedNotice -> snackbar.showSnackbar(synced)
        }
        if (failure != null || state.syncedNotice) onEvent(NoipaEvent.FeedbackShown)
    }
    ScreenScaffold(title = stringResource(R.string.noipa_title), modifier = modifier, snackbarHostState = snackbar) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                item(key = "connection") { ConnectionCard(state, onEvent) }
                state.snapshot.profile?.let { profile -> item(key = "profile") { ProfileCard(profile) } }
                if (state.session is SessionState.Active) {
                    item(key = "records") { NoipaRecordsRoute() }
                    item(key = "salary-header") { SectionHeader(stringResource(R.string.noipa_salary_title)) }
                    item(key = "salary") { AnnualSalaryRoute(snackbar) }
                    item(key = "payroll-header") { SectionHeader(stringResource(R.string.noipa_payroll_title)) }
                    item(key = "payroll") { SchoolPayrollRoute() }
                }
                if (state.snapshot.payslips.isEmpty() && state.snapshot.certificates.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            icon = Icons.Filled.CloudSync,
                            title = stringResource(R.string.noipa_empty_title),
                            message = stringResource(R.string.noipa_empty_message),
                        )
                    }
                } else {
                    item(key = "analytics-header") { SectionHeader(stringResource(R.string.noipa_analytics)) }
                    item(key = "analytics") {
                        YearAnalytics(state.snapshot.payslips, state.selectedYear) { onEvent(NoipaEvent.YearSelected(it)) }
                    }
                    item(key = "payslips-header") { SectionHeader(stringResource(R.string.noipa_payslips)) }
                    items(state.snapshot.payslips, key = { it.id }) { payslip ->
                        PayslipRow(payslip) { onEvent(NoipaEvent.PayslipSelected(payslip.id)) }
                    }
                    if (state.snapshot.upcomingPayments.isNotEmpty()) {
                        item(key = "upcoming-header") { SectionHeader(stringResource(R.string.noipa_upcoming)) }
                        items(state.snapshot.upcomingPayments, key = { "u-${it.orderNumber}-${it.installment}" }) { UpcomingRow(it) }
                    }
                    if (state.snapshot.certificates.isNotEmpty()) {
                        item(key = "cu-header") { SectionHeader(stringResource(R.string.noipa_certificates)) }
                        items(state.snapshot.certificates, key = { "c-${it.id}" }) { item ->
                            CertificateRow(item) { onEvent(NoipaEvent.CertificateSelected(item.id)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionCard(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    val active = state.session is SessionState.Active
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                text = stringResource(if (active) R.string.noipa_session_active else R.string.noipa_session_inactive),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.fillMaxWidth()) {
                if (active) {
                    Button(
                        onClick = { onEvent(NoipaEvent.SyncClicked) },
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        if (state.busy) CircularProgressIndicator(modifier = Modifier.padding(end = Spacing.Xs))
                        else Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                        Text(stringResource(R.string.noipa_sync))
                    }
                    OutlinedButton(
                        onClick = { onEvent(NoipaEvent.SignOutClicked) },
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                        Text(stringResource(R.string.noipa_sign_out))
                    }
                } else {
                    Button(
                        onClick = { onEvent(NoipaEvent.LoginClicked(LoginProvider.SPID)) },
                        modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                        Text(stringResource(R.string.noipa_sign_in_spid))
                    }
                    OutlinedButton(
                        onClick = { onEvent(NoipaEvent.LoginClicked(LoginProvider.CIE)) },
                        modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Text(stringResource(R.string.noipa_sign_in_cie))
                    }
                }
            }
        }
    }
}
