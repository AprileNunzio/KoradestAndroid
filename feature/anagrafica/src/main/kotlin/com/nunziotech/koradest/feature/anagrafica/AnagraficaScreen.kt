package com.nunziotech.koradest.feature.anagrafica

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.LabeledProgress
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.profile.Address
import com.nunziotech.koradest.module.profile.Contacts
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.MaritalStatus
import com.nunziotech.koradest.module.profile.Sex

@Composable
fun AnagraficaRoute(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: AnagraficaViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AnagraficaScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun AnagraficaScreen(
    state: AnagraficaUiState,
    onEvent: (AnagraficaEvent) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.anagrafica_saved)
    val failureMessage = state.failure?.message()
    val importMessage = state.noipaImportCount?.let { count ->
        if (count == 0) {
            stringResource(R.string.anagrafica_noipa_up_to_date)
        } else {
            pluralStringResource(R.plurals.anagrafica_noipa_imported, count, count)
        }
    }
    LaunchedEffect(state.saved, state.failure, state.noipaImportCount) {
        val text = failureMessage ?: importMessage ?: savedMessage.takeIf { state.saved } ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        onEvent(AnagraficaEvent.FeedbackShown)
    }
    ScreenScaffold(
        title = stringResource(R.string.anagrafica_title),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                AnagraficaContent(state, onEvent)
            }
        }
    }
}

@Composable
private fun AnagraficaContent(state: AnagraficaUiState, onEvent: (AnagraficaEvent) -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = Dimensions.ContentMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        com.nunziotech.koradest.core.designsystem.rich.ChoiceChips(
            options = AnagraficaTab.entries,
            selected = state.selectedTab,
            label = { tab ->
                val base = stringResource(tabLabel(tab))
                if (tab == AnagraficaTab.DOCUMENTS && state.documentAlerts.isNotEmpty()) {
                    "$base (${state.documentAlerts.size})"
                } else {
                    base
                }
            },
            onSelected = { onEvent(AnagraficaEvent.TabSelected(it)) },
        )
        if (state.issues.isNotEmpty()) {
            com.nunziotech.koradest.core.designsystem.rich.ComplianceIssuesCard(issues = state.issues)
        }
        when (state.selectedTab) {
            AnagraficaTab.PERSONAL -> PersonalDataTabContent(state, onEvent)
            AnagraficaTab.FAMILY -> FamilyTabSection(state, onEvent)
            AnagraficaTab.DOCUMENTS -> DocumentsTabSection(state, onEvent)
        }
    }
}

@StringRes
private fun tabLabel(tab: AnagraficaTab): Int = when (tab) {
    AnagraficaTab.PERSONAL -> R.string.anagrafica_tab_personal
    AnagraficaTab.FAMILY -> R.string.anagrafica_tab_family
    AnagraficaTab.DOCUMENTS -> R.string.anagrafica_tab_documents
}

@Composable
private fun PersonalDataTabContent(state: AnagraficaUiState, onEvent: (AnagraficaEvent) -> Unit) {
    LabeledProgress(
        label = stringResource(R.string.anagrafica_completeness),
        valueText = stringResource(R.string.anagrafica_percent, state.personalCompletenessPercent),
        progress = state.personalCompletenessPercent / 100f,
    )
    if (state.noipaAvailable) {
        ExpressiveFilledTonalButton(
            onClick = { onEvent(AnagraficaEvent.ImportFromNoipa) },
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
            Text(stringResource(R.string.anagrafica_import_noipa))
        }
    }
    IdentitySection(state, onEvent)
    AddressSection(
        title = stringResource(R.string.anagrafica_residence),
        value = state.residence,
        invalidPrefix = "residence",
        invalid = state.invalidFields,
        onChange = { onEvent(AnagraficaEvent.ResidenceChanged(it)) },
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .toggleable(
                value = state.domicileDiffersFromResidence,
                role = Role.Switch,
                onValueChange = { onEvent(AnagraficaEvent.DomicileDiffersChanged(it)) },
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.anagrafica_domicile_differs),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.anagrafica_domicile_differs_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ExpressiveSwitch(checked = state.domicileDiffersFromResidence, onCheckedChange = null)
    }
    if (state.domicileDiffersFromResidence) {
        AddressSection(
            title = stringResource(R.string.anagrafica_domicile),
            value = state.domicile,
            invalidPrefix = "domicile",
            invalid = state.invalidFields,
            onChange = { onEvent(AnagraficaEvent.DomicileChanged(it)) },
        )
    }
    ContactsSection(state, onEvent)
    KoradestTextField(
        value = state.notes,
        onValueChange = { onEvent(AnagraficaEvent.NotesChanged(it)) },
        label = stringResource(R.string.anagrafica_notes),
        singleLine = false,
    )
    ExpressiveButton(
        onClick = { onEvent(AnagraficaEvent.Save) },
        enabled = !state.saving,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) { Text(stringResource(R.string.anagrafica_save)) }
}

