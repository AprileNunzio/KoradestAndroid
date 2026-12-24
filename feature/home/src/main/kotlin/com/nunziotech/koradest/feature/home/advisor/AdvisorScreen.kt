package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.feature.home.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.AranRoleGroup
import com.nunziotech.koradest.core.domain.calc.FiscalPdfParser
import com.nunziotech.koradest.core.model.ContributionPeriod
import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.ExtraCuSource
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.PensionGender
import com.nunziotech.koradest.core.model.RentContractType
import com.nunziotech.koradest.core.model.SideJobKind
import com.nunziotech.koradest.core.model.TfrLiquidationStatus
import java.time.LocalDate
import kotlinx.coroutines.launch

private enum class AdvisorTab(val label: String) {
    OVERVIEW("Panoramica"),
    INCOME_BOOST("Più Entrate"),
    PENSION_TFR("Pensione & TFR"),
    RELIEFS("730 & ISEE"),
    SIMULATOR("Simulatore & ARAN"),
    ESPERO("Fondo Espero"),
    HISTORY("Scadenze & Storico"),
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
        onSelectAranProfile = viewModel::selectAranProfile,
        onAddQuickMedical = viewModel::addQuickMedicalExpense,
        onSaveIsee = viewModel::saveIsee,
        onUpdateRentType = viewModel::updateRentType,
        onUpdateEspero = viewModel::updateEspero,
        onUpdateEsperoHistory = viewModel::updateEsperoHistory,
        onAddExtraCu = viewModel::addExtraCu,
        onRemoveExtraCu = viewModel::removeExtraCu,
        onSaveFiled730 = viewModel::saveFiled730,
        onRemoveFiled730 = viewModel::removeFiled730,
        onUpdatePensionSettings = viewModel::updatePensionSettings,
        onAddContributionPeriods = viewModel::addContributionPeriods,
        onRemoveContributionPeriod = viewModel::removeContributionPeriod,
        onCycleTfrStatus = viewModel::cycleTfrContractStatus,
        onUpdateSideIncome = viewModel::updateSideIncome,
        onCreateTaxGoal = viewModel::createTaxSetAsideGoal,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvisorScreen(
    state: AdvisorUiState,
    onBack: () -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectAranProfile: (AranRoleGroup?, Int?) -> Unit,
    onAddQuickMedical: (String, Long, LocalDate, Boolean) -> Unit,
    onSaveIsee: (Long?, Int?) -> Unit,
    onUpdateRentType: (RentContractType) -> Unit,
    onUpdateEspero: (EsperoCompartment?, Int?, Int?, Boolean?) -> Unit,
    onUpdateEsperoHistory: (Int?, Boolean?) -> Unit,
    onAddExtraCu: (Int, String, ExtraCuSource, Long, Long, Long) -> Unit,
    onRemoveExtraCu: (String) -> Unit,
    onSaveFiled730: (Filed730Record) -> Unit,
    onRemoveFiled730: (Int) -> Unit,
    onUpdatePensionSettings: (PensionGender?, Boolean?, Int?) -> Unit = { _, _, _ -> },
    onAddContributionPeriods: (List<ContributionPeriod>) -> Unit = {},
    onRemoveContributionPeriod: (String) -> Unit = {},
    onCycleTfrStatus: (String, TfrLiquidationStatus) -> Unit = { _, _ -> },
    onUpdateSideIncome: (SideJobKind?, Long?, Boolean?, Int?, Int?) -> Unit = { _, _, _, _, _ -> },
    onCreateTaxGoal: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showIseeDialog by rememberSaveable { mutableStateOf(false) }
    var showExtraCuDialog by rememberSaveable { mutableStateOf(false) }
    var showFiled730Dialog by rememberSaveable { mutableStateOf(false) }
    var showMedicalDialog by rememberSaveable { mutableStateOf(false) }
    var showContributionDialog by rememberSaveable { mutableStateOf(false) }

    val inpsPdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            scope.launch { snackbar.showSnackbar("Impossibile leggere il PDF INPS selezionato.") }
            return@rememberLauncherForActivityResult
        }
        val parsed = FiscalPdfParser.parseInpsExtract(bytes)
        if (parsed.periods.isEmpty()) {
            scope.launch { snackbar.showSnackbar("Nessun periodo contributivo riconosciuto: puoi aggiungerlo manualmente.") }
        } else {
            onAddContributionPeriods(parsed.periods)
            scope.launch { snackbar.showSnackbar("Importati ${parsed.periods.size} periodi contributivi dall'estratto INPS!") }
        }
    }

    val pdfExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val report = state.report ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                CafDossierPdfExporter.write(
                    report = report,
                    entries = state.entries,
                    today = LocalDate.now(),
                    sink = out,
                )
            }
        }.isSuccess
        scope.launch {
            snackbar.showSnackbar(
                if (ok) "Fascicolo 730 PDF salvato con successo!" else "Errore nel salvataggio del PDF.",
            )
        }
    }

    val exportCafPdf: () -> Unit = {
        val yr = state.report?.selectedYear ?: LocalDate.now().year
        pdfExporter.launch("Koradest_Fascicolo_730_$yr.pdf")
    }

    ScreenScaffold(
        title = "Consulente Fiscale",
        onBack = onBack,
        snackbarHostState = snackbar,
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
                    AdvisorTab.OVERVIEW -> {
                        overviewTabItems(
                            report = report,
                            onOpenExtraCu = { showExtraCuDialog = true },
                            onOpenIsee = { showIseeDialog = true },
                            onOpenMedical = { showMedicalDialog = true },
                            onExportCafPdf = exportCafPdf,
                        )
                        deadlinesSectionItems(state.deadlines, maxItems = 2)
                    }
                    AdvisorTab.INCOME_BOOST -> {
                        incomeBoostTabItems(
                            report = state.incomeBoostReport,
                            sideProfile = state.plan.fiscalDossier.sideIncome,
                            onUpdateSideIncome = onUpdateSideIncome,
                            onCreateTaxGoal = { monthly ->
                                onCreateTaxGoal(monthly)
                                scope.launch { snackbar.showSnackbar("Salvadanaio Tasse creato/aggiornato nel Bilancio!") }
                            },
                        )
                    }
                    AdvisorTab.PENSION_TFR -> {
                        pensionAndTfrTabItems(
                            pensionReport = state.pensionReport,
                            pensionProfile = state.plan.fiscalDossier.pension,
                            tfrReport = state.tfrReport,
                            onUpdatePensionSettings = onUpdatePensionSettings,
                            onOpenAddContribution = { showContributionDialog = true },
                            onImportInpsPdf = { inpsPdfPicker.launch(arrayOf("application/pdf")) },
                            onRemoveContribution = onRemoveContributionPeriod,
                            onCycleTfrStatus = onCycleTfrStatus,
                        )
                    }
                    AdvisorTab.RELIEFS -> {
                        reliefsTabItems(
                            report = report,
                            dossier = state.plan.fiscalDossier,
                            onOpenIsee = { showIseeDialog = true },
                            onOpenMedical = { showMedicalDialog = true },
                            onExportCafPdf = exportCafPdf,
                            onUpdateRentType = onUpdateRentType,
                        )
                        iseeChecklistItems(state.iseeChecklist)
                    }
                    AdvisorTab.SIMULATOR -> simulatorAndAranTabItems(
                        report = report,
                        aranAudit = state.aranAudit,
                        surtaxRate = state.surtaxRate,
                        autoDetectedStepYears = state.autoDetectedStepYears,
                        onSelectAranProfile = onSelectAranProfile,
                    )
                    AdvisorTab.ESPERO -> esperoTabItems(
                        sim = report.esperoSimulation,
                        hiredAfter2019 = state.plan.fiscalDossier.espero.hiredAfter2019,
                        onUpdateEspero = onUpdateEspero,
                        yearsAlreadyParticipated = state.plan.fiscalDossier.espero.yearsAlreadyParticipated,
                        hiredBefore2001 = state.plan.fiscalDossier.espero.hiredBefore2001,
                        onUpdateEsperoHistory = onUpdateEsperoHistory,
                    )
                    AdvisorTab.HISTORY -> {
                        deadlinesSectionItems(state.deadlines)
                        historyTabItems(
                            report = report,
                            dossier = state.plan.fiscalDossier,
                            onOpenExtraCu = { showExtraCuDialog = true },
                            onOpenFiled730 = { showFiled730Dialog = true },
                            onRemoveExtraCu = onRemoveExtraCu,
                            onRemoveFiled730 = onRemoveFiled730,
                        )
                    }
                    AdvisorTab.GUIDES -> guidesTabItems(report.guides)
                }

                item(key = "disclaimer") {
                    Text(
                        text = stringResource(R.string.advisor_ui_nota_informativa_i_calcoli_sono),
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
    if (showMedicalDialog && report != null) {
        QuickMedicalExpenseDialog(
            selectedYear = report.selectedYear,
            onSave = { desc, cents, date, cash ->
                onAddQuickMedical(desc, cents, date, cash)
                scope.launch { snackbar.showSnackbar("Spesa medica salvata nel Bilancio e nel calcolo 730!") }
            },
            onDismiss = { showMedicalDialog = false },
        )
    }
    if (showContributionDialog) {
        AddContributionPeriodDialog(
            onSave = { list ->
                onAddContributionPeriods(list)
                scope.launch { snackbar.showSnackbar("Salvati ${list.size} periodi contributivi!") }
            },
            onDismiss = { showContributionDialog = false },
        )
    }
}
