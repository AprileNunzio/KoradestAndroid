package com.nunziotech.koradest.core.payslip

import java.time.LocalDate
import java.time.YearMonth

internal object PayslipHeaderReader {

    private val Months = listOf(
        "gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno",
        "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre",
    )
    private val Period = Regex("RATA:\\s*([A-Za-z]+)\\s+(\\d{4})")
    private val Identifier = Regex("ID CEDOLINO:\\s*([A-Z0-9]+)")
    private val Payable = Regex("Valuta/Esigibilit.:\\s*(\\d{1,2})\\s+([A-Za-z]+)\\s+(\\d{4})")
    private val Administration = Regex("Amm\\.ne appartenenza:\\s*(.+)")
    private val Classification = Regex("Inquad\\.:\\s*(.+)")
    private val ContractType = Regex("Tipo rapporto:\\s*(.+)")
    private val Qualification = Regex("Qualifica:\\s*(.+)")
    private val Liquidation = Regex("Tipo Liquidaz\\.:\\s*([A-Za-z]+)")
    private val Fund = Regex("Cassa previdenza:\\s*(.+)")

    fun read(rows: List<TextRow>): PayslipHeader {
        val cells = rows.filter { it.page == 1 }.flatMap { row -> row.cells.map { it.text } }
        fun first(pattern: Regex): String? =
            cells.firstNotNullOfOrNull { pattern.find(it)?.groupValues?.get(1)?.trim()?.takeIf(String::isNotEmpty) }

        val period = cells.firstNotNullOfOrNull { Period.find(it) }?.let { match ->
            val month = Months.indexOf(match.groupValues[1].lowercase()) + 1
            val year = match.groupValues[2].toIntOrNull()
            if (month in 1..12 && year != null) YearMonth.of(year, month) else null
        }
        val payable = cells.firstNotNullOfOrNull { Payable.find(it) }?.let { match ->
            val day = match.groupValues[1].toIntOrNull()
            val month = Months.indexOf(match.groupValues[2].lowercase()) + 1
            val year = match.groupValues[3].toIntOrNull()
            if (day != null && year != null && month in 1..12 && day in 1..31) {
                runCatching { LocalDate.of(year, month, day) }.getOrNull()
            } else {
                null
            }
        }
        val regime = when (first(Liquidation)?.uppercase()) {
            "TFR" -> SeveranceRegime.TFR
            "TFS" -> SeveranceRegime.TFS
            else -> SeveranceRegime.UNKNOWN
        }
        return PayslipHeader(
            period = period,
            payslipId = first(Identifier),
            administration = first(Administration),
            classification = first(Classification),
            contractType = first(ContractType),
            qualification = first(Qualification),
            severanceRegime = regime,
            pensionFund = first(Fund),
            payableOn = payable,
        )
    }

    fun readFamilyDeductions(rows: List<TextRow>): FamilyDeductions? {
        val values = HashMap<String, Long>()
        rows.filter { it.page == 1 }.forEach { row ->
            row.cells.forEach { cell ->
                val separator = cell.text.indexOf(':')
                if (separator <= 0) return@forEach
                val label = cell.text.substring(0, separator).trim().lowercase()
                val cents = ItalianAmount.parseCents(cell.text.substring(separator + 1)) ?: return@forEach
                if (label in FamilyLabels) values.putIfAbsent(label, cents)
            }
        }
        if (!values.containsKey("totale") && !values.containsKey("lavoratore")) return null
        val worker = values["lavoratore"] ?: 0L
        val spouse = values["coniuge"] ?: 0L
        val children = values["detr. figli"] ?: 0L
        val others = values["detr. altri fam."] ?: 0L
        return FamilyDeductions(worker, spouse, children, others, values["totale"] ?: (worker + spouse + children + others))
    }

    private val FamilyLabels = setOf("lavoratore", "coniuge", "detr. figli", "detr. altri fam.", "totale")
}
