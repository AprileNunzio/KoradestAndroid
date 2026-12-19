package com.nunziotech.koradest.feature.noipa

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.PayslipLineExplainer
import com.nunziotech.koradest.core.domain.calc.PayslipLineTopic
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.PayslipLine

@Composable
internal fun PayslipLineExplainDialog(
    line: PayslipLine,
    type: MovementType,
    hidden: Boolean,
    onDismiss: () -> Unit,
) {
    val topic = PayslipLineExplainer.classify(line.description)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(line.description, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                if (hidden) {
                    Text(HiddenAmount, style = MaterialTheme.typography.titleLarge)
                } else {
                    AmountText(cents = line.amountCents, type = type, style = MaterialTheme.typography.titleLarge)
                }
                if (line.code.isNotBlank()) {
                    Text(
                        text = "Cod. ${line.code}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(topic.explanationRes()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            ExpressiveTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.noipa_line_close))
            }
        },
    )
}

@StringRes
private fun PayslipLineTopic.explanationRes(): Int = when (this) {
    PayslipLineTopic.BASE_PAY -> R.string.noipa_line_topic_base_pay
    PayslipLineTopic.IIS -> R.string.noipa_line_topic_iis
    PayslipLineTopic.RPD -> R.string.noipa_line_topic_rpd
    PayslipLineTopic.CIA -> R.string.noipa_line_topic_cia
    PayslipLineTopic.CONTRACT_VACANCY -> R.string.noipa_line_topic_vacancy
    PayslipLineTopic.THIRTEENTH_MONTH -> R.string.noipa_line_topic_13th
    PayslipLineTopic.ARREARS_OR_ADJUSTMENT -> R.string.noipa_line_topic_arrears
    PayslipLineTopic.SOCIAL_SECURITY -> R.string.noipa_line_topic_social
    PayslipLineTopic.CREDIT_FUND -> R.string.noipa_line_topic_credit
    PayslipLineTopic.IRPEF -> R.string.noipa_line_topic_irpef
    PayslipLineTopic.REGIONAL_SURTAX -> R.string.noipa_line_topic_regional
    PayslipLineTopic.MUNICIPAL_SURTAX -> R.string.noipa_line_topic_municipal
    PayslipLineTopic.TAX_CREDIT_OR_BONUS -> R.string.noipa_line_topic_credit_bonus
    PayslipLineTopic.LOAN -> R.string.noipa_line_topic_loan
    PayslipLineTopic.UNION_FEE -> R.string.noipa_line_topic_union
    PayslipLineTopic.ESPERO_FUND -> R.string.noipa_line_topic_espero
    PayslipLineTopic.TFR_TFS -> R.string.noipa_line_topic_tfr
    PayslipLineTopic.GENERIC -> R.string.noipa_line_topic_generic
}
