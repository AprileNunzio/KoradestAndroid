package com.nunziotech.koradest.core.notices

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class NoticeRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val clock: Clock,
) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    private val lock = Any()

    private var stored: List<RemoteNotice> = NoticeStorage.decode(prefs.getString(KeyNotices, null))

    private val _pendingMandatory = MutableStateFlow(computePending())
    val pendingMandatory: StateFlow<List<RemoteNotice>> = _pendingMandatory.asStateFlow()

    fun receive(notice: RemoteNotice) {
        synchronized(lock) {
            val now = Instant.now(clock)
            stored = (stored.filterNot { it.id == notice.id } + notice)
                .filter { it.isActive(now) }
                .takeLast(NoticeLimits.MaxStored)
            prefs.edit { putString(KeyNotices, NoticeStorage.encode(stored)) }
            _pendingMandatory.update { computePending() }
        }
    }

    fun acknowledge(id: String) {
        synchronized(lock) {
            val updated = (acknowledged() + id).toList().takeLast(NoticeLimits.MaxAcknowledged).toSet()
            prefs.edit { putStringSet(KeyAcknowledged, updated) }
            _pendingMandatory.update { computePending() }
        }
    }

    fun refreshPending() {
        synchronized(lock) { _pendingMandatory.update { computePending() } }
    }

    private fun computePending(): List<RemoteNotice> =
        NoticeSelection.pendingMandatory(stored, Instant.now(clock), acknowledged())

    private fun acknowledged(): Set<String> = prefs.getStringSet(KeyAcknowledged, emptySet()).orEmpty().toSet()

    private companion object {
        const val PrefsName = "koradest_remote_notices"
        const val KeyNotices = "notices"
        const val KeyAcknowledged = "acknowledged"
    }
}
