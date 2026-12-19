package com.nunziotech.koradest.feature.servizi.career.future

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.feature.servizi.career.HeroBigText
import com.nunziotech.koradest.feature.servizi.career.HeroBodyText
import com.nunziotech.koradest.feature.servizi.career.HeroHeader
import com.nunziotech.koradest.feature.servizi.career.PointsFormatter
import com.nunziotech.koradest.feature.servizi.career.durationText
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.feature.servizi.career.projectionRows
import com.nunziotech.koradest.feature.servizi.career.sectionTitle

internal fun LazyListScope.futurePage(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val point = state.future ?: return
    item(key = "date") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Explanation(stringResource(R.string.career_future_hint))
            val year = state.endOfYear
            ChoiceChips(
                options = listOf(year, year.plusYears(1), year.plusYears(2)),
                selected = state.futureDate,
                label = { shortDate(it) },
                onSelected = { onEvent(CareerEvent.FutureDateSelected(it)) },
            )
            DateField(
                value = state.futureDate,
                onValueChange = { onEvent(CareerEvent.FutureDateSelected(it)) },
                label = stringResource(R.string.career_future_date),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    item(key = "future") {
        GradientCard(colors = Gradients.Berry, watermark = Icons.Filled.AutoGraph) {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                HeroHeader(Icons.Filled.AutoGraph, stringResource(R.string.career_future_at, shortDate(point.date)))
                HeroBigText(stringResource(R.string.career_points, PointsFormatter.format(point.result.totalMilli)))
                val now = state.scoreToday?.totalMilli ?: 0
                HeroBodyText(
                    stringResource(
                        R.string.career_future_delta,
                        PointsFormatter.format((point.result.totalMilli - now).coerceAtLeast(0)),
                    ),
                )
                GlassPill(stringResource(R.string.career_point_requirement, durationText(point.requirementDays)))
            }
        }
    }
    sectionTitle("scenario-title", R.string.career_scenarios, R.string.career_scenarios_help_body, R.string.career_scenarios_help_why)
    items(state.scenarios.size, key = { "scenario-" + state.scenarios[it].scenario.name }) { index ->
        val scenario = state.scenarios[index]
        ListRow(
            icon = Icons.Filled.AutoGraph,
            accent = if (scenario.deltaMilli > 0) Accent.PRIMARY else Accent.NEUTRAL,
            title = stringResource(scenario.scenario.labelRes()),
            subtitle = stringResource(R.string.career_scenario_total, PointsFormatter.format(scenario.totalMilli)),
            trailing = {
                Text(
                    "+" + PointsFormatter.format(scenario.deltaMilli.coerceAtLeast(0)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
        )
    }
    sectionTitle("timeline-title", R.string.career_projection, R.string.career_projection_help_body, R.string.career_projection_help_why)
    projectionRows(state)
}
