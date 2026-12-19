package com.nunziotech.koradest.feature.noipa.contracts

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
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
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
import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.ui.AdaptivePair
import com.nunziotech.koradest.feature.noipa.ui.DetailCard
import com.nunziotech.koradest.feature.noipa.ui.ResponsiveDetailContainer
import java.time.temporal.ChronoUnit

@Composable
internal fun ContractDetailScreen(
    contract: SchoolContract,
    detail: ContractDetail?,
    state: NoipaUiState,
    snackbar: SnackbarHostState,
    onEvent: (NoipaEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val start = detail?.startDate ?: contract.start
    val end = detail?.endDate ?: contract.end
    val days = (ChronoUnit.DAYS.between(start, end) + 1).coerceAtLeast(1L).toInt()
    val title = detail?.contractType?.takeIf { it.isNotBlank() }
        ?: contract.kind.ifBlank { stringResource(R.string.noipa_contract) }
    ScreenScaffold(
        title = stringResource(R.string.noipa_contract_detail_title),
        modifier = modifier,
        onBack = { onEvent(NoipaEvent.ContractSelected(null)) },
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
                        label = title,
                        value = stringResource(R.string.noipa_period, shortDate(start), shortDate(end)),
                        colors = Gradients.Berry,
                        icon = Icons.Filled.School,
                        supporting = listOf(
                            pluralStringResource(R.plurals.noipa_days, days, days),
                            detail?.processingStatus?.takeIf { it.isNotBlank() } ?: contract.status,
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                    )
                }
                if (state.detailLoading) {
                    item(key = "loading") { ExpressiveLinearProgress(modifier = Modifier.fillMaxWidth()) }
                }
                item(key = "contract-info") {
                    val primaryCard: @Composable () -> Unit = {
                        DetailCard(
                            title = stringResource(R.string.noipa_contract_data_title),
                            rows = listOf(
                                R.string.noipa_contract_code to detail?.contractCode.orEmpty(),
                                R.string.noipa_school_code to contract.schoolCode,
                                R.string.noipa_contract_sidi to detail?.sidiServiceCode.orEmpty(),
                                R.string.noipa_status to (detail?.processingStatus?.takeIf { it.isNotBlank() } ?: contract.status),
                                R.string.noipa_contract_date to detail?.contractDate?.let(::shortDate).orEmpty(),
                                R.string.noipa_contract_protocol to detail?.protocolNumber.orEmpty(),
                            ),
                        )
                    }
                    val scheduleCard: @Composable () -> Unit = {
                        DetailCard(
                            title = stringResource(R.string.noipa_weekly_hours),
                            rows = listOf(
                                R.string.noipa_weekly_hours to contract.weeklyHours,
                                R.string.noipa_contract_actual_hours to detail?.actualHours.orEmpty(),
                                R.string.noipa_contract_ordinary_chair to detail?.ordinaryChairHours.orEmpty(),
                                R.string.noipa_contract_extra_chair to detail?.extraChairHours.orEmpty(),
                                R.string.noipa_contract_support to detail?.supportFlag.orEmpty(),
                                R.string.noipa_contract_termination to detail?.termination.orEmpty(),
                                R.string.noipa_contract_vacation_days to detail?.vacationDays.orEmpty(),
                                R.string.noipa_contract_sado to detail?.sadoPayment.orEmpty(),
                            ),
                        )
                    }
                    AdaptivePair(isWide = isWide, first = primaryCard, second = scheduleCard)
                }
                if (detail != null && detail.installments.isNotEmpty()) {
                    item(key = "contract-installments") {
                        SurfaceCard {
                            Column(
                                modifier = Modifier.padding(Spacing.S),
                                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            ) {
                                Text(
                                    text = stringResource(R.string.noipa_contract_installments_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                detail.installments.forEach { item ->
                                    val period = listOf(item.periodStart, item.periodEnd)
                                        .filter { it.isNotBlank() }.joinToString(" - ")
                                    val label = listOf(item.installment, period)
                                        .filter { it.isNotBlank() }.joinToString(" · ")
                                    LabelValue(label = label, value = item.grossLabel)
                                }
                            }
                        }
                    }
                }
                if (detail != null && detail.vsgEntries.isNotEmpty()) {
                    item(key = "contract-vsg") {
                        SurfaceCard {
                            Column(
                                modifier = Modifier.padding(Spacing.S),
                                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            ) {
                                Text(
                                    text = stringResource(R.string.noipa_contract_vsg_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                detail.vsgEntries.forEach { entry ->
                                    val period = listOf(entry.periodStart, entry.periodEnd)
                                        .filter { it.isNotBlank() }.joinToString(" - ")
                                    LabelValue(label = entry.description, value = period)
                                }
                            }
                        }
                    }
                }
                if (detail == null && !state.detailLoading) {
                    item(key = "missing") { Explanation(stringResource(R.string.noipa_contract_detail_missing)) }
                    item(key = "reload") {
                        ExpressiveButton(
                            onClick = { onEvent(NoipaEvent.ContractSelected(contract.detailId)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                        ) { Text(stringResource(R.string.noipa_update)) }
                    }
                }
            }
        }
    }
}
