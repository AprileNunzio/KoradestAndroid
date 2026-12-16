package com.nunziotech.koradest.feature.noipa.support

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.IconBadge
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.model.NoipaNewsItem
import com.nunziotech.koradest.core.model.NoipaSupportRequest
import com.nunziotech.koradest.core.model.NoipaSupportTaxonomy
import com.nunziotech.koradest.core.model.NoipaTaxonomyOption
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.ui.formatAmount

@Composable
internal fun SupportRequestsCard(
    requests: List<NoipaSupportRequest>,
    modifier: Modifier = Modifier,
    taxonomy: NoipaSupportTaxonomy = NoipaSupportTaxonomy(),
    hidden: Boolean = false,
) {
    if (requests.isEmpty() && taxonomy.requestTypes.isEmpty() && taxonomy.administrations.isEmpty()) return
    val allLabel = stringResource(R.string.noipa_support_filter_all)
    val typeOptions = remember(requests, taxonomy.requestTypes) {
        val inferred = requests.mapNotNull { req ->
            req.typeCode.takeIf { it.isNotBlank() }?.let { NoipaTaxonomyOption(it, it) }
        }
        (taxonomy.requestTypes + inferred).distinctBy { it.label.lowercase() }
    }
    val adminOptions = remember(requests, taxonomy.administrations) {
        val inferred = requests.mapNotNull { req ->
            val value = req.administrationCode.ifBlank { req.area }
            value.takeIf { it.isNotBlank() }?.let { NoipaTaxonomyOption(it, it) }
        }
        (taxonomy.administrations + inferred).distinctBy { it.label.lowercase() }
    }
    var selectedType by rememberSaveable { mutableStateOf("") }
    var selectedAdmin by rememberSaveable { mutableStateOf("") }
    val filtered = remember(requests, selectedType, selectedAdmin) {
        requests.filter { req ->
            val typeOk = selectedType.isBlank() ||
                req.typeCode.equals(selectedType, ignoreCase = true) ||
                req.topic.contains(selectedType, ignoreCase = true)
            val adminOk = selectedAdmin.isBlank() ||
                req.administrationCode.equals(selectedAdmin, ignoreCase = true) ||
                req.area.contains(selectedAdmin, ignoreCase = true)
            typeOk && adminOk
        }
    }

    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.SupportAgent, Accent.SECONDARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.noipa_support_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.noipa_support_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (typeOptions.isNotEmpty() && requests.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.noipa_support_filter_type),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ChoiceChips(
                    options = listOf("") + typeOptions.map { it.label },
                    selected = selectedType,
                    label = { it.ifBlank { allLabel } },
                    onSelected = { selectedType = it },
                )
            }
            if (adminOptions.isNotEmpty() && requests.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.noipa_support_filter_admin),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ChoiceChips(
                    options = listOf("") + adminOptions.map { it.label },
                    selected = selectedAdmin,
                    label = { it.ifBlank { allLabel } },
                    onSelected = { selectedAdmin = it },
                )
            }
            if (requests.isEmpty()) {
                Text(
                    text = stringResource(R.string.noipa_support_taxonomy_ready),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (filtered.isEmpty()) {
                Text(
                    text = stringResource(R.string.noipa_support_filter_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                filtered.take(MaxDisplayedRequests).forEachIndexed { index, request ->
                    if (index > 0) HorizontalDivider()
                    SupportRequestItem(request = request, hidden = hidden)
                }
            }
        }
    }
}

@Composable
private fun SupportRequestItem(
    request: NoipaSupportRequest,
    hidden: Boolean,
) {
    val itemTitle = request.topic.ifBlank { request.insuranceCompany.ifBlank { request.protocol } }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        if (isLargeFontScale()) {
            Text(
                text = itemTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (request.status.isNotBlank()) {
                Pill(request.status, Accent.SECONDARY)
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
                if (request.status.isNotBlank()) {
                    Pill(request.status, Accent.SECONDARY)
                }
            }
        }
        if (request.protocol.isNotBlank()) {
            LabelValue(stringResource(R.string.noipa_contract_protocol), request.protocol)
        }
        if (request.date.isNotBlank()) {
            LabelValue(stringResource(R.string.noipa_support_date), request.date)
        }
        if (request.typeCode.isNotBlank()) {
            LabelValue(stringResource(R.string.noipa_support_type), request.typeCode)
        }
        if (request.area.isNotBlank()) {
            LabelValue(stringResource(R.string.noipa_support_area), request.area)
        }
        if (request.insuranceCompany.isNotBlank()) {
            LabelValue(stringResource(R.string.noipa_delegation_provider), request.insuranceCompany)
        }
        if (request.insuranceContractCode.isNotBlank()) {
            LabelValue(stringResource(R.string.noipa_contract_code), request.insuranceContractCode)
        }
        if (request.insuranceAmountCents > 0L) {
            LabelValue(stringResource(R.string.noipa_delegation_amount), formatAmount(request.insuranceAmountCents, hidden))
        }
        if (request.ibanMasked.isNotBlank()) {
            LabelValue(stringResource(R.string.noipa_collecting_iban), request.ibanMasked)
        }
        if (request.summary.isNotBlank()) {
            Text(
                text = request.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun NoipaNewsCard(
    items: List<NoipaNewsItem>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.Campaign, Accent.TERTIARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.noipa_news_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.noipa_news_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items.take(MaxDisplayedNews).forEachIndexed { index, news ->
                if (index > 0) HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text(
                        text = news.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (news.date.isNotBlank()) {
                        Text(
                            text = news.date,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (news.summary.isNotBlank()) {
                        Text(
                            text = news.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private const val MaxDisplayedRequests = 12
private const val MaxDisplayedNews = 3
