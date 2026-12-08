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
import com.nunziotech.koradest.module.scoring.ApplicationStatus
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.RankingType
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.TitleCategory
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

internal fun AtaProfile.shortCode(): String = when (this) {
    AtaProfile.ADMINISTRATIVE_ASSISTANT -> "AA"
    AtaProfile.TECHNICAL_ASSISTANT -> "AT"
    AtaProfile.COOK -> "CO"
    AtaProfile.NURSE -> "IF"
    AtaProfile.WARDROBE_KEEPER -> "GA"
    AtaProfile.FARM_OPERATOR -> "CR"
    AtaProfile.SCHOOL_COLLABORATOR -> "CS"
    AtaProfile.SCHOOL_OPERATOR -> "OS"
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
internal fun TitleCategory?.labelRes(): Int = when (this) {
    null -> R.string.career_title_cat_all
    TitleCategory.ACADEMIC -> R.string.career_title_cat_academic
    TitleCategory.DIGITAL -> R.string.career_title_cat_digital
    TitleCategory.QUALIFICATION -> R.string.career_title_cat_qualification
    TitleCategory.COMPETITION_AND_TRAINING -> R.string.career_title_cat_other
}

@StringRes
internal fun TitleKind.labelRes(): Int = when (this) {
    TitleKind.ACCESS_DIPLOMA -> R.string.career_title_diploma
    TitleKind.DEGREE -> R.string.career_title_degree
    TitleKind.SHORT_DEGREE -> R.string.career_title_short_degree
    TitleKind.POSTGRADUATE -> R.string.career_title_postgraduate
    TitleKind.DIPLOMA -> R.string.career_title_diploma
    TitleKind.PROFESSIONAL_DIPLOMA -> R.string.career_title_prof_diploma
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
    TitleKind.ACCESS_DIPLOMA, TitleKind.DIPLOMA, TitleKind.PROFESSIONAL_DIPLOMA,
    TitleKind.DEGREE, TitleKind.SHORT_DEGREE, TitleKind.POSTGRADUATE,
    -> Icons.Filled.School
    TitleKind.OFFICE_QUALIFICATION, TitleKind.OTHER -> Icons.Filled.WorkspacePremium
    TitleKind.TYPING -> Icons.Filled.Keyboard
    TitleKind.CONTEST -> Icons.Filled.EmojiEvents
    TitleKind.SOCIAL_CARE -> Icons.Filled.HealthAndSafety
    TitleKind.DIGITAL_CERTIFICATION, TitleKind.DIGITAL_LITERACY -> Icons.Filled.Computer
    TitleKind.TRAINING_COURSE -> Icons.AutoMirrored.Filled.MenuBook
    TitleKind.LANGUAGE -> Icons.Filled.Language
}

@StringRes
internal fun RankingType.labelRes(): Int = when (this) {
    RankingType.THIRD_BAND_ATA -> R.string.career_ranking_third_band
    RankingType.PERMANENT_24_MONTHS -> R.string.career_ranking_permanent_24m
    RankingType.GPS_TEACHERS -> R.string.career_ranking_gps
    RankingType.COMPETITION -> R.string.career_ranking_competition
    RankingType.OTHER -> R.string.career_ranking_other
}

@StringRes
internal fun ApplicationStatus.labelRes(): Int = when (this) {
    ApplicationStatus.SUBMITTED -> R.string.career_app_status_submitted
    ApplicationStatus.DRAFT -> R.string.career_app_status_draft
    ApplicationStatus.RANKED -> R.string.career_app_status_ranked
    ApplicationStatus.EXPIRED -> R.string.career_app_status_expired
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
