package com.nunziotech.koradest.feature.servizi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.scoring.AtaProfile

@Composable
fun ServiziRoute(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: ServiziViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ServiziScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun ServiziScreen(
    state: ServiziUiState,
    onEvent: (ServiziEvent) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val failureMessage = state.failure?.message()
    LaunchedEffect(state.failure) {
        if (failureMessage != null) {
            snackbar.showSnackbar(failureMessage)
            onEvent(ServiziEvent.FeedbackShown)
        }
    }
    ScreenScaffold(
        title = stringResource(R.string.servizi_title),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                ServiziContent(state, onEvent)
            }
        }
    }
}

@Composable
private fun ServiziContent(state: ServiziUiState, onEvent: (ServiziEvent) -> Unit) {
    var dialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .widthIn(max = Dimensions.ContentMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        ChoiceField(
            value = state.scoring.target,
            options = AtaProfile.entries,
            optionLabel = { stringResource(it.labelRes()) },
            onSelect = { onEvent(ServiziEvent.TargetChanged(it)) },
            label = stringResource(R.string.servizi_target),
        )
        state.result?.let { result ->
            KpiCard(
                label = stringResource(R.string.servizi_total),
                value = PointsFormatter.format(result.totalMilli),
                supporting = stringResource(
                    R.string.servizi_total_split,
                    PointsFormatter.format(result.cultureMilli),
                    PointsFormatter.format(result.serviceMilli),
                ),
            )
        }
        SectionHeader(stringResource(R.string.servizi_culture))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Top) {
            KoradestTextField(
                value = state.gradeText,
                onValueChange = { onEvent(ServiziEvent.GradeTextChanged(it)) },
                label = stringResource(R.string.servizi_grade),
                modifier = Modifier.weight(1f),
                errorMessage = stringResource(R.string.servizi_error_invalid).takeIf { state.gradeInvalid },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            ChoiceField(
                value = state.gradeScale,
                options = ServiziUiState.Scales,
                optionLabel = { stringResource(R.string.servizi_scale, it) },
                onSelect = { onEvent(ServiziEvent.GradeScaleChanged(it)) },
                label = stringResource(R.string.servizi_grade_scale),
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedButton(onClick = { onEvent(ServiziEvent.SaveGrade) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.servizi_save_grade))
        }
        Text(stringResource(R.string.servizi_grade_hint), style = MaterialTheme.typography.bodySmall)
        state.applicableCulture.forEach { item ->
            val checked = item in state.scoring.culture
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = checked, onCheckedChange = { onEvent(ServiziEvent.CultureToggled(item)) })
                Text(stringResource(item.labelRes()), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
        SectionHeader(stringResource(R.string.servizi_services))
        Button(onClick = { dialog = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(stringResource(R.string.servizi_add_service))
        }
        if (state.scoring.services.isEmpty()) {
            Text(stringResource(R.string.servizi_empty), style = MaterialTheme.typography.bodyMedium)
        }
        state.scoring.services.sortedByDescending { it.start }.forEach { service ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = service.schoolName.ifBlank { stringResource(service.kind.labelRes()) },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "${service.start} → ${service.end} · ${stringResource(service.kind.labelRes())} · ${stringResource(service.sector.labelRes())}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = { onEvent(ServiziEvent.RemoveService(service.id)) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.servizi_remove))
                }
            }
        }
        state.result?.let { result ->
            if (result.years.isNotEmpty()) SectionHeader(stringResource(R.string.servizi_by_year))
            result.years.forEach { year ->
                val months = result.services.filter { it.schoolYear == year.schoolYear }.sumOf { it.months }
                Text(
                    text = stringResource(
                        R.string.servizi_year_line,
                        year.schoolYear,
                        year.schoolYear + 1,
                        PointsFormatter.format(year.milli),
                    ) + " · " + pluralStringResource(R.plurals.servizi_months, months, months) +
                        if (year.capped) " · " + stringResource(R.string.servizi_capped) else "",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (result.discardedOverlapDays > 0) {
                Text(
                    pluralStringResource(R.plurals.servizi_overlap, result.discardedOverlapDays, result.discardedOverlapDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        SectionHeader(stringResource(R.string.servizi_what_if))
        ChoiceField(
            value = state.whatIfMonths,
            options = ServiziUiState.WhatIfOptions,
            optionLabel = { if (it == 0) stringResource(R.string.servizi_what_if_none) else pluralStringResource(R.plurals.servizi_months, it, it) },
            onSelect = { onEvent(ServiziEvent.WhatIfMonthsChanged(it)) },
            label = stringResource(R.string.servizi_what_if_label),
        )
        state.whatIf?.let { whatIf ->
            Text(
                text = stringResource(
                    R.string.servizi_what_if_result,
                    PointsFormatter.format(whatIf.after.totalMilli),
                    PointsFormatter.format(whatIf.deltaMilli),
                ),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        SectionHeader(stringResource(R.string.servizi_sources))
        state.rules?.let { Text(stringResource(R.string.servizi_rules_source, it.reference), style = MaterialTheme.typography.bodySmall) }
        Text(stringResource(R.string.servizi_first_band_note), style = MaterialTheme.typography.bodySmall)
        state.catalog?.let {
            Text(
                stringResource(
                    R.string.servizi_catalog_source,
                    it.publisher,
                    it.schoolYear,
                    pluralStringResource(R.plurals.servizi_sites, it.records, it.records),
                    it.license,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    if (dialog) {
        ServiceDialog(
            target = state.scoring.target,
            query = state.schoolQuery,
            results = state.schoolResults,
            onQueryChange = { onEvent(ServiziEvent.SchoolQueryChanged(it)) },
            onDismiss = { dialog = false },
            onConfirm = {
                onEvent(ServiziEvent.AddService(it))
                dialog = false
            },
        )
    }
}
