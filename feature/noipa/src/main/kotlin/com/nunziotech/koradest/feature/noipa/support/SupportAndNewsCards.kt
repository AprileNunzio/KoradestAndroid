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
import com.nunziotech.koradest.core.model.NoipaNewsItem
import com.nunziotech.koradest.core.model.NoipaSupportRequest
import com.nunziotech.koradest.feature.noipa.R

@Composable
internal fun SupportRequestsCard(
    requests: List<NoipaSupportRequest>,
    modifier: Modifier = Modifier,
) {
    if (requests.isEmpty()) return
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
            requests.take(MaxDisplayedRequests).forEachIndexed { index, request ->
                if (index > 0) HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = request.topic.ifBlank { request.protocol },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        if (request.status.isNotBlank()) {
                            Pill(request.status, Accent.SECONDARY)
                        }
                    }
                    if (request.protocol.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_contract_protocol), request.protocol)
                    }
                    if (request.date.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_support_date), request.date)
                    }
                    if (request.area.isNotBlank()) {
                        LabelValue(stringResource(R.string.noipa_support_area), request.area)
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

private const val MaxDisplayedRequests = 8
private const val MaxDisplayedNews = 3
