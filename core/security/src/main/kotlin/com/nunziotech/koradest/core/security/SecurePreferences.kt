package com.nunziotech.koradest.core.security

import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class SecurePreferences(
    private val store: DataStore<Preferences>,
    private val cipher: AeadCipher,
) {
    fun observeString(name: String): Flow<String?> {
        val key = stringPreferencesKey(name)
        return store.data.map { preferences ->
            preferences[key]?.let { cipher.decryptString(it, name) }
        }.flowOn(Dispatchers.IO)
    }

    fun observeBoolean(name: String, default: Boolean): Flow<Boolean> =
        observeString(name).map { it?.toBooleanStrictOrNull() ?: default }

    fun observeLong(name: String): Flow<Long?> =
        observeString(name).map { it?.toLongOrNull() }

    suspend fun getString(name: String): String? = observeString(name).first()

    suspend fun getBoolean(name: String, default: Boolean): Boolean = observeBoolean(name, default).first()

    suspend fun getLong(name: String): Long? = observeLong(name).first()

    suspend fun putString(name: String, value: String) {
        val key = stringPreferencesKey(name)
        val encrypted = cipher.encryptString(value, name)
        store.edit { it[key] = encrypted }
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
