package com.nunziotech.koradest.feature.servizi.career

import com.nunziotech.koradest.module.schools.School
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.model.ContractType
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Row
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
private const val BranchesShown = 12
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
                subtitle = "${school.type} · ${school.municipality} (${school.provinceCode}) · ${school.code}",
                onClick = { change(form.copy(schoolCode = school.code, results = emptyList())) },
            )
        }
        form.school?.let { SchoolSheet(it, form.branches) { branch -> change(form.copy(schoolCode = branch.code)) } }
        Text(stringResource(R.string.career_contract), style = MaterialTheme.typography.titleSmall)
        ChoiceChips(
            options = listOf<ContractType?>(null) + ContractType.entries,
            selected = form.contract,
            label = { stringResource(contractLabel(it)) },
            onSelected = { change(form.copy(contract = it)) },
        )
        Explanation(stringResource(contractHelp(form.contract)))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            OutlinedTextField(
                value = form.weeklyHours,
                onValueChange = { change(form.copy(weeklyHours = it.filter(Char::isDigit).take(2))) },
                label = { Text(stringResource(R.string.career_weekly_hours)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = form.fullHours,
                onValueChange = { change(form.copy(fullHours = it.filter(Char::isDigit).take(2))) },
                label = { Text(stringResource(R.string.career_full_hours)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        Explanation(stringResource(R.string.career_hours_help))
        OutlinedTextField(
            value = form.protocol,
            onValueChange = { change(form.copy(protocol = it.take(60))) },
            label = { Text(stringResource(R.string.career_protocol)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DateField(
            value = form.signedOn,
            onValueChange = { change(form.copy(signedOn = it)) },
            label = stringResource(R.string.career_signed),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.notes,
            onValueChange = { change(form.copy(notes = it.take(1000))) },
            label = { Text(stringResource(R.string.career_notes)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

internal fun contractLabel(contract: ContractType?): Int = when (contract) {
    null -> R.string.career_contract_unknown
    ContractType.PERMANENT -> R.string.career_contract_permanent
    ContractType.FIXED_TERM_UNTIL_31_AUGUST -> R.string.career_contract_august
    ContractType.FIXED_TERM_UNTIL_30_JUNE -> R.string.career_contract_june
    ContractType.SHORT_SUBSTITUTION -> R.string.career_contract_short
}

private fun contractHelp(contract: ContractType?): Int = when (contract) {
    null -> R.string.career_help_unknown
    ContractType.PERMANENT -> R.string.career_help_permanent
    ContractType.FIXED_TERM_UNTIL_31_AUGUST -> R.string.career_help_august
    ContractType.FIXED_TERM_UNTIL_30_JUNE -> R.string.career_help_june
    ContractType.SHORT_SUBSTITUTION -> R.string.career_help_short
}

@Composable
private fun SchoolSheet(school: School, branches: List<School>, onBranch: (School) -> Unit) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(school.name, style = MaterialTheme.typography.titleSmall)
            LabelValue(stringResource(R.string.career_school_code), school.code)
            LabelValue(stringResource(R.string.career_school_type), school.type)
            LabelValue(
                stringResource(R.string.career_school_management),
                stringResource(
                    if (school.management == Management.STATE) {
                        R.string.career_sector_state
                    } else {
                        R.string.career_sector_non_state
                    },
                ),
            )
            LabelValue(stringResource(R.string.career_school_address), school.address)
            LabelValue(
                stringResource(R.string.career_school_town),
                "${school.postalCode} ${school.municipality} (${school.provinceCode})",
            )
            LabelValue(stringResource(R.string.career_school_province), school.province)
            LabelValue(stringResource(R.string.career_school_region), school.region)
            if (!school.isMainOffice) {
                LabelValue(
                    stringResource(R.string.career_school_reference),
                    "${school.referenceName} (${school.referenceCode})",
                )
            }
            if (branches.isNotEmpty()) {
                Text(
                    pluralStringResource(R.plurals.career_branches, branches.size, branches.size),
                    style = MaterialTheme.typography.labelLarge,
                )
                branches.take(BranchesShown).forEach { branch ->
                    TextButton(onClick = { onBranch(branch) }) {
                        Text("${branch.code} · ${branch.name} · ${branch.municipality}")
                    }
                }
            }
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
    var role by remember(state.importFallbackRole) { mutableStateOf(state.importFallbackRole) }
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
