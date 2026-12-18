package com.nunziotech.koradest.core.notices

import java.time.Instant
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
internal data class StoredNotice(
    val id: String,
    val title: String,
    val body: String,
    val showAt: Long,
    val expiresAt: Long? = null,
    val mandatory: Boolean = false,
    val url: String? = null,
)

internal object NoticeStorage {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(StoredNotice.serializer())

    fun encode(notices: List<RemoteNotice>): String =
        json.encodeToString(
            serializer,
            notices.map { StoredNotice(it.id, it.title, it.body, it.showAt.toEpochMilli(), it.expiresAt?.toEpochMilli(), it.mandatory, it.url) },
        )

    fun decode(raw: String?): List<RemoteNotice> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(serializer, raw).mapNotNull(::toNotice)
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    private fun toNotice(stored: StoredNotice): RemoteNotice? =
        NoticeFactory.create(
            id = stored.id,
            title = stored.title,
            body = stored.body,
            mandatory = stored.mandatory,
            expiresAtEpochMs = null,
            url = stored.url,
            receivedAt = Instant.ofEpochMilli(stored.showAt),
        )?.copy(expiresAt = stored.expiresAt?.let(Instant::ofEpochMilli))
}
