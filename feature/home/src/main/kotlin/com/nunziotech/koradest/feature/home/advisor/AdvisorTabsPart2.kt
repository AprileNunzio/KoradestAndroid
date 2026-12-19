package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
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
                    ExpressiveSwitch(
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
                    ExpressiveSwitch(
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
