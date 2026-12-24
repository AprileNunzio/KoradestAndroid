package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContributionFund
import com.nunziotech.koradest.core.model.ContributionPeriod
import com.nunziotech.koradest.core.model.ExtraCuSource
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class ParsedExtraCuResult(
    val taxYear: Int?,
    val issuerName: String,
    val sourceType: ExtraCuSource,
    val employmentIncomeCents: Long?,
    val irpefWithheldCents: Long?,
    val integrativeTreatmentCents: Long?,
    val extractedLinesCount: Int,
)

data class Parsed730Result(
    val taxYear: Int?,
    val totalIncomeCents: Long?,
    val totalDeductionsCents: Long?,
    val outcomeCents: Long?,
    val extractedLinesCount: Int,
)

data class ParsedInpsExtractResult(
    val periods: List<ContributionPeriod>,
    val extractedLinesCount: Int,
)

object FiscalPdfParser {

    private const val HeaderLines = 15
    private val AmountRegex = Regex("(?<![\\d,])(\\d{1,3}(?:\\.\\d{3})*,\\d{2})(?![\\d,])")
    private val CuYearRegex = Regex("certificazione\\s+unica\\s+(20[2-3]\\d)", RegexOption.IGNORE_CASE)
    private val PeriodYearRegex = Regex("(?:anno\\s+d['’]imposta|periodo\\s+d['’]imposta|redditi)\\s*[:\\-]?\\s*(20[1-3]\\d)", RegexOption.IGNORE_CASE)
    private val Model730YearRegex = Regex("730\\s*/\\s*(20[2-3]\\d)", RegexOption.IGNORE_CASE)

    fun parseExtraCu(pdfBytes: ByteArray): ParsedExtraCuResult =
        parseExtraCuText(PdfTextExtractor.extract(pdfBytes))

    fun parseExtraCuText(rawText: String): ParsedExtraCuResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val joined = lines.joinToString("\n")
        val lower = joined.lowercase()

        val header = lines.take(HeaderLines).joinToString(" ").lowercase()
        val isInps = "naspi" in lower || "inps" in header || "istituto nazionale della previdenza sociale" in header
        val sourceType = when {
            isInps -> ExtraCuSource.INPS_NASPI
            "pensione" in lower -> ExtraCuSource.PENSION
            "lavoro autonomo" in lower -> ExtraCuSource.SELF_EMPLOYMENT
            else -> ExtraCuSource.OTHER_EMPLOYMENT
        }
        val issuer = when {
            "naspi" in lower -> "INPS - NASpI"
            isInps -> "INPS"
            else -> "Altro datore di lavoro"
        }

        val taxYear = PeriodYearRegex.find(joined)?.groupValues?.get(1)?.toIntOrNull()
            ?: CuYearRegex.find(joined)?.groupValues?.get(1)?.toIntOrNull()?.minus(1)

        val income = findAmountNear(
            lines,
            listOf("redditi di lavoro dipendente", "lavoro dipendente e assimilati", "redditi di pensione", "reddito complessivo"),
        )
        val irpef = findAmountNear(
            lines,
            listOf("ritenute irpef", "ritenute a titolo di irpef", "irpef trattenuta"),
        )
        val integrative = findAmountNear(
            lines,
            listOf("trattamento integrativo erogato", "trattamento integrativo"),
        )

