package com.nunziotech.koradest.feature.noipa.payroll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.feature.noipa.R

@Composable
internal fun SchoolPayrollRoute(viewModel: SchoolPayrollViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SchoolPayrollSectionView(state = state, onEvent = viewModel::onEvent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SchoolPayrollSectionView(state: SchoolPayrollUiState, onEvent: (SchoolPayrollEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            SchoolPayrollSection.entries.forEach { section ->
                FilterChip(
                    selected = section == state.section,
                    onClick = { onEvent(SchoolPayrollEvent.SectionSelected(section)) },
                    label = { Text(stringResource(section.label())) },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            state.years.forEach { year ->
                FilterChip(
                    selected = year == state.year,
                    onClick = { onEvent(SchoolPayrollEvent.YearSelected(year)) },
                    label = { Text(year.toString()) },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                )
            }
        }
        val rows = state.rows
        when {
            state.loading -> CircularProgressIndicator()
            rows == null -> Text(
                text = state.failure?.message() ?: stringResource(R.string.noipa_payroll_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
            rows.isEmpty() -> Text(stringResource(R.string.noipa_payroll_empty), style = MaterialTheme.typography.bodyMedium)
            else -> rows.forEach { SchoolPayrollRowCard(it) }
        }
    }
}

@Composable
private fun SchoolPayrollRowCard(row: SchoolPayrollRow) {
    val visible = row.cells.filter { it.isNotBlank() }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            visible.firstOrNull()?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            visible.drop(1).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
