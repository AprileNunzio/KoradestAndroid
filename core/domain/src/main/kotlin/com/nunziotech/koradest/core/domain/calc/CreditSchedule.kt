package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class Credit(
    val month: YearMonth,
    val date: LocalDate?,
    val amountCents: Long,
    val count: Int,
    val monthTotalCents: Long = amountCents,
    val monthCount: Int = count,
) {
    fun daysFrom(today: LocalDate): Int? = date?.let { ChronoUnit.DAYS.between(today, it).toInt() }
}

data class PendingInstallmentSummary(
    val period: YearMonth,
    val amountCents: Long,
    val stage: InstallmentStage,
    val payableOn: LocalDate?,
    val isArrears: Boolean,
    val rawStatus: String,
)

data class CreditSchedule(
    val next: Credit?,
    val last: Credit?,
    val pendingInstallments: List<PendingInstallmentSummary> = emptyList(),
) {
    val pendingCount: Int get() = pendingInstallments.size
    val pendingTotalCents: Long get() = pendingInstallments.sumOf { it.amountCents }
    val unpricedPendingCount: Int get() = pendingInstallments.count { it.amountCents <= 0L }
    val arrearsCount: Int get() = pendingInstallments.count { it.isArrears }
    val oldestPending: PendingInstallmentSummary? get() = pendingInstallments.minByOrNull { it.period }

    companion object {

        private data class Item(
            val month: YearMonth,
            val date: LocalDate?,
            val amountCents: Long,
            val ignoreKeys: Set<String> = emptySet(),
        )

        fun of(
            snapshot: NoipaSnapshot,
            archive: NoipaArchive,
            today: LocalDate,
            ignoredPendingKeys: Set<String> = emptySet(),
        ): CreditSchedule {
            val payments = SchoolRecords.payments(archive.school)
            val dates = SchoolRecords.creditDates(payments, archive.payments)
            val details = archive.payments.associateBy { it.reference }
            val payslips = snapshot.payslips.map { payslip ->
                val date = payslip.payableOn ?: dates[payslip.referenceMonth to payslip.netCents]
                Item(
                    month = date?.let(YearMonth::from) ?: payslip.referenceMonth,
                    date = date,
                    amountCents = payslip.netCents,
                    ignoreKeys = setOf(PendingPaymentKeys.payslip(payslip)),
                )
            }
            val announced = snapshot.upcomingPayments.mapNotNull { payment ->
                val date = payment.payableOn ?: return@mapNotNull null
                Item(
                    month = YearMonth.from(date),
                    date = date,
                    amountCents = payment.netCents,
                    ignoreKeys = setOf(PendingPaymentKeys.announced(payment)),
                )
            }
            val school = payments.map { payment ->
                val detail = details[payment.reference]
                val date = detail?.payableOn ?: detail?.collectedOn
                Item(
                    month = date?.let(YearMonth::from) ?: payment.paidIn,
                    date = date,
                    amountCents = payment.amountCents,
                    ignoreKeys = setOf(PendingPaymentKeys.payment(payment)),
                )
            }
            val known = merge(merge(payslips, announced), school).filter { it.amountCents > 0L }
            val current = YearMonth.from(today)
            val (rawComing, past) = known.partition { item ->
                item.date?.let { !it.isBefore(today) } ?: (item.month > current)
            }
            val coming = if (ignoredPendingKeys.isEmpty()) {
                rawComing
            } else {
                rawComing.filterNot { item -> item.ignoreKeys.any { it in ignoredPendingKeys } }
            }
            val next = coming.minByOrNull { it.date ?: it.month.atEndOfMonth() }
            val last = past.filter { it.date != null || it.month < current }
                .maxByOrNull { it.date ?: it.month.atDay(1) }
            val pending = SchoolRecords.evaluateInstallments(
                rows = archive.school,
                paymentDetails = archive.payments,
                payslips = snapshot.payslips,
                today = today,
                installmentDetails = archive.installmentDetails,
            ).filter { it.isPending && PendingPaymentKeys.installment(it.period) !in ignoredPendingKeys }
                .sortedBy { it.period }
                .map { report ->
                    PendingInstallmentSummary(
                        period = report.period,
                        amountCents = report.totalAmountCents,
                        stage = report.stage,
                        payableOn = report.payableOn,
                        isArrears = report.isArrears,
                        rawStatus = report.rawStatus,
                    )
                }
            return CreditSchedule(
                next = next?.let { total(it, coming) },
                last = last?.let { total(it, past) },
                pendingInstallments = pending,
            )
        }

        private fun merge(first: List<Item>, second: List<Item>): List<Item> {
            val secondKeysByPair = second
                .groupBy({ it.month to it.amountCents }, { it.ignoreKeys })
                .mapValues { (_, sets) -> sets.flatten().toSet() }
            val covered = first.map { it.month to it.amountCents }.toSet()
            val enrichedFirst = first.map { item ->
                val extra = secondKeysByPair[item.month to item.amountCents].orEmpty()
                if (extra.isEmpty()) item else item.copy(ignoreKeys = item.ignoreKeys + extra)
            }
            return enrichedFirst + second.filterNot { (it.month to it.amountCents) in covered }
        }

        private fun total(picked: Item, items: List<Item>): Credit {
            val together = items.filter { it.month == picked.month && it.date == picked.date }
            val inMonth = items.filter { it.month == picked.month }
            return Credit(
                month = picked.month,
                date = picked.date,
                amountCents = together.sumOf { it.amountCents },
                count = together.size,
                monthTotalCents = inMonth.sumOf { it.amountCents },
                monthCount = inMonth.size,
            )
        }
    }
}
