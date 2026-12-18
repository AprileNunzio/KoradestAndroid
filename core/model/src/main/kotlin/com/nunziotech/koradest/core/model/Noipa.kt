@file:UseSerializers(LocalDateSerializer::class, YearMonthSerializer::class, InstantSerializer::class)

package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate
import java.time.YearMonth

@Serializable
data class PayslipLine(
    val code: String,
    val description: String,
    val amountCents: Long,
)

@Serializable
data class Payslip(
    val id: String,
    val indexName: String,
    val referenceMonth: YearMonth,
    val netCents: Long,
    val grossCents: Long,
    val deductionsCents: Long,
    val issueType: String,
    val administration: String,
    val producedOn: LocalDate?,
    val payableOn: LocalDate?,
    val earnings: List<PayslipLine>,
    val deductions: List<PayslipLine>,
    val pdfStored: Boolean,
    val messageSummary: String = "",
    val messageIds: List<String> = emptyList(),
) {
    val hasBreakdown: Boolean
        get() = earnings.isNotEmpty() || deductions.isNotEmpty() || deductionsCents != 0L || grossCents != netCents

    val hasOfficialMessages: Boolean
        get() = messageIds.isNotEmpty() || messageSummary.isNotBlank()
}

@Serializable
data class TaxCertificate(
    val id: String,
    val taxYear: Int,
    val certificationYear: Int,
    val employmentIncomeCents: Long,
    val irpefWithheldCents: Long,
    val regionalSurtaxCents: Long,
    val municipalSurtaxCents: Long,
    val municipalAdvanceCents: Long,
    val integrativeTreatmentCents: Long,
    val severanceCents: Long,
) {
    val hasReadAmounts: Boolean
        get() = employmentIncomeCents > 0L || irpefWithheldCents > 0L
}

@Serializable
data class UpcomingPayment(
    val installment: String,
    val period: YearMonth?,
    val netCents: Long,
    val irpefCents: Long,
    val payableOn: LocalDate?,
    val orderNumber: String,
    val sidiCode: String,
    val status: String,
)

@Serializable
data class NoipaProfile(
    val displayName: String,
    val qualification: String,
    val salaryBracket: String,
    val paymentMethod: String,
    val ibanLastFour: String,
)

@Serializable
data class NoipaSnapshot(
    val profile: NoipaProfile?,
    val payslips: List<Payslip>,
    val certificates: List<TaxCertificate>,
    val upcomingPayments: List<UpcomingPayment>,
)
