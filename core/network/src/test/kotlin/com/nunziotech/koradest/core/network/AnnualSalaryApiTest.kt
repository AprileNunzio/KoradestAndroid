package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SalaryComponentKey
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AnnualSalaryApiTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()
    private lateinit var sessions: NoipaSessionStore
    private lateinit var api: OkHttpNoipaApi

    @Before
    fun setUp() {
        server.start()
        sessions = NetworkTestSupport.sessionStore(folder.root, MutableClock(Instant.parse("2026-11-25T10:00:00Z")))
        api = OkHttpNoipaApi(OkHttpClient.Builder().followRedirects(false).build(), sessions, server.url("/spa/services/"))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)

    @Test
    fun withoutSessionNoRequestIsSent() = runBlocking {
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.annualSalary(2026))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun yearOutsideSupportedRangeIsRejectedBeforeAnyRequest() = runBlocking {
        sessions.save("JSESSIONID=abc")
        assertEquals(Outcome.Failure(AppError.Validation("year")), api.annualSalary(1800))
        assertEquals(0, server.requestCount)
    }

    private fun ok(payload: String) = json("""{"esito":true,"extraParams":$payload}""")

    private val summary =
        """{"dataDa":"01/2026","dataA":"11/2026","datiEconomici":[
        {"lordoTotale":20000.5,"importNetto":15000.4,"lordoQualificaIis":18000,"totaleRitenuteFiscali":4100.25},
        {"lordoTotale":4500,"importNetto":3000,"lordoQualificaIis":2000.5}]}"""

    @Test
    fun currentYearIsSummedFromThePaymentSummary() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(ok(summary))
        val salary = (api.annualSalary(2026) as Outcome.Success).value
        assertEquals(2_450_050L, salary.grossCents)
        assertEquals(1_800_040L, salary.netCents)
        assertEquals(LocalDate.of(2026, 1, 1), salary.from)
        assertEquals(LocalDate.of(2026, 11, 30), salary.to)
        assertEquals(2_000_050L, salary.components.first { it.key == SalaryComponentKey.QUALIFICATION }.amountCents)
        assertTrue(salary.earnings.all { it.key.isEarning })
        assertTrue(salary.withholdings.none { it.key.isEarning })
        assertEquals("POST", server.takeRequest().method)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun previousYearsComeFromTheYearlyBreakdown() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(ok(summary))
        server.enqueue(
            ok(
                """[{"anno":"2025","chartInfo":[{"ripartizioneLorda":"Competenze Contrattuali","valore":"20000.00"},
                {"ripartizioneLorda":"Ritenute Fiscali","valore":"4000.00"}]}]""",
            ),
        )
        val salary = (api.annualSalary(2025) as Outcome.Success).value
        assertEquals(2_000_000L, salary.grossCents)
        assertEquals(1_600_000L, salary.netCents)
        server.takeRequest()
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/spa/services/getRipartizioneLordaAnnua", request.path)
    }

    @Test
    fun yearWithoutDataIsUnavailable() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(ok(summary))
        server.enqueue(ok("[]"))
        assertEquals(Outcome.Failure(AppError.Unavailable), api.annualSalary(2020))
    }

    @Test
    fun expiredSessionRedirectIsUnauthorized() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "https://accessnoipa.mef.gov.it/"))
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.annualSalary(2026))
    }
}
