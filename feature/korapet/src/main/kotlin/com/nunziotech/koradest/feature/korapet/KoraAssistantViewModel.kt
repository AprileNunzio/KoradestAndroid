package com.nunziotech.koradest.feature.korapet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.ai.api.AiCapability
import com.nunziotech.koradest.core.ai.api.AiDomain
import com.nunziotech.koradest.core.ai.api.AiMessage
import com.nunziotech.koradest.core.ai.api.AiSupportStatus
import com.nunziotech.koradest.core.ai.api.ClarificationQuestion
import com.nunziotech.koradest.core.ai.api.KoraEvent
import com.nunziotech.koradest.core.ai.api.KoraMood
import com.nunziotech.koradest.core.ai.api.KoraOrchestrator
import com.nunziotech.koradest.core.ai.api.PendingAction
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KoraChatUiState(
    val capability: AiCapability = AiCapability(
        status = AiSupportStatus.UNAVAILABLE,
        engineName = "Kora Rules (Locale)",
        supportsStreaming = true,
        supportsSummarization = true,
        supportsStructuredJson = false,
    ),
    val mood: KoraMood = KoraMood.IDLE,
    val messages: List<AiMessage> = emptyList(),
    val streamingText: String = "",
    val input: String = "",
    val pendingAction: PendingAction? = null,
    val clarification: ClarificationQuestion? = null,
    val warning: String? = null,
    val errorText: String? = null,
) {
    val isBusy: Boolean
        get() = mood == KoraMood.THINKING || mood == KoraMood.SPEAKING
}

@HiltViewModel
class KoraAssistantViewModel @Inject constructor(
    private val orchestrator: KoraOrchestrator,
) : ViewModel() {

    private val sessionId = UUID.randomUUID().toString()
    private val mutableState = MutableStateFlow(KoraChatUiState(capability = orchestrator.capability.value))
    val state: StateFlow<KoraChatUiState> = mutableState.asStateFlow()

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            orchestrator.capability.collect { cap ->
                mutableState.update { it.copy(capability = cap) }
            }
        }
        viewModelScope.launch {
            orchestrator.observeHistory(sessionId).collect { history ->
                mutableState.update { it.copy(messages = history) }
            }
        }
    }

    fun onInputChanged(value: String) {
        mutableState.update { it.copy(input = value, errorText = null) }
    }

    fun send(query: String = state.value.input, hintDomain: AiDomain? = null) {
        val text = query.trim()
        if (text.isEmpty() || state.value.isBusy) return
        mutableState.update {
            it.copy(input = "", streamingText = "", clarification = null, warning = null, errorText = null)
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            orchestrator.ask(sessionId, text, hintDomain).collect { event ->
                when (event) {
                    is KoraEvent.StateChanged -> mutableState.update { it.copy(mood = event.mood) }
                    is KoraEvent.TextDelta -> mutableState.update { it.copy(streamingText = it.streamingText + event.chunk) }
                    is KoraEvent.AnswerReady -> mutableState.update {
                        it.copy(streamingText = "", warning = event.warning, mood = KoraMood.IDLE)
                    }
                    is KoraEvent.ClarificationNeeded -> mutableState.update {
                        it.copy(streamingText = "", clarification = event.question, mood = KoraMood.CLARIFYING)
                    }
                    is KoraEvent.ActionProposed -> mutableState.update {
                        it.copy(pendingAction = event.action, mood = KoraMood.ACTION_READY)
                    }
                    is KoraEvent.ActionCompleted -> mutableState.update {
                        it.copy(pendingAction = null, mood = KoraMood.IDLE)
                    }
                    is KoraEvent.Failed -> mutableState.update {
                        it.copy(streamingText = "", errorText = event.error.message, mood = KoraMood.ERROR)
                    }
                }
            }
        }
    }

    fun confirmAction(action: PendingAction) {
        viewModelScope.launch {
            when (val outcome = orchestrator.confirmAction(action)) {
                is Outcome.Success -> mutableState.update { it.copy(pendingAction = null, mood = KoraMood.IDLE) }
                is Outcome.Failure -> mutableState.update { it.copy(pendingAction = null, errorText = outcome.error.toString(), mood = KoraMood.ERROR) }
            }
        }
    }

    fun cancelAction(actionId: String) {
        viewModelScope.launch {
            orchestrator.cancelAction(actionId)
            mutableState.update { it.copy(pendingAction = null, mood = KoraMood.IDLE) }
        }
    }

    /** Clears ephemeral in-memory history whenever the chat sheet is dismissed. */
    fun resetSession() {
        activeJob?.cancel()
        orchestrator.stop()
        viewModelScope.launch {
            orchestrator.clearSession(sessionId)
        }
        mutableState.update {
            KoraChatUiState(capability = orchestrator.capability.value)
        }
    }

    override fun onCleared() {
        orchestrator.stop()
    }
}
