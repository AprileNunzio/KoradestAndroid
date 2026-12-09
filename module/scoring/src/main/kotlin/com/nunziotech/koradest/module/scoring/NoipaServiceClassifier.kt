package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.core.model.Payslip
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

data class ClassifiedService(
    val kind: ServiceKind,
    val role: AtaProfile?,
    val teachingClassCode: String = "",
)

object NoipaServiceClassifier {

    private const val EmploymentToleranceDays = 7L
    private val ItalianDate = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val IsoDate = DateTimeFormatter.ISO_LOCAL_DATE
    private val Whitespace = Regex("\\s+")
    private val Roles = listOf(
        "assistente amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "ass.te amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "ass. amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "ass amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "a.a." to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "direttore dei servizi" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "area dei funzionari" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "funzionario" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "elevata qualificazione" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "dsga" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "assistente tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "ass.te tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "ass. tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "ass tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "a.t." to AtaProfile.TECHNICAL_ASSISTANT,
        "cuoco" to AtaProfile.COOK,
        "cuoca" to AtaProfile.COOK,
        "infermier" to AtaProfile.NURSE,
        "guardarob" to AtaProfile.WARDROBE_KEEPER,
        "operatore dei servizi agrari" to AtaProfile.FARM_OPERATOR,
        "addetto aziende agr" to AtaProfile.FARM_OPERATOR,
        "add. az. agr" to AtaProfile.FARM_OPERATOR,
        "agrari" to AtaProfile.FARM_OPERATOR,
        "aziende agr" to AtaProfile.FARM_OPERATOR,
        "area degli operatori" to AtaProfile.SCHOOL_OPERATOR,
        "operatore scol" to AtaProfile.SCHOOL_OPERATOR,
        "op. scol" to AtaProfile.SCHOOL_OPERATOR,
        "op scol" to AtaProfile.SCHOOL_OPERATOR,
        "o.s." to AtaProfile.SCHOOL_OPERATOR,
        "area dei collaboratori" to AtaProfile.SCHOOL_COLLABORATOR,
        "collaboratore scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "coll.re scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "coll. scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "coll scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "collab. scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "collab scol" to AtaProfile.SCHOOL_COLLABORATOR,
        "c.s." to AtaProfile.SCHOOL_COLLABORATOR,
        "collaboratore" to AtaProfile.SCHOOL_COLLABORATOR,
    )
    private val Teaching = listOf(
        "docente",
        "personale docente",
        "insegnante",
        "professore",
        "prof.",
        "doc.",
        "ins.",
        "scuola dell'infanzia",
        "scuola infanzia",
        "scuola primaria",
        "scuola secondaria",
        "scuola sec",
        "scuola materna",
        "scuola elementare",
        "scuola media",
        "i grado",
        "ii grado",
        "sostegno",
        "educatore",
        "personale educativo",
        "posto comune",
        "classe di concorso",
        "cl. conc",
        "cattedra",
        "potenziamento",
        "religione cattolica",
        "educazione motoria",
    )
    private val TeachingClassCode = Regex(
        "\\b(?:AAAA|EEEE|ADAA|ADEE|ADMM|ADSS|A0\\d{2}|A-\\d{2}|B0\\d{2}|B-\\d{2}|K0\\d{2}|A[BCDEFGHILMNOPQRSTUVZ]\\d{2}|BB\\d{2}|E001|I001|M001|S00[12])\\b",
    )
    private val SidiAtaCode = Regex("\\b(KA01|K01|KA02|K02|KB01|KB02|KD01|K001|K002)\\b")
    private val CodePrefix = Regex("^(AA|AT|CS|OS|CO|IF|GU|CR|DSGA)(?:$|\\s*[-/:])")
    private val CodeLabeled = Regex("\\b(?:PROFILO|ATA|QUALIFICA|SIDI)\\s*:?\\s*(AA|AT|CS|OS|CO|IF|GU|CR|DSGA)\\b")
    private val TeachingChairHours = setOf("18", "18:00", "24", "24:00", "25", "25:00", "22", "22:00")
    private val PositiveFlags = setOf("S", "SI", "Y", "YES", "TRUE", "1")

    private val Codes = mapOf(
        "AA" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "AT" to AtaProfile.TECHNICAL_ASSISTANT,
        "CS" to AtaProfile.SCHOOL_COLLABORATOR,
        "OS" to AtaProfile.SCHOOL_OPERATOR,
        "CO" to AtaProfile.COOK,
        "IF" to AtaProfile.NURSE,
        "GU" to AtaProfile.WARDROBE_KEEPER,
        "CR" to AtaProfile.FARM_OPERATOR,
        "DSGA" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "KA01" to AtaProfile.SCHOOL_COLLABORATOR,
        "K01" to AtaProfile.SCHOOL_COLLABORATOR,
        "K001" to AtaProfile.SCHOOL_COLLABORATOR,
        "KA02" to AtaProfile.SCHOOL_OPERATOR,
        "K02" to AtaProfile.SCHOOL_OPERATOR,
        "K002" to AtaProfile.SCHOOL_OPERATOR,
        "KB01" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "KB02" to AtaProfile.TECHNICAL_ASSISTANT,
        "KD01" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
    )

