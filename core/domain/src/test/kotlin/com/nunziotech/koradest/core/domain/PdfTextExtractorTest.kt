package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.PdfTextExtractor
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfTextExtractorTest {

    private fun deflate(text: String): ByteArray {
        val input = text.toByteArray(Charsets.ISO_8859_1)
        val deflater = Deflater()
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            out.write(buf, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }

    @Test
    fun extractsTextFromCompressedFlateDecodeStream() {
        val content = "BT /F1 12 Tf 72 720 Td (Profilo: Assistente Amministrativo) Tj T* [(Dal ) -10 (01/09/2023 al 30/06/2024 NAIC8AB001)] TJ ET"
        val compressed = deflate(content)
        val pdf = ByteArrayOutputStream().apply {
            write("%PDF-1.4\n1 0 obj << /Filter /FlateDecode /Length ${compressed.size} >>\nstream\n".toByteArray(Charsets.ISO_8859_1))
            write(compressed)
            write("\nendstream\nendobj\n%%EOF".toByteArray(Charsets.ISO_8859_1))
        }.toByteArray()

        val extracted = PdfTextExtractor.extract(pdf)
        assertTrue(extracted.contains("Profilo: Assistente Amministrativo"))
        assertTrue(extracted.contains("Dal 01/09/2023 al 30/06/2024 NAIC8AB001"))
    }
}
