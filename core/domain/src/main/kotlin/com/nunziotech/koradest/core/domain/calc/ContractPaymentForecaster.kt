package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.ContractInstallmentSummary
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

enum class ContractEstimateSource {
    CONTRACT_INSTALLMENT_GROSS,
    PAYSLIP_MEDIAN_PRORATED,
    CCNL_TABLE_ESTIMATE,
}

enum class ContractEstimateConfidence {
    HIGH,
    MEDIUM,
    LOW,
}

data class ContractPaymentEstimate(
    val key: String,
    val contractId: String,
    val contractLabel: String,
    val period: YearMonth,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val workedDays: Int,
    val monthDays: Int,
    val estimatedGrossCents: Long,
    val estimatedNetCents: Long,
    val expectedPayDate: LocalDate,
    val source: ContractEstimateSource,
    val confidence: ContractEstimateConfidence,
    val hoursRatio: Double,
    val actualHours: Double?,
    val fullHours: Double,
    val isShortSubstitution: Boolean,
)

object ContractPaymentForecaster {
    const val MaxHorizonMonths: Int = 6
    private const val PayslipWindow: Int = 6
    private const val ExtraFactor: Double = 1.5
    private const val MinPayslipsForMedian: Int = 2
    private const val DefaultPayDay: Int = 23

    private val CancelledKeywords = listOf("annull", "revoc", "resciss", "cessat")
    private val DateFormats = listOf(
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ISO_LOCAL_DATE,
    )

    fun estimateKey(contractId: String, period: YearMonth): String =
        "contract-est:$contractId:$period"

