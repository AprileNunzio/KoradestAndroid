package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.payslip.PayslipReader
import com.nunziotech.koradest.core.payslip.PdfTextLayout
import com.nunziotech.koradest.core.payslip.Reliability
import java.time.YearMonth
import kotlin.math.abs

enum class PayslipPdfCategory {
    BASE_PAY,
    ALLOWANCE,
    ARREARS,
    SOCIAL_SECURITY,
    IRPEF,
    REGIONAL_TAX,
    MUNICIPAL_TAX,
    TAX_CREDIT,
    LOAN_OR_UNION,
    NET,
}

data class PayslipPdfItem(
    val category: PayslipPdfCategory,
    val label: String,
    val amountCents: Long,
    val isDeduction: Boolean,
)

data class PayslipPdfAnalysis(
    val items: List<PayslipPdfItem>,
    val messages: List<String> = emptyList(),
)

data class PayslipLineDelta(
    val description: String,
    val currentCents: Long,
    val previousCents: Long,
    val deltaCents: Long,
    val isDeduction: Boolean,
)

data class PayslipComparison(
    val previousMonth: YearMonth,
    val netDeltaCents: Long,
    val grossDeltaCents: Long,
    val deductionsDeltaCents: Long,
    val topChanges: List<PayslipLineDelta>,
    val previousNetCents: Long = 0L,
)

object PayslipAnalyzer {

    private val AmountRegex = Regex("(?<![\\d,])(\\d{1,3}(?:\\.\\d{3})*,\\d{2})(?![\\d,])")
    private val MessageHeaders = listOf("messaggi", "comunicazioni", "avvisi", "annotazioni", "note informative")
    private val MessageKeywords = listOf("conguaglio", "trattenuta", "recupero", "debito", "storno", "sospensione", "riduzione", "avviso")
    private val Rules = listOf(
        Triple(PayslipPdfCategory.BASE_PAY, false, listOf("stipendio tabellare", "stipendio base", "assegni fissi")),
        Triple(PayslipPdfCategory.ALLOWANCE, false, listOf("indennita", "indennità", "r.p.d.", "c.i.a.", "retribuzione prof", "compenso indiv", "vacanza contrattuale")),
        Triple(PayslipPdfCategory.ARREARS, false, listOf("arretrat", "conguaglio", "tredicesima", "compensi accessori")),
        Triple(PayslipPdfCategory.SOCIAL_SECURITY, true, listOf("inps", "ex inpdap", "ritenute previdenziali", "fondo credito", "opera previdenza", "contributo previdenziale")),
        Triple(PayslipPdfCategory.IRPEF, true, listOf("irpef", "ritenute fiscali", "imposta lorda", "ritenuta irpef")),
        Triple(PayslipPdfCategory.REGIONAL_TAX, true, listOf("addizionale regionale", "add. regionale")),
        Triple(PayslipPdfCategory.MUNICIPAL_TAX, true, listOf("addizionale comunale", "add. comunale")),
        Triple(PayslipPdfCategory.TAX_CREDIT, false, listOf("detrazione", "detrazioni", "trattamento integrativo")),
        Triple(PayslipPdfCategory.LOAN_OR_UNION, true, listOf("cessione del quinto", "piccolo prestito", "delegazione", "quota sindacale", "sindacat", "fondo espero")),
        Triple(PayslipPdfCategory.NET, false, listOf("netto a pagare", "importo netto", "totale netto")),
    )

    fun analyzePdf(pdfBytes: ByteArray): PayslipPdfAnalysis {
        val rows = PdfTextLayout.rows(pdfBytes)
        val parsed = PayslipReader.fromRows(rows)
        if (parsed != null && parsed.reliability != Reliability.LOW) {
            val messages = analyzeText(rows.joinToString("\n") { it.text }).messages
            return StructuredPayslipAnalysis.fromParsed(parsed, messages)
        }
        return analyzeText(PdfTextExtractor.extract(pdfBytes))
    }

