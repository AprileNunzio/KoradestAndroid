package com.nunziotech.koradest.feature.servizi

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.module.schools.CatalogInfo
import com.nunziotech.koradest.module.schools.School
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.GradeFraction
import com.nunziotech.koradest.module.scoring.RuleSource
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.ThirdBandResult
import com.nunziotech.koradest.module.scoring.WhatIf

data class ServiziUiState(
    val loading: Boolean = true,
    val scoring: ScoringProfile = ScoringProfile(),
    val result: ThirdBandResult? = null,
    val applicableCulture: List<CultureItem> = emptyList(),
    val gradeText: String = "",
    val gradeScale: Int = DefaultScale,
    val gradeInvalid: Boolean = false,
    val schoolQuery: String = "",
    val schoolResults: List<School> = emptyList(),
    val catalog: CatalogInfo? = null,
    val rules: RuleSource? = null,
    val whatIfMonths: Int = 0,
    val whatIf: WhatIf? = null,
    val failure: AppError? = null,
) {
    companion object {
        const val DefaultScale = 10
        val Scales = listOf(10, 60, 100, 110)
        val WhatIfOptions = listOf(0, 3, 6, 12)
    }
}

sealed interface ServiziEvent {
    data class TargetChanged(val profile: AtaProfile) : ServiziEvent
    data class GradeTextChanged(val value: String) : ServiziEvent
    data class GradeScaleChanged(val scale: Int) : ServiziEvent
    data object SaveGrade : ServiziEvent
    data class CultureToggled(val item: CultureItem) : ServiziEvent
    data class SchoolQueryChanged(val value: String) : ServiziEvent
    data class AddService(val value: ServicePeriod) : ServiziEvent
    data class RemoveService(val id: String) : ServiziEvent
    data class WhatIfMonthsChanged(val months: Int) : ServiziEvent
    data object FeedbackShown : ServiziEvent
}

object GradeParser {
    private val Pattern = Regex("^\\d{1,3}([.,]\\d{1,2})?$")

    fun parse(text: String, scale: Int): GradeFraction? {
        val trimmed = text.trim()
        if (!Pattern.matches(trimmed)) return null
        val normalised = trimmed.replace(',', '.')
        val whole = normalised.substringBefore('.').toInt()
        val fraction = normalised.substringAfter('.', "").padEnd(2, '0').toInt()
        val hundredths = whole * 100 + fraction
        return GradeFraction(hundredths, scale * 100)
    }

    fun format(grade: GradeFraction?, scale: Int): String {
        if (grade == null) return ""
        val value = grade.numerator.toLong() * scale * 100 / grade.denominator
        val whole = value / 100
        val fraction = value % 100
        return if (fraction == 0L) whole.toString() else "$whole,${fraction.toString().padStart(2, '0')}"
    }
}

object PointsFormatter {
    fun format(milli: Int): String {
        val centesimi = (milli + 5) / 10
        return "${centesimi / 100},${(centesimi % 100).toString().padStart(2, '0')}"
    }
}
