package com.nunziotech.koradest.feature.noipa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.CaptureNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveConsentsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaSessionUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.domain.usecase.SignOutNoipaUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncNoipaUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class NoipaViewModel @Inject constructor(
    observeNoipa: ObserveNoipaUseCase,
    observeSession: ObserveNoipaSessionUseCase,
    observeConsents: ObserveConsentsUseCase,
    private val captureSession: CaptureNoipaSessionUseCase,
    private val sync: SyncNoipaUseCase,
    private val signOut: SignOutNoipaUseCase,
    private val setConsent: SetConsentUseCase,
) : ViewModel() {

    private val mutableState = MutableStateFlow(NoipaUiState())
    val state: StateFlow<NoipaUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            observeNoipa().collect { snapshot ->
                mutableState.update { current ->
                    current.copy(
                        loading = false,
                        snapshot = snapshot,
                        selectedYear = current.selectedYear ?: snapshot.payslips.maxOfOrNull { it.referenceMonth.year },
                    )
                }
            }
        }
        viewModelScope.launch { observeSession().collect { session -> mutableState.update { it.copy(session = session) } } }
        viewModelScope.launch {
            observeConsents().collect { records ->
                val granted = records.any { it.type == ConsentType.PAYROLL_SYNC && it.granted }
                mutableState.update { it.copy(consentGranted = granted) }
            }
        }
    }

    fun onEvent(event: NoipaEvent) {
        when (event) {
            is NoipaEvent.LoginClicked -> {
                mutableState.update { it.copy(provider = event.provider) }
                requestLogin()
            }
            NoipaEvent.LoginPageReached -> completeLogin(silent = true)
            NoipaEvent.LoginCompleted -> completeLogin(silent = false)
            is NoipaEvent.CertificateSelected -> mutableState.update { it.copy(selectedCertificateId = event.id) }
            NoipaEvent.LoginCancelled -> mutableState.update { it.copy(pane = NoipaPane.HUB) }
            NoipaEvent.SyncClicked -> synchronize()
            NoipaEvent.SignOutClicked -> mutableState.update { it.copy(signOutPrompt = true) }
            NoipaEvent.SignOutConfirmed -> performSignOut()
            NoipaEvent.SignOutDismissed -> mutableState.update { it.copy(signOutPrompt = false) }
            is NoipaEvent.ConsentAnswered -> answerConsent(event.granted)
            is NoipaEvent.YearSelected -> mutableState.update { it.copy(selectedYear = event.year) }
            is NoipaEvent.PayslipSelected -> mutableState.update { it.copy(selectedPayslipId = event.id) }
            NoipaEvent.FeedbackShown -> mutableState.update { it.copy(failure = null, syncedNotice = false) }
        }
    }

    private fun requestLogin() {
        if (!mutableState.value.consentGranted) {
            mutableState.update { it.copy(consentPrompt = PendingAction.LOGIN) }
        } else {
            mutableState.update { it.copy(pane = NoipaPane.LOGIN) }
        }
    }

    private fun completeLogin(silent: Boolean) {
        if (mutableState.value.busy || mutableState.value.pane != NoipaPane.LOGIN) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val outcome = captureSession()) {
                is Outcome.Success -> {
                    mutableState.update { it.copy(busy = false, pane = NoipaPane.HUB) }
                    synchronize()
                }
                is Outcome.Failure -> mutableState.update {
                    if (silent && outcome.error == AppError.Unauthorized) it.copy(busy = false)
                    else it.fail(outcome.error, keepPane = true)
                }
            }
        }
    }

    private fun synchronize() {
        val current = mutableState.value
        if (current.busy) return
        if (!current.consentGranted) {
            mutableState.update { it.copy(consentPrompt = PendingAction.SYNC) }
            return
        }
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val outcome = sync()) {
                is Outcome.Success -> mutableState.update { it.copy(busy = false, syncedNotice = true) }
                is Outcome.Failure -> mutableState.update { it.fail(outcome.error, keepPane = false) }
            }
        }
    }

    private fun performSignOut() {
        mutableState.update { it.copy(signOutPrompt = false, busy = true) }
        viewModelScope.launch {
            when (val outcome = signOut()) {
                is Outcome.Success -> mutableState.update { it.copy(busy = false, selectedPayslipId = null, selectedCertificateId = null) }
                is Outcome.Failure -> mutableState.update { it.fail(outcome.error, keepPane = false) }
            }
        }
    }

    private fun answerConsent(granted: Boolean) {
        val pending = mutableState.value.consentPrompt
        mutableState.update { it.copy(consentPrompt = null) }
        if (!granted || pending == null) return
        viewModelScope.launch {
            when (val outcome = setConsent(ConsentType.PAYROLL_SYNC, true)) {
                is Outcome.Success -> {
                    mutableState.update { it.copy(consentGranted = true) }
                    when (pending) {
                        PendingAction.LOGIN -> requestLogin()
                        PendingAction.SYNC -> synchronize()
                    }
                }
                is Outcome.Failure -> mutableState.update { it.fail(outcome.error, keepPane = false) }
            }
        }
    }

    private fun NoipaUiState.fail(error: AppError, keepPane: Boolean): NoipaUiState = copy(
        busy = false,
        failure = error,
        pane = if (keepPane) pane else NoipaPane.HUB,
    )
}
