package com.nunziotech.koradest.feature.assenze

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.DeleteAbsenceUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveAbsencesUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveLeaveAndNaspiUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSickLeaveStatsUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveAbsenceUseCase
import com.nunziotech.koradest.core.domain.usecase.SetConsentUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AbsencesViewModel @Inject constructor(
    observeAbsences: ObserveAbsencesUseCase,
    observeStats: ObserveSickLeaveStatsUseCase,
    observeLeaveAndNaspi: ObserveLeaveAndNaspiUseCase,
    observeCompliance: com.nunziotech.koradest.core.domain.usecase.ObserveAbsenceComplianceUseCase,
    observeSettings: ObserveSettingsUseCase,
    private val saveAbsence: SaveAbsenceUseCase,
    private val deleteAbsence: DeleteAbsenceUseCase,
    private val setConsent: SetConsentUseCase,
) : ViewModel() {

    private val mutableState = MutableStateFlow(AbsencesUiState())
    val state: StateFlow<AbsencesUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                observeAbsences(),
                observeStats(),
                observeLeaveAndNaspi(),
                observeCompliance(),
                observeSettings(),
            ) { absences, stats, overview, compliance, settings ->
                mutableState.update {
                    it.copy(
                        loading = false,
                        inService = compliance.inService,
                        issues = compliance.issues,
                        absences = absences.toImmutableList(),
                        stats = stats,
                        leave = overview.leave,
                        naspi = overview.naspi,
                        outlook = overview.outlook,
                        amountsHidden = settings.hideAmounts,
                    )
                }
            }.collect {}
        }
    }

    fun onEvent(event: AbsencesEvent) {
        when (event) {
            AbsencesEvent.AddClicked -> if (mutableState.value.inService) {
                mutableState.update {
                    it.copy(editor = AbsenceForm(id = UUID.randomUUID().toString()), invalidFields = emptySet())
                }
            }
            is AbsencesEvent.EditClicked -> if (mutableState.value.inService) {
                mutableState.update {
                    it.copy(editor = event.absence.toForm(), invalidFields = emptySet())
                }
            }
            is AbsencesEvent.EditorChanged -> mutableState.update { it.copy(editor = event.form, invalidFields = emptySet()) }
            AbsencesEvent.EditorDismissed -> mutableState.update { it.copy(editor = null, invalidFields = emptySet(), consentPrompt = false) }
            AbsencesEvent.SaveClicked -> save()
            is AbsencesEvent.ConsentAnswered -> answerConsent(event.granted)
            is AbsencesEvent.DeleteRequested -> mutableState.update { it.copy(deleteCandidate = event.absence) }
            AbsencesEvent.DeleteConfirmed -> delete()
            AbsencesEvent.DeleteDismissed -> mutableState.update { it.copy(deleteCandidate = null) }
            AbsencesEvent.FailureShown -> mutableState.update { it.copy(failure = null) }
        }
    }

    private fun save() {
        val form = mutableState.value.editor ?: return
        val absence = form.toAbsence()
        if (absence == null) {
            mutableState.update {
                it.copy(
                    invalidFields = buildSet {
                        if (form.startDate == null) add("startDate")
                        if (form.endDate == null) add("endDate")
                    },
                )
            }
            return
        }
        viewModelScope.launch {
            when (val outcome = saveAbsence(absence)) {
                is Outcome.Success -> mutableState.update { it.copy(editor = null, invalidFields = emptySet()) }
                is Outcome.Failure -> mutableState.update {
                    when (val error = outcome.error) {
                        AppError.ConsentMissing -> it.copy(consentPrompt = true)
                        is AppError.Validation -> it.copy(invalidFields = setOf(error.field))
                        else -> it.copy(failure = error)
                    }
                }
            }
        }
    }

    private fun answerConsent(granted: Boolean) {
        mutableState.update { it.copy(consentPrompt = false) }
        if (!granted) return
        viewModelScope.launch {
            when (val outcome = setConsent(ConsentType.HEALTH_DATA, true)) {
                is Outcome.Success -> save()
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private fun delete() {
        val candidate = mutableState.value.deleteCandidate ?: return
        mutableState.update { it.copy(deleteCandidate = null) }
        viewModelScope.launch {
            val outcome = deleteAbsence(candidate.id)
            if (outcome is Outcome.Failure) mutableState.update { it.copy(failure = outcome.error) }
        }
    }
}
