package com.nunziotech.koradest.feature.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ApplyRetentionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveConsentsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.RecordAuditUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.RetentionPolicy
import com.nunziotech.koradest.core.model.ThemePalette
import com.nunziotech.koradest.core.model.ThemeSetting
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PrivacySettingsUiState(
    val loading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val payrollConsent: Boolean = false,
    val healthConsent: Boolean = false,
    val pendingRevoke: ConsentType? = null,
    val failure: AppError? = null,
)

sealed interface PrivacySettingsEvent {
    data class ThemeSelected(val theme: ThemeSetting) : PrivacySettingsEvent
    data class DynamicColorChanged(val enabled: Boolean) : PrivacySettingsEvent
    data class PaletteSelected(val palette: ThemePalette) : PrivacySettingsEvent
    data class HighContrastChanged(val enabled: Boolean) : PrivacySettingsEvent
    data class EasyReadingChanged(val enabled: Boolean) : PrivacySettingsEvent
    data class TextScaleChanged(val scale: Float) : PrivacySettingsEvent
    data class UiScaleChanged(val scale: Float) : PrivacySettingsEvent
    data object ResetDisplayScale : PrivacySettingsEvent
    data class AssistantMascotChanged(val enabled: Boolean) : PrivacySettingsEvent
    data class BiometricLockChanged(val enabled: Boolean) : PrivacySettingsEvent
    data class LockTimeoutSelected(val seconds: Int) : PrivacySettingsEvent
    data class RetentionSelected(val years: Int?) : PrivacySettingsEvent
    data class RemindersChanged(val enabled: Boolean) : PrivacySettingsEvent
    data class HideAmountsChanged(val enabled: Boolean) : PrivacySettingsEvent
    data class PaymentReminderTimeChanged(val minuteOfDay: Int) : PrivacySettingsEvent
    data class ConsentChanged(val type: ConsentType, val granted: Boolean) : PrivacySettingsEvent
    data class RestorePendingItem(val key: String) : PrivacySettingsEvent
    data object RestoreAllPendingItems : PrivacySettingsEvent
    data object RevokeConfirmed : PrivacySettingsEvent
    data object RevokeDismissed : PrivacySettingsEvent
    data object FailureShown : PrivacySettingsEvent
}

