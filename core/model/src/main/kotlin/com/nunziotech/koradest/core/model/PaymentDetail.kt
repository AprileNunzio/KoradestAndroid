@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

@Serializable
data class PaymentReference(
    val enrolment: String,
    val installment: String,
    val emission: String,
) {
    companion object {
        private val Digits = Regex("^\\d{1,12}$")
        private val Installment = Regex("^\\d{6}$")

        fun from(values: List<String>): PaymentReference? {
            if (values.size < Parts) return null
            val (enrolment, installment, emission) = values
            if (!Digits.matches(enrolment) || !Installment.matches(installment) || !Digits.matches(emission)) return null
            return PaymentReference(enrolment, installment, emission)
        }

        private const val Parts = 3
    }
}

@Serializable
data class PaymentDetail(
    val reference: PaymentReference,
    val netCents: Long,
    val irpefCents: Long?,
    val payableOn: LocalDate?,
    val collectedOn: LocalDate?,
    val orderNumber: String,
    val officeCode: String,
    val method: String,
    val bank: String,
    val branch: String,
    val accountLastFour: String,
    val receipt: String,
    val emissionMonth: String = "",
    val chapter: String = "",
    val spendingCode: String = "",
    val bankOfItalyId: String = "",
    val mandateNumber: String = "",
    val reversalCode: String = "",
    val reversalDate: String = "",
    val cancelled: Boolean = false,
    val ibanPrefix: String = "",
    val abiCab: String = "",
    val latestMethod: String = "",
    val latestBank: String = "",
    val latestBranch: String = "",
    val latestAccountLastFour: String = "",
    val latestIbanPrefix: String = "",
    val latestAbiCab: String = "",
    val contracts: List<List<String>> = emptyList(),
    val reductions: List<List<String>> = emptyList(),
    val revision: Int = 0,
    val summaryOnly: Boolean = false,
) {
    val isOutdated: Boolean
        get() = revision < Revision

    val isSettled: Boolean
        get() = collectedOn != null || cancelled

    fun effectiveCollectedOn(today: LocalDate): LocalDate? =
        collectedOn?.takeUnless { it.isAfter(today) }

    fun isSettledOn(today: LocalDate): Boolean =
        cancelled || effectiveCollectedOn(today) != null

    companion object {
        const val Revision = 3
    }
}
