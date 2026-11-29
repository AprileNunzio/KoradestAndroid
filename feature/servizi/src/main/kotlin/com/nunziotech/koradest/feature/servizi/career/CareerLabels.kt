package com.nunziotech.koradest.feature.servizi.career

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.TitleKind

@StringRes
internal fun AtaProfile.labelRes(): Int = when (this) {
    AtaProfile.ADMINISTRATIVE_ASSISTANT -> R.string.career_profile_admin
    AtaProfile.TECHNICAL_ASSISTANT -> R.string.career_profile_technical
    AtaProfile.COOK -> R.string.career_profile_cook
    AtaProfile.NURSE -> R.string.career_profile_nurse
    AtaProfile.WARDROBE_KEEPER -> R.string.career_profile_wardrobe
    AtaProfile.FARM_OPERATOR -> R.string.career_profile_farm
    AtaProfile.SCHOOL_COLLABORATOR -> R.string.career_profile_collaborator
    AtaProfile.SCHOOL_OPERATOR -> R.string.career_profile_operator
}

@StringRes
internal fun CultureItem.labelRes(): Int = when (this) {
    CultureItem.DEGREE -> R.string.career_title_degree
    CultureItem.DIPLOMA -> R.string.career_title_diploma
    CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE -> R.string.career_title_office
    CultureItem.TYPING_CERTIFICATE -> R.string.career_title_typing
    CultureItem.CONTEST_ELIGIBILITY -> R.string.career_title_contest
    CultureItem.SOCIAL_CARE_QUALIFICATION -> R.string.career_title_social
    CultureItem.DIGITAL_CERTIFICATION -> R.string.career_title_digital
}

@StringRes
internal fun TitleKind.labelRes(): Int = when (this) {
    TitleKind.ACCESS_DIPLOMA -> R.string.career_title_access
    TitleKind.DEGREE -> R.string.career_title_degree
    TitleKind.SHORT_DEGREE -> R.string.career_title_short_degree
    TitleKind.DIPLOMA -> R.string.career_title_diploma
    TitleKind.OFFICE_QUALIFICATION -> R.string.career_title_office
    TitleKind.TYPING -> R.string.career_title_typing
    TitleKind.CONTEST -> R.string.career_title_contest
    TitleKind.SOCIAL_CARE -> R.string.career_title_social
    TitleKind.DIGITAL_CERTIFICATION -> R.string.career_title_digital
    TitleKind.DIGITAL_LITERACY -> R.string.career_title_literacy
    TitleKind.TRAINING_COURSE -> R.string.career_title_course
    TitleKind.LANGUAGE -> R.string.career_title_language
    TitleKind.OTHER -> R.string.career_title_other
}

internal fun TitleKind.icon(): ImageVector = when (this) {
    TitleKind.ACCESS_DIPLOMA, TitleKind.DIPLOMA, TitleKind.DEGREE, TitleKind.SHORT_DEGREE -> Icons.Filled.School
    TitleKind.OFFICE_QUALIFICATION, TitleKind.OTHER -> Icons.Filled.WorkspacePremium
    TitleKind.TYPING -> Icons.Filled.Keyboard
    TitleKind.CONTEST -> Icons.Filled.EmojiEvents
    TitleKind.SOCIAL_CARE -> Icons.Filled.HealthAndSafety
    TitleKind.DIGITAL_CERTIFICATION, TitleKind.DIGITAL_LITERACY -> Icons.Filled.Computer
    TitleKind.TRAINING_COURSE -> Icons.AutoMirrored.Filled.MenuBook
    TitleKind.LANGUAGE -> Icons.Filled.Language
}

@StringRes
internal fun ServiceNature.labelRes(): Int = when (this) {
    ServiceNature.ATA -> R.string.career_nature_ata
    ServiceNature.SCHOOL -> R.string.career_nature_school
    ServiceNature.ADMINISTRATION -> R.string.career_nature_administration
}

@StringRes
internal fun SchoolSector.labelRes(): Int = when (this) {
    SchoolSector.STATE -> R.string.career_sector_state
    SchoolSector.NON_STATE -> R.string.career_sector_non_state
}

@StringRes
internal fun Scenario.labelRes(): Int = when (this) {
    Scenario.ONE_MONTH -> R.string.career_scenario_month
    Scenario.SIX_MONTHS -> R.string.career_scenario_six
    Scenario.ONE_YEAR -> R.string.career_scenario_year
    Scenario.DIGITAL -> R.string.career_scenario_digital
    Scenario.DEGREE -> R.string.career_scenario_degree
}
