package com.nunziotech.koradest.ui.genitori

import com.nunziotech.koradest.core.security.SecurePreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class GenitoriRepository @Inject constructor(
    private val preferences: SecurePreferences,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeProfile(): Flow<GenitoriProfileState> =
        preferences.observeString(StorageKey).map(::decode)

    suspend fun update(transform: (GenitoriProfileState) -> GenitoriProfileState) {
        val current = decode(preferences.getString(StorageKey))
        val next = transform(current)
        if (next != current) {
            preferences.putString(StorageKey, json.encodeToString(next))
        }
    }

    private fun decode(raw: String?): GenitoriProfileState {
        if (raw.isNullOrBlank()) return GenitoriProfileState()
        return runCatching {
            json.decodeFromString<GenitoriProfileState>(raw)
        }.getOrDefault(GenitoriProfileState())
    }

    private companion object {
        const val StorageKey = "genitori.profile_state.v1"
    }
}
