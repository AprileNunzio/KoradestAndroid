package com.nunziotech.koradest.core.database

import com.nunziotech.koradest.core.database.dao.PayslipWithLines
import com.nunziotech.koradest.core.database.entity.AbsenceEntity
import com.nunziotech.koradest.core.database.entity.AuditLogEntity
import com.nunziotech.koradest.core.database.entity.BudgetEntryEntity
import com.nunziotech.koradest.core.database.entity.ConsentEntity
import com.nunziotech.koradest.core.database.entity.NoipaProfileEntity
import com.nunziotech.koradest.core.database.entity.PayslipEntity
import com.nunziotech.koradest.core.database.entity.PayslipLineEntity
import com.nunziotech.koradest.core.database.entity.SalaryConfigEntity
import com.nunziotech.koradest.core.database.entity.SchoolProfileEntity
import com.nunziotech.koradest.core.database.entity.TaxCertificateEntity
import com.nunziotech.koradest.core.database.entity.UpcomingPaymentEntity
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.AuditLogEntry
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.core.model.SalaryConfig
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

private const val EarningKind = "EARNING"
private const val DeductionKind = "DEDUCTION"
private const val MessageIdSeparator = "|"

fun YearMonth.toKey(): Int = year * 100 + monthValue

fun Int.toYearMonth(): YearMonth = YearMonth.of(this / 100, this % 100)

fun SchoolProfile.toEntity() = SchoolProfileEntity(
    schoolName = schoolName,
    mechanographicCode = mechanographicCode,
    city = city,
    province = province,
    staffCategory = staffCategory.name,
    role = role,
    contractType = contractType.name,
    serviceStartEpochDay = serviceStart.toEpochDay(),
    contractEndEpochDay = contractEnd?.toEpochDay(),
    weeklyHours = weeklyHours,
    campus = campus,
    serviceProtocol = serviceProtocol,
    notes = notes,
)

fun SchoolProfileEntity.toModel() = SchoolProfile(
    schoolName = schoolName,
    mechanographicCode = mechanographicCode,
    city = city,
    province = province,
    staffCategory = StaffCategory.valueOf(staffCategory),
    role = role,
    contractType = ContractType.valueOf(contractType),
    serviceStart = LocalDate.ofEpochDay(serviceStartEpochDay),
    contractEnd = contractEndEpochDay?.let(LocalDate::ofEpochDay),
    weeklyHours = weeklyHours,
    campus = campus,
    serviceProtocol = serviceProtocol,
    notes = notes,
)

fun Absence.toEntity() = AbsenceEntity(
    id = id,
    category = category.name,
    startEpochDay = startDate.toEpochDay(),
    endEpochDay = endDate.toEpochDay(),
    certificateProtocol = certificateProtocol,
    notes = notes,
    hours = hours,
    documented = documented,
    excludedFromService = excludedFromService,
)

fun AbsenceEntity.toModel() = Absence(
    id = id,
    category = AbsenceCategory.valueOf(category),
    startDate = LocalDate.ofEpochDay(startEpochDay),
    endDate = LocalDate.ofEpochDay(endEpochDay),
    certificateProtocol = certificateProtocol,
    notes = notes,
    hours = hours,
    documented = documented,
    excludedFromService = excludedFromService,
)

fun BudgetEntry.toEntity() = BudgetEntryEntity(
    id = id,
    epochDay = date.toEpochDay(),
    description = description,
    amountCents = amountCents,
    category = category.name,
    recurring = recurring,
    notes = notes,
    sourcePayslipId = sourcePayslipId,
)

fun BudgetEntryEntity.toModel() = BudgetEntry(
    id = id,
    date = LocalDate.ofEpochDay(epochDay),
    description = description,
    amountCents = amountCents,
    category = BudgetCategory.valueOf(category),
    recurring = recurring,
    notes = notes,
    sourcePayslipId = sourcePayslipId,
)

fun SalaryConfig.toEntity() = SalaryConfigEntity(
    grossAnnualCents = grossAnnualCents,
    estimatedNetMonthlyCents = estimatedNetMonthlyCents,
    loanInstallmentCents = loanInstallmentCents,
    tanBasisPoints = tanBasisPoints,
    taegBasisPoints = taegBasisPoints,
    payDayOfMonth = payDayOfMonth,
)

fun SalaryConfigEntity.toModel() = SalaryConfig(
    grossAnnualCents = grossAnnualCents,
    estimatedNetMonthlyCents = estimatedNetMonthlyCents,
    loanInstallmentCents = loanInstallmentCents,
    tanBasisPoints = tanBasisPoints,
    taegBasisPoints = taegBasisPoints,
    payDayOfMonth = payDayOfMonth,
)

fun NoipaProfile.toEntity() = NoipaProfileEntity(
    displayName = displayName,
    qualification = qualification,
    salaryBracket = salaryBracket,
    paymentMethod = paymentMethod,
    ibanLastFour = ibanLastFour,
)

fun NoipaProfileEntity.toModel() = NoipaProfile(
    displayName = displayName,
    qualification = qualification,
    salaryBracket = salaryBracket,
    paymentMethod = paymentMethod,
    ibanLastFour = ibanLastFour,
)

