package com.nunziotech.koradest.feature.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ExportDataUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ExportFormat
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.io.OutputStream
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

fun interface ExportDestination {
    suspend fun open(destination: String): OutputStream?
}

data class ExportUiState(
    val format: ExportFormat = ExportFormat.JSON,
    val passphrase: String = "",
    val confirmation: String = "",
    val invalidFields: Set<String> = emptySet(),
    val awaitingDestination: String? = null,
    val exporting: Boolean = false,
    val completed: Boolean = false,
    val failure: AppError? = null,
)

sealed interface ExportEvent {
    data class FormatSelected(val format: ExportFormat) : ExportEvent
    data class PassphraseChanged(val value: String) : ExportEvent
    data class ConfirmationChanged(val value: String) : ExportEvent
    data object ExportClicked : ExportEvent
    data class DestinationChosen(val destination: String?) : ExportEvent
    data object ResultShown : ExportEvent
}

@HiltViewModel
class ExportViewModel @Inject constructor(
    private val exportData: ExportDataUseCase,
    private val destination: ExportDestination,
    private val clock: Clock,
) : ViewModel() {

    private val mutableState = MutableStateFlow(ExportUiState())
    val state: StateFlow<ExportUiState> = mutableState.asStateFlow()
    private var pending: CharArray? = null

    fun onEvent(event: ExportEvent) {
        when (event) {
            is ExportEvent.FormatSelected -> mutableState.update { it.copy(format = event.format) }
            is ExportEvent.PassphraseChanged -> mutableState.update { it.copy(passphrase = event.value, invalidFields = emptySet()) }
            is ExportEvent.ConfirmationChanged -> mutableState.update { it.copy(confirmation = event.value, invalidFields = emptySet()) }
            ExportEvent.ExportClicked -> request()
            is ExportEvent.DestinationChosen -> export(event.destination)
            ExportEvent.ResultShown -> mutableState.update { it.copy(completed = false, failure = null) }
        }
    }

    private fun request() {
        val current = mutableState.value
        if (current.exporting) return
        val invalid = buildSet {
            if (current.passphrase.length < ExportDataUseCase.MinPassphraseLength) add(ExportDataUseCase.PassphraseField)
            if (current.confirmation != current.passphrase) add(ConfirmationField)
        }
        if (invalid.isNotEmpty()) {
            mutableState.update { it.copy(invalidFields = invalid) }
            return
        }
        pending = current.passphrase.toCharArray()
        val extension = if (current.format == ExportFormat.JSON) "json" else "pdf"
        val name = "koradest-export-${LocalDate.now(clock)}.$extension.kdx"
        mutableState.update { it.copy(passphrase = "", confirmation = "", awaitingDestination = name) }
    }

    private fun export(target: String?) {
        val passphrase = pending
        pending = null
        val format = mutableState.value.format
        mutableState.update { it.copy(awaitingDestination = null) }
        if (passphrase == null) return
        if (target == null) {
            passphrase.fill('\u0000')
            return
        }
        mutableState.update { it.copy(exporting = true) }
        viewModelScope.launch {
            val outcome = try {
                val stream = destination.open(target)
                if (stream == null) {
                    passphrase.fill('\u0000')
                    Outcome.Failure(AppError.Storage)
                } else {
                    stream.use { exportData(format, passphrase, it) }
                }
            } catch (_: IOException) {
                passphrase.fill('\u0000')
                Outcome.Failure(AppError.Storage)
            }
            mutableState.update {
                when (outcome) {
                    is Outcome.Success -> it.copy(exporting = false, completed = true)
                    is Outcome.Failure -> it.copy(exporting = false, failure = outcome.error)
                }
            }
        }
    }

    override fun onCleared() {
        pending?.fill('\u0000')
    }

    companion object {
        const val ConfirmationField = "confirmation"
    }
}
