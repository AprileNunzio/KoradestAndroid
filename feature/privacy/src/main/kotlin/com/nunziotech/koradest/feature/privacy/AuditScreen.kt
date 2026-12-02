package com.nunziotech.koradest.feature.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AuditAction
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun AuditRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: AuditViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val formatter = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()) }
    ScreenScaffold(title = stringResource(R.string.audit_title), modifier = modifier, onBack = onBack) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                state.loading -> LoadingState()
                state.entries.isEmpty() -> EmptyState(
                    icon = Icons.Filled.History,
                    title = stringResource(R.string.audit_empty_title),
                    message = stringResource(R.string.audit_empty_message),
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    items(state.entries, key = { it.id }) { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                            Text(stringResource(entry.action.labelRes()), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = formatter.format(entry.timestamp) + " · " + entry.subject,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun AuditAction.labelRes(): Int = when (this) {
    AuditAction.CONSENT_GRANTED -> R.string.audit_consent_granted
    AuditAction.CONSENT_REVOKED -> R.string.audit_consent_revoked
    AuditAction.PAYROLL_SYNC -> R.string.audit_payroll_sync
    AuditAction.DATA_EXPORT -> R.string.audit_data_export
    AuditAction.DATA_RESTORE -> R.string.audit_data_restore
    AuditAction.DATA_ERASURE -> R.string.audit_data_erasure
    AuditAction.RETENTION_PURGE -> R.string.audit_retention_purge
    AuditAction.SESSION_LOGIN -> R.string.audit_session_login
    AuditAction.SESSION_LOGOUT -> R.string.audit_session_logout
    AuditAction.APP_LOCK_ENABLED -> R.string.audit_lock_enabled
    AuditAction.APP_LOCK_DISABLED -> R.string.audit_lock_disabled
    AuditAction.PAYSLIP_PDF_OPENED -> R.string.audit_pdf_opened
}
