package com.nunziotech.koradest.core.domain.calc

import java.time.Duration
import java.time.Instant

object AppLockPolicy {
    fun requiresUnlock(
        enabled: Boolean,
        authenticationAvailable: Boolean,
        lastBackgroundedAt: Instant?,
        now: Instant,
        timeoutSeconds: Int,
    ): Boolean {
        if (!enabled || !authenticationAvailable) return false
        if (lastBackgroundedAt == null) return true
        val elapsed = Duration.between(lastBackgroundedAt, now)
        if (elapsed.isNegative) return true
        return elapsed.seconds >= timeoutSeconds
    }
}
