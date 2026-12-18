package com.nunziotech.koradest.core.notices

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class NoticeRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val fetcher: NoticeFetcher,
    private val clock: Clock,
) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    private val lock = Any()
    private val lastFetchMillis = AtomicLong(0L)

    private var cached: List<RemoteNotice> = NoticeFeedParser.parse(prefs.getString(KeyFeed, null).orEmpty())

    private val _pendingMandatory = MutableStateFlow(computePending())
    val pendingMandatory: StateFlow<List<RemoteNotice>> = _pendingMandatory.asStateFlow()

    fun refresh(bypassCache: Boolean = false): List<RemoteNotice> {
        lastFetchMillis.set(clock.millis())
        val raw = fetcher.fetch(bypassCache) ?: return emptyList()
        val parsed = NoticeFeedParser.parseOrNull(raw) ?: return emptyList()
        synchronized(lock) {
            cached = parsed
            prefs.edit().apply {
                putString(KeyFeed, raw)
                apply()
            }
            _pendingMandatory.update { computePending() }
            return NoticeSelection.toAnnounce(parsed, Instant.now(clock), ids(KeyAnnounced))
        }
    }

    fun refreshIfStale(): List<RemoteNotice> {
        val now = clock.millis()
        val previous = lastFetchMillis.get()
        if (now - previous < StaleMillis || !lastFetchMillis.compareAndSet(previous, now)) return emptyList()
        return refresh()
    }

    fun markAnnounced(id: String) {
        synchronized(lock) {
            val updated = (ids(KeyAnnounced) + id).keepNewest()
            prefs.edit().apply {
                putStringSet(KeyAnnounced, updated)
                apply()
            }
        }
    }

    fun acknowledge(id: String) {
        synchronized(lock) {
            val updated = (ids(KeyAcknowledged) + id).keepNewest()
            prefs.edit().apply {
                putStringSet(KeyAcknowledged, updated)
                apply()
            }
            _pendingMandatory.update { computePending() }
        }
    }

    fun refreshPending() {
        synchronized(lock) { _pendingMandatory.update { computePending() } }
    }

    private fun computePending(): List<RemoteNotice> =
        NoticeSelection.pendingMandatory(cached, Instant.now(clock), ids(KeyAcknowledged))

    private fun ids(key: String): Set<String> = prefs.getStringSet(key, emptySet()).orEmpty().toSet()

    private fun Set<String>.keepNewest(): Set<String> =
        if (size <= MaxStoredIds) this else toList().takeLast(MaxStoredIds).toSet()

    private companion object {
        const val PrefsName = "koradest_remote_notices"
        const val KeyFeed = "feed"
        const val KeyAnnounced = "announced"
        const val KeyAcknowledged = "acknowledged"
        const val MaxStoredIds = 500
        const val StaleMillis = 15L * 60L * 1000L
    }
}