@HiltViewModel
class PrivacySettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    observeConsents: ObserveConsentsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val setConsent: SetConsentUseCase,
    private val applyRetention: ApplyRetentionUseCase,
    private val recordAudit: RecordAuditUseCase,
) : ViewModel() {

    private val mutableState = MutableStateFlow(PrivacySettingsUiState())
    val state: StateFlow<PrivacySettingsUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            observeSettings().collect { settings -> mutableState.update { it.copy(loading = false, settings = settings) } }
        }
        viewModelScope.launch {
            observeConsents().collect { records ->
                mutableState.update {
                    it.copy(
                        payrollConsent = records.any { record -> record.type == ConsentType.PAYROLL_SYNC && record.granted },
                        healthConsent = records.any { record -> record.type == ConsentType.HEALTH_DATA && record.granted },
                    )
                }
            }
        }
    }

    fun onEvent(event: PrivacySettingsEvent) {
        when (event) {
            is PrivacySettingsEvent.ThemeSelected -> change { it.copy(theme = event.theme) }
            is PrivacySettingsEvent.PaletteSelected -> change { it.copy(palette = event.palette) }
            is PrivacySettingsEvent.DynamicColorChanged -> change { it.copy(dynamicColor = event.enabled) }
            is PrivacySettingsEvent.HighContrastChanged -> change { it.copy(highContrast = event.enabled) }
            is PrivacySettingsEvent.EasyReadingChanged -> change { it.copy(easyReading = event.enabled) }
            is PrivacySettingsEvent.TextScaleChanged -> change {
                it.copy(textScale = event.scale.coerceIn(AppSettings.MinTextScale, AppSettings.MaxTextScale))
            }
            is PrivacySettingsEvent.UiScaleChanged -> change {
                it.copy(uiScale = event.scale.coerceIn(AppSettings.MinUiScale, AppSettings.MaxUiScale))
            }
            PrivacySettingsEvent.ResetDisplayScale -> change {
                it.copy(textScale = AppSettings.DefaultScale, uiScale = AppSettings.DefaultScale)
            }
            is PrivacySettingsEvent.AssistantMascotChanged -> change { it.copy(assistantMascotEnabled = event.enabled) }
            is PrivacySettingsEvent.BiometricLockChanged -> changeLock(event.enabled)
            is PrivacySettingsEvent.LockTimeoutSelected -> change { it.copy(lockTimeoutSeconds = event.seconds) }
            is PrivacySettingsEvent.RetentionSelected -> changeRetention(event.years)
            is PrivacySettingsEvent.ConsentChanged -> changeConsent(event)
            is PrivacySettingsEvent.RemindersChanged -> change { it.copy(reminders = event.enabled) }
            is PrivacySettingsEvent.PaymentReminderTimeChanged -> change {
                it.copy(paymentReminderMinuteOfDay = event.minuteOfDay.coerceIn(0, AppSettings.MinutesPerDay - 1))
            }
            is PrivacySettingsEvent.HideAmountsChanged -> change { it.copy(hideAmounts = event.enabled) }
            is PrivacySettingsEvent.RestorePendingItem -> change {
                it.copy(ignoredPendingKeys = it.ignoredPendingKeys - event.key)
            }
            PrivacySettingsEvent.RestoreAllPendingItems -> change {
                it.copy(ignoredPendingKeys = emptySet())
            }
            PrivacySettingsEvent.RevokeConfirmed -> revoke()
            PrivacySettingsEvent.RevokeDismissed -> mutableState.update { it.copy(pendingRevoke = null) }
            PrivacySettingsEvent.FailureShown -> mutableState.update { it.copy(failure = null) }
        }
    }

    private fun change(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val outcome = updateSettings(transform)
            if (outcome is Outcome.Failure) mutableState.update { it.copy(failure = outcome.error) }
        }
    }

    private fun changeLock(enabled: Boolean) {
        viewModelScope.launch {
            val outcome = updateSettings { it.copy(biometricLockEnabled = enabled) }
            if (outcome is Outcome.Failure) {
                mutableState.update { it.copy(failure = outcome.error) }
            } else {
                recordAudit(if (enabled) AuditAction.APP_LOCK_ENABLED else AuditAction.APP_LOCK_DISABLED, LockSubject)
            }
        }
    }

    private fun changeRetention(years: Int?) {
        viewModelScope.launch {
            val outcome = updateSettings { it.copy(retention = RetentionPolicy(years)) }
            if (outcome is Outcome.Failure) {
                mutableState.update { it.copy(failure = outcome.error) }
                return@launch
            }
            val purge = applyRetention()
            if (purge is Outcome.Failure) mutableState.update { it.copy(failure = purge.error) }
        }
    }

    private fun changeConsent(event: PrivacySettingsEvent.ConsentChanged) {
        if (!event.granted) {
            mutableState.update { it.copy(pendingRevoke = event.type) }
            return
        }
        viewModelScope.launch {
            val outcome = setConsent(event.type, true)
            if (outcome is Outcome.Failure) mutableState.update { it.copy(failure = outcome.error) }
        }
    }

    private fun revoke() {
        val type = mutableState.value.pendingRevoke ?: return
        mutableState.update { it.copy(pendingRevoke = null) }
        viewModelScope.launch {
            val outcome = setConsent(type, false)
            if (outcome is Outcome.Failure) mutableState.update { it.copy(failure = outcome.error) }
        }
    }

    private companion object {
        const val LockSubject = "app_lock"
    }
}
