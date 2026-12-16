package com.nunziotech.koradest.feature.noipa.delegations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.IconBadge
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.model.NoipaCollectingContract
import com.nunziotech.koradest.core.model.NoipaDelegationItem
import com.nunziotech.koradest.core.model.NoipaFiscalYearInfo
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.ui.formatAmount

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FiscalYearBadgeCard(
    info: NoipaFiscalYearInfo,
    modifier: Modifier = Modifier,
) {
    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.CalendarToday, Accent.PRIMARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.noipa_fiscal_year_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.noipa_fiscal_year_current, info.fiscalYear),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Pill(info.fiscalYear.toString(), Accent.PRIMARY)
            }
            if (info.availableYears.size > 1) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    info.availableYears.forEach { year ->
                        Pill(year.toString(), if (year == info.fiscalYear) Accent.PRIMARY else Accent.NEUTRAL)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DelegationsCard(
    delegations: List<NoipaDelegationItem>,
    hidden: Boolean,
    modifier: Modifier = Modifier,
) {
    if (delegations.isEmpty()) return
    val largeFont = isLargeFontScale()
    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.AssignmentInd, Accent.TERTIARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.noipa_delegations_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.noipa_delegations_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            delegations.take(MaxDisplayedDelegations).forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    val itemTitle = item.provider.ifBlank { item.code }
                    if (largeFont) {
                        Text(
                            text = itemTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (item.category.isNotBlank()) {
                            Pill(item.category, Accent.TERTIARY)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = itemTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (item.category.isNotBlank()) {
                                Pill(item.category, Accent.TERTIARY)
                            }
                        }
                    }
                    if (item.amountCents != 0L) {
                        LabelValue(
                            stringResource(R.string.noipa_delegation_amount),
                            formatAmount(item.amountCents, hidden),
                        )
                    }
                    if (item.code.isNotBlank() && item.code != item.provider) {
                        LabelValue(stringResource(R.string.noipa_delegation_code), item.code)
                    }
                    if (item.contractCode.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_contract_code), item.contractCode)
                    }
                    if (item.status.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_status), item.status)
                    }
                    if (item.startDate.isNotBlank() || item.endDate.isNotBlank()) {
                        val range = listOf(item.startDate, item.endDate).filter { it.isNotBlank() }.joinToString(" – ")
                        LabelValue(stringResource(R.string.noipa_delegation_validity), range)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollectingContractsCard(
    contracts: List<NoipaCollectingContract>,
    modifier: Modifier = Modifier,
) {
    if (contracts.isEmpty()) return
    val largeFont = isLargeFontScale()
    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.AccountBalance, Accent.SECONDARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.noipa_collecting_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.noipa_collecting_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            contracts.take(MaxDisplayedContracts).forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    val contractTitle = item.administration.ifBlank {
                        item.contractDescription.ifBlank { stringResource(R.string.noipa_contract) }
                    }
                    if (largeFont) {
                        Text(
                            text = contractTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (item.status.isNotBlank()) {
                            Pill(item.status, Accent.SECONDARY)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = contractTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (item.status.isNotBlank()) {
                                Pill(item.status, Accent.SECONDARY)
                            }
                        }
                    }
                    if (item.qualification.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_field_qualification), item.qualification)
                    }
                    if (item.contractDescription.isNotBlank() && item.contractDescription != item.administration) {
                        LabelValue(stringResource(R.string.noipa_field_contract), item.contractDescription)
                    }
                    if (item.paymentMode.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_collecting_mode), item.paymentMode)
                    }
                    if (item.bankName.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_collecting_bank), item.bankName)
                    }
                    if (item.ibanMasked.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_collecting_iban), item.ibanMasked)
                    }
                    if (item.startDate.isNotBlank() || item.endDate.isNotBlank()) {
                        val range = listOf(item.startDate, item.endDate).filter { it.isNotBlank() }.joinToString(" – ")
                        LabelValue(stringResource(R.string.noipa_delegation_validity), range)
                    }
                }
            }
        }
    }
}

private const val MaxDisplayedDelegations = 12
private const val MaxDisplayedContracts = 10