    fun forecast(
        contracts: List<SchoolContract>,
        contractDetailsById: Map<String, ContractDetail>,
        installmentReports: List<InstallmentStatusReport>,
        payments: List<SchoolPayment>,
        upcomingPayments: List<UpcomingPayment>,
        payslips: List<Payslip>,
        today: LocalDate,
        schoolProfile: SchoolProfile? = null,
        seniorityStepYears: Int = 0,
        maxHorizonMonths: Int = MaxHorizonMonths,
    ): List<ContractPaymentEstimate> {
        if (contracts.isEmpty()) return emptyList()
        val currentMonth = YearMonth.from(today)
        val horizonEndMonth = currentMonth.plusMonths((maxHorizonMonths - 1).coerceAtLeast(0).toLong())
        val horizonStartDate = currentMonth.atDay(1)
        val horizonEndDate = horizonEndMonth.atEndOfMonth()

        val activeContracts = contracts.mapNotNull { contract ->
            val detail = contract.detailId.takeIf { it.isNotBlank() }?.let(contractDetailsById::get)
            val start = detail?.startDate ?: contract.start
            val end = detail?.endDate ?: contract.end
            if (end.isBefore(horizonStartDate) || start.isAfter(horizonEndDate)) return@mapNotNull null
            if (isCancelledContract(contract, detail)) return@mapNotNull null
            ActiveContractRef(contract = contract, detail = detail, start = start, end = end)
        }
        if (activeContracts.isEmpty()) return emptyList()

        val coveredMonthsSingle = buildSet {
            installmentReports.forEach { report ->
                if (report.stage != InstallmentStage.CANCELLED_OR_BLOCKED) add(report.period)
            }
            payments.forEach { payment ->
                if (!SchoolRecords.isCancelledStatus(payment.status.lowercase())) {
                    add(payment.competence)
                    add(payment.paidIn)
                }
            }
            upcomingPayments.forEach { announced ->
                val statusLower = announced.status.lowercase()
                if (!SchoolRecords.isCancelledStatus(statusLower)) {
                    announced.period?.let(::add)
                    announced.payableOn?.let { add(YearMonth.from(it)) }
                }
            }
            payslips.forEach { add(it.referenceMonth) }
        }

        val regularPayslips = regularRecentPayslips(payslips)
        val medianNetCents = regularPayslips.takeIf { it.size >= MinPayslipsForMedian }?.let { list ->
            val sorted = list.map { it.netCents }.sorted()
            sorted[sorted.size / 2]
        }
        val medianGrossNetRatio = regularPayslips
            .filter { it.grossCents > 0L && it.netCents > 0L }
            .takeIf { it.isNotEmpty() }
            ?.let { list ->
                val ratios = list.map { it.grossCents.toDouble() / it.netCents.toDouble() }.sorted()
                ratios[ratios.size / 2]
            }
            ?: 1.32

        val medianPayDay = regularPayslips
            .mapNotNull { it.payableOn?.dayOfMonth }
            .sorted()
            .takeIf { it.isNotEmpty() }
            ?.let { it[it.size / 2] }
            ?: DefaultPayDay

        val roleGroup = AranPayTableAuditor.detectRoleGroup(schoolProfile)
        val fullHours = fullWeeklyHoursFor(roleGroup, schoolProfile?.staffCategory)
        val effectiveStep = seniorityStepYears.coerceAtLeast(0)
        val baseMonthlyGrossCents = AranPayTableAuditor.expectedMonthlyBaseCents(roleGroup, effectiveStep) +
            AranPayTableAuditor.expectedMonthlyAllowanceCents(roleGroup, effectiveStep).second

        val activeByMonth = mutableMapOf<YearMonth, Int>()
        activeContracts.forEach { ref ->
            val from = maxOf(ref.start, horizonStartDate)
            val to = minOf(ref.end, horizonEndDate)
            var ym = YearMonth.from(from)
            val endYm = YearMonth.from(to)
            while (!ym.isAfter(endYm)) {
                activeByMonth[ym] = (activeByMonth[ym] ?: 0) + 1
                ym = ym.plusMonths(1)
            }
        }

        val results = mutableListOf<ContractPaymentEstimate>()
        activeContracts.forEachIndexed { index, ref ->
            val contractId = ref.contract.detailId.takeIf { it.isNotBlank() }
                ?: "${ref.contract.schoolCode}-${ref.start}-${index}"
            val label = buildContractLabel(ref.contract, ref.detail)
            val isShortSub = isShortSubstitution(ref.contract, ref.detail, schoolProfile)
            val actualHours = parseWeeklyHours(ref.detail?.actualHours)
                ?: parseWeeklyHours(ref.detail?.ordinaryChairHours)
                ?: parseWeeklyHours(ref.contract.weeklyHours)
                ?: schoolProfile?.weeklyHours?.takeIf { it > 0 }?.toDouble()
            val hoursRatio = actualHours?.let { (it / fullHours).coerceIn(0.05, 1.5) } ?: 1.0
            val fixedTerm = isShortSub || isFixedTerm(ref.contract, ref.detail, schoolProfile)
            val from = maxOf(ref.start, horizonStartDate)
            val to = minOf(ref.end, horizonEndDate)
            var period = YearMonth.from(from)
            val endYm = YearMonth.from(to)
            while (!period.isAfter(endYm)) {
                val multipleContracts = (activeByMonth[period] ?: 0) > 1
                val periodCovered = period in coveredMonthsSingle
                if (!periodCovered || multipleContracts) {
                    val pStart = maxOf(ref.start, period.atDay(1))
                    val pEnd = minOf(ref.end, period.atEndOfMonth())
                    val workedDays = (ChronoUnit.DAYS.between(pStart, pEnd).toInt() + 1).coerceAtLeast(1)
                    val monthDays = period.lengthOfMonth()
                    val dayRatio = workedDays.toDouble() / monthDays.toDouble()

                    val installmentGross = findMatchingInstallmentGross(ref.detail?.installments.orEmpty(), period)
                    val (grossCents, netCents, source, confidence) = when {
                        installmentGross != null && installmentGross > 0L -> {
                            val gross = installmentGross
                            val net = estimateMonthlyNetFromGross(
                                monthlyGrossCents = gross,
                                taxYear = period.year,
                                fixedTerm = fixedTerm,
                                workedDays = workedDays,
                                monthDays = monthDays,
                            )
                            EstimateValues(gross, net, ContractEstimateSource.CONTRACT_INSTALLMENT_GROSS, ContractEstimateConfidence.HIGH)
                        }
                        medianNetCents != null && medianNetCents > 0L -> {
                            val net = (medianNetCents * dayRatio * hoursRatio).roundToLong().coerceAtLeast(0L)
                            val gross = (net * medianGrossNetRatio).roundToLong().coerceAtLeast(net)
                            EstimateValues(gross, net, ContractEstimateSource.PAYSLIP_MEDIAN_PRORATED, ContractEstimateConfidence.MEDIUM)
                        }
                        else -> {
                            val gross = (baseMonthlyGrossCents * dayRatio * hoursRatio).roundToLong().coerceAtLeast(0L)
                            val net = estimateMonthlyNetFromGross(
                                monthlyGrossCents = gross,
                                taxYear = period.year,
                                fixedTerm = fixedTerm,
                                workedDays = workedDays,
                                monthDays = monthDays,
                            )
                            EstimateValues(gross, net, ContractEstimateSource.CCNL_TABLE_ESTIMATE, ContractEstimateConfidence.LOW)
                        }
                    }

                    if (netCents > 0L && (!periodCovered || !multipleContracts)) {
                        val payDate = computeExpectedPayDate(
                            period = period,
                            isShortSub = isShortSub,
                            preferredDay = medianPayDay,
                        )
                        results += ContractPaymentEstimate(
                            key = estimateKey(contractId, period),
                            contractId = contractId,
                            contractLabel = label,
                            period = period,
                            periodStart = pStart,
                            periodEnd = pEnd,
                            workedDays = workedDays,
                            monthDays = monthDays,
                            estimatedGrossCents = grossCents,
                            estimatedNetCents = netCents,
                            expectedPayDate = payDate,
                            source = source,
                            confidence = confidence,
                            hoursRatio = hoursRatio,
                            actualHours = actualHours,
                            fullHours = fullHours,
                            isShortSubstitution = isShortSub,
                        )
                    } else if (netCents > 0L && multipleContracts && periodCovered) {
                        val existingCoveredAmount = payments
                            .filter {
                                !SchoolRecords.isCancelledStatus(it.status.lowercase()) &&
                                    (it.competence == period || it.paidIn == period)
                            }
                            .sumOf { it.amountCents } +
                            installmentReports
                                .filter { it.stage != InstallmentStage.CANCELLED_OR_BLOCKED && it.period == period }
                                .sumOf { it.totalAmountCents }
                        val uncoveredThreshold = (netCents * 0.6).roundToLong()
                        if (existingCoveredAmount < uncoveredThreshold) {
                            val payDate = computeExpectedPayDate(
                                period = period,
                                isShortSub = isShortSub,
                                preferredDay = medianPayDay,
                            )
                            results += ContractPaymentEstimate(
                                key = estimateKey(contractId, period),
                                contractId = contractId,
                                contractLabel = label,
                                period = period,
                                periodStart = pStart,
                                periodEnd = pEnd,
                                workedDays = workedDays,
                                monthDays = monthDays,
                                estimatedGrossCents = grossCents,
                                estimatedNetCents = netCents,
                                expectedPayDate = payDate,
                                source = source,
                                confidence = confidence,
                                hoursRatio = hoursRatio,
                                actualHours = actualHours,
                                fullHours = fullHours,
                                isShortSubstitution = isShortSub,
                            )
                        }
                    }
                }
                period = period.plusMonths(1)
            }
        }
        return results.sortedWith(compareBy<ContractPaymentEstimate> { it.period }.thenBy { it.contractLabel })
    }

