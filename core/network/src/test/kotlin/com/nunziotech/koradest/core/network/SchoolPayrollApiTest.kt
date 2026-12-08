package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    private fun serve(taxCode: String, data: String) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                if (request.path.orEmpty().startsWith("/spa/services/")) profile(taxCode) else json(data)
        }
    }

    @Test
    fun withoutSessionNothingIsSent() = runBlocking {
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.schoolHistory(listOf(2026)))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun malformedTaxCodeFromServerIsRejectedAndNeverForwarded() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.enqueue(profile("../x&y=1"))
        assertEquals(Outcome.Failure(AppError.Parsing), api.schoolHistory(listOf(2026)))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun invalidYearIsRejectedBeforeAnyRequest() = runBlocking {
        sessions.save("JSESSIONID=abc")
        assertEquals(Outcome.Failure(AppError.Validation("year")), api.schoolHistory(listOf(1500)))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun everySectionIsReadOnceWithSessionAndAcademicYearBounds() = runBlocking {
        sessions.save("JSESSIONID=abc")
        serve("RSSMRA80A01H501U", """{"data":[["RSSMRA80A01H501U","C100","Supplenza <b>annuale</b>"]]}""")
        val rows = (api.schoolHistory(listOf(2025)) as Outcome.Success).value
        assertEquals(SchoolPayrollSection.entries.toSet(), rows.map { it.section }.toSet())
        assertTrue(rows.all { it.year == 2025 })
        assertEquals(listOf("C100", "Supplenza annuale"), rows.first().cells)
        val requests = List(server.requestCount) { server.takeRequest() }
        assertEquals(1 + SchoolPayrollSection.entries.size, requests.size)
        val contracts = requests.first { it.path.orEmpty().contains("tabellaContratti?") }
        assertEquals("01/09/2025", contracts.requestUrl!!.queryParameter("dataDecGiuridica"))
        assertEquals("31/08/2026", contracts.requestUrl!!.queryParameter("dataScadenza"))
        assertEquals("JSESSIONID=abc", contracts.getHeader("Cookie"))
    }

    @Test
    fun detailReferencesAreExtractedFromActionCells() = runBlocking {
        sessions.save("JSESSIONID=abc")
        serve(
            "RSSMRA80A01H501U",
            """{"data":[["0","202610 - Ordinaria","1.234,56","<div class='SPT_dettaglioButton' href='#' onclick=\"showRata('R1','2026')\"></div>"]]}""",
        )
        val row = (api.schoolHistory(listOf(2026)) as Outcome.Success).value.first()
        assertEquals(listOf("R1", "2026"), row.detailRef)
        assertEquals(listOf("0", "202610 - Ordinaria", "1.234,56"), row.cells)
        assertFalse(row.cells.any { it.contains("<") })
    }

    @Test
    fun paymentDetailsKeepOnlyTheAccountTail() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                if (request.path.orEmpty().contains("DatiOrdine")) {
                    json("""{"impNetto":"2.366,49","totaleIrpefNetta":"444,49","dataEsigibilita":"15/12/2026","dataRiscossione":" ","numOrdinePagam":"0"}""")
                } else {
                    json("""{"bancaPosta":"BANCA DI PROVA","numeroContoCorrente":"000000012345","decodificaModalitaDiPagamento":"Accredito"}""")
                }
        }
        val reference = PaymentReference.from(listOf("1234567", "202612", "0", "R"))!!
        val detail = (api.paymentDetails(listOf(reference)) as Outcome.Success).value.single()
        assertEquals(236_649L, detail.netCents)
        assertEquals(LocalDate.of(2026, 12, 15), detail.payableOn)
        assertNull(detail.collectedOn)
        assertEquals("", detail.orderNumber)
        assertEquals("2345", detail.accountLastFour)
        val request = generateSequence { server.takeRequest() }.first { it.path.orEmpty().contains("DatiOrdine") }
        assertEquals("202612", request.requestUrl!!.queryParameter("rata"))
        assertEquals("https://noipa.mef.gov.it/group/mypa/consultazione-rata-amministrati", request.getHeader("Referer"))
    }

    @Test
    fun jsonLabelledAsHtmlIsStillRead() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                json("""{"impNetto":"10,00","dataEsigibilita":"23/11/2026","dataRiscossione":"23/11/2026"}""")
                    .setHeader("Content-Type", "text/html;charset=UTF-8")
        }
        val reference = PaymentReference.from(listOf("1234567", "202611", "0"))!!
        val detail = (api.paymentDetails(listOf(reference)) as Outcome.Success).value.single()
        assertEquals(LocalDate.of(2026, 11, 23), detail.collectedOn)
    }

    @Test
    fun paymentDetailsOpenTheSchoolSessionBeforeAskingTheOrder() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val warmed = request.getHeader("Cookie").orEmpty().contains("SCHOOL=1")
                return when {
                    path.startsWith("/spa/services/") -> profile("RSSMRA80A01H501U")
                    path.contains("getListaOrdiniDiPagamento") ->
                        json("""{"data":[]}""").setHeader("Set-Cookie", "SCHOOL=1; Path=/")
                    path.contains("DatiOrdine") && !warmed -> MockResponse().setResponseCode(302)
                    path.contains("DatiOrdine") -> json("""{"impNetto":"10,00","dataRiscossione":"23/11/2026"}""")
                    else -> json("{}")
                }
            }
        }
        val reference = PaymentReference.from(listOf("1234567", "202611", "0"))!!
        val detail = (api.paymentDetails(listOf(reference)) as Outcome.Success).value.single()
        assertEquals(LocalDate.of(2026, 11, 23), detail.collectedOn)
    }

    @Test
    fun malformedPaymentReferencesAreRejected() {
        assertNull(PaymentReference.from(listOf("1&x=2", "202612", "0")))
        assertNull(PaymentReference.from(listOf("1", "2026", "0")))
    }

    @Test
    fun cookiesIssuedBySchoolServicesAreSentBackAndTheEmptyAnswerRetried() = runBlocking {
        sessions.save("JSESSIONID=abc")
        var served = 0
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when {
                request.path.orEmpty().startsWith("/spa/services/") -> profile("RSSMRA80A01H501U")
                served++ == 0 -> json("""{"data":[]}""").addHeader("Set-Cookie", "SCHOOL=1; Path=/")
                else -> json("""{"data":[["riga"]]}""")
            }
        }
        val rows = (api.schoolHistory(listOf(2026)) as Outcome.Success).value
        assertEquals(SchoolPayrollSection.entries.size, rows.size)
        server.takeRequest()
        server.takeRequest()
        assertTrue(server.takeRequest().getHeader("Cookie")!!.contains("SCHOOL=1"))
    }

    @Test
    fun noDataMarkerYieldsEmptyList() = runBlocking {
        sessions.save("JSESSIONID=abc")
        serve("RSSMRA80A01H501U", """{"NO":""}""")
        assertTrue((api.schoolHistory(listOf(2026)) as Outcome.Success).value.isEmpty())
    }

    @Test
    fun htmlLoginPageMeansUnauthorized() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                if (request.path.orEmpty().startsWith("/spa/services/")) profile("RSSMRA80A01H501U")
                else MockResponse().setHeader("Content-Type", "text/html").setBody("<html></html>")
        }
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.schoolHistory(listOf(2026)))
    }

    @Test
    fun installmentDetailParsesHeaderFieldsAndTables() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/spa/services/") -> profile("RSSMRA80A01H501U")
                    path.contains("getDettaglioRata") -> json(
                        """{
                            "codContratto":"Z0000001",
                            "periodoDa":"01/03/2026",
                            "periodoA":"31/03/2026",
                            "statoLavorazione":"Autorizzato Scuola",
                            "dataAutorizScuola":"10/04/2026",
                            "capitoloBilancio":"1000/1",
                            "importoLordo":"1.500,00",
                            "ritenutePrevLav":"150,00",
                            "ritenutePrevDat":"400,00",
                            "ritenuteIrap":"100,00",
                            "ritenuteFiscali":"200,00",
                            "conguaglio":"0,00"
                        }""",
                    )
                    path.contains("getVociRetribuite") -> json(
                        """{"data":[["STIPENDIO","1.200,00"],["TREDICESIMA IMPONIBILE","100,00"],["COMPENSO ACCESSORIO","200,00"]]}""",
                    )
                    path.contains("getRitenute") -> json(
                        """{"data":[["INPDAP","50,00"],["OPERA DI PREVIDENZA","40,00"],["FONDO CREDITO","60,00"]]}""",
                    )
                    path.contains("getRiduzioni") -> json(
                        """{"data":[["Assenza per malattia (esempio)","30,00"],["Assenza visita medica (esempio)","10,00"]]}""",
                    )
                    else -> json("""{"data":[]}""")
                }
            }
        }
        val detail = (api.installmentDetail("202603", listOf("123", "Z0000001")) as Outcome.Success).value!!
        assertEquals("Z0000001", detail.contractCode)
        assertEquals(LocalDate.of(2026, 3, 1), detail.periodStart)
        assertEquals(LocalDate.of(2026, 3, 31), detail.periodEnd)
        assertEquals("Autorizzato Scuola", detail.processingStatus)
        assertEquals(LocalDate.of(2026, 4, 10), detail.schoolAuthDate)
        assertEquals("1000/1", detail.budgetChapter)
        assertEquals(150_000L, detail.grossCents)
        assertEquals(15_000L, detail.employeeSocialCents)
        assertEquals(40_000L, detail.employerSocialCents)
        assertEquals(10_000L, detail.irapCents)
        assertEquals(20_000L, detail.taxWithholdingCents)
        assertEquals(0L, detail.adjustmentCents)
        assertEquals(115_000L, detail.estimatedNetCents)
        assertEquals(3, detail.earnings.size)
        assertEquals(3, detail.withholdings.size)
        assertEquals(2, detail.reductions.size)
    }
}
