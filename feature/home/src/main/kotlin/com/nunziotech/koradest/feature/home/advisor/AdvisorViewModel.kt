package com.nunziotech.koradest.feature.home.advisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.Computation
import com.nunziotech.koradest.core.domain.calc.AdvisorDependent
import com.nunziotech.koradest.core.domain.calc.FiscalAdvisorEngine
import com.nunziotech.koradest.core.domain.calc.FiscalAdvisoryReport
import com.nunziotech.koradest.core.domain.calc.FiscalPersonContext
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.ExtraCuRecord
import com.nunziotech.koradest.core.model.ExtraCuSource
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.IseeProfile
import com.nunziotech.koradest.core.model.RentContractType
import com.nunziotech.koradest.module.profile.ProfileApi
import com.nunziotech.koradest.module.profile.Relationship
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
)

private data class AdvisorSourcesA(
    val payslips: List<com.nunziotech.koradest.core.model.Payslip>,
    val certificates: List<com.nunziotech.koradest.core.model.TaxCertificate>,
    val annualSalaries: List<com.nunziotech.koradest.core.model.AnnualSalary>,
    val budgetEntries: List<com.nunziotech.koradest.core.model.BudgetEntry>,
    val plan: FamilyPlan,
)

private data class AdvisorSourcesB(
    val absences: List<com.nunziotech.koradest.core.model.Absence>,
    val person: FiscalPersonContext,
    val selectedYear: Int?,
)

@HiltViewModel
class AdvisorViewModel @Inject constructor(
    noipaRepository: NoipaRepository,
    budgetRepository: BudgetRepository,
    private val familyPlanRepository: FamilyPlanRepository,
    absenceRepository: AbsenceRepository,
    schoolRepository: SchoolRepository,
    currentServiceSource: CurrentServiceSource,
    profileApi: ProfileApi,
    @Computation computation: CoroutineDispatcher,
) : ViewModel() {

    private val selectedYear = MutableStateFlow<Int?>(null)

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
        currentServiceSource.observe(),
        profileApi.observe(),
        selectedYear,
    ) { absences, school, service, profile, year ->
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
        )
        AdvisorSourcesB(absences = absences, person = person, selectedYear = year)
    }

    val state: StateFlow<AdvisorUiState> = combine(sourcesA, sourcesB) { a, b ->
        val report = FiscalAdvisorEngine.analyze(
            payslips = a.payslips,
            certificates = a.certificates,
            annualSalaries = a.annualSalaries,
            budgetEntries = a.budgetEntries,
            plan = a.plan,
            absences = b.absences,
            person = b.person,
            today = LocalDate.now(),
            requestedYear = b.selectedYear,
        )
        AdvisorUiState(loading = false, report = report, plan = a.plan)
    }
        .flowOn(computation)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), AdvisorUiState())

    fun selectYear(year: Int) {
        selectedYear.value = year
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
}
