package com.nunziotech.koradest.feature.anagrafica

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.profile.Dependent
import com.nunziotech.koradest.module.profile.Relationship
import com.nunziotech.koradest.module.profile.Sex
import java.time.LocalDate
import java.util.UUID

@Composable
internal fun FamilyTabSection(
    state: AnagraficaUiState,
    onEvent: (AnagraficaEvent) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val care = state.familyCare
    val sex = state.identity.sex

    HelpHeader(stringResource(R.string.anagrafica_family_status_section), HelpText(stringResource(R.string.anagrafica_family_status_section), stringResource(R.string.anagrafica_family_status_section_help_body), stringResource(R.string.anagrafica_family_status_section_help_why)))
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            ToggleOptionRow(
                title = stringResource(R.string.anagrafica_personal_law104),
                subtitle = stringResource(R.string.anagrafica_personal_law104_hint),
                checked = care.personalLaw104,
                onToggle = { onEvent(AnagraficaEvent.FamilyCareChanged(care.copy(personalLaw104 = it))) },
            )
            when (sex) {
                Sex.FEMALE -> {
                    ToggleOptionRow(
                        title = stringResource(R.string.anagrafica_pregnant),
                        subtitle = stringResource(R.string.anagrafica_pregnant_hint),
                        checked = care.isPregnant,
                        onToggle = {
                            onEvent(
                                AnagraficaEvent.FamilyCareChanged(
                                    care.copy(
                                        isPregnant = it,
                                        isHighRiskPregnancy = if (it) care.isHighRiskPregnancy else false,
                                        expectedDueDate = if (it) care.expectedDueDate else null,
                                    ),
                                ),
                            )
                        },
                    )
                    if (care.isPregnant) {
                        DateField(
                            value = care.expectedDueDate,
                            onValueChange = { onEvent(AnagraficaEvent.FamilyCareChanged(care.copy(expectedDueDate = it))) },
                            label = stringResource(R.string.anagrafica_expected_due_date),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ToggleOptionRow(
                            title = stringResource(R.string.anagrafica_high_risk_pregnancy),
                            subtitle = stringResource(R.string.anagrafica_high_risk_pregnancy_hint),
                            checked = care.isHighRiskPregnancy,
                            onToggle = { onEvent(AnagraficaEvent.FamilyCareChanged(care.copy(isHighRiskPregnancy = it))) },
                        )
                    }
                }
                Sex.MALE -> {
                    ToggleOptionRow(
                        title = stringResource(R.string.anagrafica_expecting_father),
                        subtitle = stringResource(R.string.anagrafica_expecting_father_hint),
                        checked = care.expectingChildAsFather,
                        onToggle = { onEvent(AnagraficaEvent.FamilyCareChanged(care.copy(expectingChildAsFather = it))) },
                    )
                }
                null -> {
                    Explanation(stringResource(R.string.anagrafica_sex_hint_for_parental))
                }
            }
        }
    }

    HelpHeader(stringResource(R.string.anagrafica_dependents), HelpText(stringResource(R.string.anagrafica_dependents), stringResource(R.string.anagrafica_dependents_help_body), stringResource(R.string.anagrafica_dependents_help_why)))
    Explanation(stringResource(R.string.anagrafica_family_career_link_hint))
    ExpressiveFilledTonalButton(
        onClick = { showAddDialog = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(stringResource(R.string.anagrafica_add_dependent))
    }

    if (state.profile.dependents.isEmpty()) {
        Explanation(stringResource(R.string.anagrafica_dependents_empty))
    } else {
        state.profile.dependents.forEach { member ->
            val tags = buildList {
                add(stringResource(relationshipLabel(member.relationship)))
                add(shortDate(member.birthDate))
                if (member.hasLaw104) add(stringResource(R.string.anagrafica_law104_badge))
                if (member.cohabiting) add(stringResource(R.string.anagrafica_cohabiting_badge))
            }.joinToString(" · ")
            ListRow(
                icon = Icons.Filled.FamilyRestroom,
                accent = if (member.hasLaw104) Accent.SECONDARY else Accent.PRIMARY,
                title = "${member.firstName} ${member.lastName}",
                highlight = if (member.hasLaw104) stringResource(R.string.anagrafica_law104_short) else null,
                subtitle = tags,
                trailing = {
                    ExpressiveIconButton(onClick = { onEvent(AnagraficaEvent.RemoveDependent(member.id)) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.anagrafica_delete))
                    }
                },
            )
        }
    }

    if (showAddDialog) {
        AddDependentDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { dependent ->
                onEvent(AnagraficaEvent.AddDependent(dependent))
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onToggle),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ExpressiveSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun AddDependentDialog(
    onDismiss: () -> Unit,
    onAdd: (Dependent) -> Unit,
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf(Relationship.CHILD) }
    var birthDate by remember { mutableStateOf<LocalDate?>(null) }
    var fiscalCode by remember { mutableStateOf("") }
    var hasLaw104 by remember { mutableStateOf(false) }
    var cohabiting by remember { mutableStateOf(true) }
    val ready = firstName.isNotBlank() && lastName.isNotBlank() && birthDate != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.anagrafica_add_dependent)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                KoradestTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = stringResource(R.string.anagrafica_first_name),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                KoradestTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = stringResource(R.string.anagrafica_last_name),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                ChoiceField(
                    value = relationship,
                    options = Relationship.entries,
                    optionLabel = { stringResource(relationshipLabel(it)) },
                    onSelect = { relationship = it },
                    label = stringResource(R.string.anagrafica_relationship),
                )
                DateField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = stringResource(R.string.anagrafica_birth_date),
                )
                KoradestTextField(
                    value = fiscalCode,
                    onValueChange = { fiscalCode = it.uppercase().filter(Char::isLetterOrDigit).take(16) },
                    label = stringResource(R.string.anagrafica_fiscal_code),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                )
                ToggleOptionRow(
                    title = stringResource(R.string.anagrafica_dependent_law104),
                    subtitle = stringResource(R.string.anagrafica_dependent_law104_hint),
                    checked = hasLaw104,
                    onToggle = { hasLaw104 = it },
                )
                ToggleOptionRow(
                    title = stringResource(R.string.anagrafica_dependent_cohabiting),
                    subtitle = stringResource(R.string.anagrafica_dependent_cohabiting_hint),
                    checked = cohabiting,
                    onToggle = { cohabiting = it },
                )
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                enabled = ready,
                onClick = {
                    val born = birthDate ?: return@ExpressiveTextButton
                    onAdd(
                        Dependent(
                            id = UUID.randomUUID().toString(),
                            firstName = firstName.trim(),
                            lastName = lastName.trim(),
                            birthDate = born,
                            relationship = relationship,
                            fiscalCode = fiscalCode.trim(),
                            hasLaw104 = hasLaw104,
                            cohabiting = cohabiting,
                        ),
                    )
                },
            ) { Text(stringResource(R.string.anagrafica_confirm)) }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.anagrafica_cancel)) }
        },
    )
}

@StringRes
private fun relationshipLabel(value: Relationship): Int = when (value) {
    Relationship.SPOUSE -> R.string.anagrafica_rel_spouse
    Relationship.CHILD -> R.string.anagrafica_rel_child
    Relationship.PARENT -> R.string.anagrafica_rel_parent
    Relationship.OTHER -> R.string.anagrafica_rel_other
}
