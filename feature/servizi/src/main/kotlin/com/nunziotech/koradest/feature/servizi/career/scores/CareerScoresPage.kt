package com.nunziotech.koradest.feature.servizi.career.scores

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.feature.servizi.career.PointsFormatter
import com.nunziotech.koradest.feature.servizi.career.ScoreCard
import com.nunziotech.koradest.feature.servizi.career.TeacherSummaryCard
import com.nunziotech.koradest.feature.servizi.career.durationText
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.feature.servizi.career.sectionTitle
import com.nunziotech.koradest.module.scoring.ThirdBandResult

internal fun LazyListScope.scoresPage(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val result = state.scoreToday ?: return
    item(key = "score") { ScoreCard(state, onEvent) }
    state.teacherSummary?.let { teacher ->
        item(key = "teacher-score") { TeacherSummaryCard(teacher) }
    }
    sectionTitle("breakdown-title", R.string.career_breakdown)
    item(key = "breakdown") { Breakdown(result) }
    sectionTitle(
        "profiles-title",
        if (state.hasDeclaredProfiles) R.string.career_profiles_active else R.string.career_profiles,
    )
    items(state.profiles.size, key = { "profile-" + state.profiles[it].profile.name }) { index ->
        val row = state.profiles[index]
        ListRow(
            icon = Icons.Filled.EmojiEvents,
            accent = if (row.profile == state.effectiveTarget) Accent.PRIMARY else Accent.NEUTRAL,
            title = stringResource(row.profile.labelRes()),
            subtitle = stringResource(
                R.string.career_profile_row,
                shortDate(state.endOfYear),
                PointsFormatter.format(row.endOfYearMilli),
                durationText(row.requirementDays),
            ),
            onClick = { onEvent(CareerEvent.TargetChanged(row.profile)) },
            trailing = {
                Text(
                    PointsFormatter.format(row.todayMilli),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
        )
    }
    state.rules?.let { rules ->
        sectionTitle("rules-title", R.string.career_rules)
        item(key = "rules") {
            SurfaceCard {
                Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text("${rules.reference} · ${rules.title}", style = MaterialTheme.typography.titleSmall)
                    rules.notes.forEach { Explanation("• $it") }
                    Explanation("• " + stringResource(R.string.career_rule_requirement))
                    Explanation("• " + stringResource(R.string.career_rule_permanent))
                }
            }
        }
    }
}

@Composable
private fun Breakdown(result: ThirdBandResult) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            LabelValue(stringResource(R.string.career_grade_points), PointsFormatter.format(result.gradeMilli))
            result.culture.forEach {
                LabelValue(stringResource(it.item.labelRes()), PointsFormatter.format(it.milli))
            }
            result.years.sortedByDescending { it.schoolYear }.forEach { year ->
                val months = result.services.filter { it.schoolYear == year.schoolYear }.sumOf { it.months }
                LabelValue(
                    stringResource(R.string.career_year_line, year.schoolYear, (year.schoolYear + 1) % 100, months) +
                        if (year.capped) " · " + stringResource(R.string.career_capped) else "",
                    PointsFormatter.format(year.milli),
                )
            }
            if (result.discardedOverlapDays > 0) {
                Explanation(
                    pluralStringResource(
                        R.plurals.career_overlap,
                        result.discardedOverlapDays,
                        result.discardedOverlapDays,
                    ),
                )
            }
            LabelValue(stringResource(R.string.career_total), PointsFormatter.format(result.totalMilli))
        }
    }
}
