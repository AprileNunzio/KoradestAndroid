package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.PlannedItem
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class LedgerOrigin { MANUAL, NOIPA }

data class LedgerEntry(
    val entry: BudgetEntry,
    val origin: LedgerOrigin,
    val expected: Boolean,
)

data class DueItem(
    val date: LocalDate,
    val description: String,
    val amountCents: Long,
    val category: BudgetCategory,
    val plannedId: String?,
    val settleable: Boolean,
)

data class NoipaCreditProposal(
    val sourceId: String,
    val date: LocalDate,
    val description: String,
    val amountCents: Long,
    val category: BudgetCategory,
)

enum class SpendingGroup { NEEDS, WANTS, SAVINGS }

data class LimitStatus(
    val category: BudgetCategory,
    val limitCents: Long,
    val spentCents: Long,
) {
    val percent: Int = if (limitCents <= 0L) 0 else (spentCents * 100 / limitCents).toInt()
    val exceeded: Boolean = spentCents > limitCents
}

data class MonthFlow(
    val month: YearMonth,
    val incomeCents: Long,
    val expenseCents: Long,
) {
    val balanceCents: Long = incomeCents - expenseCents
}

data class MonthPicture(
    val month: YearMonth,
    val receivedCents: Long,
    val expectedCents: Long,
    val spentCents: Long,
    val toPayCents: Long,
    val availableCents: Long,
    val dailyCents: Long,
    val remainingDays: Int,
    val byCategory: Map<BudgetCategory, Long>,
    val byGroup: Map<SpendingGroup, Long>,
    val limits: List<LimitStatus>,
    val accountBased: Boolean = false,
    val accountsPoolCents: Long = 0L,
    val includedCardExpenseCents: Long = 0L,
    val projectedEndOfMonthCents: Long = availableCents + expectedCents,
    val seasonalReserveCents: Long = 0L,
    val nextExpectedIncomeDate: LocalDate? = null,
    val probableIncomeCents: Long = 0L,
) {
    val prudentlyAvailableCents: Long
        get() = availableCents - seasonalReserveCents

    val prudentDailyCents: Long
        get() = if (remainingDays > 0 && prudentlyAvailableCents > 0L) prudentlyAvailableCents / remainingDays else 0L
}

enum class BudgetAdviceKind {
    START,
    SHORTFALL,
    OVERDUE,
    LIMIT_EXCEEDED,
    LIMIT_CLOSE,
    SAVING_WELL,
    SAVING_LOW,
    NEEDS_HEAVY,
    SUBSCRIPTIONS,
    LOANS_HEAVY,
    EMERGENCY_FUND,
    SET_ASIDE,
}

data class BudgetAdvice(
    val kind: BudgetAdviceKind,
    val amountCents: Long = 0L,
    val number: Int = 0,
    val category: BudgetCategory? = null,
)

object FamilyBudget {

    private const val NoipaPrefix = "noipa:"
    private const val DefaultCreditDay = 23
    private const val HistoryMonths = 12L
    private const val RecentCreditDays = 90L
    private const val GoodSaving = 10
    private const val HeavyNeeds = 60
    private const val HeavyLoans = 30
    private const val CloseLimit = 80
    private const val EmergencyMonths = 3
    private const val MaxOccurrences = 600

    private val Wants = setOf(
        BudgetCategory.EATING_OUT, BudgetCategory.LEISURE, BudgetCategory.TRAVEL, BudgetCategory.SUBSCRIPTIONS,
        BudgetCategory.GIFTS, BudgetCategory.CLOTHING, BudgetCategory.PERSONAL_CARE, BudgetCategory.OTHER_EXPENSE,
    )

    fun groupOf(category: BudgetCategory): SpendingGroup = when (category) {
        BudgetCategory.SAVINGS -> SpendingGroup.SAVINGS
        in Wants -> SpendingGroup.WANTS
        else -> SpendingGroup.NEEDS
    }

    fun paymentSourceId(payment: SchoolPayment): String =
        payment.reference?.let { "noipa-pay:${it.enrolment}:${it.installment}:${it.emission}" }
            ?: "noipa-pay:${payment.paidIn}:${payment.amountCents}"

