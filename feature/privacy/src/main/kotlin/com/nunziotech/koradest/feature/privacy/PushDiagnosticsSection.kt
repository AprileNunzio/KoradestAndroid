package com.nunziotech.koradest.feature.privacy

import android.text.format.DateUtils
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
internal fun PushDiagnosticsSection(viewModel: PushDiagnosticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tokenMessage by rememberSaveable { mutableStateOf<Int?>(null) }
    SectionHeader(stringResource(R.string.push_diag_title))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            text = stringResource(R.string.push_diag_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.M),
        )
        DiagnosticRow(stringResource(R.string.push_diag_firebase), state.firebaseReady)
        DiagnosticRow(stringResource(R.string.push_diag_permission), state.notificationsEnabled)
        DiagnosticRow(stringResource(R.string.push_diag_channel), state.urgentChannelActive)
        DiagnosticRow(stringResource(R.string.push_diag_topic), state.topicSubscribed)
        state.lastError?.let {
            Text(
                text = stringResource(R.string.push_diag_error, it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Spacing.M),
            )
        }
        val lastMessage = state.lastMessageAtMillis?.let {
            DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
        } ?: stringResource(R.string.push_diag_never)
        Text(
            text = stringResource(R.string.push_diag_last_message, lastMessage),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = Spacing.M),
        )
        ExpressiveButton(
            onClick = viewModel::retrySubscription,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.push_diag_retry)) }
        ExpressiveOutlinedButton(
            onClick = {
                viewModel.copyToken { copied ->
                    tokenMessage = if (copied) R.string.push_diag_token_copied else R.string.push_diag_token_failed
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.push_diag_copy_token)) }
        tokenMessage?.let {
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = Spacing.M).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        ExpressiveOutlinedButton(
            onClick = viewModel::refresh,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.push_diag_refresh)) }
    }
}

@Composable
private fun DiagnosticRow(label: String, ok: Boolean) {
    val status = stringResource(if (ok) R.string.push_diag_ok else R.string.push_diag_ko)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .padding(horizontal = Spacing.M)
            .semantics(mergeDescendants = true) { stateDescription = status },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            text = status,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
    }
}
