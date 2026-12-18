package com.nunziotech.koradest.core.payslip

internal class PayslipDetailResult(
    val items: List<PayslipItem>,
    val socialSecurityCents: Long?,
    val taxDeductionsCents: Long?,
    val taxNetCents: Long?,
)

internal object PayslipDetailReader {

    private val CodePattern = Regex("^(\\d{3}/[A-Z0-9]{2,4}|[A-Z]{1,3}\\d{2,3}[A-Z]?)$")
    private val DuePattern = Regex("^scad\\.\\s*(\\d{2}/\\d{4})$", RegexOption.IGNORE_CASE)
    private val TrailingDue = Regex("\\s*scad\\.\\s*(\\d{2}/\\d{4})$", RegexOption.IGNORE_CASE)
    private val RatePattern = Regex("^(\\d{1,3},\\d{2,3})\\s+su\\s+(\\d{1,3})$")
    private val HeadingPattern = Regex("^[A-ZÀ-Ý' ]{4,}$")
    private val ColumnLabels = setOf("imponibile", "aliquota", "importo")
    private val AmountLabels = mapOf("ritenute" to AmountColumn.DEDUCTION, "competenze" to AmountColumn.EARNING)
    private val TaxLabels = mapOf("imponibile" to TaxColumn.BASE, "aliquota" to TaxColumn.RATE, "importo" to TaxColumn.AMOUNT)

    private enum class TaxColumn { BASE, RATE, AMOUNT }

    fun read(rows: List<TextRow>): PayslipDetailResult {
        val detailStart = rows.indexOfFirst { it.text.contains("DATI DI DETTAGLIO", ignoreCase = true) }
        if (detailStart < 0) return PayslipDetailResult(emptyList(), null, null, null)
        val items = ArrayList<PayslipItem>()
        var section = PayslipSection.EARNINGS
        var group: String? = null
        var amountAxis = ColumnAxis<AmountColumn>(emptyMap())
        var taxAxis = ColumnAxis<TaxColumn>(emptyMap())
        var inRegion = false
        var social: Long? = null
        var taxDeductions: Long? = null
        var taxNet: Long? = null

        for (row in rows.drop(detailStart)) {
            val cells = row.cells
            val first = cells.firstOrNull()?.text.orEmpty()
            val lowerCells = cells.map { it.text.trim().lowercase() }
            if ("descrizione" in lowerCells && "competenze" in lowerCells) {
                amountAxis = ColumnAxis.from(row, AmountLabels)
                inRegion = true
                continue
            }
            if (!inRegion) continue
            if (first.startsWith("Totale:") || first.startsWith("Totale netto") || first.startsWith("Importi progressivi")) {
                inRegion = false
                continue
            }
            val text = row.text.trim()
            when {
                text.equals("Competenze fisse", ignoreCase = true) -> {
                    section = PayslipSection.EARNINGS
                    group = null
                }
                text.equals("Ritenute", ignoreCase = true) -> group = null
                text.equals("Conguagli fiscali e previdenziali", ignoreCase = true) -> {
                    section = PayslipSection.ADJUSTMENTS
                    group = null
                }
                isHeading(cells) -> {
                    group = first.trim()
                    section = when (group) {
                        "PREVIDENZIALI" -> PayslipSection.SOCIAL_SECURITY
                        "FISCALI" -> PayslipSection.TAX
                        "ALTRE RITENUTE" -> PayslipSection.OTHER_DEDUCTIONS
                        else -> section
                    }
                    if (section == PayslipSection.TAX) taxAxis = ColumnAxis.from(row, TaxLabels)
                }
                section == PayslipSection.SOCIAL_SECURITY -> {
                    val (socialItem, socialTotal) = socialRow(cells, group)
                    socialItem?.let(items::add)
                    socialTotal?.let { social = it }
                }
                section == PayslipSection.TAX -> {
                    val result = taxRow(cells, taxAxis, group)
                    result.item?.let(items::add)
                    result.deductions?.let { taxDeductions = it }
                    result.net?.let { taxNet = it }
                }
                else -> flatRow(cells, section, group, amountAxis, items)
            }
        }
        return PayslipDetailResult(items, social, taxDeductions, taxNet)
    }

    private fun isHeading(cells: List<TextRun>): Boolean {
        val first = cells.firstOrNull()?.text?.trim() ?: return false
        if (!HeadingPattern.matches(first)) return false
        return cells.drop(1).all { it.text.trim().lowercase() in ColumnLabels }
    }