    fun analyzeText(text: String): PayslipPdfAnalysis {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val found = mutableListOf<PayslipPdfItem>()
        val seen = mutableSetOf<PayslipPdfCategory>()
        lines.forEach { line ->
            val lower = line.lowercase()
            for ((category, deduction, keywords) in Rules) {
                if (category in seen) continue
                if (keywords.any { it in lower }) {
                    val amount = AmountRegex.findAll(line).lastOrNull()?.groupValues?.get(1)?.let(::parseCents)
                    if (amount != null && amount > 0L) {
                        found.add(PayslipPdfItem(category, line.replace(AmountRegex, "").trim(' ', ':', '-', '€'), amount, deduction))
                        seen.add(category)
                    }
                }
            }
        }
        return PayslipPdfAnalysis(found, extractMessages(lines))
    }

    private fun extractMessages(lines: List<String>): List<String> {
        val messages = linkedSetOf<String>()
        var inSection = false
        var sectionCount = 0
        lines.forEach { line ->
            val lower = line.lowercase()
            if (MessageHeaders.any { lower == it || lower.startsWith("$it:") || lower.startsWith("$it ") }) {
                inSection = true
                sectionCount = 0
                val afterColon = line.substringAfter(':', "").trim()
                if (afterColon.length >= 12) messages.add(afterColon)
                return@forEach
            }
            if (inSection) {
                if (sectionCount >= 6 || lower.startsWith("pagina ") || lower.startsWith("totale ")) {
                    inSection = false
                } else if (line.length >= 12 && !AmountRegex.matches(line)) {
                    messages.add(line)
                    sectionCount++
                }
            } else if (line.length >= 28 && !AmountRegex.containsMatchIn(line) && MessageKeywords.any { it in lower }) {
                messages.add(line)
            }
        }
        return messages.take(6)
    }

    fun previousOf(current: Payslip, all: List<Payslip>): Payslip? =
        all.filter { it.id != current.id && it.referenceMonth.isBefore(current.referenceMonth) }
            .maxWithOrNull(compareBy({ it.referenceMonth }, { it.producedOn }))

    fun sameMonthLastYearOf(current: Payslip, all: List<Payslip>): Payslip? {
        val target = current.referenceMonth.minusYears(1)
        val candidates = all.filter { it.id != current.id && it.referenceMonth == target }
        if (candidates.isEmpty()) return null
        val sameIssue = candidates.filter { it.issueType.equals(current.issueType, ignoreCase = true) }
        return (sameIssue.ifEmpty { candidates })
            .maxWithOrNull(compareBy({ it.producedOn }, { it.netCents }))
    }

    fun compare(current: Payslip, previous: Payslip): PayslipComparison {
        val earningDeltas = compareGroup(current.earnings, previous.earnings, isDeduction = false)
        val deductionDeltas = compareGroup(current.deductions, previous.deductions, isDeduction = true)
        val top = (earningDeltas + deductionDeltas)
            .filter { it.deltaCents != 0L }
            .sortedByDescending { abs(it.deltaCents) }
            .take(6)
        return PayslipComparison(
            previousMonth = previous.referenceMonth,
            netDeltaCents = current.netCents - previous.netCents,
            grossDeltaCents = current.grossCents - previous.grossCents,
            deductionsDeltaCents = current.deductionsCents - previous.deductionsCents,
            topChanges = top,
            previousNetCents = previous.netCents,
        )
    }

    private fun compareGroup(
        current: List<com.nunziotech.koradest.core.model.PayslipLine>,
        previous: List<com.nunziotech.koradest.core.model.PayslipLine>,
        isDeduction: Boolean,
    ): List<PayslipLineDelta> {
        val curMap = current.groupBy { it.description.trim().lowercase() }
            .mapValues { (_, list) -> list.first().description to list.sumOf { it.amountCents } }
        val prevMap = previous.groupBy { it.description.trim().lowercase() }
            .mapValues { (_, list) -> list.first().description to list.sumOf { it.amountCents } }
        val keys = curMap.keys + prevMap.keys
        return keys.map { key ->
            val curEntry = curMap[key]
            val prevEntry = prevMap[key]
            val label = curEntry?.first ?: prevEntry?.first.orEmpty()
            val cur = curEntry?.second ?: 0L
            val prev = prevEntry?.second ?: 0L
            PayslipLineDelta(label, cur, prev, cur - prev, isDeduction)
        }
    }

    private fun parseCents(raw: String): Long? {
        val cleaned = raw.replace(".", "")
        val parts = cleaned.split(',')
        if (parts.size != 2) return null
        val euros = parts[0].toLongOrNull() ?: return null
        val cents = parts[1].toLongOrNull() ?: return null
        return euros * 100L + cents
    }
}
