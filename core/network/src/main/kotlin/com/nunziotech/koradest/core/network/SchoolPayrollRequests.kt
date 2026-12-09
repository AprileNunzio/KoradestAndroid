package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

internal object SchoolPayrollRequests {

    const val Origin = "https://noipa.mef.gov.it"
    const val SchoolRootReferrer = "$Origin/group/mypa/monitoraggio-contratti-scuola"
    private const val Base = "$Origin/MonitoraggioContrattiScuola/"
    private const val ContractsBaseReferrer = SchoolRootReferrer
    private const val PortletPrefix =
        "$ContractsBaseReferrer?p_p_id=MonitoraggioContrattiScuolaAmministrati_WAR_NoiPAMonitoraggioContrattiScuolaAmministratiportlet" +
            "&p_p_lifecycle=0&p_p_state=normal&p_p_mode=view&p_p_col_id=column-1&p_p_col_pos=1&p_p_col_count=3" +
            "&_MonitoraggioContrattiScuolaAmministrati_WAR_NoiPAMonitoraggioContrattiScuolaAmministratiportlet_jspPage="
    private const val ContractsReferrer = "${PortletPrefix}%2Fjsp%2FMonitoraggioContratti.jsp"
    private const val InstallmentReferrer = "${PortletPrefix}%2Fjsp%2FDettaglioRata.jsp"
    private const val SeveranceReferrer = "${PortletPrefix}%2Fjsp%2FMonitoraggioTFR.jsp"
    private const val PaymentsReferrer = "$Origin/group/mypa/consultazione-rata-amministrati"

    fun isValidTaxCode(value: String): Boolean = NoipaInputSanitizer.isValidTaxCode(value)

    fun isValidYear(year: Int): Boolean = NoipaInputSanitizer.isValidYear(year)

    fun referrer(section: SchoolPayrollSection): String = when (section) {
        SchoolPayrollSection.CONTRACTS -> ContractsReferrer
        SchoolPayrollSection.SEVERANCE -> SeveranceReferrer
        SchoolPayrollSection.INSTALLMENTS -> InstallmentReferrer
        SchoolPayrollSection.PAYMENTS -> PaymentsReferrer
    }

    fun url(section: SchoolPayrollSection, year: Int, taxCode: String, nowMillis: Long, base: String = Base): HttpUrl {
        val builder = (base + path(section)).toHttpUrl().newBuilder()
        params(section, year, taxCode).forEach { (key, value) -> builder.addQueryParameter(key, value) }
        builder.addQueryParameter("_", nowMillis.toString())
        return builder.build()
    }

    fun paymentOrder(reference: PaymentReference, base: String = Base): HttpUrl =
        paymentUrl(base, "getDettaglioOrdiniDiPagamentoDatiOrdine", reference, "prgEmissione")

    fun paymentMethodForPayslip(reference: PaymentReference, base: String = Base): HttpUrl =
        paymentUrl(base, "getDettaglioModalitaPagamentoCedolino", reference, "progressivoEmissione")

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

    fun installmentDetail(
        periodKey: String,
        taxCode: String,
        contractId: String,
        nowMillis: Long,
        base: String = Base,
    ): HttpUrl = (base + "dettagliorata/getDettaglioRata").toHttpUrl().newBuilder()
        .addQueryParameter("codiceScuola", "")
        .addQueryParameter("cognome", "")
        .addQueryParameter("nome", "")
        .addQueryParameter("iscrizione", "")
        .addQueryParameter("ufficio", "")
        .addQueryParameter("provincia", "")
        .addQueryParameter("ruolo", "1")
        .addQueryParameter("mese", "")
        .addQueryParameter("anno", "")
        .addQueryParameter("statoRata", "")
        .addQueryParameter("codiceFiscale", taxCode)
        .addQueryParameter("rata", periodKey)
        .addQueryParameter("idContratto", contractId)
        .addQueryParameter("cf", taxCode)
        .addQueryParameter("_", nowMillis.toString())
        .build()

    fun installmentHeader(periodKey: String, contractId: String, base: String = Base): HttpUrl =
        (base + "monitoraggiocontratti/intestazioneRataContratto").toHttpUrl().newBuilder()
            .addQueryParameter("id", contractId)
            .addQueryParameter("rata", periodKey)
            .build()

    fun installmentEarnings(periodKey: String, contractId: String, nowMillis: Long, base: String = Base): HttpUrl =
        contractInstallmentUrl(base, "dettaglioRata", periodKey, contractId, nowMillis)

    fun installmentWithholdings(periodKey: String, contractId: String, nowMillis: Long, base: String = Base): HttpUrl =
        contractInstallmentUrl(base, "dettaglioRitenute", periodKey, contractId, nowMillis)

    fun installmentReductions(periodKey: String, contractId: String, nowMillis: Long, base: String = Base): HttpUrl =
        contractInstallmentUrl(base, "dettaglioRiduzioni", periodKey, contractId, nowMillis)

    fun installmentAdjustments(periodKey: String, contractId: String, nowMillis: Long, base: String = Base): HttpUrl =
        contractInstallmentUrl(base, "conguagli", periodKey, contractId, nowMillis)

    fun contractDetail(contractId: String, base: String = Base): HttpUrl =
        (base + "monitoraggiocontratti/dettaglioContratto2").toHttpUrl().newBuilder()
            .addQueryParameter("id", contractId)
            .build()

    fun contractInstallments(contractId: String, nowMillis: Long, base: String = Base): HttpUrl =
        (base + "monitoraggiocontratti/datiEconomici").toHttpUrl().newBuilder()
            .addQueryParameter("id", contractId)
            .addQueryParameter("_", nowMillis.toString())
            .build()

    fun contractVsg(contractId: String, nowMillis: Long, base: String = Base): HttpUrl =
        (base + "monitoraggiocontratti/listaVSG").toHttpUrl().newBuilder()
            .addQueryParameter("id", contractId)
            .addQueryParameter("_", nowMillis.toString())
            .build()

    fun severanceDetail(tfrId: String, nowMillis: Long, base: String = Base): HttpUrl =
        (base + "monitoraggioTFR/tabellaDettaglioTFR").toHttpUrl().newBuilder()
            .addQueryParameter("id", tfrId)
            .addQueryParameter("_", nowMillis.toString())
            .build()

    fun schoolMenu(base: String = Base): HttpUrl =
        (base + "getMenuAmministrati").toHttpUrl()

    private fun contractInstallmentUrl(
        base: String,
        name: String,
        periodKey: String,
        contractId: String,
        nowMillis: Long,
    ): HttpUrl = (base + "monitoraggiocontratti/" + name).toHttpUrl().newBuilder()
        .addQueryParameter("id", contractId)
        .addQueryParameter("rata", periodKey)
        .addQueryParameter("_", nowMillis.toString())
        .build()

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
