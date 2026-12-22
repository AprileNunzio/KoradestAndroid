package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.InstallmentDetailLine
import java.math.RoundingMode
import java.time.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal object InstallmentDetailMapper {

    private val AmountPattern = Regex("^-?\\d{1,3}(\\.\\d{3})*,\\d{2}$|^-?\\d+,\\d{2}$|^-?\\d+\\.\\d{2}$")

    fun map(
        periodKey: String,
        contractId: String = "",
        detailPayload: JsonElement? = null,
        headerPayload: JsonElement? = null,
        earningsRows: List<List<String>> = emptyList(),
        withholdingsRows: List<List<String>> = emptyList(),
        reductionsRows: List<List<String>> = emptyList(),
        adjustmentsRows: List<List<String>> = emptyList(),
    ): InstallmentDetail? {
        val tableSummary = parseDetailTableRow(detailPayload, periodKey, contractId)
        val detailObj = unwrapObject(detailPayload)
        val headerObj = headerPayload as? JsonObject

        val embeddedEarnings = detailObj?.let { extractLines(it, "vociRetribuite", "competenze", "voci") }.orEmpty()
        val embeddedWithholdings = detailObj?.let { extractLines(it, "ritenute", "trattenute") }.orEmpty()
        val embeddedReductions = detailObj?.let { extractLines(it, "riduzioni", "assenze") }.orEmpty()
        val embeddedAdjustments = detailObj?.let { extractLines(it, "conguagli") }.orEmpty()

        val allEarnings = if (earningsRows.isNotEmpty()) parseEarnings(earningsRows) else embeddedEarnings
        val allWithholdings = if (withholdingsRows.isNotEmpty()) parseWithholdings(withholdingsRows) else embeddedWithholdings
        val allReductions = if (reductionsRows.isNotEmpty()) parseReductions(reductionsRows) else embeddedReductions
        val allAdjustments = if (adjustmentsRows.isNotEmpty()) parseAdjustments(adjustmentsRows) else embeddedAdjustments

        val contractCode = tableSummary?.contractCode?.takeIf { it.isNotBlank() }
            ?: detailObj?.firstText("codContratto", "contratto", "numeroContratto").orEmpty()
        val periodStart = tableSummary?.periodStart
            ?: detailObj?.firstText("dataInizio", "periodoDa", "dataDa", "dataDecorrenza")?.let(::parseDate)
        val periodEnd = tableSummary?.periodEnd
            ?: detailObj?.firstText("dataFine", "periodoA", "dataA", "dataScadenza")?.let(::parseDate)
        val status = tableSummary?.status?.takeIf { it.isNotBlank() }
            ?: detailObj?.firstText("statoLavorazione", "statoRata", "descrizioneStato", "stato").orEmpty()
        val payableOn = tableSummary?.payableOn
            ?: detailObj?.firstText("dataEsigibilita")?.let(::parseDate)
        val schoolAuthDate = headerObj?.firstText("dataAutorizzazione")?.let(::parseDate)
            ?: detailObj?.firstText(
                "dataAutorizzazioneScuola",
                "dataAutorizScuola",
                "dataAutorizzazione",
                "dataAutoriz",
            )?.let(::parseDate)
        val expenseAuthDate = headerObj?.firstText("dataAutorizzazioneSpesa")?.let(::parseDate)
            ?: detailObj?.firstText("dataAutorizzazioneSpesa")?.let(::parseDate)
        val spendingCode = headerObj?.firstText("codiceSpesa")
            ?: detailObj?.firstText("codiceSpesa").orEmpty()
        val chapter = headerObj?.firstText("capitoloBilancio", "capitolo", "capBilancio", "capStip")
            ?: detailObj?.firstText("capitoloBilancio", "capitolo", "capBilancio", "capStip")
            .orEmpty()
        val gross = tableSummary?.grossCents
            ?: detailObj?.firstCents("importoLordo", "impLordo", "lordo")
        val prevLav = tableSummary?.employeeSocialCents
            ?: detailObj?.firstCents("ritenutePrevLav", "ritPrevLav", "ritenutePrevidenzialiLavoratore")
        val prevDat = tableSummary?.employerSocialCents
            ?: detailObj?.firstCents("ritenutePrevDat", "ritPrevDat", "ritenutePrevidenzialiDatore")
        val irap = tableSummary?.irapCents
            ?: detailObj?.firstCents("ritenuteIrap", "impIrap", "irap")
        val fiscal = tableSummary?.taxWithholdingCents
            ?: detailObj?.firstCents("ritenuteFiscali", "ritFiscali", "totaleIrpefNetta", "irpef")
        val adjustment = tableSummary?.adjustmentCents
            ?: detailObj?.firstCents("conguaglio", "impConguaglio", "importoConguaglio")

        val hasAny = contractCode.isNotBlank() ||
            status.isNotBlank() ||
            gross != null ||
            schoolAuthDate != null ||
            expenseAuthDate != null ||
            spendingCode.isNotBlank() ||
            allEarnings.isNotEmpty() ||
            allWithholdings.isNotEmpty() ||
            allReductions.isNotEmpty() ||
            allAdjustments.isNotEmpty()
        if (!hasAny) return null

        return InstallmentDetail(
            periodKey = periodKey,
            contractCode = contractCode,
            periodStart = periodStart,
            periodEnd = periodEnd,
            processingStatus = status,
            payableOn = payableOn,
            schoolAuthDate = schoolAuthDate,
            expenseAuthDate = expenseAuthDate,
            spendingCode = spendingCode,
            budgetChapter = chapter,
            grossCents = gross,
            employeeSocialCents = prevLav,
            employerSocialCents = prevDat,
            irapCents = irap,
            taxWithholdingCents = fiscal,
            adjustmentCents = adjustment,
            earnings = allEarnings,
            withholdings = allWithholdings,
            reductions = allReductions,
            adjustments = allAdjustments,
        )
    }

    private data class TableRowSummary(
        val contractCode: String,
        val periodStart: LocalDate?,
        val periodEnd: LocalDate?,
        val status: String,
        val payableOn: LocalDate?,
        val grossCents: Long?,
        val employeeSocialCents: Long?,
        val employerSocialCents: Long?,
        val irapCents: Long?,
        val taxWithholdingCents: Long?,
        val adjustmentCents: Long?,
    )

    private fun parseDetailTableRow(
        payload: JsonElement?,
        periodKey: String,
        contractId: String,
    ): TableRowSummary? {
        val data = (payload as? JsonObject)?.get("data") as? JsonArray ?: return null
        val rows = data.mapNotNull { it as? JsonArray }.filter { it.size >= 6 }
        if (rows.isEmpty()) return null
        val matched = rows.firstOrNull { row ->
            val actionHtml = row.cell(11)
            val refs = SchoolPayrollParser.references(actionHtml)
            val rowContract = refs.getOrNull(0)
            val rowRata = refs.getOrNull(1)
            (contractId.isBlank() || rowContract == contractId) && (rowRata == null || rowRata == periodKey)
        } ?: rows.singleOrNull() ?: return null
        return TableRowSummary(
            contractCode = SchoolPayrollParser.clean(matched.cell(0)),
            periodStart = parseDate(SchoolPayrollParser.clean(matched.cell(1))),
            periodEnd = parseDate(SchoolPayrollParser.clean(matched.cell(2))),
            status = SchoolPayrollParser.clean(matched.cell(3)),
            payableOn = parseDate(SchoolPayrollParser.clean(matched.cell(4))),
            grossCents = parseCents(matched.cell(5)),
            employeeSocialCents = parseCents(matched.cell(6)),
            employerSocialCents = parseCents(matched.cell(7)),
            irapCents = parseCents(matched.cell(8)),
            taxWithholdingCents = parseCents(matched.cell(9)),
            adjustmentCents = parseCents(matched.cell(10)),
        )
    }

    private fun parseEarnings(rows: List<List<String>>): List<InstallmentDetailLine> =
        rows.mapNotNull { cells ->
            if (cells.size >= 7) {
                val desc = cells[2].trim()
                val amount = parseCents(cells[6])
                if (desc.isNotEmpty() && amount != null) return@mapNotNull InstallmentDetailLine(desc, amount)
            }
            parseGenericLine(cells)
        }

    private fun parseWithholdings(rows: List<List<String>>): List<InstallmentDetailLine> =
        rows.mapNotNull { cells ->
            if (cells.size >= 7) {
                val desc = cells[1].trim()
                val amount = parseCents(cells[6])
                if (desc.isNotEmpty() && amount != null) return@mapNotNull InstallmentDetailLine(desc, amount)
            }
            parseGenericLine(cells)
        }

    private fun parseReductions(rows: List<List<String>>): List<InstallmentDetailLine> =
        rows.mapNotNull { cells ->
            if (cells.size >= 10) {
                val rawReason = cells[2].trim()
                val amount = parseCents(cells[9])
                if (rawReason.isNotEmpty() && amount != null) {
                    val reason = rawReason.lowercase().replaceFirstChar { it.titlecase() }
                    val num = cells[5].trim()
                    val den = cells[6].trim()
                    val label = if (num.isNotEmpty() && den.isNotEmpty()) "$reason ($num/$den)" else reason
                    return@mapNotNull InstallmentDetailLine(label, amount)
                }
            }
            parseGenericLine(cells)
        }

    private fun parseAdjustments(rows: List<List<String>>): List<InstallmentDetailLine> =
        rows.mapNotNull { cells ->
            if (cells.size >= 3) {
                val desc = cells[1].trim()
                val amount = parseCents(cells[2])
                if (desc.isNotEmpty() && amount != null) return@mapNotNull InstallmentDetailLine(desc, amount)
            }
            parseGenericLine(cells)
        }

    private fun parseGenericLine(cells: List<String>): InstallmentDetailLine? {
        val clean = cells.map(String::trim).filter(String::isNotEmpty)
        val amountStr = clean.lastOrNull { AmountPattern.matches(it) } ?: return null
        val amount = parseCents(amountStr) ?: return null
        val desc = clean.filterNot { AmountPattern.matches(it) }.joinToString(" ").trim()
        if (desc.isEmpty()) return null
        return InstallmentDetailLine(desc, amount)
    }

    private fun unwrapObject(root: JsonElement?): JsonObject? {
        val obj = root as? JsonObject ?: return null
        val nested = obj["data"] ?: obj["dettaglio"] ?: obj["extraParams"]
        return when (nested) {
            is JsonObject -> nested
            is JsonArray -> nested.firstOrNull() as? JsonObject
            else -> obj
        }
    }

    private fun JsonArray.cell(index: Int): String =
        (getOrNull(index) as? JsonPrimitive)?.contentOrNull.orEmpty()

    private fun JsonObject.firstText(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key -> text(key)?.trim()?.takeIf { it.isNotEmpty() } }

    private fun JsonObject.firstCents(vararg keys: String): Long? =
        keys.firstNotNullOfOrNull { key -> cents(key) }

    private fun parseCents(raw: String): Long? {
        val cleaned = raw.trim().replace("€", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        val normalized = if (cleaned.contains(',')) cleaned.replace(".", "").replace(',', '.') else cleaned
        val decimal = normalized.toBigDecimalOrNull() ?: return null
        return decimal.setScale(2, RoundingMode.HALF_EVEN).movePointRight(2).longValueExact()
    }

    private fun extractLines(obj: JsonObject, vararg keys: String): List<InstallmentDetailLine> {
        val arr = keys.firstNotNullOfOrNull { obj[it] as? JsonArray } ?: return emptyList()
        return arr.mapNotNull { item ->
            when (item) {
                is JsonObject -> {
                    val desc = item.firstText("voce", "descrizione", "desc", "nome", "codice").orEmpty()
                    val amount = item.firstCents("lordo", "importo", "valore", "imp") ?: return@mapNotNull null
                    if (desc.isEmpty()) null else InstallmentDetailLine(desc, amount)
                }
                is JsonArray -> {
                    val cells = item.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }.filter(String::isNotEmpty)
                    parseGenericLine(cells)
                }
                else -> null
            }
        }
    }
}
