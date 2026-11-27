package com.nunziotech.koradest.feature.noipa.payroll

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection

data class SchoolPayrollUiState(
    val section: SchoolPayrollSection = SchoolPayrollSection.INSTALLMENTS,
    val year: Int,
    val years: List<Int>,
    val loading: Boolean = false,
    val rows: List<SchoolPayrollRow>? = null,
    val failure: AppError? = null,
)

sealed interface SchoolPayrollEvent {
    data class SectionSelected(val section: SchoolPayrollSection) : SchoolPayrollEvent
    data class YearSelected(val year: Int) : SchoolPayrollEvent
    data object Refresh : SchoolPayrollEvent
}
