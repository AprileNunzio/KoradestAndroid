package com.nunziotech.koradest.core.notices

import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
internal data class NoticeFeedDto(
    val version: Int = 0,
    val notices: List<NoticeDto> = emptyList(),
)

@Serializable
internal data class NoticeDto(
    val id: String? = null,
    val title: String? = null,
    val body: String? = null,
    val showAt: String? = null,
    val expiresAt: String? = null,
    val mandatory: Boolean = false,
    val url: String? = null,
)

object NoticeFeedParser {

    const val SupportedVersion = 1
    const val MaxNotices = 50
    const val MaxIdLength = 64
    const val MaxTitleLength = 80
    const val MaxBodyLength = 600
    const val MaxUrlLength = 300

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        coerceInputValues = true
    }

    private val idPattern = Regex("^[A-Za-z0-9._-]+$")

    fun parse(raw: String): List<RemoteNotice> {
        val feed = try {
            json.decodeFromString(NoticeFeedDto.serializer(), raw)
        } catch (_: SerializationException) {
            return emptyList()
        } catch (_: IllegalArgumentException) {
            return emptyList()
        }
        if (feed.version != SupportedVersion) return emptyList()
        return feed.notices
            .asSequence()
            .take(MaxNotices)
            .mapNotNull(::toNotice)
            .distinctBy { it.id }
            .toList()
    }

    private fun toNotice(dto: NoticeDto): RemoteNotice? {
        val id = dto.id?.trim()?.takeIf { it.length in 1..MaxIdLength && idPattern.matches(it) } ?: return null
        val title = clean(dto.title, MaxTitleLength) ?: return null
        val body = clean(dto.body, MaxBodyLength) ?: return null
        val showAt = parseInstant(dto.showAt) ?: return null
        val expiresAt = dto.expiresAt?.let { parseInstant(it) ?: return null }
        if (expiresAt != null && !expiresAt.isAfter(showAt)) return null
        return RemoteNotice(
            id = id,
            title = title,
            body = body,
            showAt = showAt,
            expiresAt = expiresAt,
            mandatory = dto.mandatory,
            url = dto.url?.trim()?.takeIf(::isAllowedUrl),
        )
    }

    private fun clean(value: String?, max: Int): String? {
        val cleaned = value
            ?.filterNot { it.isISOControl() && it != '\n' }
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        return cleaned.take(max)
    }

    private fun parseInstant(value: String?): Instant? {
        if (value.isNullOrBlank()) return null
        return try {
            OffsetDateTime.parse(value.trim()).toInstant()
        } catch (_: DateTimeParseException) {
            null
        }
    }

    internal fun isAllowedUrl(value: String): Boolean {
        if (value.length > MaxUrlLength) return false
        val lower = value.lowercase()
        return lower.startsWith("https://nunziotech.com/") || lower.startsWith("https://www.nunziotech.com/")
    }
}
