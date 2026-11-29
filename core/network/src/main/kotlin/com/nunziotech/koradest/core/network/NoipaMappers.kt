package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import java.security.MessageDigest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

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

    private fun payslip(item: JsonObject, occurrences: MutableMap<String, Int>): RemotePayslip? {
        val remoteId = item.text("id") ?: return null
        val produced = item.text("dataProduzione")
        val period = ReferencePeriod.parse(item.text("mensilitaRiferimento")) ?: ReferencePeriod.parse(produced) ?: return null
        val net = item.cents("importoNetto") ?: return null
        val issueType = item.text("tipologiaEmissione").orEmpty()
        val administration = item.text("amministrazioneTitolarePagamento").orEmpty()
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
            ),
            remoteId,
        )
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
