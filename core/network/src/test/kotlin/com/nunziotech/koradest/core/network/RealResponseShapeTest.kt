package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.Outcome
import java.time.Instant
import java.time.YearMonth
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RealResponseShapeTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()
    private lateinit var api: OkHttpNoipaApi

    @Before
    fun setUp() {
        server.start()
        val sessions = NetworkTestSupport.sessionStore(folder.root, MutableClock(Instant.parse("2026-11-25T10:00:00Z")))
        runBlocking { sessions.save("JSESSIONID=abc") }
        api = OkHttpNoipaApi(OkHttpClient.Builder().followRedirects(false).build(), sessions, server.url("/spa/services/"))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)

    @Test
    fun profileNestedUnderPersonDataIsRead() = runBlocking {
        server.enqueue(json("""{"esito":"OK","datiPersona":{"nome":"Anna","cognome":"Verdi"},"extraParams":{}}"""))
        val profile = (api.profile() as Outcome.Success).value
        assertEquals("Anna Verdi", profile?.displayName)
    }

    @Test
    fun unreadableProfileDoesNotFailTheWholeSync() = runBlocking {
        server.enqueue(json("""{"esito":"OK"}"""))
        assertNull((api.profile() as Outcome.Success).value)
    }

    @Test
    fun payslipFromListEndpointUsesReferenceMonthAndIndexKeys() = runBlocking {
        server.enqueue(
            json(
                """{"list":[{"id":"77","index":"idx1","importoNetto":"1.523,45","mensilitaRiferimento":"Ottobre 2026",
                "amministrazioneTitolarePagamento":"MIM","tipologiaEmissione":"Ordinaria","dataProduzione":"12/10/2026"}],"totalItems":1}""",
            ),
        )
        val payslip = (api.payslips() as Outcome.Success).value.single()
        assertEquals(YearMonth.of(2026, 10), payslip.referenceMonth)
        assertEquals("idx1", payslip.indexName)
        assertEquals("MIM", payslip.administration)
        assertEquals(152_345L, payslip.netCents)
        assertNotNull(payslip.producedOn)
    }

    @Test
    fun referencePeriodAcceptsCompactNumericAndNamedForms() {
        assertEquals(YearMonth.of(2026, 3), ReferencePeriod.parse("202603"))
        assertEquals(YearMonth.of(2026, 3), ReferencePeriod.parse("03/2026"))
        assertEquals(YearMonth.of(2026, 3), ReferencePeriod.parse("2026 - 3"))
        assertEquals(YearMonth.of(2026, 3), ReferencePeriod.parse("Marzo 2026"))
        assertNull(ReferencePeriod.parse("n/d"))
    }
}
