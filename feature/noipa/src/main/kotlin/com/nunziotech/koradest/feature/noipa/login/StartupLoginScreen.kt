package com.nunziotech.koradest.feature.noipa.login

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.noipa.LoginProvider
import com.nunziotech.koradest.feature.noipa.LoginScreen
import com.nunziotech.koradest.feature.noipa.NoipaPane
import com.nunziotech.koradest.feature.noipa.R

@Composable
fun StartupLoginRoute(
    onProceed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StartupLoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.readyToProceed) {
        if (state.readyToProceed) onProceed()
    }
    StartupLoginScreen(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@Composable
internal fun StartupLoginScreen(
    state: StartupLoginUiState,
    onEvent: (StartupLoginEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.pane == NoipaPane.LOGIN) {
        LoginScreen(
            provider = state.provider,
            busy = state.busy,
            failure = state.failure,
            onPageReached = { onEvent(StartupLoginEvent.LoginPageReached) },
            onFeedbackShown = { onEvent(StartupLoginEvent.FeedbackShown) },
            onCompleted = { onEvent(StartupLoginEvent.LoginCompleted) },
            onCancelled = { onEvent(StartupLoginEvent.LoginCancelled) },
            onExternalSignIn = { onEvent(StartupLoginEvent.ExternalSignInStarted) },
            modifier = modifier,
        )
        return
    }

    val snackbar = remember { SnackbarHostState() }
    val failureMessage = state.failure?.message()
    LaunchedEffect(state.failure) {
        if (failureMessage != null) {
            snackbar.showSnackbar(failureMessage)
            onEvent(StartupLoginEvent.FeedbackShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
            return@Scaffold
        }
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimensions.ContentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.L, vertical = Spacing.L),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                GradientCard(
                    colors = Gradients.Ocean,
                    watermark = Icons.Filled.VerifiedUser,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.L),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = stringResource(R.string.noipa_startup_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = androidx.compose.ui.graphics.Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.noipa_startup_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                if (state.syncing) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                        modifier = Modifier.padding(vertical = Spacing.M),
                    ) {
                        ExpressiveLoading()
                        Text(
                            text = stringResource(R.string.noipa_startup_syncing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    ExpressiveButton(
                        onClick = { onEvent(StartupLoginEvent.ProviderClicked(LoginProvider.SPID)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null)
                        Spacer(Modifier.size(Spacing.Xs))
                        Text(stringResource(R.string.noipa_sign_in_spid))
                    }
                    ExpressiveFilledTonalButton(
                        onClick = { onEvent(StartupLoginEvent.ProviderClicked(LoginProvider.CIE)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Icon(Icons.Filled.Badge, contentDescription = null)
                        Spacer(Modifier.size(Spacing.Xs))
                        Text(stringResource(R.string.noipa_sign_in_cie))
                    }
                }

                if (!state.syncing) {
                    Spacer(Modifier.height(Spacing.S))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    ) {
                        ExpressiveTextButton(
                            onClick = { onEvent(StartupLoginEvent.ContinueWithoutLogin) },
                        ) {
                            Text(
                                text = stringResource(
                                    if (state.hasCachedData) R.string.noipa_startup_continue_cached else R.string.noipa_startup_skip,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        Text(
                            text = stringResource(
                                if (state.hasCachedData) R.string.noipa_startup_cached_hint else R.string.noipa_startup_skip_hint,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(Spacing.Xs))
                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Text(
                        text = stringResource(R.string.noipa_unofficial_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    ExpressiveTextButton(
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

    if (state.consentPrompt) {
        ConfirmDialog(
            title = stringResource(R.string.noipa_consent_title),
            message = stringResource(R.string.noipa_consent_message),
            confirmLabel = stringResource(R.string.noipa_consent_grant),
            onConfirm = { onEvent(StartupLoginEvent.ConsentAnswered(true)) },
            onDismiss = { onEvent(StartupLoginEvent.ConsentAnswered(false)) },
        )
    }
}
