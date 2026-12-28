package com.nunziotech.koradest.ui.genitori

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.usecase.ObserveAbsencesUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveAbsenceUseCase
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.module.profile.ProfileApi
import com.nunziotech.koradest.module.profile.Sex
import com.nunziotech.koradest.ui.calendar.CalendarEventCategory
import com.nunziotech.koradest.ui.calendar.SchoolCalendarEvent
import com.nunziotech.koradest.ui.calendar.SchoolCalendarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AbsenceSyncSummary(
    val parentalLeaveDays: Int = 0,
    val childSicknessDays: Int = 0,
    val maternityDays: Int = 0,
    val medicalVisitDays: Int = 0,
)

data class GenitoriUiState(
    val profile: GenitoriProfileState = GenitoriProfileState(),
    val absenceSync: AbsenceSyncSummary = AbsenceSyncSummary(),
    val coupleSummary: CoupleLeaveSummary = computeCoupleLeaves(emptyList()),
    val autoDetectedHint: String? = null,
    val feedbackMessage: String? = null,
)

@HiltViewModel
class GenitoriViewModel @Inject constructor(
    private val repository: GenitoriRepository,
    observeAbsences: ObserveAbsencesUseCase,
    private val saveAbsence: SaveAbsenceUseCase,
    currentServiceSource: CurrentServiceSource,
    scoringStore: com.nunziotech.koradest.module.scoring.ScoringStore,
    profileApi: ProfileApi,
    private val calendarRepository: SchoolCalendarRepository,
    private val reminderScheduler: GenitoriReminderScheduler,
) : ViewModel() {

    private val feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<GenitoriUiState> = combine(
        combine(
            repository.observeProfile(),
            observeAbsences(),
            currentServiceSource.observe(),
            scoringStore.observe(),
            profileApi.observe(),
        ) { saved, absences, activeService, scoringProfile, personalProfile ->
            CombinedInputs(saved, absences, activeService, scoringProfile, personalProfile)
        },
        feedback,
    ) { inputs, message ->
        val (saved, absences, activeService, scoringProfile, personalProfile) = inputs
        val fullNameFromProfile = listOf(
            personalProfile.identity.firstName.trim(),
            personalProfile.identity.lastName.trim(),
        ).filter { it.isNotEmpty() }.joinToString(" ")

        // Prende il servizio attivo oppure l'ultimo servizio registrato in carriera
        val lastServicePeriod = scoringProfile?.services?.maxByOrNull { it.end }
        val resolvedSchoolName = activeService?.schoolName?.takeIf { it.isNotBlank() }
            ?: lastServicePeriod?.schoolName?.takeIf { it.isNotBlank() }
            ?: ""
        val resolvedContract = activeService?.contract ?: lastServicePeriod?.contract

        val autoParentRole = when (personalProfile.identity.sex) {
            Sex.FEMALE -> ParentRole.MOTHER
            Sex.MALE -> ParentRole.FATHER
            null -> saved.parentRole
        }

        val autoContract = when (resolvedContract) {
            ContractType.PERMANENT -> SchoolContractKind.TI
            ContractType.FIXED_TERM_UNTIL_31_AUGUST -> SchoolContractKind.TD_31_08
            ContractType.FIXED_TERM_UNTIL_30_JUNE -> SchoolContractKind.TD_30_06
            ContractType.SHORT_SUBSTITUTION -> SchoolContractKind.SUPPLENZA_BREVE
            null -> saved.contractKind
        }

        val autoStaff = when {
            lastServicePeriod?.role == com.nunziotech.koradest.module.scoring.AtaProfile.SCHOOL_COLLABORATOR ->
                SchoolStaffRole.ATA_CS
            lastServicePeriod?.role == com.nunziotech.koradest.module.scoring.AtaProfile.ADMINISTRATIVE_ASSISTANT ->
                SchoolStaffRole.ATA_AA
            lastServicePeriod?.role == com.nunziotech.koradest.module.scoring.AtaProfile.TECHNICAL_ASSISTANT ->
                SchoolStaffRole.ATA_AT
            activeService?.staffCategory == StaffCategory.TEACHER -> SchoolStaffRole.DOCENTE_INFANZIA_PRIMARIA
            activeService?.staffCategory == StaffCategory.ATA -> SchoolStaffRole.ATA_CS
            else -> saved.staffRole
        }

        val effectiveProfile = if (saved.useAutoProfile) {
            saved.copy(
                applicantFullName = saved.applicantFullName.ifBlank { fullNameFromProfile },
                schoolName = saved.schoolName.ifBlank { resolvedSchoolName },
                parentRole = if (personalProfile.identity.sex != null) autoParentRole else saved.parentRole,
                contractKind = if (resolvedContract != null) autoContract else saved.contractKind,
                staffRole = autoStaff,
            )
        } else {
            saved
        }

        val absenceSummary = AbsenceSyncSummary(
            parentalLeaveDays = absences.filter { it.category == AbsenceCategory.PARENTAL_LEAVE }.sumOf { it.days },
            childSicknessDays = absences.filter { it.category == AbsenceCategory.CHILD_SICKNESS }.sumOf { it.days },
            maternityDays = absences.filter { it.category == AbsenceCategory.MATERNITY }.sumOf { it.days },
            medicalVisitDays = absences.filter { it.category == AbsenceCategory.MEDICAL_VISIT }.sumOf { it.days },
        )

        val hint = if (resolvedSchoolName.isNotBlank() || fullNameFromProfile.isNotBlank()) {
            buildString {
                if (fullNameFromProfile.isNotBlank()) append(fullNameFromProfile)
                if (resolvedSchoolName.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(resolvedSchoolName)
                }
            }
        } else {
            null
        }

        val linkedIds = effectiveProfile.coupleLeaves.mapNotNull { it.syncedAbsenceId }.toSet()
        val unlinkedParentalDays = absences
            .filter { it.category == AbsenceCategory.PARENTAL_LEAVE && it.id !in linkedIds }
            .sumOf { it.days }
        val unlinkedChildSickDays = absences
            .filter { it.category == AbsenceCategory.CHILD_SICKNESS && it.id !in linkedIds }
            .sumOf { it.days }

        val coupleSummary = computeCoupleLeaves(
            entries = effectiveProfile.coupleLeaves,
            extraParentalDaysFromAbsences = unlinkedParentalDays,
            extraChildSickDaysFromAbsences = unlinkedChildSickDays,
        )

        GenitoriUiState(
            profile = effectiveProfile,
            absenceSync = absenceSummary,
            coupleSummary = coupleSummary,
            autoDetectedHint = hint,
            feedbackMessage = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GenitoriUiState())

    private data class CombinedInputs(
        val saved: GenitoriProfileState,
        val absences: List<Absence>,
        val activeService: com.nunziotech.koradest.core.model.CurrentService?,
        val scoringProfile: com.nunziotech.koradest.module.scoring.ScoringProfile?,
        val personalProfile: com.nunziotech.koradest.module.profile.PersonalProfile,
    )

    fun clearFeedback() {
        feedback.value = null
    }

    fun setJourneyMode(mode: JourneyMode) = update { it.copy(journeyMode = mode) }

    fun setDueDate(date: LocalDate) = updateAndSync {
        it.copy(journeyMode = JourneyMode.PREGNANCY, dueDateIso = date.toString())
    }

    fun setLastPeriodDate(lastPeriod: LocalDate) = updateAndSync {
        it.copy(
            journeyMode = JourneyMode.PREGNANCY,
            dueDateIso = GenitoriCalculators.dueDateFromLastPeriod(lastPeriod).toString(),
        )
    }

    fun setPositiveTestDate(testDate: LocalDate) = updateAndSync {
        it.copy(
            journeyMode = JourneyMode.PREGNANCY,
            dueDateIso = GenitoriCalculators.dueDateFromPositiveTest(testDate).toString(),
        )
    }

    fun setBirthDate(date: LocalDate) = updateAndSync {
        it.copy(journeyMode = JourneyMode.POST_BIRTH, birthDateIso = date.toString())
    }

    fun setChildName(name: String) = update { it.copy(childName = name.take(40)) }

    fun setApplicantFullName(name: String) = update { it.copy(applicantFullName = name.take(60)) }

    fun setSchoolName(name: String) = update { it.copy(schoolName = name.take(80)) }

    fun setParentRole(role: ParentRole) = update { it.copy(parentRole = role, useAutoProfile = false) }

    fun setStaffRole(role: SchoolStaffRole) = update { it.copy(staffRole = role, useAutoProfile = false) }

    fun setContractKind(contract: SchoolContractKind) = update { it.copy(contractKind = contract, useAutoProfile = false) }

    fun setUseAutoProfile(enabled: Boolean) = update { it.copy(useAutoProfile = enabled) }

    fun resetDates() = updateAndSync { it.copy(dueDateIso = null, birthDateIso = null) }

    fun setMaternityFormula(formula: MaternityFormula) = updateAndSync { it.copy(maternityFormula = formula) }

    fun setHighRisk(highRisk: Boolean) = updateAndSync { it.copy(highRiskPregnancy = highRisk) }

    fun setAutoSyncEnabled(enabled: Boolean) = updateAndSync { it.copy(autoSyncEnabled = enabled) }

    fun setOutOfRegion(outOfRegion: Boolean) = update { it.copy(isOutOfRegion = outOfRegion) }

    fun setRegionName(region: String) = update { it.copy(regionName = region) }

    fun addChild(
        name: String,
        birthDate: LocalDate,
        hasDisability: Boolean,
    ) {
        val clean = name.trim().ifEmpty { "Figlio ${(uiState.value.profile.children.size + 1)}" }
        val today = LocalDate.now()
        val months = java.time.temporal.ChronoUnit.MONTHS.between(birthDate, today)
        val expecting = birthDate.isAfter(today)
        val nurseryAge = !expecting && months in 0L..35L
        update { current ->
            val child = ChildRecord(
                id = UUID.randomUUID().toString(),
                name = clean.take(40),
                birthDateIso = birthDate.toString(),
                isExpecting = expecting,
                hasDisability = hasDisability,
                attendsNursery = nurseryAge,
            )
            current.copy(children = current.children + child)
        }
    }

    fun removeChild(id: String) = update { current ->
        current.copy(children = current.children.filterNot { it.id == id })
    }

    fun addCoupleLeave(
        parent: ParentRole,
        kind: CoupleLeaveKind,
        startDate: LocalDate,
        endDate: LocalDate,
        alsoSyncToAbsencesAndCalendar: Boolean,
    ) {
        viewModelScope.launch {
            val safeEnd = if (endDate.isBefore(startDate)) startDate else endDate
            val days = (java.time.temporal.ChronoUnit.DAYS.between(startDate, safeEnd) + 1).toInt().coerceAtLeast(1)
            val entryId = UUID.randomUUID().toString()
            var syncedAbsenceId: String? = null

            if (alsoSyncToAbsencesAndCalendar) {
                val absenceCategory = when (kind) {
                    CoupleLeaveKind.MATERNITA_OBBLIGATORIA -> AbsenceCategory.MATERNITY
                    CoupleLeaveKind.PATERNITA_OBBLIGATORIA,
                    CoupleLeaveKind.CONGEDO_PARENTALE -> AbsenceCategory.PARENTAL_LEAVE
                    CoupleLeaveKind.MALATTIA_BAMBINO_0_3,
                    CoupleLeaveKind.MALATTIA_BAMBINO_3_8 -> AbsenceCategory.CHILD_SICKNESS
                }
                val absenceId = UUID.randomUUID().toString()
                val outcome = saveAbsence(
                    Absence(
                        id = absenceId,
                        category = absenceCategory,
                        startDate = startDate,
                        endDate = safeEnd,
                        certificateProtocol = "",
                        notes = "${kind.label} (${parent.label})",
                        documented = false,
                    ),
                )
                if (outcome is Outcome.Success) {
                    syncedAbsenceId = absenceId
                }
                calendarRepository.upsert(
                    SchoolCalendarEvent(
                        id = "genitori-leave-$entryId",
                        title = "${kind.label} (${parent.label})",
                        category = CalendarEventCategory.PERMIT,
                        startDateIso = startDate.toString(),
                        endDateIso = safeEnd.toString(),
                        allDay = true,
                        notes = "Registrato dal Registro Congedi di Coppia ($days gg)",
                    ),
                )
            }

            repository.update { current ->
                val entry = CoupleLeaveEntry(
                    id = entryId,
                    parent = parent,
                    kind = kind,
                    startDateIso = startDate.toString(),
                    endDateIso = safeEnd.toString(),
                    days = days,
                    syncedAbsenceId = syncedAbsenceId,
                )
                current.copy(coupleLeaves = listOf(entry) + current.coupleLeaves)
            }
            feedback.value = if (alsoSyncToAbsencesAndCalendar) {
                "Congedo ($days gg) registrato e sincronizzato con Calendario e Assenze."
            } else {
                "Congedo ($days gg) aggiunto al registro di coppia."
            }
        }
    }

    fun removeCoupleLeave(id: String) {
        viewModelScope.launch {
            repository.update { current ->
                current.copy(coupleLeaves = current.coupleLeaves.filterNot { it.id == id })
            }
            calendarRepository.delete("genitori-leave-$id")
        }
    }

    fun updateCounters(
        mom100Days: Int? = null,
        dad100Days: Int? = null,
        shared80Days: Int? = null,
        paternityDays: Int? = null,
        childSick100Days: Int? = null,
    ) = update { current ->
        current.copy(
            usedFullPayParentalDaysMom = (mom100Days ?: current.usedFullPayParentalDaysMom).coerceIn(0, 30),
            usedFullPayParentalDaysDad = (dad100Days ?: current.usedFullPayParentalDaysDad).coerceIn(0, 30),
            used80ParentalDays = (shared80Days ?: current.used80ParentalDays).coerceIn(0, 90),
            usedPaternityDays = (paternityDays ?: current.usedPaternityDays).coerceIn(0, 20),
            usedChildSickDays100 = (childSick100Days ?: current.usedChildSickDays100).coerceIn(0, 30),
        )
    }

    fun toggleChecklist(id: String) = update { current ->
        val next = if (id in current.completedChecklistIds) {
            current.completedChecklistIds - id
        } else {
            current.completedChecklistIds + id
        }
        current.copy(completedChecklistIds = next)
    }

    fun incrementKick() = update { current ->
        val today = LocalDate.now().toString()
        val baseCount = if (current.kickDateIso == today) current.kickCountToday else 0
        current.copy(kickCountToday = baseCount + 1, kickDateIso = today)
    }

    fun resetKicks() = update {
        it.copy(kickCountToday = 0, kickDateIso = LocalDate.now().toString())
    }

    fun addNote(title: String, body: String, tag: String) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() && cleanBody.isEmpty()) return
        update { current ->
            val note = GenitoriNote(
                id = UUID.randomUUID().toString(),
                dateIso = LocalDate.now().toString(),
                title = cleanTitle.ifEmpty { "Nota" },
                body = cleanBody,
                tag = tag.trim(),
            )
            current.copy(notes = listOf(note) + current.notes)
        }
    }

    fun deleteNote(id: String) = update { current ->
        current.copy(notes = current.notes.filterNot { it.id == id })
    }

    fun registerAbsenceForTemplate(templateId: String) {
        viewModelScope.launch {
            val state = uiState.value.profile
            val dueDate = state.dueDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val today = LocalDate.now()
            val timeline = dueDate?.let { GenitoriCalculators.calculateTimeline(it, state.maternityFormula) }

            val (category, start, end, note) = when (templateId) {
                "req_maternita_obbligatoria" -> Quad(
                    AbsenceCategory.MATERNITY,
                    timeline?.maternityStart ?: today,
                    timeline?.maternityEnd ?: today.plusMonths(5),
                    "Congedo di maternità obbligatorio (${state.maternityFormula.label})",
                )
                "req_paternita_10gg" -> Quad(
                    AbsenceCategory.PARENTAL_LEAVE,
                    today,
                    today.plusDays(9),
                    "Congedo di paternità obbligatorio 10 gg al 100% (Art. 27-bis)",
                )
                "req_congedo_parentale" -> Quad(
                    AbsenceCategory.PARENTAL_LEAVE,
                    today,
                    today,
                    "Congedo parentale scuola",
                )
                "req_malattia_bambino" -> Quad(
                    AbsenceCategory.CHILD_SICKNESS,
                    today,
                    today,
                    "Congedo per malattia del bambino (Art. 47 D.Lgs. 151/2001)",
                )
                else -> Quad(
                    AbsenceCategory.MEDICAL_VISIT,
                    today,
                    today,
                    "Visita prenatale / adempimento genitoriale (Art. 14)",
                )
            }

            val absence = Absence(
                id = UUID.randomUUID().toString(),
                category = category,
                startDate = start,
                endDate = end,
                certificateProtocol = "",
                notes = note,
                documented = false,
            )

            when (val outcome = saveAbsence(absence)) {
                is Outcome.Success -> {
                    feedback.value = "Registrato in Assenze ($note) e sincronizzato."
                }
                is Outcome.Failure -> {
                    feedback.value = when (outcome.error) {
                        is AppError.ConsentMissing ->
                            "Abilita il consenso Dati Sanitari in Impostazioni per salvare assenze sanitarie."
                        is AppError.Validation ->
                            "Verifica di avere un servizio scolastico attivo sulle date selezionate."
                        else -> "Impossibile registrare automaticamente in Assenze."
                    }
                }
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val state = repository.observeProfile().first()
            syncCalendarAndReminders(state)
            feedback.value = if (state.autoSyncEnabled && state.dueDateIso != null) {
                "Scadenze sincronizzate con Calendario Scuola e Promemoria."
            } else {
                "Imposta prima la DPP / Test Positivo per sincronizzare le scadenze."
            }
        }
    }

    private fun update(transform: (GenitoriProfileState) -> GenitoriProfileState) {
        viewModelScope.launch {
            repository.update(transform)
        }
    }

    private fun updateAndSync(transform: (GenitoriProfileState) -> GenitoriProfileState) {
        viewModelScope.launch {
            repository.update(transform)
            val updated = repository.observeProfile().first()
            syncCalendarAndReminders(updated)
        }
    }

    private suspend fun syncCalendarAndReminders(state: GenitoriProfileState) {
        val existing = calendarRepository.getAll().filter { it.id.startsWith(CalendarIdPrefix) }
        existing.forEach { calendarRepository.delete(it.id) }

        val dueDate = state.dueDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (!state.autoSyncEnabled || dueDate == null) {
            reminderScheduler.cancelAll()
            return
        }

        val milestones = buildProcedureTimeline(dueDate, state.maternityFormula, state.highRiskPregnancy)
        milestones.forEachIndexed { index, milestone ->
            calendarRepository.upsert(
                SchoolCalendarEvent(
                    id = "$CalendarIdPrefix$index",
                    title = "${milestone.title} (${milestone.who.label})",
                    category = CalendarEventCategory.SCHOOL_DEADLINE,
                    startDateIso = milestone.date.toString(),
                    endDateIso = milestone.date.toString(),
                    allDay = true,
                    notes = milestone.detail,
                ),
            )
        }
        reminderScheduler.scheduleMilestones(milestones)
    }

    private data class Quad(
        val category: AbsenceCategory,
        val start: LocalDate,
        val end: LocalDate,
        val note: String,
    )

    private companion object {
        const val CalendarIdPrefix = "genitori-milestone-"
    }
}
