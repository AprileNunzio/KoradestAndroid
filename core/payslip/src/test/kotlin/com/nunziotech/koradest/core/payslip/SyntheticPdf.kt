package com.nunziotech.koradest.core.payslip

import java.io.ByteArrayOutputStream

internal data class SyntheticCell(val x: Double, val text: String, val bold: Boolean = false)

internal data class SyntheticRow(val page: Int, val y: Double, val cells: List<SyntheticCell>)

internal class SyntheticLayout {

    private val rows = ArrayList<SyntheticRow>()
    private var page = 1
    private var y = 765.0

    fun newPage() {
        page++
        y = 765.0
    }

    fun row(vararg cells: SyntheticCell) {
        rows.add(SyntheticRow(page, y, cells.toList()))
        y -= 9.0
    }

    fun gap(amount: Double = 20.0) {
        y -= amount
    }

    fun build(): ByteArray = SyntheticPdf.build(rows)

    companion object {
        fun left(x: Double, text: String, bold: Boolean = false) = SyntheticCell(x, text, bold)

        fun right(edge: Double, text: String) = SyntheticCell(edge - GlyphMetrics.width(text, 8.0), text)
    }
}

internal object SyntheticPdf {

    fun build(rows: List<SyntheticRow>): ByteArray {
        val regular = rows.flatMap { r -> r.cells.filter { !it.bold }.flatMap { it.text.toList() } }.distinct().sorted()
        val bold = rows.flatMap { r -> r.cells.filter { it.bold }.flatMap { it.text.toList() } }.distinct().sortedDescending()
        val regularCodes = regular.mapIndexed { index, char -> char to index + 1 }.toMap()
        val boldCodes = bold.mapIndexed { index, char -> char to index + 1 }.toMap()
        val pages = rows.map { it.page }.distinct().sorted()
        val objects = LinkedHashMap<Int, String>()
        objects[1] = "<</Type/Catalog/Pages 2 0 R>>"
        objects[2] = "<</Type/Pages/Kids[${pages.joinToString(" ") { "${PageBase + it * 2} 0 R" }}]/Count ${pages.size}>>"
        objects[10] = font("F-0", 12)
        objects[11] = font("F-1", 13)
        objects[12] = stream(cmap(regularCodes))
        objects[13] = stream(cmap(boldCodes))
        pages.forEach { page ->
            val number = PageBase + page * 2
            objects[number] = "<</Type/Page/Parent 2 0 R/Contents ${number + 1} 0 R/Resources<</Font<</F-0 10 0 R/F-1 11 0 R>>>>>>"
            objects[number + 1] = stream(content(rows.filter { it.page == page }, regularCodes, boldCodes))
        }
        val out = ByteArrayOutputStream()
        out.write("%PDF-1.4\n".toByteArray(Charsets.ISO_8859_1))
        objects.forEach { (number, body) -> out.write("$number 0 obj\n$body\nendobj\n".toByteArray(Charsets.ISO_8859_1)) }
        out.write("%%EOF\n".toByteArray(Charsets.ISO_8859_1))
        return out.toByteArray()
    }

    private fun font(name: String, cmap: Int) =
        "<</Type/Font/Subtype/Type0/Name/$name/BaseFont/TEST+$name/Encoding/Identity-H/ToUnicode $cmap 0 R>>"

    private fun stream(text: String) = "<</Length ${text.length}>>\nstream\n$text\nendstream"

    private fun cmap(codes: Map<Char, Int>): String {
        val lines = codes.entries.joinToString("\n") { "<%04X> <%04X>".format(it.value, it.key.code) }
        return "/CIDInit /ProcSet findresource begin\nbegincmap\n1 begincodespacerange\n<0000> <FFFF>\nendcodespacerange\n" +
            "${codes.size} beginbfchar\n$lines\nendbfchar\nendcmap\nend"
    }

    private fun content(rows: List<SyntheticRow>, regular: Map<Char, Int>, bold: Map<Char, Int>): String =
        rows.joinToString("\n") { row ->
            row.cells.joinToString("\n") { cell ->
                val codes = if (cell.bold) bold else regular
                val hex = cell.text.map { "%04X".format(codes.getValue(it)) }.joinToString("")
                val font = if (cell.bold) "F-1" else "F-0"
                "q 1 0 0 1 ${cell.x} ${row.y} cm BT /$font 8 Tf 1 0 0 1 0 0 Tm [<$hex>] TJ ET Q"
            }
        }

    private const val PageBase = 20
}
