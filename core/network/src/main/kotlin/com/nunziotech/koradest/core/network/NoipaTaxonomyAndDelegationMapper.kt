package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.NoipaCollectingContract
import com.nunziotech.koradest.core.model.NoipaDelegationItem
import com.nunziotech.koradest.core.model.NoipaFiscalYearInfo
import com.nunziotech.koradest.core.model.NoipaTaxonomyOption
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal object NoipaTaxonomyAndDelegationMapper {

    private const val MaxItems = 60
    private val NonAlnum = Regex("[^A-Za-z0-9]")

    fun fiscalYearInfo(payload: JsonElement): NoipaFiscalYearInfo? {
        val years = when (payload) {
            is JsonPrimitive -> listOfNotNull(payload.contentOrNull?.trim()?.toIntOrNull())
            is JsonArray -> payload.mapNotNull(::extractYear)
            is JsonObject -> {
                val direct = payload.int("annoFiscale", "anno", "year", "fiscalYear", "annoCorrente")
                val list = payload.array("anni", "years", "list", "anniFiscali")
                    .orEmpty()
                    .mapNotNull(::extractYear)
                (listOfNotNull(direct) + list)
            }
        }.filter(NoipaInputSanitizer::isValidYear).distinct().sortedDescending()
        val primary = years.firstOrNull() ?: return null
        return NoipaFiscalYearInfo(fiscalYear = primary, availableYears = years)
    }

    fun collectingContracts(
        employmentPayload: JsonElement?,
        userPayload: JsonElement?,
    ): List<NoipaCollectingContract> {
        val fromEmployment = extractObjects(employmentPayload, "list", "contratti", "rapporti", "items")
            .take(MaxItems)
            .mapIndexedNotNull { index, obj -> mapCollectingContract(obj, "emp-$index") }
        val userObj = (userPayload as? JsonObject)?.obj("datiPersona") ?: (userPayload as? JsonObject)
        val fromUser = extractObjects(
            userObj?.get("contratti") ?: userObj?.get("modalitaPagamento") ?: userObj,
            "list",
            "contratti",
            "modalitaPagamento",
            "items",
        ).take(MaxItems).mapIndexedNotNull { index, obj -> mapCollectingContract(obj, "usr-$index") }
        return (fromEmployment + fromUser)
            .distinctBy { listOf(it.administration, it.contractDescription, it.paymentMode, it.ibanMasked, it.startDate) }
            .take(MaxItems)
    }

    fun delegations(
        withholdingPayload: JsonElement?,
        requestsPayload: JsonElement?,
    ): List<NoipaDelegationItem> {
        val fromWithholdings = buildList {
            val distribution = withholdingPayload?.let(AnnualSalaryMapper::withholdingDistribution).orEmpty()
            distribution.entries.sortedByDescending { it.key }.forEach { (year, entries) ->
                entries.forEachIndexed { index, entry ->
                    if (isDelegationEntry(entry.code, entry.label)) {
                        add(
                            NoipaDelegationItem(
                                id = "wh-$year-$index-${entry.code}",
                                year = year,
                                code = entry.code,
                                category = inferDelegationCategory(entry.code, entry.label),
                                provider = entry.label,
                                status = "",
                                amountCents = entry.amountCents,
                            ),
                        )
                    }
                }
            }
        }
        val fromRequests = extractObjects(requestsPayload, "list", "richieste", "items", "data")
            .take(MaxItems)
            .mapIndexedNotNull { index, obj -> mapDelegationFromRequest(obj, index) }
        return (fromRequests + fromWithholdings)
            .distinctBy { listOf(it.year, it.code, it.provider, it.contractCode, it.amountCents) }
            .take(MaxItems)
    }

    fun requestTypes(payload: JsonElement): List<NoipaTaxonomyOption> =
        extractTaxonomy(
            payload = payload,
            arrayKeys = arrayOf("list", "tipologie", "items", "data"),
            codeKeys = arrayOf("id", "codice", "code", "value", "idTipologia"),
            labelKeys = arrayOf("text", "descrizione", "label", "tipologia", "name", "value"),
        )

    fun administrations(payload: JsonElement): List<NoipaTaxonomyOption> =
        extractTaxonomy(
            payload = payload,
            arrayKeys = arrayOf("list", "amministrazioni", "items", "data"),
            codeKeys = arrayOf("id", "codeAdministration", "codice", "codiceAmministrazione", "code", "value"),
            labelKeys = arrayOf(
                "descriptionAdministration",
                "adminDesc",
                "descrizione",
                "amministrazione",
                "text",
                "label",
                "name",
            ),
        )

    fun maskIban(raw: String?): String {
        val clean = raw.orEmpty().replace(NonAlnum, "").uppercase()
        if (clean.length < 10 || clean.length > 34) return ""
        val prefix = clean.take(4)
        val suffix = clean.takeLast(4)
        return "$prefix •••• $suffix"
    }

    private fun mapCollectingContract(obj: JsonObject, fallbackId: String): NoipaCollectingContract? {
        val paymentMode = NoipaInputSanitizer.sanitizeText(
            obj.text("descModPay", "modalitaPagamento", "descrizioneModalitaPagamento", "modPag", "tipoPagamento"),
            120,
        )
        val bankName = NoipaInputSanitizer.sanitizeText(
            obj.text("bankName", "banca", "descrizioneBanca", "istitutoBancario", "istituto"),
            120,
        )
        val ibanMasked = maskIban(obj.text("iban", "codiceIban", "conto", "numeroConto"))
        val administration = NoipaInputSanitizer.sanitizeText(
            obj.text("amministrazione", "descriptionAdministration", "adminDesc", "ente"),
            140,
        )
        val qualification = NoipaInputSanitizer.sanitizeText(
            obj.text("qualificaContrattuale", "QualificaContrattuale", "qualifica"),
            120,
        )
        val contractDesc = NoipaInputSanitizer.sanitizeText(
            obj.text("descContract", "contratto", "descrizioneContratto", "tipoRapporto"),
            140,
        )
        val startDate = NoipaInputSanitizer.sanitizeText(obj.text("decorrenza", "dataInizio", "inizio"), 40)
        val endDate = NoipaInputSanitizer.sanitizeText(obj.text("scadenza", "dataFine", "fine"), 40)
        val status = NoipaInputSanitizer.sanitizeText(obj.text("stato", "statoContratto", "status"), 80)
        if (paymentMode.isBlank() && bankName.isBlank() && ibanMasked.isBlank()) return null
        val id = obj.text("id", "iscrizione", "codiceContratto", "code")?.take(80) ?: fallbackId
        return NoipaCollectingContract(
            id = id,
            administration = administration,
            qualification = qualification,
            contractDescription = contractDesc,
            paymentMode = paymentMode,
            bankName = bankName,
            ibanMasked = ibanMasked,
            startDate = startDate,
            endDate = endDate,
            status = status,
        )
    }

    private fun mapDelegationFromRequest(obj: JsonObject, index: Int): NoipaDelegationItem? {
        val company = NoipaInputSanitizer.sanitizeText(
            obj.text("insuranceName", "enteDelegato", "societa", "beneficiario"),
            140,
        )
        val code = NoipaInputSanitizer.sanitizeText(
            obj.text("insuranceCodWithholding", "codiceRitenuta", "codRitenuta", "codeWithholding"),
            40,
        )
        val contract = NoipaInputSanitizer.sanitizeText(
            obj.text("insuranceContractCode", "insuranceCodeContractFs", "codiceContratto"),
            64,
        )
        val status = NoipaInputSanitizer.sanitizeText(
            obj.text("insuranceDelegationStatus", "insuranceDescriptionResultState", "statusRequestDesc", "stato"),
            80,
        )
        val start = NoipaInputSanitizer.sanitizeText(
            obj.text("insuranceEffetctiveDate", "dataDecorrenza", "decorrenza", "date", "data"),
            40,
        )
        val end = NoipaInputSanitizer.sanitizeText(
            obj.text("insuranceExpiration", "dataScadenza", "scadenza"),
            40,
        )
        val amount = obj.cents("insuranceTotalAmount", "importo", "totale") ?: 0L
        if (company.isBlank() && code.isBlank() && contract.isBlank()) return null
        val year = Regex("\\b(19|20)\\d{2}\\b").find(start)?.value?.toIntOrNull() ?: 0
        val id = obj.text("id", "requestProtocol", "idProtocol")?.take(100) ?: "del-$index"
        return NoipaDelegationItem(
            id = id,
            year = year,
            code = code,
            category = inferDelegationCategory(code, company),
            provider = company.ifBlank { code },
            contractCode = contract,
            status = status,
            startDate = start,
            endDate = end,
            amountCents = amount,
        )
    }

    private fun isDelegationEntry(code: String, label: String): Boolean {
        val text = "$code $label".lowercase()
        return listOf(
            "sindac", "delega", "assicur", "prestit", "cession", "espero", "fondo",
            "mutuo", "credito", "pignor", "categoria", "polizz", "convenz", "quote",
        ).any { it in text }
    }

    private fun inferDelegationCategory(code: String, label: String): String {
        val text = "$code $label".lowercase()
        return when {
            "sindac" in text || "cisl" in text || "cgil" in text || "uil" in text || "snals" in text || "gilda" in text || "anief" in text -> "Sindacato"
            "assicur" in text || "polizz" in text -> "Assicurazione"
            "prestit" in text || "cession" in text || "mutuo" in text || "inps" in text -> "Prestito / Cessione"
            "espero" in text || "fondo" in text || "previden" in text -> "Previdenza complementare"
            else -> "Delega / Trattenuta"
        }
    }

    private fun extractTaxonomy(
        payload: JsonElement,
        arrayKeys: Array<String>,
        codeKeys: Array<String>,
        labelKeys: Array<String>,
    ): List<NoipaTaxonomyOption> {
        val array = when (payload) {
            is JsonArray -> payload
            is JsonObject -> arrayKeys.firstNotNullOfOrNull { payload.array(it) } ?: return emptyList()
            else -> return emptyList()
        }
        return array.take(MaxItems).mapNotNull { element ->
            when (element) {
                is JsonPrimitive -> {
                    val value = NoipaInputSanitizer.sanitizeText(element.contentOrNull, 120)
                    if (value.isBlank() || value.equals("null", ignoreCase = true)) null
                    else NoipaTaxonomyOption(code = value, label = value)
                }
                is JsonObject -> {
                    val label = NoipaInputSanitizer.sanitizeText(element.text(*labelKeys), 140)
                    val code = NoipaInputSanitizer.sanitizeText(element.text(*codeKeys), 80).ifBlank { label }
                    if (label.isBlank()) null else NoipaTaxonomyOption(code = code, label = label)
                }
                else -> null
            }
        }.distinctBy { it.code }
    }

    private fun extractYear(element: JsonElement): Int? = when (element) {
        is JsonPrimitive -> element.contentOrNull?.trim()?.toIntOrNull()
        is JsonObject -> element.int("annoFiscale", "anno", "year", "value", "label")
        else -> null
    }

    private fun extractObjects(payload: JsonElement?, vararg keys: String): List<JsonObject> {
        if (payload == null || payload is JsonNull) return emptyList()
        return when (payload) {
            is JsonArray -> payload.mapNotNull { it.asObject }
            is JsonObject -> {
                val nested = keys.firstNotNullOfOrNull { payload.array(it) }
                if (nested != null) nested.mapNotNull { it.asObject } else listOf(payload)
            }
            else -> emptyList()
        }
    }
}
