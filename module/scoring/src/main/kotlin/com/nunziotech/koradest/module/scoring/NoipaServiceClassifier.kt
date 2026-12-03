package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaRecordKind
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

data class ClassifiedService(
    val kind: ServiceKind,
    val role: AtaProfile?,
)

object NoipaServiceClassifier {

    private val ItalianDate = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val IsoDate = DateTimeFormatter.ISO_LOCAL_DATE
    private val Whitespace = Regex("\\s+")
    private val Roles = listOf(
        "assistente amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "ass.te amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "ass. amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "ass amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "direttore dei servizi" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "funzionario" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "elevata qualificazione" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "dsga" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "assistente tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "ass.te tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "ass. tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "ass tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "cuoco" to AtaProfile.COOK,
        "cuoca" to AtaProfile.COOK,
        "infermier" to AtaProfile.NURSE,
        "guardarob" to AtaProfile.WARDROBE_KEEPER,
        "agrari" to AtaProfile.FARM_OPERATOR,
        "aziende agr" to AtaProfile.FARM_OPERATOR,
        "operatore scol" to AtaProfile.SCHOOL_OPERATOR,
        "op. scol" to AtaProfile.SCHOOL_OPERATOR,
        "op scol" to AtaProfile.SCHOOL_OPERATOR,
        "collaboratore scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "coll.re scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "coll. scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "collab. scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "collaboratore" to AtaProfile.SCHOOL_COLLABORATOR,
    )
    private val Teaching = listOf(
        "docente",
        "insegnante",
        "professore",
        "prof.",
        "doc.",
        "scuola dell'infanzia",
        "scuola infanzia",
        "scuola primaria",
        "scuola secondaria",
        "scuola materna",
        "scuola elementare",
        "scuola media",
        "sostegno",
        "educatore",
        "personale educativo",
        "posto comune",
    )
    private val TeachingClassCode = Regex("\\b(?:AAAA|EEEE|ADAA|ADEE|ADMM|ADSS|A0\\d{2}|A-\\d{2}|B0\\d{2}|B-\\d{2}|K0\\d{2})\\b")
    private val CodePrefix = Regex("^(AA|AT|CS|OS|CO|IF|GU|CR)(?:$|\\s*[-/:])")
    private val CodeLabeled = Regex("\\b(?:PROFILO|ATA|QUALIFICA)\\s*:?\\s*(AA|AT|CS|OS|CO|IF|GU|CR)\\b")

    private val Codes = mapOf(
        "AA" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "AT" to AtaProfile.TECHNICAL_ASSISTANT,
        "CS" to AtaProfile.SCHOOL_COLLABORATOR,
        "OS" to AtaProfile.SCHOOL_OPERATOR,
        "CO" to AtaProfile.COOK,
        "IF" to AtaProfile.NURSE,
        "GU" to AtaProfile.WARDROBE_KEEPER,
        "CR" to AtaProfile.FARM_OPERATOR,
    )

    fun classifyText(raw: String): ClassifiedService? {
        val cleaned = raw.trim().replace(Whitespace, " ")
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()
        Roles.firstOrNull { it.first in lower }?.let { (_, role) ->
            return ClassifiedService(ServiceKind.PROFILE_SPECIFIC, role)
        }
        val upper = cleaned.uppercase()
        if (Teaching.any { it in lower } || TeachingClassCode.containsMatchIn(upper)) {
            return ClassifiedService(ServiceKind.OTHER_SCHOOL, null)
        }
        val code = CodePrefix.find(upper)?.groupValues?.get(1)
            ?: CodeLabeled.find(upper)?.groupValues?.get(1)
        return code?.let { Codes[it] }?.let { ClassifiedService(ServiceKind.PROFILE_SPECIFIC, it) }
    }

    /**
     * Classifica un contratto usando solo dati certi del contratto stesso o dei record
     * d'impiego/pagamento sovrapposti. Se il profilo non è determinabile restituisce `null`
     * così che l'utente possa assegnarlo manualmente (nessun fallback arbitrario).
     */
    fun classifyContractOrNull(
        start: LocalDate,
        end: LocalDate,
        schoolCode: String,
        contractKind: String,
        archive: NoipaArchive,
    ): ClassifiedService? = classifyText(contractKind)
        ?: fromEmployment(start, end, archive.records)
        ?: fromPaymentContracts(start, end, schoolCode, archive)