    fun unrecordedNoipaCredits(
        snapshot: NoipaSnapshot,
        archive: NoipaArchive,
        manual: List<BudgetEntry>,
        today: LocalDate,
    ): List<NoipaCreditProposal> {
        val cutoff = today.minusDays(RecentCreditDays)
        val linked = manual.mapNotNull { it.sourcePayslipId }.toSet()
        val manualMatches: (LocalDate, Long) -> Boolean = { date, amount ->
            manual.any { entry ->
                entry.type == MovementType.INCOME &&
                    entry.amountCents == amount &&
                    kotlin.math.abs(ChronoUnit.DAYS.between(entry.date, date)) <= 4L
            }
        }
        val payments = SchoolRecords.payments(archive.school)
        val credits = SchoolRecords.creditDates(payments, archive.payments)
        val details = archive.payments.associateBy { it.reference }
        val result = mutableListOf<NoipaCreditProposal>()
        val seenKeys = mutableSetOf<Pair<YearMonth, Long>>()

        snapshot.payslips
            .filter { it.netCents > 0L && it.id !in linked }
            .forEach { payslip ->
                val date = payslip.payableOn
                    ?: credits[payslip.referenceMonth to payslip.netCents]
                    ?: payslip.referenceMonth.atDay(DefaultCreditDay)
                if (!date.isAfter(today) && !date.isBefore(cutoff) && !manualMatches(date, payslip.netCents)) {
                    val extra = payslip.issueType.contains("vari", ignoreCase = true)
                    result.add(
                        NoipaCreditProposal(
                            sourceId = payslip.id,
                            date = date,
                            description = payslip.administration.ifBlank { payslip.issueType },
                            amountCents = payslip.netCents,
                            category = if (extra) BudgetCategory.EXTRA_INCOME else BudgetCategory.SALARY,
                        ),
                    )
                    seenKeys.add(payslip.referenceMonth to payslip.netCents)
                }
            }

        payments.forEach { payment ->
            val sourceId = paymentSourceId(payment)
            val detail = details[payment.reference] ?: return@forEach
            val date = detail.effectiveCollectedOn(today) ?: detail.payableOn ?: detail.collectedOn ?: return@forEach
            val collected = !date.isAfter(today)
            if (
                collected &&
                payment.amountCents > 0L &&
                sourceId !in linked &&
                (payment.paidIn to payment.amountCents) !in seenKeys &&
                !date.isAfter(today) &&
                !date.isBefore(cutoff) &&
                !manualMatches(date, payment.amountCents)
            ) {
                val extra = NoipaInsights.kindOf(payment.description) != PaymentKind.ORDINARY
                result.add(
                    NoipaCreditProposal(
                        sourceId = sourceId,
                        date = date,
                        description = payment.description,
                        amountCents = payment.amountCents,
                        category = if (extra) BudgetCategory.EXTRA_INCOME else BudgetCategory.SALARY,
                    ),
                )
            }
        }
        val sorted = result.sortedByDescending { it.date }
        val latestMonth = sorted.firstOrNull()?.let { YearMonth.from(it.date) } ?: return emptyList()
        return sorted.filter { YearMonth.from(it.date) == latestMonth }
    }

