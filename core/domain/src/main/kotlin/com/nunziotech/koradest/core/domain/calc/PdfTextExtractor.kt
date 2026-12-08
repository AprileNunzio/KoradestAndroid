package com.nunziotech.koradest.core.domain.calc

import java.io.ByteArrayOutputStream
import java.util.zip.DataFormatException
import java.util.zip.Inflater

object PdfTextExtractor {

    private val StreamStart = "stream".toByteArray(Charsets.ISO_8859_1)
    private val StreamEnd = "endstream".toByteArray(Charsets.ISO_8859_1)
    private val BfCharRegex = Regex("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>")
    private val BfRangeRegex = Regex("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>")
    private const val MaxDecompressedStream = 8 * 1024 * 1024

    fun extract(pdfBytes: ByteArray): String {
        if (pdfBytes.isEmpty()) return ""
        val streams = extractStreams(pdfBytes)
        val cmap = parseCmaps(streams)
        val lines = mutableListOf<String>()
        for (stream in streams) {
            val text = stream.toString(Charsets.ISO_8859_1)
            if ("beginbfchar" in text || "beginbfrange" in text) continue
            if ("BT" in text && ("Tj" in text || "TJ" in text || "'" in text)) {
                extractTextBlocks(text, cmap, lines)
            }
        }
        if (lines.isEmpty()) {
            val raw = pdfBytes.toString(Charsets.ISO_8859_1)
            if ("BT" in raw && ("Tj" in raw || "TJ" in raw)) {
                extractTextBlocks(raw, cmap, lines)
            }
        }
        return lines
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    private fun extractStreams(bytes: ByteArray): List<ByteArray> {
        val result = mutableListOf<ByteArray>()
        var cursor = 0
        while (cursor < bytes.size) {
            val start = indexOf(bytes, StreamStart, cursor)
            if (start < 0) break
            var dataStart = start + StreamStart.size
            if (dataStart < bytes.size && bytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < bytes.size && bytes[dataStart] == '\n'.code.toByte()) {
                dataStart++
            } else {
                cursor = start + StreamStart.size
                continue
            }
            val end = indexOf(bytes, StreamEnd, dataStart)
            if (end < 0) break
            var dataEnd = end
            while (dataEnd > dataStart && (bytes[dataEnd - 1] == '\n'.code.toByte() || bytes[dataEnd - 1] == '\r'.code.toByte())) {
                dataEnd--
            }
            val dictStart = (start - 512).coerceAtLeast(0)
            val dictText = String(bytes, dictStart, start - dictStart, Charsets.ISO_8859_1)
            val raw = bytes.copyOfRange(dataStart, dataEnd)
            val afterAscii85 = if ("ASCII85Decode" in dictText) decodeAscii85(raw) ?: raw else raw
            val decoded = if ("FlateDecode" in dictText) inflate(afterAscii85) else afterAscii85
            if (decoded != null && decoded.isNotEmpty()) result.add(decoded)
            cursor = end + StreamEnd.size
        }
        return result
    }

    private fun decodeAscii85(input: ByteArray): ByteArray? {
        val out = ByteArrayOutputStream()
        val group = IntArray(5)
        var count = 0
        var i = 0
        while (i < input.size) {
            val ch = input[i].toInt() and 0xFF
            i++
            if (ch == '~'.code) break
            if (ch <= 32) continue
            if (ch == 'z'.code && count == 0) {
                out.write(0)
                out.write(0)
                out.write(0)
                out.write(0)
                continue
            }
            if (ch < 33 || ch > 117) return null
            group[count++] = ch - 33
            if (count == 5) {
                var value = 0L
                for (k in 0 until 5) value = value * 85L + group[k]
                out.write(((value ushr 24) and 0xFF).toInt())
                out.write(((value ushr 16) and 0xFF).toInt())
                out.write(((value ushr 8) and 0xFF).toInt())
                out.write((value and 0xFF).toInt())
                count = 0
            }
        }
        if (count > 1) {
            for (k in count until 5) group[k] = 84
            var value = 0L
            for (k in 0 until 5) value = value * 85L + group[k]
            for (b in 0 until (count - 1)) {
                out.write(((value ushr (24 - b * 8)) and 0xFF).toInt())
            }
        }
        return out.toByteArray()
    }

    private fun inflate(compressed: ByteArray): ByteArray? {
        val inflater = Inflater()
        return try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (!inflater.finished() && out.size() < MaxDecompressedStream) {
                val count = inflater.inflate(buffer)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buffer, 0, count)
                }
            }
            out.toByteArray()
        } catch (_: DataFormatException) {
            null
        } finally {
            inflater.end()
        }
    }

    private fun parseCmaps(streams: List<ByteArray>): Map<Int, String> {
        val map = mutableMapOf<Int, String>()
        for (stream in streams) {
            val text = stream.toString(Charsets.ISO_8859_1)
            if ("beginbfchar" !in text && "beginbfrange" !in text) continue
            var pos = 0
            while (true) {
                val start = text.indexOf("beginbfchar", pos)
                if (start < 0) break
                val end = text.indexOf("endbfchar", start)
                if (end < 0) break
                BfCharRegex.findAll(text.substring(start, end)).forEach { match ->
                    val src = match.groupValues[1].toIntOrNull(16) ?: return@forEach
                    map[src] = decodeHexUnicode(match.groupValues[2])
                }
                pos = end + 9
            }
            pos = 0
            while (true) {
                val start = text.indexOf("beginbfrange", pos)
                if (start < 0) break
                val end = text.indexOf("endbfrange", start)
                if (end < 0) break
                BfRangeRegex.findAll(text.substring(start, end)).forEach { match ->
                    val from = match.groupValues[1].toIntOrNull(16) ?: return@forEach
                    val to = match.groupValues[2].toIntOrNull(16) ?: return@forEach
                    val dstStart = match.groupValues[3].toIntOrNull(16) ?: return@forEach
                    val span = (to - from).coerceAtMost(512)
                    for (offset in 0..span) {
                        map[from + offset] = String(Character.toChars(dstStart + offset))
                    }
                }
                pos = end + 10
            }
        }
        return map
    }

    private fun extractTextBlocks(content: String, cmap: Map<Int, String>, lines: MutableList<String>) {
        var pos = 0
        while (pos < content.length) {
            val bt = content.indexOf("BT", pos)
            if (bt < 0) break
            val et = content.indexOf("ET", bt + 2)
            if (et < 0) break
            parseTextBlock(content.substring(bt + 2, et), cmap, lines)
            pos = et + 2
        }
    }

    private fun parseTextBlock(block: String, cmap: Map<Int, String>, lines: MutableList<String>) {
        val current = StringBuilder()
        var i = 0
        val pending = mutableListOf<String>()

        fun flushLine() {
            if (current.isNotEmpty()) {
                lines.add(current.toString())
                current.setLength(0)
            }
        }

        while (i < block.length) {
            val ch = block[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' -> {
                    val (decoded, next) = readLiteralString(block, i)
                    pending.add(decoded)
                    i = next
                }
                ch == '<' && i + 1 < block.length && block[i + 1] != '<' -> {
                    val close = block.indexOf('>', i + 1)
                    if (close < 0) break
                    pending.add(decodeHexString(block.substring(i + 1, close), cmap))
                    i = close + 1
                }
                ch == '[' -> {
                    val (parts, next) = readArray(block, i, cmap)
                    pending.add(parts)
                    i = next
                }
                else -> {
                    val start = i
                    while (i < block.length && !block[i].isWhitespace() && block[i] !in "()<>[]/") i++
                    val token = if (i == start) {
                        i++
                        block[start].toString()
                    } else {
                        block.substring(start, i)
                    }
                    when (token) {
                        "Tj", "TJ" -> {
                            pending.forEach { current.append(it) }
                            pending.clear()
                        }
                        "'", "\"" -> {
                            flushLine()
                            pending.forEach { current.append(it) }
                            pending.clear()
                        }
                        "T*", "Td", "TD", "Tm" -> {
                            flushLine()
                            pending.clear()
                        }
                    }
                }
            }
        }
        flushLine()
    }

    private fun readArray(text: String, start: Int, cmap: Map<Int, String>): Pair<String, Int> {
        val out = StringBuilder()
        var i = start + 1
        while (i < text.length && text[i] != ']') {
            when {
                text[i] == '(' -> {
                    val (decoded, next) = readLiteralString(text, i)
                    out.append(decoded)
                    i = next
                }
                text[i] == '<' && i + 1 < text.length && text[i + 1] != '<' -> {
                    val close = text.indexOf('>', i + 1)
                    if (close < 0) return out.toString() to text.length
                    out.append(decodeHexString(text.substring(i + 1, close), cmap))
                    i = close + 1
                }
                text[i] == '-' || text[i].isDigit() -> {
                    val numStart = i
                    if (text[i] == '-') i++
                    while (i < text.length && (text[i].isDigit() || text[i] == '.')) i++
                    val kern = text.substring(numStart, i).toDoubleOrNull() ?: 0.0
                    if (kern <= -180.0 && out.isNotEmpty() && !out.last().isWhitespace()) out.append(' ')
                }
                else -> i++
            }
        }
        return out.toString() to (if (i < text.length) i + 1 else text.length)
    }

    private fun readLiteralString(text: String, start: Int): Pair<String, Int> {
        val out = StringBuilder()
        var i = start + 1
        var depth = 1
        while (i < text.length && depth > 0) {
            val c = text[i]
            when {
                c == '\\' && i + 1 < text.length -> {
                    val next = text[i + 1]
                    when (next) {
                        'n' -> {
                            out.append('\n')
                            i += 2
                        }
                        'r' -> {
                            out.append('\r')
                            i += 2
                        }
                        't' -> {
                            out.append('\t')
                            i += 2
                        }
                        'b' -> {
                            out.append('\b')
                            i += 2
                        }
                        '(', ')', '\\' -> {
                            out.append(next)
                            i += 2
                        }
                        in '0'..'7' -> {
                            var oct = 0
                            var count = 0
                            var j = i + 1
                            while (j < text.length && count < 3 && text[j] in '0'..'7') {
                                oct = oct * 8 + (text[j] - '0')
                                j++
                                count++
                            }
                            out.append(oct.toChar())
                            i = j
                        }
                        else -> i += 2
                    }
                }
                c == '(' -> {
                    depth++
                    out.append(c)
                    i++
                }
                c == ')' -> {
                    depth--
                    if (depth > 0) out.append(c)
                    i++
                }
                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString() to i
    }

    private fun decodeHexString(raw: String, cmap: Map<Int, String>): String {
        val hex = raw.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        if (hex.isEmpty()) return ""
        val padded = if (hex.length % 2 == 0) hex else "${hex}0"
        if (padded.startsWith("FEFF", ignoreCase = true) && padded.length >= 4) {
            return decodeHexUnicode(padded.substring(4))
        }
        if (cmap.isNotEmpty() && padded.length % 4 == 0) {
            val mapped = StringBuilder()
            var hits = 0
            for (i in padded.indices step 4) {
                val code = padded.substring(i, i + 4).toIntOrNull(16) ?: continue
                val value = cmap[code]
                if (value != null) {
                    mapped.append(value)
                    hits++
                } else if (code in 32..255) {
                    mapped.append(code.toChar())
                }
            }
            if (hits > 0) return mapped.toString()
        }
        val out = StringBuilder()
        for (i in padded.indices step 2) {
            val byte = padded.substring(i, i + 2).toIntOrNull(16) ?: continue
            val value = cmap[byte]
            if (value != null) {
                out.append(value)
            } else if (byte in 32..255) {
                out.append(byte.toChar())
            }
        }
        return out.toString()
    }

    private fun decodeHexUnicode(hex: String): String {
        val out = StringBuilder()
        if (hex.length >= 4 && hex.length % 4 == 0) {
            for (i in hex.indices step 4) {
                val code = hex.substring(i, i + 4).toIntOrNull(16) ?: continue
                out.append(code.toChar())
            }
        } else if (hex.length >= 2 && hex.length % 2 == 0) {
            for (i in hex.indices step 2) {
                val code = hex.substring(i, i + 2).toIntOrNull(16) ?: continue
                out.append(code.toChar())
            }
        }
        return out.toString()
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray, start: Int): Int {
        outer@ for (i in start..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
