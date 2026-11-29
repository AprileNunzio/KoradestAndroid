package com.nunziotech.koradest.feature.assenze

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
import com.nunziotech.koradest.core.designsystem.component.LabeledProgress
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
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
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        item(key = "guide") { GuideCard(Guides.ABSENCES) }
        state.stats?.let { stats ->
            item(key = "stats") { SickLeaveCard(stats) }
        }
        item(key = "add") {
            ExtendedFloatingActionButton(
                onClick = { onEvent(AbsencesEvent.AddClicked) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.absences_add)) },
            )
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

@Composable
private fun SickLeaveCard(stats: SickLeaveStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.absences_sick_title), style = MaterialTheme.typography.titleMedium)
            if (!stats.tiersApplicable) {
                Text(
                    text = stringResource(R.string.absences_sick_not_applicable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LabeledProgress(
                label = stringResource(R.string.absences_sick_window),
                valueText = pluralStringResource(R.plurals.absences_days_count, stats.daysInWindow, stats.daysInWindow),
                progress = stats.progress,
            )
            if (stats.tiersApplicable) {
                Text(stringResource(R.string.absences_tier_full, stats.daysAtFullPay), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.absences_tier_ninety, stats.daysAtNinetyPercent), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.absences_tier_fifty, stats.daysAtFiftyPercent), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = pluralStringResource(R.plurals.absences_remaining, stats.daysRemaining, stats.daysRemaining),
                    style = MaterialTheme.typography.titleSmall,
                )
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
                Text(
                    text = pluralStringResource(R.plurals.absences_days_count, absence.days, absence.days),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { onEvent(AbsencesEvent.DeleteRequested(absence)) }) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.absences_delete))
            }
        }
    }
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
                onSelect = { onEvent(AbsencesEvent.EditorChanged(form.copy(category = it))) },
                label = stringResource(R.string.absences_category),
            )
            if (form.category.isHealthData) {
                Text(
                    text = stringResource(R.string.absences_health_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DateField(
                value = form.startDate,
                onValueChange = { onEvent(AbsencesEvent.EditorChanged(form.copy(startDate = it, endDate = form.endDate ?: it))) },
                label = stringResource(R.string.absences_start),
                errorMessage = stringResource(R.string.absences_error_required).takeIf { "startDate" in invalid },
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
                value = form.notes,
                onValueChange = { onEvent(AbsencesEvent.EditorChanged(form.copy(notes = it))) },
                label = stringResource(R.string.absences_notes),
                singleLine = false,
            )
            Button(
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
}
