package com.nunziotech.koradest.core.data

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

internal object SimplePdf {
    private const val PageWidth = 595
    private const val PageHeight = 842
    private const val Margin = 40
    private const val BodySize = 10
    private const val HeadingSize = 13
    private const val LineHeight = 14
    private const val MaxChars = 92
    private val Latin = Charset.forName("windows-1252")

    fun render(lines: List<ExportLine>): ByteArray {
        val pages = paginate(lines)
        val objects = mutableListOf<ByteArray>()
        val pageObjectNumbers = pages.indices.map { FirstPageObject + it * 2 }
        objects += "<< /Type /Catalog /Pages 2 0 R >>".toByteArray(Latin)
        objects += ("<< /Type /Pages /Kids [" + pageObjectNumbers.joinToString(" ") { "$it 0 R" } + "] /Count ${pages.size} >>").toByteArray(Latin)
        objects += "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>".toByteArray(Latin)
        objects += "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>".toByteArray(Latin)
        pages.forEachIndexed { index, page ->
            val contentNumber = pageObjectNumbers[index] + 1
            objects += (
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PageWidth $PageHeight] " +
                    "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents $contentNumber 0 R >>"
                ).toByteArray(Latin)
            val stream = content(page)
            objects += ("<< /Length ${stream.size} >>\nstream\n").toByteArray(Latin) + stream + "\nendstream".toByteArray(Latin)
        }
        return assemble(objects)
    }

    private fun paginate(lines: List<ExportLine>): List<List<Placed>> {
        val pages = mutableListOf<MutableList<Placed>>()
        var current = mutableListOf<Placed>()
        var y = PageHeight - Margin
        for (line in lines) {
            val wrapped = wrap(line.text)
            val before = if (line.heading) LineHeight / 2 else 0
            val needed = before + wrapped.size * LineHeight
            if (y - needed < Margin) {
                pages += current
                current = mutableListOf()
                y = PageHeight - Margin
            }
            y -= before
            wrapped.forEach { text ->
                y -= LineHeight
                current += Placed(text, y, line.heading)
            }
        }
        pages += current
        return pages
    }

    private fun wrap(text: String): List<String> {
        if (text.length <= MaxChars) return listOf(text)
        val result = mutableListOf<String>()
        var remaining = text
        while (remaining.length > MaxChars) {
            val breakAt = remaining.lastIndexOf(' ', MaxChars).takeIf { it > 0 } ?: MaxChars
            result += remaining.substring(0, breakAt)
            remaining = remaining.substring(breakAt).trimStart()
        }
        result += remaining
        return result
    }

    private fun content(page: List<Placed>): ByteArray {
        val builder = StringBuilder()
        page.forEach { placed ->
            val font = if (placed.heading) "F2 $HeadingSize" else "F1 $BodySize"
            builder.append("BT /$font Tf $Margin ${placed.y} Td (${escape(placed.text)}) Tj ET\n")
        }
        return builder.toString().toByteArray(Latin)
    }

    private fun escape(text: String): String = buildString {
        text.forEach { char ->
            when {
                char == '\\' || char == '(' || char == ')' -> append('\\').append(char)
                char.code < 0x20 -> append(' ')
                else -> append(char)
            }
        }
    }

    private fun assemble(objects: List<ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        output.write("%PDF-1.4\n".toByteArray(Latin))
        val offsets = mutableListOf<Int>()
        objects.forEachIndexed { index, body ->
            offsets += output.size()
            output.write("${index + 1} 0 obj\n".toByteArray(Latin))
            output.write(body)
            output.write("\nendobj\n".toByteArray(Latin))
        }
        val xrefOffset = output.size()
        output.write("xref\n0 ${objects.size + 1}\n".toByteArray(Latin))
        output.write("0000000000 65535 f \n".toByteArray(Latin))
        offsets.forEach { output.write("%010d 00000 n \n".format(it).toByteArray(Latin)) }
        output.write("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n".toByteArray(Latin))
        return output.toByteArray()
    }

    private data class Placed(val text: String, val y: Int, val heading: Boolean)

    private const val FirstPageObject = 5
}
