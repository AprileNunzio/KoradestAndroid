package com.nunziotech.koradest.feature.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.CompleteOnboardingUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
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

data class OnboardingUiState(
    val payrollConsent: Boolean = false,
    val healthConsent: Boolean = false,
    val noticeAcknowledged: Boolean = false,
    val saving: Boolean = false,
    val completed: Boolean = false,
    val failure: AppError? = null,
)

sealed interface OnboardingEvent {
    data class PayrollConsentChanged(val granted: Boolean) : OnboardingEvent
    data class HealthConsentChanged(val granted: Boolean) : OnboardingEvent
    data class NoticeAcknowledged(val acknowledged: Boolean) : OnboardingEvent
    data object Continue : OnboardingEvent
    data object FailureShown : OnboardingEvent
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val setConsent: SetConsentUseCase,
    private val completeOnboarding: CompleteOnboardingUseCase,
) : ViewModel() {

    private val mutableState = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = mutableState.asStateFlow()

    fun onEvent(event: OnboardingEvent) {
        when (event) {
            is OnboardingEvent.PayrollConsentChanged -> mutableState.update { it.copy(payrollConsent = event.granted) }
            is OnboardingEvent.HealthConsentChanged -> mutableState.update { it.copy(healthConsent = event.granted) }
            is OnboardingEvent.NoticeAcknowledged -> mutableState.update { it.copy(noticeAcknowledged = event.acknowledged) }
            OnboardingEvent.Continue -> finish()
            OnboardingEvent.FailureShown -> mutableState.update { it.copy(failure = null) }
        }
    }

    private fun finish() {
        val current = mutableState.value
        if (!current.noticeAcknowledged || current.saving) return
        mutableState.update { it.copy(saving = true) }
        viewModelScope.launch {
            val consents = listOf(
                ConsentType.PAYROLL_SYNC to current.payrollConsent,
                ConsentType.HEALTH_DATA to current.healthConsent,
            )
            for ((type, granted) in consents) {
                val outcome = setConsent(type, granted)
                if (outcome is Outcome.Failure) {
                    mutableState.update { it.copy(saving = false, failure = outcome.error) }
                    return@launch
                }
            }
            when (val outcome = completeOnboarding()) {
                is Outcome.Success -> mutableState.update { it.copy(saving = false, completed = true) }
                is Outcome.Failure -> mutableState.update { it.copy(saving = false, failure = outcome.error) }
            }
        }
    }
}
