package com.nunziotech.koradest

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.designsystem.theme.ThemeAccent
import com.nunziotech.koradest.core.designsystem.theme.ThemeMode
import com.nunziotech.koradest.core.designsystem.theme.ThemePreferences
import com.nunziotech.koradest.core.domain.calc.AppLockPolicy
import com.nunziotech.koradest.core.domain.calc.ExternalSignInGuard
import com.nunziotech.koradest.core.domain.usecase.ApplyRetentionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveOnboardingUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.ThemePalette
import com.nunziotech.koradest.core.model.ThemeSetting
import com.nunziotech.koradest.module.profile.ProfileApi
import com.nunziotech.koradest.module.profile.Sex
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.lock.AuthAvailability
import com.nunziotech.koradest.lock.AuthFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
    data object Unreadable : GateState
    data object Open : GateState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    observeOnboarding: ObserveOnboardingUseCase,
    observeNoipaSyncProgress: com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSyncProgressUseCase,
    profileApi: ProfileApi,
    noipaRepository: com.nunziotech.koradest.core.domain.repository.NoipaRepository,
    private val applyRetention: ApplyRetentionUseCase,
    private val authAvailability: AuthAvailability,
    private val externalSignIn: ExternalSignInGuard,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val unreadable = MutableStateFlow(false)
    private val settings = observeSettings().map<AppSettings, AppSettings?> { it }
        .catch { unreadable.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val onboarding = observeOnboarding().map<Boolean, Boolean?> { it }
        .catch { unreadable.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val locked = MutableStateFlow(true)
    private val loginDismissed = MutableStateFlow(false)
    private val authAvailable = MutableStateFlow(authAvailability.isAvailable())
    private val mutableAuthFailure = MutableStateFlow<AuthFailure?>(null)
    private var backgroundedAt: Instant? = null

    val authFailure: StateFlow<AuthFailure?> = mutableAuthFailure.asStateFlow()

    val pendingShortcut: StateFlow<HomeShortcut?> = savedStateHandle
        .getStateFlow<String?>(KeyPendingShortcut, null)
        .map { raw -> raw?.let { name -> HomeShortcut.entries.firstOrNull { it.name == name } } }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            savedStateHandle.get<String>(KeyPendingShortcut)
                ?.let { name -> HomeShortcut.entries.firstOrNull { it.name == name } },
        )

    private val noipaSex = noipaRepository.observeArchive()
        .map { archive -> extractSexFromNoipa(archive, java.time.LocalDate.now(clock).year) }
        .catch { emit(null) }
        .distinctUntilChanged()

    private val profileSex = combine(
        profileApi.observe()
            .map { it.identity.sex }
            .catch { emit(null) }
            .distinctUntilChanged(),
        noipaSex,
    ) { saved, imported -> saved ?: imported }
        .distinctUntilChanged()

    val themePreferences: StateFlow<ThemePreferences> = combine(settings, profileSex) { current, sex ->
        (current ?: AppSettings()).toThemePreferences(sex)
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings().toThemePreferences())

    val assistantMascotEnabled: StateFlow<Boolean> = settings
        .map { (it ?: AppSettings()).assistantMascotEnabled }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings().assistantMascotEnabled)

    val syncProgress: StateFlow<com.nunziotech.koradest.core.model.NoipaSyncProgress> =
        observeNoipaSyncProgress().stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            com.nunziotech.koradest.core.model.NoipaSyncProgress(),
        )

    private val flags = combine(loginDismissed, unreadable) { passedLogin, broken -> passedLogin to broken }

    val gate: StateFlow<GateState> = combine(
        onboarding,
        settings,
        locked,
        authAvailable,
        flags,
    ) { completed, current, isLocked, available, state ->
        val (passedLogin, broken) = state
        when {
            broken -> GateState.Unreadable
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

    fun onShortcutReceived(shortcut: HomeShortcut) {
        savedStateHandle[KeyPendingShortcut] = shortcut.name
    }

    fun onShortcutConsumed() {
        savedStateHandle[KeyPendingShortcut] = null
    }

    fun onOnboardingFinished() {
        locked.value = false
    }

    fun onAuthenticationStarted() {
        mutableAuthFailure.value = null
    }

    fun onAuthenticationFailed(failure: AuthFailure) {
        mutableAuthFailure.value = failure
    }

    fun onUnlocked() {
        mutableAuthFailure.value = null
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
        backgroundedAt = null
        if (returningFromSignIn) return
        val mustLock = AppLockPolicy.requiresUnlock(
            enabled = current.biometricLockEnabled,
            authenticationAvailable = available,
            lastBackgroundedAt = last,
            now = clock.instant(),
            timeoutSeconds = current.lockTimeoutSeconds,
        )
        if (mustLock) {
            mutableAuthFailure.value = null
            locked.update { true }
        }
    }

    private companion object {
        const val KeyPendingShortcut = "koradest_pending_shortcut"
    }
}

internal fun extractSexFromNoipa(
    archive: com.nunziotech.koradest.core.model.NoipaArchive,
    currentYear: Int,
): Sex? {
    val identityRecords = archive.records.filter {
        it.kind == com.nunziotech.koradest.core.model.NoipaRecordKind.IDENTITY
    }
    val rawSex = identityRecords
        .firstNotNullOfOrNull { rec ->
            rec.fields.firstOrNull {
                it.key == com.nunziotech.koradest.core.model.NoipaFieldKey.SEX
            }?.value?.trim()?.takeIf { it.isNotEmpty() }
        }
    when (rawSex?.uppercase(java.util.Locale.ITALIAN)) {
        "M", "MASCHIO", "MALE" -> return Sex.MALE
        "F", "FEMMINA", "FEMALE" -> return Sex.FEMALE
    }
    val rawCf = identityRecords
        .firstNotNullOfOrNull { rec ->
            rec.fields.firstOrNull {
                it.key == com.nunziotech.koradest.core.model.NoipaFieldKey.FISCAL_CODE
            }?.value?.trim()?.uppercase(java.util.Locale.ITALIAN)?.takeIf { it.isNotEmpty() }
        }
    return rawCf?.let { com.nunziotech.koradest.module.profile.FiscalCode.birthDateAndSex(it, currentYear)?.second }
}

internal fun resolveAccent(palette: ThemePalette, sex: Sex?): ThemeAccent = when (palette) {
    ThemePalette.AZURE -> ThemeAccent.AZURE
    ThemePalette.ROSE -> ThemeAccent.ROSE
    ThemePalette.CLASSIC -> ThemeAccent.CLASSIC
    ThemePalette.AUTOMATIC -> when (sex) {
        Sex.MALE -> ThemeAccent.AZURE
        Sex.FEMALE -> ThemeAccent.ROSE
        null -> ThemeAccent.CLASSIC
    }
}

internal fun AppSettings.toThemePreferences(sex: Sex? = null) = ThemePreferences(
    mode = when (theme) {
        ThemeSetting.SYSTEM -> ThemeMode.SYSTEM
        ThemeSetting.LIGHT -> ThemeMode.LIGHT
        ThemeSetting.DARK -> ThemeMode.DARK
    },
    dynamicColor = dynamicColor,
    highContrast = highContrast,
    easyReading = easyReading,
    textScale = textScale,
    uiScale = uiScale,
    accent = resolveAccent(palette, sex),
)
