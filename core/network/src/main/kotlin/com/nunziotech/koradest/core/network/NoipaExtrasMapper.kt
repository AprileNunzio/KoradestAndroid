package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.NoipaAccessEvent
import com.nunziotech.koradest.core.model.NoipaAccountSecurity
import com.nunziotech.koradest.core.model.NoipaNewsItem
import com.nunziotech.koradest.core.model.NoipaSupportRequest
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

internal object NoipaExtrasMapper {

    private const val MaxItems = 50
    private val HtmlTag = Regex("<[^>]+>")

    fun selfDeclarations(payload: JsonElement): List<PaymentSelfDeclaration> {
        val items = extractArray(payload, "list", "pagamenti", "autodichiarazioni", "items")
        return items.take(MaxItems).mapNotNull { element ->
            val obj = element.asObject ?: return@mapNotNull null
            val id = obj.text("id", "idPagamento", "idAutodichiarazione", "codice", "progressivo")
                ?.takeIf(NoipaInputSanitizer::isValidRemoteId)
                ?: return@mapNotNull null
            val rawPeriod = NoipaInputSanitizer.sanitizeText(
                obj.text("mensilitaRiferimento", "rata", "periodo", "dataPagamento", "dataEsigibilita"),
                60,
            )
            val year = obj.int("anno", "annoRif", "year")
                ?: ReferencePeriod.parse(rawPeriod)?.year
                ?: Regex("\\b(19|20)\\d{2}\\b").find(rawPeriod)?.value?.toIntOrNull()
                ?: 0
            val title = NoipaInputSanitizer.sanitizeText(
                obj.text("tipologiaEmissione", "descrizione", "causale", "titolo", "amministrazioneTitolarePagamento"),
                160,
            ).ifBlank { rawPeriod }
            val amount = obj.cents("importoNetto", "importo", "netto", "totale") ?: 0L
            val available = boolFlag(obj, "autodichiarazione", "disponibile", "flagAutodichiarazione") ?: true
            PaymentSelfDeclaration(
                id = id,
                year = year,
                periodLabel = rawPeriod,
                title = title,
                amountCents = amount,
                available = available,
            )
        }.distinctBy { it.id }
    }

    fun accountSecurity(
        securityPayload: JsonElement?,
        accessesPayload: JsonElement?,
    ): NoipaAccountSecurity? {
        val root = securityPayload as? JsonObject
        val nested = root?.obj("datiSicurezza") ?: root
        val emailValidated = root?.let { boolFlag(it, "mailValidata", "emailOk", "emailValidata") }
            ?: nested?.let { boolFlag(it, "mailValidata", "emailOk", "emailValidata") }
        val phoneValidated = root?.let { boolFlag(it, "telefonoValidato", "telefonoOk", "cellulareValidato") }
            ?: nested?.let { boolFlag(it, "telefonoValidato", "telefonoOk", "cellulareValidato") }
        val otpEnabled = root?.let { boolFlag(it, "otpValidato", "otpOk", "otp_enabled", "otpAbilitato") }
            ?: nested?.let { boolFlag(it, "otpValidato", "otpOk", "otp_enabled", "otpAbilitato") }
        val level = NoipaInputSanitizer.sanitizeText(
            root?.text("faseInnalzamentoSicurezza", "livelloSicurezza", "statoSicurezza")
                ?: nested?.text("faseInnalzamentoSicurezza", "livelloSicurezza", "statoSicurezza"),
            100,
        )
        val lastLogin = NoipaInputSanitizer.sanitizeText(
            nested?.text("dataUltimoLogin", "ultimoAccesso", "dataAccesso")
                ?: root?.text("dataUltimoLogin", "ultimoAccesso", "dataAccesso"),
            64,
        )
        val accesses = accessEvents(accessesPayload)
        val resolvedLastLogin = lastLogin.ifBlank { accesses.firstOrNull()?.timestamp.orEmpty() }
        val hasAny = emailValidated != null ||
            phoneValidated != null ||
            otpEnabled != null ||
            level.isNotBlank() ||
            resolvedLastLogin.isNotBlank() ||
            accesses.isNotEmpty()
        if (!hasAny) return null
        return NoipaAccountSecurity(
            emailValidated = emailValidated,
            phoneValidated = phoneValidated,
            otpEnabled = otpEnabled,
            securityLevel = level,
            lastLogin = resolvedLastLogin,
            recentAccesses = accesses,
        )
    }

