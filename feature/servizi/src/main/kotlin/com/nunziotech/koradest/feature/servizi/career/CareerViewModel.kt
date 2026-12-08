package com.nunziotech.koradest.feature.servizi.career

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.Computation
import com.nunziotech.koradest.core.domain.calc.PdfTextExtractor
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.family.FamilyApi
import com.nunziotech.koradest.module.family.MemberRole
import com.nunziotech.koradest.module.profile.ProfileApi
import com.nunziotech.koradest.module.profile.Relationship
import com.nunziotech.koradest.module.schools.Management
import com.nunziotech.koradest.module.schools.School
import com.nunziotech.koradest.module.schools.SchoolCatalog
import com.nunziotech.koradest.module.schools.SchoolQuery
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.Interval
import com.nunziotech.koradest.module.scoring.NoipaServiceClassifier
import com.nunziotech.koradest.module.scoring.PolisPdfParser
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.ThirdBandEngine
import com.nunziotech.koradest.module.scoring.Title
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MinQuery = 3
private const val ResultLimit = 6

@HiltViewModel
class CareerViewModel @Inject constructor(
    private val api: ScoringApi,
    absences: AbsenceRepository,
    noipa: NoipaRepository,
    currentService: CurrentServiceSource,
    observeSettings: ObserveSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    profileApi: ProfileApi,
    familyApi: FamilyApi,
    private val catalog: SchoolCatalog,
    private val polisPdf: PolisPdfSource,
    private val pdfSink: CareerPdfSink,
    clock: Clock,
    @Computation private val computation: CoroutineDispatcher,
) : ViewModel() {

    private val today = LocalDate.now(clock)
    private val endOfYear = LocalDate.of(ThirdBandEngine.schoolYearOf(today) + 1, 8, 31)
    private val mutableState = MutableStateFlow(
        CareerUiState(today = today, futureDate = endOfYear, endOfYear = endOfYear, rules = api.rules()),
    )
    val state: StateFlow<CareerUiState> = mutableState.asStateFlow()

    @Volatile private var unpaid: List<Interval> = emptyList()
    @Volatile private var latestAbsences: List<Absence> = emptyList()
    @Volatile private var archive = NoipaArchive()
    @Volatile private var profileQualification = ""
    @Volatile private var latestPayslips: List<com.nunziotech.koradest.core.model.Payslip> = emptyList()
    @Volatile private var latestService: CurrentService? = null
    @Volatile private var latestHasChildren: Boolean = false

    init {
        val settingsAndChildrenFlow = combine(
            observeSettings(),
            profileApi.observe(),
            familyApi.observeLedger(),
        ) { settings, profile, family ->
            val hasChildren = settings.hasChildrenDeclared ||
                profile.dependents.any { it.relationship == Relationship.CHILD } ||
                family.members.any { it.role == MemberRole.CHILD }
            val familyContext = com.nunziotech.koradest.core.domain.calc.FamilyEntitlementContext(
                isFemale = profile.identity.sex == com.nunziotech.koradest.module.profile.Sex.FEMALE,
                isMale = profile.identity.sex == com.nunziotech.koradest.module.profile.Sex.MALE,
                hasLaw104Caregiving = profile.dependents.any { it.hasLaw104 },
                hasPersonalLaw104 = profile.familyCare.personalLaw104,
                isPregnant = profile.identity.sex == com.nunziotech.koradest.module.profile.Sex.FEMALE &&
                    profile.familyCare.isPregnant,
                isHighRiskPregnancy = profile.identity.sex == com.nunziotech.koradest.module.profile.Sex.FEMALE &&
                    profile.familyCare.isPregnant &&
                    profile.familyCare.isHighRiskPregnancy,
                expectingChildAsFather = profile.identity.sex == com.nunziotech.koradest.module.profile.Sex.MALE &&
                    profile.familyCare.expectingChildAsFather,
            )
            Triple(hasChildren, settings.careerSummaryGuideDismissed, familyContext)
        }
        val noipaFlow = combine(noipa.observeArchive(), noipa.observeSnapshot()) { latest, snapshot ->
            Triple(latest, snapshot.profile?.qualification.orEmpty(), snapshot.payslips)
        }
        viewModelScope.launch(computation) {
            combine(
                api.observe(),
                absences.observeAll(),
                noipaFlow,
                currentService.observe(),
                settingsAndChildrenFlow,
            ) { scoring, list, noipaData, service, flags ->
                val (hasChildren, summaryGuideDismissed, familyContext) = flags
                unpaid = intervals(list)
                latestAbsences = list
                archive = noipaData.first
                profileQualification = noipaData.second
                latestPayslips = noipaData.third
                latestService = service
                latestHasChildren = hasChildren
                val planned = list.count { it.startDate.isAfter(today) }
                val removed = CareerEngine.merge(unpaid).sumOf(CareerEngine::commercialDays)
                mutableState.update { current ->
                    CareerProjector.project(
                        current = current.copy(
                            plannedAbsences = planned,
                            unpaidDays = removed,
                            summaryGuideDismissed = summaryGuideDismissed,
                        ),
                        scoring = scoring,
                        absences = list,
                        unpaid = unpaid,
                        archive = archive,
                        profileQualification = profileQualification,
                        currentService = service,
                        hasChildren = hasChildren,
                        today = today,
                        endOfYear = endOfYear,
                        familyContext = familyContext,
                    )
                }
            }.collect {}
        }
    }

    private fun intervals(list: List<Absence>): List<Interval> = list
        .filter { it.excludedFromService }
        .map { it.startDate..it.endDate }

    fun onEvent(event: CareerEvent) {
        val current = mutableState.value
        when (event) {
            is CareerEvent.TabSelected -> mutableState.update { it.copy(tab = event.tab) }
            is CareerEvent.TargetChanged -> perform { api.setTarget(event.profile) }
            is CareerEvent.TitleCategorySelected -> mutableState.update { it.copy(titleCategoryFilter = event.category) }
            is CareerEvent.HasChildrenToggled -> toggleHasChildren(event.hasChildren)
            CareerEvent.DismissSummaryGuide -> dismissSummaryGuide()
            CareerEvent.NewService -> mutableState.update {
                it.copy(serviceForm = ServiceForm(UUID.randomUUID().toString(), true, role = it.effectiveTarget))
            }
            is CareerEvent.EditService -> compute {
                val period = it.scoring.services.firstOrNull { service -> service.id == event.id }
                it.copy(serviceForm = period?.let { found -> located(ServiceForm.of(found, it.effectiveTarget)) })
            }
            is CareerEvent.ServiceChanged -> {
                val picked = event.form.schoolCode.isNotEmpty() && event.form.school?.code != event.form.schoolCode
                mutableState.update { it.copy(serviceForm = event.form) }
                if (picked) {
                    compute {
                        val form = it.serviceForm
                        if (form?.schoolCode == event.form.schoolCode) it.copy(serviceForm = located(form)) else it
                    }
                }
            }
            is CareerEvent.SchoolQueryChanged -> search(event.text)
            CareerEvent.NewTitle -> mutableState.update {
                it.copy(titleForm = TitleForm(UUID.randomUUID().toString(), true))
            }
            is CareerEvent.EditTitle -> mutableState.update {
                it.copy(titleForm = it.scoring.titles.firstOrNull { title -> title.id == event.id }?.let(TitleForm::of))
            }
            is CareerEvent.TitleChanged -> mutableState.update { it.copy(titleForm = event.form) }
            CareerEvent.NewApplication -> mutableState.update {
                it.copy(
                    applicationForm = ApplicationForm(
                        id = UUID.randomUUID().toString(),
                        isNew = true,
                        profiles = setOf(it.effectiveTarget),
                    ),
                )
            }
            is CareerEvent.EditApplication -> mutableState.update {
                val found = it.scoring.applications.firstOrNull { app -> app.id == event.id }
                it.copy(applicationForm = found?.let(ApplicationForm::of))
            }
            is CareerEvent.ApplicationChanged -> mutableState.update { it.copy(applicationForm = event.form) }
            CareerEvent.FormSaved -> save(current)
            CareerEvent.FormDismissed -> mutableState.update {
                it.copy(serviceForm = null, titleForm = null, applicationForm = null, deletePrompt = false)
            }
            CareerEvent.DeleteRequested -> mutableState.update { it.copy(deletePrompt = true) }
            CareerEvent.DeleteDismissed -> mutableState.update { it.copy(deletePrompt = false) }
            CareerEvent.DeleteConfirmed -> delete(current)
            is CareerEvent.FutureDateSelected -> compute {
                CareerProjector.project(
                    current = it.copy(futureDate = event.date),
                    scoring = it.scoring,
                    absences = latestAbsences,
                    unpaid = unpaid,
                    archive = archive,
                    profileQualification = profileQualification,
                    currentService = latestService,
                    hasChildren = latestHasChildren,
                    today = today,
                    endOfYear = endOfYear,
                )
            }
            is CareerEvent.ImportToggled -> mutableState.update { it.copy(importOpen = event.open) }
            CareerEvent.ImportConfirmed -> import()
            is CareerEvent.PolisPdfChosen -> parsePolisPdf(event.uri)
            CareerEvent.PolisConfirmed -> confirmPolisImport()
            CareerEvent.PolisDismissed -> mutableState.update { it.copy(polisPreview = null) }
            is CareerEvent.ExportCareerPdf -> exportPdf(event.uri)
            CareerEvent.FeedbackShown -> mutableState.update {
                it.copy(failure = null, imported = null, polisEmpty = false, pdfExported = false)
            }
        }
    }

    private fun toggleHasChildren(declared: Boolean) {
        viewModelScope.launch {
            updateSettings { it.copy(hasChildrenDeclared = declared) }
        }
    }

    private fun dismissSummaryGuide() {
        mutableState.update { it.copy(summaryGuideDismissed = true) }
        viewModelScope.launch {
            updateSettings { it.copy(careerSummaryGuideDismissed = true) }
        }
    }

    private fun search(text: String) {
        mutableState.update {
            it.copy(
                serviceForm = it.serviceForm?.copy(
                    schoolName = text, schoolCode = "", results = emptyList(), school = null, branches = emptyList(),
                ),
            )
        }
        viewModelScope.launch(computation) {
            val exact = catalog.byCode(text)
            if (exact != null) {
                mutableState.update {
                    val form = it.serviceForm
                    if (form?.schoolName == text) it.copy(serviceForm = located(form.copy(schoolCode = exact.code))) else it
                }
                return@launch
            }
            if (text.trim().length < MinQuery) return@launch
            val results = catalog.search(SchoolQuery(text = text, limit = ResultLimit))
            mutableState.update {
                val form = it.serviceForm
                if (form?.schoolName == text && form.schoolCode.isEmpty()) {
                    it.copy(serviceForm = form.copy(results = results))
                } else {
                    it
                }
            }
        }
    }

    private fun located(form: ServiceForm): ServiceForm {
        val school = catalog.byCode(form.schoolCode) ?: return form.copy(school = null, branches = emptyList())
        val reference = school.referenceCode.ifEmpty { school.code }
        return form.copy(
            school = school,
            schoolName = school.name,
            sector = if (school.management == Management.STATE) SchoolSector.STATE else SchoolSector.NON_STATE,
            results = emptyList(),
            branches = catalog.branches(reference).filterNot { it.code == school.code },
        )
    }

    private fun save(current: CareerUiState) {
        val service = current.serviceForm?.toPeriod()
        val title = current.titleForm?.toTitle()
        val application = current.applicationForm?.toApplication()
        when {
            service != null -> perform { api.upsertService(service) }
            title != null -> perform { api.upsertTitle(title) }
            application != null -> perform { api.upsertApplication(application) }
        }
    }

    private fun delete(current: CareerUiState) {
        val service = current.serviceForm
        val title = current.titleForm
        val application = current.applicationForm
        when {
            service != null -> perform { api.removeService(service.id) }
            title != null -> perform { api.removeTitle(title.id) }
            application != null -> perform { api.removeApplication(application.id) }
        }
    }

    private fun import() {
        val contracts = mutableState.value.importable
        val latestArchive = archive
        viewModelScope.launch(computation) {
            val periods = contracts.map { contract ->
                val school: School? = catalog.byCode(contract.schoolCode)
                val hours = contract.weeklyHours.substringBefore(':').toIntOrNull()
                    ?.takeIf { it in 1..ServicePeriod.FullTimeHours } ?: ServicePeriod.FullTimeHours
                val classified = NoipaServiceClassifier.classifyContractOrNull(
                    start = contract.start,
                    end = contract.end,
                    schoolCode = contract.schoolCode,
                    contractKind = contract.kind,
                    archive = latestArchive,
                    rawCells = contract.rawCells,
                    profileQualification = profileQualification,
                    payslips = latestPayslips,
                )
                ServicePeriod(
                    id = "noipa:${contract.start}:${contract.end}",
                    kind = classified?.kind ?: com.nunziotech.koradest.module.scoring.ServiceKind.UNCLASSIFIED,
                    role = classified?.role,
                    sector = if (school?.management == Management.PRIVATE_EQUALIZED) {
                        SchoolSector.NON_STATE
                    } else {
                        SchoolSector.STATE
                    },
                    start = contract.start,
                    end = contract.end,
                    schoolCode = school?.code.orEmpty(),
                    schoolName = school?.name ?: contract.schoolCode,
                    contract = NoipaServiceClassifier.contractType(contract.kind, contract.end),
                    weeklyHours = hours,
                    notes = contract.kind.take(200),
                    teachingClassCode = classified?.teachingClassCode.orEmpty(),
                )
            }
            when (val outcome = api.addServices(periods)) {
                is Outcome.Success -> mutableState.update { it.copy(importOpen = false, imported = outcome.value) }
                is Outcome.Failure -> mutableState.update { it.copy(importOpen = false, failure = outcome.error) }
            }
        }
    }

    private fun parsePolisPdf(uri: String?) {
        if (uri == null || mutableState.value.polisBusy) return
        val current = mutableState.value
        val knownPeriods = current.scoring.services.map { it.start to it.end }.toSet()
        val knownTitles = current.scoring.titles.map { it.kind }.toSet()
        mutableState.update { it.copy(polisBusy = true, polisEmpty = false) }
        viewModelScope.launch(computation) {
            val bytes = polisPdf.readBytes(uri)
            if (bytes == null) {
                mutableState.update { it.copy(polisBusy = false, failure = AppError.Storage) }
                return@launch
            }
            val parsed = PolisPdfParser.parse(PdfTextExtractor.extract(bytes), current.importFallbackRole, today)
            val newServices = parsed.services
                .filterNot { (it.start to it.end) in knownPeriods }
                .map { draft ->
                    val school = draft.schoolCode.takeIf { it.isNotEmpty() }?.let(catalog::byCode)
                    ServicePeriod(
                        id = "polis:${draft.start}:${draft.end}:${draft.schoolCode}",
                        kind = draft.kind,
                        role = draft.role,
                        sector = when {
                            school?.management == Management.PRIVATE_EQUALIZED -> SchoolSector.NON_STATE
                            school?.management == Management.STATE -> SchoolSector.STATE
                            else -> draft.sector
                        },
                        start = draft.start,
                        end = draft.end,
                        schoolCode = school?.code ?: draft.schoolCode,
                        schoolName = school?.name ?: draft.schoolName.ifBlank { draft.schoolCode },
                        contract = draft.contract,
                        notes = draft.notes,
                    )
                }
            val newTitles = parsed.titles
                .filterNot { it.kind in knownTitles }
                .map { draft ->
                    Title(
                        id = "polis:title:${draft.kind.name}:${draft.date}",
                        kind = draft.kind,
                        name = draft.name,
                        obtainedOn = draft.date,
                    )
                }
            mutableState.update {
                if (newServices.isEmpty() && newTitles.isEmpty()) {
                    it.copy(polisBusy = false, polisEmpty = true)
                } else {
                    it.copy(polisBusy = false, polisPreview = PolisPreview(newServices, newTitles))
                }
            }
        }
    }

    private fun confirmPolisImport() {
        val preview = mutableState.value.polisPreview ?: return
        mutableState.update { it.copy(polisPreview = null) }
        viewModelScope.launch(computation) {
            var importedCount = 0
            if (preview.services.isNotEmpty()) {
                when (val outcome = api.addServices(preview.services)) {
                    is Outcome.Success -> importedCount += outcome.value
                    is Outcome.Failure -> {
                        mutableState.update { it.copy(failure = outcome.error) }
                        return@launch
                    }
                }
            }
            for (title in preview.titles) {
                when (val outcome = api.upsertTitle(title)) {
                    is Outcome.Success -> importedCount++
                    is Outcome.Failure -> {
                        mutableState.update { it.copy(failure = outcome.error) }
                        return@launch
                    }
                }
            }
            mutableState.update { it.copy(imported = importedCount) }
        }
    }

    private fun exportPdf(uri: String?) {
        if (uri == null) return
        val snapshot = mutableState.value
        viewModelScope.launch(computation) {
            try {
                val stream = pdfSink.open(uri)
                if (stream == null) {
                    mutableState.update { it.copy(failure = AppError.Storage) }
                    return@launch
                }
                stream.use {
                    CareerPdfExporter.write(
                        profile = snapshot.scoring,
                        today = today,
                        scoreToday = snapshot.scoreToday,
                        permanentToday = snapshot.permanentToday,
                        requirement = snapshot.requirement,
                        sink = it,
                    )
                }
                mutableState.update { it.copy(pdfExported = true) }
            } catch (_: java.io.IOException) {
                mutableState.update { it.copy(failure = AppError.Storage) }
            }
        }
    }

    private fun compute(change: (CareerUiState) -> CareerUiState) {
        viewModelScope.launch(computation) { mutableState.update(change) }
    }

    private fun perform(action: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            when (val outcome = action()) {
                is Outcome.Success -> mutableState.update {
                    it.copy(serviceForm = null, titleForm = null, applicationForm = null, deletePrompt = false)
                }
                is Outcome.Failure -> mutableState.update { it.copy(deletePrompt = false, failure = outcome.error) }
            }
        }
    }
}
