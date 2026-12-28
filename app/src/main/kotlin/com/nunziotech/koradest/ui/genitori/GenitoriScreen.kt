package com.nunziotech.koradest.ui.genitori

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PregnantWoman
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class GenitoriTab(val label: String) {
    TODAY("Oggi & Bimbo"),
    RIGHTS("Diritti & Mansioni"),
    MONEY_CALC("Soldi & Calcoli"),
    REQUESTS("Richieste Pronte"),
    CHECKLIST("Checklist & Diario"),
}

private enum class DatePickerTarget {
    NONE,
    DUE_DATE,
    LAST_PERIOD,
    POSITIVE_TEST,
    BIRTH_DATE,
}

@Composable
fun GenitoriScreen(
    onBack: () -> Unit,
    onAskKora: (String) -> Unit,
    onOpenSchoolLaws: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GenitoriViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState.profile
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var datePickerTarget by remember { mutableStateOf(DatePickerTarget.NONE) }
    var selectedRight by remember { mutableStateOf<ParentalRightItem?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    androidx.compose.runtime.LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val dueDate = remember(state.dueDateIso) {
        state.dueDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val birthDate = remember(state.birthDateIso) {
        state.birthDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val progress = remember(dueDate) {
        dueDate?.let { GenitoriCalculators.calculatePregnancyProgress(it) }
    }
    var previewWeek by remember(progress?.week) {
        mutableIntStateOf(progress?.week ?: 1)
    }

    ScreenScaffold(
        title = "Mamme e Papà · Gravidanza & Diritti",
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        actions = {
            IconButton(onClick = { showSettings = true }) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Impostazioni Mamme e Papà",
                )
            }
        },
        modifier = modifier,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = Spacing.M,
            ) {
                GenitoriTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(tab.label, maxLines = 1) },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Dimensions.ContentMaxWidth),
            ) {
                when (GenitoriTab.entries[selectedTab]) {
                    GenitoriTab.TODAY -> TodayBabyTab(
                        state = state,
                        autoDetectedHint = uiState.autoDetectedHint,
                        progress = progress,
                        previewWeek = previewWeek,
                        birthDate = birthDate,
                        onPreviewWeekChange = { previewWeek = it },
                        onModeChange = viewModel::setJourneyMode,
                        onOpenDatePicker = { datePickerTarget = it },
                        onOpenSettings = { showSettings = true },
                        onChildNameChange = viewModel::setChildName,
                        onAddKick = viewModel::incrementKick,
                        onResetKicks = viewModel::resetKicks,
                        onAskKora = onAskKora,
                    )
                    GenitoriTab.RIGHTS -> RightsAndWorkProtectionsTab(
                        state = state,
                        absenceSync = uiState.absenceSync,
                        coupleSummary = uiState.coupleSummary,
                        onParentRoleChange = viewModel::setParentRole,
                        onStaffRoleChange = viewModel::setStaffRole,
                        onContractChange = viewModel::setContractKind,
                        onAddCoupleLeave = viewModel::addCoupleLeave,
                        onRemoveCoupleLeave = viewModel::removeCoupleLeave,
                        onSelectRight = { selectedRight = it },
                        onOpenSchoolLaws = onOpenSchoolLaws,
                    )
                    GenitoriTab.MONEY_CALC -> MoneyAndCalculatorsTab(
                        state = state,
                        dueDate = dueDate,
                        onOpenDueDatePicker = { datePickerTarget = DatePickerTarget.DUE_DATE },
                        onFormulaChange = viewModel::setMaternityFormula,
                        onHighRiskChange = viewModel::setHighRisk,
                        onOutOfRegionChange = viewModel::setOutOfRegion,
                        onAddChild = viewModel::addChild,
                        onRemoveChild = viewModel::removeChild,
                    )
                    GenitoriTab.REQUESTS -> RequestsTab(
                        state = state,
                        onApplicantNameChange = viewModel::setApplicantFullName,
                        onSchoolNameChange = viewModel::setSchoolName,
                        onRegisterAbsence = viewModel::registerAbsenceForTemplate,
                        onCopied = {
                            scope.launch { snackbarHostState.showSnackbar("Istanza copiata negli appunti") }
                        },
                    )
                    GenitoriTab.CHECKLIST -> ChecklistAndJournalTab(
                        state = state,
                        onToggleChecklist = viewModel::toggleChecklist,
                        onAddNote = viewModel::addNote,
                        onDeleteNote = viewModel::deleteNote,
                    )
                }
            }
        }
    }

    when (datePickerTarget) {
        DatePickerTarget.NONE -> Unit
        DatePickerTarget.DUE_DATE -> GenitoriDatePickerDialog(
            initialDate = dueDate ?: LocalDate.now().plusMonths(4),
            onConfirm = viewModel::setDueDate,
            onDismiss = { datePickerTarget = DatePickerTarget.NONE },
        )
        DatePickerTarget.LAST_PERIOD -> GenitoriDatePickerDialog(
            initialDate = LocalDate.now().minusWeeks(12),
            onConfirm = viewModel::setLastPeriodDate,
            onDismiss = { datePickerTarget = DatePickerTarget.NONE },
        )
        DatePickerTarget.POSITIVE_TEST -> GenitoriDatePickerDialog(
            initialDate = LocalDate.now(),
            onConfirm = viewModel::setPositiveTestDate,
            onDismiss = { datePickerTarget = DatePickerTarget.NONE },
        )
        DatePickerTarget.BIRTH_DATE -> GenitoriDatePickerDialog(
            initialDate = birthDate ?: LocalDate.now(),
            onConfirm = viewModel::setBirthDate,
            onDismiss = { datePickerTarget = DatePickerTarget.NONE },
        )
    }

    selectedRight?.let { item ->
        ParentalRightDetailSheet(
            right = item,
            selectedContract = state.contractKind,
            onDismiss = { selectedRight = null },
            onAskKora = onAskKora,
        )
    }

    if (showSettings) {
        GenitoriSettingsSheet(
            state = state,
            autoDetectedHint = uiState.autoDetectedHint,
            onUseAutoProfileChange = viewModel::setUseAutoProfile,
            onParentRoleChange = viewModel::setParentRole,
            onStaffRoleChange = viewModel::setStaffRole,
            onContractChange = viewModel::setContractKind,
            onApplicantNameChange = viewModel::setApplicantFullName,
            onSchoolNameChange = viewModel::setSchoolName,
            onAutoSyncChange = viewModel::setAutoSyncEnabled,
            onSyncNow = viewModel::syncNow,
            onResetDates = viewModel::resetDates,
            onDismiss = { showSettings = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayBabyTab(
    state: GenitoriProfileState,
    autoDetectedHint: String?,
    progress: PregnancyProgress?,
    previewWeek: Int,
    birthDate: LocalDate?,
    onPreviewWeekChange: (Int) -> Unit,
    onModeChange: (JourneyMode) -> Unit,
    onOpenDatePicker: (DatePickerTarget) -> Unit,
    onOpenSettings: () -> Unit,
    onChildNameChange: (String) -> Unit,
    onAddKick: () -> Unit,
    onResetKicks: () -> Unit,
    onAskKora: (String) -> Unit,
) {
    val weekInfo = remember(previewWeek) { GenitoriPregnancyData.forWeek(previewWeek) }
    val todayIso = LocalDate.now().toString()
    val kicksToday = if (state.kickDateIso == todayIso) state.kickCountToday else 0

    LazyColumn(
        contentPadding = PaddingValues(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSettings),
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.M),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.parentRole.label} · ${state.staffRole.shortLabel} · ${state.contractKind.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (autoDetectedHint != null && state.useAutoProfile) {
                                "Adattato automaticamente ($autoDetectedHint) · Tocca per impostazioni"
                            } else {
                                "Profilo personalizzato · Tocca per impostazioni"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Impostazioni Mamme e Papà",
                    )
                }
            }
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                JourneyMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.journeyMode == mode,
                        onClick = { onModeChange(mode) },
                        label = { Text(mode.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (mode == JourneyMode.PREGNANCY) {
                                    Icons.Filled.PregnantWoman
                                } else {
                                    Icons.Filled.ChildCare
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }

        if (state.journeyMode == JourneyMode.PREGNANCY) {
            if (progress == null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.L),
                            verticalArrangement = Arrangement.spacedBy(Spacing.S),
                        ) {
                            Text(
                                text = "Inizia inserendo la tua data reale",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Per calcolare la settimana esatta, lo sviluppo del bambino e la linea cronologica delle procedure scuola/INPS, scegli uno dei 3 metodi qui sotto:",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = { onOpenDatePicker(DatePickerTarget.DUE_DATE) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(Spacing.Xs))
                                Text("Inserisci data prevista del parto")
                            }
                            OutlinedButton(
                                onClick = { onOpenDatePicker(DatePickerTarget.POSITIVE_TEST) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Inserisci data del test di gravidanza positivo")
                            }
                            OutlinedButton(
                                onClick = { onOpenDatePicker(DatePickerTarget.LAST_PERIOD) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Inserisci primo giorno dell'ultimo ciclo")
                            }
                        }
                    }
                }
            } else {
                item {
                    ImmersiveBabyAuraCard(
                        progress = progress,
                        weekInfo = weekInfo,
                        childName = state.childName,
                        journeyMode = state.journeyMode,
                        birthDate = birthDate,
                        onPickDate = { onOpenDatePicker(DatePickerTarget.DUE_DATE) },
                    )
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        OutlinedButton(onClick = { onOpenDatePicker(DatePickerTarget.DUE_DATE) }) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(Spacing.Xxs))
                            Text("Cambia data prevista parto")
                        }
                        OutlinedButton(onClick = { onOpenDatePicker(DatePickerTarget.POSITIVE_TEST) }) {
                            Text("Da test positivo")
                        }
                        OutlinedButton(onClick = { onOpenDatePicker(DatePickerTarget.LAST_PERIOD) }) {
                            Text("Da ultimo ciclo")
                        }
                    }
                }

                item {
                    val effectiveDue = LocalDate.parse(state.dueDateIso!!)
                    val steps = remember(effectiveDue, state.maternityFormula, state.highRiskPregnancy) {
                        buildProcedureTimeline(effectiveDue, state.maternityFormula, state.highRiskPregnancy)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.M),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            Text(
                                text = "Linea Cronologica Automatica (Passo-Passo)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            val today = LocalDate.now()
                            steps.forEach { step ->
                                val passed = step.date.isBefore(today)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${step.date.format(ItalianDateFormatter)} · ${step.title} (${step.who.label})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = step.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.M),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Settimana: ${weekInfo.week}ª",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (previewWeek != progress.week) {
                                    OutlinedButton(onClick = { onPreviewWeekChange(progress.week) }) {
                                        Text("Torna alla tua (${progress.week}ª)")
                                    }
                                }
                            }
                            ValueSlider(
                                value = previewWeek.toFloat(),
                                onValueChange = { onPreviewWeekChange(it.roundToInt().coerceIn(4, 42)) },
                                valueRange = 4f..42f,
                                steps = 37,
                            )
                        }
                    }
                }

                item {
                    InfoSectionCard(
                        icon = Icons.Filled.ChildCare,
                        title = "Come cresce il bambino (${weekInfo.week}ª settimana)",
                        body = weekInfo.babyDevelopment,
                        accentColor = MaterialTheme.colorScheme.primaryContainer,
                    )
                }
                item {
                    InfoSectionCard(
                        icon = Icons.Filled.Favorite,
                        title = "Per la Mamma",
                        body = weekInfo.motherChanges,
                        accentColor = MaterialTheme.colorScheme.tertiaryContainer,
                    )
                }
                item {
                    InfoSectionCard(
                        icon = Icons.Filled.Person,
                        title = "Consiglio per il Papà",
                        body = weekInfo.fatherTips,
                        accentColor = MaterialTheme.colorScheme.secondaryContainer,
                    )
                }
                item {
                    InfoSectionCard(
                        icon = Icons.Filled.MedicalServices,
                        title = "Esami & Scadenze della settimana",
                        body = weekInfo.medicalHint,
                        accentColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }

                if (weekInfo.week >= 20) {
                    item {
                        KickCounterCard(
                            kickCount = kicksToday,
                            onAddKick = onAddKick,
                            onReset = onResetKicks,
                        )
                    }
                }
            }
        } else {
            if (birthDate == null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.L),
                            verticalArrangement = Arrangement.spacedBy(Spacing.S),
                        ) {
                            Text(
                                text = "Inserisci la data di nascita del bambino",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Calcoleremo automaticamente fascia d'età, congedi, malattia bambino al 100%, allattamento e bonus INPS.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = { onOpenDatePicker(DatePickerTarget.BIRTH_DATE) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(Spacing.Xs))
                                Text("Inserisci data di nascita")
                            }
                        }
                    }
                }
            } else {
                item {
                    ImmersiveBabyAuraCard(
                        progress = progress,
                        weekInfo = weekInfo,
                        childName = state.childName,
                        journeyMode = state.journeyMode,
                        birthDate = birthDate,
                        onPickDate = { onOpenDatePicker(DatePickerTarget.BIRTH_DATE) },
                    )
                }
                item {
                    OutlinedTextField(
                        value = state.childName,
                        onValueChange = onChildNameChange,
                        label = { Text("Nome del bambino (opzionale)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            items(GenitoriPregnancyData.postBirthStages, key = { it.id }) { stage ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.M),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stage.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = stage.ageRange,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(text = stage.growthHighlights, style = MaterialTheme.typography.bodyMedium)
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(Spacing.S),
                                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                            ) {
                                Text(
                                    text = "Diritti Scuola & Congedi",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(text = stage.rightsHighlights, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text(
                            text = "INPS & Pediatria: ${stage.pediatricAndInps}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val prompt = if (state.journeyMode == JourneyMode.PREGNANCY) {
                        "Sono alla ${weekInfo.week}ª settimana di gravidanza (${state.staffRole.label}, contratto ${state.contractKind.label}). Quali diritti, mansioni protette, certificati e adempimenti devo preparare ora?"
                    } else {
                        "Ho un bambino piccolo e lavoro nella scuola come ${state.staffRole.label} (${state.contractKind.label}). Quali diritti su mansioni ridotte, allattamento, malattia bambino e bonus INPS mi spettano?"
                    }
                    onAskKora(prompt)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(Spacing.Xs))
                Text("Chiedi a Kora AI per la tua situazione")
            }
        }
    }
}

@Composable
private fun InfoSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    accentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RightsAndWorkProtectionsTab(
    state: GenitoriProfileState,
    absenceSync: AbsenceSyncSummary,
    coupleSummary: CoupleLeaveSummary,
    onParentRoleChange: (ParentRole) -> Unit,
    onStaffRoleChange: (SchoolStaffRole) -> Unit,
    onContractChange: (SchoolContractKind) -> Unit,
    onAddCoupleLeave: (ParentRole, CoupleLeaveKind, LocalDate, LocalDate, Boolean) -> Unit,
    onRemoveCoupleLeave: (String) -> Unit,
    onSelectRight: (ParentalRightItem) -> Unit,
    onOpenSchoolLaws: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<RightCategory?>(null) }
    var showComparison by rememberSaveable { mutableStateOf(false) }
    var showCounters by rememberSaveable { mutableStateOf(true) }

    val workRule = remember(state.staffRole) { GenitoriWorkProtectionData.forProfile(state.staffRole) }
    val filteredRights = remember(state.parentRole, selectedCategory) {
        GenitoriNormativeData.rights.filter { right ->
            val roleMatch = state.parentRole == ParentRole.BOTH ||
                right.targetParent == ParentRole.BOTH ||
                right.targetParent == state.parentRole
            val categoryMatch = selectedCategory == null || right.category == selectedCategory
            roleMatch && categoryMatch
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Text(
                        text = "Personalizza per Genitore, Profilo e Contratto",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        ParentRole.entries.forEach { role ->
                            FilterChip(
                                selected = state.parentRole == role,
                                onClick = { onParentRoleChange(role) },
                                label = { Text(role.label) },
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        SchoolStaffRole.entries.forEach { staff ->
                            FilterChip(
                                selected = state.staffRole == staff,
                                onClick = { onStaffRoleChange(staff) },
                                label = { Text(staff.shortLabel) },
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        SchoolContractKind.entries.forEach { contract ->
                            FilterChip(
                                selected = state.contractKind == contract,
                                onClick = { onContractChange(contract) },
                                label = { Text(contract.label) },
                            )
                        }
                    }
                }
            }
        }

        // Semaforo Mansioni Protette & Ridotte (CS, AA, AT, Docenti)
        item {
            WorkProtectionCard(rule = workRule)
        }

        // Confronto rapido Mamma vs Papà + Contatori condivisi di coppia
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                FilterChip(
                    selected = showComparison,
                    onClick = { showComparison = !showComparison },
                    label = { Text("Confronto Mamma vs Papà") },
                )
                FilterChip(
                    selected = showCounters,
                    onClick = { showCounters = !showCounters },
                    label = { Text("Contatori Coppia (30gg / 80% / 10gg)") },
                )
            }
        }

        if (showComparison) {
            item {
                MomVsDadComparisonCard()
            }
        }

        if (showCounters) {
            item {
                SharedCountersCard(
                    state = state,
                    absenceSync = absenceSync,
                    coupleSummary = coupleSummary,
                    onAddCoupleLeave = onAddCoupleLeave,
                    onRemoveCoupleLeave = onRemoveCoupleLeave,
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Tutte") },
                )
                RightCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) },
                    )
                }
            }
        }

        items(filteredRights, key = { it.id }) { right ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectRight(right) },
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = right.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = right.payBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = right.targetParent.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(text = right.contractRules[state.contractKind].orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${right.sourceTag} · Tocca per dettagli e passi pratici",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            OutlinedButton(onClick = onOpenSchoolLaws, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(Spacing.Xs))
                Text("Apri l'archivio completo Normativa Scuola")
            }
        }
    }
}

