package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal object SchoolPayrollParser {

    private val Tag = Regex("<[^>]*>")
    private val Blank = Regex("\\s+")
    private val TaxCode = Regex("^[A-Z]{6}\\d{2}[A-Z]\\d{2}[A-Z]\\d{3}[A-Z]$")
    private val Action = Regex("onclick\\s*=\\s*\"[^\"(]{0,64}\\(([^)]{0,512})\\)", RegexOption.IGNORE_CASE)
    private const val MaxRows = 500
    private const val MaxCells = 16
    private const val MaxCellLength = 200
    private const val MaxRefs = 8

    fun parse(section: SchoolPayrollSection, root: JsonElement): List<SchoolPayrollRow>? {
        val data = (root as? JsonObject)?.get("data") as? JsonArray ?: return if (root is JsonObject) emptyList() else null
        return data.take(MaxRows).mapNotNull { row -> (row as? JsonArray)?.let { toRow(section, it) } }
    }

    fun table(root: JsonElement?): List<List<String>> =
        root?.let { parse(SchoolPayrollSection.PAYMENTS, it) }.orEmpty()
            .map { row -> row.cells.filter { it.isNotEmpty() } }

    fun rawRows(root: JsonElement?): List<List<String>> {
        val data = (root as? JsonObject)?.get("data") as? JsonArray ?: return emptyList()
        return data.take(MaxRows).mapNotNull { row ->
            (row as? JsonArray)?.take(MaxCells)?.map { cell ->
                (cell as? JsonPrimitive)?.contentOrNull.orEmpty().let(::clean)
            }
        }
    }

    private fun toRow(section: SchoolPayrollSection, row: JsonArray): SchoolPayrollRow? {
        val raw = row.take(MaxCells).map { (it as? JsonPrimitive)?.contentOrNull.orEmpty() }
        val refs = raw.firstOrNull { it.contains("onclick", ignoreCase = true) }?.let(::references).orEmpty()
        val cells = raw.filterNot { it.contains("<div", ignoreCase = true) && it.contains("onclick", ignoreCase = true) }
            .map(::clean)
            .filterNot { TaxCode.matches(it) }
        if (cells.all { it.isEmpty() }) return null
        return SchoolPayrollRow(section, cells, refs)
    }

    fun clean(value: String): String =
        value.replace(Tag, " ").replace("&nbsp;", " ").replace("&amp;", "&").replace(Blank, " ").trim().take(MaxCellLength)

    fun references(html: String): List<String> {
        val arguments = Action.find(html)?.groupValues?.get(1).orEmpty()
        if (arguments.isBlank()) return emptyList()
        return arguments.split(',')
            .map { token -> token.trim().trim('\'', '"') }
            .filter { value -> value.isNotEmpty() && NoipaInputSanitizer.isValidRefToken(value) }
            .take(MaxRefs)
    }
}
