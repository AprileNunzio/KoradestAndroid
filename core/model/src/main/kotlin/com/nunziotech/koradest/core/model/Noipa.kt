package com.nunziotech.koradest.core.model

import java.time.LocalDate
import java.time.YearMonth

data class PayslipLine(
    val code: String,
    val description: String,
    val amountCents: Long,
)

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
)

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
)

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

data class NoipaProfile(
    val displayName: String,
    val qualification: String,
    val salaryBracket: String,
    val paymentMethod: String,
    val ibanLastFour: String,
)

data class NoipaSnapshot(
    val profile: NoipaProfile?,
    val payslips: List<Payslip>,
    val certificates: List<TaxCertificate>,
    val upcomingPayments: List<UpcomingPayment>,
)
