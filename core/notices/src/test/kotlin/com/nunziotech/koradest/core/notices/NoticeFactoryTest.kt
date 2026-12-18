package com.nunziotech.koradest.core.notices

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeFactoryTest {

    private val now = Instant.parse("2026-12-18T10:00:00Z")

    private fun create(
        id: String? = "n1",
        title: String? = "Titolo",
        body: String? = "Testo",
        expires: Long? = null,
        url: String? = null,
    ) = NoticeFactory.create(id, title, body, true, expires, url, now)

    @Test
    fun validNoticeIsCreated() {
        val notice = create()!!
        assertEquals("n1", notice.id)
        assertTrue(notice.mandatory)
        assertEquals(now, notice.showAt)
    }

    @Test
    fun invalidIdOrMissingTextIsRejected() {
        assertNull(create(id = null))
        assertNull(create(id = "id con spazi"))
        assertNull(create(id = "a".repeat(NoticeLimits.MaxIdLength + 1)))
        assertNull(create(title = " "))
        assertNull(create(body = null))
    }

    @Test
    fun textIsCleanedAndTruncated() {
        val notice = create(title = "T".repeat(500), body = "a\u0007b")!!
        assertEquals(NoticeLimits.MaxTitleLength, notice.title.length)
        assertEquals("ab", notice.body)
    }

    @Test
    fun expiredNoticeIsRejected() {
        assertNull(create(expires = now.toEpochMilli()))
        assertTrue(create(expires = now.toEpochMilli() + 1) != null)
    }

    @Test
    fun onlyOwnHttpsLinksAreKept() {
        assertEquals("https://nunziotech.com/a", create(url = "https://nunziotech.com/a")!!.url)
        assertNull(create(url = "https://esempio.it/a")!!.url)
        assertNull(create(url = "http://nunziotech.com/a")!!.url)
    }
}
