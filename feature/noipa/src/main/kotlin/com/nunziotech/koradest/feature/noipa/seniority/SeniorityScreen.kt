package com.nunziotech.koradest.feature.noipa.seniority

import kotlinx.coroutines.flow.flowOn
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.help.HelpGroupTitle
import com.nunziotech.koradest.core.designsystem.help.HelpText
import kotlinx.coroutines.Dispatchers
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.Seniority
import com.nunziotech.koradest.module.scoring.SenioritySettings
import com.nunziotech.koradest.module.scoring.SeniorityStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val StopMillis = 5_000L
private const val MonthsPerYear = 12
private const val MaxDigits = 3

data class SeniorityUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val settings: SenioritySettings = SenioritySettings(),
    val status: SeniorityStatus? = null,
)

@HiltViewModel
class SeniorityViewModel @Inject constructor(
    private val scoring: ScoringApi,
    absences: AbsenceRepository,
    clock: Clock,
) : ViewModel() {

    private val today = LocalDate.now(clock)

    val state: StateFlow<SeniorityUiState> = combine(scoring.observe(), absences.observeAll()) { career, list ->
        val unpaid = list.filter { it.excludedFromService }.map { it.startDate..it.endDate }
        SeniorityUiState(false, today, career.seniority, Seniority.status(career, today, unpaid))
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopMillis), SeniorityUiState())

    fun save(settings: SenioritySettings) {
        viewModelScope.launch { scoring.setSeniority(settings) }
    }
}

@Composable
internal fun SeniorityCard(onClick: () -> Unit, viewModel: SeniorityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val status = state.status
    SurfaceCard(onClick = onClick) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            ListRow(
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                accent = Accent.SECONDARY,
                title = stringResource(R.string.noipa_seniority_title),
                subtitle = summary(status),
                onClick = onClick,
                trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
            )
            if (status != null) {
                ExpressiveLinearProgress(
                    progress = { status.progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun summary(status: SeniorityStatus?): String {
    if (status == null) return stringResource(R.string.noipa_seniority_none)
    val next = status.next ?: return stringResource(R.string.noipa_seniority_top)
    return stringResource(R.string.noipa_seniority_next, next.fromYears, shortDate(next.date))
}

@Composable
internal fun SeniorityRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeniorityViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScreenScaffold(
        title = stringResource(R.string.noipa_seniority_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            item(key = "what") { Explanation(stringResource(R.string.noipa_seniority_what)) }
            val status = state.status
            if (status == null) {
                item(key = "none") { Explanation(stringResource(R.string.noipa_seniority_none)) }
            } else {
                item(key = "now") {
                    ListRow(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accent = Accent.PRIMARY,
                        title = stringResource(R.string.noipa_seniority_current, status.current.fromYears),
                        subtitle = stringResource(
                            R.string.noipa_seniority_matured,
                            status.matured.toTotalMonths().toInt() / MonthsPerYear,
                            status.matured.toTotalMonths().toInt() % MonthsPerYear,
                            shortDate(status.tenureStart),
                        ),
                    )
                }
                item(key = "progress") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        ExpressiveLinearProgress(
                            progress = { status.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(summary(status), style = MaterialTheme.typography.titleMedium)
                        if (status.next != null) {
                            val days = status.daysToNext.toInt()
                            Text(pluralStringResource(R.plurals.noipa_seniority_days, days, days))
                        }
                    }
                }
                item(key = "steps") { HelpGroupTitle(stringResource(R.string.noipa_seniority_steps), HelpText(stringResource(R.string.noipa_seniority_steps), stringResource(R.string.noipa_seniority_steps_help_body), stringResource(R.string.noipa_seniority_steps_help_why))) }
                status.steps.forEach { step ->
                    item(key = "step-${step.fromYears}") {
                        val done = !step.date.isAfter(state.today)
                        ListRow(
                            icon = if (done) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                            accent = if (done) Accent.SECONDARY else Accent.NEUTRAL,
                            title = stringResource(R.string.noipa_seniority_step, step.fromYears),
                            subtitle = shortDate(step.date),
                        )
                    }
                }
            }
            item(key = "settings-title") { GroupTitle(stringResource(R.string.noipa_seniority_settings)) }
            item(key = "settings") {
                if (!state.loading) Settings(state.settings, status?.tenureStart ?: state.today, viewModel::save)
            }
            item(key = "notes") { Explanation(stringResource(R.string.noipa_seniority_notes)) }
        }
    }
}

@Composable
private fun Settings(saved: SenioritySettings, suggested: LocalDate, onSave: (SenioritySettings) -> Unit) {
    var start by remember(saved, suggested) { mutableStateOf(saved.tenureStart ?: suggested) }
    var months by remember(saved) { mutableStateOf(saved.recognisedMonths.toString()) }
    var skip by remember(saved) { mutableStateOf(saved.excludeYear2013) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        DateField(label = stringResource(R.string.noipa_seniority_start), value = start, onValueChange = { start = it })
        OutlinedTextField(
            value = months,
            onValueChange = { months = it.filter(Char::isDigit).take(MaxDigits) },
            label = { Text(stringResource(R.string.noipa_seniority_recognised)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        ListRow(
            icon = Icons.Filled.Schedule,
            accent = Accent.NEUTRAL,
            title = stringResource(R.string.noipa_seniority_2013),
            subtitle = stringResource(R.string.noipa_seniority_2013_hint),
            onClick = { skip = !skip },
            trailing = { ExpressiveSwitch(checked = skip, onCheckedChange = { skip = it }) },
        )
        ExpressiveButton(
            onClick = { onSave(SenioritySettings(start, months.toIntOrNull() ?: 0, skip)) },
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.noipa_seniority_save)) }
    }
}
