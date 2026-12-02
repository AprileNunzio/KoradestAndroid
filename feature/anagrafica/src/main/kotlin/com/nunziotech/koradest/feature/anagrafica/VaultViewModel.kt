package com.nunziotech.koradest.feature.anagrafica

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.repository.VaultRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.VaultCategory
import com.nunziotech.koradest.core.model.VaultDocument
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VaultUiState(
    val today: LocalDate,
    val documents: List<VaultDocument> = emptyList(),
    val pendingUri: String? = null,
    val dialogOpen: Boolean = false,
    val title: String = "",
    val category: VaultCategory = VaultCategory.CONTRACT,
    val expiresOn: LocalDate? = null,
    val notes: String = "",
    val busy: Boolean = false,
    val exportingDocId: String? = null,
    val savedNotice: Boolean = false,
    val exportedNotice: Boolean = false,
    val failure: AppError? = null,
)

sealed interface VaultEvent {
    data class FilePicked(val uri: String?) : VaultEvent
    data class TitleChanged(val value: String) : VaultEvent
    data class CategorySelected(val category: VaultCategory) : VaultEvent
    data class ExpiryChanged(val date: LocalDate?) : VaultEvent
    data class NotesChanged(val value: String) : VaultEvent
    data object SaveClicked : VaultEvent
    data object DialogDismissed : VaultEvent
    data class DeleteClicked(val id: String) : VaultEvent
    data class ExportRequested(val id: String) : VaultEvent
    data class ExportTargetChosen(val uri: String?) : VaultEvent
    data object FeedbackShown : VaultEvent
}

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val repository: VaultRepository,
    private val fileIo: VaultFileIo,
    clock: Clock,
) : ViewModel() {

    private val mutableState = MutableStateFlow(VaultUiState(today = LocalDate.now(clock)))
    val state: StateFlow<VaultUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeAll().collect { docs ->
                mutableState.update { it.copy(documents = docs) }
            }
        }
    }

    fun onEvent(event: VaultEvent) {
        when (event) {
            is VaultEvent.FilePicked -> {
                val uri = event.uri ?: return
                mutableState.update {
                    it.copy(
                        pendingUri = uri,
                        dialogOpen = true,
                        title = "",
                        category = VaultCategory.CONTRACT,
                        expiresOn = null,
                        notes = "",
                        failure = null,
                    )
                }
            }
            is VaultEvent.TitleChanged -> mutableState.update { it.copy(title = event.value.take(120)) }
            is VaultEvent.CategorySelected -> mutableState.update { it.copy(category = event.category) }
            is VaultEvent.ExpiryChanged -> mutableState.update { it.copy(expiresOn = event.date) }
            is VaultEvent.NotesChanged -> mutableState.update { it.copy(notes = event.value.take(300)) }
            VaultEvent.SaveClicked -> save()
            VaultEvent.DialogDismissed -> mutableState.update { it.copy(dialogOpen = false, pendingUri = null) }
            is VaultEvent.DeleteClicked -> delete(event.id)
            is VaultEvent.ExportRequested -> mutableState.update { it.copy(exportingDocId = event.id) }
            is VaultEvent.ExportTargetChosen -> export(event.uri)
            VaultEvent.FeedbackShown -> mutableState.update {
                it.copy(savedNotice = false, exportedNotice = false, failure = null)
            }
        }
    }

    private fun save() {
        val current = mutableState.value
        val uri = current.pendingUri ?: return
        if (current.busy || current.title.isBlank()) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            val file = fileIo.read(uri)
            if (file == null) {
                mutableState.update { it.copy(busy = false, failure = AppError.Storage) }
                return@launch
            }
            when (val outcome = repository.add(current.title, current.category, current.expiresOn, file.mimeType, current.notes, file.bytes)) {
                is Outcome.Success -> mutableState.update {
                    it.copy(busy = false, dialogOpen = false, pendingUri = null, savedNotice = true)
                }
                is Outcome.Failure -> mutableState.update {
                    it.copy(busy = false, failure = outcome.error)
                }
            }
        }
    }

    private fun delete(id: String) {
        viewModelScope.launch {
            val outcome = repository.delete(id)
            if (outcome is Outcome.Failure) mutableState.update { it.copy(failure = outcome.error) }
        }
    }

    private fun export(uri: String?) {
        val id = mutableState.value.exportingDocId
        mutableState.update { it.copy(exportingDocId = null) }
        if (id == null || uri == null) return
        viewModelScope.launch {
            when (val bytesOutcome = repository.readBytes(id)) {
                is Outcome.Failure -> mutableState.update { it.copy(failure = bytesOutcome.error) }
                is Outcome.Success -> try {
                    val stream = fileIo.openExport(uri)
                    if (stream == null) {
                        mutableState.update { it.copy(failure = AppError.Storage) }
                    } else {
                        stream.use {
                            it.write(bytesOutcome.value)
                            it.flush()
                        }
                        mutableState.update { it.copy(exportedNotice = true) }
                    }
                } catch (_: IOException) {
                    mutableState.update { it.copy(failure = AppError.Storage) }
                }
            }
        }
    }
}
