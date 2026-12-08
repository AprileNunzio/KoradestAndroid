package com.nunziotech.koradest.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimplePdfTest {

    private fun text(bytes: ByteArray) = String(bytes, Charsets.ISO_8859_1)

    @Test
    fun producesWellFormedDocument() {
        val pdf = text(SimplePdf.render(listOf(ExportLine("Titolo", heading = true), ExportLine("Riga"))))
        assertTrue(pdf.startsWith("%PDF-1.4"))
        assertTrue(pdf.trimEnd().endsWith("%%EOF"))
        assertTrue(pdf.contains("/Count 1"))
        assertTrue(pdf.contains("(Titolo) Tj"))
    }

    @Test
    fun xrefOffsetsPointToObjects() {
        val bytes = SimplePdf.render(List(10) { ExportLine("riga $it") })
        val pdf = text(bytes)
        val xref = pdf.substringAfter("xref\n").lines().drop(2).filter { it.endsWith(" n ") }
        xref.forEachIndexed { index, entry ->
            val offset = entry.substringBefore(' ').toInt()
            assertTrue(pdf.startsWith("${index + 1} 0 obj", offset))
        }
        val startxref = pdf.substringAfter("startxref\n").lineSequence().first().toInt()
        assertTrue(pdf.startsWith("xref", startxref))
    }

    @Test
    fun longContentSpansPages() {
        val pdf = text(SimplePdf.render(List(200) { ExportLine("riga numero $it") }))
        val count = Regex("/Count (\\d+)").find(pdf)!!.groupValues[1].toInt()
        assertTrue(count >= 3)
        assertEquals(count, Regex("/Type /Page /Parent").findAll(pdf).count())
    }

    @Test
    fun specialCharactersAreEscaped() {
        val pdf = text(SimplePdf.render(listOf(ExportLine("a (b) \\ c"))))
        assertTrue(pdf.contains("(a \\(b\\) \\\\ c) Tj"))
    }

    @Test
    fun longLinesAreWrapped() {
        val pdf = text(SimplePdf.render(listOf(ExportLine("parola ".repeat(60)))))
        assertTrue(Regex("\\) Tj").findAll(pdf).count() > 1)
    }

    @Test
    fun emptyDocumentStillHasOnePage() {
        val pdf = text(SimplePdf.render(emptyList()))
        assertTrue(pdf.contains("/Count 1"))
    }
}
