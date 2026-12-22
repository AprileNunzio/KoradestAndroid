package com.nunziotech.koradest.feature.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
internal fun IgnoredPaymentsSection(
    ignoredKeys: Set<String>,
    onEvent: (PrivacySettingsEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            text = stringResource(R.string.ignored_payments_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.Xxs),
        )
        if (ignoredKeys.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.M),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.ignored_payments_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val sorted = ignoredKeys.sorted()
            sorted.forEach { key ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.S, vertical = Spacing.Xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatIgnoredKeyLabel(key),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = formatIgnoredKeySubtitle(key),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ExpressiveTextButton(
                            onClick = { onEvent(PrivacySettingsEvent.RestorePendingItem(key)) },
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null)
                            Text(
                                text = stringResource(R.string.ignored_payments_restore),
                                modifier = Modifier.padding(start = Spacing.Xxs),
                            )
                        }
                    }
                }
            }
            if (sorted.size > 1) {
                ExpressiveOutlinedButton(
                    onClick = { onEvent(PrivacySettingsEvent.RestoreAllPendingItems) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Text(stringResource(R.string.ignored_payments_restore_all))
                }
            }
        }
    }
}

private fun formatIgnoredKeyLabel(key: String): String = when {
    key.startsWith("inst:") -> "Rata ${key.removePrefix("inst:")}"
    key.startsWith("slip:") -> "Cedolino ${key.removePrefix("slip:")}"
    key.startsWith("contract-est:") -> {
        val period = key.substringAfterLast(':')
        "Stima contratto $period"
    }
    key.startsWith("ann:") -> {
        val parts = key.removePrefix("ann:").split('|')
        "Pagamento previsto ${parts.getOrNull(0).orEmpty()}"
    }
    key.startsWith("pay:") -> {
        val parts = key.removePrefix("pay:").split('|')
        "Pagamento ${parts.getOrNull(0).orEmpty()}"
    }
    else -> key
}

private fun formatIgnoredKeySubtitle(key: String): String = when {
    key.startsWith("inst:") -> "Rata non ancora accreditata"
    key.startsWith("slip:") -> "Cedolino in attesa di accredito"
    key.startsWith("contract-est:") -> "Previsione da contratto scuola"
    key.startsWith("ann:") -> "Pagamento annunciato NoiPA"
    key.startsWith("pay:") -> "Pagamento singolo NoiPA"
    else -> "Voce ignorata"
}