@Composable
private fun WorkProtectionCard(rule: WorkProtectionRule) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Text(
                    text = rule.headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "Vietato per legge (gravidanza e fino a 7 mesi post-parto):",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
            )
            rule.forbiddenTasks.forEach { task ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Text(text = task, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                text = "Mansioni compatibili / ridotte richiedibili:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            rule.adaptedTasks.forEach { task ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(text = task, style = MaterialTheme.typography.bodySmall)
                }
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Text(
                        text = "Diritti attivi al rientro & Interdizione ITL",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    rule.activeRights.forEach { right ->
                        Text(text = "• $right", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = rule.postPartumExtensionNote,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = rule.legalReference,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MomVsDadComparisonCard() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(
                text = "Tabella Comparativa: Diritti Mamma vs Papà",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            GenitoriWorkProtectionData.momVsDadComparisons.forEach { row ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.S),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(text = row.topic, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(text = "Mamma: ${row.motherRule}", style = MaterialTheme.typography.bodySmall)
                        Text(text = "Papà: ${row.fatherRule}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${row.sharedNote} (${row.legalRef})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedCountersCard(
    state: GenitoriProfileState,
    absenceSync: AbsenceSyncSummary,
    coupleSummary: CoupleLeaveSummary,
    onAddCoupleLeave: (ParentRole, CoupleLeaveKind, LocalDate, LocalDate, Boolean) -> Unit,
    onRemoveCoupleLeave: (String) -> Unit,
) {
    var selectedParent by rememberSaveable { mutableStateOf(ParentRole.MOTHER) }
    var selectedKind by rememberSaveable { mutableStateOf(CoupleLeaveKind.CONGEDO_PARENTALE) }
    var startDate by remember { mutableStateOf(LocalDate.now()) }
    var endDate by remember { mutableStateOf(LocalDate.now()) }
    var syncWithAbsences by rememberSaveable { mutableStateOf(true) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(
                text = "Registro & Calcolatore Congedi di Coppia (Mamma + Papà)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Sincronizzato da Assenze: Parentale ${absenceSync.parentalLeaveDays} gg · Malattia bimbo ${absenceSync.childSicknessDays} gg · Maternità ${absenceSync.maternityDays} gg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    TimelineRow(
                        "Parentale Mamma / Papà",
                        "${coupleSummary.momParentalDays} gg / ${coupleSummary.dadParentalDays} gg",
                    )
                    TimelineRow(
                        "Totale Coppia (max ${coupleSummary.coupleParentalMaxDays} gg)",
                        "${coupleSummary.totalParentalDays} / ${coupleSummary.coupleParentalMaxDays} gg",
                    )
                    LinearProgressIndicator(
                        progress = {
                            (coupleSummary.totalParentalDays.toFloat() / coupleSummary.coupleParentalMaxDays.toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TimelineRow("• 100% CCNL Scuola", "${coupleSummary.used100Days}/30 gg (residui ${coupleSummary.remaining100Days})")
                    TimelineRow("• 80% Bilancio (0–6 anni)", "${coupleSummary.used80Days}/90 gg (residui ${coupleSummary.remaining80Days})")
                    TimelineRow("• 30% D.Lgs. 151/01", "${coupleSummary.used30Days} gg (residui ${coupleSummary.remaining30Days})")
                    TimelineRow("Paternità Papà (100%)", "${coupleSummary.usedPaternityDays}/10 gg (residui ${coupleSummary.remainingPaternityDays})")
                    TimelineRow("Malattia Bambino 0–3 (100%)", "${coupleSummary.usedChildSick0To3Days}/30 gg (residui ${coupleSummary.remainingChildSick0To3Days})")
                    if (coupleSummary.dadBonusMonthUnlocked) {
                        Text(
                            text = "Bonus Papà attivo: avendo preso >= 90 gg, il tetto di coppia sale a 11 mesi (330 gg)!",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            coupleSummary.aranWeekendWarnings.forEach { warning ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = warning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(Spacing.S),
                    )
                }
            }

            Text(
                text = "Registra un nuovo congedo (Mamma o Papà)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                listOf(ParentRole.MOTHER, ParentRole.FATHER).forEach { role ->
                    FilterChip(
                        selected = selectedParent == role,
                        onClick = { selectedParent = role },
                        label = { Text(role.label) },
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                CoupleLeaveKind.entries.forEach { kind ->
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text(kind.label) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                OutlinedButton(
                    onClick = { pickingStart = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Dal: ${startDate.format(ItalianDateFormatter)}")
                }
                OutlinedButton(
                    onClick = { pickingEnd = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Al: ${endDate.format(ItalianDateFormatter)}")
                }
            }
            ToggleRow("Sincronizza anche in Assenze & Calendario", syncWithAbsences) { syncWithAbsences = it }
            Button(
                onClick = { onAddCoupleLeave(selectedParent, selectedKind, startDate, endDate, syncWithAbsences) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(Spacing.Xxs))
                Text("Registra congedo di coppia")
            }

            state.coupleLeaves.forEach { entry ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(Spacing.S),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.parent.label} · ${entry.kind.label}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${entry.startDateIso} → ${entry.endDateIso} (${entry.days} gg)" +
                                    if (entry.syncedAbsenceId != null) " · Sync Assenze" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onRemoveCoupleLeave(entry.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Elimina congedo")
                        }
                    }
                }
            }
        }
    }

    if (pickingStart) {
        GenitoriDatePickerDialog(
            initialDate = startDate,
            onConfirm = { picked ->
                startDate = picked
                if (endDate.isBefore(picked)) endDate = picked
            },
            onDismiss = { pickingStart = false },
        )
    }
    if (pickingEnd) {
        GenitoriDatePickerDialog(
            initialDate = endDate,
            onConfirm = { picked -> endDate = if (picked.isBefore(startDate)) startDate else picked },
            onDismiss = { pickingEnd = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoneyAndCalculatorsTab(
    state: GenitoriProfileState,
    dueDate: LocalDate?,
    onOpenDueDatePicker: () -> Unit,
    onFormulaChange: (MaternityFormula) -> Unit,
    onHighRiskChange: (Boolean) -> Unit,
    onOutOfRegionChange: (Boolean) -> Unit,
    onAddChild: (String, LocalDate, Boolean) -> Unit,
    onRemoveChild: (String) -> Unit,
) {
    val timeline = remember(dueDate, state.maternityFormula) {
        dueDate?.let { GenitoriCalculators.calculateTimeline(it, state.maternityFormula) }
    }

    // Simulatore economico INPS & Scuola (collegato in tempo reale a tutti i figli + fuori regione!)
    var iseeBracket by rememberSaveable { mutableStateOf(IseeBracket.FROM_17K_TO_25K) }
    var newChildName by remember { mutableStateOf("") }
    var newChildBirthDate by remember { mutableStateOf<LocalDate?>(null) }
    var pickingNewChildBirthDate by remember { mutableStateOf(false) }
    var newChildDisability by remember { mutableStateOf(false) }

    val childrenCount = state.children.size.coerceAtLeast(1)
    val disabledChildrenCount = state.children.count { it.hasDisability }
    val nurseryChildrenCount = state.children.count { it.attendsNursery }.let { count ->
        if (state.children.isEmpty()) 1 else count
    }

    var motherUnder21 by rememberSaveable { mutableStateOf(false) }
    var bothWorking by rememberSaveable { mutableStateOf(true) }
    var born2025Plus by rememberSaveable { mutableStateOf(true) }
    var attendsNursery by rememberSaveable { mutableStateOf(true) }
    var monthlyGrossEur by rememberSaveable { mutableIntStateOf(1800) }

    val effectiveAttendsNursery = if (state.children.isNotEmpty()) nurseryChildrenCount > 0 else attendsNursery
    val effectiveBorn2025Plus = if (state.children.isNotEmpty()) {
        state.children.any { child ->
            val bd = child.birthDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            child.isExpecting || (bd != null && bd.year >= 2025)
        }
    } else {
        born2025Plus
    }

    val moneyResult = remember(
        iseeBracket,
        childrenCount,
        disabledChildrenCount,
        nurseryChildrenCount,
        motherUnder21,
        bothWorking,
        effectiveBorn2025Plus,
        effectiveAttendsNursery,
        state.isOutOfRegion,
        state.contractKind,
        monthlyGrossEur,
    ) {
        GenitoriCalculators.estimateBenefits(
            MoneyEstimateInput(
                iseeBracket = iseeBracket,
                childrenCount = childrenCount,
                disabledChildrenCount = disabledChildrenCount,
                nurseryChildrenCount = nurseryChildrenCount,
                motherUnder21 = motherUnder21,
                bothParentsWorking = bothWorking,
                isBorn2025OrLater = effectiveBorn2025Plus,
                attendsNursery = effectiveAttendsNursery,
                isOutOfRegion = state.isOutOfRegion,
                contractKind = state.contractKind,
                monthlyGrossCents = monthlyGrossEur * 100L,
            ),
        )
    }

    // Simulatore congedo parentale
    var parentalDays by rememberSaveable { mutableIntStateOf(30) }
    var underSix by rememberSaveable { mutableStateOf(true) }
    val shared100Used = (state.usedFullPayParentalDaysMom + state.usedFullPayParentalDaysDad).coerceAtMost(30)
    val breakdown = remember(parentalDays, underSix, shared100Used, state.used80ParentalDays) {
        GenitoriCalculators.calculateParentalLeavePay(
            daysRequested = parentalDays,
            childUnderSix = underSix,
            alreadyUsedFullPayDays = shared100Used,
            alreadyUsed80Days = state.used80ParentalDays,
            alreadyUsedTotalParentalDays = shared100Used + state.used80ParentalDays,
        )
    }

    if (pickingNewChildBirthDate) {
        GenitoriDatePickerDialog(
            initialDate = newChildBirthDate ?: LocalDate.now(),
            onConfirm = { picked -> newChildBirthDate = picked },
            onDismiss = { pickingNewChildBirthDate = false },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        // 0. Gestione Tutti i Figli & Territorio (Fuori Regione)
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Text(
                        text = "Tutti i tuoi Figli & Territorio ($childrenCount ${if (childrenCount == 1) "figlio" else "figli"})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Inserisci nome e data di nascita (più eventuale Legge 104): il sistema calcola da solo età, Asilo Nido, Bonus Nuovi Nati e sconti.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ToggleRow("Lavoro / Servizio Fuori Regione", state.isOutOfRegion, onOutOfRegionChange)

                    state.children.forEach { child ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(child.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    val bd = child.birthDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                                    val ageLabel = bd?.let {
                                        val years = java.time.temporal.ChronoUnit.YEARS.between(it, LocalDate.now())
                                        val months = java.time.temporal.ChronoUnit.MONTHS.between(it, LocalDate.now())
                                        when {
                                            it.isAfter(LocalDate.now()) -> "In arrivo (${it.format(ItalianDateFormatter)})"
                                            years >= 1 -> "$years anni (${it.format(ItalianDateFormatter)})"
                                            else -> "$months mesi (${it.format(ItalianDateFormatter)})"
                                        }
                                    }
                                    val tags = listOfNotNull(
                                        ageLabel,
                                        if (child.attendsNursery) "Età Asilo Nido" else null,
                                        if (child.hasDisability) "L.104" else null,
                                    ).joinToString(" · ").ifEmpty { "Figlio a carico" }
                                    Text(tags, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onRemoveChild(child.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Rimuovi figlio")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newChildName,
                        onValueChange = { newChildName = it },
                        label = { Text("Nome del figlio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { pickingNewChildBirthDate = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(Spacing.Xxs))
                            Text(
                                newChildBirthDate?.let { "Nato il ${it.format(ItalianDateFormatter)}" }
                                    ?: "Data di nascita (o prevista)",
                            )
                        }
                        FilterChip(
                            selected = newChildDisability,
                            onClick = { newChildDisability = !newChildDisability },
                            label = { Text("L.104") },
                        )
                    }
                    Button(
                        onClick = {
                            val bd = newChildBirthDate ?: return@Button
                            onAddChild(newChildName, bd, newChildDisability)
                            newChildName = ""
                            newChildBirthDate = null
                            newChildDisability = false
                        },
                        enabled = newChildBirthDate != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(Spacing.Xxs))
                        Text("Aggiungi figlio")
                    }
                }
            }
        }

        // 1. Simulatore Soldi & Bonus INPS 2025/2026
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Euro, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Simulatore Soldi & Bonus INPS 2025/2026",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        IseeBracket.entries.forEach { bracket ->
                            FilterChip(
                                selected = iseeBracket == bracket,
                                onClick = { iseeBracket = bracket },
                                label = { Text(bracket.label) },
                            )
                        }
                    }

                    Text("Stipendio lordo mensile indicativo: €$monthlyGrossEur", style = MaterialTheme.typography.labelLarge)
                    ValueSlider(
                        value = monthlyGrossEur.toFloat(),
                        onValueChange = { monthlyGrossEur = (it / 50f).roundToInt() * 50 },
                        valueRange = 1100f..3200f,
                    )

                    ToggleRow("Entrambi i genitori lavoratori", bothWorking) { bothWorking = it }
                    ToggleRow("Nato/adottato dal 2025 in poi (Bonus 1.000€)", born2025Plus) { born2025Plus = it }
                    if (state.children.isEmpty()) {
                        ToggleRow("Frequenta Asilo Nido (Bonus Nido)", attendsNursery) { attendsNursery = it }
                    }
                    ToggleRow("Madre under 21 anni", motherUnder21) { motherUnder21 = it }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.M),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                        ) {
                            Text(
                                text = "Stima Sostegni 1° Anno ($childrenCount ${if (childrenCount == 1) "figlio" else "figli"}): ${MoneyFormatter.format(moneyResult.totalFirstYearBenefitsCents)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            TimelineRow("Assegno Unico mensile (dal 7° mese)", MoneyFormatter.format(moneyResult.auuMonthlyCents))
                            TimelineRow("Assegno Unico annuo", MoneyFormatter.format(moneyResult.auuAnnualCents))
                            TimelineRow("Bonus Nuovi Nati (una tantum)", MoneyFormatter.format(moneyResult.bonusNuoviNatiCents))
                            TimelineRow("Bonus Asilo Nido (fino a / anno)", MoneyFormatter.format(moneyResult.bonusNidoAnnualCents))
                            Spacer(modifier = Modifier.height(Spacing.Xxs))
                            Text(
                                text = "Diaria giornaliera: 100% = ${MoneyFormatter.format(moneyResult.dailyPay100Cents)} · 80% = ${MoneyFormatter.format(moneyResult.dailyPay80Cents)} · 30% = ${MoneyFormatter.format(moneyResult.dailyPay30Cents)}",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(text = moneyResult.bonusMammeNote, style = MaterialTheme.typography.bodySmall)
                            if (moneyResult.extraDiscountsAndRights.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(Spacing.Xs))
                                Text(
                                    text = "Sconti & Agevolazioni extra sbloccate:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                moneyResult.extraDiscountsAndRights.forEach { extra ->
                                    Text(text = "• $extra", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Calcolatore Finestre Maternità & Paternità
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Calcolatore Finestre Maternità & Paternità",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (dueDate != null) {
                                "Data prevista parto: ${dueDate.format(ItalianDateFormatter)}"
                            } else {
                                "Nessuna data impostata"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(onClick = onOpenDueDatePicker) {
                            Text(if (dueDate == null) "Inserisci data" else "Cambia data")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        MaternityFormula.entries.forEach { formula ->
                            FilterChip(
                                selected = state.maternityFormula == formula,
                                onClick = { onFormulaChange(formula) },
                                label = { Text(formula.label) },
                            )
                        }
                    }
                    ToggleRow("Gravidanza / mansione a rischio (Art. 17)", state.highRiskPregnancy, onHighRiskChange)

                    if (timeline != null) {
                        TimelineRow("Inizio Maternità Obbligatoria", timeline.maternityStart.format(ItalianDateFormatter))
                        TimelineRow("Fine Maternità Obbligatoria", timeline.maternityEnd.format(ItalianDateFormatter))
                        if (state.maternityFormula != MaternityFormula.TWO_PLUS_THREE) {
                            TimelineRow("Scadenza domanda flessibilità (7° mese)", timeline.flexibilityRequestBy.format(ItalianDateFormatter))
                        }
                        TimelineRow(
                            "Finestra Paternità Papà (10 gg al 100%)",
                            "${timeline.paternityWindowStart.format(ItalianDateFormatter)} → ${timeline.paternityWindowEnd.format(ItalianDateFormatter)}",
                        )
                        TimelineRow("Decorrenza Assegno Unico (7° mese)", timeline.auuEligibleFrom.format(ItalianDateFormatter))
                    } else {
                        Text(
                            text = "Inserisci la data prevista del parto (o calcolala da Test Positivo / Ultimo Ciclo in 'Oggi & Bimbo') per vedere tutte le tue date reali.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 3. Simulatore Congedo Parentale Scuola
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Simulatore Congedo Parentale Scuola",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Usa i tuoi contatori di coppia salvati: $shared100Used/30 gg al 100% già usati, ${state.used80ParentalDays}/90 gg all'80%.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ToggleRow("Bambino sotto i 6 anni (80% Bilancio)", underSix) { underSix = it }
                    Text("Giorni da richiedere ora: $parentalDays gg", style = MaterialTheme.typography.labelLarge)
                    ValueSlider(
                        value = parentalDays.toFloat(),
                        onValueChange = { parentalDays = it.roundToInt() },
                        valueRange = 1f..120f,
                    )

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.S),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                        ) {
                            Text(
                                text = "Esito stimato su ${breakdown.totalDays} giorni",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(text = breakdown.summaryNote, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Nota ARAN: se spezzi i periodi senza riprendere servizio tra venerdì e lunedì, sabato e domenica contano nel congedo.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestsTab(
    state: GenitoriProfileState,
    onApplicantNameChange: (String) -> Unit,
    onSchoolNameChange: (String) -> Unit,
    onRegisterAbsence: (String) -> Unit,
    onCopied: () -> Unit,
) {
    val context = LocalContext.current
    var expandedId by rememberSaveable { mutableStateOf<String?>(GenitoriRequestsData.templates.first().id) }

    LazyColumn(
        contentPadding = PaddingValues(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Text(
                        text = "Dati per precompilare le istanze",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = state.applicantFullName,
                        onValueChange = onApplicantNameChange,
                        label = { Text("Nome e Cognome") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.schoolName,
                        onValueChange = onSchoolNameChange,
                        label = { Text("Istituto Scolastico di servizio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Profilo applicato: ${state.staffRole.label} · ${state.contractKind.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        items(GenitoriRequestsData.templates, key = { it.id }) { template ->
            val expanded = expandedId == template.id
            val renderedBody = remember(template, state) { GenitoriRequestsData.renderBody(template, state) }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedId = if (expanded) null else template.id },
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(template.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${template.targetParent.label} · ${template.legalBasis}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                    if (expanded) {
                        Text(
                            text = "Destinatario: ${template.recipient}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = renderedBody,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(Spacing.S),
                            )
                        }
                        Text(
                            text = "Allegati consigliati: ${template.requiredAttachments.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    copyToClipboard(context, template.subject, renderedBody)
                                    onCopied()
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(Spacing.Xxs))
                                Text("Copia")
                            }
                            Button(
                                onClick = { shareRequest(context, template.subject, renderedBody) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(Spacing.Xxs))
                                Text("Condividi")
                            }
                        }
                        if (template.id in setOf(
                                "req_maternita_obbligatoria",
                                "req_paternita_10gg",
                                "req_congedo_parentale",
                                "req_malattia_bambino",
                            )
                        ) {
                            OutlinedButton(
                                onClick = { onRegisterAbsence(template.id) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(Spacing.Xxs))
                                Text("Registra automaticamente in Assenze")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareRequest(context: Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Invia richiesta"))
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TimelineRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ChecklistAndJournalTab(
    state: GenitoriProfileState,
    onToggleChecklist: (String) -> Unit,
    onAddNote: (String, String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
) {
    val total = GenitoriPregnancyData.checklist.size
    val done = GenitoriPregnancyData.checklist.count { it.id in state.completedChecklistIds }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Checklist, contentDescription = null)
                        Text(
                            text = "Checklist Pratiche & Visite ($done / $total)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (total == 0) 0f else done.toFloat() / total.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        ChecklistPhase.entries.forEach { phase ->
            val phaseItems = GenitoriPregnancyData.checklist.filter { it.phase == phase }
            item(key = "phase-${phase.name}") {
                Text(
                    text = phase.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = Spacing.Xs),
                )
            }
            items(phaseItems, key = { it.id }) { step ->
                val checked = step.id in state.completedChecklistIds
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleChecklist(step.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(Spacing.S),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { onToggleChecklist(step.id) })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(step.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(step.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${step.who.label} · ${step.deadlineHint}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(Spacing.S))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Text(
                        text = "Diario Gravidanza & Appunti Visite",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Titolo (es. Eco morfologica, Domande ginecologo)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("Appunti, misure, peso o promemoria") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onAddNote(noteTitle, noteBody, "")
                            noteTitle = ""
                            noteBody = ""
                        },
                        enabled = noteTitle.isNotBlank() || noteBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(Spacing.Xxs))
                        Text("Salva nel diario")
                    }
                }
            }
        }

        items(state.notes, key = { it.id }) { note ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.S),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (note.body.isNotBlank()) {
                            Text(note.body, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(note.dateIso, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteNote(note.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Elimina nota")
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun ValueSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
) {
    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
    )
}
