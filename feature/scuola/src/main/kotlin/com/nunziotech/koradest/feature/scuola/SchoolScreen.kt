package com.nunziotech.koradest.feature.scuola

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.StaffCategory

@Composable
fun SchoolRoute(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: SchoolViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SchoolScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun SchoolScreen(
    state: SchoolUiState,
    onEvent: (SchoolEvent) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.school_saved)
    val failureMessage = state.failure?.message()
    LaunchedEffect(state.saved) {
        if (state.saved) {
            snackbar.showSnackbar(savedMessage)
            onEvent(SchoolEvent.FeedbackShown)
        }
    }
    LaunchedEffect(state.failure) {
        if (failureMessage != null) {
            snackbar.showSnackbar(failureMessage)
            onEvent(SchoolEvent.FeedbackShown)
        }
    }
    ScreenScaffold(
        title = stringResource(R.string.school_title),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                SchoolFormContent(state = state, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun SchoolFormContent(state: SchoolUiState, onEvent: (SchoolEvent) -> Unit) {
    val form = state.form
    val update = { changed: SchoolForm -> onEvent(SchoolEvent.FormChanged(changed)) }
    val invalid = state.invalidFields
    val required = stringResource(R.string.school_error_required)
    Column(
        modifier = Modifier
            .widthIn(max = Dimensions.ContentMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        KoradestTextField(
            value = form.schoolName,
            onValueChange = { update(form.copy(schoolName = it)) },
            label = stringResource(R.string.school_name),
            errorMessage = required.takeIf { "schoolName" in invalid },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        KoradestTextField(
            value = form.mechanographicCode,
            onValueChange = { update(form.copy(mechanographicCode = it.uppercase().filter(Char::isLetterOrDigit).take(10))) },
            label = stringResource(R.string.school_code),
            supportingText = stringResource(R.string.school_code_hint),
            errorMessage = stringResource(R.string.school_error_code).takeIf { "mechanographicCode" in invalid },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
        KoradestTextField(
            value = form.city,
            onValueChange = { update(form.copy(city = it)) },
            label = stringResource(R.string.school_city),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        KoradestTextField(
            value = form.province,
            onValueChange = { update(form.copy(province = it.uppercase().filter(Char::isLetter).take(2))) },
            label = stringResource(R.string.school_province),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
        ChoiceField(
            value = form.staffCategory,
            options = StaffCategory.entries,
            optionLabel = { stringResource(it.labelRes()) },
            onSelect = { update(form.copy(staffCategory = it)) },
            label = stringResource(R.string.school_staff_category),
        )
        KoradestTextField(
            value = form.role,
            onValueChange = { update(form.copy(role = it)) },
            label = stringResource(R.string.school_role),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        ChoiceField(
            value = form.contractType,
            options = ContractType.entries,
            optionLabel = { stringResource(it.labelRes()) },
            onSelect = { update(form.copy(contractType = it)) },
            label = stringResource(R.string.school_contract_type),
        )
        DateField(
            value = form.serviceStart,
            onValueChange = { update(form.copy(serviceStart = it)) },
            label = stringResource(R.string.school_service_start),
            errorMessage = required.takeIf { "serviceStart" in invalid },
        )
        DateField(
            value = form.contractEnd,
            onValueChange = { update(form.copy(contractEnd = it)) },
            label = stringResource(R.string.school_contract_end),
            supportingText = stringResource(R.string.school_contract_end_hint),
            errorMessage = stringResource(R.string.school_error_contract_end).takeIf { "contractEnd" in invalid },
        )
        KoradestTextField(
            value = form.weeklyHours,
            onValueChange = { update(form.copy(weeklyHours = it.filter(Char::isDigit).take(2))) },
            label = stringResource(R.string.school_weekly_hours),
            errorMessage = stringResource(R.string.school_error_hours).takeIf { "weeklyHours" in invalid },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        KoradestTextField(
            value = form.campus,
            onValueChange = { update(form.copy(campus = it)) },
            label = stringResource(R.string.school_campus),
        )
        KoradestTextField(
            value = form.serviceProtocol,
            onValueChange = { update(form.copy(serviceProtocol = it)) },
            label = stringResource(R.string.school_protocol),
        )
        KoradestTextField(
            value = form.notes,
            onValueChange = { update(form.copy(notes = it)) },
            label = stringResource(R.string.school_notes),
            singleLine = false,
        )
        Button(
            onClick = { onEvent(SchoolEvent.Save) },
            enabled = !state.saving,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimensions.MinTouchTarget),
        ) {
            if (state.saving) {
                CircularProgressIndicator(modifier = Modifier.padding(end = Spacing.Xs))
            }
            Text(stringResource(R.string.school_save))
        }
    }
}

private fun StaffCategory.labelRes(): Int = when (this) {
    StaffCategory.ATA -> R.string.school_category_ata
    StaffCategory.TEACHER -> R.string.school_category_teacher
}

private fun ContractType.labelRes(): Int = when (this) {
    ContractType.PERMANENT -> R.string.school_contract_permanent
    ContractType.FIXED_TERM_UNTIL_30_JUNE -> R.string.school_contract_june
    ContractType.FIXED_TERM_UNTIL_31_AUGUST -> R.string.school_contract_august
    ContractType.SHORT_SUBSTITUTION -> R.string.school_contract_substitution
}
