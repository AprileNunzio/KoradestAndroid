package com.nunziotech.koradest.feature.noipa.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.calc.ExternalSignInGuard
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.domain.usecase.CaptureNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveConsentsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaArchiveUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncNoipaUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.feature.noipa.LoginProvider
import com.nunziotech.koradest.feature.noipa.NoipaPane
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val StartupSyncMillis = 150_000L

data class StartupLoginUiState(
    val loading: Boolean = true,
    val hasCachedData: Boolean = false,
    val pane: NoipaPane = NoipaPane.HUB,
    val provider: LoginProvider = LoginProvider.SPID,
    val consentGranted: Boolean = false,
    val consentPrompt: Boolean = false,
    val busy: Boolean = false,
    val syncing: Boolean = false,
    val failure: AppError? = null,
    val readyToProceed: Boolean = false,
)

sealed interface StartupLoginEvent {
    data class ProviderClicked(val provider: LoginProvider) : StartupLoginEvent
    data object ExternalSignInStarted : StartupLoginEvent
    data object LoginPageReached : StartupLoginEvent
    data object LoginCompleted : StartupLoginEvent
    data object LoginCancelled : StartupLoginEvent
    data class ConsentAnswered(val granted: Boolean) : StartupLoginEvent
    data object ContinueWithoutLogin : StartupLoginEvent
    data object FeedbackShown : StartupLoginEvent
}

@HiltViewModel
class StartupLoginViewModel @Inject constructor(
    observeNoipa: ObserveNoipaUseCase,
    observeArchive: ObserveNoipaArchiveUseCase,
    observeSession: ObserveNoipaSessionUseCase,
    observeConsents: ObserveConsentsUseCase,
    private val captureSession: CaptureNoipaSessionUseCase,
    private val sync: SyncNoipaUseCase,
    private val setConsent: SetConsentUseCase,
    private val externalSignIn: ExternalSignInGuard,
) : ViewModel() {

    private val mutableState = MutableStateFlow(StartupLoginUiState())
    val state: StateFlow<StartupLoginUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                observeNoipa(),
                observeArchive(),
                observeSession(),
                observeConsents(),
            ) { snapshot, archive, session, consents ->
                val cached = snapshot.profile != null ||
                    snapshot.payslips.isNotEmpty() ||
                    snapshot.certificates.isNotEmpty() ||
                    archive.school.isNotEmpty() ||
                    archive.salaries.isNotEmpty() ||
                    archive.records.isNotEmpty() ||
                    archive.syncedAt != null ||
                    session is SessionState.Active
                val granted = consents.any { it.type == ConsentType.PAYROLL_SYNC && it.granted }
                cached to granted
            }.collect { (cached, granted) ->
                mutableState.update {
                    it.copy(
                        loading = false,
                        hasCachedData = cached,
                        consentGranted = granted,
                    )
                }
            }
        }
    }

    fun onEvent(event: StartupLoginEvent) {
        when (event) {
            is StartupLoginEvent.ProviderClicked -> {
                mutableState.update { it.copy(provider = event.provider, failure = null) }
                if (mutableState.value.consentGranted) {
                    mutableState.update { it.copy(pane = NoipaPane.LOGIN) }
                } else {
                    mutableState.update { it.copy(consentPrompt = true) }
                }
            }
            StartupLoginEvent.ExternalSignInStarted -> externalSignIn.begin()
            StartupLoginEvent.LoginPageReached -> completeLogin(silent = true)
            StartupLoginEvent.LoginCompleted -> completeLogin(silent = false)
            StartupLoginEvent.LoginCancelled -> mutableState.update { it.copy(pane = NoipaPane.HUB, busy = false) }
            is StartupLoginEvent.ConsentAnswered -> answerConsent(event.granted)
            StartupLoginEvent.ContinueWithoutLogin -> {
                if (mutableState.value.hasCachedData) {
                    mutableState.update { it.copy(readyToProceed = true) }
                }
            }
            StartupLoginEvent.FeedbackShown -> mutableState.update { it.copy(failure = null) }
        }
    }

    private fun answerConsent(granted: Boolean) {
        mutableState.update { it.copy(consentPrompt = false) }
        if (!granted) return
        viewModelScope.launch {
            when (val outcome = setConsent(ConsentType.PAYROLL_SYNC, true)) {
                is Outcome.Success -> mutableState.update { it.copy(consentGranted = true, pane = NoipaPane.LOGIN) }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private fun completeLogin(silent: Boolean) {
        if (mutableState.value.busy || mutableState.value.pane != NoipaPane.LOGIN) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val outcome = captureSession()) {
                is Outcome.Success -> {
                    mutableState.update { it.copy(pane = NoipaPane.HUB, busy = false, syncing = true) }
                    val syncOutcome = withTimeoutOrNull(StartupSyncMillis) { sync() }
                        ?: Outcome.Failure(AppError.Network)
                    when (syncOutcome) {
                        is Outcome.Success -> mutableState.update {
                            it.copy(syncing = false, hasCachedData = true, readyToProceed = true)
                        }
                        is Outcome.Failure -> mutableState.update {
                            it.copy(syncing = false, failure = syncOutcome.error)
                        }
                    }
                }
                is Outcome.Failure -> mutableState.update {
                    if (silent && outcome.error == AppError.Unauthorized) it.copy(busy = false)
                    else it.copy(busy = false, failure = outcome.error)
                }
            }
        }
    }
}
