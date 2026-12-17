@file:UseSerializers(InstantSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

@Serializable
data class NoipaArchive(
    val records: List<NoipaRecord> = emptyList(),
    val salaries: List<AnnualSalary> = emptyList(),
    val school: List<SchoolPayrollRow> = emptyList(),
    val syncedAt: Instant? = null,
    val payments: List<PaymentDetail> = emptyList(),
    val installmentDetails: List<InstallmentDetail> = emptyList(),
    val syncedHistoricalYears: Set<Int> = emptySet(),
    val payslipYears: List<Int> = emptyList(),
    val contractDetails: List<ContractDetail> = emptyList(),
    val severanceDetails: List<SeveranceDetail> = emptyList(),
    val selfDeclarations: List<PaymentSelfDeclaration> = emptyList(),
    val accountSecurity: NoipaAccountSecurity? = null,
    val supportRequests: List<NoipaSupportRequest> = emptyList(),
    val news: List<NoipaNewsItem> = emptyList(),
    val fiscalYearInfo: NoipaFiscalYearInfo? = null,
    val delegations: List<NoipaDelegationItem> = emptyList(),
    val collectingContracts: List<NoipaCollectingContract> = emptyList(),
    val supportTaxonomy: NoipaSupportTaxonomy = NoipaSupportTaxonomy(),
) {
    fun merged(
        newRecords: List<NoipaRecord> = emptyList(),
        newSalaries: List<AnnualSalary> = emptyList(),
        newSchool: List<SchoolPayrollRow> = emptyList(),
        newPayments: List<PaymentDetail> = emptyList(),
        newInstallmentDetails: List<InstallmentDetail> = emptyList(),
        newSyncedHistoricalYears: Set<Int> = emptySet(),
        newPayslipYears: List<Int> = emptyList(),
        newContractDetails: List<ContractDetail> = emptyList(),
        newSeveranceDetails: List<SeveranceDetail> = emptyList(),
        newSelfDeclarations: List<PaymentSelfDeclaration>? = null,
        newAccountSecurity: NoipaAccountSecurity? = null,
        newSupportRequests: List<NoipaSupportRequest>? = null,
        newNews: List<NoipaNewsItem>? = null,
        newFiscalYearInfo: NoipaFiscalYearInfo? = null,
        newDelegations: List<NoipaDelegationItem>? = null,
        newCollectingContracts: List<NoipaCollectingContract>? = null,
        newSupportTaxonomy: NoipaSupportTaxonomy? = null,
        at: Instant,
    ): NoipaArchive {
        val salaryYears = newSalaries.map { it.year }.toSet()
        val schoolSlots = newSchool.map { it.section to it.year }.toSet()
        val recordKinds = newRecords.map { it.kind }.toSet()
        val paymentKeys = newPayments.map { it.reference }.toSet()
        val installmentKeys = newInstallmentDetails.map { it.periodKey }.toSet()
        val contractKeys = newContractDetails.map { it.contractId }.toSet()
        val severanceKeys = newSeveranceDetails.map { it.tfrId }.toSet()
        return NoipaArchive(
            records = records.filterNot { it.kind in recordKinds } + newRecords,
            salaries = (salaries.filterNot { it.year in salaryYears } + newSalaries).sortedByDescending { it.year },
            school = school.filterNot { (it.section to it.year) in schoolSlots } + newSchool.distinct(),
            syncedAt = at,
            payments = payments.filterNot { it.reference in paymentKeys } + newPayments,
            installmentDetails = installmentDetails.filterNot { it.periodKey in installmentKeys } + newInstallmentDetails,
            syncedHistoricalYears = syncedHistoricalYears + newSyncedHistoricalYears,
            payslipYears = (payslipYears + newPayslipYears).distinct().sortedDescending(),
            contractDetails = contractDetails.filterNot { it.contractId in contractKeys } + newContractDetails,
            severanceDetails = severanceDetails.filterNot { it.tfrId in severanceKeys } + newSeveranceDetails,
            selfDeclarations = newSelfDeclarations ?: selfDeclarations,
            accountSecurity = newAccountSecurity ?: accountSecurity,
            supportRequests = newSupportRequests ?: supportRequests,
            news = newNews ?: news,
            fiscalYearInfo = newFiscalYearInfo ?: fiscalYearInfo,
            delegations = newDelegations ?: delegations,
            collectingContracts = newCollectingContracts ?: collectingContracts,
            supportTaxonomy = newSupportTaxonomy ?: supportTaxonomy,
        )
    }

    fun since(year: Int): NoipaArchive = copy(
        records = records.filterNot { it.kind == NoipaRecordKind.WITHHOLDINGS && (it.title.toIntOrNull() ?: year) < year },
        salaries = salaries.filter { it.year >= year },
        school = school.filter { it.year >= year },
        payments = payments.filter { (it.reference.installment.take(4).toIntOrNull() ?: year) >= year },
        installmentDetails = installmentDetails.filter { (it.periodKey.take(4).toIntOrNull() ?: year) >= year },
        syncedHistoricalYears = syncedHistoricalYears.filter { it >= year }.toSet(),
        payslipYears = payslipYears.filter { it >= year },
        selfDeclarations = selfDeclarations.filter { it.year >= year },
        delegations = delegations.filter { it.year == 0 || it.year >= year },
    )
}
