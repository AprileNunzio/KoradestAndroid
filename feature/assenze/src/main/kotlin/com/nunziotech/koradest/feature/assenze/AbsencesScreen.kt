package com.nunziotech.koradest.feature.assenze

import java.time.temporal.ChronoUnit
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.help.LabelWithHelp
import com.nunziotech.koradest.core.designsystem.help.HelpText
import java.time.LocalDate
import com.nunziotech.koradest.core.designsystem.rich.StatGrid
import com.nunziotech.koradest.core.designsystem.rich.Stat
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import androidx.compose.ui.Alignment
import androidx.compose.material3.Switch
import androidx.compose.foundation.selection.toggleable
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun AbsencesRoute(
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    viewModel: AbsencesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AbsencesScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier, embedded = embedded)
}

@Composable
fun AbsencesScreen(
    state: AbsencesUiState,
    onEvent: (AbsencesEvent) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
) {
    val snackbar = remember { SnackbarHostState() }
    val failureMessage = state.failure?.message()
    LaunchedEffect(state.failure) {
        if (failureMessage != null) {
            snackbar.showSnackbar(failureMessage)
            onEvent(AbsencesEvent.FailureShown)
        }
    }
    val body: @Composable (PaddingValues) -> Unit = { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                state.loading -> LoadingState()
                else -> AbsencesContent(state = state, onEvent = onEvent)
            }
        }
    }
    if (embedded) {
        Scaffold(
            modifier = modifier,
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(snackbar) },
            content = body,
        )
    } else {
        ScreenScaffold(
            title = stringResource(R.string.absences_title),
            modifier = modifier,
            snackbarHostState = snackbar,
            content = body,
        )
    }
    state.editor?.let { form ->
        AbsenceEditor(form = form, invalid = state.invalidFields, onEvent = onEvent)
    }
    if (state.consentPrompt) {
        ConfirmDialog(
            title = stringResource(R.string.absences_consent_title),
            message = stringResource(R.string.absences_consent_message),
            confirmLabel = stringResource(R.string.absences_consent_grant),
            onConfirm = { onEvent(AbsencesEvent.ConsentAnswered(true)) },
            onDismiss = { onEvent(AbsencesEvent.ConsentAnswered(false)) },
        )
    }
    state.deleteCandidate?.let {
        ConfirmDialog(
            title = stringResource(R.string.absences_delete_title),
            message = stringResource(R.string.absences_delete_message),
            onConfirm = { onEvent(AbsencesEvent.DeleteConfirmed) },
            onDismiss = { onEvent(AbsencesEvent.DeleteDismissed) },
        )
    }
}

@Composable
private fun AbsencesContent(state: AbsencesUiState, onEvent: (AbsencesEvent) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val horizontalPadding = if (maxWidth >= Dimensions.MediumWidthLimit) Spacing.L else Spacing.M
        LazyColumn(
            modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            item(key = "guide") { GuideCard(Guides.ABSENCES) }
            if (state.issues.isNotEmpty()) {
                item(key = "issues") {
                    com.nunziotech.koradest.core.designsystem.rich.ComplianceIssuesCard(issues = state.issues)
                }
            }
            if (state.inService) {
                state.outlook?.takeIf { it.alerts.isNotEmpty() }?.let { outlook ->
                    item(key = "outlook") { AbsenceOutlookCard(outlook, state.amountsHidden) }
                }
                state.stats?.let { stats ->
                    item(key = "stats") { SickLeaveCard(stats) }
                }
                state.leave?.let { leave ->
                    item(key = "leave-summary") { LeaveSummaryCard(leave) }
                }
            }
            state.naspi?.let { naspi ->
                item(key = "naspi") { NaspiCard(naspi, state.amountsHidden) }
            }
            item(key = "year") { Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) { YearTotals(state.absences) } }
            if (state.inService) {
                item(key = "add") {
                    ExtendedFloatingActionButton(
                        onClick = { onEvent(AbsencesEvent.AddClicked) },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.absences_add)) },
                    )
                }
            }
            if (state.absences.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Filled.EventBusy,
                        title = stringResource(R.string.absences_empty_title),
                        message = stringResource(R.string.absences_empty_message),
                    )
                }
            } else {
                items(state.absences, key = { it.id }) { absence ->
                    AbsenceRow(absence = absence, onEvent = onEvent)
                }
            }
        }
    }
}

