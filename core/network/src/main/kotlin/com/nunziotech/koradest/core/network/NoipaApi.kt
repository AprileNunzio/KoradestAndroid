package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.NoipaAccountSecurity
import com.nunziotech.koradest.core.model.NoipaCollectingContract
import com.nunziotech.koradest.core.model.NoipaDelegationItem
import com.nunziotech.koradest.core.model.NoipaFiscalYearInfo
import com.nunziotech.koradest.core.model.NoipaNewsItem
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaSupportRequest
import com.nunziotech.koradest.core.model.NoipaSupportTaxonomy
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SeveranceDetail
import com.nunziotech.koradest.core.model.TaxCertificate

interface NoipaApi {
    suspend fun isSessionAlive(): Outcome<Boolean> = Outcome.Success(true)
    suspend fun isSchoolModuleEnabled(): Outcome<Boolean> = Outcome.Success(true)
    suspend fun profile(): Outcome<NoipaProfile?>
    suspend fun payslips(): Outcome<List<Payslip>>
    suspend fun payslipYears(): Outcome<List<Int>> = Outcome.Success(emptyList())
    suspend fun payslipsByYear(year: Int): Outcome<List<Payslip>> = Outcome.Success(emptyList())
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
    ): Outcome<InstallmentDetail?> = Outcome.Success(null)
    suspend fun contractDetail(contractId: String): Outcome<ContractDetail?> = Outcome.Success(null)
    suspend fun severanceDetail(tfrId: String): Outcome<SeveranceDetail?> = Outcome.Success(null)
    suspend fun paymentSelfDeclarations(): Outcome<List<PaymentSelfDeclaration>> = Outcome.Success(emptyList())
    suspend fun paymentSelfDeclarationPdf(declarationId: String): Outcome<ByteArray> =
        Outcome.Failure(AppError.Unavailable)
    suspend fun accountSecurity(): Outcome<NoipaAccountSecurity?> = Outcome.Success(null)
    suspend fun supportRequests(): Outcome<List<NoipaSupportRequest>> = Outcome.Success(emptyList())
    suspend fun supportTaxonomy(): Outcome<NoipaSupportTaxonomy> = Outcome.Success(NoipaSupportTaxonomy())
    suspend fun noipaNews(): Outcome<List<NoipaNewsItem>> = Outcome.Success(emptyList())
    suspend fun fiscalYearInfo(): Outcome<NoipaFiscalYearInfo?> = Outcome.Success(null)
    suspend fun collectingContracts(): Outcome<List<NoipaCollectingContract>> = Outcome.Success(emptyList())
    suspend fun delegations(): Outcome<List<NoipaDelegationItem>> = Outcome.Success(emptyList())
    suspend fun payslipPdf(payslipId: String): Outcome<ByteArray>
    suspend fun payslipPdfForYear(payslipId: String, year: Int): Outcome<ByteArray> = payslipPdf(payslipId)
    suspend fun payslipMessagePdf(
        payslipId: String,
        messageId: String,
        yearHint: Int? = null,
    ): Outcome<ByteArray> = Outcome.Failure(AppError.Unavailable)
    suspend fun certificatePdf(certificateId: String): Outcome<ByteArray>
}