    fun noipaIncome(
        snapshot: NoipaSnapshot,
        archive: NoipaArchive,
        manual: List<BudgetEntry>,
        today: LocalDate,
        ignoredSourceIds: Set<String> = emptySet(),
    ): List<LedgerEntry> {
        val linked = manual.mapNotNull { it.sourcePayslipId }.toSet()
        val excluded = linked + ignoredSourceIds
        val payments = SchoolRecords.payments(archive.school)
        val credits = SchoolRecords.creditDates(payments, archive.payments)
        val paid = snapshot.payslips.filter { it.netCents > 0L }
        val allFromPayslips = paid.filterNot { it.id in excluded }.map { payslip ->
            val date = payslip.payableOn
                ?: credits[payslip.referenceMonth to payslip.netCents]
                ?: payslip.referenceMonth.atDay(DefaultCreditDay)
            income(
                id = payslip.id,
                date = date,
                description = payslip.administration.ifBlank { payslip.issueType },
                amount = payslip.netCents,
                extra = payslip.issueType.contains("vari", ignoreCase = true),
                today = today,
            )
        }
        val latestCreditedMonth = allFromPayslips
            .filterNot { it.expected }
            .maxOfOrNull { YearMonth.from(it.entry.date) }
        val fromPayslips = allFromPayslips.filter { item ->
            item.expected || latestCreditedMonth == null || YearMonth.from(item.entry.date) == latestCreditedMonth
        }
        val covered = paid.map { it.referenceMonth to it.netCents }.toSet()
        val details = archive.payments.associateBy { it.reference }
        val upcoming = payments
            .filter { (it.paidIn to it.amountCents) !in covered }
            .filterNot { paymentSourceId(it) in excluded }
            .filter { it.isUpcoming(today, details[it.reference]) }
            .mapIndexed { index, payment ->
                val detail = details[payment.reference]
                income(
                    id = "payment-${payment.paidIn}-${payment.amountCents}-$index",
                    date = detail?.payableOn ?: payment.paidIn.atDay(DefaultCreditDay),
                    description = payment.description,
                    amount = payment.amountCents,
                    extra = NoipaInsights.kindOf(payment.description) != PaymentKind.ORDINARY,
                    today = today,
                )
            }
        return fromPayslips + upcoming
    }

    fun ledger(
        manual: List<BudgetEntry>,
        snapshot: NoipaSnapshot,
        archive: NoipaArchive,
        plan: FamilyPlan,
        today: LocalDate,
    ): List<LedgerEntry> {
        val own = manual.map { LedgerEntry(it, LedgerOrigin.MANUAL, it.date.isAfter(today)) }
        val automatic = if (plan.noipaIncome) {
            noipaIncome(snapshot, archive, manual, today, plan.ignoredNoipaSourceIds)
        } else {
            emptyList()
        }
        return (own + automatic).sortedWith(compareByDescending<LedgerEntry> { it.entry.date }.thenBy { it.entry.id })
    }

    fun dueItems(plan: FamilyPlan, until: LocalDate): List<DueItem> =
        (plannedDues(plan, until) + loanDues(plan, until) + leaseDues(plan, until)).sortedBy { it.date }

    private fun loanDues(plan: FamilyPlan, until: LocalDate): List<DueItem> = plan.loans
        .filterNot { it.withheldFromPay }
        .flatMap { loan ->
            Debts.schedule(loan).installments.takeWhile { !it.date.isAfter(until) }.mapIndexed { index, row ->
                DueItem(
                    date = row.date,
                    description = loan.name,
                    amountCents = row.amountCents,
                    category = if (loan.kind == LoanKind.MORTGAGE) {
                        BudgetCategory.RENT_MORTGAGE
                    } else {
                        BudgetCategory.LOAN_INSTALLMENT
                    },
                    plannedId = "${SettleDueUseCase.LoanPrefix}:${loan.id}",
                    settleable = index == 0,
                )
            }
        }

    private fun leaseDues(plan: FamilyPlan, until: LocalDate): List<DueItem> = plan.leases.flatMap { lease ->
        generateSequence(lease.nextDue) { Debts.following(it, lease.dueDay, lease.everyMonths) }
            .take(MaxOccurrences)
            .takeWhile { date -> !date.isAfter(until) && lease.endsOn?.let { !date.isAfter(it) } != false }
            .mapIndexed { index, date ->
                DueItem(
                    date = date,
                    description = lease.name,
                    amountCents = if (index == 0) lease.remainingCents else lease.monthlyCents,
                    category = BudgetCategory.RENT_MORTGAGE,
                    plannedId = "${SettleDueUseCase.LeasePrefix}:${lease.id}",
                    settleable = index == 0,
                )
            }
            .toList()
    }

    private fun plannedDues(plan: FamilyPlan, until: LocalDate): List<DueItem> = plan.items.flatMap { item ->
        generateSequence(item.settled) { it + 1 }
            .take(MaxOccurrences)
            .map { index -> index to item.occurrence(index) }
            .takeWhile { (_, date) -> date != null && !date.isAfter(until) }
            .map { (index, date) ->
                DueItem(
                    date = checkNotNull(date),
                    description = item.description,
                    amountCents = item.amountCents,
                    category = item.category,
                    plannedId = item.id,
                    settleable = index == item.settled,
                )
            }
            .toList()
    }

