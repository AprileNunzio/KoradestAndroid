package com.nunziotech.koradest.feature.servizi.career.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerTab
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.feature.servizi.career.durationText
import com.nunziotech.koradest.feature.servizi.career.PointsFormatter
import com.nunziotech.koradest.feature.servizi.career.shortCode
import com.nunziotech.koradest.module.scoring.CareerEngine

private data class CareerHomeCardModel(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val colors: List<Color>,
    val onClick: () -> Unit,
)

internal fun LazyListScope.careerHomePage(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenGlossary: () -> Unit,
) {
    item(key = "career-sync-loading") {
        val sync = com.nunziotech.koradest.core.designsystem.rich.LocalNoipaSyncProgress.current
        if (sync.isLoadingContracts) {
            com.nunziotech.koradest.core.designsystem.rich.SectionLoadingCard(
                title = stringResource(R.string.career_sync_loading_title),
                detail = stringResource(R.string.career_sync_loading_detail),
            )
        }
    }
    item(key = "career-home-guidance") {
        CareerHomeGuidanceCard(
            state = state,
            onEvent = onEvent,
            onOpenProfile = onOpenProfile,
            onOpenGlossary = onOpenGlossary,
        )
    }
    item(key = "career-home-cards") {
        CareerHomeCardsList(
            state = state,
            onEvent = onEvent,
            onOpenProfile = onOpenProfile,
        )
    }
}

@Composable
private fun CareerHomeCardsList(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    onOpenProfile: () -> Unit,
) {
    val servedPieces = state.scoring.services.filter { it.isClassified }.flatMap {
        CareerEngine.pieces(it.start, minOf(it.end, state.today), emptyList())
    }
    val totalDays = CareerEngine.merge(servedPieces).sumOf(CareerEngine::commercialDays)
    val unclassifiedCount = state.scoring.services.count { !it.isClassified }

    val summarySub = if (state.inService) {
        stringResource(R.string.career_home_summary_active, durationText(totalDays))
    } else if (totalDays > 0) {
        stringResource(R.string.career_home_summary_idle, durationText(totalDays))
    } else {
        stringResource(R.string.career_home_summary_empty)
    }

    val appsSub = if (state.scoring.applications.isNotEmpty()) {
        pluralStringResource(
            R.plurals.career_home_apps_count,
            state.scoring.applications.size,
            state.scoring.applications.size,
        )
    } else {
        stringResource(R.string.career_home_apps_empty)
    }

    val servicesSub = when {
        unclassifiedCount > 0 -> pluralStringResource(
            R.plurals.career_home_services_unclassified,
            unclassifiedCount,
            state.scoring.services.size,
            unclassifiedCount,
        )
        state.scoring.services.isNotEmpty() -> pluralStringResource(
            R.plurals.career_home_services_count,
            state.scoring.services.size,
            state.scoring.services.size,
        )
        else -> stringResource(R.string.career_home_services_empty)
    }

    val titlesSub = if (state.scoring.titles.isNotEmpty()) {
        pluralStringResource(R.plurals.career_home_titles_count, state.scoring.titles.size, state.scoring.titles.size)
    } else {
        stringResource(R.string.career_home_titles_empty)
    }

    val absencesSub = if (state.inService) {
        stringResource(R.string.career_home_absences_active)
    } else {
        stringResource(R.string.career_home_absences_readonly)
    }

    val scoresSub = state.scoreToday?.let {
        stringResource(R.string.career_home_scores_value, PointsFormatter.format(it.totalMilli), state.effectiveTarget.shortCode())
    } ?: stringResource(R.string.career_home_scores_empty)

    val cards = listOf(
        CareerHomeCardModel(
            key = "summary",
            title = stringResource(R.string.career_tab_summary),
            subtitle = summarySub,
            icon = Icons.Filled.WorkHistory,
            colors = if (state.inService) Gradients.Forest else Gradients.Ocean,
            onClick = { onEvent(CareerEvent.TabSelected(CareerTab.SUMMARY)) },
        ),
        CareerHomeCardModel(
            key = "profile",
            title = stringResource(R.string.career_home_profile_title),
            subtitle = stringResource(R.string.career_home_profile_sub),
            icon = Icons.Filled.Person,
            colors = Gradients.Hero,
            onClick = onOpenProfile,
        ),
        CareerHomeCardModel(
            key = "applications",
            title = stringResource(R.string.career_tab_applications),
            subtitle = appsSub,
            icon = Icons.Filled.Description,
            colors = Gradients.Violet,
            onClick = { onEvent(CareerEvent.TabSelected(CareerTab.APPLICATIONS)) },
        ),
        CareerHomeCardModel(
            key = "services",
            title = stringResource(R.string.career_tab_services),
            subtitle = servicesSub,
            icon = Icons.Filled.Work,
            colors = Gradients.Ocean,
            onClick = { onEvent(CareerEvent.TabSelected(CareerTab.SERVICES)) },
        ),
        CareerHomeCardModel(
            key = "titles",
            title = stringResource(R.string.career_tab_titles),
            subtitle = titlesSub,
            icon = Icons.Filled.School,
            colors = Gradients.Sunset,
            onClick = { onEvent(CareerEvent.TabSelected(CareerTab.TITLES)) },
        ),
        CareerHomeCardModel(
            key = "absences",
            title = stringResource(R.string.career_tab_absences),
            subtitle = absencesSub,
            icon = Icons.Filled.EventBusy,
            colors = Gradients.Berry,
            onClick = { onEvent(CareerEvent.TabSelected(CareerTab.ABSENCES)) },
        ),
        CareerHomeCardModel(
            key = "scores",
            title = stringResource(R.string.career_tab_scores),
            subtitle = scoresSub,
            icon = Icons.Filled.Leaderboard,
            colors = Gradients.Emerald,
            onClick = { onEvent(CareerEvent.TabSelected(CareerTab.SCORES)) },
        ),
        CareerHomeCardModel(
            key = "future",
            title = stringResource(R.string.career_tab_future),
            subtitle = stringResource(R.string.career_home_future_sub),
            icon = Icons.Filled.Timeline,
            colors = Gradients.Slate,
            onClick = { onEvent(CareerEvent.TabSelected(CareerTab.FUTURE)) },
        ),
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        cards.forEachIndexed { index, card ->
            GradientCard(
                colors = card.colors,
                modifier = Modifier.fillMaxWidth().appear(index),
                watermark = card.icon,
                onClick = card.onClick,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.M, vertical = Spacing.M),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassBadge(card.icon)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    ) {
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                        )
                        Text(
                            text = card.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnGradient.copy(alpha = 0.9f),
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = OnGradient,
                    )
                }
            }
        }
    }
}
