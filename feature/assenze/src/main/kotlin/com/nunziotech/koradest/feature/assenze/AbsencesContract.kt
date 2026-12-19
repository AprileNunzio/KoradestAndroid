package com.nunziotech.koradest.feature.assenze

import com.nunziotech.koradest.core.domain.calc.LeaveSummary
import com.nunziotech.koradest.core.domain.calc.NaspiEstimate
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AppError
import java.time.LocalDate
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class AbsenceForm(
    val id: String,
    val category: AbsenceCategory = AbsenceCategory.SICK_LEAVE,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val certificateProtocol: String = "",
    val notes: String = "",
    val hours: String = "",
    val documented: Boolean = false,
    val excludedFromService: Boolean = false,
) {
    fun toAbsence(): Absence? {
        val start = startDate ?: return null
        val end = endDate ?: return null
        return Absence(
            id = id,
            category = category,
            startDate = start,
            endDate = end,
            certificateProtocol = certificateProtocol.trim(),
            notes = notes.trim(),
            hours = hours.toIntOrNull() ?: 0,
            documented = documented,
            excludedFromService = excludedFromService,
        )
    }
}

internal fun Absence.toForm() = AbsenceForm(
    id = id,
    category = category,
    startDate = startDate,
    endDate = endDate,
    certificateProtocol = certificateProtocol,
    notes = notes,
    hours = if (hours == 0) "" else hours.toString(),
    documented = documented,
    excludedFromService = excludedFromService,
)

data class AbsencesUiState(
    val loading: Boolean = true,
    val inService: Boolean = false,
    val issues: List<com.nunziotech.koradest.core.model.ComplianceIssue> = emptyList(),
    val absences: ImmutableList<Absence> = persistentListOf(),
    val stats: SickLeaveStats? = null,
    val leave: LeaveSummary? = null,
    val naspi: NaspiEstimate? = null,
    val outlook: com.nunziotech.koradest.core.domain.calc.AbsenceOutlook? = null,
    val amountsHidden: Boolean = false,
    val editor: AbsenceForm? = null,
    val invalidFields: Set<String> = emptySet(),
    val consentPrompt: Boolean = false,
    val deleteCandidate: Absence? = null,
    val failure: AppError? = null,
)

sealed interface AbsencesEvent {
    data object AddClicked : AbsencesEvent
    data class EditClicked(val absence: Absence) : AbsencesEvent
    data class EditorChanged(val form: AbsenceForm) : AbsencesEvent
    data object EditorDismissed : AbsencesEvent
    data object SaveClicked : AbsencesEvent
    data class ConsentAnswered(val granted: Boolean) : AbsencesEvent
    data class DeleteRequested(val absence: Absence) : AbsencesEvent
    data object DeleteConfirmed : AbsencesEvent
    data object DeleteDismissed : AbsencesEvent
    data object FailureShown : AbsencesEvent
}
