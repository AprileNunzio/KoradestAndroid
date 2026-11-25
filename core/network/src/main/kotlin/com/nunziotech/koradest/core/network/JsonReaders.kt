package com.nunziotech.koradest.core.network

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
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

private val ItalianDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

internal fun parseDate(raw: String?): LocalDate? {
    if (raw.isNullOrBlank()) return null
    val value = raw.trim()
    return try {
        when {
            value.length >= 10 && value[4] == '-' -> LocalDate.parse(value.substring(0, 10))
            value.length >= 10 && value[2] == '/' -> LocalDate.parse(value.substring(0, 10), ItalianDate)
            value.all { it.isDigit() } && value.length == 8 -> LocalDate.parse(value, DateTimeFormatter.BASIC_ISO_DATE)
            else -> null
        }
    } catch (_: DateTimeParseException) {
        null
    }
}

internal fun BigDecimal.toCents(): Long = setScale(2, RoundingMode.HALF_EVEN).movePointRight(2).longValueExact()
