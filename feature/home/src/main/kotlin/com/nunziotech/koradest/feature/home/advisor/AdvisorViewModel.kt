package com.nunziotech.koradest.feature.home.advisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.Computation
import com.nunziotech.koradest.core.domain.calc.AdvisorDependent
import com.nunziotech.koradest.core.domain.calc.AranPayAuditResult
import com.nunziotech.koradest.core.domain.calc.AranPayTableAuditor
import com.nunziotech.koradest.core.domain.calc.AranRoleGroup
import com.nunziotech.koradest.core.domain.calc.CoverageLevel
import com.nunziotech.koradest.core.domain.calc.FiscalAdvisorEngine
import com.nunziotech.koradest.core.domain.calc.FiscalAdvisoryReport
import com.nunziotech.koradest.core.domain.calc.FiscalDeadline
import com.nunziotech.koradest.core.domain.calc.FiscalDeadlinesAndIsee
import com.nunziotech.koradest.core.domain.calc.FiscalPersonContext
import com.nunziotech.koradest.core.domain.calc.IncomeBoostEngine
import com.nunziotech.koradest.core.domain.calc.IncomeBoostReport
import com.nunziotech.koradest.core.domain.calc.IseeChecklistSummary
import com.nunziotech.koradest.core.domain.calc.PensionServiceInput
import com.nunziotech.koradest.core.domain.calc.PensionSimulationReport
import com.nunziotech.koradest.core.domain.calc.PensionSimulatorEngine
import com.nunziotech.koradest.core.domain.calc.RoleCoverage
import com.nunziotech.koradest.core.domain.calc.SurtaxRate
import com.nunziotech.koradest.core.domain.calc.Tax730Calculator
import com.nunziotech.koradest.core.domain.calc.TfrContractEngine
import com.nunziotech.koradest.core.domain.calc.TfrDashboardReport
import com.nunziotech.koradest.core.domain.calc.TfrServiceContractInput
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.ContributionPeriod
import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.ExtraCuRecord
import com.nunziotech.koradest.core.model.ExtraCuSource
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.IseeProfile
import com.nunziotech.koradest.core.model.PensionGender
import com.nunziotech.koradest.core.model.RentContractType
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SavingsGoalCategory
import com.nunziotech.koradest.core.model.SideJobKind
import com.nunziotech.koradest.core.model.TfrContractTrack
import com.nunziotech.koradest.core.model.TfrLiquidationStatus
import com.nunziotech.koradest.module.profile.ProfileApi
import com.nunziotech.koradest.module.profile.Relationship
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.Seniority
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdvisorUiState(
    val loading: Boolean = true,
    val report: FiscalAdvisoryReport? = null,
    val plan: FamilyPlan = FamilyPlan(),
    val entries: List<BudgetEntry> = emptyList(),
    val aranAudit: AranPayAuditResult? = null,
    val surtaxRate: Double? = null,
    val autoDetectedStepYears: Int? = null,
    val deadlines: List<FiscalDeadline> = emptyList(),
    val iseeChecklist: IseeChecklistSummary? = null,
    val tfrReport: TfrDashboardReport? = null,
    val pensionReport: PensionSimulationReport? = null,
    val incomeBoostReport: IncomeBoostReport? = null,
)

private data class AdvisorSourcesA(
    val payslips: List<com.nunziotech.koradest.core.model.Payslip>,
    val certificates: List<com.nunziotech.koradest.core.model.TaxCertificate>,
    val annualSalaries: List<com.nunziotech.koradest.core.model.AnnualSalary>,
    val budgetEntries: List<BudgetEntry>,
    val plan: FamilyPlan,
)

private data class AdvisorSourcesB(
    val absences: List<com.nunziotech.koradest.core.model.Absence>,
    val person: FiscalPersonContext,
    val selectedYear: Int?,
)

private data class AranSelection(
    val roleGroup: AranRoleGroup? = null,
    val stepYears: Int? = null,
)

