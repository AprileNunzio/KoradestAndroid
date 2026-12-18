package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SalaryComponentKey
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class PayYear(
    val year: Int,
    val months: Map<Int, Long>,
) {
    val totalCents: Long = months.values.sum()
    val averageCents: Long = if (months.isEmpty()) 0L else totalCents / months.size
    val bestMonth: Int? = months.maxByOrNull { it.value }?.key
    val lowestMonth: Int? = months.minByOrNull { it.value }?.key
    val running: List<Long> = (1..(months.keys.maxOrNull() ?: 0)).runningFold(0L) { sum, month ->
        sum + (months[month] ?: 0L)
    }.drop(1)
}

data class PayComparison(
    val current: PayYear,
    val previous: PayYear,
    val currentCents: Long,
    val previousCents: Long,
    val comparedMonths: Int,
) {
    val differenceCents: Long = currentCents - previousCents
    val percent: Int = if (previousCents == 0L) 0 else (differenceCents * 100 / previousCents).toInt()
}

enum class PaymentKind { ORDINARY, ARREARS, ACCESSORY, SUBSTITUTE, OTHER }

data class ServiceYear(
    val firstYear: Int,
    val days: Int,
)

enum class AdviceKind {
    NEXT_PAYMENT,
    CONTRACT_ENDING,
    UNEMPLOYMENT_WINDOW,
    PAY_UP,
    PAY_DOWN,
    LOAN_SHARE,
    WITHHELD_SHARE,
    THIRTEENTH,
    CERTIFICATE_READY,
}

data class Advice(
    val kind: AdviceKind,
    val number: Int = 0,
    val amountCents: Long = 0L,
    val date: LocalDate? = null,
)

data class AdviceInput(
    val today: LocalDate,
    val payslips: List<Payslip>,
    val payments: List<SchoolPayment>,
    val details: List<PaymentDetail>,
    val contracts: List<SchoolContract>,
    val salaries: List<AnnualSalary>,
    val latestCertificateYear: Int?,
)

object NoipaInsights {

    const val UnemploymentWindowDays = 68
    private const val EndingSoonDays = 60
    private const val RelevantChange = 3

    fun payYears(payslips: List<Payslip>): List<PayYear> = payslips
        .filter { it.netCents > 0L }
        .groupBy { it.referenceMonth.year }
        .map { (year, entries) ->
            PayYear(
                year,
                entries.groupBy { it.referenceMonth.monthValue }
                    .mapValues { (_, month) -> month.sumOf { it.netCents } }
                    .toSortedMap(),
            )
        }
        .sortedByDescending { it.year }

    fun compare(years: List<PayYear>, year: Int): PayComparison? {
        val current = years.firstOrNull { it.year == year } ?: return null
        val previous = years.firstOrNull { it.year == year - 1 } ?: return null
        val shared = current.months.keys.intersect(previous.months.keys)
        if (shared.isEmpty()) return null
        return PayComparison(
            current = current,
            previous = previous,
            currentCents = shared.sumOf { current.months.getValue(it) },
            previousCents = shared.sumOf { previous.months.getValue(it) },
            comparedMonths = shared.size,
        )
    }

    fun kindOf(description: String): PaymentKind {
        val text = description.uppercase()
        return when {
            "ARRETRAT" in text -> PaymentKind.ARREARS
            "ACCESSOR" in text -> PaymentKind.ACCESSORY
            "SUPPLEN" in text -> PaymentKind.SUBSTITUTE
            "ORDINARIA" in text -> PaymentKind.ORDINARY
            else -> PaymentKind.OTHER
        }
    }

    fun paymentKinds(payments: List<SchoolPayment>): List<Pair<PaymentKind, Long>> = payments
        .groupBy { kindOf(it.description) }
        .map { (kind, entries) -> kind to entries.sumOf { it.amountCents } }
        .sortedByDescending { it.second }

    fun usualPayableDay(details: List<PaymentDetail>): Int? = details
        .mapNotNull { it.payableOn?.dayOfMonth }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key

