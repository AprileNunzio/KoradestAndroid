package com.nunziotech.koradest.feature.home.advisor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.FiscalPdfParser
import com.nunziotech.koradest.core.domain.calc.PensionScenario
import com.nunziotech.koradest.core.domain.calc.PensionSimulationReport
import com.nunziotech.koradest.core.domain.calc.PensionSolidity
import com.nunziotech.koradest.core.domain.calc.TfrContractItem
import com.nunziotech.koradest.core.domain.calc.TfrDashboardReport
import com.nunziotech.koradest.core.model.ContributionFund
import com.nunziotech.koradest.core.model.ContributionPeriod
import com.nunziotech.koradest.core.model.PensionGender
import com.nunziotech.koradest.core.model.PensionProfile
import com.nunziotech.koradest.core.model.TfrLiquidationStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val MonthYearFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ITALY)
private val ShortDateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ITALY)

internal fun LazyListScope.pensionAndTfrTabItems(
    pensionReport: PensionSimulationReport?,
    pensionProfile: PensionProfile,
    tfrReport: TfrDashboardReport?,
    onUpdatePensionSettings: (PensionGender?, Boolean?, Int?) -> Unit,
    onOpenAddContribution: () -> Unit,
    onImportInpsPdf: () -> Unit,
    onRemoveContribution: (String) -> Unit,
    onCycleTfrStatus: (String, TfrLiquidationStatus) -> Unit,
) {
    if (pensionReport != null) {
        item(key = "pension_hero") {
            PensionHeroCard(pensionReport)
        }

        item(key = "pension_settings") {
            PensionSettingsCard(
                profile = pensionProfile,
                report = pensionReport,
                onUpdate = onUpdatePensionSettings,
                onAddManual = onOpenAddContribution,
                onImportInpsPdf = onImportInpsPdf,
            )
        }

        item(key = "sec_scenarios") {
            GroupTitle("Scenari & Probabilità di Uscita", trailing = "${pensionReport.scenarios.size}")
        }
        items(pensionReport.scenarios, key = { "scen_${it.id}" }) { scen ->
            PensionScenarioCard(scen)
        }

        item(key = "pension_funds_card") {
            ContributionBreakdownCard(
                report = pensionReport,
                extraPeriods = pensionProfile.extraPeriods,
                onRemovePeriod = onRemoveContribution,
            )
        }

        item(key = "degree_redemption") {
            DegreeRedemptionCard(pensionReport)
        }
    }

    if (tfrReport != null) {
        item(key = "sec_tfr") {
            GroupTitle("Cruscotto TFR / TFS per Contratti", trailing = "${tfrReport.items.size}")
        }
        item(key = "tfr_summary") {
            TfrSummaryCard(tfrReport)
        }
        tfrReport.permanentProjection?.let { permProj ->
            item(key = "tfr_perm_proj") {
                PermanentTfrProjectionCard(permProj)
            }
        }
        if (tfrReport.items.isEmpty()) {
            item(key = "tfr_empty") {
                SurfaceCard {
                    Text(
                        text = "Inserisci i tuoi servizi scolastici o sincronizza NoiPA per tracciare automaticamente TFR maturato, date di liquidazione INPS (12–15 mesi) e proiezione a ruolo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Spacing.M),
                    )
                }
            }
        } else {
            items(tfrReport.items, key = { "tfr_${it.contractKey}" }) { item ->
                TfrContractRowCard(item = item, onCycleStatus = onCycleTfrStatus)
            }
        }
    }
}