    private fun flatRow(
        cells: List<TextRun>,
        section: PayslipSection,
        group: String?,
        axis: ColumnAxis<AmountColumn>,
        items: MutableList<PayslipItem>,
    ) {
        val due = cells.firstNotNullOfOrNull { DuePattern.find(it.text.trim())?.groupValues?.get(1) }
        if (due != null && cells.size == 1 && items.isNotEmpty()) {
            items[items.lastIndex] = items.last().copy(dueLabel = due)
            return
        }
        val amountCell = cells.lastOrNull { ItalianAmount.isAmount(it.text) } ?: return
        val cents = ItalianAmount.parseCents(amountCell.text) ?: return
        val code = cells.first().text.trim().takeIf { CodePattern.matches(it) }
        val rawDescription = cells
            .filter { it !== amountCell && DuePattern.find(it.text.trim()) == null && it.text.trim() != code }
            .joinToString(" ") { it.text.trim() }
            .trim()
        val trailingDue = TrailingDue.find(rawDescription)
        val description = if (trailingDue != null) rawDescription.removeRange(trailingDue.range).trim() else rawDescription
        if (description.isEmpty()) return
        val column = when {
            section == PayslipSection.EARNINGS && axis.isEmpty -> AmountColumn.EARNING
            axis.isEmpty -> AmountColumn.DEDUCTION
            else -> axis.nearest(amountCell) ?: AmountColumn.DEDUCTION
        }
        items.add(
            PayslipItem(
                section = section,
                group = group,
                code = code,
                description = description,
                category = PayslipCodeCatalog.classify(code, description),
                column = column,
                amountCents = cents,
                dueLabel = due ?: trailingDue?.groupValues?.get(1),
            ),
        )
    }

    private fun socialRow(cells: List<TextRun>, group: String?): Pair<PayslipItem?, Long?> {
        val description = cells.first().text.trim()
        val amounts = cells.drop(1).filter { ItalianAmount.isAmount(it.text) }
        if (description.startsWith("Totale", ignoreCase = true)) {
            return null to amounts.lastOrNull()?.let { ItalianAmount.parseCents(it.text) }
        }
        val rate = cells.firstNotNullOfOrNull { RatePattern.find(it.text.trim()) }
        val amount = amounts.lastOrNull()?.let { ItalianAmount.parseCents(it.text) } ?: return null to null
        val base = if (amounts.size >= 2) ItalianAmount.parseCents(amounts.first().text) else null
        val item = PayslipItem(
            section = PayslipSection.SOCIAL_SECURITY,
            group = group,
            code = null,
            description = description,
            category = PayslipCodeCatalog.classify(null, description),
            column = AmountColumn.DEDUCTION,
            amountCents = amount,
            baseCents = base,
            rateBasisPoints = rate?.let { ItalianAmount.parseBasisPoints(it.groupValues[1]) },
            rateOnPercent = rate?.groupValues?.get(2)?.toIntOrNull(),
        )
        return item to null
    }

    private class TaxRowResult(val item: PayslipItem?, val deductions: Long?, val net: Long?)

    private fun taxRow(cells: List<TextRun>, axis: ColumnAxis<TaxColumn>, group: String?): TaxRowResult {
        val description = cells.first().text.trim()
        val values = HashMap<TaxColumn, TextRun>()
        cells.drop(1).forEach { cell ->
            if (!ItalianAmount.isAmount(cell.text)) return@forEach
            axis.nearest(cell)?.let { column -> values.putIfAbsent(column, cell) }
        }
        val amount = values[TaxColumn.AMOUNT]?.let { ItalianAmount.parseCents(it.text) }
        val lower = description.lowercase()
        if (lower.startsWith("totale detrazioni")) return TaxRowResult(null, amount, null)
        if (lower.startsWith("totale ritenute fiscali")) {
            val value = amount ?: cells.drop(1).lastOrNull { ItalianAmount.isAmount(it.text) }?.let { ItalianAmount.parseCents(it.text) }
            return TaxRowResult(null, null, value)
        }
        val base = values[TaxColumn.BASE]?.let { ItalianAmount.parseCents(it.text) }
        val rate = values[TaxColumn.RATE]?.let { ItalianAmount.parseBasisPoints(it.text) }
        if (amount == null && base == null && rate == null) return TaxRowResult(null, null, null)
        val item = PayslipItem(
            section = PayslipSection.TAX,
            group = group,
            code = null,
            description = description,
            category = PayslipCodeCatalog.classify(null, description),
            column = AmountColumn.DEDUCTION,
            amountCents = amount ?: 0L,
            baseCents = base,
            rateBasisPoints = rate,
        )
        return TaxRowResult(item, null, null)
    }
}
