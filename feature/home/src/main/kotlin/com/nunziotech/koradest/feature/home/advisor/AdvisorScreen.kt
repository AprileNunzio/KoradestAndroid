package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.ExtraCuSource
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.RentContractType

private enum class AdvisorTab(val label: String) {
    OVERVIEW("Panoramica"),
    RELIEFS("730 & Agevolazioni"),
    ESPERO("Fondo Espero"),
    HISTORY("Storico & 730"),
    GUIDES("Guide ARAN"),
}

@Composable
fun AdvisorRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdvisorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdvisorScreen(
        state = state,
        onBack = onBack,
        onSelectYear = viewModel::selectYear,
        onSaveIsee = viewModel::saveIsee,
        onUpdateRentType = viewModel::updateRentType,
        onUpdateEspero = viewModel::updateEspero,
        onAddExtraCu = viewModel::addExtraCu,
        onRemoveExtraCu = viewModel::removeExtraCu,
        onSaveFiled730 = viewModel::saveFiled730,
        onRemoveFiled730 = viewModel::removeFiled730,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvisorScreen(
    state: AdvisorUiState,
    onBack: () -> Unit,
    onSelectYear: (Int) -> Unit,
    onSaveIsee: (Long?, Int?) -> Unit,
    onUpdateRentType: (RentContractType) -> Unit,
    onUpdateEspero: (EsperoCompartment?, Int?, Int?, Boolean?) -> Unit,
    onAddExtraCu: (Int, String, ExtraCuSource, Long, Long, Long) -> Unit,
    onRemoveExtraCu: (String) -> Unit,
    onSaveFiled730: (Filed730Record) -> Unit,
    onRemoveFiled730: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showIseeDialog by rememberSaveable { mutableStateOf(false) }
    var showExtraCuDialog by rememberSaveable { mutableStateOf(false) }
    var showFiled730Dialog by rememberSaveable { mutableStateOf(false) }

    ScreenScaffold(
        title = "Consulente Fiscale",
        onBack = onBack,
        modifier = modifier,
    ) { padding ->
        val report = state.report
        if (state.loading || report == null) {
            LoadingState(modifier = Modifier.padding(padding))
            return@ScreenScaffold
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(
                selectedTabIndex = tabIndex.coerceIn(0, AdvisorTab.entries.lastIndex),
                edgePadding = Spacing.M,
            ) {
                AdvisorTab.entries.forEachIndexed { idx, tab ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                if (tabIndex == AdvisorTab.OVERVIEW.ordinal || tabIndex == AdvisorTab.RELIEFS.ordinal) {
                    item(key = "year_selector") {
                        ChoiceChips(
                            options = report.availableYears,
                            selected = report.selectedYear,
                            label = { "Anno $it" },
                            onSelected = onSelectYear,
                        )
                    }
                }

                when (AdvisorTab.entries[tabIndex.coerceIn(0, AdvisorTab.entries.lastIndex)]) {
                    AdvisorTab.OVERVIEW -> overviewTabItems(
                        report = report,
                        onOpenExtraCu = { showExtraCuDialog = true },
                        onOpenIsee = { showIseeDialog = true },
                    )
                    AdvisorTab.RELIEFS -> reliefsTabItems(
                        report = report,
                        dossier = state.plan.fiscalDossier,
                        onOpenIsee = { showIseeDialog = true },
                        onUpdateRentType = onUpdateRentType,
                    )
                    AdvisorTab.ESPERO -> esperoTabItems(
                        sim = report.esperoSimulation,
                        hiredAfter2019 = state.plan.fiscalDossier.espero.hiredAfter2019,
                        onUpdateEspero = onUpdateEspero,
                    )
                    AdvisorTab.HISTORY -> historyTabItems(
                        report = report,
                        dossier = state.plan.fiscalDossier,
                        onOpenExtraCu = { showExtraCuDialog = true },
                        onOpenFiled730 = { showFiled730Dialog = true },
                        onRemoveExtraCu = onRemoveExtraCu,
                        onRemoveFiled730 = onRemoveFiled730,
                    )
                    AdvisorTab.GUIDES -> guidesTabItems(report.guides)
                }

                item(key = "disclaimer") {
                    Text(
                        text = "Nota informativa: i calcoli sono stime basate su TUIR, Leggi di Bilancio, INPS e accordi ARAN/CCNL vigenti e sui dati presenti in Koradest. Non sostituiscono la dichiarazione ufficiale tramite CAF, commercialista o 730 precompilato Agenzia delle Entrate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.Xs, bottom = Spacing.L),
                    )
                }
            }
        }
    }

    val report = state.report
    if (showIseeDialog && report != null) {
        IseeDialog(
            current = state.plan.fiscalDossier.isee,
            onSave = onSaveIsee,
            onDismiss = { showIseeDialog = false },
        )
    }
    if (showExtraCuDialog && report != null) {
        AddExtraCuDialog(
            defaultYear = report.selectedYear,
            onSave = onAddExtraCu,
            onDismiss = { showExtraCuDialog = false },
        )
    }
    if (showFiled730Dialog && report != null) {
        AddFiled730Dialog(
            defaultYear = report.selectedYear,
            onSave = onSaveFiled730,
            onDismiss = { showFiled730Dialog = false },
        )
    }
}
