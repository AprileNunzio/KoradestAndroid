package com.nunziotech.koradest.core.notices

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeFeedParserTest {

    private val valid = """
        {"version":1,"notices":[
          {"id":"a1","title":"Titolo","body":"Testo","showAt":"2026-12-18T09:00:00+01:00","mandatory":true,"url":"https://nunziotech.com/info"},
          {"id":"a2","title":"Facoltativa","body":"Testo","showAt":"2026-12-18T10:00:00+01:00","expiresAt":"2026-12-19T10:00:00+01:00"}
        ]}
    """.trimIndent()

    @Test
    fun parsesValidFeed() {
        val notices = NoticeFeedParser.parse(valid)
        assertEquals(2, notices.size)
        assertEquals(Instant.parse("2026-12-18T08:00:00Z"), notices[0].showAt)
        assertTrue(notices[0].mandatory)
        assertFalse(notices[1].mandatory)
        assertEquals("https://nunziotech.com/info", notices[0].url)
    }

    @Test
    fun rejectsWrongVersionAndGarbage() {
        assertTrue(NoticeFeedParser.parse("""{"version":2,"notices":[]}""").isEmpty())
        assertTrue(NoticeFeedParser.parse("not json").isEmpty())
        assertTrue(NoticeFeedParser.parse("").isEmpty())
    }

    @Test
    fun dropsInvalidItemsAndForeignUrls() {
        val raw = """{"version":1,"notices":[
          {"id":"bad id!","title":"t","body":"b","showAt":"2026-12-18T09:00:00+01:00"},
          {"id":"x","title":"t","body":"b","showAt":"ieri"},
          {"id":"y","title":"t","body":"b","showAt":"2026-12-18T09:00:00+01:00","expiresAt":"2026-12-17T09:00:00+01:00"},
          {"id":"z","title":"t","body":"b","showAt":"2026-12-18T09:00:00+01:00","url":"https://evil.example/phish"}
        ]}"""
        val notices = NoticeFeedParser.parse(raw)
        assertEquals(listOf("z"), notices.map { it.id })
        assertNull(notices.single().url)
    }

    @Test
    fun selectionRespectsWindowAndAnnouncedIds() {
        val notices = NoticeFeedParser.parse(valid)
        val before = Instant.parse("2026-12-18T07:59:00Z")
        val during = Instant.parse("2026-12-18T09:30:00Z")
        assertTrue(NoticeSelection.toAnnounce(notices, before, emptySet()).isEmpty())
        assertEquals(listOf("a1", "a2"), NoticeSelection.toAnnounce(notices, during, emptySet()).map { it.id })
        assertEquals(listOf("a2"), NoticeSelection.toAnnounce(notices, during, setOf("a1")).map { it.id })
        assertEquals(listOf("a1"), NoticeSelection.pendingMandatory(notices, during, emptySet()).map { it.id })
        assertTrue(NoticeSelection.pendingMandatory(notices, during, setOf("a1")).isEmpty())
    }
}