    fun picture(
        ledger: List<LedgerEntry>,
        plan: FamilyPlan,
        month: YearMonth,
        today: LocalDate,
        seasonalReserveCents: Long = 0L,
    ): MonthPicture {
        val entries = ledger.filter { YearMonth.from(it.entry.date) == month }
        val incomes = entries.filter { it.entry.type == MovementType.INCOME }
        val expenses = entries.filter { it.entry.type == MovementType.EXPENSE }
        val current = YearMonth.from(today)
        val due = if (month < current) {
            emptyList()
        } else {
            dueItems(plan, month.atEndOfMonth()).filter { month == current || YearMonth.from(it.date) == month }
        }
        val plannedIncome = due.filter { it.category.type == MovementType.INCOME }.sumOf { it.amountCents }
        val toPay = due.filter { it.category.type == MovementType.EXPENSE }.sumOf { it.amountCents } +
            expenses.filter { it.expected }.sumOf { it.entry.amountCents }
        val received = incomes.filterNot { it.expected }.sumOf { it.entry.amountCents }
        val expected = incomes.filter { it.expected }.sumOf { it.entry.amountCents } + plannedIncome
        val nextExpectedIncomeDate = (
            incomes.filter { it.expected }.map { it.entry.date } +
                due.filter { it.category.type == MovementType.INCOME }.map { it.date }
            ).minOrNull()
        val done = expenses.filterNot { it.expected }
        val spent = done.sumOf { it.entry.amountCents }
        val wallet = if (month == current && plan.accounts.any { it.countsInMonthlyBudget }) {
            Wallet.picture(plan, ledger, today)
        } else {
            null
        }
        val accountBased = wallet != null
        val accountsPool = wallet?.budgetLiquidCents ?: 0L
        val includedCards = wallet?.includedCardMonthlyCents ?: 0L
        val available = if (wallet != null) {
            accountsPool - includedCards - toPay
        } else {
            received - spent - toPay
        }
        val projectedEndOfMonth = available + expected
        val days = when {
            month < current -> 0
            month > current -> month.lengthOfMonth()
            else -> ChronoUnit.DAYS.between(today, month.atEndOfMonth()).toInt() + 1
        }
        val byCategory = expenses.groupBy { it.entry.category }
            .mapValues { (_, values) -> values.sumOf { it.entry.amountCents } }
            .toList().sortedByDescending { it.second }.toMap()
        return MonthPicture(
            month = month,
            receivedCents = received,
            expectedCents = expected,
            spentCents = spent,
            toPayCents = toPay,
            availableCents = available,
            dailyCents = if (days > 0 && available > 0L) available / days else 0L,
            remainingDays = days,
            byCategory = byCategory,
            byGroup = byCategory.entries.groupBy { groupOf(it.key) }.mapValues { (_, values) -> values.sumOf { it.value } },
            limits = plan.limits.map { LimitStatus(it.category, it.monthlyCents, byCategory[it.category] ?: 0L) }
                .sortedByDescending { it.percent },
            accountBased = accountBased,
            accountsPoolCents = accountsPool,
            includedCardExpenseCents = includedCards,
            projectedEndOfMonthCents = projectedEndOfMonth,
            seasonalReserveCents = seasonalReserveCents.coerceAtLeast(0L),
            nextExpectedIncomeDate = nextExpectedIncomeDate,
        )
    }

    fun history(ledger: List<LedgerEntry>, today: LocalDate): List<MonthFlow> {
        val current = YearMonth.from(today)
        return (HistoryMonths - 1 downTo 0).map { back ->
            val month = current.minusMonths(back)
            val entries = ledger.filter { !it.expected && YearMonth.from(it.entry.date) == month }
            MonthFlow(
                month,
                entries.filter { it.entry.type == MovementType.INCOME }.sumOf { it.entry.amountCents },
                entries.filter { it.entry.type == MovementType.EXPENSE }.sumOf { it.entry.amountCents },
            )
        }
    }