fun Payslip.toEntity() = PayslipWithLines(
    payslip = PayslipEntity(
        id = id,
        indexName = indexName,
        referenceKey = referenceMonth.toKey(),
        netCents = netCents,
        grossCents = grossCents,
        deductionsCents = deductionsCents,
        issueType = issueType,
        administration = administration,
        producedEpochDay = producedOn?.toEpochDay(),
        payableEpochDay = payableOn?.toEpochDay(),
        pdfStored = pdfStored,
        messageSummary = messageSummary,
        messageIdsEncoded = encodeMessageIds(messageIds),
    ),
    lines = earnings.mapIndexed { index, line -> line.toEntity(id, EarningKind, index) } +
        deductions.mapIndexed { index, line -> line.toEntity(id, DeductionKind, index) },
)

private fun PayslipLine.toEntity(payslipId: String, kind: String, position: Int) = PayslipLineEntity(
    payslipId = payslipId,
    kind = kind,
    position = position,
    code = code,
    description = description,
    amountCents = amountCents,
)

private fun PayslipLineEntity.toModel() = PayslipLine(code = code, description = description, amountCents = amountCents)

fun PayslipWithLines.toModel() = Payslip(
    id = payslip.id,
    indexName = payslip.indexName,
    referenceMonth = payslip.referenceKey.toYearMonth(),
    netCents = payslip.netCents,
    grossCents = payslip.grossCents,
    deductionsCents = payslip.deductionsCents,
    issueType = payslip.issueType,
    administration = payslip.administration,
    producedOn = payslip.producedEpochDay?.let(LocalDate::ofEpochDay),
    payableOn = payslip.payableEpochDay?.let(LocalDate::ofEpochDay),
    earnings = lines.filter { it.kind == EarningKind }.sortedBy { it.position }.map { it.toModel() },
    deductions = lines.filter { it.kind == DeductionKind }.sortedBy { it.position }.map { it.toModel() },
    pdfStored = payslip.pdfStored,
    messageSummary = payslip.messageSummary,
    messageIds = decodeMessageIds(payslip.messageIdsEncoded),
)

private fun encodeMessageIds(ids: List<String>): String =
    ids.map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(MessageIdSeparator) { it.replace("%", "%25").replace(MessageIdSeparator, "%7C") }

private fun decodeMessageIds(encoded: String): List<String> =
    if (encoded.isBlank()) {
        emptyList()
    } else {
        encoded.split(MessageIdSeparator)
            .filter { it.isNotBlank() }
            .map { it.replace("%7C", MessageIdSeparator).replace("%25", "%") }
    }

fun TaxCertificate.toEntity() = TaxCertificateEntity(
    id = id,
    taxYear = taxYear,
    certificationYear = certificationYear,
    employmentIncomeCents = employmentIncomeCents,
    irpefWithheldCents = irpefWithheldCents,
    regionalSurtaxCents = regionalSurtaxCents,
    municipalSurtaxCents = municipalSurtaxCents,
    municipalAdvanceCents = municipalAdvanceCents,
    integrativeTreatmentCents = integrativeTreatmentCents,
    severanceCents = severanceCents,
)

fun TaxCertificateEntity.toModel() = TaxCertificate(
    id = id,
    taxYear = taxYear,
    certificationYear = certificationYear,
    employmentIncomeCents = employmentIncomeCents,
    irpefWithheldCents = irpefWithheldCents,
    regionalSurtaxCents = regionalSurtaxCents,
    municipalSurtaxCents = municipalSurtaxCents,
    municipalAdvanceCents = municipalAdvanceCents,
    integrativeTreatmentCents = integrativeTreatmentCents,
    severanceCents = severanceCents,
)

fun UpcomingPayment.toEntity() = UpcomingPaymentEntity(
    installment = installment,
    periodKey = period?.toKey(),
    netCents = netCents,
    irpefCents = irpefCents,
    payableEpochDay = payableOn?.toEpochDay(),
    orderNumber = orderNumber,
    sidiCode = sidiCode,
    status = status,
)

fun UpcomingPaymentEntity.toModel() = UpcomingPayment(
    installment = installment,
    period = periodKey?.toYearMonth(),
    netCents = netCents,
    irpefCents = irpefCents,
    payableOn = payableEpochDay?.let(LocalDate::ofEpochDay),
    orderNumber = orderNumber,
    sidiCode = sidiCode,
    status = status,
)

fun ConsentRecord.toEntity() = ConsentEntity(
    type = type.name,
    granted = granted,
    changedAtEpochMilli = changedAt.toEpochMilli(),
    policyVersion = policyVersion,
)

fun ConsentEntity.toModel() = ConsentRecord(
    type = ConsentType.valueOf(type),
    granted = granted,
    changedAt = Instant.ofEpochMilli(changedAtEpochMilli),
    policyVersion = policyVersion,
)

fun AuditLogEntity.toModel() = AuditLogEntry(
    id = id,
    timestamp = Instant.ofEpochMilli(timestampEpochMilli),
    action = AuditAction.valueOf(action),
    subject = subject,
)

fun auditLogEntity(timestamp: Instant, action: AuditAction, subject: String) = AuditLogEntity(
    timestampEpochMilli = timestamp.toEpochMilli(),
    action = action.name,
    subject = subject,
)
