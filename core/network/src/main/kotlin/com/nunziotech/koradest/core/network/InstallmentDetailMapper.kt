package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.InstallmentDetailLine
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal object InstallmentDetailMapper {

    private val AmountPattern = Regex("^-?\\d{1,3}(\\.\\d{3})*,\\d{2}$|^-?\\d+,\\d{2}$")

    fun map(
        periodKey: String,
        header: JsonElement?,
        earnings: List<List<String>> = emptyList(),
        withholdings: List<List<String>> = emptyList(),
        reductions: List<List<String>> = emptyList(),
    ): InstallmentDetail? {
        val obj = unwrap(header)
        val embeddedEarnings = obj?.let { extractLines(it, "vociRetribuite", "competenze", "voci") }.orEmpty()
        val embeddedWithholdings = obj?.let { extractLines(it, "ritenute", "trattenute") }.orEmpty()
        val embeddedReductions = obj?.let { extractLines(it, "riduzioni", "assenze") }.orEmpty()

        val allEarnings = if (earnings.isNotEmpty()) parseTableLines(earnings) else embeddedEarnings
        val allWithholdings = if (withholdings.isNotEmpty()) parseTableLines(withholdings) else embeddedWithholdings
        val allReductions = if (reductions.isNotEmpty()) parseTableLines(reductions) else embeddedReductions

        val contractCode = obj?.firstText("codContratto", "contratto", "numeroContratto").orEmpty()
        val periodStart = obj?.firstText("dataInizio", "periodoDa", "dataDa", "dataDecorrenza")?.let(::parseDate)
        val periodEnd = obj?.firstText("dataFine", "periodoA", "dataA", "dataScadenza")?.let(::parseDate)
        val status = obj?.firstText("statoLavorazione", "statoRata", "descrizioneStato", "stato").orEmpty()
        val schoolAuthDate = obj?.firstText(
            "dataAutorizzazioneScuola",
            "dataAutorizScuola",
            "dataAutorizzazione",
            "dataAutoriz",
        )?.let(::parseDate)
        val chapter = obj?.firstText("capitoloBilancio", "capitolo", "capBilancio", "capStip").orEmpty()
        val gross = obj?.firstCents("importoLordo", "impLordo", "lordo")
        val prevLav = obj?.firstCents("ritenutePrevLav", "ritPrevLav", "ritenutePrevidenzialiLavoratore")
        val prevDat = obj?.firstCents("ritenutePrevDat", "ritPrevDat", "ritenutePrevidenzialiDatore")
        val irap = obj?.firstCents("ritenuteIrap", "impIrap", "irap")
        val fiscal = obj?.firstCents("ritenuteFiscali", "ritFiscali", "totaleIrpefNetta", "irpef")
        val adjustment = obj?.firstCents("conguaglio", "impConguaglio")

        val hasAny = contractCode.isNotBlank() ||
            status.isNotBlank() ||
            gross != null ||
            schoolAuthDate != null ||
            allEarnings.isNotEmpty() ||
            allWithholdings.isNotEmpty() ||
            allReductions.isNotEmpty()
        if (!hasAny) return null

        return InstallmentDetail(
            periodKey = periodKey,
            contractCode = contractCode,
            periodStart = periodStart,
            periodEnd = periodEnd,
            processingStatus = status,
            schoolAuthDate = schoolAuthDate,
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
        )
    }

    private fun unwrap(root: JsonElement?): JsonObject? {
        val obj = root as? JsonObject ?: return null
        val nested = obj["data"] ?: obj["dettaglio"] ?: obj["extraParams"]
        return when (nested) {
            is JsonObject -> nested
            is JsonArray -> nested.firstOrNull() as? JsonObject ?: obj
            else -> obj
        }
    }

    private fun JsonObject.firstText(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key -> text(key)?.trim()?.takeIf { it.isNotEmpty() } }

    private fun JsonObject.firstCents(vararg keys: String): Long? =
        keys.firstNotNullOfOrNull { key -> cents(key) }

    private fun parseTableLines(rows: List<List<String>>): List<InstallmentDetailLine> =
        rows.mapNotNull { cells ->
            val clean = cells.map(String::trim).filter(String::isNotEmpty)
            val amountStr = clean.lastOrNull { AmountPattern.matches(it) } ?: return@mapNotNull null
            val amount = amountStr.replace(".", "").replace(",", "").toLongOrNull() ?: return@mapNotNull null
            val desc = clean.filterNot { AmountPattern.matches(it) }.joinToString(" ").trim()
            if (desc.isEmpty()) return@mapNotNull null
            InstallmentDetailLine(desc, amount)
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
                    parseTableLines(listOf(cells)).firstOrNull()
                }
                else -> null
            }
        }
    }
}
