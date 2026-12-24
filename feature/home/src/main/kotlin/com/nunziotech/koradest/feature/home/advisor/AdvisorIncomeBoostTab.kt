package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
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
import com.nunziotech.koradest.core.domain.calc.CompatibilityRule
import com.nunziotech.koradest.core.domain.calc.ExtraTaskNetComparison
import com.nunziotech.koradest.core.domain.calc.IncomeBoostReport
import com.nunziotech.koradest.core.domain.calc.LostMoneyOpportunity
import com.nunziotech.koradest.core.model.SideIncomeProfile
import com.nunziotech.koradest.core.model.SideJobKind
import kotlin.math.roundToInt

internal fun LazyListScope.incomeBoostTabItems(
    report: IncomeBoostReport?,
    sideProfile: SideIncomeProfile,
    onUpdateSideIncome: (SideJobKind?, Long?, Boolean?, Int?, Int?) -> Unit,
    onCreateTaxGoal: (Long) -> Unit,
) {
    if (report == null) return

    item(key = "boost_hero") {
        IncomeBoostHeroCard(report)
    }

    if (report.opportunities.isNotEmpty()) {
        item(key = "sec_radar") {
            GroupTitle("Radar Soldi Persi & Risparmi", trailing = "${report.opportunities.size}")
        }
        items(report.opportunities, key = { "opp_${it.id}" }) { opp ->
            OpportunityCard(opp)
        }
    }

    item(key = "sec_side_job") {
        GroupTitle("Secondo Lavoro, P.IVA & Scudo Multi-CU")
    }
    item(key = "side_job_card") {
        SideJobSimulatorCard(
            profile = sideProfile,
            report = report,
            onUpdate = onUpdateSideIncome,
            onCreateTaxGoal = onCreateTaxGoal,
        )
    }

    item(key = "sec_extra_rank") {
        GroupTitle("Classifica Netto Reale Incarichi Extra")
    }
    items(report.extraTaskRankings, key = { "task_${it.id}" }) { task ->
        ExtraTaskRankingCard(task)
    }

    item(key = "sec_compat") {
        GroupTitle("Regole Compatibilità PA (Art. 53 / 508)")
    }
    items(report.compatibilityRules, key = { "rule_${it.title}" }) { rule ->
        CompatibilityRuleCard(rule)
    }
}

