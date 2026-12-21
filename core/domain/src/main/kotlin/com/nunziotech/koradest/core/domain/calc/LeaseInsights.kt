package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.model.Lease
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class LeaseStatus { NOT_STARTED, ACTIVE, NOTICE_WINDOW, ENDING_SOON, ENDED }

data class LeaseSummary(
    val status: LeaseStatus,
    /** 0..100 when both start and end are known. */
    val progressPercent: Int?,
    val daysToEnd: Long?,
    val noticeDeadline: LocalDate?,
    val daysToNotice: Long?,
    val nextIncreaseOn: LocalDate?,
    val rentAfterIncreaseCents: Long?,
    val paidThisYearCents: Long,
    val totalCostPerYearCents: Long,
)

object LeaseInsights {

    private const val EndingSoonDays = 60L
    private const val BpsScale = 10_000L

    /** Default end date from the contract type's first term, or null when it cannot be derived. */
    fun suggestedEnd(startsOn: LocalDate, firstTermMonths: Int): LocalDate? =
        if (firstTermMonths <= 0) null else startsOn.plusMonths(firstTermMonths.toLong()).minusDays(1)

    fun noticeDeadline(lease: Lease): LocalDate? = lease.endsOn?.minusMonths(lease.noticeMonths.toLong())

    fun nextIncreaseOn(lease: Lease, today: LocalDate): LocalDate? {
        val start = lease.startsOn ?: return null
        if (lease.annualIncreaseBps <= 0) return null
        var anniversary = start.plusYears(1)
        while (!anniversary.isAfter(today)) anniversary = anniversary.plusYears(1)
        return anniversary.takeIf { lease.endsOn == null || !it.isAfter(lease.endsOn) }
    }

    fun rentAfterIncrease(lease: Lease): Long =
        lease.rentCents + lease.rentCents * lease.annualIncreaseBps / BpsScale

    /** Rent movements are recorded with ids `lease:<id>:<due date>[...]`. */
    fun paidInYear(lease: Lease, ledger: List<LedgerEntry>, year: Int): Long {
        val prefix = "${SettleDueUseCase.LeasePrefix}:${lease.id}:"
        return ledger
            .filter { !it.expected && it.entry.id.startsWith(prefix) && it.entry.date.year == year }
            .sumOf { it.entry.amountCents }
    }

    fun summarize(lease: Lease, ledger: List<LedgerEntry>, today: LocalDate): LeaseSummary {
        val end = lease.endsOn
        val start = lease.startsOn
        val deadline = noticeDeadline(lease)
        val daysToEnd = end?.let { ChronoUnit.DAYS.between(today, it) }
        val daysToNotice = deadline?.let { ChronoUnit.DAYS.between(today, it) }
        val status = when {
            end != null && today.isAfter(end) -> LeaseStatus.ENDED
            start != null && today.isBefore(start) -> LeaseStatus.NOT_STARTED
            daysToEnd != null && daysToEnd <= EndingSoonDays -> LeaseStatus.ENDING_SOON
            daysToNotice != null && daysToNotice <= 0L -> LeaseStatus.NOTICE_WINDOW
            else -> LeaseStatus.ACTIVE
        }
        val progress = if (start != null && end != null && end.isAfter(start)) {
            val total = ChronoUnit.DAYS.between(start, end).coerceAtLeast(1L)
            val done = ChronoUnit.DAYS.between(start, today).coerceIn(0L, total)
            (done * 100 / total).toInt()
        } else {
            null
        }
        val increase = nextIncreaseOn(lease, today)
        return LeaseSummary(
            status = status,
            progressPercent = progress,
            daysToEnd = daysToEnd,
            noticeDeadline = deadline,
            daysToNotice = daysToNotice,
            nextIncreaseOn = increase,
            rentAfterIncreaseCents = increase?.let { rentAfterIncrease(lease) + lease.chargesCents },
            paidThisYearCents = paidInYear(lease, ledger, today.year),
            totalCostPerYearCents = lease.monthlyCents * 12L / lease.everyMonths.coerceAtLeast(1),
        )
    }
}
