package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.UpcomingPayment

interface NoipaApi {
    suspend fun profile(): Outcome<NoipaProfile?>
    suspend fun payslips(): Outcome<List<Payslip>>
    suspend fun certificates(): Outcome<List<TaxCertificate>>
    suspend fun upcomingPayments(): Outcome<List<UpcomingPayment>>
    suspend fun annualSalary(year: Int): Outcome<AnnualSalary>
    suspend fun schoolPayroll(section: SchoolPayrollSection, year: Int): Outcome<List<SchoolPayrollRow>>
    suspend fun payslipPdf(indexName: String, payslipId: String): Outcome<ByteArray>
}
