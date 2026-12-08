package com.nunziotech.koradest.feature.servizi.career

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.module.scoring.TeacherScoringSummary

@Composable
internal fun TeacherSummaryCard(summary: TeacherScoringSummary) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.career_teacher_title), style = MaterialTheme.typography.titleMedium)
            LabelValue(
                stringResource(R.string.career_teacher_valid_years),
                pluralStringResource(R.plurals.career_years_count, summary.validYears, summary.validYears),
            )
            LabelValue(
                stringResource(R.string.career_teacher_specific),
                stringResource(R.string.career_points, PointsFormatter.format(summary.specificTotalMilli)),
            )
            LabelValue(
                stringResource(R.string.career_teacher_aspecific),
                stringResource(R.string.career_points, PointsFormatter.format(summary.aspecificTotalMilli)),
            )
            summary.years.forEach { year ->
                val badge = when {
                    year.februaryContinuity -> stringResource(R.string.career_teacher_february)
                    year.validYear -> stringResource(R.string.career_teacher_valid_tag)
                    else -> stringResource(R.string.career_teacher_partial_tag)
                }
                LabelValue(
                    stringResource(
                        R.string.career_teacher_year_row,
                        year.schoolYear,
                        (year.schoolYear + 1) % 100,
                        pluralStringResource(R.plurals.career_days, year.days, year.days),
                        badge,
                    ),
                    PointsFormatter.format(year.specificMilli),
                )
            }
            Explanation(stringResource(R.string.career_teacher_note))
        }
    }
}
