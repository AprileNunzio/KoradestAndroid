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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractPaymentForecasterTest {

    private val today = LocalDate.of(2026, 12, 22)

    private fun teacherProfile(
        contractType: ContractType = ContractType.FIXED_TERM_UNTIL_30_JUNE,
        weeklyHours: Int = 18,
    ) = SchoolProfile(
        schoolName = "IC Test",
        mechanographicCode = "RMIC800001",
        city = "Roma",
        province = "RM",
        staffCategory = StaffCategory.TEACHER,
        role = "Docente scuola secondaria I grado",
        contractType = contractType,
        serviceStart = LocalDate.of(2026, 9, 1),
        contractEnd = LocalDate.of(2027, 6, 30),
        weeklyHours = weeklyHours,
        campus = "",
        serviceProtocol = "",
        notes = "",
    )

    private fun contract(
        id: String = "c1",
        kind: String = "Supplenza fino al 30/06",
        start: LocalDate = LocalDate.of(2026, 9, 1),
        end: LocalDate = LocalDate.of(2027, 6, 30),
        schoolCode: String = "RMIC800001",
        hours: String = "18",
        status: String = "Attivo",
    ) = SchoolContract(
        kind = kind,
        start = start,
        end = end,
        schoolCode = schoolCode,
        weeklyHours = hours,
        status = status,
        detailId = id,
    )

    private fun payslip(month: YearMonth, gross: Long, net: Long, payableOn: LocalDate? = null) = Payslip(
        id = month.toString(),
        indexName = "",
        referenceMonth = month,
        netCents = net,
        grossCents = gross,
        deductionsCents = gross - net,
        issueType = "Ordinaria",
        administration = "",
        producedOn = null,
        payableOn = payableOn,
        earnings = emptyList(),
        deductions = emptyList(),
        pdfStored = false,
    )

    @Test
    fun usesContractInstallmentGrossWithHighConfidenceWhenAvailable() {
        val c = contract(id = "c-gross", start = LocalDate.of(2027, 1, 1), end = LocalDate.of(2027, 1, 31))
        val detail = ContractDetail(
            contractId = "c-gross",
            contractType = "Supplenza fino al 30/06",
            startDate = LocalDate.of(2027, 1, 1),
            endDate = LocalDate.of(2027, 1, 31),
            installments = listOf(
                ContractInstallmentSummary(
                    installment = "01/2027",
                    periodStart = "01/01/2027",
                    periodEnd = "31/01/2027",
                    grossLabel = "2.250,00 €",
                ),
            ),
        )

        val estimates = ContractPaymentForecaster.forecast(
            contracts = listOf(c),
            contractDetailsById = mapOf("c-gross" to detail),
            installmentReports = emptyList(),
            payments = emptyList(),
            upcomingPayments = emptyList(),
            payslips = emptyList(),
            today = today,
            schoolProfile = teacherProfile(),
        )

        assertEquals(1, estimates.size)
        val est = estimates.single()
        assertEquals(YearMonth.of(2027, 1), est.period)
        assertEquals(225_000L, est.estimatedGrossCents)
        assertTrue(est.estimatedNetCents in 100_000L..225_000L)
        assertEquals(ContractEstimateSource.CONTRACT_INSTALLMENT_GROSS, est.source)
        assertEquals(ContractEstimateConfidence.HIGH, est.confidence)
    }

    @Test
    fun usesPayslipMedianProratedWithMediumConfidenceWhenNoContractGross() {
        val c = contract(id = "c-med", start = LocalDate.of(2027, 1, 1), end = LocalDate.of(2027, 1, 31), hours = "12")
        val slips = listOf(
            payslip(YearMonth.of(2026, 9), 210_000L, 160_000L, LocalDate.of(2026, 9, 23)),
            payslip(YearMonth.of(2026, 10), 210_000L, 162_000L, LocalDate.of(2026, 10, 23)),
            payslip(YearMonth.of(2026, 11), 210_000L, 161_000L, LocalDate.of(2026, 11, 23)),
        )

        val estimates = ContractPaymentForecaster.forecast(
            contracts = listOf(c),
            contractDetailsById = emptyMap(),
            installmentReports = emptyList(),
            payments = emptyList(),
            upcomingPayments = emptyList(),
            payslips = slips,
            today = today,
            schoolProfile = teacherProfile(weeklyHours = 18),
        )

        assertEquals(1, estimates.size)
        val est = estimates.single()
        assertEquals(ContractEstimateSource.PAYSLIP_MEDIAN_PRORATED, est.source)
        assertEquals(ContractEstimateConfidence.MEDIUM, est.confidence)
        assertEquals(12.0 / 18.0, est.hoursRatio, 0.001)
        assertTrue(est.estimatedNetCents in 105_000L..110_000L)
    }

    @Test
    fun fallsBackToAranCcnlTableWhenNoInstallmentsOrPayslips() {
        val c = contract(id = "c-new", start = LocalDate.of(2027, 1, 1), end = LocalDate.of(2027, 1, 31))

        val estimates = ContractPaymentForecaster.forecast(
            contracts = listOf(c),
            contractDetailsById = emptyMap(),
            installmentReports = emptyList(),
            payments = emptyList(),
            upcomingPayments = emptyList(),
            payslips = emptyList(),
            today = today,
            schoolProfile = teacherProfile(),
        )

        assertEquals(1, estimates.size)
        val est = estimates.single()
        assertEquals(ContractEstimateSource.CCNL_TABLE_ESTIMATE, est.source)
        assertEquals(ContractEstimateConfidence.LOW, est.confidence)
        assertTrue(est.estimatedGrossCents > 0L)
        assertTrue(est.estimatedNetCents > 0L)
        assertTrue(est.estimatedNetCents < est.estimatedGrossCents)
    }

    @Test
    fun proratesWorkedDaysInPartialMonth() {
        val c = contract(id = "c-partial", start = LocalDate.of(2027, 1, 10), end = LocalDate.of(2027, 1, 25))
        val estimates = ContractPaymentForecaster.forecast(
            contracts = listOf(c),
            contractDetailsById = emptyMap(),
            installmentReports = emptyList(),
            payments = emptyList(),
            upcomingPayments = emptyList(),
            payslips = emptyList(),
            today = today,
            schoolProfile = teacherProfile(),
        )

        assertEquals(1, estimates.size)
        val est = estimates.single()
        assertEquals(16, est.workedDays)
        assertEquals(31, est.monthDays)
        assertEquals(LocalDate.of(2027, 1, 10), est.periodStart)
        assertEquals(LocalDate.of(2027, 1, 25), est.periodEnd)
    }

    @Test
    fun deduplicatesMonthsAlreadyCoveredByPaymentsUpcomingOrPayslips() {
        val c = contract(id = "c-dedup", start = LocalDate.of(2026, 12, 1), end = LocalDate.of(2027, 3, 31))
        val estimates = ContractPaymentForecaster.forecast(
            contracts = listOf(c),
            contractDetailsById = emptyMap(),
            installmentReports = emptyList(),
            payments = listOf(
                SchoolPayment(
                    paidIn = YearMonth.of(2026, 12),
                    competence = YearMonth.of(2026, 12),
                    description = "Stipendio",
                    status = "In attesa",
                    amountCents = 150_000L,
                ),
            ),
            upcomingPayments = listOf(
                UpcomingPayment(
                    installment = "01/2027",
                    period = YearMonth.of(2027, 1),
                    netCents = 150_000L,
                    irpefCents = 30_000L,
                    payableOn = LocalDate.of(2027, 1, 22),
                    orderNumber = "123",
                    sidiCode = "",
                    status = "Autorizzato",
                ),
            ),
            payslips = listOf(payslip(YearMonth.of(2027, 2), 200_000L, 150_000L)),
            today = today,
            schoolProfile = teacherProfile(),
        )

        assertEquals(listOf(YearMonth.of(2027, 3)), estimates.map { it.period })
    }

    @Test
    fun limitsHorizonToSixMonthsForPermanentContracts() {
        val c = contract(
            id = "c-perm",
            kind = "Tempo indeterminato",
            start = LocalDate.of(2020, 9, 1),
            end = LocalDate.of(2050, 8, 31),
        )
        val estimates = ContractPaymentForecaster.forecast(
            contracts = listOf(c),
            contractDetailsById = emptyMap(),
            installmentReports = emptyList(),
            payments = emptyList(),
            upcomingPayments = emptyList(),
            payslips = emptyList(),
            today = today,
            schoolProfile = teacherProfile(contractType = ContractType.PERMANENT),
        )

        assertEquals(ContractPaymentForecaster.MaxHorizonMonths, estimates.size)
        assertEquals(YearMonth.of(2026, 12), estimates.first().period)
        assertEquals(YearMonth.of(2027, 5), estimates.last().period)
    }

    @Test
    fun ignoresCancelledContracts() {
        val c = contract(id = "c-canc", status = "Annullato")
        val estimates = ContractPaymentForecaster.forecast(
            contracts = listOf(c),
            contractDetailsById = emptyMap(),
            installmentReports = emptyList(),
            payments = emptyList(),
            upcomingPayments = emptyList(),
            payslips = emptyList(),
            today = today,
            schoolProfile = teacherProfile(),
        )

        assertTrue(estimates.isEmpty())
    }

    @Test
    fun schedulesShortSubstitutionNextMonthAndAvoidsWeekends() {
        val c = contract(
            id = "c-short",
            kind = "Supplenza breve e saltuaria",
            start = LocalDate.of(2026, 12, 1),
            end = LocalDate.of(2026, 12, 20),
        )
        val estimates = ContractPaymentForecaster.forecast(
            contracts = listOf(c),
            contractDetailsById = emptyMap(),
            installmentReports = emptyList(),
            payments = emptyList(),
            upcomingPayments = emptyList(),
            payslips = emptyList(),
            today = today,
            schoolProfile = teacherProfile(contractType = ContractType.SHORT_SUBSTITUTION),
        )

        val est = estimates.single()
        assertTrue(est.isShortSubstitution)
        assertEquals(YearMonth.of(2027, 1), YearMonth.from(est.expectedPayDate))
        assertNotEquals(DayOfWeek.SATURDAY, est.expectedPayDate.dayOfWeek)
        assertNotEquals(DayOfWeek.SUNDAY, est.expectedPayDate.dayOfWeek)
    }
}
