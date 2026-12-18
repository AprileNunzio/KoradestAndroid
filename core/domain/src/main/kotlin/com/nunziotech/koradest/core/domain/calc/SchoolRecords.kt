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
    val detailId: String = "",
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

    fun isUncredited(
        today: LocalDate,
        detail: PaymentDetail?,
        fallbackPayableOn: LocalDate? = null,
    ): Boolean {
        if (detail != null && (detail.cancelled || detail.reversalDate.isNotBlank())) return false
        val statusLower = status.lowercase()
        if (SchoolRecords.isCancelledStatus(statusLower)) return false
        if (detail?.effectiveCollectedOn(today) != null) return false
        val due = detail?.payableOn ?: detail?.collectedOn ?: fallbackPayableOn
        if (due != null) return !due.isBefore(today)
        if (SchoolRecords.isPaidStatus(statusLower)) return false
        val currentMonth = YearMonth.from(today)
        if (paidIn > currentMonth) return true
        return !paidIn.isBefore(currentMonth) && SchoolRecords.isWaitingStatus(statusLower)
    }
}

enum class InstallmentStage {
    ELABORATING,
    SCHOOL_AUTHORIZED,
    WAITING_FUNDS,
    PAYMENT_AUTHORIZED,
    PAID,
    CANCELLED_OR_BLOCKED,
}

enum class InstallmentVerification {
    VERIFIED_ORDER,
    VERIFIED_INSTALLMENT_DETAIL,
    VERIFIED_PAYSLIP,
    SETTLED_HISTORICAL,
    UNVERIFIED,
}

data class InstallmentStatusReport(
    val period: YearMonth,
    val totalAmountCents: Long,
    val stage: InstallmentStage,
    val rawStatus: String,
    val payableOn: LocalDate?,
    val collectedOn: LocalDate?,
    val isArrears: Boolean,
    val schoolAccepted: Boolean,
    val approved: Boolean,
    val fundsAvailable: Boolean?,
    val entries: List<SchoolInstallment>,
    val linkedPayments: List<SchoolPayment>,
    val linkedContracts: List<SchoolContract>,
    val schoolAuthDate: LocalDate? = null,
    val verification: InstallmentVerification = InstallmentVerification.UNVERIFIED,
) {
    val isPaid: Boolean get() = stage == InstallmentStage.PAID
    val isPending: Boolean get() = stage != InstallmentStage.PAID && stage != InstallmentStage.CANCELLED_OR_BLOCKED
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
    val detailId: String = "",
)

object SchoolRecords {

    private val DateFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val DatePattern = Regex("^\\d{2}/\\d{2}/\\d{4}$")
    private val MonthPattern = Regex("^(\\d{2})\\s*[/-]\\s*(\\d{4})$")
    private val AmountPattern = Regex("^-?\\d{1,3}(\\.\\d{3})*,\\d{2}$|^-?\\d+,\\d{2}$")
    private val SchoolCodePattern = Regex("^[A-Z]{4}[A-Z0-9]{6}$")
    private val HoursPattern = Regex("^\\d{1,2}:\\d{2}$")
    private val SeveranceModel = Regex("^TFR\\d*$")
    private const val HistoricalSettlementMonths = 2L
    private const val HistoricalInstallmentMonths = 6L

    private val CancelledKeywords = listOf("stornat", "annullat", "respint", "sospes", "bloccat", "rifiutat")
    private val PaidKeywords = listOf("pagat", "riscoss", "accreditat", "estint")
    private val PaymentAuthKeywords = listOf("autorizzato pagamento", "in pagamento", "emess", "liquidabil", "da liquidare", "liquidat")
    private val WaitingFundsKeywords = listOf("attesa fondi", "attesa di fondi", "risorse", "fondi", "capitol", "non disponibil", "copertura")
    private val SchoolAuthKeywords = listOf("autorizzato scuola", "autorizzata scuola", "autorizzato ds", "autorizzato dsga", "accettat", "convalidat", "approvat")

    fun isCancelledStatus(statusLower: String): Boolean = CancelledKeywords.any { it in statusLower }

    private val NegatedPaid = Regex("\\bnon\\s+(pagat|riscoss|accreditat|estint)")

    fun isPaidStatus(statusLower: String): Boolean =
        PaidKeywords.any { it in statusLower } && !NegatedPaid.containsMatchIn(statusLower)

    private fun mentionsSchoolAuthorization(text: String): Boolean =
        SchoolAuthKeywords.any { it in text } || text.containsWord("visto")

    fun isWaitingStatus(statusLower: String): Boolean =
        WaitingFundsKeywords.any { it in statusLower } || "in attesa" in statusLower || "elaborat" in statusLower

