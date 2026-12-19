package com.nunziotech.koradest.feature.noipa.ui

import androidx.activity.compose.BackHandler
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import com.nunziotech.koradest.core.designsystem.rich.IconBadge
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.NoipaSyncProgress
import com.nunziotech.koradest.core.model.NoipaSyncStage
import com.nunziotech.koradest.feature.noipa.Guides
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaTab
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoipaHome(state: NoipaUiState, snackbar: SnackbarHostState, onEvent: (NoipaEvent) -> Unit) {
    ScreenScaffold(
        title = stringResource(R.string.noipa_title),
        snackbarHostState = snackbar,
        actions = {
            if (state.hasData) {
                ExpressiveIconButton(onClick = { onEvent(NoipaEvent.AmountsToggled) }) {
                    Icon(
                        imageVector = if (state.amountsHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(
                            if (state.amountsHidden) R.string.noipa_show_amounts else R.string.noipa_hide_amounts,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            PullToRefreshBox(
                isRefreshing = state.busy && !state.hasData,
                onRefresh = { onEvent(NoipaEvent.RefreshClicked) },
                modifier = Modifier.padding(padding).fillMaxSize(),
            ) {
                if (state.hasData) Dashboard(state, onEvent) else Welcome(state, onEvent)
            }
        }
    }
}

@Composable
private fun Dashboard(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    val saved = rememberSaveableStateHolder()
    BackHandler(enabled = state.tab != NoipaTab.TODAY) { onEvent(NoipaEvent.TabSelected(NoipaTab.TODAY)) }
    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = state.tab.ordinal, edgePadding = Spacing.M) {
            NoipaTab.entries.forEach { tab ->
                Tab(
                    selected = tab == state.tab,
                    onClick = { onEvent(NoipaEvent.TabSelected(tab)) },
                    text = { Text(stringResource(tab.label()), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        if (state.busy) {
            if (state.syncProgress.active && state.syncProgress.completedSteps > 0) {
                ExpressiveLinearProgress(
                    progress = { state.syncProgress.fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                ExpressiveLinearProgress(modifier = Modifier.fillMaxWidth())
            }
        }
        AnimatedContent(
            targetState = state.tab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "noipa-tab",
        ) { tab ->
            saved.SaveableStateProvider(tab.name) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val horizontalPadding = if (maxWidth >= Dimensions.MediumWidthLimit) Spacing.M else Spacing.S
                    LazyColumn(
                        modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth).fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = Spacing.S),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        if (tab == NoipaTab.TODAY || state.busy) {
                            item(key = "sync") { SyncCard(state, onEvent) }
                        }
                        item(key = "guide") {
                            GuideCard(
                                when (tab) {
                                    NoipaTab.TODAY -> Guides.TODAY
                                    NoipaTab.PAY -> Guides.PAY
                                    NoipaTab.DOCUMENTS -> Guides.DOCUMENTS
                                    NoipaTab.PROFILE -> Guides.PROFILE
                                },
                            )
                        }
                        when (tab) {
                            NoipaTab.TODAY -> todayPage(state, onEvent)
                            NoipaTab.PAY -> payPage(state, onEvent)
                            NoipaTab.DOCUMENTS -> sectionTiles(
                                listOf(NoipaSection.CERTIFICATES, NoipaSection.CONTRACTS, NoipaSection.SEVERANCE),
                                state,
                                onEvent,
                            )
                            NoipaTab.PROFILE -> personalContent(state, onEvent)()
                        }
                    }
                }
            }
        }
    }
}

private fun NoipaTab.label(): Int = when (this) {
    NoipaTab.TODAY -> R.string.noipa_tab_today
    NoipaTab.PAY -> R.string.noipa_tab_pay
    NoipaTab.DOCUMENTS -> R.string.noipa_tab_documents
    NoipaTab.PROFILE -> R.string.noipa_tab_profile
}

@Composable
internal fun liveSyncStageText(progress: NoipaSyncProgress): String = when (progress.stage) {
    NoipaSyncStage.PROFILE_AND_PAYSLIPS -> stringResource(R.string.noipa_sync_stage_profile, progress.totalSteps)
    NoipaSyncStage.RECENT_CONTRACTS_AND_PAYMENTS -> stringResource(R.string.noipa_sync_stage_recent, progress.totalSteps)
    NoipaSyncStage.PAYMENT_DETAILS -> stringResource(R.string.noipa_sync_stage_details, progress.totalSteps)
    NoipaSyncStage.DOCUMENTS_AND_SALARY -> stringResource(R.string.noipa_sync_stage_docs, progress.totalSteps)
    NoipaSyncStage.ARCHIVE_HISTORY -> stringResource(R.string.noipa_sync_stage_history, progress.totalSteps)
    NoipaSyncStage.IDLE -> stringResource(R.string.noipa_sync_wait)
}

@Composable
private fun Welcome(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth).fillMaxSize(),
            contentPadding = PaddingValues(Spacing.L),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            item(key = "icon") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    IconBadge(Icons.Filled.CloudDownload, Accent.PRIMARY, Modifier.size(88.dp))
                    Text(
                        text = stringResource(R.string.noipa_welcome_title),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(stringResource(R.string.noipa_empty_message), style = MaterialTheme.typography.bodyLarge)
                }
            }
            item(key = "buttons") {
                if (state.busy) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ExpressiveLoading()
                        Text(liveSyncStageText(state.syncProgress))
                    }
                } else if (state.session is SessionState.Active) {
                    ExpressiveButton(
                        onClick = { onEvent(NoipaEvent.RefreshClicked) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.noipa_update)) }
                } else {
                    LoginButtons { onEvent(NoipaEvent.LoginClicked(it)) }
                }
            }
            item(key = "disclaimer") {
                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.S),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Text(
                        text = stringResource(R.string.noipa_unofficial_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    androidx.compose.material3.TextButton(
                        onClick = { runCatching { uriHandler.openUri("https://noipa.mef.gov.it") } },
                    ) {
                        Text(
                            text = stringResource(R.string.noipa_open_official_portal),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}
