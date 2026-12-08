package com.nunziotech.koradest.core.database

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.LocalDate
import java.time.YearMonth

object Fixtures {
    fun school() = SchoolProfile(
        schoolName = "Istituto Comprensivo Test",
        mechanographicCode = "RMIC8AB001",
        city = "Roma",
        province = "RM",
        staffCategory = StaffCategory.ATA,
        role = "Collaboratore scolastico",
        contractType = ContractType.FIXED_TERM_UNTIL_30_JUNE,
        serviceStart = LocalDate.of(2026, 9, 14),
        contractEnd = LocalDate.of(2027, 6, 30),
        weeklyHours = 36,
        campus = "Sede centrale",
        serviceProtocol = "0001234",
        notes = "",
    )

    fun absence(id: String, category: AbsenceCategory, start: LocalDate, days: Int) = Absence(
        id = id,
        category = category,
        startDate = start,
        endDate = start.plusDays(days - 1L),
        certificateProtocol = if (category == AbsenceCategory.SICK_LEAVE) "PROT-$id" else "",
        notes = "",
    )

    fun entry(id: String, date: LocalDate, cents: Long, category: BudgetCategory, source: String? = null) = BudgetEntry(
        id = id,
        date = date,
        description = "Voce $id",
        amountCents = cents,
        category = category,
        recurring = false,
        notes = "",
        sourcePayslipId = source,
    )

    fun payslip(id: String, month: YearMonth, net: Long = 150_000L, pdfStored: Boolean = false) = Payslip(
        id = id,
        indexName = "idx-$id",
        referenceMonth = month,
        netCents = net,
        grossCents = net + 40_000L,
        deductionsCents = 40_000L,
        issueType = "Ordinaria",
        administration = "Ministero",
        producedOn = month.atDay(10),
        payableOn = month.atDay(23),
        earnings = listOf(
            PayslipLine("001", "Stipendio tabellare", net + 30_000L),
            PayslipLine("002", "Indennita", 10_000L),
        ),
        deductions = listOf(
            PayslipLine("R01", "IRPEF", 30_000L),
            PayslipLine("R02", "Contributi", 10_000L),
        ),
        pdfStored = pdfStored,
    )

    fun certificate(id: String, year: Int) = TaxCertificate(
        id = id,
        taxYear = year,
        certificationYear = year + 1,
        employmentIncomeCents = 2_100_000L,
        irpefWithheldCents = 300_000L,
        regionalSurtaxCents = 20_000L,
        municipalSurtaxCents = 10_000L,
        municipalAdvanceCents = 5_000L,
        integrativeTreatmentCents = 0L,
        severanceCents = 150_000L,
    )

    fun upcoming(installment: String, day: LocalDate) = UpcomingPayment(
        installment = installment,
        period = YearMonth.from(day),
        netCents = 150_000L,
        irpefCents = 30_000L,
        payableOn = day,
        orderNumber = "ORD-$installment",
        sidiCode = "SIDI",
        status = "Autorizzato",
    )
}