    fun classifyText(raw: String): ClassifiedService? {
        val cleaned = raw.trim().replace(Whitespace, " ")
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()
        Roles.firstOrNull { it.first in lower }?.let { (_, role) ->
            return ClassifiedService(ServiceKind.PROFILE_SPECIFIC, role)
        }
        val upper = cleaned.uppercase()
        SidiAtaCode.find(upper)?.groupValues?.get(1)?.let { sidi ->
            Codes[sidi]?.let { return ClassifiedService(ServiceKind.PROFILE_SPECIFIC, it) }
        }
        val classMatch = TeachingClassCode.find(upper)?.value.orEmpty()
        if (classMatch.isNotEmpty() || Teaching.any { it in lower }) {
            return ClassifiedService(ServiceKind.OTHER_SCHOOL, null, teachingClassCode = classMatch)
        }
        val code = CodePrefix.find(upper)?.groupValues?.get(1)
            ?: CodeLabeled.find(upper)?.groupValues?.get(1)
        return code?.let { Codes[it] }?.let { ClassifiedService(ServiceKind.PROFILE_SPECIFIC, it) }
    }

    fun classifyContractOrNull(
        start: LocalDate,
        end: LocalDate,
        schoolCode: String,
        contractKind: String,
        archive: NoipaArchive,
        rawCells: List<String> = emptyList(),
        profileQualification: String = "",
        payslips: List<Payslip> = emptyList(),
        detailId: String = "",
    ): ClassifiedService? = fromContractDetail(detailId, start, end, rawCells, archive.contractDetails)
        ?: classifyText(contractKind)
        ?: fromRawCells(rawCells)
        ?: fromEmployment(start, end, archive.records)
        ?: fromPaymentContracts(start, end, schoolCode, archive)
        ?: fromInstallmentDetails(start, end, archive.installmentDetails)
        ?: fromPayslips(start, end, payslips)
        ?: fromConsistentProfile(profileQualification, archive.records)

    fun classifyContract(
        start: LocalDate,
        end: LocalDate,
        schoolCode: String,
        contractKind: String,
        archive: NoipaArchive,
        profileQualification: String,
        fallback: AtaProfile,
        rawCells: List<String> = emptyList(),
        payslips: List<Payslip> = emptyList(),
        detailId: String = "",
    ): ClassifiedService {
        classifyContractOrNull(
            start = start,
            end = end,
            schoolCode = schoolCode,
            contractKind = contractKind,
            archive = archive,
            rawCells = rawCells,
            profileQualification = profileQualification,
            payslips = payslips,
            detailId = detailId,
        )?.let { return it }
        classifyText(profileQualification)?.let { return it }
        latestEmployment(archive.records)?.let { return it }
        return ClassifiedService(ServiceKind.PROFILE_SPECIFIC, fallback)
    }

    private fun fromContractDetail(
        detailId: String,
        start: LocalDate,
        end: LocalDate,
        rawCells: List<String>,
        details: List<ContractDetail>,
    ): ClassifiedService? {
        if (details.isEmpty()) return null
        val matched = details.firstOrNull { detailId.isNotBlank() && it.contractId == detailId }
            ?: details.firstOrNull { it.contractCode.isNotBlank() && rawCells.any { c -> c.equals(it.contractCode, ignoreCase = true) } }
            ?: details.firstOrNull { it.startDate == start && it.endDate == end }
            ?: return null
        classifyText(matched.sidiServiceCode)?.let { return it }
        classifyText(matched.contractType)?.let { return it }
        if (matched.supportFlag.trim().uppercase() in PositiveFlags) {
            return ClassifiedService(ServiceKind.OTHER_SCHOOL, null)
        }
        val chair = matched.ordinaryChairHours.trim()
        if (chair in TeachingChairHours) {
            return ClassifiedService(ServiceKind.OTHER_SCHOOL, null)
        }
        return null
    }

