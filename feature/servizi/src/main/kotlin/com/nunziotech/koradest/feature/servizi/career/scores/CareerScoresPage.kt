package com.nunziotech.koradest.feature.servizi.career.scores

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.nunziotech.koradest.feature.servizi.career.RequirementCard
import com.nunziotech.koradest.feature.servizi.career.ScoreCard
import com.nunziotech.koradest.feature.servizi.career.TeacherSummaryCard
import com.nunziotech.koradest.feature.servizi.career.durationText
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.feature.servizi.career.sectionTitle
import com.nunziotech.koradest.feature.servizi.career.shortCode
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.ThirdBandResult
import com.nunziotech.koradest.module.scoring.YearTotal

internal fun LazyListScope.scoresPage(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val result = state.scoreToday ?: return
    if (state.hasDeclaredProfiles) {
        item(key = "active-profiles") {
            val codes = state.activeProfiles.joinToString(", ") { it.shortCode() }
            val appTitle = state.latestApplication?.title
            val text = if (!appTitle.isNullOrBlank()) {
                stringResource(R.string.career_latest_app_profiles_banner, appTitle, codes)
            } else {
                stringResource(R.string.career_active_profiles_banner, codes)
            }
            Explanation(text)
        }
    }
    state.requirement?.let { requirement ->
        item(key = "requirement") { RequirementCard(requirement) }
    }
    item(key = "score") { ScoreCard(state, onEvent) }
    state.permanentToday?.let { permanent ->
        item(key = "permanent") {
            ListRow(
                icon = Icons.Filled.WorkspacePremium,
                accent = Accent.SECONDARY,
                title = stringResource(R.string.career_permanent_score),
                subtitle = stringResource(
                    R.string.career_permanent_detail,
                    PointsFormatter.format(permanent.cultureMilli),
                    PointsFormatter.format(permanent.serviceMilli),
                ),
                highlight = PointsFormatter.format(permanent.totalMilli),
            )
        }
    }
    state.teacherSummary?.let { teacher ->
        item(key = "teacher-score") { TeacherSummaryCard(teacher) }
    }
    sectionTitle("breakdown-title", R.string.career_breakdown, R.string.career_breakdown_help_body, R.string.career_breakdown_help_why)
    item(key = "breakdown") {
        AnnualBreakdownSection(
            result = result,
            services = state.scoring.services,
        )
    }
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
        sectionTitle("rules-title", R.string.career_rules, R.string.career_rules_help_body, R.string.career_rules_help_why)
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
private fun AnnualBreakdownSection(
    result: ThirdBandResult,
    services: List<ServicePeriod>,
) {
    var selectedYear by remember { mutableStateOf<YearTotal?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        SurfaceCard {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                LabelValue(
                    stringResource(R.string.career_decree_applied),
                    result.decreeId.shortReference,
                )
                LabelValue(stringResource(R.string.career_grade_points), PointsFormatter.format(result.gradeMilli))
                result.culture.forEach { line ->
                    val label = if (line.safeguardedFrom != null) {
                        stringResource(
                            R.string.career_culture_safeguarded_label,
                            stringResource(line.item.labelRes()),
                            line.safeguardedFrom!!.shortReference,
                        )
                    } else {
                        stringResource(line.item.labelRes())
                    }
                    LabelValue(label, PointsFormatter.format(line.milli))
                }
                LabelValue(stringResource(R.string.career_score_service_total), PointsFormatter.format(result.serviceMilli))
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

        val orderedYears = result.years.sortedByDescending { it.schoolYear }
        if (orderedYears.isNotEmpty()) {
            Explanation(stringResource(R.string.career_annual_tap_hint))
            orderedYears.forEach { year ->
                val yearLines = result.services.filter { it.schoolYear == year.schoolYear }
                val months = yearLines.sumOf { it.months }
                val days = yearLines.sumOf { it.days }
                ListRow(
                    icon = Icons.Filled.CalendarMonth,
                    accent = if (year.capped) Accent.SECONDARY else Accent.PRIMARY,
                    title = stringResource(R.string.career_school_year, year.schoolYear, (year.schoolYear + 1) % 100),
                    highlight = if (year.capped) stringResource(R.string.career_capped) else null,
                    subtitle = stringResource(
                        R.string.career_annual_row_subtitle,
                        pluralStringResource(R.plurals.career_months, months, months),
                        pluralStringResource(R.plurals.career_days, days, days),
                    ),
                    onClick = { selectedYear = year },
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = PointsFormatter.format(year.milli),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
            }
        }
    }

    selectedYear?.let { year ->
        YearBreakdownDialog(
            year = year,
            lines = result.services.filter { it.schoolYear == year.schoolYear },
            periods = periodsForSchoolYear(services, year.schoolYear),
            onDismiss = { selectedYear = null },
        )
    }
}
