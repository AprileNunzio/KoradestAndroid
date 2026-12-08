@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class VaultCategory {
    CONTRACT,
    SERVICE_CERTIFICATE,
    DIPLOMA_TITLE,
    ID_DOCUMENT,
    MEDICAL,
    RECEIPT_730,
    OTHER,
}

@Serializable
data class VaultDocument(
    val id: String,
    val title: String,
    val category: VaultCategory,
    val addedOn: LocalDate,
    val expiresOn: LocalDate? = null,
    val mimeType: String = "application/pdf",
    val sizeBytes: Long = 0L,
    val notes: String = "",
)