    private fun fromInstallmentDetails(
        start: LocalDate,
        end: LocalDate,
        details: List<InstallmentDetail>,
    ): ClassifiedService? {
        if (details.isEmpty()) return null
        val startYm = YearMonth.from(start)
        val endYm = YearMonth.from(end)
        val overlapping = details.filter { detail ->
            val ym = parseInstallmentMonth(detail.periodKey)
            (detail.periodStart != null && detail.periodEnd != null &&
                !detail.periodEnd!!.isBefore(start) && !detail.periodStart!!.isAfter(end)) ||
                (ym != null && !ym.isBefore(startYm) && !ym.isAfter(endYm))
        }
        for (detail in overlapping) {
            for (line in detail.earnings) {
                classifyText(line.description)?.let { return it }
                val lower = line.description.lowercase()
                if ("retribuzione prof" in lower || "r.p.d." in lower || Regex("\\brpd\\b").containsMatchIn(lower)) {
                    return ClassifiedService(ServiceKind.OTHER_SCHOOL, null)
                }
            }
        }
        return null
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

    private fun fromRawCells(rawCells: List<String>): ClassifiedService? {
        if (rawCells.isEmpty()) return null
        return rawCells.firstNotNullOfOrNull(::classifyText)
            ?: classifyText(rawCells.joinToString(" "))
    }

    private fun fromEmployment(start: LocalDate, end: LocalDate, records: List<NoipaRecord>): ClassifiedService? {
        data class Candidate(
            val classified: ClassifiedService,
            val exactStart: Boolean,
            val overlapDays: Long,
        )
        val employmentRecords = records.filter { it.kind == NoipaRecordKind.EMPLOYMENT }
        val candidates = employmentRecords.mapNotNull { record ->
            val classified = classifyRecord(record) ?: return@mapNotNull null
            val empStart = parseDate(field(record, NoipaFieldKey.START_DATE)) ?: return@mapNotNull null
            val empEnd = parseDate(field(record, NoipaFieldKey.END_DATE)) ?: LocalDate.MAX
            val tolStart = if (empStart == LocalDate.MIN) empStart else empStart.minusDays(EmploymentToleranceDays)
            val tolEnd = if (empEnd == LocalDate.MAX) empEnd else empEnd.plusDays(EmploymentToleranceDays)
            val from = maxOf(start, tolStart)
            val to = minOf(end, tolEnd)
            if (to.isBefore(from)) return@mapNotNull null
            val overlap = ChronoUnit.DAYS.between(from, to) + 1
            Candidate(classified, empStart == start, overlap)
        }
        candidates
            .sortedWith(compareByDescending<Candidate> { it.exactStart }.thenByDescending { it.overlapDays })
            .firstOrNull()
            ?.classified
            ?.let { return it }

        val undated = employmentRecords
            .filter { parseDate(field(it, NoipaFieldKey.START_DATE)) == null }
            .mapNotNull(::classifyRecord)
            .distinctBy { it.kind to it.role }
        return undated.singleOrNull()
    }

    private fun fromPayslips(start: LocalDate, end: LocalDate, payslips: List<Payslip>): ClassifiedService? {
        if (payslips.isEmpty()) return null
        val startYm = YearMonth.from(start)
        val endYm = YearMonth.from(end)
        val overlapping = payslips.filter { p ->
            !p.referenceMonth.isBefore(startYm) && !p.referenceMonth.isAfter(endYm)
        }
        for (payslip in overlapping) {
            val hasRpd = payslip.earnings.any { line ->
                val d = line.description.lowercase()
                "retribuzione prof" in d || "r.p.d." in d || Regex("\\brpd\\b").containsMatchIn(d)
            }
            if (hasRpd) return ClassifiedService(ServiceKind.OTHER_SCHOOL, null)
            classifyText(payslip.issueType)?.let { return it }
        }
        return null
    }

    private fun fromConsistentProfile(
        profileQualification: String,
        records: List<NoipaRecord>,
    ): ClassifiedService? {
        val fromProfile = classifyText(profileQualification) ?: return null
        val distinctEmployment = records
            .filter { it.kind == NoipaRecordKind.EMPLOYMENT }
            .mapNotNull(::classifyRecord)
            .distinctBy { it.kind to it.role }
        val hasConflict = distinctEmployment.any { it.kind != fromProfile.kind || it.role != fromProfile.role }
        return if (hasConflict) null else fromProfile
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
        val startYm = YearMonth.from(start)
        val endYm = YearMonth.from(end)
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
        val byMonth = archive.payments
            .filter { detail ->
                val ym = detail.payableOn?.let(YearMonth::from)
                    ?: parseInstallmentMonth(detail.reference.installment)
                ym != null && !ym.isBefore(startYm) && !ym.isAfter(endYm)
            }
            .flatMap { it.contracts }
        return (byDate + bySchool + byMonth).firstNotNullOfOrNull { row ->
            row.firstNotNullOfOrNull(::classifyText) ?: classifyText(row.joinToString(" "))
        }
    }

    private fun parseInstallmentMonth(installment: String): YearMonth? {
        val digits = installment.filter(Char::isDigit)
        if (digits.length < 6) return null
        val year = digits.substring(0, 4).toIntOrNull() ?: return null
        val month = digits.substring(4, 6).toIntOrNull()?.takeIf { it in 1..12 } ?: return null
        return YearMonth.of(year, month)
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
