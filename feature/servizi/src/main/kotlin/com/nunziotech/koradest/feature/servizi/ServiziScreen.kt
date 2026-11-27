package com.nunziotech.koradest.feature.servizi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
fun ServiziRoute(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: ServiziViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ServiziScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun ServiziScreen(
    state: ServiziUiState,
    onEvent: (ServiziEvent) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val failureMessage = state.failure?.message()
    LaunchedEffect(state.failure) {
        if (failureMessage != null) {
            snackbar.showSnackbar(failureMessage)
            onEvent(ServiziEvent.FeedbackShown)
        }
    }
    ScreenScaffold(
        title = stringResource(R.string.servizi_title),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                ServiziContent(state, onEvent)
            }
        }
    }
}

@Composable
private fun ServiziContent(state: ServiziUiState, onEvent: (ServiziEvent) -> Unit) {
    var dialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .widthIn(max = Dimensions.ContentMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        SectionHeader(stringResource(R.string.servizi_services))
        Button(onClick = { dialog = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(stringResource(R.string.servizi_add_service))
        }
        if (state.scoring.services.isEmpty()) {
            Text(stringResource(R.string.servizi_empty), style = MaterialTheme.typography.bodyMedium)
        }
        state.scoring.services.sortedByDescending { it.start }.forEach { service ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = service.schoolName.ifBlank { stringResource(service.kind.labelRes()) },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "${service.start} → ${service.end} · ${stringResource(service.kind.labelRes())} · ${stringResource(service.sector.labelRes())}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = { onEvent(ServiziEvent.RemoveService(service.id)) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.servizi_remove))
                }
            }
        }
    }
    if (dialog) {
        ServiceDialog(
            target = state.scoring.target,
            query = state.schoolQuery,
            results = state.schoolResults,
            onQueryChange = { onEvent(ServiziEvent.SchoolQueryChanged(it)) },
            onDismiss = { dialog = false },
            onConfirm = {
                onEvent(ServiziEvent.AddService(it))
                dialog = false
            },
        )
    }
}
