package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.map
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.io.IOException
import java.time.Clock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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

    override suspend fun profile(): Outcome<NoipaProfile?> =
        getJson("getProfiloUtente") { body -> listOfNotNull((body as? JsonObject)?.let(NoipaMappers::profile)) }
            .map { it.firstOrNull() }

    override suspend fun payslips(): Outcome<List<Payslip>> =
        getJson("getUltimiCedolini", "numeroCedolini" to PayslipCount.toString()) { body ->
            listFrom(body, "list", "data")?.let(NoipaMappers::payslips)
        }

    override suspend fun certificates(): Outcome<List<TaxCertificate>> =
        postJson("searchCuByFilters", CertificatesRequest) { body ->
            listFrom(body, "list", "data")?.let(NoipaMappers::certificates)
        }

    override suspend fun upcomingPayments(): Outcome<List<UpcomingPayment>> =
        getJson("getRiepilogoPagamentiAnnoInCorso") { body ->
            listFrom(body, "data", "list")?.let(NoipaMappers::upcomingPayments)
        }

    override suspend fun annualSalary(year: Int): Outcome<AnnualSalary> {
        if (year !in SupportedYears) return Outcome.Failure(AppError.Validation("year"))
        val breakdown = postJson("getRipartizioneLordaAnnua", """{"anno":"$year"}""") { it }
        val trend = getJson("getAndamentoRetribuzioneAnnua", "anno" to year.toString()) { it }
        val failure = listOf(breakdown, trend).filterIsInstance<Outcome.Failure>().firstOrNull()
        if (failure != null) return failure
        val roots = listOf(breakdown, trend).map { (it as Outcome.Success).value }
        return AnnualSalaryMapper.map(year, roots)?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Parsing)
    }

    override suspend fun schoolPayroll(section: SchoolPayrollSection, year: Int): Outcome<List<SchoolPayrollRow>> {
        if (!SchoolPayrollRequests.isValidYear(year)) return Outcome.Failure(AppError.Validation("year"))
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val taxCode = when (val resolved = resolveTaxCode()) {
            is Outcome.Failure -> return resolved
            is Outcome.Success -> resolved.value
        }
        val url = SchoolPayrollRequests.url(section, year, taxCode, clock.millis(), schoolBaseUrl)
        val request = Request.Builder()
            .url(url)
            .header("Cookie", cookies)
            .header("Accept", "application/json, text/plain, */*")
            .header("Referer", SchoolPayrollRequests.referrer(section))
            .header("Origin", SchoolPayrollRequests.Origin)
            .build()
        return execute(request) { response -> parseBody(response) { SchoolPayrollParser.parse(section, it) } }
    }

    private suspend fun resolveTaxCode(): Outcome<String> =
        getJson("getProfiloUtente") { body -> findText(body, "codiceFiscale")?.uppercase()?.takeIf(SchoolPayrollRequests::isValidTaxCode) }

    private fun findText(element: kotlinx.serialization.json.JsonElement, key: String, depth: Int = 0): String? = when {
        depth > MaxSearchDepth -> null
        element is JsonObject -> element.text(key) ?: element.values.firstNotNullOfOrNull { findText(it, key, depth + 1) }
        element is JsonArray -> element.firstNotNullOfOrNull { findText(it, key, depth + 1) }
        else -> null
    }

    override suspend fun payslipPdf(indexName: String, payslipId: String): Outcome<ByteArray> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val url = baseUrl.newBuilder()
            .addPathSegment("downloadPDFCedolino")
            .addQueryParameter("indexName", indexName)
            .addQueryParameter("idCedolino", payslipId)
            .build()
        return execute(Request.Builder().url(url).header("Cookie", cookies).header("Accept", "application/pdf").build()) { response ->
            val bytes = response.readBounded(MaxPdfBytes)
            when {
                bytes == null || bytes.size < MinPdfBytes -> Outcome.Failure(AppError.Parsing)
                !bytes.startsWith(PdfMagic) -> Outcome.Failure(AppError.Parsing)
                else -> Outcome.Success(bytes)
            }
        }
    }

    private suspend fun <T> getJson(
        path: String,
        vararg query: Pair<String, String>,
        parse: (kotlinx.serialization.json.JsonElement) -> T?,
    ): Outcome<T> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val url = baseUrl.newBuilder().addPathSegment(path).apply { query.forEach { addQueryParameter(it.first, it.second) } }.build()
        val request = Request.Builder().url(url).header("Cookie", cookies).header("Accept", "application/json").build()
        return execute(request) { response -> parseBody(response, parse) }
    }

    private suspend fun <T> postJson(
        path: String,
        payload: String,
        parse: (kotlinx.serialization.json.JsonElement) -> T?,
    ): Outcome<T> {
        val cookies = sessions.cookieHeader() ?: return Outcome.Failure(AppError.Unauthorized)
        val request = Request.Builder()
            .url(baseUrl.newBuilder().addPathSegment(path).build())
            .header("Cookie", cookies)
            .header("Accept", "application/json")
            .post(payload.toRequestBody(JsonMediaType))
            .build()
        return execute(request) { response -> parseBody(response, parse) }
    }

    private fun <T> parseBody(response: Response, parse: (kotlinx.serialization.json.JsonElement) -> T?): Outcome<T> {
        val contentType = response.header("Content-Type").orEmpty()
        if (contentType.contains("html", ignoreCase = true)) return Outcome.Failure(AppError.Unauthorized)
        val bytes = response.readBounded(MaxJsonBytes) ?: return Outcome.Failure(AppError.Parsing)
        return try {
            val element = Json.parseToJsonElement(bytes.toString(Charsets.UTF_8))
            parse(element)?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Parsing)
        } catch (_: SerializationException) {
            Outcome.Failure(AppError.Parsing)
        } catch (_: IllegalArgumentException) {
            Outcome.Failure(AppError.Parsing)
        }
    }

    private suspend fun <T> execute(request: Request, handle: (Response) -> Outcome<T>): Outcome<T> =
        try {
            client.newCall(request).await().use { response ->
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

    private fun listFrom(element: kotlinx.serialization.json.JsonElement, vararg keys: String): JsonArray? =
        (element as? JsonArray) ?: (element as? JsonObject)?.array(*keys)

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    companion object {
        const val DefaultBaseUrl = "https://noipa.mef.gov.it/spa/services/"
        private val SupportedYears = 2000..2100
        const val DefaultSchoolBaseUrl = "https://noipa.mef.gov.it/MonitoraggioContrattiScuola/"
        private const val MaxSearchDepth = 6
        private const val PayslipCount = 36
        private const val MaxJsonBytes = 5L * 1024 * 1024
        private const val MaxPdfBytes = 20L * 1024 * 1024
        private const val MinPdfBytes = 64
        private val PdfMagic = "%PDF-".toByteArray(Charsets.US_ASCII)
        private val JsonMediaType = "application/json".toMediaType()
        private const val CertificatesRequest =
            """{"list":[],"currentPage":1,"elementForPage":20,"maxElements":0,"searchFilters":{"listaCu":[]}}"""
    }
}
