package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Lease
import com.nunziotech.koradest.core.model.LeaseRole
import com.nunziotech.koradest.core.model.PlannedItem
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class LeaseStatus { NOT_STARTED, ACTIVE, NOTICE_WINDOW, ENDING_SOON, ENDED }

enum class LeasePaymentState { PAID, PARTIAL, SKIPPED, LATE, UPCOMING, NONE }

data class LeaseMonthPoint(
    val month: YearMonth,
    val state: LeasePaymentState,
    val amountCents: Long,
)

data class LeaseHistoryEntry(
    val key: String,
    val date: LocalDate,
    val amountCents: Long,
    val state: LeasePaymentState,
)

data class LeaseSummary(
    val status: LeaseStatus,
    /** 0..100 when both start and end are known. */
    val progressPercent: Int?,
    val daysToEnd: Long?,
    val monthsRemaining: Long?,
    val noticeDeadline: LocalDate?,
    val daysToNotice: Long?,
    val nextIncreaseOn: LocalDate?,
    val rentAfterIncreaseCents: Long?,
    val paidThisYearCents: Long,
    val totalCostPerYearCents: Long,
    val monthlyAdjustmentReserveCents: Long,
    val annualFlatTaxCents: Long?,
    val registrationTaxCents: Long?,
    val last12Months: List<LeaseMonthPoint>,
    val history: List<LeaseHistoryEntry>,
    val utilities: List<PlannedItem>,
    val utilitiesMonthlyCents: Long,
    val totalHousingMonthlyCents: Long,
)

object LeaseInsights {

    private const val EndingSoonDays = 60L
    private const val BpsScale = 10_000L
    private const val DefaultIstatShareBps = 7_500
    private const val ChartMonths = 12L
    private const val MonthsPerYear = 12L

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

    /** Simulate an ISTAT adjustment (defaulting to the standard 75% share of the annual index). */
    fun simulateIstat(rentCents: Long, istatIndexBps: Int, shareBps: Int = DefaultIstatShareBps): Long {
        if (rentCents <= 0L || istatIndexBps <= 0 || shareBps <= 0) return rentCents
        val effectiveBps = istatIndexBps.toLong() * shareBps.toLong() / BpsScale
        return rentCents + rentCents * effectiveBps / BpsScale
    }

    /** Rent movements are recorded with ids `lease:<id>:<due date>[...]`. */
    fun paidInYear(lease: Lease, ledger: List<LedgerEntry>, year: Int): Long {
        val prefix = "${SettleDueUseCase.LeasePrefix}:${lease.id}:"
        return ledger
            .filter { !it.expected && it.entry.id.startsWith(prefix) && it.entry.date.year == year }
            .sumOf { it.entry.amountCents }
    }

