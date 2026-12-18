package com.nunziotech.koradest.core.network

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinningConsistencyTest {

    private val config = File("../../app/src/main/res/xml/network_security_config.xml")

    @Test
    fun xmlPinsMatchOkHttpPins() {
        assertTrue(config.exists())
        val xmlPins = Regex("<pin digest=\"SHA-256\">([^<]+)</pin>").findAll(config.readText()).map { it.groupValues[1] }.toList()
        assertEquals(MefPinning.SpkiSha256Pins, xmlPins)
    }

    @Test
    fun xmlDomainsMatchPinnedHosts() {
        val domains = Regex("<domain includeSubdomains=\"false\">([^<]+)</domain>").findAll(config.readText()).map { it.groupValues[1] }.toList()
        assertEquals(MefPinning.PinnedHosts, domains)
    }

    @Test
    fun pinsAreDistinctAndWellFormed() {
        assertEquals(MefPinning.SpkiSha256Pins.size, MefPinning.SpkiSha256Pins.toSet().size)
        MefPinning.SpkiSha256Pins.forEach { assertEquals(44, it.length) }
    }
}
