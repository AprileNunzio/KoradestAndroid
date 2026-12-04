package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

data class SchoolContract(
    val kind: String,
    val start: LocalDate,
    val end: LocalDate,
    val schoolCode: String,
    val weeklyHours: String,
    val status: String,
    val rawCells: List<String> = emptyList(),
) {
    fun isActive(today: LocalDate): Boolean = !today.isBefore(start) && !today.isAfter(end)
}

data class SchoolPayment(
    val paidIn: YearMonth,
    val competence: YearMonth,
    val description: String,
    val status: String,
    val amountCents: Long,
    val reference: PaymentReference? = null,
) {
    fun isUpcoming(today: LocalDate, detail: PaymentDetail?): Boolean {
        val due = detail?.payableOn
        return if (due != null) !due.isBefore(today) else paidIn > YearMonth.from(today)
    }
}

data class SchoolInstallment(
    val period: YearMonth,
    val amountCents: Long,
    val status: String = "",
    val details: List<String> = emptyList(),
    val reference: PaymentReference? = null,
    val detailRef: List<String> = emptyList(),
)

data class SeveranceFile(
    val start: LocalDate,
    val end: LocalDate,
    val model: String,
    val details: List<String>,
)

object SchoolRecords {

    private val DateFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val DatePattern = Regex("^\\d{2}/\\d{2}/\\d{4}$")
    private val MonthPattern = Regex("^(\\d{2})\\s*[/-]\\s*(\\d{4})$")
    private val AmountPattern = Regex("^-?\\d{1,3}(\\.\\d{3})*,\\d{2}$|^-?\\d+,\\d{2}$")
    private val SchoolCodePattern = Regex("^[A-Z]{4}[A-Z0-9]{6}$")
    private val HoursPattern = Regex("^\\d{1,2}:\\d{2}$")
    private val SeveranceModel = Regex("^TFR\\d*$")

    fun contracts(rows: List<SchoolPayrollRow>): List<SchoolContract> =
        cellsOf(rows, SchoolPayrollSection.CONTRACTS).mapNotNull { cells ->
            val dates = cells.mapNotNull(::date)
            if (dates.size < 2) return@mapNotNull null
            val firstDate = cells.indexOfFirst { date(it) != null }
            val kind = cells.take(firstDate).firstOrNull { cell -> cell.any(Char::isLowerCase) }.orEmpty()
            val trailing = cells.drop(firstDate).filter { date(it) == null }
            SchoolContract(
                kind = kind,
                start = dates[0],
                end = dates[1],
                schoolCode = cells.firstOrNull { SchoolCodePattern.matches(it) }.orEmpty(),
                weeklyHours = trailing.firstOrNull { HoursPattern.matches(it) }.orEmpty(),
                status = trailing.firstOrNull { !HoursPattern.matches(it) && !SchoolCodePattern.matches(it) }.orEmpty(),
                rawCells = cells,
            )
        }.distinct().sortedByDescending { it.start }

    fun payments(rows: List<SchoolPayrollRow>): List<SchoolPayment> =
        rows.filter { it.section == SchoolPayrollSection.PAYMENTS }.mapNotNull { row ->
            val cells = row.cells.map(String::trim).filter(String::isNotEmpty)
            val months = cells.mapNotNull(::month)
            val amount = cells.lastOrNull { AmountPattern.matches(it) }?.let(::cents) ?: return@mapNotNull null
            if (months.isEmpty()) return@mapNotNull null
            val lastMonth = cells.indexOfLast { month(it) != null }
            val trailing = cells.drop(lastMonth + 1).filterNot { AmountPattern.matches(it) }
            SchoolPayment(
                paidIn = months[0],
                competence = months.getOrElse(1) { months[0] },
                description = trailing.firstOrNull().orEmpty().substringAfter(" - "),
                status = trailing.getOrNull(1).orEmpty(),
                amountCents = amount,
                reference = PaymentReference.from(row.detailRef),
            )
        }.sortedWith(compareByDescending<SchoolPayment> { it.paidIn }.thenByDescending { it.competence })

    fun installments(rows: List<SchoolPayrollRow>): List<SchoolInstallment> =
        rows.filter { it.section == SchoolPayrollSection.INSTALLMENTS }.mapNotNull { row ->
            val cells = row.cells.map(String::trim).filter(String::isNotEmpty)
            val periodIndex = cells.indexOfFirst { month(it) != null }
            if (periodIndex < 0) return@mapNotNull null
            val period = month(cells[periodIndex]) ?: return@mapNotNull null
            val amount = cells.lastOrNull { AmountPattern.matches(it) }?.let(::cents) ?: return@mapNotNull null
            val trailing = cells.drop(periodIndex + 1).filterNot { AmountPattern.matches(it) }
            SchoolInstallment(
                period = period,
                amountCents = amount,
                status = trailing.firstOrNull().orEmpty(),
                details = trailing,
                reference = PaymentReference.from(row.detailRef),
                detailRef = row.detailRef,
            )
        }.sortedByDescending { it.period }

    fun paymentsForInstallment(period: YearMonth, payments: List<SchoolPayment>): List<SchoolPayment> =
        payments.filter { it.competence == period }.ifEmpty { payments.filter { it.paidIn == period } }

    fun contractsForPeriod(period: YearMonth, contracts: List<SchoolContract>): List<SchoolContract> =
        contracts.filter { !it.start.isAfter(period.atEndOfMonth()) && !it.end.isBefore(period.atDay(1)) }

    fun severance(rows: List<SchoolPayrollRow>): List<SeveranceFile> =
        cellsOf(rows, SchoolPayrollSection.SEVERANCE).mapNotNull { cells ->
            val dates = cells.mapNotNull(::date)
            if (dates.size < 2) return@mapNotNull null
            val trailing = cells.drop(cells.indexOfLast { date(it) != null } + 1)
            SeveranceFile(
                start = dates[0],
                end = dates[1],
                model = trailing.firstOrNull { SeveranceModel.matches(it) }.orEmpty(),
                details = trailing.filterNot { SeveranceModel.matches(it) || it.all(Char::isDigit) },
            )
        }.distinct().sortedByDescending { it.start }

    fun creditDates(payments: List<SchoolPayment>, details: List<PaymentDetail>): Map<Pair<YearMonth, Long>, LocalDate> {
        val known = details.associateBy { it.reference }
        return payments.mapNotNull { payment ->
            val detail = known[payment.reference]
            val date = detail?.payableOn ?: detail?.collectedOn
            date?.let { (payment.paidIn to payment.amountCents) to it }
        }.toMap()
    }

    private fun cellsOf(rows: List<SchoolPayrollRow>, section: SchoolPayrollSection): List<List<String>> =
        rows.filter { it.section == section }.map { row -> row.cells.map(String::trim).filter(String::isNotEmpty) }

    private fun date(raw: String): LocalDate? {
        if (!DatePattern.matches(raw)) return null
        return try {
            LocalDate.parse(raw, DateFormat)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private fun month(raw: String): YearMonth? {
        val match = MonthPattern.matchEntire(raw) ?: return null
        val value = match.groupValues[1].toInt()
        return if (value in 1..12) YearMonth.of(match.groupValues[2].toInt(), value) else null
    }

    private fun cents(raw: String): Long? =
        raw.replace(".", "").replace(",", "").toLongOrNull()
}
