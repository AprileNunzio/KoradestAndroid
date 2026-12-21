package com.nunziotech.koradest.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.ai.api.AiCapability
import com.nunziotech.koradest.core.ai.api.AiCapabilityProvider
import com.nunziotech.koradest.core.ai.api.AiSupportStatus
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class MoreViewModel @Inject constructor(
    capabilityProvider: AiCapabilityProvider,
) : ViewModel() {
    val capability: StateFlow<AiCapability> = capabilityProvider.capability
}

@Composable
fun MoreScreen(
    onOpenChat: () -> Unit,
    onOpenSchoolLaws: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoreViewModel = hiltViewModel(),
) {
    val capability = viewModel.capability.collectAsStateWithLifecycle().value
    val supportsNano = capability.status == AiSupportStatus.AVAILABLE ||
        capability.status == AiSupportStatus.DOWNLOADABLE

    ScreenScaffold(
        title = stringResource(R.string.more_title),
        modifier = modifier,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            if (supportsNano) {
                item(key = "more-chat") {
                    ListRow(
                        icon = Icons.Filled.AutoAwesome,
                        accent = Accent.PRIMARY,
                        title = stringResource(R.string.more_chat_title),
                        subtitle = stringResource(R.string.more_chat_subtitle),
                        onClick = onOpenChat,
                    )
                }
            }
            item(key = "more-laws") {
                ListRow(
                    icon = Icons.Filled.Gavel,
                    accent = Accent.SECONDARY,
                    title = stringResource(R.string.more_school_laws_title),
                    subtitle = stringResource(R.string.more_school_laws_subtitle),
                    onClick = onOpenSchoolLaws,
                )
            }
            item(key = "more-settings") {
                ListRow(
                    icon = Icons.Filled.Settings,
                    accent = Accent.TERTIARY,
                    title = stringResource(R.string.more_settings_title),
                    subtitle = stringResource(R.string.more_settings_subtitle),
                    onClick = onOpenSettings,
                )
            }
            if (!supportsNano) {
                item(key = "more-nano-note") {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = Spacing.Xs)) {
                        Text(
                            text = stringResource(R.string.more_chat_unavailable_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
