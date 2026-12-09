package com.nunziotech.koradest.feature.noipa

import com.nunziotech.koradest.core.domain.calc.InstallmentStatusReport
import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.domain.calc.SchoolInstallment
import com.nunziotech.koradest.core.domain.calc.SchoolPayment
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.domain.calc.SeveranceFile
import com.nunziotech.koradest.core.model.InstallmentDetail
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import java.time.LocalDate
import java.time.YearMonth

data class NoipaDerivedData(
    val payments: List<SchoolPayment> = emptyList(),
    val installments: List<SchoolInstallment> = emptyList(),
    val contracts: List<SchoolContract> = emptyList(),
    val severance: List<SeveranceFile> = emptyList(),
    val installmentReports: List<InstallmentStatusReport> = emptyList(),
    val pendingInstallments: List<InstallmentStatusReport> = emptyList(),
    val paymentDetailsByRef: Map<PaymentReference, PaymentDetail> = emptyMap(),
    val installmentDetailsByKey: Map<String, InstallmentDetail> = emptyMap(),
    val creditDates: Map<Pair<YearMonth, Long>, LocalDate> = emptyMap(),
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
                payments = payments,
                installments = installments,
                contracts = contracts,
                severance = severance,
                installmentReports = reports,
                pendingInstallments = pending,
                paymentDetailsByRef = paymentDetailsByRef,
                installmentDetailsByKey = installmentDetailsByKey,
                creditDates = creditDates,
                activeContract = activeContract,
                nextUpcomingPayment = nextUpcomingPayment,
            )
        }
    }
}
