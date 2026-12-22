package com.nunziotech.koradest.feature.korapet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.ai.api.AiDomain
import com.nunziotech.koradest.core.ai.api.AiMessage
import com.nunziotech.koradest.core.ai.api.AiRole
import com.nunziotech.koradest.core.ai.api.AiSupportStatus
import com.nunziotech.koradest.core.ai.api.KoraMood
import com.nunziotech.koradest.core.ai.api.PendingAction
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KoraChatRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialPrompt: String? = null,
    viewModel: KoraAssistantViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    androidx.compose.runtime.LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            viewModel.send(initialPrompt, AiDomain.SCHOOL_LAWS)
        }
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Brush.linearGradient(Gradients.Violet), MaterialTheme.shapes.medium),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = OnGradient,
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.kora_ai_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (state.capability.status == AiSupportStatus.AVAILABLE) {
                                    stringResource(R.string.kora_ai_engine_nano)
                                } else {
                                    stringResource(R.string.kora_ai_engine_local)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    ExpressiveIconButton(onClick = {
                        viewModel.resetSession()
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.kora_ai_close),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            KoraChatBody(
                state = state,
                onInputChanged = viewModel::onInputChanged,
                onSend = viewModel::send,
                onConfirmAction = viewModel::confirmAction,
                onCancelAction = viewModel::cancelAction,
                listModifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun KoraAssistantSheet(
    state: KoraChatUiState,
    onInputChanged: (String) -> Unit,
    onSend: (String, AiDomain?) -> Unit,
    onConfirmAction: (PendingAction) -> Unit,
    onCancelAction: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.M)
                .padding(bottom = Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            // Header with engine status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.kora_ai_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (state.capability.status == AiSupportStatus.AVAILABLE) {
                                stringResource(R.string.kora_ai_engine_nano)
                            } else {
                                stringResource(R.string.kora_ai_engine_local)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ExpressiveIconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.kora_ai_close))
                }
            }
            KoraChatBody(
                state = state,
                onInputChanged = onInputChanged,
                onSend = onSend,
                onConfirmAction = onConfirmAction,
                onCancelAction = onCancelAction,
                listModifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 320.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KoraChatBody(
    state: KoraChatUiState,
    onInputChanged: (String) -> Unit,
    onSend: (String, AiDomain?) -> Unit,
    onConfirmAction: (PendingAction) -> Unit,
    onCancelAction: (String) -> Unit,
    listModifier: Modifier,
) {

            // Ephemeral privacy badge
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.PrivacyTip, contentDescription = null)
                    Text(
                        text = stringResource(R.string.kora_ai_privacy_ephemeral),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (state.isBusy) {
                ExpressiveLinearProgress(modifier = Modifier.fillMaxWidth())
            }

            // Quick prompts when chat is empty
            if (state.messages.isEmpty() && state.streamingText.isEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    AssistChip(
                        onClick = { onSend("Come va il bilancio?", AiDomain.BUDGET) },
                        label = { Text(stringResource(R.string.kora_ai_chip_budget)) },
                    )
                    AssistChip(
                        onClick = { onSend("Stato del mio affitto", AiDomain.LEASE) },
                        label = { Text(stringResource(R.string.kora_ai_chip_lease)) },
                    )
                    AssistChip(
                        onClick = { onSend("Stipendio e rate NoiPA", AiDomain.NOIPA) },
                        label = { Text(stringResource(R.string.kora_ai_chip_noipa)) },
                    )
                    AssistChip(
                        onClick = { onSend("Che legge vale per la malattia?", AiDomain.SCHOOL_LAWS) },
                        label = { Text(stringResource(R.string.kora_ai_chip_laws)) },
                    )
                }
            }

            // Conversation list
            LazyColumn(
                modifier = listModifier,
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    ChatBubble(msg)
                }
                if (state.streamingText.isNotEmpty()) {
                    item(key = "streaming") {
                        ChatBubble(
                            AiMessage(
                                id = "streaming",
                                role = AiRole.ASSISTANT,
                                text = state.streamingText,
                            ),
                        )
                    }
                }
            }

            // Multi-turn clarification options (ready for School Laws)
            state.clarification?.let { question ->
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    question.options.forEach { option ->
                        AssistChip(
                            onClick = { onSend(option, question.domain) },
                            label = { Text(option) },
                        )
                    }
                }
            }

            // Explicit confirmation card for any state-changing action
            state.pendingAction?.let { action ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.S),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        Text(action.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(action.previewSummary, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                            ExpressiveButton(
                                onClick = { onConfirmAction(action) },
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(R.string.kora_ai_confirm)) }
                            ExpressiveTextButton(
                                onClick = { onCancelAction(action.id) },
                            ) { Text(stringResource(R.string.kora_ai_cancel)) }
                        }
                    }
                }
            }

            state.warning?.let { warning ->
                Text(
                    text = warning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            state.errorText?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // Input bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.input,
                    onValueChange = onInputChanged,
                    placeholder = { Text(stringResource(R.string.kora_ai_input_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                ExpressiveFilledTonalButton(
                    onClick = { onSend(state.input, null) },
                    enabled = state.input.isNotBlank() && !state.isBusy,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.kora_ai_send),
                    )
                }
            }

            if (state.mood == KoraMood.ERROR) {
                Text(
                    text = stringResource(R.string.kora_ai_retry_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
}

@Composable
private fun ChatBubble(message: AiMessage) {
    val isUser = message.role == AiRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp,
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            contentColor = if (isUser) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs),
            )
        }
    }
}
