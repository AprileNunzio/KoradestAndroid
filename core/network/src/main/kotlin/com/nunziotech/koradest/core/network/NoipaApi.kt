package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.TaxCertificate

interface NoipaApi {
    suspend fun profile(): Outcome<NoipaProfile?>
    suspend fun payslips(): Outcome<List<Payslip>>
    suspend fun certificates(): Outcome<List<TaxCertificate>>
    suspend fun personalRecords(): Outcome<List<NoipaRecord>>
    suspend fun salaryHistory(): Outcome<List<AnnualSalary>>
    suspend fun schoolHistory(years: List<Int>): Outcome<List<SchoolPayrollRow>>
    suspend fun paymentDetails(references: List<PaymentReference>): Outcome<List<PaymentDetail>>
    suspend fun paymentOrderSummaries(references: List<PaymentReference>): Outcome<List<PaymentDetail>> =
        paymentDetails(references)
    suspend fun installmentDetail(
        periodKey: String,
        detailRef: List<String>,
    ): Outcome<com.nunziotech.koradest.core.model.InstallmentDetail?> = Outcome.Success(null)
    suspend fun payslipPdf(payslipId: String): Outcome<ByteArray>
    suspend fun certificatePdf(certificateId: String): Outcome<ByteArray>
}
