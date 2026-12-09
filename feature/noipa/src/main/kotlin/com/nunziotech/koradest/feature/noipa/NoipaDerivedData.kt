package com.nunziotech.koradest.feature.noipa

import androidx.compose.runtime.Immutable
import com.nunziotech.koradest.core.domain.calc.InstallmentStatusReport
import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.domain.calc.SchoolInstallment
import com.nunziotech.koradest.core.domain.calc.SchoolPayment
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.domain.calc.SeveranceFile
import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.SeveranceDetail
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap

@Immutable
data class NoipaDerivedData(
    val payments: ImmutableList<SchoolPayment> = persistentListOf(),
    val installments: ImmutableList<SchoolInstallment> = persistentListOf(),
    val contracts: ImmutableList<SchoolContract> = persistentListOf(),
    val severance: ImmutableList<SeveranceFile> = persistentListOf(),
    val installmentReports: ImmutableList<InstallmentStatusReport> = persistentListOf(),
    val pendingInstallments: ImmutableList<InstallmentStatusReport> = persistentListOf(),
    val paymentDetailsByRef: ImmutableMap<PaymentReference, PaymentDetail> = persistentMapOf(),
    val installmentDetailsByKey: ImmutableMap<String, InstallmentDetail> = persistentMapOf(),
    val contractDetailsById: ImmutableMap<String, ContractDetail> = persistentMapOf(),
    val severanceDetailsById: ImmutableMap<String, SeveranceDetail> = persistentMapOf(),
    val creditDates: ImmutableMap<Pair<YearMonth, Long>, LocalDate> = persistentMapOf(),
    val activeContract: SchoolContract? = null,
    val nextUpcomingPayment: SchoolPayment? = null,
) {
    val hasPendingInstallments: Boolean
        get() = pendingInstallments.isNotEmpty()

    companion object {
        fun compute(
            snapshot: NoipaSnapshot,
            archive: NoipaArchive,
            today: LocalDate,
        ): NoipaDerivedData {
            val payments = SchoolRecords.payments(archive.school)
            val installments = SchoolRecords.installments(archive.school)
            val contracts = SchoolRecords.contracts(archive.school)
            val severance = SchoolRecords.severance(archive.school)
            val paymentDetailsByRef = archive.payments.associateBy { it.reference }
            val installmentDetailsByKey = archive.installmentDetails.associateBy { it.periodKey }
            val contractDetailsById = archive.contractDetails.associateBy { it.contractId }
            val severanceDetailsById = archive.severanceDetails.associateBy { it.tfrId }
            val creditDates = SchoolRecords.creditDates(payments, archive.payments)
            val reports = installments.groupBy { it.period }.entries.map { (period, entries) ->
                SchoolRecords.evaluateInstallment(
                    period = period,
                    entries = entries,
                    allPayments = payments,
                    detailsByRef = paymentDetailsByRef,
                    payslips = snapshot.payslips,
                    allContracts = contracts,
                    today = today,
                    installmentDetail = installmentDetailsByKey[SchoolRecords.periodKey(period)],
                )
            }.sortedByDescending { it.period }
            val pending = reports.filter { it.isPending }.sortedBy { it.period }
            val activeContract = contracts.firstOrNull { it.isActive(today) }
            val nextUpcomingPayment = payments
                .filter { it.isUpcoming(today, paymentDetailsByRef[it.reference]) }
                .minByOrNull { it.paidIn }
            return NoipaDerivedData(
                payments = payments.toImmutableList(),
                installments = installments.toImmutableList(),
                contracts = contracts.toImmutableList(),
                severance = severance.toImmutableList(),
                installmentReports = reports.toImmutableList(),
                pendingInstallments = pending.toImmutableList(),
                paymentDetailsByRef = paymentDetailsByRef.toImmutableMap(),
                installmentDetailsByKey = installmentDetailsByKey.toImmutableMap(),
                contractDetailsById = contractDetailsById.toImmutableMap(),
                severanceDetailsById = severanceDetailsById.toImmutableMap(),
                creditDates = creditDates.toImmutableMap(),
                activeContract = activeContract,
                nextUpcomingPayment = nextUpcomingPayment,
            )
        }
    }
}
