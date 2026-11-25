package com.nunziotech.koradest.core.network

import java.time.Duration
import java.time.Instant
import java.util.Base64
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SessionAndPinningTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val clock = MutableClock(Instant.parse("2026-11-25T10:00:00Z"))
    private val store by lazy { NetworkTestSupport.sessionStore(folder.root, clock) }

    @Test
    fun sessionIsReturnedUntilItExpiresAndThenWiped() = runBlocking {
        val expiry = store.save("JSESSIONID=abc", Duration.ofMinutes(30))
        assertEquals(clock.now.plus(Duration.ofMinutes(30)), expiry)
        assertEquals("JSESSIONID=abc", store.cookieHeader())
        clock.now = clock.now.plus(Duration.ofMinutes(29))
        assertEquals("JSESSIONID=abc", store.cookieHeader())
        clock.now = clock.now.plus(Duration.ofMinutes(1))
        assertNull(store.cookieHeader())
        assertNull(store.observeExpiry().first())
    }

    @Test
    fun clearRemovesTheSession() = runBlocking {
        store.save("JSESSIONID=abc")
        assertEquals(clock.now.plus(NoipaSessionStore.DefaultLifetime), store.observeExpiry().first())
        store.clear()
        assertNull(store.cookieHeader())
        assertNull(store.observeExpiry().first())
    }

    @Test
    fun emptySessionIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { runBlocking { store.save("  ") } }
    }

    @Test
    fun sessionCookieDetectionRequiresKnownNames() {
        assertTrue(WebViewSessionBridge.hasSessionCookie("a=1; JSESSIONID=xyz"))
        assertTrue(WebViewSessionBridge.hasSessionCookie("LtpaToken2=1"))
        assertFalse(WebViewSessionBridge.hasSessionCookie("tracking=1; theme=dark"))
        assertFalse(WebViewSessionBridge.hasSessionCookie("x=JSESSIONID"))
    }

    @Test
    fun pinsAreDistinctSha256Digests() {
        val pins = MefPinning.SpkiSha256Pins
        assertTrue(pins.size >= 2)
        assertEquals(pins.size, pins.toSet().size)
        pins.forEach { assertEquals(32, Base64.getDecoder().decode(it).size) }
    }

    @Test
    fun pinnerCoversApexAndSubdomains() {
        val pinner = MefPinning.certificatePinner()
        assertEquals(setOf(MefPinning.SubdomainPattern, MefPinning.ApexDomain), pinner.pins.map { it.pattern }.toSet())
        assertEquals(pins().size * 2, pinner.pins.size)
    }

    private fun pins() = MefPinning.SpkiSha256Pins
}
