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
}
