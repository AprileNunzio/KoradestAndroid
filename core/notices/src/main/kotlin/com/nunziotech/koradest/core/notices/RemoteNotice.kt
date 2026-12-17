package com.nunziotech.koradest.core.notices

import java.time.Instant

data class RemoteNotice(
    val id: String,
    val title: String,
    val body: String,
    val showAt: Instant,
    val expiresAt: Instant?,
    val mandatory: Boolean,
    val url: String?,
) {
    fun isActive(now: Instant): Boolean =
        !now.isBefore(showAt) && (expiresAt == null || now.isBefore(expiresAt))
}