    fun classifyContract(
        start: LocalDate,
        end: LocalDate,
        schoolCode: String,
        contractKind: String,
        archive: NoipaArchive,
        profileQualification: String,
        fallback: AtaProfile,
    ): ClassifiedService {
        classifyContractOrNull(start, end, schoolCode, contractKind, archive)?.let { return it }
        classifyText(profileQualification)?.let { return it }
        latestEmployment(archive.records)?.let { return it }
        return ClassifiedService(ServiceKind.PROFILE_SPECIFIC, fallback)
    }

    fun defaultRole(archive: NoipaArchive, profileQualification: String, fallback: AtaProfile): AtaProfile =
        classifyText(profileQualification)?.role
            ?: latestEmployment(archive.records)?.role
            ?: fallback

    fun contractType(kindText: String, end: LocalDate): ContractType {
        val kind = kindText.lowercase()
        return when {
            "indeterminato" in kind -> ContractType.PERMANENT
            end.monthValue == 8 && end.dayOfMonth == 31 -> ContractType.FIXED_TERM_UNTIL_31_AUGUST
            end.monthValue == 6 && end.dayOfMonth == 30 -> ContractType.FIXED_TERM_UNTIL_30_JUNE
            else -> ContractType.SHORT_SUBSTITUTION
        }
    }

    private fun fromEmployment(start: LocalDate, end: LocalDate, records: List<NoipaRecord>): ClassifiedService? {
        data class Candidate(
            val classified: ClassifiedService,
            val exactStart: Boolean,
            val overlapDays: Long,
        )
        val candidates = records
            .filter { it.kind == NoipaRecordKind.EMPLOYMENT }
            .mapNotNull { record ->
                val classified = classifyRecord(record) ?: return@mapNotNull null
                val empStart = parseDate(field(record, NoipaFieldKey.START_DATE)) ?: return@mapNotNull null
                val empEnd = parseDate(field(record, NoipaFieldKey.END_DATE)) ?: LocalDate.MAX
                val from = maxOf(start, empStart)
                val to = minOf(end, empEnd)
                if (to.isBefore(from)) return@mapNotNull null
                val overlap = ChronoUnit.DAYS.between(from, to) + 1
                Candidate(classified, empStart == start, overlap)
            }
        return candidates
            .sortedWith(compareByDescending<Candidate> { it.exactStart }.thenByDescending { it.overlapDays })
            .firstOrNull()
            ?.classified
    }

    private fun latestEmployment(records: List<NoipaRecord>): ClassifiedService? =
        records
            .filter { it.kind == NoipaRecordKind.EMPLOYMENT }
            .sortedByDescending { parseDate(field(it, NoipaFieldKey.START_DATE)) ?: LocalDate.MIN }
            .firstNotNullOfOrNull(::classifyRecord)

    private fun classifyRecord(record: NoipaRecord): ClassifiedService? {
        val fields = listOf(
            field(record, NoipaFieldKey.QUALIFICATION),
            field(record, NoipaFieldKey.CONTRACT),
            field(record, NoipaFieldKey.SERVICE_TYPE),
        )
        return fields.firstNotNullOfOrNull(::classifyText)
    }

    private fun fromPaymentContracts(
        start: LocalDate,
        end: LocalDate,
        schoolCode: String,
        archive: NoipaArchive,
    ): ClassifiedService? {
        val startText = ItalianDate.format(start)
        val endText = ItalianDate.format(end)
        val rows = archive.payments.flatMap { it.contracts }
        val byDate = rows.filter { row ->
            val joined = row.joinToString(" ")
            joined.contains(startText) || joined.contains(endText)
        }
        val bySchool = if (schoolCode.isNotBlank()) {
            rows.filter { row -> row.joinToString(" ").contains(schoolCode, ignoreCase = true) }
        } else {
            emptyList()
        }
        return (byDate + bySchool).firstNotNullOfOrNull { row ->
            row.firstNotNullOfOrNull(::classifyText) ?: classifyText(row.joinToString(" "))
        }
    }

    private fun field(record: NoipaRecord, key: NoipaFieldKey): String =
        record.fields.firstOrNull { it.key == key }?.value.orEmpty()

    private fun parseDate(raw: String): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return try {
            LocalDate.parse(trimmed, ItalianDate)
        } catch (_: DateTimeParseException) {
            try {
                LocalDate.parse(trimmed, IsoDate)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}
