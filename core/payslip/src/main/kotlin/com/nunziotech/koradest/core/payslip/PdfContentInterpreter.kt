package com.nunziotech.koradest.core.payslip

import kotlin.math.abs

internal class PdfContentInterpreter(
    private val page: Int,
    private val fonts: Map<String, PdfCMap>,
) {

    private class Name(val value: String)

    private val runs = ArrayList<TextRun>()
    private var ctm = Identity
    private val saved = ArrayDeque<DoubleArray>()
    private var textMatrix = Identity
    private var lineMatrix = Identity
    private var fontName = ""
    private var fontSize = DefaultSize
    private var leading = 0.0

    fun interpret(content: String): List<TextRun> {
        val operands = ArrayList<Any>()
        var index = 0
        while (index < content.length) {
            val char = content[index]
            when {
                char.isWhitespace() -> index++
                char == '%' -> index = skipLine(content, index)
                char == '(' -> {
                    val (bytes, next) = readLiteral(content, index)
                    operands.add(bytes)
                    index = next
                }
                char == '<' && content.startsWith("<<", index) -> index += 2
                char == '<' -> {
                    val close = content.indexOf('>', index + 1)
                    if (close < 0) return runs
                    operands.add(hexBytes(content.substring(index + 1, close)))
                    index = close + 1
                }
                char == '>' -> index++
                char == '[' -> {
                    val (items, next) = readArray(content, index + 1)
                    operands.add(items)
                    index = next
                }
                char == ']' -> index++
                char == '/' -> {
                    val end = tokenEnd(content, index + 1)
                    operands.add(Name(content.substring(index + 1, end)))
                    index = end
                }
                char.isDigit() || char == '-' || char == '+' || char == '.' -> {
                    val end = tokenEnd(content, index)
                    val number = content.substring(index, end).toDoubleOrNull()
                    if (number != null) operands.add(number)
                    index = maxOf(end, index + 1)
                }
                else -> {
                    val end = tokenEnd(content, index)
                    val word = content.substring(index, maxOf(end, index + 1))
                    index = maxOf(end, index + 1)
                    if (word == "BI") index = skipInlineImage(content, index)
                    execute(word, operands)
                    operands.clear()
                }
            }
        }
        return runs
    }

    private fun execute(operator: String, operands: List<Any>) {
        when (operator) {
            "q" -> saved.addLast(ctm)
            "Q" -> if (saved.isNotEmpty()) ctm = saved.removeLast()
            "cm" -> numbers(operands, 6)?.let { ctm = multiply(it, ctm) }
            "BT" -> {
                textMatrix = Identity
                lineMatrix = Identity
            }
            "Tf" -> {
                val name = operands.getOrNull(operands.size - 2) as? Name
                val size = operands.lastOrNull() as? Double
                if (name != null) fontName = name.value
                if (size != null) fontSize = size
            }
            "TL" -> (operands.lastOrNull() as? Double)?.let { leading = it }
            "Tm" -> numbers(operands, 6)?.let {
                textMatrix = it
                lineMatrix = it
            }
            "Td" -> numbers(operands, 2)?.let { moveLine(it[0], it[1]) }
            "TD" -> numbers(operands, 2)?.let {
                leading = -it[1]
                moveLine(it[0], it[1])
            }
            "T*" -> moveLine(0.0, -leading)
            "Tj" -> (operands.lastOrNull() as? ByteArray)?.let { emit(decode(it)) }
            "'" -> {
                moveLine(0.0, -leading)
                (operands.lastOrNull() as? ByteArray)?.let { emit(decode(it)) }
            }
            "\"" -> {
                moveLine(0.0, -leading)
                (operands.lastOrNull() as? ByteArray)?.let { emit(decode(it)) }
            }
            "TJ" -> (operands.lastOrNull() as? List<*>)?.let { emit(decodeArray(it)) }
        }
    }

    private fun moveLine(tx: Double, ty: Double) {
        lineMatrix = multiply(doubleArrayOf(1.0, 0.0, 0.0, 1.0, tx, ty), lineMatrix)
        textMatrix = lineMatrix
    }

    private fun decodeArray(items: List<*>): String {
        val out = StringBuilder()
        items.forEach { item ->
            when (item) {
                is ByteArray -> out.append(decode(item))
                is Double -> if (item <= SpaceKern && out.isNotEmpty() && !out.last().isWhitespace()) out.append(' ')
            }
        }
        return out.toString()
    }

    private fun decode(bytes: ByteArray): String =
        fonts[fontName]?.decode(bytes) ?: String(bytes, Charsets.ISO_8859_1)

    private fun emit(text: String) {
        if (text.isBlank()) return
        val matrix = multiply(textMatrix, ctm)
        val size = fontSize * abs(matrix[3]).let { if (it == 0.0) 1.0 else it }
        runs.add(TextRun(page, matrix[4], matrix[5], size, text.trim()))
        val advance = GlyphMetrics.width(text, fontSize)
        textMatrix = multiply(doubleArrayOf(1.0, 0.0, 0.0, 1.0, advance, 0.0), textMatrix)
    }

    private fun numbers(operands: List<Any>, count: Int): DoubleArray? {
        if (operands.size < count) return null
        val tail = operands.subList(operands.size - count, operands.size)
        if (tail.any { it !is Double }) return null
        return DoubleArray(count) { tail[it] as Double }
    }

    private fun multiply(left: DoubleArray, right: DoubleArray): DoubleArray = doubleArrayOf(
        left[0] * right[0] + left[1] * right[2],
        left[0] * right[1] + left[1] * right[3],
        left[2] * right[0] + left[3] * right[2],
        left[2] * right[1] + left[3] * right[3],
        left[4] * right[0] + left[5] * right[2] + right[4],
        left[4] * right[1] + left[5] * right[3] + right[5],
    )

    private fun readArray(text: String, start: Int): Pair<List<Any>, Int> {
        val items = ArrayList<Any>()
        var index = start
        while (index < text.length && text[index] != ']') {
            val char = text[index]
            when {
                char == '(' -> {
                    val (bytes, next) = readLiteral(text, index)
                    items.add(bytes)
                    index = next
                }
                char == '<' -> {
                    val close = text.indexOf('>', index + 1)
                    if (close < 0) return items to text.length
                    items.add(hexBytes(text.substring(index + 1, close)))
                    index = close + 1
                }
                char.isDigit() || char == '-' || char == '+' || char == '.' -> {
                    val end = tokenEnd(text, index)
                    text.substring(index, end).toDoubleOrNull()?.let { items.add(it) }
                    index = maxOf(end, index + 1)
                }
                else -> index++
            }
        }
        return items to minOf(index + 1, text.length)
    }

    private fun readLiteral(text: String, start: Int): Pair<ByteArray, Int> {
        val out = java.io.ByteArrayOutputStream()
        var index = start + 1
        var depth = 1
        while (index < text.length && depth > 0) {
            val char = text[index]
            when {
                char == '\\' && index + 1 < text.length -> {
                    val next = text[index + 1]
                    when {
                        next in '0'..'7' -> {
                            var value = 0
                            var digits = 0
                            var cursor = index + 1
                            while (cursor < text.length && digits < 3 && text[cursor] in '0'..'7') {
                                value = value * 8 + (text[cursor] - '0')
                                cursor++
                                digits++
                            }
                            out.write(value and 0xFF)
                            index = cursor
                        }
                        else -> {
                            out.write(
                                when (next) {
                                    'n' -> '\n'.code
                                    'r' -> '\r'.code
                                    't' -> '\t'.code
                                    'b' -> '\b'.code
                                    'f' -> 12
                                    else -> next.code
                                },
                            )
                            index += 2
                        }
                    }
                }
                char == '(' -> {
                    depth++
                    out.write(char.code)
                    index++
                }
                char == ')' -> {
                    depth--
                    if (depth > 0) out.write(char.code)
                    index++
                }
                else -> {
                    out.write(char.code and 0xFF)
                    index++
                }
            }
        }
        return out.toByteArray() to index
    }

    private fun hexBytes(raw: String): ByteArray {
        val digits = raw.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        val padded = if (digits.length % 2 == 0) digits else digits + "0"
        return ByteArray(padded.length / 2) { padded.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    private fun tokenEnd(text: String, start: Int): Int {
        var index = start
        while (index < text.length && !text[index].isWhitespace() && text[index] !in Delimiters) index++
        return index
    }

    private fun skipLine(text: String, start: Int): Int {
        var index = start
        while (index < text.length && text[index] != '\n' && text[index] != '\r') index++
        return index
    }

    private fun skipInlineImage(text: String, start: Int): Int {
        val marker = Regex("\\sEI(?=\\s|$)").find(text, start) ?: return text.length
        return marker.range.last + 1
    }

    private companion object {
        val Identity = doubleArrayOf(1.0, 0.0, 0.0, 1.0, 0.0, 0.0)
        const val Delimiters = "()<>[]/%"
        const val DefaultSize = 10.0
        const val SpaceKern = -200.0
    }
}