    fun advice(picture: MonthPicture, history: List<MonthFlow>, plan: FamilyPlan, today: LocalDate): List<BudgetAdvice> {
        val income = picture.receivedCents + picture.expectedCents
        val tracked = history.filter { it.expenseCents > 0L }
        if (tracked.isEmpty() && picture.spentCents == 0L && plan.items.isEmpty() && plan.loans.isEmpty() && plan.leases.isEmpty()) {
            return listOf(BudgetAdvice(BudgetAdviceKind.START))
        }
        val advice = ArrayList<BudgetAdvice>()
        if (picture.availableCents < 0L) advice += BudgetAdvice(BudgetAdviceKind.SHORTFALL, -picture.availableCents)
        val overdue = dueItems(plan, today.minusDays(1)).filter { it.category.type == MovementType.EXPENSE }
        if (overdue.isNotEmpty()) {
            advice += BudgetAdvice(BudgetAdviceKind.OVERDUE, overdue.sumOf { it.amountCents }, overdue.size)
        }
        val setAside = SetAside.plan(plan, today)
        if (setAside.items.isNotEmpty()) {
            advice += BudgetAdvice(BudgetAdviceKind.SET_ASIDE, setAside.monthlyCents, setAside.items.size)
        }
        picture.limits.forEach { status ->
            if (status.exceeded) {
                advice += BudgetAdvice(
                    BudgetAdviceKind.LIMIT_EXCEEDED, status.spentCents - status.limitCents, status.percent, status.category,
                )
            } else if (status.percent >= CloseLimit) {
                advice += BudgetAdvice(
                    BudgetAdviceKind.LIMIT_CLOSE, status.limitCents - status.spentCents, status.percent, status.category,
                )
            }
        }
        if (income > 0L && picture.spentCents > 0L) {
            val monthlyNet = if (picture.accountBased) {
                income - picture.spentCents - picture.toPayCents
            } else {
                picture.availableCents
            }
            val saving = (monthlyNet * 100 / income).toInt()
            if (saving >= GoodSaving) {
                advice += BudgetAdvice(BudgetAdviceKind.SAVING_WELL, monthlyNet, saving)
            } else if (saving >= 0) {
                advice += BudgetAdvice(BudgetAdviceKind.SAVING_LOW, income * GoodSaving / 100, saving)
            }
            val needs = ((picture.byGroup[SpendingGroup.NEEDS] ?: 0L) * 100 / income).toInt()
            if (needs > HeavyNeeds) advice += BudgetAdvice(BudgetAdviceKind.NEEDS_HEAVY, number = needs)
            val loans = ((picture.byCategory[BudgetCategory.LOAN_INSTALLMENT] ?: 0L) * 100 / income).toInt()
            if (loans > HeavyLoans) advice += BudgetAdvice(BudgetAdviceKind.LOANS_HEAVY, number = loans)
        }
        val subscriptions = plan.items.filter { it.category == BudgetCategory.SUBSCRIPTIONS }
        val yearly = subscriptions.sumOf(PlannedItem::monthlyCents) * 12
        if (yearly > 0L) advice += BudgetAdvice(BudgetAdviceKind.SUBSCRIPTIONS, yearly, subscriptions.size)
        if (tracked.isNotEmpty()) {
            val average = tracked.sumOf { it.expenseCents } / tracked.size
            advice += BudgetAdvice(BudgetAdviceKind.EMERGENCY_FUND, average * EmergencyMonths, EmergencyMonths)
        }
        return advice
    }

    private fun income(
        id: String,
        date: LocalDate,
        description: String,
        amount: Long,
        extra: Boolean,
        today: LocalDate,
    ): LedgerEntry = LedgerEntry(
        entry = BudgetEntry(
            id = NoipaPrefix + id,
            date = date,
            description = description,
            amountCents = amount,
            category = if (extra) BudgetCategory.EXTRA_INCOME else BudgetCategory.SALARY,
            recurring = false,
            notes = "",
            sourcePayslipId = null,
        ),
        origin = LedgerOrigin.NOIPA,
        expected = date.isAfter(today),
    )
}
