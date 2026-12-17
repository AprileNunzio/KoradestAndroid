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
        payslipMethod: JsonElement? = null,
    ): PaymentDetail? {
        val data = order as? JsonObject ?: return null
        val net = data.cents("impNetto") ?: return null
        val latest = extractBank(method as? JsonObject)
        val historical = extractBank(payslipMethod as? JsonObject)
        val primary = if (historical.hasData) historical else latest
        return PaymentDetail(
            reference = reference,
            netCents = net,
            irpefCents = data.cents("totaleIrpefNetta"),
            payableOn = parseDate(data.text("dataEsigibilita")),
            collectedOn = parseDate(data.text("dataRiscossione")),
            orderNumber = meaningful(data, "numOrdinePagam"),
            officeCode = value(data, "codSimpi"),
            method = primary.method,
            bank = primary.bank,
            branch = primary.branch,
            accountLastFour = primary.accountLastFour,
            receipt = meaningful(data, "croQuietanza"),
            emissionMonth = value(data, "rataEmissione"),
            chapter = meaningful(data, "capStip"),
            spendingCode = meaningful(data, "codCspesa"),
            bankOfItalyId = meaningful(data, "identBancaItalia"),
            mandateNumber = meaningful(data, "numPg"),
            reversalCode = meaningful(data, "codStornoBdi"),
            reversalDate = meaningful(data, "dataRifStorno"),
            cancelled = meaningful(data, "rataElabAnnull").isNotEmpty(),
            ibanPrefix = primary.ibanPrefix,
            abiCab = primary.abiCab,
            latestMethod = latest.method,
            latestBank = latest.bank,
            latestBranch = latest.branch,
            latestAccountLastFour = latest.accountLastFour,
            latestIbanPrefix = latest.ibanPrefix,
            latestAbiCab = latest.abiCab,
            contracts = contracts,
            reductions = reductions,
            revision = PaymentDetail.Revision,
        )
    }

    private data class BankFields(
        val method: String = "",
        val bank: String = "",
        val branch: String = "",
        val accountLastFour: String = "",
        val ibanPrefix: String = "",
        val abiCab: String = "",
    ) {
        val hasData: Boolean
            get() = method.isNotBlank() || bank.isNotBlank() || accountLastFour.isNotBlank()
    }

    private fun extractBank(payment: JsonObject?): BankFields {
        if (payment == null) return BankFields()
        val account = payment.text("numeroContoCorrente").orEmpty().filter(Char::isLetterOrDigit)
        return BankFields(
            method = value(payment, "decodificaModalitaDiPagamento").takeUnless { it.all(Char::isDigit) }.orEmpty(),
            bank = value(payment, "bancaPosta"),
            branch = value(payment, "indirizzo"),
            accountLastFour = if (account.length >= AccountTail) account.takeLast(AccountTail) else "",
            ibanPrefix = value(payment, "ibanCin"),
            abiCab = value(payment, "abiCab"),
        )
    }

    private fun meaningful(data: JsonObject, key: String): String =
        value(data, key).takeUnless { text -> text.all { it == '0' } }.orEmpty()

    private fun value(data: JsonObject, key: String): String = data.text(key).orEmpty().take(MaxValueLength)
}