    fun supportRequests(payload: JsonElement): List<NoipaSupportRequest> {
        val items = extractArray(payload, "list", "richieste", "items", "data")
        return items.take(MaxItems).mapIndexedNotNull { index, element ->
            val obj = element.asObject ?: return@mapIndexedNotNull null
            val id = obj.text("id", "idRichiesta", "idProtocol", "requestProtocol", "protocollo")
                ?.take(120)
                ?: "req-$index"
            val protocol = NoipaInputSanitizer.sanitizeText(
                obj.text("requestProtocol", "idProtocol", "protocollo", "numeroProtocollo"),
                80,
            )
            val date = NoipaInputSanitizer.sanitizeText(
                obj.text("date", "data", "dataRichiesta", "dataInserimento", "dataCreazione"),
                48,
            )
            val area = NoipaInputSanitizer.sanitizeText(
                obj.text("area", "descrizioneArea", "selectedArea", "amministrazione"),
                120,
            )
            val topic = NoipaInputSanitizer.sanitizeText(
                obj.text("tematica", "descrizioneTematica", "tipologia", "oggetto", "title"),
                160,
            )
            val status = NoipaInputSanitizer.sanitizeText(
                obj.text("statusRequestDesc", "stato", "descrizioneStato", "status"),
                80,
            )
            val summary = NoipaInputSanitizer.sanitizeText(
                stripHtml(obj.text("descrizione", "description", "messaggio", "testo", "note")),
                240,
            )
            val typeCode = NoipaInputSanitizer.sanitizeText(
                obj.text("tipologia", "tipoRichiesta", "type", "idTipologia", "codiceTipologia"),
                80,
            )
            val adminCode = NoipaInputSanitizer.sanitizeText(
                obj.text("codeAdministration", "codiceAmministrazione", "amministrazione", "adminDesc"),
                120,
            )
            val insuranceCompany = NoipaInputSanitizer.sanitizeText(obj.text("insuranceName"), 120)
            val insuranceContract = NoipaInputSanitizer.sanitizeText(
                obj.text("insuranceContractCode", "insuranceCodeContractFs"),
                64,
            )
            val insuranceAmount = obj.cents("insuranceTotalAmount") ?: 0L
            val ibanMasked = NoipaTaxonomyAndDelegationMapper.maskIban(obj.text("iban", "codiceIban"))
            if (protocol.isBlank() && topic.isBlank() && summary.isBlank() && insuranceCompany.isBlank()) {
                return@mapIndexedNotNull null
            }
            NoipaSupportRequest(
                id = id,
                protocol = protocol,
                date = date,
                area = area,
                topic = topic,
                status = status,
                summary = summary,
                typeCode = typeCode,
                administrationCode = adminCode,
                insuranceCompany = insuranceCompany,
                insuranceContractCode = insuranceContract,
                insuranceAmountCents = insuranceAmount,
                ibanMasked = ibanMasked,
            )
        }.distinctBy { it.id }
    }

    fun news(payload: JsonElement): List<NoipaNewsItem> {
        val items = extractArray(payload, "news", "list", "items", "contenuti", "dynamicContents")
        return items.take(MaxItems).mapIndexedNotNull { index, element ->
            val obj = element.asObject ?: return@mapIndexedNotNull null
            val title = NoipaInputSanitizer.sanitizeText(
                stripHtml(obj.text("titoloNews", "titolo", "title", "oggetto", "name")),
                180,
            )
            if (title.isBlank()) return@mapIndexedNotNull null
            val id = obj.text("id", "articleId", "contentId", "codice")?.take(120) ?: "news-$index"
            val date = NoipaInputSanitizer.sanitizeText(
                obj.text("data", "date", "dataPubblicazione", "publishDate", "displayDate"),
                48,
            )
            val summary = NoipaInputSanitizer.sanitizeText(
                stripHtml(obj.text("sommario", "abstract", "sottotitolo", "body", "descrizione", "description")),
                260,
            )
            NoipaNewsItem(id = id, title = title, date = date, summary = summary)
        }.distinctBy { it.id }
    }

    fun isSchoolMenuEnabled(payload: JsonElement): Boolean = when (payload) {
        is JsonArray -> payload.isNotEmpty()
        is JsonObject -> {
            val menus = payload.array("menu", "voci", "items", "list", "data", "aaData")
            when {
                menus != null -> menus.isNotEmpty()
                payload.isEmpty() -> false
                else -> true
            }
        }
        is JsonPrimitive -> payload.booleanOrNull ?: payload.contentOrNull.orEmpty().isNotBlank()
    }

    private fun accessEvents(payload: JsonElement?): List<NoipaAccessEvent> {
        if (payload == null || payload is JsonNull) return emptyList()
        val array = when (payload) {
            is JsonArray -> payload
            is JsonObject -> payload.array("list", "accessi", "ultimiAccessi", "items")
                ?: JsonArray(listOf(payload))
            else -> return emptyList()
        }
        return array.take(MaxItems).mapNotNull { element ->
            val obj = element.asObject ?: return@mapNotNull null
            val timestamp = NoipaInputSanitizer.sanitizeText(
                obj.text("data", "dataAccesso", "dataLogin", "dataUltimoLogin", "timestamp", "dataOra"),
                64,
            )
            val channel = NoipaInputSanitizer.sanitizeText(
                obj.text("authenticationDescription", "modalitaAccesso", "canale", "tipoAccesso", "provider"),
                80,
            )
            val outcome = NoipaInputSanitizer.sanitizeText(
                obj.text("esito", "stato", "outcome", "descrizioneEsito"),
                60,
            )
            val source = NoipaInputSanitizer.sanitizeText(
                obj.text("ip", "indirizzoIp", "dispositivo", "device", "userAgent"),
                80,
            )
            if (timestamp.isBlank() && channel.isBlank()) return@mapNotNull null
            NoipaAccessEvent(timestamp = timestamp, channel = channel, outcome = outcome, source = source)
        }
    }

    private fun extractArray(payload: JsonElement, vararg keys: String): List<JsonElement> = when (payload) {
        is JsonArray -> payload
        is JsonObject -> keys.firstNotNullOfOrNull { payload.array(it) }.orEmpty()
        else -> emptyList()
    }

    private fun boolFlag(obj: JsonObject, vararg keys: String): Boolean? {
        for (key in keys) {
            val prim = obj[key] as? JsonPrimitive ?: continue
            if (prim is JsonNull) continue
            prim.booleanOrNull?.let { return it }
            val text = prim.contentOrNull?.trim()?.uppercase() ?: continue
            when (text) {
                "TRUE", "S", "SI", "Y", "YES", "1", "VALIDATA", "VALIDATO", "ATTIVO", "ABILITATO" -> return true
                "FALSE", "N", "NO", "0", "NON VALIDATA", "DISATTIVO", "NON ABILITATO" -> return false
            }
        }
        return null
    }

    private fun stripHtml(raw: String?): String =
        raw.orEmpty()
            .replace(HtmlTag, " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
}
