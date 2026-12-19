package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.feature.home.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.KoraMascotAvatar
import com.nunziotech.koradest.core.designsystem.rich.KoraMood
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.Stat
import com.nunziotech.koradest.core.designsystem.rich.StatGrid
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.AdvisorFinding
import com.nunziotech.koradest.core.domain.calc.AdvisorGuide
import com.nunziotech.koradest.core.domain.calc.AdvisorSeverity
import com.nunziotech.koradest.core.domain.calc.AdvisorVerdict
import com.nunziotech.koradest.core.domain.calc.DeductionLine
import com.nunziotech.koradest.core.domain.calc.EsperoSimulationResult
import com.nunziotech.koradest.core.domain.calc.EsperoVerdict
import com.nunziotech.koradest.core.domain.calc.FiscalAdvisoryReport
import com.nunziotech.koradest.core.domain.calc.FiscalRules
import com.nunziotech.koradest.core.domain.calc.YearlyTaxSnapshot
import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.FiscalDossier
import com.nunziotech.koradest.core.model.RentContractType
import java.util.Locale
import kotlin.math.abs

internal fun LazyListScope.overviewTabItems(
    report: FiscalAdvisoryReport,
    onOpenExtraCu: () -> Unit,
    onOpenIsee: () -> Unit,
    onOpenMedical: () -> Unit,
    onExportCafPdf: () -> Unit,
) {
    item(key = "hero_verdict") {
        val (colors, title, subtitle, headline) = when (report.verdict) {
            AdvisorVerdict.CREDIT_LIKELY -> Quad(
                Gradients.Emerald,
                "Stima 730 anno ${report.selectedYear}: a credito",
                "In base ai dati inseriti dovresti ricevere un rimborso dallo Stato.",
                "+${MoneyFormatter.format(report.estimated730OutcomeCents)}",
            )
            AdvisorVerdict.DEBT_RISK -> Quad(
                Gradients.Sunset,
                "Attenzione: possibile debito nel ${report.selectedYear}",
                "Rilevato rischio conguaglio IRPEF (es. più CU o ritenute inferiori al dovuto).",
                "−${MoneyFormatter.format(abs(report.estimated730OutcomeCents))}",
            )
            AdvisorVerdict.BALANCED -> Quad(
                Gradients.Ocean,
                "Situazione fiscale ${report.selectedYear} in equilibrio",
                "Le ritenute versate risultano allineate all'imposta stimata.",
                MoneyFormatter.format(report.estimated730OutcomeCents),
            )
            AdvisorVerdict.NEEDS_DATA -> Quad(
                Gradients.Slate,
                "Completa il tuo quadro fiscale ${report.selectedYear}",
                "Sincronizza NoiPA e inserisci spese mediche, ISEE o eventuali altre CU (es. NASpI).",
                "Dati parziali",
            )
        }
        val heroMood = when (report.verdict) {
            AdvisorVerdict.CREDIT_LIKELY -> KoraMood.CELEBRATING
            AdvisorVerdict.DEBT_RISK -> KoraMood.CONCERNED
            AdvisorVerdict.BALANCED -> KoraMood.HAPPY
            AdvisorVerdict.NEEDS_DATA -> KoraMood.THINKING
        }
        GradientCard(colors = colors, watermark = Icons.Filled.AccountBalance) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KoraMascotAvatar(mood = heroMood, size = 56.dp, contentDescription = null)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Text(title, style = MaterialTheme.typography.labelLarge, color = OnGradient)
                        FittedSingleLineText(
                            text = headline,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                            minFontSize = 18.sp,
                        )
                    }
                }
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = OnGradient.copy(alpha = 0.92f))
                if (report.potentialExtraRightsCents > 0L) {
                    Text(
                        text = stringResource(R.string.advisor_ui_altri_diritti_agevolazioni_stimati, MoneyFormatter.format(report.potentialExtraRightsCents)),
                        style = MaterialTheme.typography.labelLarge,
                        color = OnGradient,
                    )
                }
            }
        }
    }

    item(key = "quick_profile_actions") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            ResponsiveRowOrColumn(
                first = { mod ->
                    Button(
                        onClick = onOpenMedical,
                        modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.advisor_ui_farmaco_visita)) }
                },
                second = { mod ->
                    FilledTonalButton(
                        onClick = onOpenExtraCu,
                        modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.advisor_ui_altra_cu_pdf)) }
                },
            )
            ResponsiveRowOrColumn(
                first = { mod ->
                    OutlinedButton(
                        onClick = onExportCafPdf,
                        modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.advisor_ui_esporta_fascicolo_caf_pdf)) }
                },
                second = { mod ->
                    OutlinedButton(
                        onClick = onOpenIsee,
                        modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.advisor_ui_imposta_isee)) }
                },
            )
        }
    }

    item(key = "sec_credits") {
        GroupTitle("Hai diritto a dei soldi?", trailing = "${report.creditsOwedToUser.size}")
    }
    if (report.creditsOwedToUser.isEmpty()) {
        item(key = "no_credits") {
            SurfaceCard {
                Text(
                    text = stringResource(R.string.advisor_ui_nessun_credito_extra_rilevato_per, report.selectedYear),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(Spacing.M),
                )
            }
        }
    } else {
        items(report.creditsOwedToUser, key = { it.id }) { finding ->
            FindingCard(finding)
        }
    }

    item(key = "sec_debts") {
        GroupTitle("Devi dare soldi allo Stato? (Rischi)", trailing = "${report.debtsAndRisks.size}")
    }
    if (report.debtsAndRisks.isEmpty()) {
        item(key = "no_debts") {
            SurfaceCard {
                Text(
                    text = stringResource(R.string.advisor_ui_nessun_rischio_conguaglio_o_debito, report.selectedYear),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(Spacing.M),
                )
            }
        }
    } else {
        items(report.debtsAndRisks, key = { it.id }) { finding ->
            FindingCard(finding)
        }
    }
}

