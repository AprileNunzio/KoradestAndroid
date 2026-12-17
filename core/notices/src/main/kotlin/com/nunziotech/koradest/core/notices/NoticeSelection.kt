package com.nunziotech.koradest.core.notices

import java.time.Instant

object NoticeSelection {

    fun toAnnounce(notices: List<RemoteNotice>, now: Instant, announcedIds: Set<String>): List<RemoteNotice> =
        notices
            .filter { it.isActive(now) && it.id !in announcedIds }
            .sortedWith(compareByDescending<RemoteNotice> { it.mandatory }.thenBy { it.showAt })

    fun pendingMandatory(notices: List<RemoteNotice>, now: Instant, acknowledgedIds: Set<String>): List<RemoteNotice> =
        notices
            .filter { it.mandatory && it.isActive(now) && it.id !in acknowledgedIds }
            .sortedBy { it.showAt }
}
