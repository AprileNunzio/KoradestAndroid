package com.nunziotech.koradest.core.notices

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeStorageTest {

    @Test
    fun roundTripKeepsAllFields() {
        val notice = RemoteNotice(
            id = "n1",
            title = "Titolo",
            body = "Testo",
            showAt = Instant.parse("2026-12-18T10:00:00Z"),
            expiresAt = Instant.parse("2026-12-20T10:00:00Z"),
            mandatory = true,
            url = "https://nunziotech.com/x",
        )
        assertEquals(listOf(notice), NoticeStorage.decode(NoticeStorage.encode(listOf(notice))))
    }

    @Test
    fun corruptedOrEmptyStorageYieldsNothing() {
        assertTrue(NoticeStorage.decode(null).isEmpty())
        assertTrue(NoticeStorage.decode("").isEmpty())
        assertTrue(NoticeStorage.decode("{non json").isEmpty())
    }

    @Test
    fun pendingMandatoryExcludesAcknowledgedAndExpired() {
        val now = Instant.parse("2026-12-18T10:00:00Z")
        fun notice(id: String, expires: Instant?) =
            RemoteNotice(id, "T", "B", now.minusSeconds(60), expires, true, null)
        val pending = NoticeSelection.pendingMandatory(
            listOf(notice("a", null), notice("b", now.minusSeconds(1)), notice("c", null)),
            now,
            setOf("c"),
        )
        assertEquals(listOf("a"), pending.map { it.id })
    }
}
