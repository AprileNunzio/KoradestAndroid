package com.nunziotech.koradest.feature.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ExportDataUseCase
import com.nunziotech.koradest.core.domain.usecase.InspectBackupUseCase
import com.nunziotech.koradest.core.domain.usecase.RestoreBackupUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BackupSummary
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

fun interface RestoreSource {
    suspend fun open(uri: String): InputStream?
}

data class RestoreUiState(
    val sourceUri: String? = null,
    val passphrase: String = "",
    val invalidPassphrase: Boolean = false,
    val busy: Boolean = false,
    val preview: BackupSummary? = null,
    val confirmOpen: Boolean = false,
    val restored: BackupSummary? = null,
    val failure: AppError? = null,
)

sealed interface RestoreEvent {
    data class FileChosen(val uri: String?) : RestoreEvent
    data class PassphraseChanged(val value: String) : RestoreEvent
    data object InspectClicked : RestoreEvent
    data object RestoreRequested : RestoreEvent
    data object RestoreConfirmed : RestoreEvent
    data object RestoreDismissed : RestoreEvent
    data object ClearPreview : RestoreEvent
    data object ResultShown : RestoreEvent
}

@HiltViewModel
class RestoreViewModel @Inject constructor(
    private val inspectBackup: InspectBackupUseCase,
    private val restoreBackup: RestoreBackupUseCase,
    private val source: RestoreSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(RestoreUiState())
    val state: StateFlow<RestoreUiState> = mutableState.asStateFlow()
    private var verifiedPassphrase: CharArray? = null

    fun onEvent(event: RestoreEvent) {
        when (event) {
            is RestoreEvent.FileChosen -> {
                wipePending()
                mutableState.update {
                    it.copy(
                        sourceUri = event.uri,
                        preview = null,
                        restored = null,
                        failure = null,
                        confirmOpen = false,
                    )
                }
            }
            is RestoreEvent.PassphraseChanged -> mutableState.update {
                it.copy(passphrase = event.value, invalidPassphrase = false, failure = null)
            }
            RestoreEvent.InspectClicked -> inspect()
            RestoreEvent.RestoreRequested -> mutableState.update { it.copy(confirmOpen = it.preview != null) }
            RestoreEvent.RestoreDismissed -> mutableState.update { it.copy(confirmOpen = false) }
            RestoreEvent.RestoreConfirmed -> applyRestore()
            RestoreEvent.ClearPreview -> {
                wipePending()
                mutableState.update { it.copy(preview = null, confirmOpen = false, failure = null) }
            }
            RestoreEvent.ResultShown -> mutableState.update { it.copy(restored = null, failure = null) }
        }
    }

    private fun inspect() {
        val current = mutableState.value
        val uri = current.sourceUri ?: return
        if (current.busy) return
        if (current.passphrase.isEmpty()) {
            mutableState.update { it.copy(invalidPassphrase = true) }
            return
        }
        val chars = current.passphrase.toCharArray()
        val copyForInspect = chars.copyOf()
        mutableState.update { it.copy(busy = true, passphrase = "", failure = null, restored = null) }
        viewModelScope.launch {
            val outcome = openAndRun(uri, copyForInspect) { stream, key -> inspectBackup(key, stream) }
            when (outcome) {
                is Outcome.Success -> {
                    wipePending()
                    verifiedPassphrase = chars
                    mutableState.update { it.copy(busy = false, preview = outcome.value) }
                }
                is Outcome.Failure -> {
                    chars.fill('\u0000')
                    mutableState.update {
                        it.copy(
                            busy = false,
                            preview = null,
                            failure = outcome.error,
                            invalidPassphrase = outcome.error == AppError.Validation(ExportDataUseCase.PassphraseField),
                        )
                    }
                }
            }
        }
    }

    private fun applyRestore() {
        val current = mutableState.value
        val uri = current.sourceUri ?: return
        val key = verifiedPassphrase ?: return
        verifiedPassphrase = null
        if (current.busy) {
            key.fill('\u0000')
            return
        }
        mutableState.update { it.copy(busy = true, confirmOpen = false, failure = null) }
        viewModelScope.launch {
            val outcome = openAndRun(uri, key) { stream, pass -> restoreBackup(pass, stream) }
            mutableState.update {
                when (outcome) {
                    is Outcome.Success -> it.copy(busy = false, preview = null, restored = outcome.value, sourceUri = null)
                    is Outcome.Failure -> it.copy(busy = false, failure = outcome.error)
                }
            }
        }
    }

    private suspend fun openAndRun(
        uri: String,
        passphrase: CharArray,
        block: suspend (InputStream, CharArray) -> Outcome<BackupSummary>,
    ): Outcome<BackupSummary> = try {
        val stream = source.open(uri)
        if (stream == null) {
            passphrase.fill('\u0000')
            Outcome.Failure(AppError.Storage)
        } else {
            stream.use { block(it, passphrase) }
        }
    } catch (_: IOException) {
        passphrase.fill('\u0000')
        Outcome.Failure(AppError.Storage)
    }

    private fun wipePending() {
        verifiedPassphrase?.fill('\u0000')
        verifiedPassphrase = null
    }

    override fun onCleared() {
        wipePending()
    }
}
