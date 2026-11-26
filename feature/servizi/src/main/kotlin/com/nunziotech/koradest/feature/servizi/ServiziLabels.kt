package com.nunziotech.koradest.feature.servizi

import androidx.annotation.StringRes
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ServiceKind

@StringRes
internal fun AtaProfile.labelRes(): Int = when (this) {
    AtaProfile.ADMINISTRATIVE_ASSISTANT -> R.string.servizi_profile_admin
    AtaProfile.TECHNICAL_ASSISTANT -> R.string.servizi_profile_technical
    AtaProfile.COOK -> R.string.servizi_profile_cook
    AtaProfile.NURSE -> R.string.servizi_profile_nurse
    AtaProfile.WARDROBE_KEEPER -> R.string.servizi_profile_wardrobe
    AtaProfile.FARM_OPERATOR -> R.string.servizi_profile_farm
    AtaProfile.SCHOOL_COLLABORATOR -> R.string.servizi_profile_collaborator
    AtaProfile.SCHOOL_OPERATOR -> R.string.servizi_profile_operator
}

@StringRes
internal fun CultureItem.labelRes(): Int = when (this) {
    CultureItem.DEGREE -> R.string.servizi_culture_degree
    CultureItem.DIPLOMA -> R.string.servizi_culture_diploma
    CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE -> R.string.servizi_culture_office_qualification
    CultureItem.TYPING_CERTIFICATE -> R.string.servizi_culture_typing
    CultureItem.CONTEST_ELIGIBILITY -> R.string.servizi_culture_contest
    CultureItem.SOCIAL_CARE_QUALIFICATION -> R.string.servizi_culture_social_care
    CultureItem.DIGITAL_CERTIFICATION -> R.string.servizi_culture_digital
}

@StringRes
internal fun ServiceKind.labelRes(): Int = when (this) {
    ServiceKind.PROFILE_SPECIFIC -> R.string.servizi_kind_specific
    ServiceKind.OTHER_SCHOOL -> R.string.servizi_kind_other
    ServiceKind.STATE_ADMINISTRATION -> R.string.servizi_kind_administration
}

@StringRes
internal fun SchoolSector.labelRes(): Int = when (this) {
    SchoolSector.STATE -> R.string.servizi_sector_state
    SchoolSector.NON_STATE -> R.string.servizi_sector_non_state
}
