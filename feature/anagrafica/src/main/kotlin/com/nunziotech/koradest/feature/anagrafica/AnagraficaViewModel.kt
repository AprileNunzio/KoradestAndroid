package com.nunziotech.koradest.feature.anagrafica

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.profile.Address
import com.nunziotech.koradest.module.profile.Dependent
import com.nunziotech.koradest.module.profile.FamilyCareStatus
import com.nunziotech.koradest.module.profile.IdentityDocument
import com.nunziotech.koradest.module.profile.ProfileApi
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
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
    noipa: NoipaRepository,
    clock: Clock,
) : ViewModel() {

    private val today = LocalDate.now(clock)
    private val mutableState = MutableStateFlow(AnagraficaUiState(today = today))
    val state: StateFlow<AnagraficaUiState> = mutableState.asStateFlow()
    private var formInitialised = false
    private var latestSnapshot = NoipaSnapshot(null, emptyList(), emptyList(), emptyList())
    private var latestArchive = NoipaArchive()

    init {
        viewModelScope.launch {
            combine(
                api.observe(),
                api.observeCompleteness(),
                api.observeDocumentAlerts(),
                noipa.observeSnapshot(),
                noipa.observeArchive(),
            ) { profile, completeness, alerts, snapshot, archive ->
                latestSnapshot = snapshot
                latestArchive = archive
                val hasNoipa = NoipaProfileImporter.hasData(snapshot, archive)
                mutableState.update { current ->
                    val base = current.copy(
                        loading = false,
                        profile = profile,
                        completeness = completeness,
                        documentAlerts = alerts,
                        noipaAvailable = hasNoipa,
                        familyCare = profile.familyCare,
                    )
                    val next = if (!formInitialised) {
                        formInitialised = true
                        val differs = !profile.domicile.isEmpty && profile.domicile != profile.residence
                        val merged = if (hasNoipa) {
                            NoipaProfileImporter.merge(
                                currentIdentity = profile.identity,
                                currentResidence = profile.residence,
                                currentDomicile = profile.domicile,
                                currentDomicileDiffers = differs,
                                currentContacts = profile.contacts,
                                snapshot = snapshot,
                                archive = archive,
                                today = today,
                            )
                        } else {
                            null
                        }
                        base.copy(
                            identity = merged?.identity ?: profile.identity,
                            residence = merged?.residence ?: profile.residence,
                            domicile = merged?.domicile ?: profile.domicile,
                            domicileDiffersFromResidence = merged?.domicileDiffers ?: differs,
                            contacts = merged?.contacts ?: profile.contacts,
                            notes = profile.notes,
                        )
                    } else {
                        base
                    }
                    next.copy(
                        issues = com.nunziotech.koradest.module.profile.ProfileComplianceChecker.check(
                            profile.copy(identity = next.identity, familyCare = next.familyCare),
                            today,
                        ),
                    )
                }
            }.collect {}
        }
    }

    fun onEvent(event: AnagraficaEvent) {
        when (event) {
            is AnagraficaEvent.TabSelected ->
                mutableState.update { it.copy(selectedTab = event.tab) }
            is AnagraficaEvent.IdentityChanged -> mutableState.update { current ->
                val decoded = com.nunziotech.koradest.module.profile.FiscalCode
                    .birthDateAndSex(event.value.fiscalCode, today.year)
                val updatedIdentity = if (decoded != null) {
                    event.value.copy(
                        birthDate = event.value.birthDate ?: decoded.first,
                        sex = event.value.sex ?: decoded.second,
                    )
                } else {
                    event.value
                }
                current.copy(
                    identity = updatedIdentity,
                    invalidFields = emptySet(),
                    issues = com.nunziotech.koradest.module.profile.ProfileComplianceChecker.check(
                        current.profile.copy(identity = updatedIdentity, familyCare = current.familyCare),
                        today,
                    ),
                )
            }
            is AnagraficaEvent.ResidenceChanged ->
                mutableState.update { it.copy(residence = event.value, invalidFields = emptySet()) }
            is AnagraficaEvent.DomicileDiffersChanged -> mutableState.update {
                it.copy(
                    domicileDiffersFromResidence = event.differs,
                    domicile = if (event.differs) it.domicile else Address(),
                    invalidFields = emptySet(),
                )
            }
            is AnagraficaEvent.DomicileChanged ->
                mutableState.update { it.copy(domicile = event.value, invalidFields = emptySet()) }
            is AnagraficaEvent.ContactsChanged ->
                mutableState.update { it.copy(contacts = event.value, invalidFields = emptySet()) }
            is AnagraficaEvent.FamilyCareChanged -> updateFamilyCare(event.value)
            is AnagraficaEvent.AddDependent -> upsertDependent(event.dependent)
            is AnagraficaEvent.RemoveDependent -> removeDependent(event.id)
            is AnagraficaEvent.AddDocument -> upsertDocument(event.document)
            is AnagraficaEvent.RemoveDocument -> removeDocument(event.id)
            is AnagraficaEvent.NotesChanged -> mutableState.update { it.copy(notes = event.value) }
            AnagraficaEvent.ImportFromNoipa -> importFromNoipa()
            AnagraficaEvent.Save -> save()
            AnagraficaEvent.FeedbackShown ->
                mutableState.update { it.copy(saved = false, failure = null, noipaImportCount = null) }
        }
    }

    private fun updateFamilyCare(status: FamilyCareStatus) {
        mutableState.update { it.copy(familyCare = status) }
        viewModelScope.launch {
            val outcome = api.updateFamilyCare(status)
            if (outcome is Outcome.Failure) {
                mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private fun upsertDependent(dependent: Dependent) {
        viewModelScope.launch {
            when (val outcome = api.upsertDependent(dependent)) {
                is Outcome.Success -> mutableState.update { it.copy(saved = true) }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private fun removeDependent(id: String) {
        viewModelScope.launch {
            api.removeDependent(id)
        }
    }

    private fun upsertDocument(document: IdentityDocument) {
        viewModelScope.launch {
            when (val outcome = api.upsertDocument(document)) {
                is Outcome.Success -> mutableState.update { it.copy(saved = true) }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private fun removeDocument(id: String) {
        viewModelScope.launch {
            api.removeDocument(id)
        }
    }

    private fun importFromNoipa() {
        val current = mutableState.value
        val result = NoipaProfileImporter.merge(
            currentIdentity = current.identity,
            currentResidence = current.residence,
            currentDomicile = current.domicile,
            currentDomicileDiffers = current.domicileDiffersFromResidence,
            currentContacts = current.contacts,
            snapshot = latestSnapshot,
            archive = latestArchive,
            today = today,
        )
        mutableState.update {
            it.copy(
                identity = result.identity,
                residence = result.residence,
                domicile = result.domicile,
                domicileDiffersFromResidence = result.domicileDiffers,
                contacts = result.contacts,
                noipaImportCount = result.importedCount,
                invalidFields = emptySet(),
            )
        }
        if (result.importedCount > 0) save()
    }

    private fun save() {
        val current = mutableState.value
        if (current.saving) return
        val domicileToSave = if (current.domicileDiffersFromResidence) current.domicile else Address()
        mutableState.update { it.copy(saving = true, invalidFields = emptySet(), failure = null) }
        viewModelScope.launch {
            val outcome = firstFailure(
                api.updateIdentity(current.identity),
                api.updateResidence(current.residence),
                api.updateDomicile(domicileToSave),
                api.updateContacts(current.contacts),
                api.updateFamilyCare(current.familyCare),
                api.updateNotes(current.notes),
            )
            mutableState.update {
                if (outcome == null) {
                    it.copy(saving = false, saved = true)
                } else {
                    val validation = outcome.error as? AppError.Validation
                    it.copy(
                        saving = false,
                        failure = outcome.error,
                        invalidFields = validation?.let { v -> setOf(v.field) }.orEmpty(),
                    )
                }
            }
        }
    }

    private fun firstFailure(vararg outcomes: Outcome<Unit>): Outcome.Failure? =
        outcomes.firstNotNullOfOrNull { it as? Outcome.Failure }
}
