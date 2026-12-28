package com.nunziotech.koradest.ui.genitori

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class GenitoriViewModel @Inject constructor(
    private val repository: GenitoriRepository,
) : ViewModel() {

    val state: StateFlow<GenitoriProfileState> = repository.observeProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GenitoriProfileState())

    fun setJourneyMode(mode: JourneyMode) = update { it.copy(journeyMode = mode) }

    fun setDueDate(date: LocalDate) = update {
        it.copy(journeyMode = JourneyMode.PREGNANCY, dueDateIso = date.toString())
    }

    fun setLastPeriodDate(lastPeriod: LocalDate) = update {
        it.copy(
            journeyMode = JourneyMode.PREGNANCY,
            dueDateIso = GenitoriCalculators.dueDateFromLastPeriod(lastPeriod).toString(),
        )
    }

    fun setPositiveTestDate(testDate: LocalDate) = update {
        it.copy(
            journeyMode = JourneyMode.PREGNANCY,
            dueDateIso = GenitoriCalculators.dueDateFromPositiveTest(testDate).toString(),
        )
    }

    fun setBirthDate(date: LocalDate) = update {
        it.copy(journeyMode = JourneyMode.POST_BIRTH, birthDateIso = date.toString())
    }

    fun setChildName(name: String) = update { it.copy(childName = name.take(40)) }

    fun setApplicantFullName(name: String) = update { it.copy(applicantFullName = name.take(60)) }

    fun setSchoolName(name: String) = update { it.copy(schoolName = name.take(80)) }

    fun setParentRole(role: ParentRole) = update { it.copy(parentRole = role) }

    fun setStaffRole(role: SchoolStaffRole) = update { it.copy(staffRole = role) }

    fun setContractKind(contract: SchoolContractKind) = update { it.copy(contractKind = contract) }

    fun setMaternityFormula(formula: MaternityFormula) = update { it.copy(maternityFormula = formula) }

    fun setHighRisk(highRisk: Boolean) = update { it.copy(highRiskPregnancy = highRisk) }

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

    private fun update(transform: (GenitoriProfileState) -> GenitoriProfileState) {
        viewModelScope.launch {
            repository.update(transform)
        }
    }
}
