package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.core.model.Outcome
import java.time.Instant
import java.time.YearMonth
import kotlinx.coroutines.launch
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

class NoipaApiTest {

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
        api = OkHttpNoipaApi(OkHttpClient.Builder().followRedirects(false).build(), sessions, server.url("/spa/services/"))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun signIn() = runBlocking { sessions.save("JSESSIONID=abc; LtpaToken2=xyz") }

    private fun json(body: String, code: Int = 200) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    @Test
    fun requestsWithoutSessionAreUnauthorizedAndNeverHitTheNetwork() = runBlocking {
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.payslips())
        assertEquals(0, server.requestCount)
    }

    private fun ok(payload: String) = json("""{"esito":true,"message":"OK","errorMessage":null,"extraParams":$payload}""")

    private fun payslipList(vararg ids: String) = ok(
        ids.joinToString(",", "[", "]") { id ->
            """{"id":"$id","index":"cedolino.2026","importoNetto":"1523.45","mensilitaRiferimento":"Ottobre   2026",
            "dataProduzione":"202610","tipologiaEmissione":"Stipendi","amministrazioneTitolarePagamento":"MIM"}"""
        },
    )

    @Test
    fun payslipsAreReadFromTheEnvelopeWithExactCents() = runBlocking {
        signIn()
        server.enqueue(payslipList("remote-a"))
        val payslip = (api.payslips() as Outcome.Success).value.single()
        assertEquals(YearMonth.of(2026, 10), payslip.referenceMonth)
        assertEquals(152_345L, payslip.netCents)
        assertEquals("MIM", payslip.administration)
        assertEquals("cedolino.2026", payslip.indexName)
        assertNull(payslip.producedOn)
        assertFalse(payslip.hasBreakdown)
    }

    @Test
    fun payslipIdentifiersStayStableWhenServerRotatesRemoteIds() = runBlocking {
        signIn()
        server.enqueue(payslipList("remote-a", "remote-b"))
        server.enqueue(payslipList("remote-c", "remote-d"))
        val first = (api.payslips() as Outcome.Success).value.map { it.id }
        val second = (api.payslips() as Outcome.Success).value.map { it.id }
        assertEquals(first, second)
        assertEquals(2, first.toSet().size)
    }

    @Test
    fun payslipListIsRequestedWithPostSessionAndOrigin() = runBlocking {
        signIn()
        server.enqueue(ok("[]"))
        api.payslips()
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/spa/services/getUltimiCedolini?numeroCedolini=500", request.path)
        assertEquals("JSESSIONID=abc; LtpaToken2=xyz", request.getHeader("Cookie"))
        assertEquals("https://noipa.mef.gov.it", request.getHeader("Origin"))
    }

    @Test
    fun itemsMissingMandatoryFieldsAreSkippedInsteadOfInventingValues() = runBlocking {
        signIn()
        server.enqueue(
            ok(
                """[{"id":"A","mensilitaRiferimento":"Maggio 2026"},{"mensilitaRiferimento":"Maggio 2026","importoNetto":"10.00"},
                {"id":"C","mensilitaRiferimento":"Maggio 2026","importoNetto":"10.00"}]""",
            ),
        )
        assertEquals(listOf(0L, 1_000L), (api.payslips() as Outcome.Success).value.map { it.netCents })
    }

    @Test
    fun refusedRequestsAreReportedAsUnavailable() = runBlocking {
        signIn()
        server.enqueue(json("""{"esito":false,"message":"KO","errorMessage":["x"],"extraParams":null}"""))
        assertEquals(Outcome.Failure(AppError.Unavailable), api.payslips())
    }

    @Test
    fun profileCombinesIdentityAndQualification() = runBlocking {
        signIn()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                if (request.path.orEmpty().endsWith("getProfiloUtente")) {
                    ok("""{"nome":"Mario","cognome":"Rossi"}""")
                } else {
                    ok("""[{"qualificaContrattuale":"Docente","amministrazione":"MIM"}]""")
                }
        }
        val profile = (api.profile() as Outcome.Success).value!!
        assertEquals("Mario Rossi", profile.displayName)
        assertEquals("Docente", profile.qualification)
        assertEquals("", profile.ibanLastFour)
    }

    @Test
    fun certificatesAreReadFromThePagedList() = runBlocking {
        signIn()
        server.enqueue(ok("""{"list":[{"id":"remote","annoRif":"2025","nomeFile":"cu.pdf","progressivo":"1"}],"totalItems":1}"""))
        val certificate = (api.certificates() as Outcome.Success).value.single()
        assertEquals(2025, certificate.taxYear)
        assertEquals(2026, certificate.certificationYear)
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertTrue(post.body.readUtf8().contains("\"currentPage\":1"))
    }

    @Test
    fun personalRecordsKeepTheSectionsThatAnswer() = runBlocking {
        signIn()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when {
                request.path.orEmpty().endsWith("getDatiUtente") -> ok("""{"datiPersona":{"email":"a@example.org"}}""")
                else -> MockResponse().setResponseCode(503)
            }
        }
        val record = (api.personalRecords() as Outcome.Success).value.single()
        assertEquals(NoipaRecordKind.CONTACTS, record.kind)
        assertEquals("a@example.org", record.fields.single().value)
    }

    @Test
    fun authenticationFailuresAreReportedAsUnauthorized() = runBlocking {
        signIn()
        server.enqueue(MockResponse().setResponseCode(401))
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.payslips())
        server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "https://accessnoipa.mef.gov.it/login"))
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.payslips())
        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "text/html").setBody("<html>login</html>"))
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.payslips())
    }

    @Test
    fun serverErrorsMalformedBodiesAndUnreachableHostsAreDistinguished() = runBlocking {
        signIn()
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(Outcome.Failure(AppError.Server(503)), api.payslips())
        server.enqueue(json("not json"))
        assertEquals(Outcome.Failure(AppError.Parsing), api.payslips())
        server.enqueue(json("""{"unexpected":true}"""))
        assertEquals(Outcome.Failure(AppError.Parsing), api.payslips())
        server.shutdown()
        assertEquals(Outcome.Failure(AppError.Network), api.payslips())
    }

    @Test
    fun pdfIsPostedWithTheFreshRemoteIdAndValidated() = runBlocking {
        signIn()
        val pdf = "%PDF-1.7\n".toByteArray() + ByteArray(200) { 1 }
        server.enqueue(payslipList("remote-a"))
        val id = (api.payslips() as Outcome.Success).value.single().id
        server.takeRequest()
        server.enqueue(payslipList("remote-b"))
        server.enqueue(MockResponse().setBody(okio.Buffer().write(pdf)))
        assertEquals(pdf.toList(), (api.payslipPdf(id) as Outcome.Success).value.toList())
        server.takeRequest()
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/spa/services/downloadPDFCedolino?indexName=cedolino.2026&idCedolino=remote-b", request.path)
        server.enqueue(payslipList("remote-c"))
        server.enqueue(MockResponse().setBody("<html>" + "x".repeat(200) + "</html>"))
        assertEquals(Outcome.Failure(AppError.Parsing), api.payslipPdf(id))
        repeat(4) { server.enqueue(ok("[]")) }
        assertEquals(Outcome.Failure(AppError.Unavailable), api.payslipPdf(id))
    }

    @Test
    fun payslipMessagesAreParsedAndMessagePdfIsDownloadedWithValidation() = runBlocking {
        signIn()
        val pdf = "%PDF-1.7\n".toByteArray() + ByteArray(200) { 2 }
        val payload = ok(
            """[{"id":"remote-m1","index":"cedolino.2026","importoNetto":"1600.00","mensilitaRiferimento":"Novembre 2026",
            "dataProduzione":"202611","tipologiaEmissione":"Stipendi","amministrazioneTitolarePagamento":"MIM",
            "messaggi":"Comunicazione   conguaglio","idMessaggiList":["msg-42","../bad","msg-99"]}]""",
        )
        server.enqueue(payload)
        val payslip = (api.payslips() as Outcome.Success).value.single()
        assertEquals("Comunicazione conguaglio", payslip.messageSummary)
        assertEquals(listOf("msg-42", "msg-99"), payslip.messageIds)
        server.takeRequest()

        assertEquals(Outcome.Failure(AppError.Validation("messageId")), api.payslipMessagePdf(payslip.id, "../evil"))
        assertEquals(0, server.requestCount - 1)

        server.enqueue(payload)
        server.enqueue(MockResponse().setBody(okio.Buffer().write(pdf)))
        val downloaded = api.payslipMessagePdf(payslip.id, "msg-42", 2026) as Outcome.Success
        assertEquals(pdf.toList(), downloaded.value.toList())
        server.takeRequest()
        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/spa/services/downloadPDFMessaggioCedolino?idCedolino=remote-m1&idMessaggio=msg-42", req.path)
    }

    @Test
    fun payslipYearsAndSearchByYearAndSessionAliveWork() = runBlocking {
        signIn()
        server.enqueue(ok("""["2026","2025",2024,"invalid"]"""))
        assertEquals(Outcome.Success(listOf(2026, 2025, 2024)), api.payslipYears())
        assertEquals("/spa/services/getCedolinoSelectAnno", server.takeRequest().path)

        assertEquals(Outcome.Failure(AppError.Validation("year")), api.payslipsByYear(1800))

        server.enqueue(
            ok(
                """{"totalItems":1,"list":[{"id":"hist-1","index":"cedolino.2024","importoNetto":"1400.00",
                "mensilitaRiferimento":"Giugno 2024","dataProduzione":"202406","tipologiaEmissione":"Stipendi",
                "amministrazioneTitolarePagamento":"MIM","messaggi":"","idMessaggiList":[]}]}""",
            ),
        )
        val byYear = (api.payslipsByYear(2024) as Outcome.Success).value
        assertEquals(1, byYear.size)
        assertEquals(YearMonth.of(2024, 6), byYear.single().referenceMonth)
        val searchReq = server.takeRequest()
        assertEquals("/spa/services/searchCedoliniByFilters", searchReq.path)
        assertTrue(searchReq.body.readUtf8().contains("\"anno\":2024"))

        server.enqueue(ok("true"))
        assertEquals(Outcome.Success(true), api.isSessionAlive())
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(401))
        assertEquals(Outcome.Success(false), api.isSessionAlive())
    }

    @Test
    fun base64AndAlfrescoPayslipMessageIdsAreAccepted() = runBlocking {
        signIn()
        server.enqueue(
            ok(
                """[{"id":"remote-b64","index":"cedolino.2026","importoNetto":"1500.00","mensilitaRiferimento":"Dicembre 2026",
                "dataProduzione":"202612","tipologiaEmissione":"Stipendi","amministrazioneTitolarePagamento":"MIM",
                "messaggi":null,"idMessaggiList":["abc+def/123==","workspace://SpacesStore/a1b2-c3d4"]}]""",
            ),
        )
        val payslip = (api.payslips() as Outcome.Success).value.single()
        assertTrue(payslip.hasOfficialMessages)
        assertEquals(listOf("abc+def/123==", "workspace://SpacesStore/a1b2-c3d4"), payslip.messageIds)
    }

    @Test
    fun extrasEndpointsParseSelfDeclarationsSecuritySupportAndNews() = runBlocking {
        signIn()
        server.enqueue(
            ok(
                """[{"id":"decl-1","anno":2026,"mensilitaRiferimento":"Ottobre 2026",
                "tipologiaEmissione":"Stipendio","importoNetto":"1520.00","autodichiarazione":true}]""",
            ),
        )
        val declarations = (api.paymentSelfDeclarations() as Outcome.Success).value
        assertEquals(1, declarations.size)
        assertEquals("decl-1", declarations.single().id)
        assertEquals(152_000L, declarations.single().amountCents)
        server.takeRequest()

        server.enqueue(
            ok("""{"mailValidata":true,"telefonoValidato":true,"otpValidato":true,"faseInnalzamentoSicurezza":"LIVELLO_2"}"""),
        )
        server.enqueue(
            ok("""[{"data":"09/12/2026 10:15","authenticationDescription":"SPID","esito":"OK"}]"""),
        )
        val security = (api.accountSecurity() as Outcome.Success).value!!
        assertEquals(true, security.emailValidated)
        assertEquals(true, security.otpEnabled)
        assertEquals(1, security.recentAccesses.size)
        assertEquals("/profilo/services/get-sicurezza-profilo", server.takeRequest().path)
        assertEquals("/spa/services/getUltimiAccessi", server.takeRequest().path)

        server.enqueue(
            ok("""[{"id":"r-1","requestProtocol":"PROT-99","date":"01/12/2026","area":"Stipendi","tematica":"Cedolino","statusRequestDesc":"In lavorazione"}]"""),
        )
        val requests = (api.supportRequests() as Outcome.Success).value
        assertEquals("PROT-99", requests.single().protocol)
        server.takeRequest()

        server.enqueue(
            ok("""{"news":[{"id":"n-1","titoloNews":"Calendario pagamenti","data":"05/12/2026","body":"<p>Esigibilità 23 dicembre</p>"}]}"""),
        )
        val news = (api.noipaNews() as Outcome.Success).value
        assertEquals("Calendario pagamenti", news.single().title)
        assertEquals("Esigibilità 23 dicembre", news.single().summary)
        assertEquals("/spa/services/getDynamicContents", server.takeRequest().path)
    }

    @Test
    fun fiscalYearDelegationsCollectingContractsAndSupportTaxonomyWork() = runBlocking {
        signIn()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/spa/services/getAnnoFiscale" -> ok("""{"annoFiscale":2026,"anni":[2026,2025]}""")
                "/spa/services/getAllRapportoLavoro" -> ok(
                    """[{"id":"c-1","amministrazione":"MIM","qualificaContrattuale":"Docente","descContract":"Tempo determinato",
                    "descModPay":"Bonifico bancario","bankName":"Intesa","iban":"IT60X0542811101000000123456","decorrenza":"01/09/2026"}]""",
                )
                "/spa/services/getDatiUtente" -> ok("""{"datiPersona":{}}""")
                "/spa/services/distribuzione-annua-ritenute" -> ok(
                    """[{"anno":2026,"ripartizioneImporti":[{"codRitenuta":"SIN01","descrizione":"Delega sindacale CISL","importo":"18.50"}]}]""",
                )
                "/spa/services/getRichieste" -> ok(
                    """[{"id":"ins-1","insuranceName":"Generali","insuranceCodWithholding":"ASS9","insuranceContractCode":"POL-77",
                    "insuranceDelegationStatus":"Attiva","insuranceEffetctiveDate":"01/01/2026","insuranceTotalAmount":"45.00"}]""",
                )
                "/spa/services/getSelectTipologiaSegnalazione" -> ok(
                    """[{"id":"T1","text":"Stipendio"},{"id":"T2","text":"Certificazione Unica"}]""",
                )
                "/spa/services/getAllAmministrazioneAssistenza" -> ok(
                    """[{"codeAdministration":"MIM","descriptionAdministration":"Ministero Istruzione"}]""",
                )
                else -> MockResponse().setResponseCode(404)
            }
        }

        val fiscal = (api.fiscalYearInfo() as Outcome.Success).value!!
        assertEquals(2026, fiscal.fiscalYear)
        assertEquals(listOf(2026, 2025), fiscal.availableYears)

        val contracts = (api.collectingContracts() as Outcome.Success).value
        assertEquals(1, contracts.size)
        assertEquals("Bonifico bancario", contracts.single().paymentMode)
        assertEquals("IT60 •••• 3456", contracts.single().ibanMasked)

        val delegations = (api.delegations() as Outcome.Success).value
        assertEquals(2, delegations.size)
        assertTrue(delegations.any { it.provider == "Generali" && it.amountCents == 4_500L })
        assertTrue(delegations.any { it.code == "SIN01" && it.category == "Sindacato" })

        val taxonomy = (api.supportTaxonomy() as Outcome.Success).value
        assertEquals(2, taxonomy.requestTypes.size)
        assertEquals("MIM", taxonomy.administrations.single().code)
        assertEquals("Ministero Istruzione", taxonomy.administrations.single().label)
    }

    @Test
    fun pdfWithLeadingBomIsNormalizedAndHtmlLoginRedirectIsUnauthorized() = runBlocking {
        signIn()
        val rawPdf = "%PDF-1.7\n".toByteArray() + ByteArray(200) { 3 }
        val bomPrefixed = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + rawPdf
        server.enqueue(payslipList("remote-bom"))
        val id = (api.payslips() as Outcome.Success).value.single().id
        server.takeRequest()

        server.enqueue(payslipList("remote-bom"))
        server.enqueue(MockResponse().setHeader("Content-Type", "application/pdf").setBody(okio.Buffer().write(bomPrefixed)))
        assertEquals(rawPdf.toList(), (api.payslipPdf(id) as Outcome.Success).value.toList())
        server.takeRequest()
        server.takeRequest()

        server.enqueue(payslipList("remote-bom"))
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "text/html; charset=utf-8")
                .setBody("<!DOCTYPE html><html><body>Login %PDF-1.7</body></html>"),
        )
        assertEquals(Outcome.Failure(AppError.Unauthorized), api.payslipPdf(id))
    }

    @Test
    fun schoolSessionHandlesConcurrentAbsorbAndRenewalSafely() = runBlocking {
        val session = SchoolSession("JSESSIONID=init")
        kotlinx.coroutines.coroutineScope {
            repeat(16) { index ->
                launch(kotlinx.coroutines.Dispatchers.Default) {
                    repeat(50) { step ->
                        session.absorb(listOf("C$index=val$step; Path=/"))
                        session.consumeRenewal()
                        assertTrue(session.header.contains("JSESSIONID=init"))
                    }
                }
            }
        }
        assertTrue(session.header.contains("C0="))
        assertTrue(session.header.contains("C15="))
    }
}
