package com.nunziotech.koradest.core.push

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PushCommandTest {

    @Test
    fun refreshCommandIsRecognised() {
        assertEquals(PushCommand.RefreshNotices, PushCommand.from(mapOf("type" to "refresh_notices")))
    }

    @Test
    fun unknownOrMissingCommandIsIgnored() {
        assertNull(PushCommand.from(mapOf("type" to "altro")))
        assertNull(PushCommand.from(emptyMap()))
    }

    @Test
    fun alertCarriesTitleBodyAndId() {
        val command = PushCommand.from(mapOf("type" to "alert", "title" to "Urgente", "body" to "Testo", "id" to "a1"))
        assertEquals(PushCommand.Alert("a1", "Urgente", "Testo"), command)
    }

    @Test
    fun emptyAlertIsIgnored() {
        assertNull(PushCommand.from(mapOf("type" to "alert")))
    }
}
