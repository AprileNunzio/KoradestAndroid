package com.nunziotech.koradest.core.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.security.GeneralSecurityException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SecurePreferencesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val store: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(folder.root, "prefs.preferences_pb") })
    }
    private val preferences by lazy { SecurePreferences(store, AeadCipher(TestCrypto.newAead())) }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun valuesRoundTripWithTypes() = runBlocking {
        preferences.putString("name", "Mario")
        preferences.putBoolean("lock", true)
        preferences.putLong("ts", 1_700_000_000_000L)
        assertEquals("Mario", preferences.getString("name"))
        assertTrue(preferences.getBoolean("lock", false))
        assertEquals(1_700_000_000_000L, preferences.getLong("ts"))
    }

    @Test
    fun missingValuesUseDefaults() = runBlocking {
        assertNull(preferences.getString("none"))
        assertTrue(preferences.getBoolean("none", true))
        assertNull(preferences.getLong("none"))
    }

    @Test
    fun storedValueIsEncryptedAtRest() = runBlocking {
        preferences.putString("secret", "valore-in-chiaro")
        val raw = store.data.first()[stringPreferencesKey("secret")]
        assertFalse(raw.isNullOrEmpty())
        assertFalse(raw!!.contains("valore-in-chiaro"))
    }

    @Test
    fun valueMovedToAnotherKeyIsRejected() = runBlocking {
        preferences.putString("first", "valore")
        val raw = store.data.first()[stringPreferencesKey("first")]!!
        store.edit { it[stringPreferencesKey("second")] = raw }
        assertThrows(GeneralSecurityException::class.java) {
            runBlocking { preferences.getString("second") }
        }
        Unit
    }

    @Test
    fun removeAndClearDeleteValues() = runBlocking {
        preferences.putString("a", "1")
        preferences.putString("b", "2")
        preferences.remove("a")
        assertNull(preferences.getString("a"))
        assertEquals("2", preferences.getString("b"))
        preferences.clear()
        assertNull(preferences.getString("b"))
    }

    @Test
    fun writingUnrelatedKeyDoesNotReEmitObserver() = runBlocking {
        preferences.putString("observed", "initial")
        val emissions = mutableListOf<String?>()
        val collector = launch(Dispatchers.Default) {
            preferences.observeString("observed").collect { emissions.add(it) }
        }
        delay(100)
        preferences.putStrings(mapOf("other1" to "x", "other2" to "y"))
        preferences.putString("other3", "z")
        delay(150)
        collector.cancel()
        assertEquals(listOf("initial"), emissions)
    }
}
