package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object PaymentDetailMapper {

    private const val AccountTail = 4
    private const val MaxValueLength = 200

    fun map(
        reference: PaymentReference,
        order: JsonElement,
        method: JsonElement?,
        contracts: List<List<String>> = emptyList(),
        reductions: List<List<String>> = emptyList(),
    ): PaymentDetail? {
        val data = order as? JsonObject ?: return null
        val net = data.cents("impNetto") ?: return null
        val payment = method as? JsonObject
        val account = payment?.text("numeroContoCorrente").orEmpty().filter(Char::isLetterOrDigit)
        return PaymentDetail(
            reference = reference,
            netCents = net,
            irpefCents = data.cents("totaleIrpefNetta"),
            payableOn = parseDate(data.text("dataEsigibilita")),
            collectedOn = parseDate(data.text("dataRiscossione")),
            orderNumber = meaningful(data, "numOrdinePagam"),
            officeCode = value(data, "codSimpi"),
            method = payment?.let { value(it, "decodificaModalitaDiPagamento") }.orEmpty()
                .takeUnless { it.all(Char::isDigit) }.orEmpty(),
            bank = payment?.let { value(it, "bancaPosta") }.orEmpty(),
            branch = payment?.let { value(it, "indirizzo") }.orEmpty(),
            accountLastFour = if (account.length >= AccountTail) account.takeLast(AccountTail) else "",
            receipt = meaningful(data, "croQuietanza"),
            emissionMonth = value(data, "rataEmissione"),
            chapter = meaningful(data, "capStip"),
            spendingCode = meaningful(data, "codCspesa"),
            bankOfItalyId = meaningful(data, "identBancaItalia"),
            mandateNumber = meaningful(data, "numPg"),
            reversalCode = meaningful(data, "codStornoBdi"),
            reversalDate = meaningful(data, "dataRifStorno"),
            cancelled = meaningful(data, "rataElabAnnull").isNotEmpty(),
            ibanPrefix = payment?.let { value(it, "ibanCin") }.orEmpty(),
            abiCab = payment?.let { value(it, "abiCab") }.orEmpty(),
            contracts = contracts,
            reductions = reductions,
            revision = PaymentDetail.Revision,
        )
    }

    private fun meaningful(data: JsonObject, key: String): String =
        value(data, key).takeUnless { text -> text.all { it == '0' } }.orEmpty()

    private fun value(data: JsonObject, key: String): String = data.text(key).orEmpty().take(MaxValueLength)
}
