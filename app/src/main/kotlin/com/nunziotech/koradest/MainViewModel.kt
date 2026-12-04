package com.nunziotech.koradest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.designsystem.theme.ThemeMode
import com.nunziotech.koradest.core.designsystem.theme.ThemePreferences
import com.nunziotech.koradest.core.domain.calc.AppLockPolicy
import com.nunziotech.koradest.core.domain.calc.ExternalSignInGuard
import com.nunziotech.koradest.core.domain.usecase.ApplyRetentionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveOnboardingUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.ThemeSetting
import com.nunziotech.koradest.lock.AuthAvailability
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface GateState {
    data object Loading : GateState
    data object Onboarding : GateState
    data object Locked : GateState
    data object Login : GateState
    data object Open : GateState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    observeOnboarding: ObserveOnboardingUseCase,
    observeNoipaSyncProgress: com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSyncProgressUseCase,
    private val applyRetention: ApplyRetentionUseCase,
    private val authAvailability: AuthAvailability,
    private val externalSignIn: ExternalSignInGuard,
    private val clock: Clock,
) : ViewModel() {

    private val settings = observeSettings().map<AppSettings, AppSettings?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val onboarding = observeOnboarding().map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val locked = MutableStateFlow(true)
    private val loginDismissed = MutableStateFlow(false)
    private val authAvailable = MutableStateFlow(authAvailability.isAvailable())
    private var backgroundedAt: Instant? = null

    val themePreferences: StateFlow<ThemePreferences> = settings
        .map { (it ?: AppSettings()).toThemePreferences() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings().toThemePreferences())

    val syncProgress: StateFlow<com.nunziotech.koradest.core.model.NoipaSyncProgress> =
        observeNoipaSyncProgress().stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            com.nunziotech.koradest.core.model.NoipaSyncProgress(),
        )

    val gate: StateFlow<GateState> = combine(
        onboarding,
        settings,
        locked,
        authAvailable,
        loginDismissed,
    ) { completed, current, isLocked, available, passedLogin ->
        when {
            completed == null || current == null -> GateState.Loading
            !completed -> GateState.Onboarding
            current.biometricLockEnabled && available && isLocked -> GateState.Locked
            !passedLogin -> GateState.Login
            else -> GateState.Open
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, GateState.Loading)

    val biometricAvailable: StateFlow<Boolean> = authAvailable

    init {
        viewModelScope.launch {
            gate.map { it == GateState.Open }.distinctUntilChanged().filter { it }.first()
            applyRetention()
        }
    }

    fun onOnboardingFinished() {
        locked.value = false
    }

    fun onUnlocked() {
        locked.value = false
    }

    fun onLoginProceed() {
        loginDismissed.value = true
    }

    fun onBackgrounded() {
        backgroundedAt = clock.instant()
    }

    fun onForegrounded() {
        val available = authAvailability.isAvailable()
        authAvailable.value = available
        val returningFromSignIn = externalSignIn.consume()
        val current = settings.value ?: return
        val last = backgroundedAt ?: return
        if (returningFromSignIn) return
        val mustLock = AppLockPolicy.requiresUnlock(
            enabled = current.biometricLockEnabled,
            authenticationAvailable = available,
            lastBackgroundedAt = last,
            now = clock.instant(),
            timeoutSeconds = current.lockTimeoutSeconds,
        )
        if (mustLock) locked.update { true }
    }
}

internal fun AppSettings.toThemePreferences() = ThemePreferences(
    mode = when (theme) {
        ThemeSetting.SYSTEM -> ThemeMode.SYSTEM
        ThemeSetting.LIGHT -> ThemeMode.LIGHT
        ThemeSetting.DARK -> ThemeMode.DARK
    },
    dynamicColor = dynamicColor,
    highContrast = highContrast,
    easyReading = easyReading,
)
