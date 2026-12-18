package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaRecordKind
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

internal object ArchiveIdentity {

    private val Formats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
    )

    fun birthDate(archive: NoipaArchive): LocalDate? {
        val raw = archive.records
            .filter { it.kind == NoipaRecordKind.IDENTITY }
            .firstNotNullOfOrNull { record ->
                record.fields.firstOrNull { it.key == NoipaFieldKey.BIRTH_DATE }?.value?.trim()?.takeIf { it.isNotEmpty() }
            } ?: return null
        val cleaned = raw.substringBefore('T').substringBefore(' ')
        return Formats.firstNotNullOfOrNull { format ->
            try {
                LocalDate.parse(cleaned, format)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}
