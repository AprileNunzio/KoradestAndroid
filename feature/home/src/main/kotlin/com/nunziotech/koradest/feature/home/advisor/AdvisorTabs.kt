package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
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
                    ExpressiveButton(
                        onClick = onOpenMedical,
                        modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.advisor_ui_farmaco_visita)) }
                },
                second = { mod ->
                    ExpressiveFilledTonalButton(
                        onClick = onOpenExtraCu,
                        modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.advisor_ui_altra_cu_pdf)) }
                },
            )
            ResponsiveRowOrColumn(
                first = { mod ->
                    ExpressiveOutlinedButton(
                        onClick = onExportCafPdf,
                        modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.advisor_ui_esporta_fascicolo_caf_pdf)) }
                },
                second = { mod ->
                    ExpressiveOutlinedButton(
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
                ExpressiveLinearProgress(progress = { progress }, modifier = Modifier.fillMaxWidth())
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
                        ExpressiveButton(
                            onClick = onOpenMedical,
                            modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                        ) { Text(stringResource(R.string.advisor_ui_registra_farmaco)) }
                    },
                    second = { mod ->
                        ExpressiveOutlinedButton(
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
                ExpressiveFilledTonalButton(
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
