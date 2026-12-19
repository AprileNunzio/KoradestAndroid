package com.nunziotech.koradest.feature.inbox

import android.text.format.DateUtils
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.KoradestTheme
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.inbox.InboxLog
import com.nunziotech.koradest.core.inbox.InboxMessage
import com.nunziotech.koradest.core.inbox.InboxSource

@Composable
fun InboxRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val log by viewModel.log.collectAsStateWithLifecycle()
    InboxScreen(
        log = log,
        onBack = onBack,
        onOpen = viewModel::markRead,
        onRemove = viewModel::remove,
        onMarkAllRead = viewModel::markAllRead,
        onClear = viewModel::clear,
        modifier = modifier,
    )
}

@Composable
internal fun InboxScreen(
    log: InboxLog,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    ScreenScaffold(
        title = stringResource(R.string.inbox_title),
        modifier = modifier,
        onBack = onBack,
        actions = {
            if (log.unreadCount > 0) {
                ExpressiveIconButton(onClick = onMarkAllRead) {
                    Icon(Icons.Filled.DoneAll, contentDescription = stringResource(R.string.inbox_mark_all_read))
                }
            }
            if (log.messages.isNotEmpty()) {
                ExpressiveIconButton(onClick = { confirmClear = true }) {
                    Icon(Icons.Filled.ClearAll, contentDescription = stringResource(R.string.inbox_clear))
                }
            }
        },
    ) { padding ->
        if (log.messages.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.NotificationsNone,
                title = stringResource(R.string.inbox_empty_title),
                message = stringResource(R.string.inbox_empty_message),
                modifier = Modifier.padding(padding),
            )
        } else {
            Box(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth),
                    contentPadding = PaddingValues(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    items(log.messages, key = { it.id }) { message ->
                        InboxRow(message = message, onOpen = { onOpen(message.id) }, onRemove = { onRemove(message.id) })
                    }
                }
            }
        }
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.inbox_clear_title),
            message = stringResource(R.string.inbox_clear_message),
            confirmLabel = stringResource(R.string.inbox_clear),
            onConfirm = {
                onClear()
                confirmClear = false
            },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun InboxRow(message: InboxMessage, onOpen: () -> Unit, onRemove: () -> Unit) {
    val whenText = DateUtils.getRelativeTimeSpanString(
        message.receivedAtMillis,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()
    ListRow(
        icon = if (message.read) Icons.Filled.NotificationsNone else Icons.Filled.Notifications,
        accent = if (message.read) Accent.NEUTRAL else Accent.PRIMARY,
        title = message.title,
        subtitle = message.body,
        highlight = if (message.read) whenText else stringResource(R.string.inbox_new, whenText),
        onClick = onOpen,
        trailing = {
            ExpressiveIconButton(onClick = onRemove) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.inbox_delete))
            }
        },
    )
}

@Preview
@Composable
private fun InboxScreenPreview() {
    KoradestTheme {
        InboxScreen(
            log = InboxLog(
                listOf(
                    InboxMessage("1", "Avviso urgente", "Testo dell'avviso", 0L, InboxSource.PUSH),
                    InboxMessage("2", "Novità", "Testo letto", 0L, InboxSource.NOTICE, read = true),
                ),
            ),
            onBack = {},
            onOpen = {},
            onRemove = {},
            onMarkAllRead = {},
            onClear = {},
        )
    }
}
