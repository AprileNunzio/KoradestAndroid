package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object PaymentDetailMapper {

    private const val AccountTail = 4
    private const val MaxValueLength = 200

    fun map(reference: PaymentReference, order: JsonElement, method: JsonElement?): PaymentDetail? {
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
            orderNumber = value(data, "numOrdinePagam").takeUnless { it == "0" }.orEmpty(),
            officeCode = value(data, "codSimpi"),
            method = payment?.let { value(it, "decodificaModalitaDiPagamento") }.orEmpty()
                .takeUnless { it.all(Char::isDigit) }.orEmpty(),
            bank = payment?.let { value(it, "bancaPosta") }.orEmpty(),
            branch = payment?.let { value(it, "indirizzo") }.orEmpty(),
            accountLastFour = if (account.length >= AccountTail) account.takeLast(AccountTail) else "",
            receipt = value(data, "croQuietanza").takeUnless { it == "0" }.orEmpty(),
        )
    }

    private fun value(data: JsonObject, key: String): String = data.text(key).orEmpty().take(MaxValueLength)
}
