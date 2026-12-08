package com.nunziotech.koradest.core.model

import java.time.LocalDate

/** Gravità di una segnalazione normativa mostrata all'utente. */
enum class IssueSeverity { INFO, WARNING, ERROR }

/**
 * Codici delle anomalie rilevate automaticamente confrontando i dati inseriti
 * con il CCNL Scuola, gli orientamenti ARAN e le norme vigenti.
 */
enum class IssueCode {
    /** Nessun contratto attivo oggi: nessun diritto matura e non si possono registrare assenze. */
    NOT_IN_SERVICE,

    /** Assenza registrata in un periodo non coperto da alcun servizio. */
    ABSENCE_OUTSIDE_SERVICE,

    /** Superato il massimo annuo previsto dal contratto per la tipologia di assenza. */
    QUOTA_EXCEEDED,

    /** Tipologia di assenza non retribuita per il contratto in essere. */
    UNPAID_FOR_CONTRACT,

    /** Superato il periodo di malattia retribuito: giorni senza retribuzione. */
    SICK_LEAVE_UNPAID_DAYS,

    /** Raggiunto il periodo massimo di comporto per malattia. */
    SICK_LEAVE_CEILING_REACHED,

    /** Due servizi incompatibili si sovrappongono (non configurano un art. 59/70). */
    OVERLAPPING_SERVICES,

    /** Sesso non indicato: impossibile calcolare maternità/paternità. */
    SEX_MISSING,

    /** Gravidanza dichiarata senza data presunta del parto. */
    PREGNANCY_DUE_DATE_MISSING,

    /** Data presunta del parto già trascorsa: aggiornare la situazione familiare. */
    PREGNANCY_DUE_DATE_PAST,

    /** Codice fiscale incoerente con data di nascita o sesso. */
    FISCAL_CODE_MISMATCH,

    /** Documento scaduto. */
    DOCUMENT_EXPIRED,
}

/**
 * Segnalazione puramente descrittiva (nessuna stringa localizzata): la UI la traduce
 * tramite [code] e mostra eventuali parametri.
 */
data class ComplianceIssue(
    val code: IssueCode,
    val severity: IssueSeverity,
    val category: AbsenceCategory? = null,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val used: Int? = null,
    val quota: Int? = null,
    val subject: String = "",
)
