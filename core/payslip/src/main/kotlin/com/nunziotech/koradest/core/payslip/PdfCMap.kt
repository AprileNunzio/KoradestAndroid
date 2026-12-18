package com.nunziotech.koradest.core.payslip

internal class PdfCMap private constructor(
    private val entries: Map<Int, String>,
    val codeBytes: Int,
) {

    fun decode(data: ByteArray): String {
        val out = StringBuilder()
        var index = 0
        while (index + codeBytes <= data.size) {
            var code = 0
            repeat(codeBytes) { code = (code shl 8) or (data[index + it].toInt() and 0xFF) }
            index += codeBytes
            val mapped = entries[code]
            when {
                mapped != null -> out.append(mapped)
                codeBytes == 1 && code >= 32 -> out.append(code.toChar())
            }
        }
        return out.toString()
    }

    companion object {

        private val CodeSpace = Regex("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>")
        private val CharEntry = Regex("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]*)>")
        private val RangeArray = Regex("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>\\s*\\[([^\\]]*)]")
        private val RangeStart = Regex("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>")
        private val Hex = Regex("<([0-9A-Fa-f]*)>")
        private const val MaxRangeSpan = 65535

        fun parse(text: String): PdfCMap {
            val entries = HashMap<Int, String>()
            var width = 0
            blocks(text, "begincodespacerange", "endcodespacerange").forEach { block ->
                CodeSpace.findAll(block).forEach { width = maxOf(width, it.groupValues[1].length / 2) }
            }
            blocks(text, "beginbfchar", "endbfchar").forEach { block ->
                CharEntry.findAll(block).forEach { match ->
                    val source = match.groupValues[1].toIntOrNull(16) ?: return@forEach
                    entries[source] = unicode(match.groupValues[2])
                }
            }
            blocks(text, "beginbfrange", "endbfrange").forEach { block ->
                val withoutArrays = RangeArray.replace(block) { match ->
                    val first = match.groupValues[1].toIntOrNull(16)
                    val last = match.groupValues[2].toIntOrNull(16)
                    if (first != null && last != null && last >= first && last - first <= MaxRangeSpan) {
                        Hex.findAll(match.groupValues[3]).forEachIndexed { offset, value ->
                            if (first + offset <= last) entries[first + offset] = unicode(value.groupValues[1])
                        }
                    }
                    ""
                }
                RangeStart.findAll(withoutArrays).forEach { match ->
                    val first = match.groupValues[1].toIntOrNull(16) ?: return@forEach
                    val last = match.groupValues[2].toIntOrNull(16) ?: return@forEach
                    val destination = match.groupValues[3].toIntOrNull(16) ?: return@forEach
                    if (last < first || last - first > MaxRangeSpan) return@forEach
                    for (offset in 0..(last - first)) {
                        entries[first + offset] = String(Character.toChars(destination + offset))
                    }
                }
            }
            val resolvedWidth = when {
                width in 1..2 -> width
                entries.keys.any { it > 0xFF } -> 2
                else -> 1
            }
            return PdfCMap(entries, resolvedWidth)
        }

        private fun blocks(text: String, open: String, close: String): List<String> {
            val result = ArrayList<String>()
            var cursor = 0
            while (true) {
                val start = text.indexOf(open, cursor)
                if (start < 0) break
                val end = text.indexOf(close, start)
                if (end < 0) break
                result.add(text.substring(start + open.length, end))
                cursor = end + close.length
            }
            return result
        }

        private fun unicode(hex: String): String {
            if (hex.length == 2) return hex.toInt(16).toChar().toString()
            val out = StringBuilder()
            for (index in 0 until hex.length - 3 step 4) {
                val code = hex.substring(index, index + 4).toIntOrNull(16) ?: continue
                out.append(code.toChar())
            }
            return out.toString()
        }
    }
}
