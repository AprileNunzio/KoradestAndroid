package com.nunziotech.koradest.feature.servizi.career

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.Guides
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.applications.ApplicationFormScreen
import com.nunziotech.koradest.feature.servizi.career.applications.applicationsPage
import com.nunziotech.koradest.feature.servizi.career.future.futurePage
import com.nunziotech.koradest.feature.servizi.career.home.careerHomePage
import com.nunziotech.koradest.feature.servizi.career.scores.scoresPage
import com.nunziotech.koradest.feature.servizi.career.services.servicesPage
import com.nunziotech.koradest.feature.servizi.career.summary.summaryPage
import com.nunziotech.koradest.feature.servizi.career.titles.TitleFormScreen
import com.nunziotech.koradest.feature.servizi.career.titles.titlesPage

@Composable
fun CareerRoute(
    absences: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onOpenProfile: () -> Unit = {},
    viewModel: CareerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CareerScreen(state, viewModel::onEvent, absences, modifier, onOpenProfile)
}

private fun CareerTab.label(): Int = when (this) {
    CareerTab.HOME -> R.string.career_title
    CareerTab.SUMMARY -> R.string.career_tab_summary
    CareerTab.APPLICATIONS -> R.string.career_tab_applications
    CareerTab.SERVICES -> R.string.career_tab_services
    CareerTab.TITLES -> R.string.career_tab_titles
    CareerTab.ABSENCES -> R.string.career_tab_absences
    CareerTab.SCORES -> R.string.career_tab_scores
    CareerTab.FUTURE -> R.string.career_tab_future
}

private val SubTabs: List<CareerTab> = CareerTab.entries.filter { it != CareerTab.HOME }

@Composable
fun CareerScreen(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    absences: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onOpenProfile: () -> Unit = {},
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
    val application = state.applicationForm
    when {
        service != null -> ServiceFormScreen(service, state.activeProfiles, snackbar, onEvent, modifier)
        title != null -> TitleFormScreen(title, snackbar, onEvent, modifier)
        application != null -> ApplicationFormScreen(
            form = application,
            availableTitles = state.scoring.titles,
            snackbar = snackbar,
            onEvent = onEvent,
            modifier = modifier,
        )
        else -> Pages(
            state = state,
            snackbar = snackbar,
            onEvent = onEvent,
            onOpenProfile = onOpenProfile,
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
    onOpenProfile: () -> Unit,
    onPickPolisPdf: () -> Unit,
    onExportPdf: () -> Unit,
    absences: @Composable () -> Unit,
    modifier: Modifier,
) {
    val saved = rememberSaveableStateHolder()
    val isHome = state.tab == CareerTab.HOME
    var glossaryOpen by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var servicesQuery by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    var servicesFilter by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(com.nunziotech.koradest.feature.servizi.career.services.ServiceQuickFilter.ALL)
    }
    var titlesQuery by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    BackHandler(enabled = !isHome) { onEvent(CareerEvent.TabSelected(CareerTab.HOME)) }
    if (glossaryOpen) {
        com.nunziotech.koradest.feature.servizi.career.home.SchoolGlossaryDialog(
            onDismiss = { glossaryOpen = false },
        )
    }
    ScreenScaffold(
        title = stringResource(if (isHome) R.string.career_title else state.tab.label()),
        modifier = modifier,
        onBack = if (isHome) null else ({ onEvent(CareerEvent.TabSelected(CareerTab.HOME)) }),
        snackbarHostState = snackbar,
        actions = {
            androidx.compose.material3.IconButton(onClick = { glossaryOpen = true }) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = stringResource(R.string.career_glossary_title),
                )
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (!isHome) {
                    val selectedIndex = SubTabs.indexOf(state.tab).coerceAtLeast(0)
                    PrimaryScrollableTabRow(selectedTabIndex = selectedIndex, edgePadding = Spacing.Xs) {
                        SubTabs.forEach { tab ->
                            Tab(
                                selected = tab == state.tab,
                                onClick = { onEvent(CareerEvent.TabSelected(tab)) },
                                text = {
                                    Text(
                                        stringResource(tab.label()),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                },
                            )
                        }
                    }
                }
                saved.SaveableStateProvider(state.tab.name) {
                    if (state.tab == CareerTab.ABSENCES) {
                        absences()
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            val horizontalPadding = if (maxWidth >= Dimensions.MediumWidthLimit) Spacing.M else Spacing.S
                            LazyColumn(
                                modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth).fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = Spacing.S),
                                verticalArrangement = Arrangement.spacedBy(Spacing.S),
                            ) {
                                if (state.tab == CareerTab.HOME) {
                                    careerHomePage(
                                        state = state,
                                        onEvent = onEvent,
                                        onOpenProfile = onOpenProfile,
                                        onOpenGlossary = { glossaryOpen = true },
                                    )
                                    return@LazyColumn
                                }
                                val showTarget = when (state.tab) {
                                    CareerTab.SCORES -> state.activeProfiles.isNotEmpty()
                                    CareerTab.FUTURE -> state.activeProfiles.size > 1
                                    else -> false
                                }
                                if (showTarget) {
                                    item(key = "target") {
                                        ChoiceField(
                                            value = state.effectiveTarget,
                                            options = state.activeProfiles,
                                            optionLabel = { stringResource(it.labelRes()) },
                                            onSelect = { onEvent(CareerEvent.TargetChanged(it)) },
                                            label = stringResource(R.string.career_target),
                                        )
                                    }
                                }
                                val showGuide = state.tab != CareerTab.SUMMARY || !state.summaryGuideDismissed
                                if (showGuide) {
                                    item(key = "guide") {
                                        GuideCard(
                                            guide = when (state.tab) {
                                                CareerTab.APPLICATIONS -> Guides.APPLICATIONS
                                                CareerTab.SERVICES -> Guides.SERVICES
                                                CareerTab.TITLES -> Guides.TITLES
                                                CareerTab.SCORES -> Guides.SCORES
                                                CareerTab.FUTURE -> Guides.FUTURE
                                                else -> Guides.SUMMARY
                                            },
                                            onMarkRead = if (state.tab == CareerTab.SUMMARY) {
                                                { onEvent(CareerEvent.DismissSummaryGuide) }
                                            } else {
                                                null
                                            },
                                        )
                                    }
                                }
                                when (state.tab) {
                                    CareerTab.HOME -> Unit
                                    CareerTab.SUMMARY -> summaryPage(state, onEvent, onExportPdf)
                                    CareerTab.APPLICATIONS -> applicationsPage(state, onEvent)
                                    CareerTab.SERVICES -> servicesPage(
                                        state = state,
                                        onEvent = onEvent,
                                        onPickPolisPdf = onPickPolisPdf,
                                        searchQuery = servicesQuery,
                                        onSearchChanged = { servicesQuery = it },
                                        quickFilter = servicesFilter,
                                        onQuickFilterChanged = { servicesFilter = it },
                                    )
                                    CareerTab.TITLES -> titlesPage(
                                        state = state,
                                        onEvent = onEvent,
                                        searchQuery = titlesQuery,
                                        onSearchChanged = { titlesQuery = it },
                                    )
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
}
