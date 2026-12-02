package com.nunziotech.koradest.feature.servizi.career

import com.nunziotech.koradest.feature.servizi.Guides
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.module.scoring.AtaProfile

@Composable
fun CareerRoute(
    absences: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CareerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CareerScreen(state, viewModel::onEvent, absences, modifier)
}


private fun CareerTab.label(): Int = when (this) {
    CareerTab.SUMMARY -> R.string.career_tab_summary
    CareerTab.SERVICES -> R.string.career_tab_services
    CareerTab.TITLES -> R.string.career_tab_titles
    CareerTab.ABSENCES -> R.string.career_tab_absences
    CareerTab.SCORES -> R.string.career_tab_scores
    CareerTab.FUTURE -> R.string.career_tab_future
}

@Composable
fun CareerScreen(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    absences: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val failure = state.failure?.message()
    val imported = state.imported?.let { pluralStringResource(R.plurals.career_imported, it, it) }
    val polisEmpty = stringResource(R.string.career_polis_empty).takeIf { state.polisEmpty }
    val pdfExported = stringResource(R.string.career_pdf_exported).takeIf { state.pdfExported }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        onEvent(CareerEvent.PolisPdfChosen(uri?.toString()))
    }
    val pdfExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        onEvent(CareerEvent.ExportCareerPdf(uri?.toString()))
    }
    LaunchedEffect(failure, imported, polisEmpty, pdfExported) {
        val text = failure ?: imported ?: polisEmpty ?: pdfExported ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        onEvent(CareerEvent.FeedbackShown)
    }
    val service = state.serviceForm
    val title = state.titleForm
    when {
        service != null -> ServiceFormScreen(service, snackbar, onEvent, modifier)
        title != null -> TitleFormScreen(title, snackbar, onEvent, modifier)
        else -> Pages(
            state = state,
            snackbar = snackbar,
            onEvent = onEvent,
            onPickPolisPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
            onExportPdf = { pdfExporter.launch("koradest-carriera-${state.today}.pdf") },
            absences = absences,
            modifier = modifier,
        )
    }
    if (state.importOpen) ImportDialog(state, onEvent)
    state.polisPreview?.let { PolisImportDialog(it, onEvent) }
    if (state.deletePrompt) {
        ConfirmDialog(
            title = stringResource(R.string.career_delete_title),
            message = stringResource(R.string.career_delete_message),
            onConfirm = { onEvent(CareerEvent.DeleteConfirmed) },
            onDismiss = { onEvent(CareerEvent.DeleteDismissed) },
        )
    }
}

@Composable
private fun Pages(
    state: CareerUiState,
    snackbar: SnackbarHostState,
    onEvent: (CareerEvent) -> Unit,
    onPickPolisPdf: () -> Unit,
    onExportPdf: () -> Unit,
    absences: @Composable () -> Unit,
    modifier: Modifier,
) {
    val saved = rememberSaveableStateHolder()
    BackHandler(enabled = state.tab != CareerTab.SUMMARY) { onEvent(CareerEvent.TabSelected(CareerTab.SUMMARY)) }
    ScreenScaffold(title = stringResource(R.string.career_title), modifier = modifier, snackbarHostState = snackbar) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                PrimaryScrollableTabRow(selectedTabIndex = state.tab.ordinal, edgePadding = Spacing.Xs) {
                    CareerTab.entries.forEach { tab ->
                        Tab(
                            selected = tab == state.tab,
                            onClick = { onEvent(CareerEvent.TabSelected(tab)) },
                            text = { Text(stringResource(tab.label()), maxLines = 1) },
                        )
                    }
                }
                saved.SaveableStateProvider(state.tab.name) {
                    if (state.tab == CareerTab.ABSENCES) {
                        absences()
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(Spacing.S),
                            verticalArrangement = Arrangement.spacedBy(Spacing.S),
                        ) {
                            if (state.tab != CareerTab.SERVICES && state.tab != CareerTab.TITLES) {
                                item(key = "target") {
                                    ChoiceField(
                                        value = state.scoring.target,
                                        options = AtaProfile.entries,
                                        optionLabel = { stringResource(it.labelRes()) },
                                        onSelect = { onEvent(CareerEvent.TargetChanged(it)) },
                                        label = stringResource(R.string.career_target),
                                    )
                                }
                            }
                            item(key = "guide") {
                                GuideCard(
                                    when (state.tab) {
                                        CareerTab.SERVICES -> Guides.SERVICES
                                        CareerTab.TITLES -> Guides.TITLES
                                        CareerTab.SCORES -> Guides.SCORES
                                        CareerTab.FUTURE -> Guides.FUTURE
                                        else -> Guides.SUMMARY
                                    },
                                )
                            }
                            when (state.tab) {
                                CareerTab.SUMMARY -> summaryPage(state, onEvent, onExportPdf)
                                CareerTab.SERVICES -> servicesPage(state, onEvent, onPickPolisPdf)
                                CareerTab.TITLES -> titlesPage(state, onEvent)
                                CareerTab.SCORES -> scoresPage(state, onEvent)
                                CareerTab.FUTURE -> futurePage(state, onEvent)
                                CareerTab.ABSENCES -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
