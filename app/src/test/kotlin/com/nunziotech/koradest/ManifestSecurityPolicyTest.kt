package com.nunziotech.koradest

import java.io.File
import java.util.Base64
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

class ManifestSecurityPolicyTest {

    private val androidNs = "http://schemas.android.com/apk/res/android"

    private fun parse(path: String): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            isXIncludeAware = false
            isExpandEntityReferences = false
        }
        return factory.newDocumentBuilder().parse(File(path))
    }

    private val application: Element
        get() = parse("src/main/AndroidManifest.xml").getElementsByTagName("application").item(0) as Element

    private fun attr(name: String): String = application.getAttributeNS(androidNs, name)

    @Test
    fun backupIsDisabled() {
        assertEquals("false", attr("allowBackup"))
        assertTrue(attr("dataExtractionRules").isNotEmpty())
        assertTrue(attr("fullBackupContent").isNotEmpty())
    }

    @Test
    fun cleartextTrafficIsForbidden() {
        assertEquals("false", attr("usesCleartextTraffic"))
        assertTrue(attr("networkSecurityConfig").isNotEmpty())
        val config = parse("src/main/res/xml/network_security_config.xml")
        val base = config.getElementsByTagName("base-config").item(0) as Element
        assertEquals("false", base.getAttribute("cleartextTrafficPermitted"))
        assertEquals(0, config.getElementsByTagName("certificates").let { nodes ->
            (0 until nodes.length).count { (nodes.item(it) as Element).getAttribute("src") == "user" }
        })
        assertEquals(0, config.getElementsByTagName("debug-overrides").length)
    }

    @Test
    fun noipaHostsArePinnedWithBackup() {
        val config = parse("src/main/res/xml/network_security_config.xml")
        val domains = config.getElementsByTagName("domain")
        val pinned = (0 until domains.length).map { domains.item(it) as Element }
        assertEquals(
            setOf("noipa.mef.gov.it", "accessnoipa.mef.gov.it"),
            pinned.map { it.textContent.trim() }.toSet(),
        )
        pinned.forEach { assertEquals("false", it.getAttribute("includeSubdomains")) }
        val pins = config.getElementsByTagName("pin")
        assertTrue(pins.length >= 2)
        val digests = (0 until pins.length).map { pins.item(it) as Element }.onEach {
            assertEquals("SHA-256", it.getAttribute("digest"))
            assertEquals(32, Base64.getDecoder().decode(it.textContent.trim()).size)
        }.map { it.textContent.trim() }
        assertEquals(digests.size, digests.toSet().size)
    }

    @Test
    fun dataExtractionExcludesEveryDomain() {
        val rules = parse("src/main/res/xml/data_extraction_rules.xml")
        listOf("cloud-backup", "device-transfer").forEach { section ->
            val node = rules.getElementsByTagName(section).item(0) as Element
            assertEquals(0, node.getElementsByTagName("include").length)
            assertTrue(node.getElementsByTagName("exclude").length >= 5)
        }
    }

    @Test
    fun applicationIsNotDebuggableAndHasSingleExportedActivity() {
        assertFalse(application.hasAttributeNS(androidNs, "debuggable"))
        val activities = application.getElementsByTagName("activity")
        val exported = (0 until activities.length).map { activities.item(it) as Element }
            .count { it.getAttributeNS(androidNs, "exported") == "true" }
        assertEquals(1, exported)
        assertEquals(0, application.getElementsByTagName("provider").length)
    }
}