    fun contracts(rows: List<SchoolPayrollRow>): List<SchoolContract> =
        rows.filter { it.section == SchoolPayrollSection.CONTRACTS }.mapNotNull { row ->
            val cells = row.cells.map(String::trim).filter(String::isNotEmpty)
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
                detailId = row.detailRef.firstOrNull().orEmpty(),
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
            val parsedAmount = cells.lastOrNull { AmountPattern.matches(it) }?.let(::cents)
            val trailing = cells.drop(periodIndex + 1).filterNot { AmountPattern.matches(it) }
            if (parsedAmount == null && trailing.isEmpty()) return@mapNotNull null
            SchoolInstallment(
                period = period,
                amountCents = parsedAmount ?: 0L,
                status = trailing.firstOrNull().orEmpty(),
                details = trailing,
                reference = PaymentReference.from(row.detailRef),
                detailRef = row.detailRef,
            )
        }.sortedByDescending { it.period }

    fun paymentsForInstallment(period: YearMonth, payments: List<SchoolPayment>): List<SchoolPayment> =
        payments.filter { it.competence == period }

    fun contractsForPeriod(period: YearMonth, contracts: List<SchoolContract>): List<SchoolContract> =
        contracts.filter { !it.start.isAfter(period.atEndOfMonth()) && !it.end.isBefore(period.atDay(1)) }

    fun periodKey(period: YearMonth): String = "%04d%02d".format(period.year, period.monthValue)

    fun evaluateInstallments(
        rows: List<SchoolPayrollRow>,
        paymentDetails: List<PaymentDetail>,
        payslips: List<com.nunziotech.koradest.core.model.Payslip>,
        today: LocalDate,
        installmentDetails: List<com.nunziotech.koradest.core.model.InstallmentDetail> = emptyList(),
    ): List<InstallmentStatusReport> {
        val allInstallments = installments(rows)
        val allPayments = payments(rows)
        val allContracts = contracts(rows)
        val detailsByRef = paymentDetails.associateBy { it.reference }
        val installmentDetailsByKey = installmentDetails.associateBy { it.periodKey }
        val grouped = allInstallments.groupBy { it.period }
        return grouped.entries.map { (period, entries) ->
            evaluateInstallment(
                period = period,
                entries = entries,
                allPayments = allPayments,
                detailsByRef = detailsByRef,
                payslips = payslips,
                allContracts = allContracts,
                today = today,
                installmentDetail = installmentDetailsByKey[periodKey(period)],
            )
        }.sortedByDescending { it.period }
    }

