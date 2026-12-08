package com.nunziotech.koradest.core.security

import java.io.File
import java.security.GeneralSecurityException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SecureEraserTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun filesAreRemovedAndRootsAreKept() {
        val security = File(folder.root, "security").apply { mkdirs() }
        File(security, "a.bin").writeBytes(ByteArray(20_000) { 7 })
        File(security, "nested").mkdirs()
        File(security, "nested/b.bin").writeBytes(ByteArray(10))
        val lone = File(folder.root, "lone.db").apply { writeBytes(ByteArray(100)) }
        val eraser = SecureEraser({ listOf(security, lone) }, emptyList())
        val report = eraser.eraseAll()
        assertEquals(3, report.filesErased)
        assertTrue(report.complete)
        assertTrue(security.exists())
        assertEquals(0, security.list().orEmpty().size)
        assertFalse(lone.exists())
    }

    @Test
    fun missingTargetsAreIgnored() {
        val eraser = SecureEraser({ listOf(File(folder.root, "absent")) }, emptyList())
        val report = eraser.eraseAll()
        assertEquals(0, report.filesErased)
        assertTrue(report.complete)
    }

    @Test
    fun keyRemoversAlwaysRunAndFailuresAreReported() {
        var executed = 0
        val eraser = SecureEraser(
            targets = { emptyList() },
            keyRemovers = listOf(
                { executed++ },
                { throw GeneralSecurityException("keystore") },
                { executed++ },
            ),
        )
        val report = eraser.eraseAll()
        assertEquals(2, executed)
        assertEquals(1, report.failures)
        assertFalse(report.complete)
    }
}
