package com.nunziotech.koradest.feature.noipa

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CieSignInTest {

    @Test
    fun onlyTheOfficialProviderOpensTheCieApp() {
        assertTrue(CieSignIn.isRequest("https://idserver.servizicie.interno.gov.it/idp/Authn/X509?OpenApp=1"))
        assertTrue(CieSignIn.isRequest("https://idserver.servizicie.interno.gov.it/idp/login/livello2?id=1"))
        assertFalse(CieSignIn.isRequest("https://evil.example/OpenApp"))
        assertFalse(CieSignIn.isRequest("http://idserver.servizicie.interno.gov.it/OpenApp"))
        assertFalse(CieSignIn.isRequest("https://idserver.servizicie.interno.gov.it/idp/profile"))
    }

    @Test
    fun returnAddressesMustStayOnTheMinistryDomain() {
        assertTrue(CieSignIn.isReturn("https://idserver.servizicie.interno.gov.it/idp/x"))
        assertFalse(CieSignIn.isReturn("https://interno.gov.it.evil.example/x"))
        assertFalse(CieSignIn.isReturn("javascript:alert(1)"))
    }

    @Test
    fun sanitizeWebViewUserAgentRemovesWebViewTokensForSpidApps() {
        val raw = "Mozilla/5.0 (Linux; Android 15; Pixel 8 Build/AP3A.241005.015; wv) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.135 Mobile Safari/537.36"
        val expected = "Mozilla/5.0 (Linux; Android 15; Pixel 8 Build/AP3A.241005.015) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36"
        org.junit.Assert.assertEquals(expected, sanitizeWebViewUserAgent(raw))
    }
}
