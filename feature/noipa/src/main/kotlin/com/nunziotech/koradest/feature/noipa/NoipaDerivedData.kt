package com.nunziotech.koradest.feature.noipa

import androidx.compose.runtime.Immutable
import com.nunziotech.koradest.core.domain.calc.ContractPaymentEstimate
import com.nunziotech.koradest.core.domain.calc.ContractPaymentForecaster
import com.nunziotech.koradest.core.domain.calc.InstallmentStatusReport
import com.nunziotech.koradest.core.domain.calc.PendingPaymentKeys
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
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.SeveranceDetail
import com.nunziotech.koradest.core.model.UpcomingPayment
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
    val uncreditedPayments: ImmutableList<SchoolPayment> = persistentListOf(),
    val uncreditedAnnouncedPayments: ImmutableList<UpcomingPayment> = persistentListOf(),
    val uncreditedPayslips: ImmutableList<Payslip> = persistentListOf(),
    val paymentDetailsByRef: ImmutableMap<PaymentReference, PaymentDetail> = persistentMapOf(),
    val installmentDetailsByKey: ImmutableMap<String, InstallmentDetail> = persistentMapOf(),
    val contractDetailsById: ImmutableMap<String, ContractDetail> = persistentMapOf(),
    val severanceDetailsById: ImmutableMap<String, SeveranceDetail> = persistentMapOf(),
    val creditDates: ImmutableMap<Pair<YearMonth, Long>, LocalDate> = persistentMapOf(),
    val contractPaymentEstimates: ImmutableList<ContractPaymentEstimate> = persistentListOf(),
    val activeContract: SchoolContract? = null,
    val nextUpcomingPayment: SchoolPayment? = null,
) {
    val hasPendingInstallments: Boolean
        get() = pendingInstallments.isNotEmpty()

    val uncreditedItemCount: Int
        get() = pendingInstallments.size +
            uncreditedPayments.size +
            uncreditedAnnouncedPayments.size +
            uncreditedPayslips.size

    val hasUncreditedItems: Boolean
        get() = uncreditedItemCount > 0

    val uncreditedTotalCents: Long
        get() = pendingInstallments.sumOf { it.totalAmountCents } +
            uncreditedPayments.sumOf { paymentDetailsByRef[it.reference]?.netCents ?: it.amountCents } +
            uncreditedAnnouncedPayments.sumOf { it.netCents } +
            uncreditedPayslips.sumOf { it.netCents }

    val hasContractEstimates: Boolean
        get() = contractPaymentEstimates.isNotEmpty()

    val contractEstimatesTotalCents: Long
        get() = contractPaymentEstimates.sumOf { it.estimatedNetCents }

    companion object {
        fun compute(
            snapshot: NoipaSnapshot,
            archive: NoipaArchive,
            today: LocalDate,
            schoolProfile: SchoolProfile? = null,
            ignoredPendingKeys: Set<String> = emptySet(),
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
            val allPending = reports.filter { it.isPending }.sortedBy { it.period }
            val pending = allPending.filterNot { PendingPaymentKeys.installment(it.period) in ignoredPendingKeys }
            val linkedPendingPayments = allPending.flatMap { it.linkedPayments }.toSet()
            val payslipPayableByMonthAndNet = snapshot.payslips
                .mapNotNull { p -> p.payableOn?.let { (p.referenceMonth to p.netCents) to it } }
                .toMap()
            val allUncreditedPayments = payments
                .filter { payment ->
                    payment !in linkedPendingPayments && payment.isUncredited(
                        today = today,
                        detail = paymentDetailsByRef[payment.reference],
                        fallbackPayableOn = payslipPayableByMonthAndNet[payment.paidIn to payment.amountCents],
                    )
                }
                .sortedWith(
                    compareBy<SchoolPayment> { payment ->
                        val detail = paymentDetailsByRef[payment.reference]
                        detail?.payableOn
                            ?: detail?.collectedOn
                            ?: payslipPayableByMonthAndNet[payment.paidIn to payment.amountCents]
                            ?: payment.paidIn.atEndOfMonth()
                    }.thenBy { it.paidIn }.thenBy { it.competence },
                )
            val uncreditedPayments = allUncreditedPayments
                .filterNot { PendingPaymentKeys.payment(it) in ignoredPendingKeys }
            val currentMonth = YearMonth.from(today)
            val knownOrderNumbers = (allUncreditedPayments + linkedPendingPayments)
                .mapNotNull { paymentDetailsByRef[it.reference]?.orderNumber?.takeIf(String::isNotBlank) }
                .toSet()
            val allUncreditedAnnounced = snapshot.upcomingPayments
                .filter { announced ->
                    val statusLower = announced.status.lowercase()
                    val isUpcomingDate = announced.payableOn?.let { !it.isBefore(today) }
                        ?: (announced.period != null && announced.period!! > currentMonth)
                    if (!isUpcomingDate || SchoolRecords.isCancelledStatus(statusLower) || SchoolRecords.isPaidStatus(statusLower)) {
                        return@filter false
                    }
                    if (announced.orderNumber.isNotBlank() && announced.orderNumber in knownOrderNumbers) {
                        return@filter false
                    }
                    val targetMonth = announced.period ?: announced.payableOn?.let(YearMonth::from)
                    val coveredByPayment = allUncreditedPayments.any { p ->
                        val pAmount = paymentDetailsByRef[p.reference]?.netCents ?: p.amountCents
                        val pDate = paymentDetailsByRef[p.reference]?.payableOn
                        pAmount == announced.netCents && (
                            (announced.payableOn != null && pDate == announced.payableOn) ||
                                (targetMonth != null && (p.paidIn == targetMonth || p.competence == targetMonth))
                            )
                    }
                    val coveredByPending = allPending.any { report ->
                        (targetMonth != null && report.period == targetMonth && report.totalAmountCents == announced.netCents) ||
                            report.linkedPayments.any { lp ->
                                val lpAmount = paymentDetailsByRef[lp.reference]?.netCents ?: lp.amountCents
                                val lpDate = paymentDetailsByRef[lp.reference]?.payableOn
                                lpAmount == announced.netCents && (
                                    (announced.payableOn != null && lpDate == announced.payableOn) ||
                                        (targetMonth != null && (lp.paidIn == targetMonth || lp.competence == targetMonth))
                                    )
                            }
                    }
                    !coveredByPayment && !coveredByPending
                }
                .sortedBy { it.payableOn ?: it.period?.atEndOfMonth() ?: LocalDate.MAX }
            val uncreditedAnnounced = allUncreditedAnnounced
                .filterNot { PendingPaymentKeys.announced(it) in ignoredPendingKeys }
            val uncreditedPayslips = snapshot.payslips
                .filter { payslip ->
                    val due = payslip.payableOn ?: creditDates[payslip.referenceMonth to payslip.netCents]
                    val isUncreditedDate = if (due != null) !due.isBefore(today) else payslip.referenceMonth > currentMonth
                    if (!isUncreditedDate) return@filter false
                    val coveredByPayment = allUncreditedPayments.any { p ->
                        val pAmount = paymentDetailsByRef[p.reference]?.netCents ?: p.amountCents
                        val pDate = paymentDetailsByRef[p.reference]?.payableOn
                        pAmount == payslip.netCents && (
                            p.paidIn == payslip.referenceMonth ||
                                p.competence == payslip.referenceMonth ||
                                (due != null && pDate == due)
                            )
                    }
                    val coveredByPending = allPending.any { report ->
                        (report.period == payslip.referenceMonth && report.totalAmountCents == payslip.netCents) ||
                            report.linkedPayments.any { lp ->
                                val lpAmount = paymentDetailsByRef[lp.reference]?.netCents ?: lp.amountCents
                                lpAmount == payslip.netCents && (lp.paidIn == payslip.referenceMonth || lp.competence == payslip.referenceMonth)
                            }
                    }
                    val coveredByAnnounced = allUncreditedAnnounced.any { announced ->
                        announced.netCents == payslip.netCents && (
                            announced.period == payslip.referenceMonth ||
                                (due != null && announced.payableOn == due)
                            )
                    }
                    !coveredByPayment && !coveredByPending && !coveredByAnnounced
                }
                .filterNot { PendingPaymentKeys.payslip(it) in ignoredPendingKeys }
                .sortedBy { it.payableOn ?: it.referenceMonth.atEndOfMonth() }
            val activeContract = contracts.firstOrNull { it.isActive(today) }
            val nextUpcomingPayment = payments
                .filter {
                    it.isUpcoming(today, paymentDetailsByRef[it.reference]) &&
                        PendingPaymentKeys.payment(it) !in ignoredPendingKeys
                }
                .minByOrNull { it.paidIn }
            val contractEstimates = ContractPaymentForecaster.forecast(
                contracts = contracts,
                contractDetailsById = contractDetailsById,
                installmentReports = reports,
                payments = payments,
                upcomingPayments = snapshot.upcomingPayments,
                payslips = snapshot.payslips,
                today = today,
                schoolProfile = schoolProfile,
            ).filterNot { it.key in ignoredPendingKeys }
            return NoipaDerivedData(
                payments = payments.toImmutableList(),
                installments = installments.toImmutableList(),
                contracts = contracts.toImmutableList(),
                severance = severance.toImmutableList(),
                installmentReports = reports.toImmutableList(),
                pendingInstallments = pending.toImmutableList(),
                uncreditedPayments = uncreditedPayments.toImmutableList(),
                uncreditedAnnouncedPayments = uncreditedAnnounced.toImmutableList(),
                uncreditedPayslips = uncreditedPayslips.toImmutableList(),
                paymentDetailsByRef = paymentDetailsByRef.toImmutableMap(),
                installmentDetailsByKey = installmentDetailsByKey.toImmutableMap(),
                contractDetailsById = contractDetailsById.toImmutableMap(),
                severanceDetailsById = severanceDetailsById.toImmutableMap(),
                creditDates = creditDates.toImmutableMap(),
                contractPaymentEstimates = contractEstimates.toImmutableList(),
                activeContract = activeContract,
                nextUpcomingPayment = nextUpcomingPayment,
            )
        }
    }
}
