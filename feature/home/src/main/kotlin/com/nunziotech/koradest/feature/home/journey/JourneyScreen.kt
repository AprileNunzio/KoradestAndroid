package com.nunziotech.koradest.feature.home.journey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.feature.home.Guides
import com.nunziotech.koradest.feature.home.R
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerPath
import com.nunziotech.koradest.module.scoring.PathItem
import com.nunziotech.koradest.module.scoring.PermanentRanking
import com.nunziotech.koradest.module.scoring.PermanentScore
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.Track
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

private const val StopMillis = 5_000L
private const val MonthDays = 30

data class JourneyUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val items: List<PathItem> = emptyList(),
    val scores: List<PermanentScore> = emptyList(),
)

@HiltViewModel
class JourneyViewModel @Inject constructor(
    scoring: ScoringApi,
    absences: AbsenceRepository,
    clock: Clock,
) : ViewModel() {

    private val today = LocalDate.now(clock)

    val state: StateFlow<JourneyUiState> = combine(scoring.observe(), absences.observeAll()) { career, list ->
        val unpaid = list.filter { it.excludedFromService }.map { it.startDate..it.endDate }
        val served = career.services.mapNotNull { it.role }.distinct()
        JourneyUiState(
            loading = false,
            today = today,
            items = CareerPath.items(career, unpaid),
            scores = served.mapNotNull { PermanentRanking.score(it, career, today, unpaid) }
                .sortedByDescending { it.totalMilli },
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopMillis), JourneyUiState())
}

@Composable
fun JourneyRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: JourneyViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScreenScaffold(title = stringResource(R.string.journey_title), modifier = modifier, onBack = onBack) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(Spacing.S),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                item(key = "guide") { GuideCard(Guides.JOURNEY) }
                if (state.items.isEmpty()) {
                    item(key = "empty") { Explanation(stringResource(R.string.journey_empty)) }
                }
                var year = Int.MIN_VALUE
                state.items.forEach { entry ->
                    if (entry.date.year != year) {
                        year = entry.date.year
                        val label = year.toString()
                        item { GroupTitle(label) }
                    }
                    item { PathRow(entry, state.today) }
                }
                if (state.scores.isNotEmpty()) {
                    item { GroupTitle(stringResource(R.string.journey_scores)) }
                    item { Explanation(stringResource(R.string.journey_scores_note)) }
                    state.scores.forEach { score -> item { ScoreRow(score) } }
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(score: PermanentScore) {
    val detail = stringResource(
        R.string.journey_score_detail, points(score.cultureMilli), points(score.serviceMilli),
    )
    val missing = if (score.gradeMissing) " " + stringResource(R.string.journey_grade_missing) else ""
    ListRow(
        icon = Icons.Filled.EmojiEvents,
        accent = Accent.TERTIARY,
        title = score.profile.label(),
        subtitle = detail + missing,
        highlight = points(score.totalMilli),
    )
}

private fun points(milli: Int): String = String.format(Locale.getDefault(), "%.2f", milli / 1000.0)

@Composable
private fun AtaProfile.label(): String = stringResource(
    when (this) {
        AtaProfile.ADMINISTRATIVE_ASSISTANT -> R.string.journey_role_aa
        AtaProfile.TECHNICAL_ASSISTANT -> R.string.journey_role_at
        AtaProfile.COOK -> R.string.journey_role_cu
        AtaProfile.NURSE -> R.string.journey_role_if
        AtaProfile.WARDROBE_KEEPER -> R.string.journey_role_gu
        AtaProfile.FARM_OPERATOR -> R.string.journey_role_cr
        AtaProfile.SCHOOL_COLLABORATOR -> R.string.journey_role_cs
        AtaProfile.SCHOOL_OPERATOR -> R.string.journey_role_os
    },
)

@Composable
private fun Track.label(): String {
    val ata = role
    return when {
        ata != null -> ata.label()
        publicAdministration -> stringResource(R.string.journey_role_public)
        else -> stringResource(R.string.journey_role_teacher)
    }
}

@Composable
private fun PathRow(entry: PathItem, today: LocalDate) {
    val planned = entry.date.isAfter(today)
    val date = shortDate(entry.date) +
        if (planned) " · " + stringResource(R.string.journey_planned) else ""
    when (entry) {
        is PathItem.Started -> ListRow(
            icon = Icons.Filled.Flag,
            accent = Accent.PRIMARY,
            title = stringResource(R.string.journey_started),
            subtitle = date,
        )
        is PathItem.RequirementReached -> ListRow(
            icon = Icons.Filled.WorkspacePremium,
            accent = Accent.TERTIARY,
            title = stringResource(
                if (planned) R.string.journey_requirement_planned else R.string.journey_requirement,
                entry.profile.label(),
            ),
            subtitle = date,
        )
        is PathItem.Tenure -> {
            val previous = entry.previous
            ListRow(
                icon = Icons.Filled.Verified,
                accent = Accent.SECONDARY,
                title = stringResource(R.string.journey_tenure, entry.track.label()),
                subtitle = if (previous == null) {
                    date
                } else {
                    date + " · " + stringResource(R.string.journey_tenure_from, previous.label())
                },
            )
        }
        is PathItem.TitleObtained -> ListRow(
            icon = Icons.Filled.School,
            accent = Accent.NEUTRAL,
            title = entry.title.name,
            subtitle = date,
        )
        is PathItem.Stage -> StageRow(entry)
    }
}

@Composable
private fun StageRow(stage: PathItem.Stage) {
    val kept = stage.keptTenure
    val months = stage.days / MonthDays
    val lines = listOfNotNull(
        shortDate(stage.date) + " → " + shortDate(stage.end),
        stringResource(if (stage.permanent) R.string.journey_permanent else R.string.journey_temporary),
        pluralStringResource(R.plurals.journey_months, months, months),
        pluralStringResource(R.plurals.journey_contracts, stage.contracts, stage.contracts),
        if (kept == null) null else stringResource(R.string.journey_kept, kept.label()),
        stage.schools.joinToString().takeIf { it.isNotEmpty() },
    )
    ListRow(
        icon = if (kept == null) Icons.Filled.Work else Icons.Filled.SwapHoriz,
        accent = if (stage.permanent) Accent.SECONDARY else Accent.PRIMARY,
        title = stage.track.label(),
        subtitle = lines.joinToString(" · "),
    )
}
