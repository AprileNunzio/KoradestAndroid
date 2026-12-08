package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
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

    override suspend fun certificates(): Outcome<List<TaxCertificate>> =
        remoteCertificates().map { items -> items.map { it.certificate } }

    private suspend fun remotePayslips(): Outcome<List<RemotePayslip>> =
        postService("getUltimiCedolini", "", "numeroCedolini" to PayslipCount.toString()) { payload ->
            listOrEmpty(payload)?.let { items -> NoipaMappers.payslips(items).takeIf { it.isNotEmpty() || items.isEmpty() } }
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
        return when (val breakdown = getService("getRipartizioneLordaAnnua") { it }) {
            is Outcome.Failure -> current?.let { Outcome.Success(listOf(it)) } ?: breakdown
            is Outcome.Success -> {
                val previous = AnnualSalaryMapper.breakdowns(breakdown.value).filterNot { it.year == current?.year }
                Outcome.Success((listOfNotNull(current) + previous).sortedByDescending { it.year })
            }
        }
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

    override suspend fun paymentDetails(references: List<PaymentReference>): Outcome<List<PaymentDetail>> {
        if (references.isEmpty()) return Outcome.Success(emptyList())
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        prime(references.first(), session)
        val details = ArrayList<PaymentDetail>()
        var failure: Outcome.Failure? = null
        var missed = 0
        for (reference in references) {
            if (missed >= MaxMisses) break
            var order = paymentOrder(reference, session)
            if (session.consumeRenewal() && order.getOrNull()?.isOrder() != true) {
                order = paymentOrder(reference, session)
            }
            if (order is Outcome.Failure) {
                failure = order
                missed++
                continue
            }
            missed = 0
            val referrer = SchoolPayrollRequests.referrer(SchoolPayrollSection.PAYMENTS)
            val method = schoolCall(
                SchoolPayrollRequests.paymentMethod(reference, schoolBaseUrl),
                referrer,
                session,
            ) { it }
            val contracts = schoolCall(
                SchoolPayrollRequests.paymentContracts(reference, clock.millis(), schoolBaseUrl),
                referrer,
                session,
            ) { SchoolPayrollParser.table(it) }
            val reductions = schoolCall(
                SchoolPayrollRequests.paymentReductions(reference, clock.millis(), schoolBaseUrl),
                referrer,
                session,
            ) { SchoolPayrollParser.table(it) }
            order.getOrNull()?.let { body ->
                PaymentDetailMapper.map(
                    reference,
                    body,
                    method.getOrNull(),
                    contracts.getOrNull().orEmpty(),
                    reductions.getOrNull().orEmpty(),
                )
            }?.let(details::add)
        }
        val failed = failure
        return if (details.isEmpty() && failed != null) failed else Outcome.Success(details)
    }

    override suspend fun installmentDetail(
        periodKey: String,
        detailRef: List<String>,
    ): Outcome<com.nunziotech.koradest.core.model.InstallmentDetail?> {
        val year = periodKey.take(YearDigits).toIntOrNull()
            ?.takeIf(SchoolPayrollRequests::isValidYear)
            ?: return Outcome.Failure(AppError.Validation("period"))
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val session = SchoolSession(cookies)
        resolveTaxCode().getOrNull()?.let { taxCode ->
            val first = schoolRows(SchoolPayrollSection.INSTALLMENTS, year, taxCode, session)
            if (session.consumeRenewal() && first.getOrNull().isNullOrEmpty()) {
                schoolRows(SchoolPayrollSection.INSTALLMENTS, year, taxCode, session)
            }
        }
        val referrer = SchoolPayrollRequests.referrer(SchoolPayrollSection.INSTALLMENTS)
        var header = schoolCall(
            SchoolPayrollRequests.installmentDetail(periodKey, detailRef, clock.millis(), schoolBaseUrl),
            referrer,
            session,
        ) { it }
        if (session.consumeRenewal() && header is Outcome.Failure) {
            header = schoolCall(
                SchoolPayrollRequests.installmentDetail(periodKey, detailRef, clock.millis(), schoolBaseUrl),
                referrer,
                session,
            ) { it }
        }
        val earnings = schoolCall(
            SchoolPayrollRequests.installmentEarnings(periodKey, detailRef, clock.millis(), schoolBaseUrl),
            referrer,
            session,
        ) { SchoolPayrollParser.table(it) }
        val withholdings = schoolCall(
            SchoolPayrollRequests.installmentWithholdings(periodKey, detailRef, clock.millis(), schoolBaseUrl),
            referrer,
            session,
        ) { SchoolPayrollParser.table(it) }
        val reductions = schoolCall(
            SchoolPayrollRequests.installmentReductions(periodKey, detailRef, clock.millis(), schoolBaseUrl),
            referrer,
            session,
        ) { SchoolPayrollParser.table(it) }
        val mapped = InstallmentDetailMapper.map(
            periodKey = periodKey,
            header = header.getOrNull(),
            earnings = earnings.getOrNull().orEmpty(),
            withholdings = withholdings.getOrNull().orEmpty(),
            reductions = reductions.getOrNull().orEmpty(),
        )
        return Outcome.Success(mapped)
    }

    private suspend fun prime(reference: PaymentReference, session: SchoolSession) {
        val taxCode = resolveTaxCode().getOrNull() ?: return
        val year = reference.installment.take(YearDigits).toInt()
        val first = schoolRows(SchoolPayrollSection.PAYMENTS, year, taxCode, session)
        if (session.consumeRenewal() && first.getOrNull().isNullOrEmpty()) {
            schoolRows(SchoolPayrollSection.PAYMENTS, year, taxCode, session)
        }
    }

    private suspend fun paymentOrder(reference: PaymentReference, session: SchoolSession): Outcome<JsonElement> =
        schoolCall(
            SchoolPayrollRequests.paymentOrder(reference, schoolBaseUrl),
            SchoolPayrollRequests.referrer(SchoolPayrollSection.PAYMENTS),
            session,
        ) { it }

    private fun JsonElement.isOrder(): Boolean = (this as? JsonObject)?.containsKey("impNetto") == true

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

    override suspend fun payslipPdf(payslipId: String): Outcome<ByteArray> {
        repeat(ListAttempts) {
            when (val listed = remotePayslips()) {
                is Outcome.Failure -> return listed
                is Outcome.Success -> listed.value.firstOrNull { it.payslip.id == payslipId }?.let { match ->
                    return downloadPdf(
                        "downloadPDFCedolino",
                        "indexName" to match.payslip.indexName,
                        "idCedolino" to match.remoteId,
                    )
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

    companion object {
        const val DefaultBaseUrl = "https://noipa.mef.gov.it/spa/services/"
        private const val SpaReferrer = "https://noipa.mef.gov.it/spa/"
        private val SupportedYears = 2000..2100
        const val DefaultSchoolBaseUrl = "https://noipa.mef.gov.it/MonitoraggioContrattiScuola/"
        private const val ListAttempts = 4
        private const val MaxMisses = 2
        private const val YearDigits = 4
        private val JsonStarts = setOf('{', '[')
        private const val PayslipCount = 500
        private const val MaxJsonBytes = 5L * 1024 * 1024
        private const val MaxPdfBytes = 20L * 1024 * 1024
        private const val MinPdfBytes = 64
        private val PdfMagic = "%PDF-".toByteArray(Charsets.US_ASCII)
        private val JsonMediaType = "application/json".toMediaType()
        private const val CertificatesRequest =
            """{"list":[],"currentPage":1,"elementForPage":50,"maxElements":0,"searchFilters":{"listaCu":[]}}"""
    }
}
