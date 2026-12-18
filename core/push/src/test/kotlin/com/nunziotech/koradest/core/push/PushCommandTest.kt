package com.nunziotech.koradest.core.push

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PushCommandTest {

    @Test
    fun unknownOrMissingCommandIsIgnored() {
        assertNull(PushCommand.from(mapOf("type" to "altro")))
        assertNull(PushCommand.from(mapOf("type" to "refresh_notices")))
        assertNull(PushCommand.from(emptyMap()))
    }

    @Test
    fun alertCarriesTitleBodyAndId() {
        val command = PushCommand.from(mapOf("type" to "alert", "title" to "Urgente", "body" to "Testo", "id" to "a1"))
        assertEquals(PushCommand.Alert("a1", "Urgente", "Testo"), command)
    }

    @Test
    fun alertIsNotMandatoryByDefault() {
        val command = PushCommand.from(mapOf("type" to "alert", "title" to "T", "body" to "B")) as PushCommand.Alert
        assertFalse(command.mandatory)
        assertNull(command.expiresAt)
    }

    @Test
    fun mandatoryAlertCarriesExpiryAndLink() {
        val command = PushCommand.from(
            mapOf(
                "type" to "alert",
                "title" to "T",
                "body" to "B",
                "id" to "m1",
                "mandatory" to "true",
                "expiresAt" to "2026-12-31T10:00:00+01:00",
                "url" to "https://nunziotech.com/koradest",
            ),
        ) as PushCommand.Alert
        assertTrue(command.mandatory)
        assertEquals(Instant.parse("2026-12-31T09:00:00Z"), command.expiresAt)
        assertEquals("https://nunziotech.com/koradest", command.url)
    }

    @Test
    fun invalidExpiryIsDropped() {
        val command = PushCommand.from(
            mapOf("type" to "alert", "title" to "T", "body" to "B", "expiresAt" to "domani"),
        ) as PushCommand.Alert
        assertNull(command.expiresAt)
    }

    @Test
    fun emptyAlertIsIgnored() {
        assertNull(PushCommand.from(mapOf("type" to "alert")))
    }
}
