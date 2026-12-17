package com.nunziotech.koradest.feature.noipa.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.IconBadge
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.NoipaAccountSecurity
import com.nunziotech.koradest.feature.noipa.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountSecurityCard(
    security: NoipaAccountSecurity,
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
                IconBadge(Icons.Filled.Security, Accent.PRIMARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.noipa_security_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.noipa_security_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val pills = buildList {
                security.emailValidated?.let { valid ->
                    add(
                        stringResource(
                            if (valid) R.string.noipa_security_email_ok else R.string.noipa_security_email_missing,
                        ) to if (valid) Accent.PRIMARY else Accent.TERTIARY,
                    )
                }
                security.phoneValidated?.let { valid ->
                    add(
                        stringResource(
                            if (valid) R.string.noipa_security_phone_ok else R.string.noipa_security_phone_missing,
                        ) to if (valid) Accent.PRIMARY else Accent.TERTIARY,
                    )
                }
                security.otpEnabled?.let { active ->
                    add(
                        stringResource(
                            if (active) R.string.noipa_security_otp_ok else R.string.noipa_security_otp_off,
                        ) to if (active) Accent.SECONDARY else Accent.NEUTRAL,
                    )
                }
            }
            if (pills.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    pills.forEach { (label, accent) -> Pill(label, accent) }
                }
            }
            if (security.securityLevel.isNotBlank()) {
                LabelValue(stringResource(R.string.noipa_security_level), security.securityLevel)
            }
            if (security.lastLogin.isNotBlank()) {
                LabelValue(stringResource(R.string.noipa_security_last_login), security.lastLogin)
            }
            if (security.recentAccesses.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.noipa_security_recent_accesses),
                    style = MaterialTheme.typography.titleSmall,
                )
                security.recentAccesses.take(MaxDisplayedAccesses).forEach { event ->
                    val detail = listOf(event.channel, event.outcome, event.source)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    LabelValue(
                        label = event.timestamp.ifBlank { event.channel },
                        value = detail.ifBlank { event.timestamp },
                    )
                }
            }
        }
    }
}

private const val MaxDisplayedAccesses = 5