    fun evaluateInstallment(
        period: YearMonth,
        entries: List<SchoolInstallment>,
        allPayments: List<SchoolPayment>,
        detailsByRef: Map<PaymentReference, PaymentDetail>,
        payslips: List<com.nunziotech.koradest.core.model.Payslip>,
        allContracts: List<SchoolContract>,
        today: LocalDate,
        installmentDetail: com.nunziotech.koradest.core.model.InstallmentDetail? = null,
    ): InstallmentStatusReport {
        val linkedPayments = paymentsForInstallment(period, allPayments)
        val linkedContracts = contractsForPeriod(period, allContracts)
        val primaryPayment = linkedPayments.firstOrNull()
        val linkedDetails = linkedPayments.mapNotNull { it.reference?.let(detailsByRef::get) } +
            entries.mapNotNull { it.reference?.let(detailsByRef::get) }
        val primaryDetail = linkedDetails.firstOrNull()
        val matchingPayslip = payslips.firstOrNull { p ->
            p.referenceMonth == period || linkedPayments.any { it.paidIn == p.referenceMonth && it.amountCents == p.netCents }
        }
        val payableOn = primaryDetail?.payableOn
            ?: primaryDetail?.collectedOn
            ?: installmentDetail?.payableOn
            ?: matchingPayslip?.payableOn
        val collectedOn = primaryDetail?.effectiveCollectedOn(today)
        val schoolAuthDate = installmentDetail?.schoolAuthDate ?: installmentDetail?.expenseAuthDate
        val rawStatus = listOfNotNull(
            installmentDetail?.processingStatus?.takeIf { it.isNotBlank() },
            entries.firstOrNull { it.status.isNotBlank() }?.status,
            primaryPayment?.status?.takeIf { it.isNotBlank() },
            linkedContracts.firstOrNull { it.status.isNotBlank() }?.status,
        ).firstOrNull().orEmpty()

        val combinedText = (
            listOfNotNull(installmentDetail?.processingStatus?.takeIf { it.isNotBlank() }) +
                entries.flatMap { listOf(it.status) + it.details } +
                linkedPayments.flatMap { listOf(it.status, it.description) }
            ).joinToString(" ").lowercase()

        val currentMonth = YearMonth.from(today)
        val historicalCutoff = currentMonth.minusMonths(HistoricalSettlementMonths)
        val historicalInstallmentCutoff = currentMonth.minusMonths(HistoricalInstallmentMonths)
        val isCancelled = linkedDetails.any { it.cancelled || it.reversalDate.isNotBlank() } ||
            CancelledKeywords.any { it in combinedText }
        val hasWaitingFunds = WaitingFundsKeywords.any { it in combinedText }
        val hasPaymentAuthKeyword = PaymentAuthKeywords.any { it in combinedText }
        val hasHistoricalSettledPayment = !hasWaitingFunds &&
            (payableOn == null || !payableOn.isAfter(today)) &&
            (
                (primaryPayment != null && !primaryPayment.paidIn.isAfter(historicalCutoff)) ||
                    (hasPaymentAuthKeyword && !period.isAfter(historicalInstallmentCutoff))
                )
        val hasPastPayslip = matchingPayslip != null &&
            matchingPayslip.referenceMonth.isBefore(currentMonth) &&
            (payableOn == null || !payableOn.isAfter(today))

        val (stage, verification) = when {
            isCancelled -> InstallmentStage.CANCELLED_OR_BLOCKED to
                if (primaryDetail != null) InstallmentVerification.VERIFIED_ORDER else InstallmentVerification.UNVERIFIED
            collectedOn != null -> InstallmentStage.PAID to InstallmentVerification.VERIFIED_ORDER
            payableOn != null && !payableOn.isAfter(today) && (primaryPayment != null || matchingPayslip != null) ->
                InstallmentStage.PAID to
                    if (primaryDetail != null) InstallmentVerification.VERIFIED_ORDER else InstallmentVerification.VERIFIED_PAYSLIP
            isPaidStatus(combinedText) -> InstallmentStage.PAID to
                if (installmentDetail != null) InstallmentVerification.VERIFIED_INSTALLMENT_DETAIL else InstallmentVerification.UNVERIFIED
            hasPastPayslip -> InstallmentStage.PAID to InstallmentVerification.VERIFIED_PAYSLIP
            hasHistoricalSettledPayment -> InstallmentStage.PAID to InstallmentVerification.SETTLED_HISTORICAL
            hasWaitingFunds -> InstallmentStage.WAITING_FUNDS to
                if (installmentDetail != null) InstallmentVerification.VERIFIED_INSTALLMENT_DETAIL else InstallmentVerification.UNVERIFIED
            primaryPayment != null || hasPaymentAuthKeyword ->
                InstallmentStage.PAYMENT_AUTHORIZED to
                    if (primaryDetail != null) InstallmentVerification.VERIFIED_ORDER else InstallmentVerification.UNVERIFIED
            schoolAuthDate != null || mentionsSchoolAuthorization(combinedText) ->
                InstallmentStage.SCHOOL_AUTHORIZED to
                    if (installmentDetail != null) InstallmentVerification.VERIFIED_INSTALLMENT_DETAIL else InstallmentVerification.UNVERIFIED
            else -> InstallmentStage.ELABORATING to
                if (installmentDetail != null) InstallmentVerification.VERIFIED_INSTALLMENT_DETAIL else InstallmentVerification.UNVERIFIED
        }

        val entrySum = entries.sumOf { it.amountCents }
        val estimatedNet = installmentDetail?.estimatedNetCents
        val totalCents = when {
            primaryDetail?.netCents != null && primaryDetail.netCents > 0L -> primaryDetail.netCents
            estimatedNet != null && estimatedNet > 0L -> estimatedNet
            entrySum > 0L -> entrySum
            linkedPayments.sumOf { it.amountCents } > 0L -> linkedPayments.sumOf { it.amountCents }
            else -> installmentDetail?.grossCents?.takeIf { it > 0L } ?: 0L
        }
        val isPending = stage != InstallmentStage.PAID && stage != InstallmentStage.CANCELLED_OR_BLOCKED
        val schoolAccepted = schoolAuthDate != null || stage in setOf(
            InstallmentStage.SCHOOL_AUTHORIZED,
            InstallmentStage.WAITING_FUNDS,
            InstallmentStage.PAYMENT_AUTHORIZED,
            InstallmentStage.PAID,
        )
        val approved = stage in setOf(
            InstallmentStage.WAITING_FUNDS,
            InstallmentStage.PAYMENT_AUTHORIZED,
            InstallmentStage.PAID,
        )
        val fundsAvailable = when (stage) {
            InstallmentStage.PAYMENT_AUTHORIZED, InstallmentStage.PAID -> true
            InstallmentStage.WAITING_FUNDS -> false
            else -> null
        }
        return InstallmentStatusReport(
            period = period,
            totalAmountCents = totalCents,
            stage = stage,
            rawStatus = rawStatus,
            payableOn = payableOn,
            collectedOn = collectedOn,
            isArrears = isPending && period.isBefore(currentMonth),
            schoolAccepted = schoolAccepted,
            approved = approved,
            fundsAvailable = fundsAvailable,
            entries = entries,
            linkedPayments = linkedPayments,
            linkedContracts = linkedContracts,
            schoolAuthDate = schoolAuthDate,
            verification = verification,
        )
    }

    fun severance(rows: List<SchoolPayrollRow>): List<SeveranceFile> =
        rows.filter { it.section == SchoolPayrollSection.SEVERANCE }.mapNotNull { row ->
            val cells = row.cells.map(String::trim).filter(String::isNotEmpty)
            val dates = cells.mapNotNull(::date)
            if (dates.size < 2) return@mapNotNull null
            val trailing = cells.drop(cells.indexOfLast { date(it) != null } + 1)
            SeveranceFile(
                start = dates[0],
                end = dates[1],
                model = trailing.firstOrNull { SeveranceModel.matches(it) }.orEmpty(),
                details = trailing.filterNot { SeveranceModel.matches(it) || it.all(Char::isDigit) },
                detailId = row.detailRef.firstOrNull().orEmpty(),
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
