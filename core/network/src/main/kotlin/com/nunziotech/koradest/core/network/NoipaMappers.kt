package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.YearMonth
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object NoipaMappers {

    fun profile(root: JsonObject): NoipaProfile? {
        val candidates = JsonSearch.objects(root)
        val name = listOfNotNull(
            candidates.firstNotNullOfOrNull { it.text("nome") },
            candidates.firstNotNullOfOrNull { it.text("cognome") },
        ).joinToString(" ")
        if (name.isBlank()) return null
        val data = JsonObject(candidates.fold(emptyMap<String, JsonElement>()) { acc, item -> item + acc })
        val iban = data.text("iban").orEmpty().filter { it.isLetterOrDigit() }
        return NoipaProfile(
            displayName = name,
            qualification = data.text("qualificaDescrizione").orEmpty(),
            salaryBracket = data.text("classeStipendiale").orEmpty(),
            paymentMethod = data.text("modalitaPagamentoDescrizione").orEmpty(),
            ibanLastFour = if (iban.length >= IbanTail) iban.takeLast(IbanTail) else "",
        )
    }

    fun payslips(items: JsonArray): List<Payslip> = items.mapNotNull { it.asObject?.let(::payslip) }

    private fun payslip(item: JsonObject): Payslip? {
        val id = item.text("id", "idCedolino") ?: return null
        val period = ReferencePeriod.parse(item.text("mensilitaRiferimento", "meseRiferimento"))
        val year = item.int("anno", "annoRif") ?: period?.year ?: parseDate(item.text("dataProduzione"))?.year ?: return null
        val month = (item.int("mese", "meseRif") ?: period?.monthValue ?: parseDate(item.text("dataProduzione"))?.monthValue)
            ?.takeIf { it in 1..12 } ?: return null
        val net = item.cents("importoNetto", "netto") ?: return null
        val earnings = lines(item.array("competenze", "vociCompetenze"))
        val deductions = lines(item.array("ritenute", "vociRitenute"))
        val gross = item.cents("totaleCompetenze", "lordo") ?: earnings.sumOf { it.amountCents }.takeIf { it > 0L } ?: net
        val withheld = item.cents("totaleRitenute") ?: (gross - net).coerceAtLeast(0L)
        return Payslip(
            id = id,
            indexName = item.text("indexName", "index").orEmpty(),
            referenceMonth = YearMonth.of(year, month),
            netCents = net,
            grossCents = gross,
            deductionsCents = withheld,
            issueType = item.text("tipologiaEmissione", "tipoEmissione").orEmpty(),
            administration = item.text("amministrazione", "amministrazioneTitolarePagamento").orEmpty(),
            producedOn = parseDate(item.text("dataProduzione")),
            payableOn = parseDate(item.text("dataEsigibilita")),
            earnings = earnings,
            deductions = deductions,
            pdfStored = false,
        )
    }

    private fun lines(array: JsonArray?): List<PayslipLine> = array.orEmpty().mapNotNull { element ->
        val obj = element.asObject ?: return@mapNotNull null
        val amount = obj.cents("importo", "importoEuro") ?: return@mapNotNull null
        PayslipLine(
            code = obj.text("codice").orEmpty(),
            description = obj.text("descrizione", "descrVoce").orEmpty(),
            amountCents = amount,
        )
    }

    fun certificates(items: JsonArray): List<TaxCertificate> = items.mapNotNull { element ->
        val item = element.asObject ?: return@mapNotNull null
        val id = item.text("id", "idCu") ?: return@mapNotNull null
        val taxYear = item.int("annoRif", "annoFiscale") ?: return@mapNotNull null
        TaxCertificate(
            id = id,
            taxYear = taxYear,
            certificationYear = item.int("annoCertificazione") ?: (taxYear + 1),
            employmentIncomeCents = item.cents("redditoLavoroDipendente", "redditoLavoroDip") ?: 0L,
            irpefWithheldCents = item.cents("ritenuteIrpef", "totaleIrpefNetta") ?: 0L,
            regionalSurtaxCents = item.cents("addizionaleRegionale", "addizionaleReg") ?: 0L,
            municipalSurtaxCents = item.cents("addizionaleComunale", "addizionaleCom") ?: 0L,
            municipalAdvanceCents = item.cents("accontoComunale") ?: 0L,
            integrativeTreatmentCents = item.cents("trattamentoIntegrativo") ?: 0L,
            severanceCents = item.cents("tfrMaturato", "tfr") ?: 0L,
        )
    }

    fun upcomingPayments(items: JsonArray): List<UpcomingPayment> = items.mapNotNull { element ->
        val item = element.asObject ?: return@mapNotNull null
        val installment = item.text("rata").orEmpty()
        val net = item.cents("impNetto", "importoNetto") ?: 0L
        if (net <= 0L && installment.isEmpty()) return@mapNotNull null
        UpcomingPayment(
            installment = installment,
            period = periodOf(installment),
            netCents = net,
            irpefCents = item.cents("totaleIrpefNetta") ?: 0L,
            payableOn = parseDate(item.text("dataEsigibilita")),
            orderNumber = item.text("numOrdinePagam", "ordinePagamento").orEmpty(),
            sidiCode = item.text("codSimpi", "codiceSidi").orEmpty(),
            status = item.text("codStatoAssegno", "stato").orEmpty(),
        )
    }

    private fun periodOf(installment: String): YearMonth? {
        if (installment.length != InstallmentLength || !installment.all { it.isDigit() }) return null
        val month = installment.substring(4).toInt()
        return if (month in 1..12) YearMonth.of(installment.substring(0, 4).toInt(), month) else null
    }

    private const val IbanTail = 4
    private const val InstallmentLength = 6
}