@Composable
private fun PensionHeroCard(report: PensionSimulationReport) {
    val colors = when (report.solidity) {
        PensionSolidity.ALTA -> Gradients.Emerald
        PensionSolidity.MEDIA -> Gradients.Ocean
        PensionSolidity.ATTENZIONE -> Gradients.Sunset
    }
    val base = report.baseScenario
    GradientCard(colors = colors, watermark = Icons.Filled.AccountBalance) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text(
                text = "Pensione stimata (${base.channelLabel}) · Solidità ${report.solidity.label}",
                style = MaterialTheme.typography.labelLarge,
                color = OnGradient,
            )
            FittedSingleLineText(
                text = "${MoneyFormatter.format(base.estimatedMonthlyNetCents)}/mese netti",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
                minFontSize = 18.sp,
            )
            Text(
                text = "Uscita base: ${base.retirementDate.format(MonthYearFmt)} (${base.retirementAgeYears} anni) · ${"%.1f".format(Locale.ITALY, report.effectiveYearsForRight)} anni contributivi utili",
                style = MaterialTheme.typography.bodyMedium,
                color = OnGradient.copy(alpha = 0.94f),
            )
            if (report.monthlyPensionGapCents > 0L) {
                Text(
                    text = "Gap rispetto allo stipendio attuale: −${MoneyFormatter.format(report.monthlyPensionGapCents)}/mese (${base.replacementRatePercent.roundToInt()}% sostituzione).",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnGradient.copy(alpha = 0.9f),
                )
            }
            Text(
                text = report.soliditySummary,
                style = MaterialTheme.typography.bodySmall,
                color = OnGradient.copy(alpha = 0.9f),
            )
            if (report.missingBirthDate) {
                Text(
                    text = "Nota: data di nascita non inserita in Anagrafica (stima calcolata su 38 anni).",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnGradient.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun PensionSettingsCard(
    profile: PensionProfile,
    report: PensionSimulationReport,
    onUpdate: (PensionGender?, Boolean?, Int?) -> Unit,
    onAddManual: () -> Unit,
    onImportInpsPdf: () -> Unit,
) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text("Profilo Previdenziale & Estratto Conto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ChoiceChips(
                options = PensionGender.entries,
                selected = profile.gender,
                label = { if (it == PensionGender.FEMALE) "Donna (41a 10m)" else "Uomo (42a 10m)" },
                onSelected = { onUpdate(it, null, null) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Contributi prima del 1996", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (profile.startedBefore1996) "Sistema misto (pre-1996)" else "Sistema contributivo puro (post-1995)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = profile.startedBefore1996,
                    onCheckedChange = { onUpdate(null, it, null) },
                )
            }
            Text("Anni di laurea da riscattare (simulazione)", style = MaterialTheme.typography.labelLarge)
            ChoiceChips(
                options = listOf(0, 3, 4, 5),
                selected = profile.degreeYearsToRedeem,
                label = { if (it == 0) "Nessuno" else "$it anni" },
                onSelected = { onUpdate(null, null, it) },
            )
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                ExpressiveFilledTonalButton(
                    onClick = onImportInpsPdf,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Text(" PDF INPS")
                }
                ExpressiveFilledTonalButton(
                    onClick = onAddManual,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(" Privato / Cassa")
                }
            }
            report.multiFundAdvice?.let { advice ->
                Text(
                    text = advice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun PensionScenarioCard(scen: PensionScenario) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(scen.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Pill(scen.retirementDate.format(MonthYearFmt), Accent.PRIMARY)
            }
            Text(
                text = "${scen.channelLabel} · ${scen.probabilityLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            LabelValue("Età all'uscita", "${scen.retirementAgeYears} anni (${"%.1f".format(Locale.ITALY, scen.totalContributionYears)} anni contrib.)")
            LabelValue("Pensione stimata netta", "${MoneyFormatter.format(scen.estimatedMonthlyNetCents)}/mese (${scen.replacementRatePercent.roundToInt()}%)")
            Text(scen.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ContributionBreakdownCard(
    report: PensionSimulationReport,
    extraPeriods: List<ContributionPeriod>,
    onRemovePeriod: (String) -> Unit,
) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text("Contributi Unificati per Gestione", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LabelValue("Settimane utili al diritto", "${report.effectiveWeeksForRight} sett. (${"%.1f".format(Locale.ITALY, report.effectiveYearsForRight)} anni)")
            if (report.overlappingWeeks > 0) {
                LabelValue("Settimane sovrapposte (2 lavori)", "${report.overlappingWeeks} sett. (valgono 1x diritto, 2x importo)")
            }
            LabelValue("Montante contributivo stimato", MoneyFormatter.format(report.accruedMontanteCents))
            if (report.fundBreakdowns.isNotEmpty()) {
                HorizontalDivider()
                report.fundBreakdowns.forEach { fb ->
                    LabelValue(
                        fb.fund.label,
                        "${fb.rawWeeks} sett. · ${MoneyFormatter.format(fb.estimatedMontanteCents)}",
                    )
                }
            }
            if (extraPeriods.isNotEmpty()) {
                HorizontalDivider()
                Text("Periodi extra importati/aggiunti (${extraPeriods.size})", style = MaterialTheme.typography.labelLarge)
                extraPeriods.forEach { period ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = period.label.ifBlank { period.fund.label },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${period.startDate.format(ShortDateFmt)} – ${period.endDate.format(ShortDateFmt)} · ${period.weeks} sett.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onRemovePeriod(period.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Rimuovi periodo")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DegreeRedemptionCard(report: PensionSimulationReport) {
    val dr = report.degreeRedemption
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text("Riscatto Laurea (${dr.years} anni)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LabelValue("Agevolato (lordo → netto IRPEF)", "${MoneyFormatter.format(dr.facilitatedGrossCostCents)} → ${MoneyFormatter.format(dr.facilitatedNetAfterIrpefCents)}")
            LabelValue("Ordinario (lordo → netto IRPEF)", "${MoneyFormatter.format(dr.ordinaryGrossCostCents)} → ${MoneyFormatter.format(dr.ordinaryNetAfterIrpefCents)}")
            Text(dr.recommendation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TfrSummaryCard(report: TfrDashboardReport) {
    val colors = if (report.overdueCount > 0) Gradients.Sunset else Gradients.Forest
    GradientCard(colors = colors, watermark = Icons.Filled.Savings) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text("TFR Supplenze in attesa INPS", style = MaterialTheme.typography.labelLarge, color = OnGradient)
            FittedSingleLineText(
                text = MoneyFormatter.format(report.totalPendingTdNetCents),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
                minFontSize = 18.sp,
            )
            if (report.totalAccruedPermanentNetCents > 0L) {
                Text(
                    text = "TFR/TFS maturato a ruolo: ${MoneyFormatter.format(report.totalAccruedPermanentNetCents)} netti stimati",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient.copy(alpha = 0.94f),
                )
            }
            if (report.overdueCount > 0) {
                Text(
                    text = "Attenzione: ${report.overdueCount} contratti TD hanno superato i 15 mesi dalla cessazione. Verifica su MyINPS!",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnGradient.copy(alpha = 0.92f),
                )
            } else {
                Text(
                    text = "Tocca il badge di stato su ogni contratto per segnare quando l'INPS liquida il TFR.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnGradient.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun PermanentTfrProjectionCard(proj: com.nunziotech.koradest.core.domain.calc.PermanentTfrProjection) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text("Proiezione a fine carriera · ${proj.regimeLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LabelValue("Capitale stimato netto (${proj.yearsToRetirement} anni)", MoneyFormatter.format(proj.projectedNetAtRetirementCents))
            LabelValue("Rateizzazione INPS prevista", "${proj.inpsInstallmentsCount} ${if (proj.inpsInstallmentsCount == 1) "rata" else "rate"}")
            Text(proj.inpsScheduleSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider()
            Text(proj.esperoAdvantageSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun TfrContractRowCard(
    item: TfrContractItem,
    onCycleStatus: (String, TfrLiquidationStatus) -> Unit,
) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val endTxt = item.endDate?.format(ShortDateFmt) ?: "In corso"
                    Text(
                        text = "${item.startDate.format(ShortDateFmt)} – $endTxt · ${item.daysWorked} gg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveTextButton(onClick = { onCycleStatus(item.contractKey, item.status) }) {
                    val accent = when {
                        item.isOverdue -> Accent.TERTIARY
                        item.status == TfrLiquidationStatus.LIQUIDATO -> Accent.PRIMARY
                        item.status == TfrLiquidationStatus.IN_ESPERO -> Accent.SECONDARY
                        else -> Accent.NEUTRAL
                    }
                    Pill(item.status.label, accent)
                }
            }
            LabelValue("TFR netto stimato", "${MoneyFormatter.format(item.estimatedNetTfrCents)} (lordo ${MoneyFormatter.format(item.estimatedGrossTfrCents)})")
            val payoutFrom = item.expectedPayoutFrom
            val payoutTo = item.expectedPayoutTo
            if (payoutFrom != null && payoutTo != null && item.status == TfrLiquidationStatus.IN_ATTESA_INPS) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (item.isOverdue) Icons.Filled.Warning else Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = if (item.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (item.isOverdue) {
                            "Oltre 15 mesi (atteso entro ${payoutTo.format(MonthYearFmt)}) — verifica su MyINPS"
                        } else {
                            "Finestra liquidazione INPS: ${payoutFrom.format(MonthYearFmt)} – ${payoutTo.format(MonthYearFmt)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AddContributionPeriodDialog(
    onSave: (List<ContributionPeriod>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var fund by remember { mutableStateOf(ContributionFund.PRIVATO_FPLD) }
    var startYearText by remember { mutableStateOf((LocalDate.now().year - 3).toString()) }
    var endYearText by remember { mutableStateOf((LocalDate.now().year - 1).toString()) }
    var weeksText by remember { mutableStateOf("52") }
    var grossText by remember { mutableStateOf("22000") }
    var labelText by remember { mutableStateOf("") }
    var statusNote by remember { mutableStateOf<String?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            statusNote = "Impossibile leggere il PDF selezionato."
            return@rememberLauncherForActivityResult
        }
        val parsed = FiscalPdfParser.parseInpsExtract(bytes)
        if (parsed.periods.isEmpty()) {
            statusNote = "Nessun periodo riconosciuto nel PDF (puoi inserirlo a mano qui sotto)."
        } else {
            onSave(parsed.periods)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aggiungi Contributi (Privato / Cassa / INPS)") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                ExpressiveFilledTonalButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Text(" Importa Estratto Conto INPS (PDF offline)")
                }
                if (statusNote != null) {
                    Text(statusNote!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                HorizontalDivider()
                ChoiceChips(
                    options = listOf(
                        ContributionFund.PRIVATO_FPLD,
                        ContributionFund.GESTIONE_SEPARATA,
                        ContributionFund.CASSA_PROFESSIONALE,
                        ContributionFund.FIGURATIVI_NASPI,
                        ContributionFund.RISCATTO_LAUREA,
                    ),
                    selected = fund,
                    label = {
                        when (it) {
                            ContributionFund.PRIVATO_FPLD -> "Privato FPLD"
                            ContributionFund.GESTIONE_SEPARATA -> "Gest. Separata"
                            ContributionFund.CASSA_PROFESSIONALE -> "Cassa Prof."
                            ContributionFund.FIGURATIVI_NASPI -> "NASpI / Fig."
                            ContributionFund.RISCATTO_LAUREA -> "Laurea"
                            ContributionFund.PUBBLICO_INPDAP -> "Pubblico"
                        }
                    },
                    onSelected = { fund = it },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    KoradestTextField(
                        value = startYearText,
                        onValueChange = { startYearText = it.filter(Char::isDigit).take(4) },
                        label = "Anno inizio",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    KoradestTextField(
                        value = endYearText,
                        onValueChange = { endYearText = it.filter(Char::isDigit).take(4) },
                        label = "Anno fine",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                KoradestTextField(
                    value = weeksText,
                    onValueChange = { weeksText = it.filter(Char::isDigit).take(4) },
                    label = "Settimane totali (52 = 1 anno)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                KoradestTextField(
                    value = grossText,
                    onValueChange = { grossText = it },
                    label = "Reddito annuo lordo medio (€)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                KoradestTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = "Descrizione (es. Studio legale / Azienda)",
                )
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = {
                    val sYear = startYearText.toIntOrNull()?.coerceIn(1975, 2040) ?: LocalDate.now().year
                    val eYear = endYearText.toIntOrNull()?.coerceIn(sYear, 2045) ?: sYear
                    val weeks = weeksText.toIntOrNull()?.coerceAtLeast(1) ?: ((eYear - sYear + 1) * 52)
                    val grossCents = grossText.replace(".", "").replace(',', '.').toDoubleOrNull()
                        ?.let { (it * 100.0).roundToLong() } ?: 0L
                    val period = ContributionPeriod(
                        id = UUID.randomUUID().toString(),
                        startDate = LocalDate.of(sYear, 1, 1),
                        endDate = LocalDate.of(eYear, 12, 31),
                        fund = fund,
                        weeks = weeks,
                        annualGrossCents = grossCents,
                        label = labelText.trim().ifBlank { "${fund.label} ($sYear–$eYear)" },
                    )
                    onSave(listOf(period))
                    onDismiss()
                },
            ) { Text("Salva") }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text("Annulla") } },
    )
}
