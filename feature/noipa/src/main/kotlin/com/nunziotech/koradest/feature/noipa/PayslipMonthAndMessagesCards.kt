package com.nunziotech.koradest.feature.noipa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.feature.noipa.ui.formatAmount

@Composable
internal fun SameMonthPayslipsCard(
    current: Payslip,
    sameMonth: List<Payslip>,
    amountsHidden: Boolean,
    onSelectPayslip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sameMonth.size <= 1) return
    val totalNet = sameMonth.sumOf { it.netCents }
    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.noipa_same_month_title,
                            sameMonth.size,
                            sameMonth.size,
                            monthTitle(current.referenceMonth),
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.noipa_same_month_total, formatAmount(totalNet, amountsHidden)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            HorizontalDivider()
            sameMonth.forEach { item ->
                val selected = item.id == current.id
                val issueLabel = item.issueType.ifBlank { stringResource(R.string.noipa_payslip_default_issue) }
                val dateLabel = item.payableOn?.let(::shortDate) ?: item.producedOn?.let(::shortDate)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimensions.MinTouchTarget)
                        .clickable(enabled = !selected) { onSelectPayslip(item.id) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.Xs),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = issueLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                            if (dateLabel != null) {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = formatAmount(item.netCents, amountsHidden),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NoipaMessagesCard(
    linkedPayments: List<PaymentDetail>,
    pdfMessages: List<String>,
    modifier: Modifier = Modifier,
) {
    val reversalMessages = linkedPayments
        .filter { it.cancelled || it.reversalDate.isNotBlank() }
        .map { detail ->
            if (detail.reversalDate.isNotBlank()) {
                stringResource(R.string.noipa_message_reversal_date, detail.reversalDate)
            } else {
                stringResource(R.string.noipa_reversed_message)
            }
        }
    val reductionRows = linkedPayments
        .flatMap { it.reductions }
        .map { row -> row.filter { it.isNotBlank() }.joinToString(" · ") }
        .filter { it.isNotBlank() }
    val allMessages = (reversalMessages + reductionRows + pdfMessages).distinct()
    if (allMessages.isEmpty()) return

    val hasWarning = reversalMessages.isNotEmpty() || reductionRows.isNotEmpty()
    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (hasWarning) Icons.Filled.Warning else Icons.Filled.Info,
                    contentDescription = null,
                    tint = if (hasWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.noipa_messages_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = stringResource(R.string.noipa_messages_card_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            allMessages.forEach { message ->
                Text(
                    text = "• $message",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