        return ParsedExtraCuResult(
            taxYear = taxYear,
            issuerName = issuer,
            sourceType = sourceType,
            employmentIncomeCents = income,
            irpefWithheldCents = irpef,
            integrativeTreatmentCents = integrative,
            extractedLinesCount = lines.size,
        )
    }

    fun parse730(pdfBytes: ByteArray): Parsed730Result =
        parse730Text(PdfTextExtractor.extract(pdfBytes))

    fun parse730Text(rawText: String): Parsed730Result {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val joined = lines.joinToString("\n")

        val taxYear = PeriodYearRegex.find(joined)?.groupValues?.get(1)?.toIntOrNull()
            ?: Model730YearRegex.find(joined)?.groupValues?.get(1)?.toIntOrNull()?.minus(1)

        val totalIncome = findAmountNear(
            lines,
            listOf("reddito complessivo", "rigo 11"),
        )
        val totalDeductions = findAmountNear(
            lines,
            listOf("totale detrazioni", "detrazione per oneri", "totale oneri detraibili"),
        )
        val creditAmount = findAmountNear(
            lines,
            listOf("importo che sarà rimborsato", "importo a credito", "rimborso irpef", "credito da rimborsare"),
        )
        val debtAmount = findAmountNear(
            lines,
            listOf("importo che sarà trattenuto", "importo a debito", "debito irpef", "saldo a debito"),
        )

        val outcome = when {
            creditAmount != null && creditAmount > 0L -> creditAmount
            debtAmount != null && debtAmount > 0L -> -debtAmount
            else -> null
        }

        return Parsed730Result(
            taxYear = taxYear,
            totalIncomeCents = totalIncome,
            totalDeductionsCents = totalDeductions,
            outcomeCents = outcome,
            extractedLinesCount = lines.size,
        )
    }

    private fun findAmountNear(lines: List<String>, keywords: List<String>): Long? {
        for (i in lines.indices) {
            val lower = lines[i].lowercase()
            if (keywords.any { it in lower }) {
                val sameLine = AmountRegex.findAll(lines[i]).lastOrNull()?.groupValues?.get(1)?.let(::parseItalianAmount)
                if (sameLine != null) return sameLine
                val nextLine = lines.getOrNull(i + 1)?.let { next ->
                    AmountRegex.findAll(next).firstOrNull()?.groupValues?.get(1)?.let(::parseItalianAmount)
                }
                if (nextLine != null) return nextLine
            }
        }
        return null
    }

    private val ItalianDateRegex = Regex("(\\d{2}/\\d{2}/(?:19|20)\\d{2})")
    private val ItalianDateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun parseInpsExtract(pdfBytes: ByteArray): ParsedInpsExtractResult =
        parseInpsExtractText(PdfTextExtractor.extract(pdfBytes))

    fun parseInpsExtractText(rawText: String): ParsedInpsExtractResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val periods = mutableListOf<ContributionPeriod>()
        var currentSectionFund = ContributionFund.PRIVATO_FPLD

        for (line in lines) {
            val lower = line.lowercase()
            when {
                "dipendenti pubblici" in lower || "ctps" in lower || "inpdap" in lower || "cpdel" in lower ->
                    currentSectionFund = ContributionFund.PUBBLICO_INPDAP
                "gestione separata" in lower || "parasubordinat" in lower ->
                    currentSectionFund = ContributionFund.GESTIONE_SEPARATA
                "cassa forense" in lower || "inarcassa" in lower || "cassa professionale" in lower ->
                    currentSectionFund = ContributionFund.CASSA_PROFESSIONALE
                "fpld" in lower || "lavoro dipendente" in lower && "pubblic" !in lower ->
                    currentSectionFund = ContributionFund.PRIVATO_FPLD
            }

            val dates = ItalianDateRegex.findAll(line).mapNotNull { m ->
                runCatching { LocalDate.parse(m.groupValues[1], ItalianDateFmt) }.getOrNull()
            }.toList()
            if (dates.size < 2) continue

            val start = dates[0]
            val end = dates[1]
            if (end.isBefore(start) || start.year < 1970 || end.year > 2050) continue

            val lineFund = when {
                "naspi" in lower || "disoccupazione" in lower || "figurativ" in lower || "maternit" in lower ->
                    ContributionFund.FIGURATIVI_NASPI
                "riscatto" in lower && "laurea" in lower ->
                    ContributionFund.RISCATTO_LAUREA
                "gestione separata" in lower || "co.co.co" in lower ->
                    ContributionFund.GESTIONE_SEPARATA
                "inpdap" in lower || "ctps" in lower || "stato" in lower || "ministero" in lower ->
                    ContributionFund.PUBBLICO_INPDAP
                else -> currentSectionFund
            }

            val days = (ChronoUnit.DAYS.between(start, end) + 1L).coerceAtLeast(1L)
            val fallbackWeeks = (days / 7.0).roundToInt().coerceIn(1, 52)
            val explicitWeeks = Regex("\\b([1-5]?\\d)\\s*(?:sett|settiman)", RegexOption.IGNORE_CASE)
                .find(line)?.groupValues?.get(1)?.toIntOrNull()
                ?.coerceIn(1, 52)
            val weeks = explicitWeeks ?: fallbackWeeks

            val amount = AmountRegex.findAll(line).lastOrNull()?.groupValues?.get(1)?.let(::parseItalianAmount)
            val yearsFraction = (days / 365.0).coerceAtLeast(0.05)
            val annualizedGross = if (amount != null && amount > 0L) {
                if (yearsFraction < 0.9) (amount / yearsFraction).roundToLong() else amount
            } else {
                0L
            }

            val label = when (lineFund) {
                ContributionFund.FIGURATIVI_NASPI -> "INPS NASpI / Figurativi (${start.year})"
                ContributionFund.PUBBLICO_INPDAP -> "INPS Dipendenti Pubblici (${start.year})"
                ContributionFund.GESTIONE_SEPARATA -> "INPS Gestione Separata (${start.year})"
                ContributionFund.CASSA_PROFESSIONALE -> "Cassa Professionale (${start.year})"
                ContributionFund.RISCATTO_LAUREA -> "Riscatto Laurea (${start.year})"
                ContributionFund.PRIVATO_FPLD -> "INPS Privato FPLD (${start.year})"
            }

            periods += ContributionPeriod(
                id = UUID.randomUUID().toString(),
                startDate = start,
                endDate = end,
                fund = lineFund,
                weeks = weeks,
                annualGrossCents = annualizedGross,
                label = label,
                importedFromInpsPdf = true,
            )
        }

        val deduped = periods.distinctBy { Triple(it.startDate, it.endDate, it.fund) }
        return ParsedInpsExtractResult(
            periods = deduped,
            extractedLinesCount = lines.size,
        )
    }

    private fun parseItalianAmount(raw: String): Long? =
        raw.replace(".", "").replace(',', '.').toDoubleOrNull()?.let { (it * 100.0).roundToLong() }
}
