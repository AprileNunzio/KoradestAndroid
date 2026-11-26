package com.nunziotech.koradest.feature.anagrafica

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.profile.ProfileApi
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AnagraficaViewModel @Inject constructor(
    private val api: ProfileApi,
) : ViewModel() {

    private val mutableState = MutableStateFlow(AnagraficaUiState())
    val state: StateFlow<AnagraficaUiState> = mutableState.asStateFlow()
    private var formInitialised = false

    init {
        viewModelScope.launch {
            combine(api.observe(), api.observeCompleteness(), api.observeDocumentAlerts()) { profile, completeness, alerts ->
                Triple(profile, completeness, alerts)
            }.collect { (profile, completeness, alerts) ->
                mutableState.update { current ->
                    val base = current.copy(loading = false, profile = profile, completeness = completeness, alerts = alerts)
                    if (formInitialised) {
                        base
                    } else {
                        formInitialised = true
                        base.copy(
                            identity = profile.identity,
                            residence = profile.residence,
                            domicile = profile.domicile,
                            contacts = profile.contacts,
                            notes = profile.notes,
                        )
                    }
                }
            }
        }
    }

    fun onEvent(event: AnagraficaEvent) {
        when (event) {
            is AnagraficaEvent.IdentityChanged -> mutableState.update { it.copy(identity = event.value, invalidFields = emptySet()) }
            is AnagraficaEvent.ResidenceChanged -> mutableState.update { it.copy(residence = event.value, invalidFields = emptySet()) }
            is AnagraficaEvent.DomicileChanged -> mutableState.update { it.copy(domicile = event.value, invalidFields = emptySet()) }
            is AnagraficaEvent.ContactsChanged -> mutableState.update { it.copy(contacts = event.value, invalidFields = emptySet()) }
            is AnagraficaEvent.NotesChanged -> mutableState.update { it.copy(notes = event.value) }
            AnagraficaEvent.Save -> save()
            is AnagraficaEvent.AddDocument -> run { api.upsertDocument(event.value) }
            is AnagraficaEvent.RemoveDocument -> run { api.removeDocument(event.id) }
            is AnagraficaEvent.AddEducation -> run { api.upsertEducation(event.value) }
            is AnagraficaEvent.RemoveEducation -> run { api.removeEducation(event.id) }
            is AnagraficaEvent.AddBankAccount -> run { api.upsertBankAccount(event.value) }
            is AnagraficaEvent.RemoveBankAccount -> run { api.removeBankAccount(event.id) }
            is AnagraficaEvent.AddDependent -> run { api.upsertDependent(event.value) }
            is AnagraficaEvent.RemoveDependent -> run { api.removeDependent(event.id) }
            AnagraficaEvent.FeedbackShown -> mutableState.update { it.copy(saved = false, failure = null) }
        }
    }

    private fun run(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            val outcome = block()
            if (outcome is Outcome.Failure) mutableState.update { it.copy(failure = outcome.error) }
        }
    }

    private fun save() {
        val current = mutableState.value
        if (current.saving) return
        mutableState.update { it.copy(saving = true, invalidFields = emptySet(), failure = null) }
        viewModelScope.launch {
            val outcome = firstFailure(
                api.updateIdentity(current.identity),
                api.updateResidence(current.residence),
                api.updateDomicile(current.domicile),
                api.updateContacts(current.contacts),
                api.updateNotes(current.notes),
            )
            mutableState.update {
                if (outcome == null) {
                    it.copy(saving = false, saved = true)
                } else {
                    val validation = outcome.error as? AppError.Validation
                    it.copy(saving = false, failure = outcome.error, invalidFields = validation?.let { v -> setOf(v.field) }.orEmpty())
                }
            }
        }
    }

    private fun firstFailure(vararg outcomes: Outcome<Unit>): Outcome.Failure? =
        outcomes.firstNotNullOfOrNull { it as? Outcome.Failure }
}
