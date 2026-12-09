package com.nunziotech.koradest.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "school_profile")
data class SchoolProfileEntity(
    @PrimaryKey val id: Int = SingletonId,
    val schoolName: String,
    val mechanographicCode: String,
    val city: String,
    val province: String,
    val staffCategory: String,
    val role: String,
    val contractType: String,
    val serviceStartEpochDay: Long,
    val contractEndEpochDay: Long?,
    val weeklyHours: Int,
    val campus: String,
    val serviceProtocol: String,
    val notes: String,
)

@Entity(tableName = "absence", indices = [Index("startEpochDay")])
data class AbsenceEntity(
    @PrimaryKey val id: String,
    val category: String,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val certificateProtocol: String,
    val notes: String,
    @ColumnInfo(defaultValue = "0") val hours: Int = 0,
    @ColumnInfo(defaultValue = "0") val documented: Boolean = false,
    @ColumnInfo(defaultValue = "0") val excludedFromService: Boolean = false,
)

@Entity(
    tableName = "budget_entry",
    indices = [Index("epochDay"), Index(value = ["sourcePayslipId"], unique = true)],
)
data class BudgetEntryEntity(
    @PrimaryKey val id: String,
    val epochDay: Long,
    val description: String,
    val amountCents: Long,
    val category: String,
    val recurring: Boolean,
    val notes: String,
    val sourcePayslipId: String?,
)

@Entity(tableName = "salary_config")
data class SalaryConfigEntity(
    @PrimaryKey val id: Int = SingletonId,
    val grossAnnualCents: Long,
    val estimatedNetMonthlyCents: Long,
    val loanInstallmentCents: Long,
    val tanBasisPoints: Int,
    val taegBasisPoints: Int,
    val payDayOfMonth: Int,
)

@Entity(tableName = "noipa_profile")
data class NoipaProfileEntity(
    @PrimaryKey val id: Int = SingletonId,
    val displayName: String,
    val qualification: String,
    val salaryBracket: String,
    val paymentMethod: String,
    val ibanLastFour: String,
)

@Entity(tableName = "payslip", indices = [Index("referenceKey")])
data class PayslipEntity(
    @PrimaryKey val id: String,
    val indexName: String,
    val referenceKey: Int,
    val netCents: Long,
    val grossCents: Long,
    val deductionsCents: Long,
    val issueType: String,
    val administration: String,
    val producedEpochDay: Long?,
    val payableEpochDay: Long?,
    val pdfStored: Boolean,
    @ColumnInfo(defaultValue = "''") val messageSummary: String = "",
    @ColumnInfo(defaultValue = "''") val messageIdsEncoded: String = "",
)

@Entity(
    tableName = "payslip_line",
    foreignKeys = [
        ForeignKey(
            entity = PayslipEntity::class,
            parentColumns = ["id"],
            childColumns = ["payslipId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("payslipId")],
)
data class PayslipLineEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val payslipId: String,
    val kind: String,
    val position: Int,
    val code: String,
    val description: String,
    val amountCents: Long,
)

@Entity(tableName = "tax_certificate", indices = [Index("taxYear")])
data class TaxCertificateEntity(
    @PrimaryKey val id: String,
    val taxYear: Int,
    val certificationYear: Int,
    val employmentIncomeCents: Long,
    val irpefWithheldCents: Long,
    val regionalSurtaxCents: Long,
    val municipalSurtaxCents: Long,
    val municipalAdvanceCents: Long,
    val integrativeTreatmentCents: Long,
    val severanceCents: Long,
)

@Entity(tableName = "upcoming_payment")
data class UpcomingPaymentEntity(
    @PrimaryKey val installment: String,
    val periodKey: Int?,
    val netCents: Long,
    val irpefCents: Long,
    val payableEpochDay: Long?,
    val orderNumber: String,
    val sidiCode: String,
    val status: String,
)

@Entity(tableName = "consent")
data class ConsentEntity(
    @PrimaryKey val type: String,
    val granted: Boolean,
    val changedAtEpochMilli: Long,
    val policyVersion: Int,
)

@Entity(tableName = "audit_log", indices = [Index("timestampEpochMilli")])
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "timestampEpochMilli") val timestampEpochMilli: Long,
    val action: String,
    val subject: String,
)

const val SingletonId = 1
