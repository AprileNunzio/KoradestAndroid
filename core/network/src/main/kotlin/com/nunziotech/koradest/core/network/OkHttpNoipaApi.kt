package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.NoipaAccountSecurity
import com.nunziotech.koradest.core.model.NoipaCollectingContract
import com.nunziotech.koradest.core.model.NoipaDelegationItem
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaFiscalYearInfo
import com.nunziotech.koradest.core.model.NoipaNewsItem
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaSupportRequest
import com.nunziotech.koradest.core.model.NoipaSupportTaxonomy
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.SeveranceDetail
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.getOrNull
import java.io.IOException
import java.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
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

    private val documentFetcher = NoipaDocumentFetcher(
        getSpa = { path -> getService(path) { it } },
        postSpa = { path, body, query -> postService(path, body, *query.toTypedArray()) { it } },
        downloadSpaPdf = { path, query -> downloadPdf(path, *query.toTypedArray()) },
    )

    private val paymentFetcher = SchoolPaymentFetcher(
        sessions = sessions,
        schoolBaseUrl = schoolBaseUrl,
        clock = clock,
        resolveTaxCode = ::resolveTaxCode,
        fetchRows = ::schoolRows,
        callSchool = { url, referrer, session -> schoolCall(url, referrer, session) { it } },
    )

    private val extrasFetcher = NoipaExtrasFetcher(
        baseUrl = baseUrl,
        schoolBaseUrl = schoolBaseUrl,
        sessions = sessions,
        getSpa = { path -> getService(path) { it } },
        postSpa = { path, body, query -> postService(path, body, *query.toTypedArray()) { it } },
        getAtUrl = { url -> getAbsoluteService(url) { it } },
        downloadSpaPdf = { path, query -> downloadPdf(path, *query.toTypedArray()) },
        callSchool = { url, referrer, session -> schoolCall(url, referrer, session) { it } },
    )

    override suspend fun isSessionAlive(): Outcome<Boolean> =
        when (val outcome = getService("isSessionAlive") { it }) {
            is Outcome.Success -> Outcome.Success(true)
            is Outcome.Failure -> if (outcome.error == AppError.Unauthorized) Outcome.Success(false) else outcome
        }

    override suspend fun isSchoolModuleEnabled(): Outcome<Boolean> = extrasFetcher.isSchoolModuleEnabled()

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

    override suspend fun payslips(): Outcome<List<Payslip>> = documentFetcher.payslips()

    override suspend fun payslipYears(): Outcome<List<Int>> = documentFetcher.payslipYears()

    override suspend fun payslipsByYear(year: Int): Outcome<List<Payslip>> = documentFetcher.payslipsByYear(year)

    override suspend fun certificates(): Outcome<List<TaxCertificate>> = documentFetcher.certificates()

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
        val withTrends = AnnualSalaryMapper.mergeTrends(base, trends)
        val withholdings = extrasFetcher.withholdingDistribution()
        if (withholdings is Outcome.Failure && withholdings.error == AppError.Unauthorized) return withholdings
        return Outcome.Success(
            AnnualSalaryMapper.mergeWithholdingDistribution(withTrends, withholdings.getOrNull().orEmpty()),
        )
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

    override suspend fun paymentSelfDeclarations(): Outcome<List<PaymentSelfDeclaration>> =
        extrasFetcher.paymentSelfDeclarations()

    override suspend fun paymentSelfDeclarationPdf(declarationId: String): Outcome<ByteArray> =
        extrasFetcher.paymentSelfDeclarationPdf(declarationId)

    override suspend fun accountSecurity(): Outcome<NoipaAccountSecurity?> = extrasFetcher.accountSecurity()

    override suspend fun supportRequests(): Outcome<List<NoipaSupportRequest>> = extrasFetcher.supportRequests()

    override suspend fun supportTaxonomy(): Outcome<NoipaSupportTaxonomy> = extrasFetcher.supportTaxonomy()

    override suspend fun noipaNews(): Outcome<List<NoipaNewsItem>> = extrasFetcher.noipaNews()

    override suspend fun fiscalYearInfo(): Outcome<NoipaFiscalYearInfo?> = extrasFetcher.fiscalYearInfo()

    override suspend fun collectingContracts(): Outcome<List<NoipaCollectingContract>> =
        extrasFetcher.collectingContracts()

    override suspend fun delegations(): Outcome<List<NoipaDelegationItem>> = extrasFetcher.delegations()

    override suspend fun payslipPdf(payslipId: String): Outcome<ByteArray> = documentFetcher.payslipPdf(payslipId)

    override suspend fun payslipPdfForYear(payslipId: String, year: Int): Outcome<ByteArray> =
        documentFetcher.payslipPdfForYear(payslipId, year)

    override suspend fun payslipMessagePdf(
        payslipId: String,
        messageId: String,
        yearHint: Int?,
    ): Outcome<ByteArray> = documentFetcher.payslipMessagePdf(payslipId, messageId, yearHint)

    override suspend fun certificatePdf(certificateId: String): Outcome<ByteArray> =
        documentFetcher.certificatePdf(certificateId)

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

    private suspend fun downloadPdf(path: String, vararg query: Pair<String, String>): Outcome<ByteArray> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val request = serviceRequest(path, cookies, query.toList())
            .header("Accept", "application/pdf")
            .post(ByteArray(0).toRequestBody(JsonMediaType))
            .build()
        return execute(request) { response ->
            val contentType = response.header("Content-Type").orEmpty()
            val bytes = response.readBounded(MaxPdfBytes) ?: return@execute Outcome.Failure(AppError.Parsing)
            if (contentType.contains("html", ignoreCase = true)) {
                return@execute Outcome.Failure(AppError.Unauthorized)
            }
            if (bytes.size < MinPdfBytes || bytes.looksLikeHtmlPrefix()) {
                return@execute Outcome.Failure(AppError.Parsing)
            }
            val offset = bytes.indexOfMagic(PdfMagic, PdfMagicSearchWindow)
            when {
                offset < 0 -> Outcome.Failure(AppError.Parsing)
                offset == 0 -> Outcome.Success(bytes)
                else -> {
                    val normalized = bytes.copyOfRange(offset, bytes.size)
                    if (normalized.size < MinPdfBytes) Outcome.Failure(AppError.Parsing) else Outcome.Success(normalized)
                }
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

    private suspend fun <T> getAbsoluteService(url: HttpUrl, parse: (JsonElement) -> T?): Outcome<T> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val request = Request.Builder()
            .url(url)
            .header("Cookie", cookies)
            .header("Origin", SchoolPayrollRequests.Origin)
            .header("Referer", SpaReferrer)
            .header("Accept", "application/json")
            .build()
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
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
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
        } catch (e: CancellationException) {
            throw e
        } catch (_: RuntimeException) {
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

    private fun ByteArray.indexOfMagic(magic: ByteArray, maxWindow: Int): Int {
        val limit = minOf(size, maxWindow) - magic.size
        if (limit < 0) return -1
        for (offset in 0..limit) {
            var matched = true
            for (i in magic.indices) {
                if (this[offset + i] != magic[i]) {
                    matched = false
                    break
                }
            }
            if (matched) return offset
        }
        return -1
    }

    private fun ByteArray.looksLikeHtmlPrefix(): Boolean {
        val prefixLength = minOf(size, HtmlPrefixCheckBytes)
        val head = String(this, 0, prefixLength, Charsets.UTF_8)
            .removePrefix("\uFEFF")
            .trimStart()
            .lowercase()
        return head.startsWith("<!doctype html") || head.startsWith("<html")
    }

    companion object {
        const val DefaultBaseUrl = "https://noipa.mef.gov.it/spa/services/"
        private const val SpaReferrer = "https://noipa.mef.gov.it/spa/"
        const val DefaultSchoolBaseUrl = "https://noipa.mef.gov.it/MonitoraggioContrattiScuola/"
        private val JsonStarts = setOf('{', '[')
        private const val MaxJsonBytes = 5L * 1024 * 1024
        private const val MaxPdfBytes = 20L * 1024 * 1024
        private const val MinPdfBytes = 64
        private const val PdfMagicSearchWindow = 1024
        private const val HtmlPrefixCheckBytes = 256
        private val PdfMagic = "%PDF-".toByteArray(Charsets.US_ASCII)
        private val JsonMediaType = "application/json".toMediaType()
        private const val TrendRequest = """{"anno":""}"""
    }
}
