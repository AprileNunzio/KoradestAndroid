package com.nunziotech.koradest.feature.privacy

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.RetentionPolicy
import com.nunziotech.koradest.core.model.ThemeSetting

@Composable
fun PrivacyRoute(
    biometricAvailable: Boolean,
    onErased: () -> Unit,
    modifier: Modifier = Modifier,
    settingsViewModel: PrivacySettingsViewModel = hiltViewModel(),
) {
    var showAudit by rememberSaveable { mutableStateOf(false) }
    if (showAudit) {
        BackHandler { showAudit = false }
        AuditRoute(onBack = { showAudit = false }, modifier = modifier)
        return
    }
    val state by settingsViewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failure = state.failure?.message()
    LaunchedEffect(state.failure) {
        if (failure != null) {
            snackbar.showSnackbar(failure)
            settingsViewModel.onEvent(PrivacySettingsEvent.FailureShown)
        }
    }
    ScreenScaffold(
        title = stringResource(R.string.privacy_title),
        modifier = modifier,
        snackbarHostState = snackbar,
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = Dimensions.ContentMaxWidth)
                    .padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                ConsentSection(state, settingsViewModel::onEvent)
                SecuritySection(state.settings, biometricAvailable, settingsViewModel::onEvent)
                AppearanceSection(state.settings, settingsViewModel::onEvent)
                RetentionSection(state.settings, settingsViewModel::onEvent)
                ExportSection()
                OutlinedButton(
                    onClick = { showAudit = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.privacy_open_audit)) }
                ErasureSection(onErased = onErased)
            }
        }
    }
    state.pendingRevoke?.let { type ->
        ConfirmDialog(
            title = stringResource(R.string.revoke_title),
            message = stringResource(if (type == ConsentType.HEALTH_DATA) R.string.revoke_health_message else R.string.revoke_payroll_message),
            confirmLabel = stringResource(R.string.revoke_confirm),
            onConfirm = { settingsViewModel.onEvent(PrivacySettingsEvent.RevokeConfirmed) },
            onDismiss = { settingsViewModel.onEvent(PrivacySettingsEvent.RevokeDismissed) },
        )
    }
}

@Composable
private fun ConsentSection(state: PrivacySettingsUiState, onEvent: (PrivacySettingsEvent) -> Unit) {
    SectionHeader(stringResource(R.string.privacy_consents))
    ConsentSwitch(
        title = stringResource(R.string.consent_payroll_title),
        description = stringResource(R.string.consent_payroll_description),
        checked = state.payrollConsent,
        onCheckedChange = { onEvent(PrivacySettingsEvent.ConsentChanged(ConsentType.PAYROLL_SYNC, it)) },
    )
    ConsentSwitch(
        title = stringResource(R.string.consent_health_title),
        description = stringResource(R.string.consent_health_description),
        checked = state.healthConsent,
        onCheckedChange = { onEvent(PrivacySettingsEvent.ConsentChanged(ConsentType.HEALTH_DATA, it)) },
    )
}

@Composable
private fun SecuritySection(settings: AppSettings, biometricAvailable: Boolean, onEvent: (PrivacySettingsEvent) -> Unit) {
    SectionHeader(stringResource(R.string.privacy_security))
    ConsentSwitch(
        title = stringResource(R.string.lock_title),
        description = stringResource(R.string.lock_description),
        checked = settings.biometricLockEnabled,
        onCheckedChange = { onEvent(PrivacySettingsEvent.BiometricLockChanged(it)) },
    )
    if (!biometricAvailable) {
        Text(
            text = stringResource(R.string.lock_unavailable),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = Spacing.M),
        )
    }
    ChoiceField(
        value = settings.lockTimeoutSeconds,
        options = AppSettings.AllowedLockTimeouts,
        optionLabel = { stringResource(lockTimeoutLabel(it)) },
        onSelect = { onEvent(PrivacySettingsEvent.LockTimeoutSelected(it)) },
        label = stringResource(R.string.lock_timeout),
    )
}

@Composable
private fun AppearanceSection(settings: AppSettings, onEvent: (PrivacySettingsEvent) -> Unit) {
    SectionHeader(stringResource(R.string.privacy_appearance))
    ChoiceField(
        value = settings.theme,
        options = ThemeSetting.entries,
        optionLabel = { stringResource(themeLabel(it)) },
        onSelect = { onEvent(PrivacySettingsEvent.ThemeSelected(it)) },
        label = stringResource(R.string.appearance_theme),
    )
    ConsentSwitch(
        title = stringResource(R.string.appearance_dynamic),
        description = stringResource(R.string.appearance_dynamic_description),
        checked = settings.dynamicColor,
        onCheckedChange = { onEvent(PrivacySettingsEvent.DynamicColorChanged(it)) },
    )
    ConsentSwitch(
        title = stringResource(R.string.appearance_contrast),
        description = stringResource(R.string.appearance_contrast_description),
        checked = settings.highContrast,
        onCheckedChange = { onEvent(PrivacySettingsEvent.HighContrastChanged(it)) },
    )
}

@Composable
private fun RetentionSection(settings: AppSettings, onEvent: (PrivacySettingsEvent) -> Unit) {
    SectionHeader(stringResource(R.string.privacy_retention))
    Text(
        text = stringResource(R.string.retention_description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.M),
    )
    ChoiceField(
        value = settings.retention.years,
        options = listOf<Int?>(null) + RetentionPolicy.AllowedYears,
        optionLabel = { years -> if (years == null) stringResource(R.string.retention_never) else pluralStringResource(R.plurals.retention_years, years, years) },
        onSelect = { onEvent(PrivacySettingsEvent.RetentionSelected(it)) },
        label = stringResource(R.string.retention_label),
    )
}

private fun lockTimeoutLabel(seconds: Int): Int = when (seconds) {
    0 -> R.string.lock_timeout_immediate
    30 -> R.string.lock_timeout_30s
    60 -> R.string.lock_timeout_1m
    else -> R.string.lock_timeout_5m
}

private fun themeLabel(theme: ThemeSetting): Int = when (theme) {
    ThemeSetting.SYSTEM -> R.string.appearance_theme_system
    ThemeSetting.LIGHT -> R.string.appearance_theme_light
    ThemeSetting.DARK -> R.string.appearance_theme_dark
}