@Composable
private fun IncomeBoostHeroCard(report: IncomeBoostReport) {
    GradientCard(colors = Gradients.Emerald, watermark = Icons.AutoMirrored.Filled.TrendingUp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text("Potenziale recupero & ottimizzazione", style = MaterialTheme.typography.labelLarge, color = OnGradient)
            FittedSingleLineText(
                text = if (report.totalPotentialAnnualGainCents > 0L) {
                    "+${MoneyFormatter.format(report.totalPotentialAnnualGainCents)}"
                } else {
                    "Ottimizza extra e 2° lavoro"
                },
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
                minFontSize = 18.sp,
            )
            Text(
                text = if (report.opportunities.isNotEmpty()) {
                    "Trovate ${report.opportunities.size} leve immediate tra ricostruzione, bonus, prestiti INPS e TFR arretrato."
                } else {
                    "Confronta il netto reale di PNRR, ore eccedenti, ripetizioni al 15% e libera professione forfettaria."
                },
                style = MaterialTheme.typography.bodySmall,
                color = OnGradient.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
private fun OpportunityCard(opp: LostMoneyOpportunity) {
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
                Text(opp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Pill("+${MoneyFormatter.format(opp.estimatedAmountCents)}", Accent.PRIMARY)
            }
            Text(opp.periodLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(opp.summary, style = MaterialTheme.typography.bodySmall)
            Text("Azione: ${opp.actionHint}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(opp.legalReference, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SideJobSimulatorCard(
    profile: SideIncomeProfile,
    report: IncomeBoostReport,
    onUpdate: (SideJobKind?, Long?, Boolean?, Int?, Int?) -> Unit,
    onCreateTaxGoal: (Long) -> Unit,
) {
    val sim = report.sideJobSimulation
    val presetGrosses = listOf(0L, 250_000L, 500_000L, 1_000_000L, 1_500_000L, 2_500_000L)

    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.WorkOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Simulatore Secondo Lavoro & Multi-CU", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            ChoiceChips(
                options = SideJobKind.entries,
                selected = profile.kind,
                label = {
                    when (it) {
                        SideJobKind.NONE -> "Nessuno"
                        SideJobKind.PRIVATE_LESSONS_15 -> "Ripetizioni 15%"
                        SideJobKind.FORFETTARIO_PIVA -> "P.IVA Forfettario"
                        SideJobKind.OCCASIONAL_UNDER_5K -> "Occasionale"
                        SideJobKind.SECOND_EMPLOYMENT_CU -> "2ª CU / Altro"
                    }
                },
                onSelected = { newKind ->
                    val defaultGross = if (newKind != SideJobKind.NONE && profile.expectedAnnualGrossCents == 0L) 500_000L else null
                    onUpdate(newKind, defaultGross, null, null, null)
                },
            )
            if (profile.kind != SideJobKind.NONE) {
                Text("Compenso lordo annuo stimato", style = MaterialTheme.typography.labelLarge)
                ChoiceChips(
                    options = presetGrosses.filter { it > 0L },
                    selected = profile.expectedAnnualGrossCents,
                    label = { "${it / 100} €" },
                    onSelected = { onUpdate(null, it, null, null, null) },
                )
                if (profile.kind == SideJobKind.FORFETTARIO_PIVA) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Aliquota start-up 5% (primi 5 anni)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = profile.startupFivePercent,
                            onCheckedChange = { onUpdate(null, null, it, null, null) },
                        )
                    }
                }
                HorizontalDivider()
                if (sim.forfettarioCapExceeded) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = "Soglia 35.000 € da lavoro dipendente superata: possibile decadenza dal Forfettario.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                LabelValue("Netto reale stimato", "${MoneyFormatter.format(sim.netAnnualCents)}/anno (${MoneyFormatter.format(sim.netMonthlyCents)}/mese)")
                LabelValue("Tasse & contributi stimati", MoneyFormatter.format(sim.taxAndContribCents))
                if (sim.flatTaxSavingVsOrdinaryCents > 0L) {
                    LabelValue("Risparmio vs IRPEF ordinaria", "+${MoneyFormatter.format(sim.flatTaxSavingVsOrdinaryCents)}/anno")
                }
                if (sim.monthlyTaxSetAsideCents > 0L) {
                    LabelValue("Accantonamento consigliato", "${MoneyFormatter.format(sim.monthlyTaxSetAsideCents)}/mese")
                }
                Text(sim.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Text(sim.authorizationNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (report.multiCuRecommendedMonthlySetAsideCents > 0L) {
                HorizontalDivider()
                ExpressiveFilledTonalButton(
                    onClick = { onCreateTaxGoal(report.multiCuRecommendedMonthlySetAsideCents) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Savings, contentDescription = null)
                    Text(" Crea Salvadanaio Tasse (${MoneyFormatter.format(report.multiCuRecommendedMonthlySetAsideCents)}/mese) in Bilancio")
                }
            }
        }
    }
}

@Composable
private fun ExtraTaskRankingCard(task: ExtraTaskNetComparison) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                val badge = task.netHourlyCents?.let { "${MoneyFormatter.format(it)}/h netti" }
                    ?: "${MoneyFormatter.format(task.netTotalCents)} netti"
                Pill(badge, if (task.crossesBracket) Accent.TERTIARY else Accent.PRIMARY)
            }
            LabelValue("Lordo → Netto in tasca", "${task.grossLabel} → ${MoneyFormatter.format(task.netTotalCents)} (tasse ${task.effectiveTaxPercent.roundToInt()}%)")
            if (task.crossesBracket) {
                Text(
                    text = "Attenzione: questo extra fa superare lo scaglione IRPEF corrente.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun CompatibilityRuleCard(rule: CompatibilityRule) {
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(rule.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(rule.requirement, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(rule.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
