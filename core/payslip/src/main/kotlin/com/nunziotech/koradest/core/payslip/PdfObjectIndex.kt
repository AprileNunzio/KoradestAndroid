package com.nunziotech.koradest.core.payslip

import java.io.ByteArrayOutputStream
import java.util.zip.DataFormatException
import java.util.zip.Inflater

internal class PdfObjectIndex(bytes: ByteArray) {

    private val source = String(bytes, Charsets.ISO_8859_1)
    private val bodies: Map<Int, IntRange>

    init {
        val found = LinkedHashMap<Int, IntRange>()
        var cursor = 0
        while (cursor < source.length) {
            val match = ObjectStart.find(source, cursor) ?: break
            val number = match.groupValues[1].toIntOrNull()
            val start = match.range.last + 1
            val end = source.indexOf("endobj", start)
            if (end < 0) break
            if (number != null) found[number] = start until end
            cursor = end + EndObject.length
        }
        bodies = found
    }

    val numbers: List<Int> get() = bodies.keys.toList()

    fun dictionary(number: Int): String? {
        val body = body(number) ?: return null
        val stream = StreamKeyword.find(body) ?: return body
        return body.substring(0, stream.range.first)
    }

    fun stream(number: Int): ByteArray? {
        val body = body(number) ?: return null
        val stream = StreamKeyword.find(body) ?: return null
        val dataStart = stream.range.last + 1
        val marker = body.lastIndexOf("endstream")
        var dataEnd = if (marker >= dataStart) marker else body.length
        while (dataEnd > dataStart && (body[dataEnd - 1] == '\n' || body[dataEnd - 1] == '\r')) dataEnd--
        val raw = body.substring(dataStart, dataEnd).toByteArray(Charsets.ISO_8859_1)
        val header = body.substring(0, stream.range.first)
        return if (FlateMarker in header) inflate(raw) else raw
    }

    private fun body(number: Int): String? = bodies[number]?.let { source.substring(it.first, it.last + 1) }

    private fun inflate(compressed: ByteArray): ByteArray? {
        val inflater = Inflater()
        return try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(BufferSize)
            while (!inflater.finished() && out.size() < MaxDecompressed) {
                val count = inflater.inflate(buffer)
                if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
                out.write(buffer, 0, count)
            }
            out.toByteArray()
        } catch (_: DataFormatException) {
            null
        } finally {
            inflater.end()
        }
    }

    private companion object {
        val ObjectStart = Regex("(\\d+)\\s+\\d+\\s+obj(?![a-z])")
        val StreamKeyword = Regex("(?<![A-Za-z])stream(?:\\r\\n|\\n|\\r)")
        const val EndObject = "endobj"
        const val FlateMarker = "FlateDecode"
        const val BufferSize = 8192
        const val MaxDecompressed = 8 * 1024 * 1024
    }
}
