package com.nunziotech.koradest.feature.home

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalLocale
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.AppTile
import com.nunziotech.koradest.core.designsystem.component.AppTileGrid
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.feature.home.summary.homeSummary

@Composable
fun HomeRoute(
    onOpen: (HomeShortcut) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(state = state, onOpen = onOpen, modifier = modifier)
}

@Composable
fun HomeScreen(state: HomeUiState, onOpen: (HomeShortcut) -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalLocale.current.platformLocale
    val labelled = HomeApps.all.map { app -> app to stringResource(app.label) }
    val apps = labelled.sortedByLabel(locale) { it.second }
    ScreenScaffold(title = stringResource(R.string.home_title), modifier = modifier) { padding ->
        AppTileGrid(modifier = Modifier.padding(padding)) {
            items(apps, key = { it.first.shortcut.name }) { (app, label) ->
                AppTile(
                    label = label,
                    icon = app.icon,
                    tone = app.tone,
                    onClick = { onOpen(app.shortcut) },
                )
            }
            if (state is HomeUiState.Content) {
                homeSummary(state.dashboard, onOpen)
            }
        }
    }
}
