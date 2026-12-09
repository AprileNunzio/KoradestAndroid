package com.nunziotech.koradest.core.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class SecurePreferences(
    private val store: DataStore<Preferences>,
    private val cipher: AeadCipher,
) {
    fun observeString(name: String): Flow<String?> {
        val key = stringPreferencesKey(name)
        return store.data
            .map { preferences -> preferences[key] }
            .distinctUntilChanged()
            .map { raw -> raw?.let { cipher.decryptString(it, name) } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)
    }

    fun observeBoolean(name: String, default: Boolean): Flow<Boolean> =
        observeString(name).map { it?.toBooleanStrictOrNull() ?: default }.distinctUntilChanged()

    fun observeLong(name: String): Flow<Long?> =
        observeString(name).map { it?.toLongOrNull() }.distinctUntilChanged()

    suspend fun getString(name: String): String? = observeString(name).first()

    suspend fun getBoolean(name: String, default: Boolean): Boolean = observeBoolean(name, default).first()

    suspend fun getLong(name: String): Long? = observeLong(name).first()

    suspend fun putString(name: String, value: String) {
        val key = stringPreferencesKey(name)
        val encrypted = cipher.encryptString(value, name)
        store.edit { it[key] = encrypted }
    }

    suspend fun putStrings(entries: Map<String, String>) {
        if (entries.isEmpty()) return
        val encrypted = entries.map { (name, value) ->
            Pair(stringPreferencesKey(name), cipher.encryptString(value, name))
        }
        store.edit { prefs ->
            encrypted.forEach { (key, value) -> prefs[key] = value }
        }
    }

    suspend fun putBoolean(name: String, value: Boolean) = putString(name, value.toString())

    suspend fun putLong(name: String, value: Long) = putString(name, value.toString())

    suspend fun remove(name: String) {
        val key = stringPreferencesKey(name)
        store.edit { it.remove(key) }
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }
}
