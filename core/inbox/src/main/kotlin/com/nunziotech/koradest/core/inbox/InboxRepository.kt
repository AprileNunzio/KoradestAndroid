package com.nunziotech.koradest.core.inbox

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Singleton
class InboxRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(InboxMessage.serializer())
    private val lock = Any()
    private val state = MutableStateFlow(InboxLog(load()))

    val log: StateFlow<InboxLog> = state.asStateFlow()

    fun unreadCount(): Int = state.value.unreadCount

    fun add(message: InboxMessage) = mutate { it.add(message) }

    fun markRead(id: String) = mutate { it.markRead(id) }

    fun markAllRead() = mutate { it.markAllRead() }

    fun remove(id: String) = mutate { it.remove(id) }

    fun clear() = mutate { it.clear() }

    private fun mutate(transform: (InboxLog) -> InboxLog) {
        synchronized(lock) {
            val updated = transform(state.value)
            if (updated == state.value) return
            state.update { updated }
            prefs.edit { putString(KeyMessages, json.encodeToString(serializer, updated.messages)) }
        }
    }

    private fun load(): List<InboxMessage> {
        val raw = prefs.getString(KeyMessages, null) ?: return emptyList()
        return runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
    }

    private companion object {
        const val PrefsName = "koradest_inbox"
        const val KeyMessages = "messages"
    }
}
