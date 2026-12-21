package com.nunziotech.koradest.core.network

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal fun JsonObject.text(vararg keys: String): String? =
    keys.firstNotNullOfOrNull { key ->
        (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    }

internal fun JsonObject.cents(vararg keys: String): Long? {
    val raw = text(*keys) ?: return null
    val normalized = if (raw.contains(',')) raw.replace(".", "").replace(',', '.') else raw
    val number = normalized.toBigDecimalOrNull() ?: return null
    return number.setScale(2, RoundingMode.HALF_EVEN).movePointRight(2).longValueExact()
}

internal fun JsonObject.int(vararg keys: String): Int? = text(*keys)?.toIntOrNull()

internal fun JsonObject.array(vararg keys: String): JsonArray? =
    keys.firstNotNullOfOrNull { this[it] as? JsonArray }

internal fun JsonObject.obj(vararg keys: String): JsonObject? =
    keys.firstNotNullOfOrNull { this[it] as? JsonObject }

internal val JsonElement.asObject: JsonObject? get() = this as? JsonObject

private val IsoDatePattern = Regex("^(\\d{4})-(\\d{1,2})-(\\d{1,2})(?:[T ].*)?$")
private val ItalianDatePattern = Regex("^(\\d{1,2})[/.\\-](\\d{1,2})[/.\\-](\\d{4})(?:[T ,].*)?$")
private val CompactDatePattern = Regex("^(\\d{4})(\\d{2})(\\d{2})$")

internal fun parseDate(raw: String?): LocalDate? {
    if (raw.isNullOrBlank()) return null
    val value = raw.trim()
    val (year, month, day) = (
        IsoDatePattern.matchEntire(value)?.destructured?.let { (y, m, d) -> Triple(y, m, d) }
            ?: ItalianDatePattern.matchEntire(value)?.destructured?.let { (d, m, y) -> Triple(y, m, d) }
            ?: CompactDatePattern.matchEntire(value)?.destructured?.let { (y, m, d) -> Triple(y, m, d) }
        ) ?: return null
    return try {
        LocalDate.of(year.toInt(), month.toInt(), day.toInt())
    } catch (_: java.time.DateTimeException) {
        null
    }
}
internal fun BigDecimal.toCents(): Long = setScale(2, RoundingMode.HALF_EVEN).movePointRight(2).longValueExact()
