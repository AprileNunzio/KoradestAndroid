package com.nunziotech.koradest.feature.noipa.severance

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.SummaryCard
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.SeveranceFile
import com.nunziotech.koradest.core.model.SeveranceDetail
import com.nunziotech.koradest.core.model.SeverancePeriodLine
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.ui.AdaptivePair
import com.nunziotech.koradest.feature.noipa.ui.ResponsiveDetailContainer

@Composable
internal fun SeveranceDetailScreen(
    file: SeveranceFile,
    detail: SeveranceDetail?,
    state: NoipaUiState,
    snackbar: SnackbarHostState,
    onEvent: (NoipaEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(
        title = stringResource(R.string.noipa_severance_detail_title),
        modifier = modifier,
        onBack = { onEvent(NoipaEvent.SeveranceSelected(null)) },
        snackbarHostState = snackbar,
    ) { padding ->
        ResponsiveDetailContainer(modifier = Modifier.padding(padding)) { isWide ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                item(key = "summary") {
                    SummaryCard(
                        label = file.model.ifBlank { stringResource(R.string.noipa_severance_detail_title) },
                        value = stringResource(R.string.noipa_period, shortDate(file.start), shortDate(file.end)),
                        colors = Gradients.Forest,
                        icon = Icons.Filled.Savings,
                        supporting = file.details.joinToString(" · "),
                    )
                }
                if (state.detailLoading) {
                    item(key = "loading") { ExpressiveLinearProgress(modifier = Modifier.fillMaxWidth()) }
                }
                if (detail != null && detail.lines.isNotEmpty()) {
                    item(key = "monthly-title") {
                        Text(
                            text = stringResource(R.string.noipa_severance_monthly_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    val pairs = if (isWide) detail.lines.chunked(2) else detail.lines.map { listOf(it) }
                    items(pairs.size, key = { "tfr-row-$it" }) { index ->
                        val row = pairs[index]
                        if (row.size == 2) {
                            AdaptivePair(
                                isWide = true,
                                first = { SeveranceLineCard(row[0]) },
                                second = { SeveranceLineCard(row[1]) },
                            )
                        } else {
                            SeveranceLineCard(row[0])
                        }
                    }
                }
                if (detail == null && !state.detailLoading) {
                    item(key = "missing") { Explanation(stringResource(R.string.noipa_severance_detail_missing)) }
                    item(key = "reload") {
                        ExpressiveButton(
                            onClick = { onEvent(NoipaEvent.SeveranceSelected(file.detailId)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                        ) { Text(stringResource(R.string.noipa_update)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeveranceLineCard(line: SeverancePeriodLine) {
    SurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(text = line.period, style = MaterialTheme.typography.titleSmall)
            HorizontalDivider()
            if (line.hours.isNotBlank()) LabelValue(stringResource(R.string.noipa_severance_hours), line.hours)
            if (line.presence.isNotBlank()) LabelValue(stringResource(R.string.noipa_severance_presence), line.presence)
            if (line.basePay.isNotBlank()) LabelValue(stringResource(R.string.noipa_severance_base_pay), line.basePay)
            if (line.rpdCia.isNotBlank()) LabelValue(stringResource(R.string.noipa_severance_rpd_cia), line.rpdCia)
            if (line.otherAllowances.isNotBlank()) {
                LabelValue(stringResource(R.string.noipa_severance_other_allowances), line.otherAllowances)
            }
            if (line.thirteenthQuota.isNotBlank()) {
                LabelValue(stringResource(R.string.noipa_severance_thirteenth), line.thirteenthQuota)
            }
        }
    }
}
