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

    @Test
    fun breakdownAndTrendAreMergedIntoExactCents() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(
            json(
                """{"esito":"OK","ripartizioneLorda":{"lordoQualificaIis":"20.000,50","lordoStraordinario":300,
                "totaleRitenuteFiscali":4100.25,"totaleRitenutePrevidenziali":"1.900,10","totaleAddiizionali":0}}""",
            ),
        )
        server.enqueue(
            json(
                """{"retribuzione":{"datiEconomici":{"lordoTotale":"24.500,00","importNetto":18000.40,
                "dataDa":"01/01/2026","dataA":"2026-12-31"}}}""",
            ),
        )
        val salary = (api.annualSalary(2026) as Outcome.Success).value
        assertEquals(2_450_000L, salary.grossCents)
        assertEquals(1_800_040L, salary.netCents)
        assertEquals(LocalDate.of(2026, 1, 1), salary.from)
        assertEquals(LocalDate.of(2026, 12, 31), salary.to)
        assertEquals(2_000_050L, salary.components.first { it.key == SalaryComponentKey.QUALIFICATION }.amountCents)
        assertEquals(410_025L, salary.components.first { it.key == SalaryComponentKey.TAX }.amountCents)
        assertTrue(salary.earnings.all { it.key.isEarning })
        assertTrue(salary.withholdings.none { it.key.isEarning })
        assertEquals(150_003L, salary.averageNetMonthlyCents)
        assertEquals("POST", server.takeRequest().method)
        assertEquals("/spa/services/getAndamentoRetribuzioneAnnua?anno=2026", server.takeRequest().path)
    }

    @Test
    fun responseWithoutGrossTotalIsAParsingFailure() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(json("""{"esito":"OK"}"""))
        server.enqueue(json("""{"esito":"OK"}"""))
        assertEquals(Outcome.Failure(AppError.Parsing), api.annualSalary(2026))
    }

    @Test
    fun expiredSessionRedirectIsUnauthorized() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "https://accessnoipa.mef.gov.it/"))
        server.enqueue(json("""{}"""))
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.annualSalary(2026))
    }
}
