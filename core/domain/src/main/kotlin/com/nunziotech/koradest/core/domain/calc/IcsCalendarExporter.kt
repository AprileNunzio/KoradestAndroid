package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.VaultDocument
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class CalendarEvent(
    val uid: String,
    val date: LocalDate,
    val summary: String,
    val description: String,
)

object IcsCalendarExporter {

    private val DateFormat = DateTimeFormatter.BASIC_ISO_DATE

    fun forNaspi(naspi: NaspiEstimate): String {
        val events = listOf(
            CalendarEvent(
                uid = "koradest-contract-end-${naspi.contractEnd}@koradest.local",
                date = naspi.contractEnd,
                summary = "Scadenza contratto scuola",
                description = "Ultimo giorno di contratto. Verifica ferie residue e prepara la domanda NASpI.",
            ),
            CalendarEvent(
                uid = "koradest-naspi-optimal-${naspi.optimalDeadline}@koradest.local",
                date = naspi.optimalDeadline,
                summary = "Finestra ottimale domanda NASpI (entro 8 gg)",
                description = "Presentare domanda INPS entro questa data per decorrenza immediata dall'ottavo giorno.",
            ),
            CalendarEvent(
                uid = "koradest-naspi-final-${naspi.finalDeadline}@koradest.local",
                date = naspi.finalDeadline,
                summary = "Scadenza ultima domanda NASpI (68 gg)",
                description = "Termine ultimo improrogabile di decadenza per la presentazione della domanda NASpI.",
            ),
        )
        return render(events)
    }

    fun forVaultDocument(document: VaultDocument): String? {
        val expiry = document.expiresOn ?: return null
        val event = CalendarEvent(
            uid = "koradest-vault-${document.id}@koradest.local",
            date = expiry,
            summary = "Scadenza documento: ${document.title}",
            description = document.notes.ifBlank { "Promemoria scadenza documento salvato nella Cassaforte Koradest." },
        )
        return render(listOf(event))
    }

    fun render(events: List<CalendarEvent>): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\n")
        sb.append("VERSION:2.0\r\n")
        sb.append("PRODID:-//NunzioTech//Koradest//IT\r\n")
        sb.append("CALSCALE:GREGORIAN\r\n")
        for (event in events) {
            val start = event.date.format(DateFormat)
            val end = event.date.plusDays(1).format(DateFormat)
            sb.append("BEGIN:VEVENT\r\n")
            sb.append("UID:").append(escape(event.uid)).append("\r\n")
            sb.append("DTSTART;VALUE=DATE:").append(start).append("\r\n")
            sb.append("DTEND;VALUE=DATE:").append(end).append("\r\n")
            sb.append("SUMMARY:").append(escape(event.summary)).append("\r\n")
            sb.append("DESCRIPTION:").append(escape(event.description)).append("\r\n")
            sb.append("END:VEVENT\r\n")
        }
        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }

    private fun escape(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")
}
