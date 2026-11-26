package com.nunziotech.koradest.feature.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.EraseAllDataUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveAuditLogUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditLogEntry
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ErasureUiState(
    val dialogOpen: Boolean = false,
    val confirmation: String = "",
    val erasing: Boolean = false,
    val erased: Boolean = false,
    val failure: AppError? = null,
) {
    val confirmed: Boolean
        get() = confirmation.trim() == ErasureViewModel.ConfirmationWord
}

sealed interface ErasureEvent {
    data object Open : ErasureEvent
    data object Dismiss : ErasureEvent
    data class ConfirmationChanged(val value: String) : ErasureEvent
    data object Confirm : ErasureEvent
    data object FailureShown : ErasureEvent
}

@HiltViewModel
class ErasureViewModel @Inject constructor(private val eraseAll: EraseAllDataUseCase) : ViewModel() {

    private val mutableState = MutableStateFlow(ErasureUiState())
    val state: StateFlow<ErasureUiState> = mutableState.asStateFlow()

    fun onEvent(event: ErasureEvent) {
        when (event) {
            ErasureEvent.Open -> mutableState.update { it.copy(dialogOpen = true, confirmation = "") }
            ErasureEvent.Dismiss -> mutableState.update { if (it.erasing) it else it.copy(dialogOpen = false, confirmation = "") }
            is ErasureEvent.ConfirmationChanged -> mutableState.update { it.copy(confirmation = event.value) }
            ErasureEvent.Confirm -> erase()
            ErasureEvent.FailureShown -> mutableState.update { it.copy(failure = null) }
        }
    }

    private fun erase() {
        val current = mutableState.value
        if (!current.confirmed || current.erasing) return
        mutableState.update { it.copy(erasing = true) }
        viewModelScope.launch {
            when (val outcome = eraseAll()) {
                is Outcome.Success -> mutableState.update { it.copy(erasing = false, dialogOpen = false, erased = true) }
                is Outcome.Failure -> mutableState.update { it.copy(erasing = false, dialogOpen = false, failure = outcome.error) }
            }
        }
    }

    companion object {
        const val ConfirmationWord = "ELIMINA"
    }
}

data class AuditUiState(val loading: Boolean = true, val entries: ImmutableList<AuditLogEntry> = persistentListOf())

@HiltViewModel
class AuditViewModel @Inject constructor(observeAudit: ObserveAuditLogUseCase) : ViewModel() {

    private val mutableState = MutableStateFlow(AuditUiState())
    val state: StateFlow<AuditUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            observeAudit().collect { entries -> mutableState.update { AuditUiState(loading = false, entries = entries.toImmutableList()) } }
        }
    }
}
