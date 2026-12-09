package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.SeveranceDetail
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.getOrNull
import com.nunziotech.koradest.core.model.map
import java.io.IOException
import java.time.Clock
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

class OkHttpNoipaApi(
    private val client: OkHttpClient,
    private val sessions: NoipaSessionStore,
    private val baseUrl: HttpUrl = DefaultBaseUrl.toHttpUrl(),
    private val schoolBaseUrl: String = DefaultSchoolBaseUrl,
    private val clock: Clock = Clock.systemUTC(),
) : NoipaApi {

    override suspend fun isSessionAlive(): Outcome<Boolean> =
        when (val outcome = getService("isSessionAlive") { it }) {
            is Outcome.Success -> Outcome.Success(true)
            is Outcome.Failure -> if (outcome.error == AppError.Unauthorized) Outcome.Success(false) else outcome
        }

    override suspend fun profile(): Outcome<NoipaProfile?> = coroutineScope {
        val identity = async { getService("getProfiloUtente") { it as? JsonObject } }
        val employment = async { getService("getAllRapportoLavoro") { NoipaRecordMapper.employment(it) } }
        val qualification = (employment.await() as? Outcome.Success)?.value.orEmpty()
            .firstNotNullOfOrNull { record -> record.fields.firstOrNull { it.key == NoipaFieldKey.QUALIFICATION }?.value }
            .orEmpty()
        when (val outcome = identity.await()) {
            is Outcome.Failure -> outcome
            is Outcome.Success -> NoipaMappers.profile(outcome.value, qualification)
                ?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Parsing)
        }
    }

    override suspend fun payslips(): Outcome<List<Payslip>> =
        remotePayslips().map { items -> items.map { it.payslip } }

    override suspend fun payslipYears(): Outcome<List<Int>> {
        val getOutcome = getService("getCedolinoSelectAnno") { NoipaMappers.payslipYears(it) }
        return if (getOutcome is Outcome.Failure && getOutcome.error is AppError.Server) {
            postService("getCedolinoSelectAnno", "") { NoipaMappers.payslipYears(it) }
        } else {
            getOutcome
        }
    }

    override suspend fun payslipsByYear(year: Int): Outcome<List<Payslip>> =
        remotePayslipsByYear(year).map { items -> items.map { it.payslip } }

    override suspend fun certificates(): Outcome<List<TaxCertificate>> =
        remoteCertificates().map { items -> items.map { it.certificate } }

    private suspend fun remotePayslips(): Outcome<List<RemotePayslip>> =
        postService("getUltimiCedolini", "", "numeroCedolini" to PayslipCount.toString()) { payload ->
            listOrEmpty(payload)?.let { items -> NoipaMappers.payslips(items).takeIf { it.isNotEmpty() || items.isEmpty() } }
        }

    private suspend fun remotePayslipsByYear(year: Int): Outcome<List<RemotePayslip>> {
        if (!NoipaInputSanitizer.isValidYear(year)) return Outcome.Failure(AppError.Validation("year"))
        val collected = ArrayList<RemotePayslip>()
        var page = 1
        while (page <= MaxPayslipPages) {
            val body = payslipsByYearRequest(year, page)
            val outcome = postService("searchCedoliniByFilters", body) { payload ->
                if (payload is JsonNull) {
                    PagedRemotePayslips(emptyList(), 0)
                } else {
                    val obj = payload as? JsonObject ?: return@postService null
                    val total = obj.int("totalItems") ?: 0
                    val list = obj["list"]?.let(::listOrEmpty) ?: JsonArray(emptyList())
                    val mapped = NoipaMappers.payslips(list)
                    PagedRemotePayslips(mapped, total)
                }
            }
            when (outcome) {
                is Outcome.Failure -> return if (collected.isEmpty()) outcome else Outcome.Success(collected)
                is Outcome.Success -> {
                    val batch = outcome.value.items
                    collected += batch
                    if (batch.isEmpty() || collected.size >= outcome.value.totalItems || batch.size < PayslipPageSize) {
                        break
                    }
                    page++
                }
            }
        }
        return Outcome.Success(collected)
    }

    private suspend fun remoteCertificates(): Outcome<List<RemoteCertificate>> =
        postService("searchCuByFilters", CertificatesRequest) { payload ->
            val list = if (payload is JsonNull) payload else (payload as? JsonObject)?.get("list")
            list?.let(::listOrEmpty)?.let { items ->
                NoipaMappers.certificates(items).takeIf { it.isNotEmpty() || items.isEmpty() }
            }
        }

    override suspend fun personalRecords(): Outcome<List<NoipaRecord>> = coroutineScope {
        val results = listOf(
            async { getService("getProfiloUtente") { NoipaRecordMapper.identity(it) } },
            async { getService("getAllRapportoLavoro") { NoipaRecordMapper.employment(it) } },
            async { getService("getReadResidenzaDomicilio") { NoipaRecordMapper.addresses(it) } },
            async { getService("getDatiUtente") { NoipaRecordMapper.contacts(it) } },
            async { getService("getAndamentoRitenuteUltimiAnni") { NoipaRecordMapper.withholdings(it) } },
        ).awaitAll()
        val failures = results.filterIsInstance<Outcome.Failure>()
        val unauthorized = failures.firstOrNull { it.error == AppError.Unauthorized }
        when {
            unauthorized != null -> unauthorized
            failures.size == results.size -> failures.first()
            else -> Outcome.Success(results.flatMap { it.getOrNull().orEmpty() })
        }
    }

    override suspend fun salaryHistory(): Outcome<List<AnnualSalary>> {
        val summary = postService("getRiepilogoPagamentiAnnoInCorso", "") { it }
        if (summary is Outcome.Failure && summary.error != AppError.Unavailable) return summary
        val current = summary.getOrNull()?.let(AnnualSalaryMapper::summary)
        val base = when (val breakdown = getService("getRipartizioneLordaAnnua") { it }) {
            is Outcome.Failure -> current?.let { listOf(it) } ?: return breakdown
            is Outcome.Success -> {
                val previous = AnnualSalaryMapper.breakdowns(breakdown.value).filterNot { it.year == current?.year }
                (listOfNotNull(current) + previous).sortedByDescending { it.year }
            }
        }
        val trend = postService("getAndamentoRetribuzioneAnnua", TrendRequest) { it }
        if (trend is Outcome.Failure && trend.error == AppError.Unauthorized) return trend
        val trends = trend.getOrNull()?.let(AnnualSalaryMapper::monthlyTrends).orEmpty()
        return Outcome.Success(AnnualSalaryMapper.mergeTrends(base, trends))
    }

    override suspend fun schoolHistory(years: List<Int>): Outcome<List<SchoolPayrollRow>> {
        if (!years.all(SchoolPayrollRequests::isValidYear)) return Outcome.Failure(AppError.Validation("year"))
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val taxCode = when (val resolved = resolveTaxCode()) {
            is Outcome.Failure -> return resolved
            is Outcome.Success -> resolved.value
        }
        val session = SchoolSession(cookies)
        val results = ArrayList<Outcome<List<SchoolPayrollRow>>>()
        for (section in SchoolPayrollSection.entries) {
            for (year in years) {
                var outcome = schoolRows(section, year, taxCode, session)
                if (session.consumeRenewal() && outcome.getOrNull()?.isEmpty() == true) {
                    outcome = schoolRows(section, year, taxCode, session)
                }
                if (outcome is Outcome.Failure && outcome.error == AppError.Unauthorized) return outcome
                results += outcome
            }
        }
        val failures = results.filterIsInstance<Outcome.Failure>()
        return if (results.isNotEmpty() && failures.size == results.size) {
            failures.first()
        } else {
            Outcome.Success(results.flatMap { it.getOrNull().orEmpty() })
        }
    }

    private suspend fun schoolRows(
        section: SchoolPayrollSection,
        year: Int,
        taxCode: String,
        session: SchoolSession,
    ): Outcome<List<SchoolPayrollRow>> {
        val url = SchoolPayrollRequests.url(section, year, taxCode, clock.millis(), schoolBaseUrl)
        return schoolCall(url, SchoolPayrollRequests.referrer(section), session) { body ->
            SchoolPayrollParser.parse(section, body)?.map { it.copy(year = year) }
        }
    }

    private val paymentFetcher = SchoolPaymentFetcher(
        sessions = sessions,
        schoolBaseUrl = schoolBaseUrl,
        clock = clock,
        resolveTaxCode = ::resolveTaxCode,
        fetchRows = ::schoolRows,
        callSchool = { url, referrer, session -> schoolCall(url, referrer, session) { it } },
    )

    override suspend fun paymentDetails(references: List<PaymentReference>): Outcome<List<PaymentDetail>> =
        paymentFetcher.paymentDetails(references)

    override suspend fun paymentOrderSummaries(references: List<PaymentReference>): Outcome<List<PaymentDetail>> =
        paymentFetcher.paymentOrderSummaries(references)

    override suspend fun installmentDetail(
        periodKey: String,
        detailRef: List<String>,
    ): Outcome<InstallmentDetail?> = paymentFetcher.installmentDetail(periodKey, detailRef)

    override suspend fun contractDetail(contractId: String): Outcome<ContractDetail?> =
        paymentFetcher.contractDetail(contractId)

    override suspend fun severanceDetail(tfrId: String): Outcome<SeveranceDetail?> =
        paymentFetcher.severanceDetail(tfrId)

    private suspend fun <T> schoolCall(
        url: HttpUrl,
        referrer: String,
        session: SchoolSession,
        parse: (JsonElement) -> T?,
    ): Outcome<T> {
        val request = Request.Builder()
            .url(url)
            .header("Cookie", session.header)
            .header("Accept", "application/json, text/plain, */*")
            .header("Referer", referrer)
            .header("Origin", SchoolPayrollRequests.Origin)
            .build()
        return execute(request, onResponse = { session.absorb(it.headers("Set-Cookie")) }) { response ->
            parseBody(response, parse)
        }
    }

    private suspend fun resolveTaxCode(): Outcome<String> =
        getService("getProfiloUtente") { payload ->
            val profile = payload as? JsonObject
            listOfNotNull(profile?.text("codiceFiscale"), profile?.text("username"))
                .map { it.uppercase() }
                .firstOrNull(SchoolPayrollRequests::isValidTaxCode)
        }

    override suspend fun payslipPdf(payslipId: String): Outcome<ByteArray> =
        resolveRemotePayslip(payslipId, yearHint = null) { match ->
            downloadPdf(
                "downloadPDFCedolino",
                "indexName" to match.payslip.indexName,
                "idCedolino" to match.remoteId,
            )
        }

    override suspend fun payslipPdfForYear(payslipId: String, year: Int): Outcome<ByteArray> =
        resolveRemotePayslip(payslipId, yearHint = year) { match ->
            downloadPdf(
                "downloadPDFCedolino",
                "indexName" to match.payslip.indexName,
                "idCedolino" to match.remoteId,
            )
        }

    override suspend fun payslipMessagePdf(
        payslipId: String,
        messageId: String,
        yearHint: Int?,
    ): Outcome<ByteArray> {
        if (!NoipaInputSanitizer.isValidRemoteId(messageId)) {
            return Outcome.Failure(AppError.Validation("messageId"))
        }
        return resolveRemotePayslip(payslipId, yearHint = yearHint) { match ->
            val resolvedMessageId = match.payslip.messageIds.firstOrNull { it == messageId } ?: messageId
            downloadPdf(
                "downloadPDFMessaggioCedolino",
                "idCedolino" to match.remoteId,
                "idMessaggio" to resolvedMessageId,
            )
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

    override suspend fun certificatePdf(certificateId: String): Outcome<ByteArray> =
        when (val listed = remoteCertificates()) {
            is Outcome.Failure -> listed
            is Outcome.Success -> listed.value.firstOrNull { it.certificate.id == certificateId }?.let { match ->
                downloadPdf("downloadCuFile", "idCu" to match.remoteId)
            } ?: Outcome.Failure(AppError.Unavailable)
        }

    private suspend fun downloadPdf(path: String, vararg query: Pair<String, String>): Outcome<ByteArray> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val request = serviceRequest(path, cookies, query.toList())
            .header("Accept", "application/pdf")
            .post(ByteArray(0).toRequestBody(JsonMediaType))
            .build()
        return execute(request) { response ->
            val bytes = response.readBounded(MaxPdfBytes)
            when {
                bytes == null || bytes.size < MinPdfBytes -> Outcome.Failure(AppError.Parsing)
                !bytes.startsWith(PdfMagic) -> Outcome.Failure(AppError.Parsing)
                else -> Outcome.Success(bytes)
            }
        }
    }

    private fun serviceRequest(path: String, cookies: String, query: List<Pair<String, String>>): Request.Builder {
        val url = baseUrl.newBuilder().addPathSegment(path).apply { query.forEach { addQueryParameter(it.first, it.second) } }.build()
        return Request.Builder()
            .url(url)
            .header("Cookie", cookies)
            .header("Origin", SchoolPayrollRequests.Origin)
            .header("Referer", SpaReferrer)
    }

    private suspend fun <T> getService(path: String, parse: (JsonElement) -> T?): Outcome<T> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val request = serviceRequest(path, cookies, emptyList()).header("Accept", "application/json").build()
        return execute(request) { response -> parseService(response, parse) }
    }

    private suspend fun <T> postService(
        path: String,
        payload: String,
        vararg query: Pair<String, String>,
        parse: (JsonElement) -> T?,
    ): Outcome<T> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val request = serviceRequest(path, cookies, query.toList())
            .header("Accept", "application/json")
            .post(payload.toByteArray(Charsets.UTF_8).toRequestBody(JsonMediaType))
            .build()
        return execute(request) { response -> parseService(response, parse) }
    }

    private fun <T> parseService(response: Response, parse: (JsonElement) -> T?): Outcome<T> =
        parseBody(response) { it }.let { body ->
            when (body) {
                is Outcome.Failure -> body
                is Outcome.Success -> unwrap(body.value, parse)
            }
        }

    private fun <T> unwrap(body: JsonElement, parse: (JsonElement) -> T?): Outcome<T> {
        val envelope = body as? JsonObject
        return when (envelope?.text("esito")) {
            "true" -> try {
                parse(envelope["extraParams"] ?: JsonNull)?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Parsing)
            } catch (_: ArithmeticException) {
                Outcome.Failure(AppError.Parsing)
            }
            "false" -> Outcome.Failure(AppError.Unavailable)
            else -> Outcome.Failure(AppError.Parsing)
        }
    }

    private fun <T> parseBody(response: Response, parse: (JsonElement) -> T?): Outcome<T> {
        val contentType = response.header("Content-Type").orEmpty()
        val bytes = response.readBounded(MaxJsonBytes) ?: return Outcome.Failure(AppError.Parsing)
        val text = bytes.toString(Charsets.UTF_8)
        val markup = contentType.contains("html", ignoreCase = true)
        if (markup && text.trimStart().firstOrNull() !in JsonStarts) return Outcome.Failure(AppError.Unauthorized)
        return try {
            val element = Json.parseToJsonElement(text)
            parse(element)?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Parsing)
        } catch (_: SerializationException) {
            Outcome.Failure(AppError.Parsing)
        } catch (_: IllegalArgumentException) {
            Outcome.Failure(AppError.Parsing)
        }
    }

    private suspend fun <T> execute(
        request: Request,
        onResponse: (Response) -> Unit = {},
        handle: (Response) -> Outcome<T>,
    ): Outcome<T> =
        try {
            client.newCall(request).await().use { response ->
                onResponse(response)
                when {
                    response.code == 401 || response.code == 403 -> Outcome.Failure(AppError.Unauthorized)
                    response.isRedirect -> Outcome.Failure(AppError.Unauthorized)
                    !response.isSuccessful -> Outcome.Failure(AppError.Server(response.code))
                    else -> handle(response)
                }
            }
        } catch (_: IOException) {
            Outcome.Failure(AppError.Network)
        }

    private fun listOrEmpty(element: JsonElement): JsonArray? =
        if (element is JsonNull) JsonArray(emptyList()) else element as? JsonArray

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    private fun payslipsByYearRequest(year: Int, page: Int): String =
        """{"list":null,"currentPage":$page,"elementForPage":$PayslipPageSize,"maxElements":0,"searchFilters":{"listaCedolini":[],"anno":$year}}"""

    private data class PagedRemotePayslips(
        val items: List<RemotePayslip>,
        val totalItems: Int,
    )

    companion object {
        const val DefaultBaseUrl = "https://noipa.mef.gov.it/spa/services/"
        private const val SpaReferrer = "https://noipa.mef.gov.it/spa/"
        const val DefaultSchoolBaseUrl = "https://noipa.mef.gov.it/MonitoraggioContrattiScuola/"
        private const val ListAttempts = 4
        private val JsonStarts = setOf('{', '[')
        private const val PayslipCount = 500
        private const val PayslipPageSize = 50
        private const val MaxPayslipPages = 10
        private const val MaxJsonBytes = 5L * 1024 * 1024
        private const val MaxPdfBytes = 20L * 1024 * 1024
        private const val MinPdfBytes = 64
        private val PdfMagic = "%PDF-".toByteArray(Charsets.US_ASCII)
        private val JsonMediaType = "application/json".toMediaType()
        private const val TrendRequest = """{"anno":""}"""
        private const val CertificatesRequest =
            """{"list":[],"currentPage":1,"elementForPage":50,"maxElements":0,"searchFilters":{"listaCu":[]}}"""
    }
}