@Composable
private fun AbsenceRow(absence: Absence, onEvent: (AbsencesEvent) -> Unit) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    Card(
        onClick = { onEvent(AbsencesEvent.EditClicked(absence)) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .semantics { role = Role.Button },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.M, top = Spacing.S, bottom = Spacing.S, end = Spacing.Xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(stringResource(absence.category.labelRes()), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(
                        R.string.absences_period,
                        absence.startDate.format(formatter),
                        absence.endDate.format(formatter),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                val hours = stringResource(R.string.absences_row_hours, absence.hours)
                val documented = stringResource(R.string.absences_row_documented)
                val excluded = stringResource(R.string.absences_row_excluded)
                val protocol = stringResource(R.string.absences_row_protocol, absence.certificateProtocol)
                val days = pluralStringResource(R.plurals.absences_days_count, absence.days, absence.days)
                Text(
                    text = listOfNotNull(
                        days,
                        hours.takeIf { absence.hours > 0 },
                        protocol.takeIf { absence.certificateProtocol.isNotBlank() },
                        documented.takeIf { absence.documented },
                        excluded.takeIf { absence.excludedFromService },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (absence.notes.isNotBlank()) {
                    Text(absence.notes, style = MaterialTheme.typography.bodySmall)
                }
            }
            ExpressiveIconButton(onClick = { onEvent(AbsencesEvent.DeleteRequested(absence)) }) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.absences_delete))
            }
        }
    }
}

