package com.nunziotech.koradest.core.payslip

internal class SummaryResult(
    val totals: PayslipTotals?,
    val progressives: PayslipProgressives,
    val groupDeductions: Map<String, Long>,
)

internal object PayslipSummaryReader {

    private val AmountLabels = mapOf("ritenute" to AmountColumn.DEDUCTION, "competenze" to AmountColumn.EARNING)

    fun read(rows: List<TextRow>): SummaryResult {
        var earnings: Long? = null
        var deductions: Long? = null
        var net: Long? = null
        var fifth: Long? = null
        val groups = HashMap<String, Long>()
        val labels = HashMap<String, Long>()
        var axis = ColumnAxis<AmountColumn>(emptyMap())

        rows.forEach { row ->
            val lowerCells = row.cells.map { it.text.trim().lowercase() }
            if ("descrizione" in lowerCells && "competenze" in lowerCells) {
                axis = ColumnAxis.from(row, AmountLabels)
                return@forEach
            }
            val first = row.cells.firstOrNull()?.text?.trim().orEmpty()
            val amounts = row.cells.drop(1).filter { ItalianAmount.isAmount(it.text) }
            when {
                first.equals("Totale:", ignoreCase = true) -> {
                    val parsed = amounts.mapNotNull { cell -> ItalianAmount.parseCents(cell.text)?.let { cell to it } }
                    parsed.forEach { (cell, value) ->
                        val column = if (parsed.size == 2) {
                            if (cell === parsed.first().first) AmountColumn.DEDUCTION else AmountColumn.EARNING
                        } else {
                            axis.nearest(cell) ?: AmountColumn.EARNING
                        }
                        if (column == AmountColumn.DEDUCTION) deductions = value else earnings = value
                    }
                }
                first.equals("Totale netto:", ignoreCase = true) -> net = amounts.lastOrNull()?.let { ItalianAmount.parseCents(it.text) }
                first.equals("Quinto cedibile:", ignoreCase = true) -> fifth = amounts.lastOrNull()?.let { ItalianAmount.parseCents(it.text) }
                amounts.size == 1 && row.cells.size == 2 && row.page == 1 -> {
                    val value = ItalianAmount.parseCents(amounts.first().text) ?: return@forEach
                    val column = axis.nearest(amounts.first())
                    if (column == AmountColumn.DEDUCTION) groups[first.lowercase()] = value
                    labels[first.lowercase()] = value
                }
            }
        }
        val totals = if (earnings != null || deductions != null || net != null) {
            PayslipTotals(earnings ?: 0L, deductions ?: 0L, net ?: ((earnings ?: 0L) - (deductions ?: 0L)), fifth)
        } else {
            null
        }
        return SummaryResult(totals, progressives(rows), groups)
    }

    private fun progressives(rows: List<TextRow>): PayslipProgressives {
        val cents = HashMap<String, Long>()
        val rates = HashMap<String, Int>()
        rows.forEach { row ->
            row.cells.forEachIndexed { index, cell ->
                val label = cell.text.trim().lowercase().removeSuffix(":").trim()
                val next = row.cells.getOrNull(index + 1)?.text ?: return@forEachIndexed
                when (label) {
                    "imponibile ac", "irpef ac", "imponibile ap", "irpef ap" ->
                        ItalianAmount.parseCents(next)?.let { cents.putIfAbsent(label, it) }
                    "aliquota massima", "aliquota media" ->
                        ItalianAmount.parseBasisPoints(next)?.let { rates.putIfAbsent(label, it) }
                }
            }
        }
        return PayslipProgressives(
            taxableCurrentYearCents = cents["imponibile ac"],
            taxCurrentYearCents = cents["irpef ac"],
            taxablePreviousYearCents = cents["imponibile ap"],
            taxPreviousYearCents = cents["irpef ap"],
            maximumRateBasisPoints = rates["aliquota massima"],
            averageRateBasisPoints = rates["aliquota media"],
        )
    }
}
