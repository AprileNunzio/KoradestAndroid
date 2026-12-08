package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

internal object SchoolPayrollRequests {

    const val Origin = "https://noipa.mef.gov.it"
    private const val Base = "$Origin/MonitoraggioContrattiScuola/"
    private const val ContractsReferrer = "$Origin/group/mypa/monitoraggio-contratti-scuola"
    private const val PaymentsReferrer = "$Origin/group/mypa/consultazione-rata-amministrati"
    private val TaxCodePattern = Regex("^[A-Z0-9]{16}$")
    private val YearRange = 2000..2100

    fun isValidTaxCode(value: String): Boolean = TaxCodePattern.matches(value)

    fun isValidYear(year: Int): Boolean = year in YearRange

    fun referrer(section: SchoolPayrollSection): String = when (section) {
        SchoolPayrollSection.CONTRACTS, SchoolPayrollSection.SEVERANCE -> ContractsReferrer
        SchoolPayrollSection.INSTALLMENTS, SchoolPayrollSection.PAYMENTS -> PaymentsReferrer
    }

    fun url(section: SchoolPayrollSection, year: Int, taxCode: String, nowMillis: Long, base: String = Base): HttpUrl {
        val builder = (base + path(section)).toHttpUrl().newBuilder()
        params(section, year, taxCode).forEach { (key, value) -> builder.addQueryParameter(key, value) }
        builder.addQueryParameter("_", nowMillis.toString())
        return builder.build()
    }

    fun paymentOrder(reference: PaymentReference, base: String = Base): HttpUrl =
        paymentUrl(base, "getDettaglioOrdiniDiPagamentoDatiOrdine", reference, "prgEmissione")

    fun paymentMethod(reference: PaymentReference, base: String = Base): HttpUrl =
        paymentUrl(base, "getDettaglioModalitaPagamentoUltime", reference, "progressivoEmissione")

    fun paymentContracts(reference: PaymentReference, nowMillis: Long, base: String = Base): HttpUrl =
        paymentUrl(base, "getOrdineDiPagamentoListaContratti", reference, "prgEmissione").newBuilder()
            .addQueryParameter("checkReligione", "N")
            .addQueryParameter("_", nowMillis.toString())
            .build()

    fun paymentReductions(reference: PaymentReference, nowMillis: Long, base: String = Base): HttpUrl =
        paymentUrl(base, "getRiduzioni", reference, "prgEmissione").newBuilder()
            .addQueryParameter("_", nowMillis.toString())
            .build()

    fun installmentDetail(periodKey: String, detailRef: List<String>, nowMillis: Long, base: String = Base): HttpUrl =
        installmentUrl(base, "getDettaglioRata", periodKey, detailRef, nowMillis)

    fun installmentEarnings(periodKey: String, detailRef: List<String>, nowMillis: Long, base: String = Base): HttpUrl =
        installmentUrl(base, "getVociRetribuite", periodKey, detailRef, nowMillis)

    fun installmentWithholdings(periodKey: String, detailRef: List<String>, nowMillis: Long, base: String = Base): HttpUrl =
        installmentUrl(base, "getRitenute", periodKey, detailRef, nowMillis)

    fun installmentReductions(periodKey: String, detailRef: List<String>, nowMillis: Long, base: String = Base): HttpUrl =
        installmentUrl(base, "getRiduzioni", periodKey, detailRef, nowMillis)

    private fun installmentUrl(
        base: String,
        name: String,
        periodKey: String,
        detailRef: List<String>,
        nowMillis: Long,
    ): HttpUrl = (base + "dettagliorata/" + name).toHttpUrl().newBuilder().apply {
        addQueryParameter("rata", periodKey)
        detailRef.getOrNull(0)?.takeIf { it.isNotBlank() }?.let { addQueryParameter("iscrizione", it) }
        detailRef.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { addQueryParameter("codContratto", it) }
        detailRef.getOrNull(2)?.takeIf { it.isNotBlank() }?.let { addQueryParameter("prgRata", it) }
        addQueryParameter("_", nowMillis.toString())
    }.build()

    private fun paymentUrl(base: String, name: String, reference: PaymentReference, emissionKey: String): HttpUrl =
        (base + "consultazioneordinidipagamento/" + name).toHttpUrl().newBuilder()
            .addQueryParameter("iscrizione", reference.enrolment)
            .addQueryParameter("rata", reference.installment)
            .addQueryParameter(emissionKey, reference.emission)
            .build()

    private fun path(section: SchoolPayrollSection): String = when (section) {
        SchoolPayrollSection.INSTALLMENTS -> "dettagliorata/getRate"
        SchoolPayrollSection.CONTRACTS -> "monitoraggiocontratti/tabellaContratti"
        SchoolPayrollSection.PAYMENTS -> "consultazioneordinidipagamento/getListaOrdiniDiPagamento"
        SchoolPayrollSection.SEVERANCE -> "monitoraggioTFR/tabellaContrattiTFR"
    }

    private fun params(section: SchoolPayrollSection, year: Int, taxCode: String): List<Pair<String, String>> {
        val start = "01/09/$year"
        val end = "31/08/${year + 1}"
        return when (section) {
            SchoolPayrollSection.INSTALLMENTS -> listOf(
                "codiceScuola" to "", "cognome" to "", "nome" to "", "iscrizione" to "", "ufficio" to "",
                "provincia" to "", "ruolo" to "1", "mese" to "", "anno" to year.toString(), "statoRata" to "",
                "codiceFiscale" to taxCode, "rata" to year.toString(),
            )
            SchoolPayrollSection.CONTRACTS -> listOf(
                "codiceContratto" to "", "dataDecGiuridica" to start, "dataScadenza" to end, "statolavorazione" to "",
                "numeroProtocollo" to "", "dataContratto" to "", "codiceScuola" to "", "cognome" to "", "nome" to "",
                "iscrizione" to "", "tipoContratto" to "", "ufficio" to "", "provincia" to "", "ruolo" to "1",
                "codiceFiscale" to taxCode,
            )
            SchoolPayrollSection.PAYMENTS -> listOf(
                "codiceFiscale" to taxCode, "codiceScuola" to "", "cognome" to "", "nome" to "", "iscrizione" to "",
                "ufficio" to "", "provincia" to "", "provinciaRic" to "", "mese" to "", "anno" to year.toString(),
                "statoOrdinePagamento" to "", "ruolo" to "1",
            )
            SchoolPayrollSection.SEVERANCE -> listOf(
                "codiceContratto" to "", "dataDecGiuridica" to start, "dataScadenza" to end, "statoLavorazione" to "",
                "codiceScuola" to "", "cognome" to "", "nome" to "", "iscrizione" to "", "tipoModello" to "",
                "ufficio" to "", "provincia" to "", "ruolo" to "1", "codiceFiscale" to taxCode,
            )
        }
    }
}
