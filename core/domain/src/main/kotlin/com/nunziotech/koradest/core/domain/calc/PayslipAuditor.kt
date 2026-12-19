package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.Payslip
import java.time.YearMonth
import kotlin.math.abs

enum class AuditSeverity { INFO, WARNING, ACTION_REQUIRED }

enum class PayslipAuditCode {
    BRUNETTA_EXEMPT_CHECK,
    MISSING_RPD_OR_CIA,
    NET_DROP_ANOMALY,
    TAX_ADJUSTMENT_DETECTED,
    LOAN_OR_ESPERO_DETECTED,
}

data class PayslipAuditFinding(
    val code: PayslipAuditCode,
    val severity: AuditSeverity,
    val deltaCents: Long? = null,
    val detail: String = "",
)

data class DetectedLoanDeduction(
    val description: String,
    val amountCents: Long,
    val isFondoEspero: Boolean,
)

object PayslipAuditor {

    internal val ExemptSickKeywords = listOf(
        "ricovero",
        "ospedale",
        "day hospital",
        "day-hospital",
        "salvavita",
        "infortunio",
        "causa di servizio",
        "convalescenza",
    )
    private val BrunettaKeywords = listOf("brunetta", "trattenuta malattia", "dec. malattia", "riduzione malattia", "art. 71")
    private val RpdCiaKeywords = listOf("r.p.d.", "rpd", "retribuzione prof", "c.i.a.", "cia", "compenso indiv")
    private val ConguaglioKeywords = listOf("conguaglio", "recupero irpef", "debito irpef", "storno")
    private val LoanKeywords = listOf("cessione del quinto", "piccolo prestito", "delegazione", "prestito inps", "finanziaria")
    private val EsperoKeywords = listOf("fondo espero", "espero", "previdenza complementare")

    fun audit(
        payslip: Payslip,
        previousPayslip: Payslip? = null,
        pdfAnalysis: PayslipPdfAnalysis? = null,
        absences: List<Absence> = emptyList(),
        currentService: CurrentService? = null,
    ): List<PayslipAuditFinding> {
        val findings = mutableListOf<PayslipAuditFinding>()
        val month = payslip.referenceMonth
        val allDeductions = payslip.deductions.map { it.description.lowercase() to it.amountCents }
        val allEarnings = payslip.earnings.map { it.description.lowercase() to it.amountCents }

        val brunettaLine = allDeductions.firstOrNull { (desc, _) -> BrunettaKeywords.any { it in desc } }
        val monthSick = absences.filter {
            it.category == AbsenceCategory.SICK_LEAVE &&
                !it.endDate.isBefore(month.atDay(1)) &&
                !it.startDate.isAfter(month.atEndOfMonth())
        }
        val hasExemptSick = monthSick.any { absence ->
            val note = "${absence.notes} ${absence.certificateProtocol}".lowercase()
            ExemptSickKeywords.any { it in note }
        }
        if (brunettaLine != null && hasExemptSick) {
            findings += PayslipAuditFinding(
                code = PayslipAuditCode.BRUNETTA_EXEMPT_CHECK,
                severity = AuditSeverity.ACTION_REQUIRED,
                deltaCents = brunettaLine.second,
                detail = brunettaLine.first,
            )
        }

        val isShortSub = currentService?.contract == ContractType.SHORT_SUBSTITUTION
        val hasRpdCia = allEarnings.any { (desc, amount) -> amount > 0L && RpdCiaKeywords.any { if (it.length <= 3) desc.containsWord(it) else it in desc } } ||
            pdfAnalysis?.items?.any { it.category == PayslipPdfCategory.ALLOWANCE && it.amountCents > 0L } == true
        if (isShortSub && !hasRpdCia && payslip.earnings.isNotEmpty()) {
            findings += PayslipAuditFinding(
                code = PayslipAuditCode.MISSING_RPD_OR_CIA,
                severity = AuditSeverity.WARNING,
            )
        }

        if (previousPayslip != null && previousPayslip.netCents > 0L && payslip.netCents > 0L && !inflatedByThirteenth(previousPayslip)) {
            val delta = payslip.netCents - previousPayslip.netCents
            val dropPercent = (-delta * 100L) / previousPayslip.netCents
            if (dropPercent >= 15L) {
                findings += PayslipAuditFinding(
                    code = PayslipAuditCode.NET_DROP_ANOMALY,
                    severity = AuditSeverity.WARNING,
                    deltaCents = delta,
                    detail = "${dropPercent}%",
                )
            }
        }

        val taxAdj = allDeductions.firstOrNull { (desc, amount) ->
            amount > 0L && ConguaglioKeywords.any { it in desc }
        }
        if (taxAdj != null) {
            findings += PayslipAuditFinding(
                code = PayslipAuditCode.TAX_ADJUSTMENT_DETECTED,
                severity = AuditSeverity.INFO,
                deltaCents = taxAdj.second,
                detail = taxAdj.first,
            )
        }

        val loans = extractLoanDeductions(payslip, pdfAnalysis)
        if (loans.isNotEmpty()) {
            findings += PayslipAuditFinding(
                code = PayslipAuditCode.LOAN_OR_ESPERO_DETECTED,
                severity = AuditSeverity.INFO,
                deltaCents = loans.sumOf { it.amountCents },
                detail = loans.joinToString(", ") { it.description },
            )
        }

        return findings
    }

    fun extractLoanDeductions(
        payslip: Payslip,
        pdfAnalysis: PayslipPdfAnalysis? = null,
    ): List<DetectedLoanDeduction> {
        val fromLines = payslip.deductions.mapNotNull { line ->
            val lower = line.description.lowercase()
            val isEspero = EsperoKeywords.any { it in lower }
            val isLoan = LoanKeywords.any { it in lower }
            if ((isEspero || isLoan) && line.amountCents > 0L) {
                DetectedLoanDeduction(
                    description = line.description,
                    amountCents = line.amountCents,
                    isFondoEspero = isEspero,
                )
            } else {
                null
            }
        }
        if (fromLines.isNotEmpty()) return fromLines
        return pdfAnalysis?.items
            ?.filter { it.category == PayslipPdfCategory.LOAN_OR_UNION && it.amountCents > 0L }
            ?.mapNotNull { item ->
                val lower = item.label.lowercase()
                val isEspero = EsperoKeywords.any { it in lower }
                val isLoan = LoanKeywords.any { it in lower }
                if (isEspero || isLoan) {
                    DetectedLoanDeduction(item.label.ifBlank { "Trattenuta" }, item.amountCents, isEspero)
                } else {
                    null
                }
            }
            .orEmpty()
    }

    fun totalFondoEsperoCents(payslips: List<Payslip>, taxYear: Int): Long =
        payslips
            .filter { it.referenceMonth.year == taxYear }
            .sumOf { p ->
                extractLoanDeductions(p)
                    .filter { it.isFondoEspero }
                    .sumOf { it.amountCents }
            }

    fun isSameSchoolYear(a: YearMonth, b: YearMonth): Boolean {
        val syA = if (a.monthValue >= 9) a.year else a.year - 1
        val syB = if (b.monthValue >= 9) b.year else b.year - 1
        return abs(syA - syB) == 0
    }

    private fun inflatedByThirteenth(previous: Payslip): Boolean =
        previous.referenceMonth.monthValue == 12 ||
            previous.earnings.any { it.description.contains("tredicesim", ignoreCase = true) }
}
