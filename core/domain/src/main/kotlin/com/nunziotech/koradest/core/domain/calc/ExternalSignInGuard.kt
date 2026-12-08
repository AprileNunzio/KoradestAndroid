package com.nunziotech.koradest.core.domain.calc

import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExternalSignInGuard @Inject constructor(private val clock: Clock) {

    private var expiresAt: Instant? = null

    @Synchronized
    fun begin() {
        expiresAt = clock.instant().plus(Window)
    }

    @Synchronized
    fun consume(): Boolean {
        val limit = expiresAt ?: return false
        expiresAt = null
        return !clock.instant().isAfter(limit)
    }

    companion object {
        val Window: Duration = Duration.ofMinutes(5)
    }
}
