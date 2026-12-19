package com.nunziotech.koradest.feature.privacy

import androidx.activity.compose.BackHandler
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.completed) {
        if (state.completed) onFinished()
    }
    OnboardingScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun OnboardingScreen(state: OnboardingUiState, onEvent: (OnboardingEvent) -> Unit, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    val failure = state.failure?.message()
    LaunchedEffect(state.failure) {
        if (failure != null) {
            snackbar.showSnackbar(failure)
            onEvent(OnboardingEvent.FailureShown)
        }
    }
    var fullNotice by rememberSaveable { mutableStateOf(false) }
    if (fullNotice) {
        BackHandler { fullNotice = false }
        ScreenScaffold(
            title = stringResource(R.string.legal_privacy_title),
            modifier = modifier,
            onBack = { fullNotice = false },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                legalDocument(LegalDocument.PRIVACY)
            }
        }
        return
    }
    ScreenScaffold(
        title = stringResource(R.string.onboarding_title),
        modifier = modifier,
        snackbarHostState = snackbar,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = Dimensions.ContentMaxWidth)
                .padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text(stringResource(R.string.onboarding_intro), style = MaterialTheme.typography.bodyLarge)
            NoticeSection(R.string.notice_independence_title, R.string.notice_independence_body)
            NoticeSection(R.string.notice_controller_title, R.string.notice_controller_body)
            NoticeSection(R.string.notice_purposes_title, R.string.notice_purposes_body)
            NoticeSection(R.string.notice_legal_title, R.string.notice_legal_body)
            NoticeSection(R.string.notice_recipients_title, R.string.notice_recipients_body)
            NoticeSection(R.string.notice_retention_title, R.string.notice_retention_body)
            NoticeSection(R.string.notice_rights_title, R.string.notice_rights_body)
            NoticeSection(R.string.notice_security_title, R.string.notice_security_body)
            ExpressiveOutlinedButton(
                onClick = { fullNotice = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) { Text(stringResource(R.string.settings_read_notice)) }
            Text(
                text = stringResource(R.string.onboarding_consents_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            ConsentSwitch(
                title = stringResource(R.string.consent_payroll_title),
                description = stringResource(R.string.consent_payroll_description),
                checked = state.payrollConsent,
                onCheckedChange = { onEvent(OnboardingEvent.PayrollConsentChanged(it)) },
            )
            ConsentSwitch(
                title = stringResource(R.string.consent_health_title),
                description = stringResource(R.string.consent_health_description),
                checked = state.healthConsent,
                onCheckedChange = { onEvent(OnboardingEvent.HealthConsentChanged(it)) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimensions.MinTouchTarget)
                    .toggleable(
                        value = state.noticeAcknowledged,
                        role = Role.Checkbox,
                        onValueChange = { onEvent(OnboardingEvent.NoticeAcknowledged(it)) },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Checkbox(checked = state.noticeAcknowledged, onCheckedChange = null)
                Text(stringResource(R.string.onboarding_acknowledge), modifier = Modifier.weight(1f))
            }
            ExpressiveButton(
                onClick = { onEvent(OnboardingEvent.Continue) },
                enabled = state.noticeAcknowledged && !state.saving,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) { Text(stringResource(R.string.onboarding_continue)) }
        }
    }
}

@Composable
internal fun NoticeSection(titleRes: Int, bodyRes: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(bodyRes), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun ConsentSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ExpressiveSwitch(checked = checked, onCheckedChange = null)
    }
}