    private data class ActiveContractRef(
        val contract: SchoolContract,
        val detail: ContractDetail?,
        val start: LocalDate,
        val end: LocalDate,
    )

    private data class EstimateValues(
        val grossCents: Long,
        val netCents: Long,
        val source: ContractEstimateSource,
        val confidence: ContractEstimateConfidence,
    )

    private fun isCancelledContract(contract: SchoolContract, detail: ContractDetail?): Boolean {
        val text = listOfNotNull(
            contract.status,
            detail?.processingStatus,
            detail?.termination,
        ).joinToString(" ").lowercase()
        return CancelledKeywords.any { it in text }
    }

    private fun isShortSubstitution(
        contract: SchoolContract,
        detail: ContractDetail?,
        profile: SchoolProfile?,
    ): Boolean {
        val text = listOfNotNull(contract.kind, detail?.contractType).joinToString(" ").lowercase()
        return when {
            "breve" in text || "saltuari" in text || "n01" in text || "n19" in text -> true
            "31/08" in text || "30/06" in text || "indeterminato" in text || "ruolo" in text -> false
            else -> profile?.contractType == ContractType.SHORT_SUBSTITUTION
        }
    }

    private fun isFixedTerm(
        contract: SchoolContract,
        detail: ContractDetail?,
        profile: SchoolProfile?,
    ): Boolean {
        val text = listOfNotNull(contract.kind, detail?.contractType).joinToString(" ").lowercase()
        return when {
            "indeterminato" in text || "ruolo" in text -> false
            "determinato" in text || "supplenz" in text || "30/06" in text || "31/08" in text -> true
            else -> profile?.contractType != ContractType.PERMANENT
        }
    }

