package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ExtraCuSource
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
    val outcomeCents: Long?, // + credit, - debt
    val extractedLinesCount: Int,
)

/**
 * 100% offline parser for Italian Certificazione Unica (CU INPS / other employers)
 * and Modello 730 PDF documents, reusing Koradest's pure-Kotlin PdfTextExtractor.
 */
object FiscalPdfParser {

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

        val isInps = "inps" in lower || "naspi" in lower || "istituto nazionale della previdenza sociale" in lower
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

    private fun parseItalianAmount(raw: String): Long? =
        raw.replace(".", "").replace(',', '.').toDoubleOrNull()?.let { (it * 100.0).roundToLong() }
}
