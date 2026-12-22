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
    fun installmentDetailParsesRealMefDataTablesHeaderAndAdjustments() = runBlocking {
        sessions.save("JSESSIONID=abc")
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/spa/services/") -> profile("RSSMRA80A01H501U")
                    path.contains("dettagliorata/getDettaglioRata") -> json(
                        """{"data":[["Z0000001","01/03/2026","31/03/2026","Autorizzato Scuola","23/04/2026","1.500,00","150,00","400,00","100,00","200,00","15,00","<div class='SPT_dettaglioButton' href='#' onclick=\"showDettaglioRata('C99','202603')\"></div>"]]}""",
                    )
                    path.contains("monitoraggiocontratti/intestazioneRataContratto") -> json(
                        """{"codiceSpesa":"1000/1","dataAutorizzazione":"10/04/2026","dataAutorizzazioneSpesa":"12/04/2026"}""",
                    )
                    path.contains("monitoraggiocontratti/dettaglioRata") -> json(
                        """{"data":[["c0","c1","STIPENDIO","c3","c4","c5","1.200,00"],["c0","c1","TREDICESIMA","c3","c4","c5","100,00"]]}""",
                    )
                    path.contains("monitoraggiocontratti/dettaglioRitenute") -> json(
                        """{"data":[["c0","INPDAP","c2","c3","c4","c5","50,00"],["c0","FONDO CREDITO","c2","c3","c4","c5","60,00"]]}""",
                    )
                    path.contains("monitoraggiocontratti/dettaglioRiduzioni") -> json(
                        """{"data":[["c0","c1","MALATTIA","c3","c4","1","30","c7","c8","30,00"]]}""",
                    )
                    path.contains("monitoraggiocontratti/conguagli") -> json(
                        """{"data":[["c0","Conguaglio fiscale","15,00"]]}""",
                    )
                    else -> json("""{"data":[]}""")
                }
            }
        }
        val detail = (api.installmentDetail("202603", listOf("RSSMRA80A01H501U", "202603", "C99")) as Outcome.Success).value!!
        assertEquals("Z0000001", detail.contractCode)
        assertEquals(LocalDate.of(2026, 3, 1), detail.periodStart)
        assertEquals(LocalDate.of(2026, 3, 31), detail.periodEnd)
        assertEquals("Autorizzato Scuola", detail.processingStatus)
        assertEquals(LocalDate.of(2026, 4, 23), detail.payableOn)
        assertEquals(LocalDate.of(2026, 4, 10), detail.schoolAuthDate)
        assertEquals(LocalDate.of(2026, 4, 12), detail.expenseAuthDate)
        assertEquals("1000/1", detail.spendingCode)
        assertEquals("", detail.budgetChapter)
        assertEquals(150_000L, detail.grossCents)
        assertEquals(15_000L, detail.employeeSocialCents)
        assertEquals(40_000L, detail.employerSocialCents)
        assertEquals(10_000L, detail.irapCents)
        assertEquals(20_000L, detail.taxWithholdingCents)
        assertEquals(1_500L, detail.adjustmentCents)
        assertEquals(116_500L, detail.estimatedNetCents)
        assertEquals(2, detail.earnings.size)
        assertEquals(2, detail.withholdings.size)
        assertEquals(1, detail.reductions.size)
        assertEquals("Malattia (1/30)", detail.reductions.single().description)
        assertEquals(1, detail.adjustments.size)
        assertEquals("Conguaglio fiscale", detail.adjustments.single().description)
    }

    @Test
    fun contractAndSeveranceDetailsAreParsedAndMalformedIdsRejected() = runBlocking {
        sessions.save("JSESSIONID=abc")
        assertEquals(Outcome.Failure(AppError.Validation("contractId")), api.contractDetail("../bad"))
        assertEquals(Outcome.Failure(AppError.Validation("tfrId")), api.severanceDetail("1&x=2"))

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.contains("dettaglioContratto2") -> json(
                        """{"codiceContratto":"K100","descrizioneTipoContratto":"Supplenza Breve","codiceServizioSidi":"S01",
                        "statoLavorazione":"Attivo","dataDecorrenza":"01/09/2025","dataScadenza":"30/06/2026",
                        "dataContratto":"02/09/2025","numeroProtocollo":"PROT-1","oreEffettive":"18:00"}""",
                    )
                    path.contains("datiEconomici") -> json(
                        """{"data":[["202509","01/09/2025","30/09/2025","1.500,00"]]}""",
                    )
                    path.contains("listaVSG") -> json(
                        """{"data":[["MALATTIA","c1","c2","c3","10/10/2025","12/10/2025"]]}""",
                    )
                    path.contains("tabellaDettaglioTFR") -> json(
                        """{"data":[["01/09/2025","30/09/2025","18:00","30","1.400,00","180,00","0,00","116,66"]]}""",
                    )
                    else -> json("""{"data":[]}""")
                }
            }
        }
        val contract = (api.contractDetail("98765") as Outcome.Success).value!!
        assertEquals("K100", contract.contractCode)
        assertEquals("Supplenza Breve", contract.contractType)
        assertEquals(1, contract.installments.size)
        assertEquals(1, contract.vsgEntries.size)
        assertEquals("Malattia", contract.vsgEntries.single().description)

        val severance = (api.severanceDetail("54321") as Outcome.Success).value!!
        assertEquals(1, severance.lines.size)
        assertEquals("01/09/2025 - 30/09/2025", severance.lines.single().period)
        assertEquals("116,66", severance.lines.single().thirteenthQuota)
    }

    @Test
    fun unquotedOnclickArgumentsAreExtractedSafely() {
        val refs = SchoolPayrollParser.references(
            """<div class='SPT_dettaglioButton' href='#' onclick="showDettaglioContratto(987654, '202603')"></div>""",
        )
        assertEquals(listOf("987654", "202603"), refs)
    }
}
