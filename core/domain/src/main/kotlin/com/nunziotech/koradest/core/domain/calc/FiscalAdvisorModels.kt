package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.model.TaxCertificate
import java.time.LocalDate
import java.time.Period
import kotlin.math.abs

enum class AdvisorSeverity { POSITIVE, INFO, WARNING, CRITICAL }

enum class AdvisorVerdict { CREDIT_LIKELY, BALANCED, DEBT_RISK, NEEDS_DATA }

data class AdvisorDependent(
    val birthDate: LocalDate?,
    val isSpouse: Boolean,
    val isChild: Boolean,
    val taxDependent: Boolean,
    val hasLaw104: Boolean,
)

data class FiscalPersonContext(
    val birthDate: LocalDate? = null,
    val personalLaw104: Boolean = false,
    val dependents: List<AdvisorDependent> = emptyList(),
    val schoolProfile: SchoolProfile? = null,
    val currentService: CurrentService? = null,
    val serviceIntervals: List<ClosedRange<LocalDate>> = emptyList(),
) {
    fun ageAt(date: LocalDate): Int? = birthDate?.let { Period.between(it, date).years.coerceAtLeast(0) }
}

data class AdvisorFinding(
    val id: String,
    val title: String,
    val summary: String,
    val actionHint: String,
    val legalReference: String,
    val amountCents: Long? = null,
    val severity: AdvisorSeverity = AdvisorSeverity.INFO,
)

data class DeductionLine(
    val id: String,
    val label: String,
    val spentCents: Long,
    val eligibleCents: Long,
    val estimatedRecoveryCents: Long,
    val note: String,
    val legalReference: String,
)

data class YearlyTaxSnapshot(
    val taxYear: Int,
    val cuCount: Int,
    val noipaIncomeCents: Long,
    val extraIncomeCents: Long,
    val totalIncomeCents: Long,
    val totalIrpefWithheldCents: Long,
    val estimatedIrpefDueCents: Long,
    val effectiveTaxRatePercent: Double,
    val total730RecoveryCents: Long,
    val estimated730OutcomeCents: Long,
    val filed730: Filed730Record?,
    val fondoEsperoCents: Long,
    val severanceCents: Long,
    val payslipNetTotalCents: Long,
    val payslipCount: Int,
    val multiCuRisk: Boolean,
    val payslipVsCuMismatch: Boolean,
)

data class AdvisorGuide(
    val id: String,
    val title: String,
    val subtitle: String,
    val legalReference: String,
    val bullets: List<String>,
)

data class FiscalAdvisoryReport(
    val selectedYear: Int,
    val availableYears: List<Int>,
    val verdict: AdvisorVerdict,
    val estimated730OutcomeCents: Long,
    val potentialExtraRightsCents: Long,
    val totalDeductionsRecoveryCents: Long,
    val medicalSpentCents: Long,
    val medicalFranchiseRemainingCents: Long,
    val hasLaw104Exemption: Boolean,
    val creditsOwedToUser: List<AdvisorFinding>,
    val debtsAndRisks: List<AdvisorFinding>,
    val reliefsAndBenefits: List<AdvisorFinding>,
    val deductionLines: List<DeductionLine>,
    val yearlyHistory: List<YearlyTaxSnapshot>,
    val esperoSimulation: EsperoSimulationResult,
    val guides: List<AdvisorGuide>,
)

internal data class YearDeductionComputation(
    val lines: List<DeductionLine>,
    val medicalSpentCents: Long,
    val medicalFranchiseRemainingCents: Long,
    val hasLaw104Exemption: Boolean,
    val untraceableCashCents: Long,
    val totalRecoveryCents: Long,
    val cappedRecoveryCents: Long,
    val incapienzaLostCents: Long,
    val esperoAnnualCents: Long,
    val rentAnnualCents: Long,
    val rentDeductionCents: Long,
    val dependentDeductionCents: Long,
    val nidoSpentCents: Long,
)
