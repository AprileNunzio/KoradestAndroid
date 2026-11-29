package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import java.time.Instant
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SchoolPayrollApiTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()
    private val clock = MutableClock(Instant.parse("2026-11-25T10:00:00Z"))
    private lateinit var sessions: NoipaSessionStore
    private lateinit var api: OkHttpNoipaApi

    @Before
    fun setUp() {
        server.start()
        sessions = NetworkTestSupport.sessionStore(folder.root, clock)
        api = OkHttpNoipaApi(
            OkHttpClient.Builder().followRedirects(false).build(),
            sessions,
            server.url("/spa/services/"),
            server.url("/MonitoraggioContrattiScuola/").toString(),
            clock,
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)

    private fun profile(taxCode: String) = json("""{"esito":true,"extraParams":{"nome":"A","cognome":"B","username":"$taxCode"}}""")

    @Test
    fun withoutSessionNothingIsSent() = runBlocking {
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.schoolPayroll(SchoolPayrollSection.CONTRACTS, 2026))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun malformedTaxCodeFromServerIsRejectedAndNeverForwarded() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(profile("../x&y=1"))
        assertEquals(Outcome.Failure(AppError.Parsing), api.schoolPayroll(SchoolPayrollSection.PAYMENTS, 2026))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun invalidYearIsRejectedBeforeAnyRequest() = runBlocking {
        sessions.save("JSESSIONID=abc")
        assertEquals(Outcome.Failure(AppError.Validation("year")), api.schoolPayroll(SchoolPayrollSection.PAYMENTS, 1500))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun contractsRequestUsesAcademicYearBoundsAndSessionCookie() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(profile("RSSMRA80A01H501U"))
        server.enqueue(json("""{"data":[["1","C100","Supplenza <b>annuale</b>","01/09/2025","31/08/2026"]]}"""))
        val rows = (api.schoolPayroll(SchoolPayrollSection.CONTRACTS, 2025) as Outcome.Success).value
        assertEquals(1, rows.size)
        assertEquals(listOf("1", "C100", "Supplenza annuale", "01/09/2025", "31/08/2026"), rows.single().cells)
        server.takeRequest()
        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertEquals("/MonitoraggioContrattiScuola/monitoraggiocontratti/tabellaContratti", url.encodedPath)
        assertEquals("01/09/2025", url.queryParameter("dataDecGiuridica"))
        assertEquals("31/08/2026", url.queryParameter("dataScadenza"))
        assertEquals("RSSMRA80A01H501U", url.queryParameter("codiceFiscale"))
        assertEquals(clock.millis().toString(), url.queryParameter("_"))
        assertEquals("JSESSIONID=abc", request.getHeader("Cookie"))
    }

    @Test
    fun detailReferencesAreExtractedFromActionCells() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(profile("RSSMRA80A01H501U"))
        server.enqueue(
            json(
                """{"data":[["0","202610 - Ordinaria","1.234,56","<div class='SPT_dettaglioButton' href='#' onclick=\"showRata('R1','2026')\"></div>"]]}""",
            ),
        )
        val row = (api.schoolPayroll(SchoolPayrollSection.INSTALLMENTS, 2026) as Outcome.Success).value.single()
        assertEquals(listOf("R1", "2026"), row.detailRef)
        assertEquals(listOf("0", "202610 - Ordinaria", "1.234,56"), row.cells)
        assertFalse(row.cells.any { it.contains("<") })
    }

    @Test
    fun noDataMarkerYieldsEmptyList() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(profile("RSSMRA80A01H501U"))
        server.enqueue(json("""{"NO":""}"""))
        assertTrue((api.schoolPayroll(SchoolPayrollSection.SEVERANCE, 2026) as Outcome.Success).value.isEmpty())
    }

    @Test
    fun htmlLoginPageMeansUnauthorized() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(profile("RSSMRA80A01H501U"))
        server.enqueue(MockResponse().setHeader("Content-Type", "text/html").setBody("<html></html>"))
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.schoolPayroll(SchoolPayrollSection.PAYMENTS, 2026))
    }
}