    fun summarize(
        lease: Lease,
        ledger: List<LedgerEntry>,
        today: LocalDate,
        plan: FamilyPlan = FamilyPlan(),
    ): LeaseSummary {
        val end = lease.endsOn
        val start = lease.startsOn
        val deadline = noticeDeadline(lease)
        val daysToEnd = end?.let { ChronoUnit.DAYS.between(today, it) }
        val monthsRemaining = end?.let {
            ChronoUnit.MONTHS.between(today.withDayOfMonth(1), it.withDayOfMonth(1)).coerceAtLeast(0L)
        }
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
        val prefix = "${SettleDueUseCase.LeasePrefix}:${lease.id}:"
        val paidEntries = ledger.filter { !it.expected && it.entry.id.startsWith(prefix) }
        val yearlyRentCents = lease.rentCents * MonthsPerYear / lease.everyMonths.coerceAtLeast(1)
        val annualFlatTax = if (lease.role == LeaseRole.LANDLORD && lease.flatTaxBps > 0) {
            yearlyRentCents * lease.flatTaxBps / BpsScale
        } else {
            null
        }
        val registrationTax = if (lease.role == LeaseRole.LANDLORD && lease.flatTaxBps == 0) {
            yearlyRentCents * 200L / BpsScale
        } else {
            null
        }
        val utilities = plan.items.filter {
            it.category == BudgetCategory.HOUSING_UTILITIES || it.category == BudgetCategory.PHONE_INTERNET
        }
        val utilitiesMonthly = utilities.sumOf { it.monthlyCents }
        val monthlyLeaseShare = lease.monthlyCents / lease.everyMonths.coerceAtLeast(1)

        val currentMonth = YearMonth.from(today)
        val chart = (ChartMonths - 1 downTo 0).map { back ->
            val ym = currentMonth.minusMonths(back)
            val monthPaid = paidEntries.filter { YearMonth.from(it.entry.date) == ym }
            val monthPaidCents = monthPaid.sumOf { it.entry.amountCents }
            val isSkipped = lease.skippedDueDates.any { YearMonth.from(it) == ym }
            val dueMonth = YearMonth.from(lease.nextDue)
            val state = when {
                monthPaidCents >= lease.monthlyCents -> LeasePaymentState.PAID
                monthPaidCents > 0L -> LeasePaymentState.PARTIAL
                isSkipped -> LeasePaymentState.SKIPPED
                dueMonth == ym && lease.nextDue.isBefore(today) -> LeasePaymentState.LATE
                dueMonth == ym -> LeasePaymentState.UPCOMING
                else -> LeasePaymentState.NONE
            }
            LeaseMonthPoint(ym, state, monthPaidCents)
        }

        val history = buildList {
            paidEntries.forEach { entry ->
                val isPartial = entry.entry.amountCents < lease.monthlyCents && entry.entry.id.count { it == ':' } > 2
                add(
                    LeaseHistoryEntry(
                        key = entry.entry.id,
                        date = entry.entry.date,
                        amountCents = entry.entry.amountCents,
                        state = if (isPartial) LeasePaymentState.PARTIAL else LeasePaymentState.PAID,
                    ),
                )
            }
            lease.skippedDueDates.forEach { skipped ->
                add(
                    LeaseHistoryEntry(
                        key = "skip:${lease.id}:$skipped",
                        date = skipped,
                        amountCents = lease.monthlyCents,
                        state = LeasePaymentState.SKIPPED,
                    ),
                )
            }
            if (lease.endsOn == null || !lease.nextDue.isAfter(lease.endsOn)) {
                add(
                    LeaseHistoryEntry(
                        key = "due:${lease.id}:${lease.nextDue}",
                        date = lease.nextDue,
                        amountCents = lease.remainingCents,
                        state = when {
                            lease.partialPaidCents > 0L -> LeasePaymentState.PARTIAL
                            lease.nextDue.isBefore(today) -> LeasePaymentState.LATE
                            else -> LeasePaymentState.UPCOMING
                        },
                    ),
                )
            }
        }.sortedByDescending { it.date }

        return LeaseSummary(
            status = status,
            progressPercent = progress,
            daysToEnd = daysToEnd,
            monthsRemaining = monthsRemaining,
            noticeDeadline = deadline,
            daysToNotice = daysToNotice,
            nextIncreaseOn = increase,
            rentAfterIncreaseCents = increase?.let { rentAfterIncrease(lease) + lease.chargesCents },
            paidThisYearCents = paidInYear(lease, ledger, today.year),
            totalCostPerYearCents = lease.monthlyCents * MonthsPerYear / lease.everyMonths.coerceAtLeast(1),
            monthlyAdjustmentReserveCents = lease.expectedAdjustmentCents / MonthsPerYear,
            annualFlatTaxCents = annualFlatTax,
            registrationTaxCents = registrationTax,
            last12Months = chart,
            history = history,
            utilities = utilities,
            utilitiesMonthlyCents = utilitiesMonthly,
            totalHousingMonthlyCents = monthlyLeaseShare + utilitiesMonthly,
        )
    }
}
