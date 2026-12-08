package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.ContractType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

data class PolisServiceDraft(
    val kind: ServiceKind,
    val role: AtaProfile?,
    val sector: SchoolSector,
    val start: LocalDate,
    val end: LocalDate,
    val schoolCode: String,
    val schoolName: String,
    val contract: ContractType,
    val notes: String,
)

data class PolisTitleDraft(
    val kind: TitleKind,
    val name: String,
    val date: LocalDate,
)

data class PolisImportResult(
    val services: List<PolisServiceDraft>,
    val titles: List<PolisTitleDraft>,
) {
    val isEmpty: Boolean get() = services.isEmpty() && titles.isEmpty()
}

object PolisPdfParser {

    private val ItalianDate = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val DateRegex = Regex("\\b(\\d{2}/\\d{2}/\\d{4})\\b")
    private val SchoolCodeRegex = Regex("\\b([A-Z]{2}(?:IC|IS|EE|MM|AA|PS|PC|PM|TD|TF|TH|TL|RH|RI|SL|SD|TE|TA|VC|VE)[0-9A-Z]{6})\\b")
    private val AdminMarkers = listOf("altra amministrazione", "ente locale", "comune di", "provincia di", "regione ", "ministero dell")
    private val NonStateMarkers = listOf("paritaria", "paritario", "non statale", "legalmente riconosciuta")
    private val TitlePatterns = listOf(
        TitleKind.DIGITAL_LITERACY to listOf("alfabetizzazione digitale", "ciad"),
        TitleKind.DIGITAL_CERTIFICATION to listOf("eipass", "ecdl", "icdl", "pekit", "certificazione informatica"),
        TitleKind.TYPING to listOf("dattilografia"),
        TitleKind.SHORT_DEGREE to listOf("laurea triennale", "laurea di primo livello"),
        TitleKind.DEGREE to listOf("laurea magistrale", "laurea specialistica", "laurea vecchio ordinamento"),
        TitleKind.LANGUAGE to listOf("certificazione linguistica", "cambridge", "ielts", "trinity"),
    )

    fun parse(text: String, fallbackRole: AtaProfile, defaultDate: LocalDate = LocalDate.now()): PolisImportResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return PolisImportResult(emptyList(), emptyList())
        val services = parseServices(lines, fallbackRole)
        val titles = parseTitles(lines, defaultDate)
        return PolisImportResult(services, titles)
    }

    private fun parseServices(lines: List<String>, fallbackRole: AtaProfile): List<PolisServiceDraft> {
        val found = mutableListOf<PolisServiceDraft>()
        val seen = mutableSetOf<Triple<LocalDate, LocalDate, String>>()
        var sectionProfile: ClassifiedService? = null
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val lineProfile = NoipaServiceClassifier.classifyText(line)
            if (lineProfile != null && DateRegex.findAll(line).count() < 2) {
                sectionProfile = lineProfile
            }
            val lineDates = DateRegex.findAll(line).mapNotNull { parseDate(it.groupValues[1]) }.toList()
            val candidateDates = if (lineDates.size >= 2) {
                lineDates
            } else if (lineDates.size == 1 && i + 1 < lines.size) {
                val nextDates = DateRegex.findAll(lines[i + 1]).mapNotNull { parseDate(it.groupValues[1]) }.toList()
                if (nextDates.size == 1) lineDates + nextDates else emptyList()
            } else {
                emptyList()
            }
            if (candidateDates.size >= 2) {
                val start = candidateDates[0]
                val end = candidateDates[1]
                if (!end.isBefore(start) && start.year in 1975..2100 && end.year in 1975..2100) {
                    val ownBlock = if (lineDates.size == 1 && i + 1 < lines.size) "$line ${lines[i + 1]}" else line
                    val nextLine = lines.getOrNull(i + 1).orEmpty()
                    val nextIsContinuation = nextLine.isNotEmpty() &&
                        DateRegex.findAll(nextLine).none() &&
                        NoipaServiceClassifier.classifyText(nextLine) == null
                    val serviceText = if (nextIsContinuation) "$ownBlock $nextLine" else ownBlock
                    val schoolCode = SchoolCodeRegex.find(serviceText)?.groupValues?.get(1).orEmpty()
                    val key = Triple(start, end, schoolCode)
                    if (seen.add(key)) {
                        val lower = serviceText.lowercase()
                        val direct = NoipaServiceClassifier.classifyText(ownBlock)
                        val classified = when {
                            AdminMarkers.any { it in lower } -> ClassifiedService(ServiceKind.STATE_ADMINISTRATION, null)
                            direct != null -> direct
                            sectionProfile != null -> sectionProfile
                            else -> ClassifiedService(ServiceKind.PROFILE_SPECIFIC, fallbackRole)
                        }
                        val sector = if (NonStateMarkers.any { it in lower }) SchoolSector.NON_STATE else SchoolSector.STATE
                        found.add(
                            PolisServiceDraft(
                                kind = classified.kind,
                                role = classified.role,
                                sector = sector,
                                start = start,
                                end = end,
                                schoolCode = schoolCode,
                                schoolName = extractSchoolName(serviceText, schoolCode),
                                contract = NoipaServiceClassifier.contractType(serviceText, end),
                                notes = "Istanze Online",
                            ),
                        )
                    }
                    if (lineDates.size == 1) i++
                }
            }
            i++
        }
        return found.sortedByDescending { it.start }
    }

    private fun parseTitles(lines: List<String>, defaultDate: LocalDate): List<PolisTitleDraft> {
        val found = mutableListOf<PolisTitleDraft>()
        val seenKinds = mutableSetOf<TitleKind>()
        lines.forEach { line ->
            val lower = line.lowercase()
            for ((kind, keywords) in TitlePatterns) {
                if (kind in seenKinds) continue
                if (keywords.any { it in lower }) {
                    val date = DateRegex.find(line)?.groupValues?.get(1)?.let(::parseDate) ?: defaultDate
                    found.add(PolisTitleDraft(kind, line.take(120), date))
                    seenKinds.add(kind)
                }
            }
        }
        return found
    }

    private fun extractSchoolName(line: String, schoolCode: String): String {
        if (schoolCode.isEmpty()) return ""
        val after = line.substringAfter(schoolCode, "").trim(' ', '-', ':', '·', ',')
        return after.replace(DateRegex, "").trim(' ', '-', ':', '·', ',').take(120)
    }

    private fun parseDate(raw: String): LocalDate? = try {
        LocalDate.parse(raw, ItalianDate)
    } catch (_: DateTimeParseException) {
        null
    }
}
