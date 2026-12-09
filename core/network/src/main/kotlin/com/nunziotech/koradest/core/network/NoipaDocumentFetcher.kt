package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.map
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

internal class NoipaDocumentFetcher(
    private val getSpa: suspend (String) -> Outcome<JsonElement>,
    private val postSpa: suspend (String, String, List<Pair<String, String>>) -> Outcome<JsonElement>,
    private val downloadSpaPdf: suspend (String, List<Pair<String, String>>) -> Outcome<ByteArray>,
) {

    suspend fun payslips(): Outcome<List<Payslip>> =
        remotePayslips().map { items -> items.map { it.payslip } }

    suspend fun payslipYears(): Outcome<List<Int>> {
        val getOutcome = getSpa("getCedolinoSelectAnno")
        val resolved = if (getOutcome is Outcome.Failure && getOutcome.error is AppError.Server) {
            postSpa("getCedolinoSelectAnno", "", emptyList())
        } else {
            getOutcome
        }
        return resolved.map(NoipaMappers::payslipYears)
    }

    suspend fun payslipsByYear(year: Int): Outcome<List<Payslip>> =
        remotePayslipsByYear(year).map { items -> items.map { it.payslip } }

    suspend fun certificates(): Outcome<List<TaxCertificate>> =
        remoteCertificates().map { items -> items.map { it.certificate } }

    suspend fun payslipPdf(payslipId: String): Outcome<ByteArray> =
        resolveRemotePayslip(payslipId, yearHint = null) { match ->
            downloadSpaPdf(
                "downloadPDFCedolino",
                listOf("indexName" to match.payslip.indexName, "idCedolino" to match.remoteId),
            )
        }

    suspend fun payslipPdfForYear(payslipId: String, year: Int): Outcome<ByteArray> =
        resolveRemotePayslip(payslipId, yearHint = year) { match ->
            downloadSpaPdf(
                "downloadPDFCedolino",
                listOf("indexName" to match.payslip.indexName, "idCedolino" to match.remoteId),
            )
        }

    suspend fun payslipMessagePdf(
        payslipId: String,
        messageId: String,
        yearHint: Int?,
    ): Outcome<ByteArray> {
        if (!NoipaInputSanitizer.isValidRemoteId(messageId)) {
            return Outcome.Failure(AppError.Validation("messageId"))
        }
        return resolveRemotePayslip(payslipId, yearHint = yearHint) { match ->
            val resolvedMessageId = match.payslip.messageIds.firstOrNull { it == messageId } ?: messageId
            downloadSpaPdf(
                "downloadPDFMessaggioCedolino",
                listOf("idCedolino" to match.remoteId, "idMessaggio" to resolvedMessageId),
            )
        }
    }

    suspend fun certificatePdf(certificateId: String): Outcome<ByteArray> =
        when (val listed = remoteCertificates()) {
            is Outcome.Failure -> listed
            is Outcome.Success -> listed.value.firstOrNull { it.certificate.id == certificateId }?.let { match ->
                downloadSpaPdf("downloadCuFile", listOf("idCu" to match.remoteId))
            } ?: Outcome.Failure(AppError.Unavailable)
        }

    private suspend fun remotePayslips(): Outcome<List<RemotePayslip>> =
        when (val outcome = postSpa("getUltimiCedolini", "", listOf("numeroCedolini" to PayslipCount.toString()))) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> listOrEmpty(outcome.value)
                ?.let { items -> NoipaMappers.payslips(items).takeIf { it.isNotEmpty() || items.isEmpty() } }
                ?.let { Outcome.Success(it) }
                ?: Outcome.Failure(AppError.Parsing)
        }

    private suspend fun remotePayslipsByYear(year: Int): Outcome<List<RemotePayslip>> {
        if (!NoipaInputSanitizer.isValidYear(year)) return Outcome.Failure(AppError.Validation("year"))
        val collected = ArrayList<RemotePayslip>()
        var page = 1
        while (page <= MaxPayslipPages) {
            val body = payslipsByYearRequest(year, page)
            val outcome = postSpa("searchCedoliniByFilters", body, emptyList())
            when (outcome) {
                is Outcome.Failure -> return if (collected.isEmpty()) outcome else Outcome.Success(collected)
                is Outcome.Success -> {
                    val parsed = parsePagedPayslips(outcome.value) ?: return Outcome.Failure(AppError.Parsing)
                    val batch = parsed.items
                    collected += batch
                    if (batch.isEmpty() || collected.size >= parsed.totalItems || batch.size < PayslipPageSize) {
                        break
                    }
                    page++
                }
            }
        }
        return Outcome.Success(collected)
    }

    private fun parsePagedPayslips(payload: JsonElement): PagedRemotePayslips? {
        if (payload is JsonNull) return PagedRemotePayslips(emptyList(), 0)
        val obj = payload as? JsonObject ?: return null
        val total = obj.int("totalItems") ?: 0
        val list = obj["list"]?.let(::listOrEmpty) ?: JsonArray(emptyList())
        return PagedRemotePayslips(NoipaMappers.payslips(list), total)
    }

    private suspend fun remoteCertificates(): Outcome<List<RemoteCertificate>> {
        val primary = when (val outcome = postSpa("searchCuByFilters", CertificatesRequest, emptyList())) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> {
                val payload = outcome.value
                val list = if (payload is JsonNull) payload else (payload as? JsonObject)?.get("list")
                list?.let(::listOrEmpty)
                    ?.let { items -> NoipaMappers.certificates(items).takeIf { it.isNotEmpty() || items.isEmpty() } }
                    ?.let { Outcome.Success(it) }
                    ?: Outcome.Failure(AppError.Parsing)
            }
        }
        val shouldFallback = when (primary) {
            is Outcome.Failure -> primary.error != AppError.Unauthorized && primary.error != AppError.Network
            is Outcome.Success -> primary.value.isEmpty()
        }
        if (!shouldFallback) return primary
        val recent = when (val outcome = getSpa("getCuUltimiAnni")) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> {
                val payload = outcome.value
                val list = if (payload is JsonObject) payload["list"] ?: payload else payload
                listOrEmpty(list)?.let { Outcome.Success(NoipaMappers.certificates(it)) }
                    ?: Outcome.Failure(AppError.Parsing)
            }
        }
        return when (recent) {
            is Outcome.Success -> if (recent.value.isNotEmpty() || primary is Outcome.Failure) recent else primary
            is Outcome.Failure -> if (recent.error == AppError.Unauthorized) recent else primary
        }
    }

    private suspend fun resolveRemotePayslip(
        payslipId: String,
        yearHint: Int?,
        download: suspend (RemotePayslip) -> Outcome<ByteArray>,
    ): Outcome<ByteArray> {
        repeat(ListAttempts) {
            when (val listed = remotePayslips()) {
                is Outcome.Failure -> return listed
                is Outcome.Success -> listed.value.firstOrNull { it.payslip.id == payslipId }?.let { match ->
                    return download(match)
                }
            }
        }
        if (yearHint != null && NoipaInputSanitizer.isValidYear(yearHint)) {
            when (val byYear = remotePayslipsByYear(yearHint)) {
                is Outcome.Failure -> return byYear
                is Outcome.Success -> byYear.value.firstOrNull { it.payslip.id == payslipId }?.let { match ->
                    return download(match)
                }
            }
        }
        return Outcome.Failure(AppError.Unavailable)
    }

    private fun listOrEmpty(element: JsonElement): JsonArray? =
        if (element is JsonNull) JsonArray(emptyList()) else element as? JsonArray

    private fun payslipsByYearRequest(year: Int, page: Int): String =
        """{"list":null,"currentPage":$page,"elementForPage":$PayslipPageSize,"maxElements":0,"searchFilters":{"listaCedolini":[],"anno":$year}}"""

    private data class PagedRemotePayslips(
        val items: List<RemotePayslip>,
        val totalItems: Int,
    )

    private companion object {
        const val ListAttempts = 4
        const val PayslipCount = 500
        const val PayslipPageSize = 50
        const val MaxPayslipPages = 10
        const val CertificatesRequest =
            """{"list":[],"currentPage":1,"elementForPage":50,"maxElements":0,"searchFilters":{"listaCu":[]}}"""
    }
}
