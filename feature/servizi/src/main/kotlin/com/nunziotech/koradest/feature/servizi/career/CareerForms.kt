package com.nunziotech.koradest.feature.servizi.career

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.module.schools.Management
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.TitleKind

private const val NameLength = 160
private val ButtonHeight = 56.dp

@Composable
private fun FormScaffold(
    title: String,
    isNew: Boolean,
    ready: Boolean,
    snackbar: SnackbarHostState,
    onEvent: (CareerEvent) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    BackHandler { onEvent(CareerEvent.FormDismissed) }
    ScreenScaffold(
        title = title,
        modifier = modifier,
        onBack = { onEvent(CareerEvent.FormDismissed) },
        snackbarHostState = snackbar,
        actions = {
            if (!isNew) {
                IconButton(onClick = { onEvent(CareerEvent.DeleteRequested) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.career_delete))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            content()
            if (!ready) Explanation(stringResource(R.string.career_form_missing))
            Button(
                onClick = { onEvent(CareerEvent.FormSaved) },
                enabled = ready,
                modifier = Modifier.fillMaxWidth().heightIn(min = ButtonHeight),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                Text(stringResource(R.string.career_save))
            }
        }
    }
}

@Composable
internal fun ServiceFormScreen(
    form: ServiceForm,
    snackbar: SnackbarHostState,
    onEvent: (CareerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val change: (ServiceForm) -> Unit = { onEvent(CareerEvent.ServiceChanged(it)) }
    FormScaffold(
        title = stringResource(if (form.isNew) R.string.career_add_service else R.string.career_edit_service),
        isNew = form.isNew,
        ready = form.isReady,
        snackbar = snackbar,
        onEvent = onEvent,
        modifier = modifier,
    ) {
        Explanation(stringResource(R.string.career_service_hint))
        ChoiceChips(ServiceNature.entries, form.nature, { stringResource(it.labelRes()) }) {
            change(form.copy(nature = it))
        }
        if (form.nature == ServiceNature.ATA) {
            ChoiceField(
                value = form.role,
                options = AtaProfile.entries,
                optionLabel = { stringResource(it.labelRes()) },
                onSelect = { change(form.copy(role = it)) },
                label = stringResource(R.string.career_role),
            )
        }
        DateField(
            value = form.start,
            onValueChange = { change(form.copy(start = it)) },
            label = stringResource(R.string.career_start),
            modifier = Modifier.fillMaxWidth(),
        )
        DateField(
            value = form.end,
            onValueChange = { change(form.copy(end = it)) },
            label = stringResource(R.string.career_end),
            modifier = Modifier.fillMaxWidth(),
        )
        if (form.nature != ServiceNature.ADMINISTRATION) {
            ChoiceChips(SchoolSector.entries, form.sector, { stringResource(it.labelRes()) }) {
                change(form.copy(sector = it))
            }
        }
        OutlinedTextField(
            value = form.schoolName,
            onValueChange = { onEvent(CareerEvent.SchoolQueryChanged(it.take(NameLength))) },
            label = { Text(stringResource(R.string.career_school)) },
            supportingText = { Text(form.schoolCode.ifEmpty { stringResource(R.string.career_school_hint) }) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        form.results.forEach { school ->
            ListRow(
                icon = Icons.Filled.School,
                accent = Accent.NEUTRAL,
                title = school.name,
                subtitle = "${school.municipality} (${school.provinceCode}) · ${school.code}",
                onClick = {
                    change(
                        form.copy(
                            schoolName = school.name.take(NameLength),
                            schoolCode = school.code,
                            sector = if (school.management == Management.STATE) {
                                SchoolSector.STATE
                            } else {
                                SchoolSector.NON_STATE
                            },
                            results = emptyList(),
                        ),
                    )
                },
            )
        }
    }
}

@Composable
internal fun TitleFormScreen(
    form: TitleForm,
    snackbar: SnackbarHostState,
    onEvent: (CareerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val change: (TitleForm) -> Unit = { onEvent(CareerEvent.TitleChanged(it)) }
    FormScaffold(
        title = stringResource(if (form.isNew) R.string.career_add_title else R.string.career_edit_title),
        isNew = form.isNew,
        ready = form.isReady,
        snackbar = snackbar,
        onEvent = onEvent,
        modifier = modifier,
    ) {
        Explanation(stringResource(R.string.career_title_hint))
        ChoiceField(
            value = form.kind,
            options = TitleKind.entries,
            optionLabel = { stringResource(it.labelRes()) },
            onSelect = { change(form.copy(kind = it)) },
            label = stringResource(R.string.career_title_kind),
        )
        OutlinedTextField(
            value = form.name,
            onValueChange = { change(form.copy(name = it.take(NameLength))) },
            label = { Text(stringResource(R.string.career_title_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DateField(
            value = form.date,
            onValueChange = { change(form.copy(date = it)) },
            label = stringResource(R.string.career_title_date),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.issuer,
            onValueChange = { change(form.copy(issuer = it.take(NameLength))) },
            label = { Text(stringResource(R.string.career_title_issuer)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.grade,
            onValueChange = { change(form.copy(grade = it.take(20))) },
            label = { Text(stringResource(R.string.career_title_grade)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun ImportDialog(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    var role by remember { mutableStateOf(state.scoring.target) }
    AlertDialog(
        onDismissRequest = { onEvent(CareerEvent.ImportToggled(false)) },
        title = { Text(stringResource(R.string.career_import_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(
                    pluralStringResource(
                        R.plurals.career_import_message, state.importable.size, state.importable.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                ChoiceField(
                    value = role,
                    options = AtaProfile.entries,
                    optionLabel = { stringResource(it.labelRes()) },
                    onSelect = { role = it },
                    label = stringResource(R.string.career_role),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(CareerEvent.ImportConfirmed(role)) }) {
                Text(stringResource(R.string.career_import_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(CareerEvent.ImportToggled(false)) }) {
                Text(stringResource(R.string.career_cancel))
            }
        },
    )
}
