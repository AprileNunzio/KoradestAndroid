package com.nunziotech.koradest.feature.noipa.payslips

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.feature.noipa.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OfficialPayslipMessagesCard(
    payslip: Payslip,
    loadingMessageId: String?,
    disabled: Boolean,
    onOpenMessagePdf: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!payslip.hasOfficialMessages) return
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
                    imageVector = Icons.Filled.MarkEmailUnread,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.noipa_payslip_official_messages_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = stringResource(R.string.noipa_payslip_official_messages_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (payslip.messageSummary.isNotBlank()) {
                HorizontalDivider()
                Text(
                    text = payslip.messageSummary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (payslip.messageIds.isNotEmpty()) {
                HorizontalDivider()
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    payslip.messageIds.forEachIndexed { index, messageId ->
                        val isLoading = loadingMessageId == messageId
                        val label = if (payslip.messageIds.size == 1) {
                            stringResource(R.string.noipa_payslip_open_message_pdf)
                        } else {
                            stringResource(R.string.noipa_payslip_open_message_pdf_indexed, index + 1)
                        }
                        ExpressiveButton(
                            onClick = { onOpenMessagePdf(messageId) },
                            enabled = !disabled && loadingMessageId == null,
                            modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                        ) {
                            if (isLoading) {
                                ExpressiveLoading(
                                    modifier = Modifier.padding(end = Spacing.Xs).size(16.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = Spacing.Xs),
                                )
                            }
                            Text(label)
                        }
                    }
                }
            }
        }
    }
}
