package com.nunziotech.koradest.core.inbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class InboxLogTest {

    private fun message(id: String, at: Long, read: Boolean = false) =
        InboxMessage(id, "Titolo $id", "Testo", at, InboxSource.PUSH, read)

    @Test
    fun addsNewestFirstAndIgnoresDuplicates() {
        val log = InboxLog().add(message("a", 1)).add(message("b", 2))
        assertEquals(listOf("b", "a"), log.messages.map { it.id })
        assertSame(log, log.add(message("a", 5)))
    }

    @Test
    fun countsAndClearsUnread() {
        val log = InboxLog().add(message("a", 1)).add(message("b", 2))
        assertEquals(2, log.unreadCount)
        assertEquals(1, log.markRead("a").unreadCount)
        assertEquals(0, log.markAllRead().unreadCount)
    }

    @Test
    fun removeAndClear() {
        val log = InboxLog().add(message("a", 1)).add(message("b", 2))
        assertEquals(listOf("b"), log.remove("a").messages.map { it.id })
        assertEquals(emptyList<InboxMessage>(), log.clear().messages)
    }

    @Test
    fun keepsOnlyTheNewestMessages() {
        var log = InboxLog()
        repeat(InboxLog.MaxMessages + 10) { log = log.add(message("m$it", it.toLong())) }
        assertEquals(InboxLog.MaxMessages, log.messages.size)
        assertEquals("m${InboxLog.MaxMessages + 9}", log.messages.first().id)
    }
}