@Composable
private fun Option(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        ExpressiveSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun YearTotals(absences: List<Absence>) {
    val today = remember { LocalDate.now() }
    val first = LocalDate.of(if (today.monthValue >= 9) today.year else today.year - 1, 9, 1)
    val last = first.plusYears(1).minusDays(1)
    val totals = absences.filter { !it.endDate.isBefore(first) && !it.startDate.isAfter(last) }
        .groupBy { it.category }
        .map { (category, items) ->
            category to items.sumOf {
                (ChronoUnit.DAYS.between(maxOf(it.startDate, first), minOf(it.endDate, last)) + 1).toInt()
            }
        }
        .sortedByDescending { it.second }
    if (totals.isEmpty()) return
    LabelWithHelp(
        label = stringResource(R.string.absences_year_title),
        help = HelpText(
            title = stringResource(R.string.absences_year_title),
            body = stringResource(R.string.absences_year_help_body),
            why = stringResource(R.string.absences_year_help_why),
        ),
        style = MaterialTheme.typography.titleSmall,
    )
    StatGrid(
        totals.map { (category, days) ->
            Stat(
                stringResource(category.labelRes()),
                pluralStringResource(R.plurals.absences_days_count, days, days),
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AbsenceEditor(form: AbsenceForm, invalid: Set<String>, onEvent: (AbsencesEvent) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = { onEvent(AbsencesEvent.EditorDismissed) },
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            ChoiceField(
                value = form.category,
                options = AbsenceCategory.entries,
                optionLabel = { stringResource(it.labelRes()) },
                onSelect = {
                    val unpaid = it == AbsenceCategory.UNPAID_LEAVE
                    onEvent(AbsencesEvent.EditorChanged(form.copy(category = it, excludedFromService = unpaid)))
                },
                label = stringResource(R.string.absences_category),
            )
            Explanation(stringResource(form.category.helpRes()))
            if (form.category.isHealthData) {
                Text(
                    text = stringResource(R.string.absences_health_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val serviceError = when {
                com.nunziotech.koradest.core.domain.usecase.SaveAbsenceUseCase.NoActiveContractField in invalid ->
                    stringResource(R.string.absences_error_no_contract)
                com.nunziotech.koradest.core.domain.usecase.SaveAbsenceUseCase.OutsideServiceField in invalid ->
                    stringResource(R.string.absences_error_outside_service)
                else -> null
            }
            DateField(
                value = form.startDate,
                onValueChange = { onEvent(AbsencesEvent.EditorChanged(form.copy(startDate = it, endDate = form.endDate ?: it))) },
                label = stringResource(R.string.absences_start),
                errorMessage = serviceError
                    ?: stringResource(R.string.absences_error_required).takeIf { "startDate" in invalid },
            )
            DateField(
                value = form.endDate,
                onValueChange = { onEvent(AbsencesEvent.EditorChanged(form.copy(endDate = it))) },
                label = stringResource(R.string.absences_end),
                errorMessage = stringResource(R.string.absences_error_end).takeIf { "endDate" in invalid }
                    ?: stringResource(R.string.absences_error_required).takeIf { form.endDate == null && "endDate" in invalid },
            )
            if (form.category == AbsenceCategory.SICK_LEAVE) {
                KoradestTextField(
                    value = form.certificateProtocol,
                    onValueChange = { onEvent(AbsencesEvent.EditorChanged(form.copy(certificateProtocol = it))) },
                    label = stringResource(R.string.absences_protocol),
                    errorMessage = stringResource(R.string.absences_error_required).takeIf { "certificateProtocol" in invalid },
                )
            }
            KoradestTextField(
                value = form.hours,
                onValueChange = { typed ->
                    onEvent(AbsencesEvent.EditorChanged(form.copy(hours = typed.filter { it.isDigit() }.take(4))))
                },
                label = stringResource(R.string.absences_hours),
                errorMessage = stringResource(R.string.absences_error_hours).takeIf { "hours" in invalid },
            )
            Option(stringResource(R.string.absences_documented), form.documented) {
                onEvent(AbsencesEvent.EditorChanged(form.copy(documented = it)))
            }
            Option(stringResource(R.string.absences_excluded), form.excludedFromService) {
                onEvent(AbsencesEvent.EditorChanged(form.copy(excludedFromService = it)))
            }
            KoradestTextField(
                value = form.notes,
                onValueChange = { onEvent(AbsencesEvent.EditorChanged(form.copy(notes = it))) },
                label = stringResource(R.string.absences_notes),
                singleLine = false,
            )
            ExpressiveButton(
                onClick = { onEvent(AbsencesEvent.SaveClicked) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimensions.MinTouchTarget),
            ) { Text(stringResource(R.string.absences_save)) }
        }
    }
}

private fun AbsenceCategory.labelRes(): Int = when (this) {
    AbsenceCategory.SICK_LEAVE -> R.string.absences_cat_sick
    AbsenceCategory.MEDICAL_VISIT -> R.string.absences_cat_visit
    AbsenceCategory.ANNUAL_LEAVE -> R.string.absences_cat_annual
    AbsenceCategory.PERSONAL_LEAVE -> R.string.absences_cat_personal
    AbsenceCategory.LAW_104 -> R.string.absences_cat_104
    AbsenceCategory.PARENTAL_LEAVE -> R.string.absences_cat_parental
    AbsenceCategory.TRAINING -> R.string.absences_cat_training
    AbsenceCategory.UNPAID_LEAVE -> R.string.absences_cat_unpaid
    AbsenceCategory.WORK_INJURY -> R.string.absences_cat_injury
    AbsenceCategory.MATERNITY -> R.string.absences_cat_maternity
    AbsenceCategory.CHILD_SICKNESS -> R.string.absences_cat_child
    AbsenceCategory.DISABILITY_LEAVE -> R.string.absences_cat_disability
    AbsenceCategory.STUDY_LEAVE -> R.string.absences_cat_study
    AbsenceCategory.BEREAVEMENT -> R.string.absences_cat_bereavement
    AbsenceCategory.MARRIAGE -> R.string.absences_cat_marriage
    AbsenceCategory.BLOOD_DONATION -> R.string.absences_cat_blood
    AbsenceCategory.PUBLIC_DUTY -> R.string.absences_cat_duty
    AbsenceCategory.FORMER_HOLIDAYS -> R.string.absences_cat_former
    AbsenceCategory.STRIKE -> R.string.absences_cat_strike
    AbsenceCategory.OTHER -> R.string.absences_cat_other
}

private fun AbsenceCategory.helpRes(): Int = when (this) {
    AbsenceCategory.SICK_LEAVE -> R.string.absences_help_sick
    AbsenceCategory.MEDICAL_VISIT -> R.string.absences_help_visit
    AbsenceCategory.ANNUAL_LEAVE -> R.string.absences_help_annual
    AbsenceCategory.PERSONAL_LEAVE -> R.string.absences_help_personal
    AbsenceCategory.LAW_104 -> R.string.absences_help_104
    AbsenceCategory.PARENTAL_LEAVE -> R.string.absences_help_parental
    AbsenceCategory.TRAINING -> R.string.absences_help_training
    AbsenceCategory.UNPAID_LEAVE -> R.string.absences_help_unpaid
    AbsenceCategory.WORK_INJURY -> R.string.absences_help_injury
    AbsenceCategory.MATERNITY -> R.string.absences_help_maternity
    AbsenceCategory.CHILD_SICKNESS -> R.string.absences_help_child
    AbsenceCategory.DISABILITY_LEAVE -> R.string.absences_help_disability
    AbsenceCategory.STUDY_LEAVE -> R.string.absences_help_study
    AbsenceCategory.BEREAVEMENT -> R.string.absences_help_bereavement
    AbsenceCategory.MARRIAGE -> R.string.absences_help_marriage
    AbsenceCategory.BLOOD_DONATION -> R.string.absences_help_blood
    AbsenceCategory.PUBLIC_DUTY -> R.string.absences_help_duty
    AbsenceCategory.FORMER_HOLIDAYS -> R.string.absences_help_former
    AbsenceCategory.STRIKE -> R.string.absences_help_strike
    AbsenceCategory.OTHER -> R.string.absences_help_other
}
