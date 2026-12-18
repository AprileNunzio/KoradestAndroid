package com.nunziotech.koradest.core.notices

import java.time.Instant

object NoticeFactory {

    fun create(
        id: String?,
        title: String?,
        body: String?,
        mandatory: Boolean,
        expiresAtEpochMs: Long?,
        url: String?,
        receivedAt: Instant,
    ): RemoteNotice? {
        val cleanId = id?.trim()?.takeIf(NoticeLimits::isValidId) ?: return null
        val cleanTitle = NoticeLimits.clean(title, NoticeLimits.MaxTitleLength) ?: return null
        val cleanBody = NoticeLimits.clean(body, NoticeLimits.MaxBodyLength) ?: return null
        val expiresAt = expiresAtEpochMs?.let(Instant::ofEpochMilli)
        if (expiresAt != null && !expiresAt.isAfter(receivedAt)) return null
        return RemoteNotice(
            id = cleanId,
            title = cleanTitle,
            body = cleanBody,
            showAt = receivedAt,
            expiresAt = expiresAt,
            mandatory = mandatory,
            url = url?.trim()?.takeIf(NoticeLimits::isAllowedUrl),
        )
    }
}