internal fun LazyListScope.reliefsTabItems(
    report: FiscalAdvisoryReport,
    dossier: FiscalDossier,
    onOpenIsee: () -> Unit,
    onOpenMedical: () -> Unit,
    onExportCafPdf: () -> Unit,
    onUpdateRentType: (RentContractType) -> Unit,
) {
    item(key = "medical_card") {
        val progress = if (report.hasLaw104Exemption) {
            1f
        } else {
            (report.medicalSpentCents.toFloat() / FiscalRules.MedicalFranchiseCents.toFloat()).coerceIn(0f, 1f)
        }
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.MedicalServices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.advisor_ui_medicine_spese_mediche, report.selectedYear),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                }
                LabelValue("Speso in Salute (tracciabile)", MoneyFormatter.format(report.medicalSpentCents))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text(
                    text = when {
                        report.hasLaw104Exemption -> "Legge 104 attiva: nessuna franchigia sulle spese sanitarie specifiche."
                        report.medicalFranchiseRemainingCents > 0L -> "Mancano ${MoneyFormatter.format(report.medicalFranchiseRemainingCents)} per superare la franchigia di 129,11 € e iniziare a recuperare il 19%."
                        else -> "Franchigia di 129,11 € superata! Ogni nuova medicina o visita ti fa recuperare il 19% sul 730."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ResponsiveRowOrColumn(
                    first = { mod ->
                        Button(
                            onClick = onOpenMedical,
                            modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                        ) { Text(stringResource(R.string.advisor_ui_registra_farmaco)) }
                    },
                    second = { mod ->
                        OutlinedButton(
                            onClick = onExportCafPdf,
                            modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                        ) { Text(stringResource(R.string.advisor_ui_esporta_pdf_caf)) }
                    },
                )
            }
        }
    }

    item(key = "isee_rent_card") {
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(stringResource(R.string.advisor_ui_isee_e_contratto_di_affitto), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LabelValue(
                    "ISEE attuale",
                    dossier.isee.valueCents?.let { "${MoneyFormatter.format(it)} (${dossier.isee.year ?: ""})" } ?: "Non inserito",
                )
                FilledTonalButton(
                    onClick = onOpenIsee,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.advisor_ui_aggiorna_valore_isee)) }
                Text(
                    text = stringResource(R.string.advisor_ui_tipologia_contratto_di_affitto_art),
                    style = MaterialTheme.typography.labelLarge,
                )
                ChoiceChips(
                    options = RentContractType.entries,
                    selected = dossier.rentType,
                    label = { type ->
                        when (type) {
                            RentContractType.FREE_MARKET -> "Canone libero"
                            RentContractType.AGREED_CANON -> "Canone concordato"
                            RentContractType.TRANSFERRED_WORKER -> "Fuori sede (≥100km)"
                            RentContractType.UNDER_31 -> "Giovani Under 31"
                        }
                    },
                    onSelected = onUpdateRentType,
                )
            }
        }
    }

    if (report.deductionLines.isNotEmpty()) {
        item(key = "sec_ded_lines") {
            GroupTitle(
                "Dettaglio detrazioni 730 (${report.selectedYear})",
                trailing = MoneyFormatter.format(report.totalDeductionsRecoveryCents),
            )
        }
        items(report.deductionLines, key = { it.id }) { line ->
            DeductionLineCard(line)
        }
    }

    item(key = "sec_reliefs") {
        GroupTitle("Agevolazioni e consigli personalizzati")
    }
    items(report.reliefsAndBenefits, key = { it.id }) { finding ->
        FindingCard(finding)
    }
}