@Composable
private fun IdentitySection(state: AnagraficaUiState, onEvent: (AnagraficaEvent) -> Unit) {
    val identity = state.identity
    val invalid = state.invalidFields
    val update = { value: Identity -> onEvent(AnagraficaEvent.IdentityChanged(value)) }
    val invalidText = stringResource(R.string.anagrafica_error_invalid)
    HelpHeader(stringResource(R.string.anagrafica_identity), HelpText(stringResource(R.string.anagrafica_identity), stringResource(R.string.anagrafica_identity_help_body), stringResource(R.string.anagrafica_identity_help_why)))
    KoradestTextField(
        value = identity.firstName,
        onValueChange = { update(identity.copy(firstName = it)) },
        label = stringResource(R.string.anagrafica_first_name),
        errorMessage = invalidText.takeIf { "firstName" in invalid },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    KoradestTextField(
        value = identity.lastName,
        onValueChange = { update(identity.copy(lastName = it)) },
        label = stringResource(R.string.anagrafica_last_name),
        errorMessage = invalidText.takeIf { "lastName" in invalid },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    ChoiceField(
        value = identity.sex,
        options = listOf(null, Sex.FEMALE, Sex.MALE),
        optionLabel = { stringResource(sexLabel(it)) },
        onSelect = { update(identity.copy(sex = it)) },
        label = stringResource(R.string.anagrafica_sex),
    )
    DateField(
        value = identity.birthDate,
        onValueChange = { update(identity.copy(birthDate = it)) },
        label = stringResource(R.string.anagrafica_birth_date),
        errorMessage = invalidText.takeIf { "birthDate" in invalid },
    )
    KoradestTextField(
        value = identity.birthPlace,
        onValueChange = { update(identity.copy(birthPlace = it)) },
        label = stringResource(R.string.anagrafica_birth_place),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    KoradestTextField(
        value = identity.birthProvince,
        onValueChange = { update(identity.copy(birthProvince = it.uppercase().filter(Char::isLetter).take(2))) },
        label = stringResource(R.string.anagrafica_birth_province),
        errorMessage = invalidText.takeIf { "birthProvince" in invalid },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
    )
    KoradestTextField(
        value = identity.fiscalCode,
        onValueChange = { update(identity.copy(fiscalCode = it.uppercase().filter(Char::isLetterOrDigit).take(16))) },
        label = stringResource(R.string.anagrafica_fiscal_code),
        supportingText = stringResource(R.string.anagrafica_fiscal_code_hint),
        errorMessage = stringResource(R.string.anagrafica_error_fiscal_code).takeIf { "fiscalCode" in invalid },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
    )
    KoradestTextField(
        value = identity.citizenship,
        onValueChange = { update(identity.copy(citizenship = it)) },
        label = stringResource(R.string.anagrafica_citizenship),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    ChoiceField(
        value = identity.maritalStatus,
        options = listOf(null) + MaritalStatus.entries,
        optionLabel = { stringResource(maritalLabel(it)) },
        onSelect = { update(identity.copy(maritalStatus = it)) },
        label = stringResource(R.string.anagrafica_marital_status),
    )
}

@Composable
private fun AddressSection(
    title: String,
    value: Address,
    invalidPrefix: String,
    invalid: Set<String>,
    onChange: (Address) -> Unit,
) {
    val invalidText = stringResource(R.string.anagrafica_error_invalid)
    SectionHeader(title)
    KoradestTextField(
        value = value.street,
        onValueChange = { onChange(value.copy(street = it)) },
        label = stringResource(R.string.anagrafica_street),
        errorMessage = invalidText.takeIf { "$invalidPrefix.street" in invalid },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    KoradestTextField(
        value = value.streetNumber,
        onValueChange = { onChange(value.copy(streetNumber = it.take(10))) },
        label = stringResource(R.string.anagrafica_street_number),
    )
    KoradestTextField(
        value = value.postalCode,
        onValueChange = { onChange(value.copy(postalCode = it.filter(Char::isDigit).take(5))) },
        label = stringResource(R.string.anagrafica_postal_code),
        errorMessage = invalidText.takeIf { "$invalidPrefix.postalCode" in invalid },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    KoradestTextField(
        value = value.city,
        onValueChange = { onChange(value.copy(city = it)) },
        label = stringResource(R.string.anagrafica_city),
        errorMessage = invalidText.takeIf { "$invalidPrefix.city" in invalid },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    KoradestTextField(
        value = value.province,
        onValueChange = { onChange(value.copy(province = it.uppercase().filter(Char::isLetter).take(2))) },
        label = stringResource(R.string.anagrafica_province),
        errorMessage = invalidText.takeIf { "$invalidPrefix.province" in invalid },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
    )
}

@Composable
private fun ContactsSection(state: AnagraficaUiState, onEvent: (AnagraficaEvent) -> Unit) {
    val contacts = state.contacts
    val invalid = state.invalidFields
    val invalidText = stringResource(R.string.anagrafica_error_invalid)
    val update = { value: Contacts -> onEvent(AnagraficaEvent.ContactsChanged(value)) }
    HelpHeader(stringResource(R.string.anagrafica_contacts), HelpText(stringResource(R.string.anagrafica_contacts), stringResource(R.string.anagrafica_contacts_help_body), stringResource(R.string.anagrafica_contacts_help_why)))
    KoradestTextField(
        value = contacts.email,
        onValueChange = { update(contacts.copy(email = it.trim())) },
        label = stringResource(R.string.anagrafica_email),
        errorMessage = invalidText.takeIf { "email" in invalid },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
    )
    KoradestTextField(
        value = contacts.certifiedEmail,
        onValueChange = { update(contacts.copy(certifiedEmail = it.trim())) },
        label = stringResource(R.string.anagrafica_pec),
        errorMessage = invalidText.takeIf { "certifiedEmail" in invalid },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
    )
    KoradestTextField(
        value = contacts.mobile,
        onValueChange = { update(contacts.copy(mobile = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16))) },
        label = stringResource(R.string.anagrafica_mobile),
        errorMessage = invalidText.takeIf { "mobile" in invalid },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
    )
    KoradestTextField(
        value = contacts.landline,
        onValueChange = { update(contacts.copy(landline = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16))) },
        label = stringResource(R.string.anagrafica_landline),
        errorMessage = invalidText.takeIf { "landline" in invalid },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
    )
}

@StringRes
private fun sexLabel(value: Sex?): Int = when (value) {
    null -> R.string.anagrafica_not_specified
    Sex.FEMALE -> R.string.anagrafica_sex_female
    Sex.MALE -> R.string.anagrafica_sex_male
}

@StringRes
private fun maritalLabel(value: MaritalStatus?): Int = when (value) {
    null -> R.string.anagrafica_not_specified
    MaritalStatus.SINGLE -> R.string.anagrafica_marital_single
    MaritalStatus.MARRIED -> R.string.anagrafica_marital_married
    MaritalStatus.CIVIL_UNION -> R.string.anagrafica_marital_civil_union
    MaritalStatus.COHABITING -> R.string.anagrafica_marital_cohabiting
    MaritalStatus.SEPARATED -> R.string.anagrafica_marital_separated
    MaritalStatus.DIVORCED -> R.string.anagrafica_marital_divorced
    MaritalStatus.WIDOWED -> R.string.anagrafica_marital_widowed
}
