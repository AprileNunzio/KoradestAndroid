package com.nunziotech.koradest.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.module.schoollaws.SchoolSubRole
import com.nunziotech.koradest.ui.genitori.GenitoriRepository
import com.nunziotech.koradest.ui.genitori.SchoolStaffRole
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SchoolLawsUserDefaults(
    val subRole: SchoolSubRole? = null,
    val contractCode: String? = null,
    val detectedLabel: String? = null,
)

@HiltViewModel
class SchoolLawsViewModel @Inject constructor(
    currentServiceSource: CurrentServiceSource,
    genitoriRepository: GenitoriRepository,
) : ViewModel() {

    val userDefaults: StateFlow<SchoolLawsUserDefaults> = combine(
        currentServiceSource.observe(),
        genitoriRepository.observeProfile(),
    ) { service, genitori ->
        val subRole = when {
            service?.staffCategory == StaffCategory.ATA -> when (genitori.staffRole) {
                SchoolStaffRole.ATA_AA -> SchoolSubRole.ATA_AA
                SchoolStaffRole.ATA_AT -> SchoolSubRole.ATA_AT
                else -> SchoolSubRole.ATA_CS
            }
            service?.staffCategory == StaffCategory.TEACHER -> when (genitori.staffRole) {
                SchoolStaffRole.DOCENTE_SOSTEGNO -> SchoolSubRole.DOCENTE_SOSTEGNO
                SchoolStaffRole.DOCENTE_SECONDARIA -> SchoolSubRole.DOCENTE_SECONDARIA
                else -> SchoolSubRole.DOCENTE_INFANZIA_PRIMARIA
            }
            else -> when (genitori.staffRole) {
                SchoolStaffRole.ATA_CS -> SchoolSubRole.ATA_CS
                SchoolStaffRole.ATA_AA -> SchoolSubRole.ATA_AA
                SchoolStaffRole.ATA_AT -> SchoolSubRole.ATA_AT
                SchoolStaffRole.DOCENTE_INFANZIA_PRIMARIA -> SchoolSubRole.DOCENTE_INFANZIA_PRIMARIA
                SchoolStaffRole.DOCENTE_SOSTEGNO -> SchoolSubRole.DOCENTE_SOSTEGNO
                SchoolStaffRole.DOCENTE_SECONDARIA -> SchoolSubRole.DOCENTE_SECONDARIA
            }
        }
        val contractCode = when (service?.contract) {
            ContractType.PERMANENT -> "TI"
            ContractType.FIXED_TERM_UNTIL_31_AUGUST -> "TD_31_08"
            ContractType.FIXED_TERM_UNTIL_30_JUNE -> "TD_30_06"
            ContractType.SHORT_SUBSTITUTION -> "SUPPLENZA_BREVE"
            null -> null
        }
        val label = if (service != null) "${subRole.label} · ${service.schoolName}" else null
        SchoolLawsUserDefaults(
            subRole = subRole,
            contractCode = contractCode,
            detectedLabel = label,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SchoolLawsUserDefaults())
}
