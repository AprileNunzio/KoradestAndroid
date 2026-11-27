package com.nunziotech.koradest.core.network

import java.time.YearMonth
import java.util.Locale
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object JsonSearch {

    private const val MaxDepth = 6

    fun objects(element: JsonElement, depth: Int = 0): List<JsonObject> = when {
        depth > MaxDepth -> emptyList()
        element is JsonObject -> listOf(element) + element.values.flatMap { objects(it, depth + 1) }
        element is JsonArray -> element.flatMap { objects(it, depth + 1) }
        else -> emptyList()
    }
}

internal object ReferencePeriod {

    private val Year = Regex("(?<!\\d)(19|20)\\d{2}(?!\\d)")
    private val Compact = Regex("^(\\d{4})(\\d{2})$")
    private val Digits = Regex("(?<!\\d)\\d{1,2}(?!\\d)")
    private val Months = listOf(
        "gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno",
        "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre",
    )

    fun parse(raw: String?): YearMonth? {
        val text = raw?.trim()?.lowercase(Locale.ITALIAN)?.takeIf { it.isNotEmpty() } ?: return null
        Compact.matchEntire(text)?.let { match ->
            val month = match.groupValues[2].toInt()
            if (month in 1..12) return YearMonth.of(match.groupValues[1].toInt(), month)
        }
        val year = Year.find(text)?.value?.toIntOrNull() ?: return null
        val named = Months.indexOfFirst { text.contains(it) || text.contains(it.take(3) + " ") || text.contains(it.take(3) + "/") }
        if (named >= 0) return YearMonth.of(year, named + 1)
        val remainder = text.replaceFirst(Year, " ")
        val month = Digits.find(remainder)?.value?.toIntOrNull()?.takeIf { it in 1..12 } ?: return null
        return YearMonth.of(year, month)
    }
}
