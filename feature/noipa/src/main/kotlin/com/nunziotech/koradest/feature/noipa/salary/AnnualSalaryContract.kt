package com.nunziotech.koradest.feature.noipa.salary

import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError

data class AnnualSalaryUiState(
    val year: Int,
    val years: List<Int>,
    val loading: Boolean = false,
    val salary: AnnualSalary? = null,
    val failure: AppError? = null,
    val appliedNotice: Boolean = false,
)

sealed interface AnnualSalaryEvent {
    data class YearSelected(val year: Int) : AnnualSalaryEvent
    data object Refresh : AnnualSalaryEvent
    data object ApplyToBudget : AnnualSalaryEvent
    data object FeedbackShown : AnnualSalaryEvent
}
