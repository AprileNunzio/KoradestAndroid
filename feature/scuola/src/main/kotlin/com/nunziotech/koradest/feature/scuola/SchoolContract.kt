package com.nunziotech.koradest.feature.scuola

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.LocalDate

data class SchoolForm(
    val schoolName: String = "",
    val mechanographicCode: String = "",
    val city: String = "",
    val province: String = "",
    val staffCategory: StaffCategory = StaffCategory.ATA,
    val role: String = "",
    val contractType: ContractType = ContractType.FIXED_TERM_UNTIL_30_JUNE,
    val serviceStart: LocalDate? = null,
    val contractEnd: LocalDate? = null,
    val weeklyHours: String = "36",
    val campus: String = "",
    val serviceProtocol: String = "",
    val notes: String = "",
)

data class SchoolUiState(
    val loading: Boolean = true,
    val form: SchoolForm = SchoolForm(),
    val invalidFields: Set<String> = emptySet(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val failure: AppError? = null,
)

sealed interface SchoolEvent {
    data class FormChanged(val form: SchoolForm) : SchoolEvent
    data object Save : SchoolEvent
    data object FeedbackShown : SchoolEvent
}

internal fun SchoolProfile.toForm(): SchoolForm = SchoolForm(
    schoolName = schoolName,
    mechanographicCode = mechanographicCode,
    city = city,
    province = province,
    staffCategory = staffCategory,
    role = role,
    contractType = contractType,
    serviceStart = serviceStart,
    contractEnd = contractEnd,
    weeklyHours = weeklyHours.toString(),
    campus = campus,
    serviceProtocol = serviceProtocol,
    notes = notes,
)

internal fun SchoolForm.toProfile(): SchoolProfile? {
    val start = serviceStart ?: return null
    return SchoolProfile(
        schoolName = schoolName.trim(),
        mechanographicCode = mechanographicCode.trim().uppercase(),
        city = city.trim(),
        province = province.trim().uppercase(),
        staffCategory = staffCategory,
        role = role.trim(),
        contractType = contractType,
        serviceStart = start,
        contractEnd = contractEnd,
        weeklyHours = weeklyHours.trim().toIntOrNull() ?: 0,
        campus = campus.trim(),
        serviceProtocol = serviceProtocol.trim(),
        notes = notes.trim(),
    )
}
