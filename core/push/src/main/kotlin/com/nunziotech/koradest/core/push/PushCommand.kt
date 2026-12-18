package com.nunziotech.koradest.core.push

import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

sealed interface PushCommand {

    data class Alert(
        val id: String?,
        val title: String,
        val body: String,
        val mandatory: Boolean = false,
        val expiresAt: Instant? = null,
        val url: String? = null,
    ) : PushCommand

    companion object {
        fun from(data: Map<String, String>): PushCommand? =
            when (data[PushConfig.CommandKey]) {
                PushConfig.CommandAlert -> alert(data)
                else -> null
            }

        private fun alert(data: Map<String, String>): Alert? {
            val title = data[PushConfig.KeyTitle]?.trim().orEmpty()
            val body = data[PushConfig.KeyBody]?.trim().orEmpty()
            if (title.isEmpty() && body.isEmpty()) return null
            return Alert(
                id = data[PushConfig.KeyId]?.trim()?.takeIf { it.isNotEmpty() },
                title = title,
                body = body,
                mandatory = data[PushConfig.KeyMandatory]?.trim()?.toBooleanStrictOrNull() ?: false,
                expiresAt = data[PushConfig.KeyExpiresAt]?.let(::parseInstant),
                url = data[PushConfig.KeyUrl]?.trim()?.takeIf { it.isNotEmpty() },
            )
        }

        private fun parseInstant(value: String): Instant? =
            try {
                OffsetDateTime.parse(value.trim()).toInstant()
            } catch (_: DateTimeParseException) {
                null
            }
    }
}
