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
) {
    fun merged(
        newRecords: List<NoipaRecord> = emptyList(),
        newSalaries: List<AnnualSalary> = emptyList(),
        newSchool: List<SchoolPayrollRow> = emptyList(),
        newPayments: List<PaymentDetail> = emptyList(),
        newInstallmentDetails: List<InstallmentDetail> = emptyList(),
        newSyncedHistoricalYears: Set<Int> = emptySet(),
        at: Instant,
    ): NoipaArchive {
        val salaryYears = newSalaries.map { it.year }.toSet()
        val schoolSlots = newSchool.map { it.section to it.year }.toSet()
        val recordKinds = newRecords.map { it.kind }.toSet()
        val paymentKeys = newPayments.map { it.reference }.toSet()
        val installmentKeys = newInstallmentDetails.map { it.periodKey }.toSet()
        return NoipaArchive(
            records = records.filterNot { it.kind in recordKinds } + newRecords,
            salaries = (salaries.filterNot { it.year in salaryYears } + newSalaries).sortedByDescending { it.year },
            school = school.filterNot { (it.section to it.year) in schoolSlots } + newSchool.distinct(),
            syncedAt = at,
            payments = payments.filterNot { it.reference in paymentKeys } + newPayments,
            installmentDetails = installmentDetails.filterNot { it.periodKey in installmentKeys } + newInstallmentDetails,
            syncedHistoricalYears = syncedHistoricalYears + newSyncedHistoricalYears,
        )
    }

    fun since(year: Int): NoipaArchive = copy(
        records = records.filterNot { it.kind == NoipaRecordKind.WITHHOLDINGS && (it.title.toIntOrNull() ?: year) < year },
        salaries = salaries.filter { it.year >= year },
        school = school.filter { it.year >= year },
        payments = payments.filter { it.reference.installment.take(4).toInt() >= year },
        installmentDetails = installmentDetails.filter { (it.periodKey.take(4).toIntOrNull() ?: year) >= year },
        syncedHistoricalYears = syncedHistoricalYears.filter { it >= year }.toSet(),
    )
}