    fun serviceYears(contracts: List<SchoolContract>, today: LocalDate): List<ServiceYear> {
        val merged = ArrayList<Pair<LocalDate, LocalDate>>()
        contracts
            .map { it.start to minOf(it.end, today) }
            .filter { !it.second.isBefore(it.first) }
            .sortedBy { it.first }
            .forEach { range ->
                val last = merged.lastOrNull()
                if (last != null && !range.first.isAfter(last.second.plusDays(1))) {
                    merged[merged.lastIndex] = last.first to maxOf(last.second, range.second)
                } else {
                    merged += range
                }
            }
        val perYear = HashMap<Int, Int>()
        merged.forEach { (start, end) ->
            var year = schoolYearOf(start)
            while (true) {
                val yearStart = LocalDate.of(year, 9, 1)
                val yearEnd = LocalDate.of(year + 1, 8, 31)
                if (yearStart.isAfter(end)) break
                val from = maxOf(start, yearStart)
                val to = minOf(end, yearEnd)
                if (!to.isBefore(from)) {
                    perYear.merge(year, ChronoUnit.DAYS.between(from, to).toInt() + 1, Int::plus)
                }
                year++
            }
        }
        return perYear.map { (year, count) -> ServiceYear(year, count) }.sortedBy { it.firstYear }
    }

    private fun schoolYearOf(date: LocalDate): Int = if (date.month >= Month.SEPTEMBER) date.year else date.year - 1

    fun advice(input: AdviceInput): List<Advice> = listOfNotNull(
        nextPayment(input),
        contractEnding(input),
        unemploymentWindow(input),
        payChange(input),
        loanShare(input),
        withheldShare(input),
        thirteenth(input),
        input.latestCertificateYear?.let { Advice(AdviceKind.CERTIFICATE_READY, number = it) },
    )

    private fun nextPayment(input: AdviceInput): Advice? {
        val details = input.details.associateBy { it.reference }
        val next = input.payments.filter { it.isUpcoming(input.today, details[it.reference]) }.minByOrNull { it.paidIn }
            ?: return null
        val due = details[next.reference]?.payableOn
        return Advice(
            kind = AdviceKind.NEXT_PAYMENT,
            number = due?.let { ChronoUnit.DAYS.between(input.today, it).toInt() } ?: -1,
            amountCents = next.amountCents,
            date = due ?: next.paidIn.atDay(1),
        )
    }

    private fun contractEnding(input: AdviceInput): Advice? {
        val active = input.contracts.filter { it.isActive(input.today) }.maxByOrNull { it.end } ?: return null
        if (input.contracts.any { it.start.isAfter(active.end) }) return null
        val days = ChronoUnit.DAYS.between(input.today, active.end).toInt()
        return if (days <= EndingSoonDays) Advice(AdviceKind.CONTRACT_ENDING, number = days, date = active.end) else null
    }

    private fun unemploymentWindow(input: AdviceInput): Advice? {
        val last = input.contracts.maxByOrNull { it.end } ?: return null
        if (!last.end.isBefore(input.today)) return null
        val deadline = last.end.plusDays(UnemploymentWindowDays.toLong())
        if (deadline.isBefore(input.today)) return null
        return Advice(
            kind = AdviceKind.UNEMPLOYMENT_WINDOW,
            number = ChronoUnit.DAYS.between(input.today, deadline).toInt(),
            date = deadline,
        )
    }

    private fun payChange(input: AdviceInput): Advice? {
        val years = payYears(input.payslips)
        val comparison = years.firstOrNull()?.let { compare(years, it.year) } ?: return null
        val percent = comparison.percent
        if (percent in -RelevantChange..RelevantChange) return null
        return Advice(
            kind = if (percent > 0) AdviceKind.PAY_UP else AdviceKind.PAY_DOWN,
            number = kotlin.math.abs(percent),
            amountCents = kotlin.math.abs(comparison.differenceCents),
        )
    }

    private fun loanShare(input: AdviceInput): Advice? {
        val salary = input.salaries.maxByOrNull { it.year } ?: return null
        val loans = salary.components.filter { it.key == SalaryComponentKey.LOANS }.sumOf { it.amountCents }
        if (loans <= 0L || salary.netCents <= 0L) return null
        return Advice(AdviceKind.LOAN_SHARE, number = (loans * 100 / (salary.netCents + loans)).toInt(), amountCents = loans)
    }

    private fun withheldShare(input: AdviceInput): Advice? {
        val salary = input.salaries.maxByOrNull { it.year } ?: return null
        val withheld = salary.grossCents - salary.netCents
        if (salary.grossCents <= 0L || withheld <= 0L) return null
        return Advice(AdviceKind.WITHHELD_SHARE, number = (withheld * 100 / salary.grossCents).toInt(), amountCents = withheld)
    }

    private fun thirteenth(input: AdviceInput): Advice? {
        val month = YearMonth.from(input.today).month
        return if (month == Month.NOVEMBER || month == Month.DECEMBER) Advice(AdviceKind.THIRTEENTH) else null
    }

}