@HiltViewModel
class AdvisorViewModel @Inject constructor(
    noipaRepository: NoipaRepository,
    private val budgetRepository: BudgetRepository,
    private val familyPlanRepository: FamilyPlanRepository,
    absenceRepository: AbsenceRepository,
    schoolRepository: SchoolRepository,
    currentServiceSource: CurrentServiceSource,
    profileApi: ProfileApi,
    scoringApi: ScoringApi,
    @Computation computation: CoroutineDispatcher,
) : ViewModel() {

    private val selectedYear = MutableStateFlow<Int?>(null)
    private val aranSelection = MutableStateFlow(AranSelection())

    private val sourcesA = combine(
        noipaRepository.observeSnapshot(),
        noipaRepository.observeArchive(),
        budgetRepository.observeEntries(),
        familyPlanRepository.observe(),
    ) { snapshot, archive, entries, plan ->
        AdvisorSourcesA(
            payslips = snapshot.payslips,
            certificates = snapshot.certificates,
            annualSalaries = archive.salaries,
            budgetEntries = entries,
            plan = plan,
        )
    }

    private val sourcesB = combine(
        absenceRepository.observeAll(),
        schoolRepository.observe(),
        combine(currentServiceSource.observe(), currentServiceSource.observeServiceIntervals()) { current, intervals -> current to intervals },
        profileApi.observe(),
        selectedYear,
    ) { absences, school, serviceAndIntervals, profile, year ->
        val (service, intervals) = serviceAndIntervals
        val person = FiscalPersonContext(
            birthDate = profile.identity.birthDate,
            personalLaw104 = profile.familyCare.personalLaw104,
            dependents = profile.dependents.map { dep ->
                AdvisorDependent(
                    birthDate = dep.birthDate,
                    isSpouse = dep.relationship == Relationship.SPOUSE,
                    isChild = dep.relationship == Relationship.CHILD,
                    taxDependent = dep.taxDependent,
                    hasLaw104 = dep.hasLaw104,
                )
            },
            schoolProfile = school,
            currentService = service,
            serviceIntervals = intervals,
        )
        AdvisorSourcesB(absences = absences, person = person, selectedYear = year)
    }

    val state: StateFlow<AdvisorUiState> = combine(
        sourcesA,
        sourcesB,
        scoringApi.observe(),
        aranSelection,
    ) { a, b, career, aranSel ->
        val today = LocalDate.now()
        val report = FiscalAdvisorEngine.analyze(
            payslips = a.payslips,
            certificates = a.certificates,
            annualSalaries = a.annualSalaries,
            budgetEntries = a.budgetEntries,
            plan = a.plan,
            absences = b.absences,
            person = b.person,
            today = today,
            requestedYear = b.selectedYear,
        )
        val unpaid = b.absences.filter { it.excludedFromService }.map { it.startDate..it.endDate }
        val autoStepYears = Seniority.status(career, today, unpaid)?.current?.fromYears
        val effectiveStepYears = aranSel.stepYears ?: autoStepYears ?: 0
        val roleGroup = aranSel.roleGroup ?: AranPayTableAuditor.detectRoleGroup(b.person.schoolProfile)
        val payAuditSupported = RoleCoverage.coverage(b.person.schoolProfile).payAudit != CoverageLevel.NONE
        val weeklyHoursRatio = career.services
            .filter { !it.start.isAfter(today) && !it.end.isBefore(today) }
            .maxByOrNull { it.start }
            ?.let { it.weeklyHours.toDouble() / it.fullHours }
            ?: 1.0
        val aranAudit = if (payAuditSupported) {
            AranPayTableAuditor.audit(
                payslips = a.payslips,
                roleGroup = roleGroup,
                stepYears = effectiveStepYears,
                weeklyHoursRatio = weeklyHoursRatio,
            )
        } else {
            null
        }
        val hasMultiCu = report.yearlyHistory.any { it.multiCuRisk }
        val deadlines = FiscalDeadlinesAndIsee.upcomingDeadlines(
            today = today,
            person = b.person,
            plan = a.plan,
            hasMultiCu = hasMultiCu,
        )
        val iseeChecklist = FiscalDeadlinesAndIsee.buildIseeChecklist(
            plan = a.plan,
            person = b.person,
            certificates = a.certificates,
        )
        val surtax = SurtaxRate.effective(a.certificates)
        val selectedYearSnap = report.yearlyHistory.firstOrNull { it.taxYear == report.selectedYear }
        val baseAnnualGross = selectedYearSnap?.totalIncomeCents?.takeIf { it > 0L }
            ?: report.esperoSimulation.annualGrossCents.takeIf { it > 0L }
            ?: 2_400_000L
        val latestMonthlyNet = a.payslips
            .filter { it.netCents > 0L }
            .maxByOrNull { it.referenceMonth }
            ?.netCents
            ?: 0L
        val schoolContract = b.person.schoolProfile?.contractType
        val isFixedTerm = schoolContract != null && schoolContract != ContractType.PERMANENT

        val tfrContracts = buildList {
            if (career.services.isNotEmpty()) {
                career.services.forEach { svc ->
                    val type = svc.contract ?: b.person.schoolProfile?.contractType ?: ContractType.SHORT_SUBSTITUTION
                    val ratio = if (svc.fullHours > 0) svc.weeklyHours.toDouble() / svc.fullHours else 1.0
                    val label = svc.schoolName.ifBlank {
                        when (type) {
                            ContractType.PERMANENT -> "Contratto a Tempo Indeterminato"
                            ContractType.FIXED_TERM_UNTIL_31_AUGUST -> "Supplenza annuale (31 agosto)"
                            ContractType.FIXED_TERM_UNTIL_30_JUNE -> "Supplenza fino al 30 giugno"
                            ContractType.SHORT_SUBSTITUTION -> "Supplenza breve"
                        }
                    }
                    add(
                        TfrServiceContractInput(
                            contractKey = "svc_${svc.id}_${svc.start}",
                            label = label,
                            contractType = type,
                            startDate = svc.start,
                            endDate = if (type == ContractType.PERMANENT) null else svc.end,
                            weeklyHoursRatio = ratio,
                            annualGrossCents = baseAnnualGross,
                        ),
                    )
                }
            } else {
                b.person.schoolProfile?.let { prof ->
                    add(
                        TfrServiceContractInput(
                            contractKey = "prof_${prof.serviceStart}",
                            label = prof.schoolName.ifBlank { "Servizio attuale" },
                            contractType = prof.contractType,
                            startDate = prof.serviceStart,
                            endDate = prof.contractEnd,
                            weeklyHoursRatio = weeklyHoursRatio,
                            annualGrossCents = baseAnnualGross,
                        ),
                    )
                }
            }
        }

        val tfrReport = TfrContractEngine.analyze(
            contracts = tfrContracts,
            tracks = a.plan.fiscalDossier.tfrTracks,
            enrolledInEspero = report.esperoSimulation.enrolled,
            hiredBefore2001 = a.plan.fiscalDossier.espero.hiredBefore2001,
            yearsToRetirement = a.plan.fiscalDossier.espero.yearsToRetirement,
            marginalTaxRatePercent = report.esperoSimulation.tfrExitTaxPercent,
            today = today,
        )

        val publicPensionServices = career.services.map { svc ->
            PensionServiceInput(
                startDate = svc.start,
                endDate = svc.end,
                annualGrossCents = baseAnnualGross,
                label = svc.schoolName.ifBlank { "Servizio scuola (ex-INPDAP)" },
            )
        }.ifEmpty {
            b.person.serviceIntervals.map { interval ->
                PensionServiceInput(
                    startDate = interval.start,
                    endDate = interval.endInclusive,
                    annualGrossCents = baseAnnualGross,
                )
            }
        }

        val pensionReport = PensionSimulatorEngine.simulate(
            birthDate = b.person.birthDate,
            profile = a.plan.fiscalDossier.pension,
            publicServices = publicPensionServices,
            currentAnnualGrossCents = baseAnnualGross,
            currentMonthlyNetSalaryCents = latestMonthlyNet,
            isFixedTerm = isFixedTerm,
            childrenCount = b.person.dependents.count { it.isChild },
            taxYear = report.selectedYear,
            today = today,
        )

        val preRoleYears = career.services
            .filter { it.contract != ContractType.PERMANENT }
            .groupBy { it.start.year }
            .count { (_, list) ->
                val days = list.sumOf { java.time.temporal.ChronoUnit.DAYS.between(it.start, it.end) + 1L }
                days >= 180L
            }

        val multiCuDebt = if (selectedYearSnap?.multiCuRisk == true && selectedYearSnap.estimated730OutcomeCents < 0L) {
            -selectedYearSnap.estimated730OutcomeCents
        } else {
            0L
        }

        val incomeBoostReport = IncomeBoostEngine.analyze(
            baseAnnualTaxableCents = baseAnnualGross,
            staffCategory = b.person.schoolProfile?.staffCategory,
            contractType = b.person.schoolProfile?.contractType,
            preRoleYearsCount = preRoleYears,
            loans = a.plan.loans,
            tfrReport = tfrReport,
            sideIncome = a.plan.fiscalDossier.sideIncome,
            multiCuEstimatedDebtCents = multiCuDebt,
            taxYear = report.selectedYear,
            surtaxRate = surtax ?: com.nunziotech.koradest.core.domain.calc.FiscalWhatIfSimulator.DefaultSurtaxRate,
        )

        AdvisorUiState(
            loading = false,
            report = report,
            plan = a.plan,
            entries = a.budgetEntries,
            aranAudit = aranAudit,
            surtaxRate = surtax,
            autoDetectedStepYears = autoStepYears,
            deadlines = deadlines,
            iseeChecklist = iseeChecklist,
            tfrReport = tfrReport,
            pensionReport = pensionReport,
            incomeBoostReport = incomeBoostReport,
        )
    }
        .flowOn(computation)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), AdvisorUiState())

    fun selectYear(year: Int) {
        selectedYear.value = year
    }

    fun selectAranProfile(roleGroup: AranRoleGroup? = null, stepYears: Int? = null) {
        val cur = aranSelection.value
        aranSelection.value = cur.copy(
            roleGroup = roleGroup ?: cur.roleGroup,
            stepYears = stepYears ?: cur.stepYears,
        )
    }

    fun addQuickMedicalExpense(description: String, amountCents: Long, date: LocalDate, paidInCash: Boolean) {
        viewModelScope.launch {
            val notes = buildString {
                append(Tax730Calculator.Tag730)
                if (paidInCash) append(' ').append(Tax730Calculator.TagCash)
            }
            val entry = BudgetEntry(
                id = UUID.randomUUID().toString(),
                date = date,
                description = description,
                amountCents = amountCents,
                category = BudgetCategory.HEALTH,
                recurring = false,
                notes = notes,
                sourcePayslipId = null,
            )
            budgetRepository.saveEntry(entry)
        }
    }

    fun saveIsee(valueCents: Long?, year: Int?) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                val expires = year?.let { LocalDate.of(it, 12, 31) }
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        isee = IseeProfile(valueCents = valueCents, year = year, expiresOn = expires),
                    ),
                )
            }
        }
    }

    fun updateRentType(rentType: RentContractType) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                plan.copy(fiscalDossier = plan.fiscalDossier.copy(rentType = rentType))
            }
        }
    }

    fun updateEspero(
        compartment: EsperoCompartment? = null,
        employeePercentBps: Int? = null,
        yearsToRetirement: Int? = null,
        hiredAfter2019: Boolean? = null,
    ) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                val cur = plan.fiscalDossier.espero
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        espero = cur.copy(
                            compartment = compartment ?: cur.compartment,
                            employeePercentBps = employeePercentBps ?: cur.employeePercentBps,
                            yearsToRetirement = yearsToRetirement ?: cur.yearsToRetirement,
                            hiredAfter2019 = hiredAfter2019 ?: cur.hiredAfter2019,
                        ),
                    ),
                )
            }
        }
    }

    fun updateEsperoHistory(yearsAlreadyParticipated: Int? = null, hiredBefore2001: Boolean? = null) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        espero = plan.fiscalDossier.espero.copy(
                            yearsAlreadyParticipated = (yearsAlreadyParticipated ?: plan.fiscalDossier.espero.yearsAlreadyParticipated).coerceIn(0, 45),
                            hiredBefore2001 = hiredBefore2001 ?: plan.fiscalDossier.espero.hiredBefore2001,
                        ),
                    ),
                )
            }
        }
    }

    fun addExtraCu(
        taxYear: Int,
        issuerName: String,
        sourceType: ExtraCuSource,
        employmentIncomeCents: Long,
        irpefWithheldCents: Long,
        integrativeTreatmentCents: Long = 0L,
    ) {
        viewModelScope.launch {
            val record = ExtraCuRecord(
                id = UUID.randomUUID().toString(),
                taxYear = taxYear,
                issuerName = issuerName.trim().ifBlank { "CU Extra" },
                sourceType = sourceType,
                employmentIncomeCents = employmentIncomeCents.coerceAtLeast(0L),
                irpefWithheldCents = irpefWithheldCents.coerceAtLeast(0L),
                integrativeTreatmentCents = integrativeTreatmentCents.coerceAtLeast(0L),
            )
            familyPlanRepository.update { plan ->
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        extraCus = plan.fiscalDossier.extraCus + record,
                    ),
                )
            }
        }
    }

    fun removeExtraCu(id: String) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        extraCus = plan.fiscalDossier.extraCus.filterNot { it.id == id },
                    ),
                )
            }
        }
    }

    fun saveFiled730(record: Filed730Record) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                val others = plan.fiscalDossier.filed730s.filterNot { it.taxYear == record.taxYear }
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        filed730s = (others + record).sortedByDescending { it.taxYear },
                    ),
                )
            }
        }
    }

    fun removeFiled730(taxYear: Int) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        filed730s = plan.fiscalDossier.filed730s.filterNot { it.taxYear == taxYear },
                    ),
                )
            }
        }
    }

    fun updatePensionSettings(
        gender: PensionGender? = null,
        startedBefore1996: Boolean? = null,
        degreeYearsToRedeem: Int? = null,
    ) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                val cur = plan.fiscalDossier.pension
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        pension = cur.copy(
                            gender = gender ?: cur.gender,
                            startedBefore1996 = startedBefore1996 ?: cur.startedBefore1996,
                            degreeYearsToRedeem = (degreeYearsToRedeem ?: cur.degreeYearsToRedeem).coerceIn(0, 6),
                        ),
                    ),
                )
            }
        }
    }

    fun addContributionPeriods(periods: List<ContributionPeriod>) {
        if (periods.isEmpty()) return
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                val cur = plan.fiscalDossier.pension
                val merged = (cur.extraPeriods + periods)
                    .distinctBy { Triple(it.startDate, it.endDate, it.fund) }
                    .sortedByDescending { it.startDate }
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        pension = cur.copy(extraPeriods = merged),
                    ),
                )
            }
        }
    }

    fun removeContributionPeriod(id: String) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                val cur = plan.fiscalDossier.pension
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        pension = cur.copy(extraPeriods = cur.extraPeriods.filterNot { it.id == id }),
                    ),
                )
            }
        }
    }

    fun cycleTfrContractStatus(contractKey: String, current: TfrLiquidationStatus) {
        val next = when (current) {
            TfrLiquidationStatus.MATURATO -> TfrLiquidationStatus.IN_ATTESA_INPS
            TfrLiquidationStatus.IN_ATTESA_INPS -> TfrLiquidationStatus.LIQUIDATO
            TfrLiquidationStatus.LIQUIDATO -> TfrLiquidationStatus.IN_ESPERO
            TfrLiquidationStatus.IN_ESPERO -> TfrLiquidationStatus.MATURATO
        }
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                val others = plan.fiscalDossier.tfrTracks.filterNot { it.contractKey == contractKey }
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        tfrTracks = others + TfrContractTrack(contractKey = contractKey, status = next),
                    ),
                )
            }
        }
    }

    fun updateSideIncome(
        kind: SideJobKind? = null,
        annualGrossCents: Long? = null,
        startupFivePercent: Boolean? = null,
        profitabilityCoeffPct: Int? = null,
        professionalFundRateBps: Int? = null,
    ) {
        viewModelScope.launch {
            familyPlanRepository.update { plan ->
                val cur = plan.fiscalDossier.sideIncome
                plan.copy(
                    fiscalDossier = plan.fiscalDossier.copy(
                        sideIncome = cur.copy(
                            kind = kind ?: cur.kind,
                            expectedAnnualGrossCents = (annualGrossCents ?: cur.expectedAnnualGrossCents).coerceAtLeast(0L),
                            startupFivePercent = startupFivePercent ?: cur.startupFivePercent,
                            profitabilityCoeffPct = (profitabilityCoeffPct ?: cur.profitabilityCoeffPct).coerceIn(40, 86),
                            professionalFundRateBps = (professionalFundRateBps ?: cur.professionalFundRateBps).coerceIn(0, 3000),
                        ),
                    ),
                )
            }
        }
    }

    fun createTaxSetAsideGoal(monthlyCents: Long) {
        val annualTarget = (monthlyCents.coerceAtLeast(1_000L)) * 12L
        viewModelScope.launch {
            val today = LocalDate.now()
            val targetDate = LocalDate.of(today.year + 1, 6, 30)
            familyPlanRepository.update { plan ->
                val goalId = "kora_tax_shield_goal"
                val existing = plan.savingsGoals.firstOrNull { it.id == goalId }
                val updatedGoal = existing?.copy(
                    targetCents = annualTarget,
                    targetDate = targetDate,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ) ?: SavingsGoal(
                    id = goalId,
                    name = "Salvadanaio Tasse Multi-CU / Extra",
                    category = SavingsGoalCategory.ANNUAL_BILLS,
                    targetCents = annualTarget,
                    savedCents = 0L,
                    targetDate = targetDate,
                    isSinkingFund = true,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
                val others = plan.savingsGoals.filterNot { it.id == goalId }
                plan.copy(savingsGoals = others + updatedGoal)
            }
        }
    }
}