internal fun LazyListScope.esperoTabItems(
    sim: EsperoSimulationResult,
    hiredAfter2019: Boolean,
    onUpdateEspero: (EsperoCompartment?, Int?, Int?, Boolean?) -> Unit,
    yearsAlreadyParticipated: Int,
    hiredBefore2001: Boolean,
    onUpdateEsperoHistory: (Int?, Boolean?) -> Unit,
) {
    item(key = "espero_verdict") {
        val (mood, pillAccent, badgeText) = when (sim.verdict) {
            EsperoVerdict.HIGHLY_RECOMMENDED -> Triple(KoraMood.CELEBRATING, Accent.PRIMARY, "Molto conveniente")
            EsperoVerdict.RECOMMENDED_PRUDENT -> Triple(KoraMood.HAPPY, Accent.SECONDARY, "Conviene (prudente)")
            EsperoVerdict.EVALUATE_CAREFULLY -> Triple(KoraMood.THINKING, Accent.TERTIARY, "Da valutare")
        }
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KoraMascotAvatar(mood = mood, size = 56.dp, contentDescription = null)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Pill(text = stringResource(R.string.advisor_ui_a_te_conviene_davvero, badgeText), accent = pillAccent)
                        Text(
                            text = sim.verdictTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    text = sim.verdictReason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    item(key = "espero_plain_language") {
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Text(
                    text = stringResource(R.string.advisor_ui_in_parole_semplicissime_coi_tuoi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.advisor_ui_ecco_cosa_succede_concretamente_ogni),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LabelValue(
                    "1. Metti tu dal cedolino (${sim.employeePercentBps / 100}%)",
                    "${MoneyFormatter.format(sim.monthlyEmployeeContributionCents)}/mese",
                )
                LabelValue(
                    "2. Lo Stato ti regala (+1% gratis)",
                    "+${MoneyFormatter.format(sim.monthlyEmployerFreeMatchCents)}/mese",
                )
                LabelValue(
                    "3. Paghi meno tasse IRPEF",
                    "~${MoneyFormatter.format(sim.annualTaxSavingCents)}/anno (${MoneyFormatter.format(sim.monthlyTaxSavingCents)}/mese)",
                )
                LabelValue(
                    "4. Il tuo TFR (6,91%) lavora nel fondo",
                    "${MoneyFormatter.format(sim.annualTfrQuotaCents)}/anno",
                )
            }
        }
    }

    item(key = "espero_hero") {
        GradientCard(colors = Gradients.Violet, watermark = Icons.Filled.Savings) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Text(
                    text = if (sim.enrolled) "Fondo Espero (Iscrizione rilevata)" else "Simulatore Fondo Espero vs TFR INPS",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnGradient,
                )
                FittedSingleLineText(
                    text = if (sim.netAdvantageCents >= 0L) "+${MoneyFormatter.format(sim.netAdvantageCents)}" else MoneyFormatter.format(sim.netAdvantageCents),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                    minFontSize = 18.sp,
                )
                Text(
                    text = stringResource(R.string.advisor_ui_vantaggio_netto_stimato_in_anni, sim.yearsToRetirement),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient.copy(alpha = 0.92f),
                )
            }
        }
    }

    if (sim.silentConsentAlert) {
        item(key = "espero_silent_consent") {
            FindingCard(
                AdvisorFinding(
                    id = "espero_aran_9m",
                    title = "Regola Silenzio-Assenso ARAN (9 mesi)",
                    summary = "Per i neoassunti a tempo indeterminato dal 2019 in poi, l'Accordo ARAN prevede l'adesione automatica al Fondo Espero dopo 9 mesi dall'informativa scolastica se non si comunica il diniego.",
                    actionHint = "Puoi aderire subito scegliendo il comparto che preferisci, oppure comunicare il diniego tramite NoiPA entro 9 mesi dall'informativa.",
                    legalReference = "Accordo ARAN 16/11/2023",
                    severity = AdvisorSeverity.WARNING,
                ),
            )
        }
    }

    item(key = "espero_stats") {
        StatGrid(
            listOf(
                Stat("Contributo Stato gratis (+1%)", "${MoneyFormatter.format(sim.annualEmployerFreeMatchCents)}/anno"),
                Stat("Risparmio IRPEF annuo", "${MoneyFormatter.format(sim.annualTaxSavingCents)}/anno"),
                Stat("Capitale netto Espero", MoneyFormatter.format(sim.projectedEsperoNetCents)),
                Stat("Capitale netto TFR INPS", MoneyFormatter.format(sim.projectedTfrNetCents)),
                Stat("Tassa finale Espero", String.format(Locale.ITALY, "%.1f%%", sim.esperoExitTaxPercent)),
                Stat("Tassa finale TFR INPS", "≥ ${sim.tfrExitTaxPercent}%"),
            ),
        )
    }

    item(key = "espero_controls") {
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(stringResource(R.string.advisor_ui_personalizza_la_simulazione), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.advisor_ui_comparto_di_investimento), style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = EsperoCompartment.entries,
                    selected = sim.compartment,
                    label = { c ->
                        when (c) {
                            EsperoCompartment.GARANZIA -> "Garanzia (prudente)"
                            EsperoCompartment.CRESCITA -> "Crescita (bilanciato)"
                            EsperoCompartment.DINAMICO -> "Dinamico (lungo termine)"
                        }
                    },
                    onSelected = { onUpdateEspero(it, null, null, null) },
                )
                Text(stringResource(R.string.advisor_ui_tuo_contributo_mensile), style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = listOf(100, 200, 300, 500),
                    selected = sim.employeePercentBps,
                    label = { "${it / 100}%" },
                    onSelected = { onUpdateEspero(null, it, null, null) },
                )
                Text(stringResource(R.string.advisor_ui_anni_mancanti_alla_pensione), style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = listOf(5, 10, 15, 20, 30),
                    selected = sim.yearsToRetirement,
                    label = { "$it anni" },
                    onSelected = { onUpdateEspero(null, null, it, null) },
                )
                Text(stringResource(R.string.advisor_espero_years_enrolled), style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = listOf(0, 3, 5, 10, 15, 20),
                    selected = yearsAlreadyParticipated,
                    label = { it.toString() },
                    onSelected = { onUpdateEsperoHistory(it, null) },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.advisor_ui_assunto_di_ruolo_dal_2019),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = hiredAfter2019,
                        onCheckedChange = { onUpdateEspero(null, null, null, it) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.advisor_espero_hired_before_2001),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = hiredBefore2001,
                        onCheckedChange = { onUpdateEsperoHistory(null, it) },
                    )
                }
                LabelValue(
                    "Capienza deducibile residua (su 5.164,57 €)",
                    MoneyFormatter.format(sim.remainingDeductibleHeadroomCents),
                )
            }
        }
    }

    item(key = "espero_comparison") {
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = stringResource(R.string.advisor_ui_confronto_diretto_fondo_espero_vs),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                sim.comparisonRows.forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Text(
                            text = row.topic,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.advisor_ui_fondo_espero, row.esperoValue),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.advisor_ui_tfr_in_inps, row.tfrInpsValue),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    item(key = "espero_pros") {
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Text(stringResource(R.string.advisor_ui_pro_reali_del_fondo_espero), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                sim.pros.forEach { pro ->
                    Text("• $pro", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    item(key = "espero_cons") {
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Text(stringResource(R.string.advisor_ui_contro_e_aspetti_da_valutare), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                sim.cons.forEach { con ->
                    Text("• $con", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    item(key = "espero_faqs") {
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = stringResource(R.string.advisor_ui_domande_frequenti_spiegate_semplice),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                sim.faqs.forEachIndexed { idx, faq ->
                    if (idx > 0) HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Text(
                            text = faq.question,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = faq.answer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.historyTabItems(
    report: FiscalAdvisoryReport,
    dossier: FiscalDossier,
    onOpenExtraCu: () -> Unit,
    onOpenFiled730: () -> Unit,
    onRemoveExtraCu: (String) -> Unit,
    onRemoveFiled730: (Int) -> Unit,
) {
    item(key = "history_actions") {
        ResponsiveRowOrColumn(
            first = { mod ->
                Button(
                    onClick = onOpenExtraCu,
                    modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(stringResource(R.string.advisor_ui_altra_cu_naspi))
                }
            },
            second = { mod ->
                FilledTonalButton(
                    onClick = onOpenFiled730,
                    modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(stringResource(R.string.advisor_ui_registra_730))
                }
            },
        )
    }

    item(key = "sec_timeline") {
        GroupTitle("Confronto multi-anno (CU, 730, Cedolini)")
    }
    items(report.yearlyHistory, key = { "yr_${it.taxYear}" }) { snap ->
        YearSnapshotCard(snap)
    }

    if (dossier.extraCus.isNotEmpty()) {
        item(key = "sec_extra_cus") {
            GroupTitle("Altre CU inserite", trailing = "${dossier.extraCus.size}")
        }
        items(dossier.extraCus, key = { "cu_${it.id}" }) { cu ->
            SurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Text("${cu.taxYear} · ${cu.issuerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = stringResource(R.string.advisor_ui_reddito_irpef, MoneyFormatter.format(cu.employmentIncomeCents), MoneyFormatter.format(cu.irpefWithheldCents)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onRemoveExtraCu(cu.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.advisor_ui_elimina_cu))
                    }
                }
            }
        }
    }

    if (dossier.filed730s.isNotEmpty()) {
        item(key = "sec_filed_730") {
            GroupTitle("730 presentati registrati", trailing = "${dossier.filed730s.size}")
        }
        items(dossier.filed730s, key = { "f730_${it.taxYear}" }) { rec ->
            SurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        val outcomeStr = if (rec.outcomeCents >= 0L) "+${MoneyFormatter.format(rec.outcomeCents)} (credito)"
                        else "−${MoneyFormatter.format(abs(rec.outcomeCents))} (debito)"
                        Text(stringResource(R.string.advisor_ui_730_anno, rec.taxYear, outcomeStr), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = stringResource(R.string.advisor_ui_reddito_detrazioni, MoneyFormatter.format(rec.totalIncomeCents), MoneyFormatter.format(rec.totalDeductionsCents)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (rec.notes.isNotBlank()) {
                            Text(rec.notes, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    IconButton(onClick = { onRemoveFiled730(rec.taxYear) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.advisor_ui_elimina_730))
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.guidesTabItems(guides: List<AdvisorGuide>) {
    item(key = "guides_header") {
        GroupTitle("Normative ARAN, CCNL & Fisco spiegate semplice")
    }
    items(guides, key = { it.id }) { guide ->
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(guide.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(guide.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Pill(guide.legalReference, Accent.SECONDARY)
                HorizontalDivider()
                guide.bullets.forEach { bullet ->
                    Text("• $bullet", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun FindingCard(finding: AdvisorFinding) {
    val (icon, accent, tint) = when (finding.severity) {
        AdvisorSeverity.POSITIVE -> Triple(Icons.Filled.CheckCircle, Accent.PRIMARY, MaterialTheme.colorScheme.primary)
        AdvisorSeverity.WARNING -> Triple(Icons.Filled.Warning, Accent.TERTIARY, MaterialTheme.colorScheme.tertiary)
        AdvisorSeverity.CRITICAL -> Triple(Icons.Filled.Error, Accent.TERTIARY, MaterialTheme.colorScheme.error)
        AdvisorSeverity.INFO -> Triple(Icons.Filled.Info, Accent.NEUTRAL, MaterialTheme.colorScheme.secondary)
    }
    val largeFont = isLargeFontScale()
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            if (largeFont) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, contentDescription = null, tint = tint)
                    Text(finding.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }
                finding.amountCents?.let { amount ->
                    Pill(MoneyFormatter.format(amount), accent)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, contentDescription = null, tint = tint)
                    Text(finding.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    finding.amountCents?.let { amount ->
                        Pill(MoneyFormatter.format(amount), accent)
                    }
                }
            }
            Text(finding.summary, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(R.string.advisor_ui_cosa_fare, finding.actionHint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.advisor_ui_riferimento, finding.legalReference),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DeductionLineCard(line: DeductionLine) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            LabelValue(line.label, "+${MoneyFormatter.format(line.estimatedRecoveryCents)}")
            Text(
                text = stringResource(R.string.advisor_ui_speso_ammissibile, MoneyFormatter.format(line.spentCents), MoneyFormatter.format(line.eligibleCents)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(line.note, style = MaterialTheme.typography.bodySmall)
            Text(line.legalReference, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun YearSnapshotCard(snap: YearlyTaxSnapshot) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.advisor_ui_anno, snap.taxYear), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (snap.multiCuRisk) {
                    Pill("${snap.cuCount} CU", Accent.TERTIARY)
                } else if (snap.cuCount > 0) {
                    Pill("${snap.cuCount} CU", Accent.PRIMARY)
                }
            }
            LabelValue("Reddito complessivo", MoneyFormatter.format(snap.totalIncomeCents))
            if (snap.extraIncomeCents > 0L) {
                LabelValue("di cui CU extra (es. NASpI)", MoneyFormatter.format(snap.extraIncomeCents))
            }
            LabelValue(
                "IRPEF trattenuta",
                "${MoneyFormatter.format(snap.totalIrpefWithheldCents)} (${String.format(Locale.ITALY, "%.1f%%", snap.effectiveTaxRatePercent)})",
            )
            LabelValue("Recupero spese 730", MoneyFormatter.format(snap.total730RecoveryCents))
            val estLabel = if (snap.estimated730OutcomeCents >= 0L) {
                "+${MoneyFormatter.format(snap.estimated730OutcomeCents)} (credito)"
            } else {
                "−${MoneyFormatter.format(abs(snap.estimated730OutcomeCents))} (debito)"
            }
            LabelValue("Esito 730 stimato", estLabel)
            snap.filed730?.let { filed ->
                val filedLabel = if (filed.outcomeCents >= 0L) "+${MoneyFormatter.format(filed.outcomeCents)}"
                else "−${MoneyFormatter.format(abs(filed.outcomeCents))}"
                LabelValue("730 reale presentato", filedLabel)
            }
            if (snap.severanceCents > 0L) {
                LabelValue("TFR / Indennità CU", MoneyFormatter.format(snap.severanceCents))
            }
            if (snap.payslipVsCuMismatch) {
                Text(
                    text = stringResource(R.string.advisor_ui_nota_scostamento_tra_somma_cedolini, snap.payslipCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
