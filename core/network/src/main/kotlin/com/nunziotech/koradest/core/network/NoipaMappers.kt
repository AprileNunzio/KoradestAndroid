package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import java.security.MessageDigest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal data class RemotePayslip(
    val payslip: Payslip,
    val remoteId: String,
)

internal data class RemoteCertificate(
    val certificate: TaxCertificate,
    val remoteId: String,
)

internal object NoipaMappers {

    private val TaxYears = 2000..2100
    private const val DigestBytes = 16
    private const val MaxMessageIds = 20

    fun profile(root: JsonObject, qualification: String): NoipaProfile? {
        val name = listOfNotNull(root.text("nome"), root.text("cognome")).joinToString(" ")
        if (name.isBlank()) return null
        return NoipaProfile(
            displayName = name,
            qualification = qualification,
            salaryBracket = "",
            paymentMethod = "",
            ibanLastFour = "",
        )
    }

    fun payslips(items: JsonArray): List<RemotePayslip> {
        val occurrences = HashMap<String, Int>()
        return items.mapNotNull { element -> element.asObject?.let { payslip(it, occurrences) } }
    }

    fun payslipYears(payload: JsonElement): List<Int> {
        val array = when (payload) {
            is JsonArray -> payload
            is JsonObject -> payload.array("list", "anni", "years") ?: return emptyList()
            else -> return emptyList()
        }
        return array.mapNotNull { element ->
            when (element) {
                is JsonPrimitive -> element.contentOrNull?.trim()?.toIntOrNull()
                is JsonObject -> element.int("anno", "year", "value", "label", "descrizione")
                else -> null
            }?.takeIf(NoipaInputSanitizer::isValidYear)
        }.distinct().sortedDescending()
    }

    private fun payslip(item: JsonObject, occurrences: MutableMap<String, Int>): RemotePayslip? {
        val remoteId = item.text("id") ?: return null
        val produced = item.text("dataProduzione")
        val period = ReferencePeriod.parse(item.text("mensilitaRiferimento")) ?: ReferencePeriod.parse(produced) ?: return null
        val net = item.cents("importoNetto") ?: 0L
        val issueType = NoipaInputSanitizer.sanitizeText(item.text("tipologiaEmissione"), 120)
        val administration = NoipaInputSanitizer.sanitizeText(item.text("amministrazioneTitolarePagamento"), 160)
        val messageSummary = extractMessageSummary(item)
        val messageIds = extractMessageIds(item)
        val key = stableId(
            "payslip",
            listOf(period.toString(), produced.orEmpty(), issueType, administration, net.toString()),
            occurrences,
        )
        return RemotePayslip(
            Payslip(
                id = key,
                indexName = item.text("index").orEmpty(),
                referenceMonth = period,
                netCents = net,
                grossCents = net,
                deductionsCents = 0L,
                issueType = issueType,
                administration = administration,
                producedOn = parseDate(produced),
                payableOn = parseDate(item.text("dataEsigibilita")),
                earnings = emptyList(),
                deductions = emptyList(),
                pdfStored = false,
                messageSummary = messageSummary,
                messageIds = messageIds,
            ),
            remoteId,
        )
    }

    private fun extractMessageSummary(item: JsonObject): String {
        val raw = item["messaggi"] ?: item["messaggio"] ?: return ""
        val joined = when (raw) {
            is JsonPrimitive -> raw.contentOrNull.orEmpty()
            is JsonArray -> raw.mapNotNull { entry ->
                when (entry) {
                    is JsonPrimitive -> entry.contentOrNull
                    is JsonObject -> entry.text("testo", "messaggio", "descrizione", "titolo")
                    else -> null
                }
            }.joinToString("\n")
            else -> ""
        }
        return NoipaInputSanitizer.sanitizeText(joined, 300)
            .takeUnless { it.equals("null", ignoreCase = true) || it.equals("false", ignoreCase = true) }
            .orEmpty()
    }

    private fun extractMessageIds(item: JsonObject): List<String> {
        val raw = item["idMessaggiList"] ?: item["idMessaggi"] ?: item["listaMessaggi"] ?: return emptyList()
        val candidates = when (raw) {
            is JsonArray -> raw.mapNotNull { element ->
                when (element) {
                    is JsonPrimitive -> element.contentOrNull
                    is JsonObject -> element.text("idMessaggio", "id", "codice")
                    else -> null
                }
            }
            is JsonPrimitive -> raw.contentOrNull.orEmpty().split(',')
            else -> emptyList()
        }
        return candidates
            .map { it.trim() }
            .filter {
                it.isNotEmpty() &&
                    !it.equals("null", ignoreCase = true) &&
                    NoipaInputSanitizer.isValidRemoteId(it)
            }
            .distinct()
            .take(MaxMessageIds)
    }

    fun certificates(items: JsonArray): List<RemoteCertificate> {
        val occurrences = HashMap<String, Int>()
        return items.mapNotNull { element -> element.asObject?.let { certificate(it, occurrences) } }
    }

    private fun certificate(item: JsonObject, occurrences: MutableMap<String, Int>): RemoteCertificate? {
        val remoteId = item.text("id") ?: return null
        val taxYear = item.int("annoRif")?.takeIf { it in TaxYears } ?: return null
        val key = stableId(
            "cu",
            listOf(taxYear.toString()) +
                listOf("codAmmTitolarePagamento", "iscrizione", "progressivo", "nomeFile").map { item.text(it).orEmpty() },
            occurrences,
        )
        return RemoteCertificate(
            TaxCertificate(
                id = key,
                taxYear = taxYear,
                certificationYear = taxYear + 1,
                employmentIncomeCents = 0L,
                irpefWithheldCents = 0L,
                regionalSurtaxCents = 0L,
                municipalSurtaxCents = 0L,
                municipalAdvanceCents = 0L,
                integrativeTreatmentCents = 0L,
                severanceCents = 0L,
            ),
            remoteId,
        )
    }

    private fun stableId(prefix: String, parts: List<String>, occurrences: MutableMap<String, Int>): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(parts.joinToString("|").toByteArray(Charsets.UTF_8))
            .take(DigestBytes)
            .joinToString("") { "%02x".format(it) }
        val occurrence = (occurrences[digest] ?: 0) + 1
        occurrences[digest] = occurrence
        return "$prefix-$digest-$occurrence"
    }
}
