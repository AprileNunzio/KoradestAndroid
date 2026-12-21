package com.nunziotech.koradest.core.ai.orchestrator

import com.nunziotech.koradest.core.ai.api.AiMemoryStore
import com.nunziotech.koradest.core.ai.api.AiMessage
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Ephemeral in-memory chat history: cleared automatically when Kora closes or the session ends. */
@Singleton
class InMemoryAiMemoryStore @Inject constructor() : AiMemoryStore {

    private val sessions = MutableStateFlow<Map<String, List<AiMessage>>>(emptyMap())

    override fun observe(sessionId: String): Flow<List<AiMessage>> =
        sessions.map { it[sessionId].orEmpty() }

    override suspend fun append(sessionId: String, message: AiMessage) {
        sessions.value = sessions.value.toMutableMap().apply {
            put(sessionId, (get(sessionId).orEmpty() + message).takeLast(MAX_MESSAGES_PER_SESSION))
        }
    }

    override suspend fun clearSession(sessionId: String) {
        sessions.value = sessions.value - sessionId
    }

    override suspend fun clearAll() {
        sessions.value = emptyMap()
    }

    companion object {
        private const val MAX_MESSAGES_PER_SESSION = 40
    }
}
