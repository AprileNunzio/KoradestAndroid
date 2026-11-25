package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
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

    @Test
    fun payslipsAreMappedWithExactCentsAndLines() = runBlocking {
        signIn()
        server.enqueue(
            json(
                """{"list":[{"id":"P1","indexName":"idx","anno":2026,"mese":10,"importoNetto":1523.45,
                "totaleCompetenze":2100.10,"totaleRitenute":576.65,"tipologiaEmissione":"Ordinaria",
                "amministrazione":"MIM","dataProduzione":"2026-10-12","dataEsigibilita":"23/10/2026",
                "competenze":[{"codice":"001","descrizione":"Stipendio","importo":2000.00},{"codice":"002","descrVoce":"Indennita","importoEuro":"100,10"}],
                "ritenute":[{"codice":"R1","descrizione":"IRPEF","importo":400.5}]}]}""",
            ),
        )
        val payslip = (api.payslips() as Outcome.Success).value.single()
        assertEquals("P1", payslip.id)
        assertEquals(YearMonth.of(2026, 10), payslip.referenceMonth)
        assertEquals(152_345L, payslip.netCents)
        assertEquals(210_010L, payslip.grossCents)
        assertEquals(57_665L, payslip.deductionsCents)
        assertEquals(LocalDate.of(2026, 10, 12), payslip.producedOn)
        assertEquals(LocalDate.of(2026, 10, 23), payslip.payableOn)
        assertEquals(listOf(200_000L, 10_010L), payslip.earnings.map { it.amountCents })
        assertEquals("Indennita", payslip.earnings[1].description)
        assertEquals(40_050L, payslip.deductions.single().amountCents)
    }

    @Test
    fun requestCarriesSessionCookiesAndPathAndQuery() = runBlocking {
        signIn()
        server.enqueue(json("""{"list":[]}"""))
        api.payslips()
        val request = server.takeRequest()
        assertEquals("/spa/services/getUltimiCedolini?numeroCedolini=36", request.path)
        assertEquals("JSESSIONID=abc; LtpaToken2=xyz", request.getHeader("Cookie"))
    }

    @Test
    fun itemsMissingMandatoryFieldsAreSkippedInsteadOfInventingValues() = runBlocking {
        signIn()
        server.enqueue(
            json(
                """{"list":[{"id":"A","anno":2026,"mese":5},{"anno":2026,"mese":5,"importoNetto":10},
                {"id":"B","anno":2026,"mese":13,"importoNetto":10},{"id":"C","anno":2026,"mese":5,"importoNetto":10}]}""",
            ),
        )
        val payslips = (api.payslips() as Outcome.Success).value
        assertEquals(listOf("C"), payslips.map { it.id })
        assertEquals(10_000L - 9_000L, payslips.single().grossCents)
    }

    @Test
    fun profileKeepsOnlyLastFourIbanDigits() = runBlocking {
        signIn()
        server.enqueue(json("""{"data":{"nome":"Mario","cognome":"Rossi","iban":"IT60X0542811101000000123456","classeStipendiale":"0-8"}}"""))
        val profile = (api.profile() as Outcome.Success).value!!
        assertEquals("Mario Rossi", profile.displayName)
        assertEquals("3456", profile.ibanLastFour)
        assertEquals("", profile.qualification)
        assertEquals("0-8", profile.salaryBracket)
    }

    @Test
    fun certificatesAndUpcomingPaymentsAreMapped() = runBlocking {
        signIn()
        server.enqueue(json("""{"list":[{"id":"C1","annoRif":2025,"redditoLavoroDipendente":21000.5,"ritenuteIrpef":3000,"tfr":1500.25}]}"""))
        val certificate = (api.certificates() as Outcome.Success).value.single()
        assertEquals(2025, certificate.taxYear)
        assertEquals(2026, certificate.certificationYear)
        assertEquals(2_100_050L, certificate.employmentIncomeCents)
        assertEquals(150_025L, certificate.severanceCents)
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertTrue(post.body.readUtf8().contains("\"currentPage\":1"))

        server.enqueue(json("""{"data":[{"rata":"202611","impNetto":1500.0,"dataEsigibilita":"2026-11-23","codSimpi":"S1","numOrdinePagam":"O1"},{"rata":"","impNetto":0}]}"""))
        val payment = (api.upcomingPayments() as Outcome.Success).value.single()
        assertEquals(YearMonth.of(2026, 11), payment.period)
        assertEquals(150_000L, payment.netCents)
        assertEquals("S1", payment.sidiCode)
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
    fun pdfIsValidatedByMagicBytesAndSize() = runBlocking {
        signIn()
        val pdf = "%PDF-1.7\n".toByteArray() + ByteArray(200) { 1 }
        server.enqueue(MockResponse().setBody(okio.Buffer().write(pdf)))
        assertEquals(pdf.toList(), (api.payslipPdf("idx name", "P/1") as Outcome.Success).value.toList())
        val request = server.takeRequest()
        assertEquals("/spa/services/downloadPDFCedolino?indexName=idx%20name&idCedolino=P%2F1", request.path)
        server.enqueue(MockResponse().setBody("<html>" + "x".repeat(200) + "</html>"))
        assertEquals(Outcome.Failure(AppError.Parsing), api.payslipPdf("i", "1"))
        server.enqueue(MockResponse().setBody("%PDF-"))
        assertEquals(Outcome.Failure(AppError.Parsing), api.payslipPdf("i", "1"))
    }
}