    private fun buildContractLabel(contract: SchoolContract, detail: ContractDetail?): String {
        val type = detail?.contractType?.takeIf { it.isNotBlank() }
            ?: contract.kind.takeIf { it.isNotBlank() }
            ?: "Contratto scuola"
        val school = contract.schoolCode.takeIf { it.isNotBlank() }
        return if (school != null) "$type · $school" else type
    }

    private fun regularRecentPayslips(payslips: List<Payslip>): List<Payslip> {
        val sorted = payslips.filter { it.netCents > 0L }.sortedBy { it.referenceMonth }
        val recentAll = sorted.takeLast(PayslipWindow)
        if (recentAll.size < MinPayslipsForMedian) return emptyList()
        val rawMedian = recentAll.map { it.netCents }.sorted().let { it[it.size / 2] }
        return recentAll.filter { it.netCents <= rawMedian * ExtraFactor }
    }

    private fun fullWeeklyHoursFor(roleGroup: AranRoleGroup, staffCategory: StaffCategory?): Double =
        when {
            staffCategory == StaffCategory.ATA -> 36.0
            roleGroup == AranRoleGroup.ATA_CS ||
                roleGroup == AranRoleGroup.ATA_AA_AT ||
                roleGroup == AranRoleGroup.ATA_DSGA -> 36.0
            roleGroup == AranRoleGroup.DOCENTE_INFANZIA_PRIMARIA -> 24.0
            else -> 18.0
        }

    private fun parseWeeklyHours(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val match = Regex("""\d+([.,]\d+)?""").find(raw) ?: return null
        return match.value.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    private fun parseCents(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw
            .replace("€", "")
            .replace("EUR", "", ignoreCase = true)
            .replace("\u00A0", "")
            .trim()
        val number = Regex("""\d[\d.,]*""").find(cleaned)?.value ?: return null
        val normalized = when {
            ',' in number && '.' in number -> number.replace(".", "").replace(',', '.')
            ',' in number -> number.replace(',', '.')
            else -> number
        }
        val value = normalized.toDoubleOrNull() ?: return null
        return (value * 100.0).roundToLong().takeIf { it > 0L }
    }

    private fun parseDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        for (fmt in DateFormats) {
            val parsed = try {
                LocalDate.parse(trimmed, fmt)
            } catch (_: Exception) {
                null
            }
            if (parsed != null) return parsed
        }
        return null
    }

    private fun findMatchingInstallmentGross(
        installments: List<ContractInstallmentSummary>,
        period: YearMonth,
    ): Long? {
        val monthStart = period.atDay(1)
        val monthEnd = period.atEndOfMonth()
        return installments.firstOrNull { item ->
            val s = parseDate(item.periodStart)
            val e = parseDate(item.periodEnd)
            when {
                s != null && e != null -> !e.isBefore(monthStart) && !s.isAfter(monthEnd)
                s != null -> YearMonth.from(s) == period
                else -> false
            }
        }?.let { parseCents(it.grossLabel) }
    }

    private fun estimateMonthlyNetFromGross(
        monthlyGrossCents: Long,
        taxYear: Int,
        fixedTerm: Boolean,
        workedDays: Int,
        monthDays: Int,
    ): Long {
        val safeDays = workedDays.coerceIn(1, monthDays)
        val fullMonthGross = (monthlyGrossCents.toDouble() * monthDays.toDouble() / safeDays.toDouble())
            .roundToLong()
            .coerceAtLeast(monthlyGrossCents)
        val annualBreakdown = GrossNetCalculator.annual(
            grossCents = fullMonthGross * 12L,
            taxYear = taxYear,
            fixedTerm = fixedTerm,
            workDays = 365,
        )
        val fullMonthNet = annualBreakdown.netCents / 12L
        return (fullMonthNet.toDouble() * safeDays.toDouble() / monthDays.toDouble())
            .roundToLong()
            .coerceAtLeast(0L)
    }

    private fun computeExpectedPayDate(
        period: YearMonth,
        isShortSub: Boolean,
        preferredDay: Int,
    ): LocalDate {
        val targetMonth = if (isShortSub) period.plusMonths(1) else period
        val day = (if (isShortSub) DefaultPayDay else preferredDay).coerceIn(1, targetMonth.lengthOfMonth())
        var date = targetMonth.atDay(day)
        while (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) {
            date = date.minusDays(1)
        }
        return date
    }
}
