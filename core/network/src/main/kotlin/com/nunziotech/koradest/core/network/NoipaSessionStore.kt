package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.security.SecurePreferences
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

@Singleton
class NoipaSessionStore @Inject constructor(
    private val preferences: SecurePreferences,
    private val clock: Clock,
) {
    suspend fun save(cookieHeader: String, lifetime: Duration = DefaultLifetime): Instant {
        require(cookieHeader.isNotBlank()) { "empty session" }
        val expiresAt = clock.instant().plus(lifetime)
        preferences.putString(CookiesKey, cookieHeader)
        preferences.putLong(ExpiryKey, expiresAt.toEpochMilli())
        return expiresAt
    }

    suspend fun cookieHeader(): String? {
        val expiry = preferences.getLong(ExpiryKey)
        val cookies = preferences.getString(CookiesKey)
        if (cookies == null || expiry == null) return null
        if (!clock.instant().isBefore(Instant.ofEpochMilli(expiry))) {
            clear()
            return null
        }
        return cookies
    }

    fun observeExpiry(): Flow<Instant?> =
        combine(preferences.observeLong(ExpiryKey), preferences.observeString(CookiesKey)) { expiry, cookies ->
            if (expiry != null && cookies != null) Instant.ofEpochMilli(expiry) else null
        }.distinctUntilChanged()

    suspend fun clear() {
        preferences.remove(CookiesKey)
        preferences.remove(ExpiryKey)
    }

    companion object {
        val DefaultLifetime: Duration = Duration.ofMinutes(30)
        private const val CookiesKey = "noipa.session.cookies"
        private const val ExpiryKey = "noipa.session.expiry"
    }
}
