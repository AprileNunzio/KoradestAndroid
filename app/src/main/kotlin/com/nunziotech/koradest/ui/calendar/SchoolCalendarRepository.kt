package com.nunziotech.koradest.ui.calendar

import com.nunziotech.koradest.core.security.SecurePreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class SchoolCalendarRepository @Inject constructor(
    private val preferences: SecurePreferences,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeUserEvents(): Flow<List<SchoolCalendarEvent>> =
        preferences.observeString(StorageKey).map { raw -> decode(raw) }

    suspend fun upsert(event: SchoolCalendarEvent) {
        val current = decode(preferences.getString(StorageKey)).toMutableList()
        val index = current.indexOfFirst { it.id == event.id }
        if (index >= 0) {
            current[index] = event
        } else {
            current.add(event)
        }
        persist(current)
    }

    suspend fun delete(eventId: String) {
        val current = decode(preferences.getString(StorageKey))
        val updated = current.filterNot { it.id == eventId }
        if (updated.size != current.size) {
            persist(updated)
        }
    }

    suspend fun clearAll() {
        persist(emptyList())
    }

    suspend fun getAll(): List<SchoolCalendarEvent> = observeUserEvents().first()

    private suspend fun persist(events: List<SchoolCalendarEvent>) {
        val sorted = events.sortedWith(compareBy<SchoolCalendarEvent> { it.startDateIso }.thenBy { it.title })
        preferences.putString(StorageKey, json.encodeToString(sorted))
    }

    private fun decode(raw: String?): List<SchoolCalendarEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<SchoolCalendarEvent>>(raw)
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val StorageKey = "school_calendar.user_events.v1"
    }
}
