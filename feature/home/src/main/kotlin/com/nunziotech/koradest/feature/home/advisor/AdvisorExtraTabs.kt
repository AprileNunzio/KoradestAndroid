package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.feature.home.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
import com.nunziotech.koradest.core.domain.calc.AranAuditStatus
import com.nunziotech.koradest.core.domain.calc.AranPayAuditResult
import com.nunziotech.koradest.core.domain.calc.AranPayTableAuditor
import com.nunziotech.koradest.core.domain.calc.AranRoleGroup
import com.nunziotech.koradest.core.domain.calc.DeadlineUrgency
import com.nunziotech.koradest.core.domain.calc.FiscalAdvisoryReport
import com.nunziotech.koradest.core.domain.calc.FiscalDeadline
import com.nunziotech.koradest.core.domain.calc.FiscalWhatIfSimulator
import com.nunziotech.koradest.core.domain.calc.IseeChecklistSummary
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DeadlineFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ITALY)

internal fun LazyListScope.simulatorAndAranTabItems(
    report: FiscalAdvisoryReport,
    aranAudit: AranPayAuditResult?,
    autoDetectedStepYears: Int?,
    surtaxRate: Double?,
    onSelectAranProfile: (AranRoleGroup?, Int?) -> Unit,
) {
    if (aranAudit != null) {
        item(key = "aran_audit_card") {
            AranAuditSection(aranAudit, autoDetectedStepYears, onSelectAranProfile)
        }
    }

    item(key = "what_if_extra_task") {
        val currentIncome = report.yearlyHistory
            .firstOrNull { it.taxYear == report.selectedYear }
            ?.totalIncomeCents
            ?.takeIf { it > 0L }
            ?: report.esperoSimulation.annualGrossCents
        WhatIfExtraTaskCard(
            baseIncomeCents = currentIncome,
            taxYear = report.selectedYear,
            surtaxRate = surtaxRate,
        )
    }

    item(key = "what_if_espero_topup") {
        val currentIncome = report.yearlyHistory
            .firstOrNull { it.taxYear == report.selectedYear }
            ?.totalIncomeCents
            ?.takeIf { it > 0L }
            ?: report.esperoSimulation.annualGrossCents
        val alreadyEspero = report.yearlyHistory
            .firstOrNull { it.taxYear == report.selectedYear }
            ?.fondoEsperoCents ?: 0L
        WhatIfEsperoTopUpCard(
            baseIncomeCents = currentIncome,
            alreadyContributedCents = alreadyEspero,
            taxYear = report.selectedYear,
        )
    }
}

internal fun LazyListScope.deadlinesSectionItems(
    deadlines: List<FiscalDeadline>,
    maxItems: Int = deadlines.size,
) {
    if (deadlines.isEmpty()) return
    item(key = "sec_deadlines_$maxItems") {
        GroupTitle("Scadenzario Fiscale & Scuola", trailing = "${deadlines.size}")
    }
    items(deadlines.take(maxItems), key = { "dl_${maxItems}_${it.id}" }) { dl ->
        DeadlineCard(dl)
    }
}

internal fun LazyListScope.iseeChecklistItems(checklist: IseeChecklistSummary?) {
    if (checklist == null) return
    item(key = "isee_checklist_card") {
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.advisor_ui_checklist_dsu_isee_giacenza_media),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (checklist.accountsCount > 0) {
                    LabelValue(
                        "Saldo conti nel Bilancio (${checklist.accountsCount})",
                        MoneyFormatter.format(checklist.estimatedAccountsBalanceCents),
                    )
                }
                if (checklist.residualMortgageCents > 0L) {
                    LabelValue("Mutuo residuo (riduce ISEE)", MoneyFormatter.format(checklist.residualMortgageCents))
                }
                HorizontalDivider()
                checklist.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = if (item.ready) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (item.ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AranAuditSection(
    audit: AranPayAuditResult,
    autoDetectedStepYears: Int?,
    onSelectAranProfile: (AranRoleGroup?, Int?) -> Unit,
) {
    val (colors, badge) = when (audit.status) {
        AranAuditStatus.ALIGNED -> Gradients.Emerald to "Allineato ARAN"
        AranAuditStatus.POSSIBLE_UNDERPAYMENT -> Gradients.Sunset to "Verifica importo"
        AranAuditStatus.MISSING_ALLOWANCE -> Gradients.Sunset to "${audit.allowanceLabel} assente"
        AranAuditStatus.INSUFFICIENT_DATA -> Gradients.Ocean to "Tabellare CCNL"
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        GradientCard(colors = colors, watermark = Icons.Filled.Calculate) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Text(stringResource(R.string.advisor_ui_verifica_stipendio_vs_tabelle_aran, badge), style = MaterialTheme.typography.labelLarge, color = OnGradient)
                FittedSingleLineText(
                    text = stringResource(R.string.advisor_ui_mese, MoneyFormatter.format(audit.expectedMonthlyGrossTotalCents)),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                    minFontSize = 18.sp,
                )
                Text(
                    text = stringResource(R.string.advisor_ui_tabellare, MoneyFormatter.format(audit.expectedMonthlyBaseCents), audit.allowanceLabel, MoneyFormatter.format(audit.expectedMonthlyAllowanceCents)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient.copy(alpha = 0.92f),
                )
                Text(audit.summary, style = MaterialTheme.typography.bodySmall, color = OnGradient.copy(alpha = 0.9f))
            }
        }
        SurfaceCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(stringResource(R.string.advisor_ui_profilo_e_fascia_aran), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                ChoiceChips(
                    options = AranRoleGroup.entries,
                    selected = audit.roleGroup,
                    label = { it.label },
                    onSelected = { onSelectAranProfile(it, null) },
                )
                Text(stringResource(R.string.advisor_ui_fascia_di_anzianita_anni), style = MaterialTheme.typography.labelLarge)
                if (autoDetectedStepYears != null) {
                    Text(
                        text = if (audit.seniorityStepYears == autoDetectedStepYears) {
                            "Fascia $autoDetectedStepYears rilevata automaticamente dai tuoi servizi e assenze."
                        } else {
                            "Dai tuoi servizi risulta fascia $autoDetectedStepYears (stai simulando fascia ${audit.seniorityStepYears})."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                ChoiceChips(
                    options = AranPayTableAuditor.Steps,
                    selected = audit.seniorityStepYears,
                    label = { "Fascia $it" },
                    onSelected = { onSelectAranProfile(null, it) },
                )
                audit.observedMonthlyGrossCents?.let { obs ->
                    LabelValue("Ultimo cedolino NoiPA (lordo)", MoneyFormatter.format(obs))
                }
                if (audit.nextStepYears != null && audit.nextStepMonthlyGrossGainCents > 0L) {
                    LabelValue(
                        "Prossimo scatto (fascia ${audit.nextStepYears})",
                        "+${MoneyFormatter.format(audit.nextStepMonthlyGrossGainCents)}/mese lordi",
                    )
                }
                Text(audit.legalReference, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WhatIfExtraTaskCard(
    baseIncomeCents: Long,
    taxYear: Int,
    surtaxRate: Double?,
) {
    var selectedGrossCents by rememberSaveable { mutableLongStateOf(100_000L) }
    val sim = FiscalWhatIfSimulator.simulateExtraTask(
        selectedGrossCents,
        baseIncomeCents,
        taxYear,
        surtaxRate ?: FiscalWhatIfSimulator.DefaultSurtaxRate,
    )
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(
                text = stringResource(R.string.advisor_ui_simulatore_quanto_entra_netto_da),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            ChoiceChips(
                options = listOf(50_000L, 100_000L, 200_000L, 350_000L, 500_000L),
                selected = selectedGrossCents,
                label = { MoneyFormatter.format(it) },
                onSelected = { selectedGrossCents = it },
            )
            LabelValue("Netto reale stimato in tasca", MoneyFormatter.format(sim.netInPocketCents))
            LabelValue("Trattenuta INPS (9,15%)", "−${MoneyFormatter.format(sim.inpsCents)}")
            LabelValue("IRPEF marginale + addizionali", "−${MoneyFormatter.format(sim.irpefDeltaCents + sim.surtaxEstimateCents)}")
            LabelValue(
                "Pressione fiscale effettiva sull'incarico",
                String.format(Locale.ITALY, "%.1f%%", sim.effectiveTaxPercent),
            )
            Text(
                text = stringResource(R.string.advisor_extra_task_single_payslip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (sim.crossesBracketWarning) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text(
                        text = stringResource(R.string.advisor_ui_questo_compenso_fa_sconfinare_una),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun WhatIfEsperoTopUpCard(
    baseIncomeCents: Long,
    alreadyContributedCents: Long,
    taxYear: Int,
) {
    var extraCents by rememberSaveable { mutableLongStateOf(100_000L) }
    val sim = FiscalWhatIfSimulator.simulateEsperoTopUp(extraCents, alreadyContributedCents, baseIncomeCents, taxYear)
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(
                text = stringResource(R.string.advisor_ui_simulatore_versamento_volontario_fondo_espero),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            ChoiceChips(
                options = listOf(50_000L, 100_000L, 200_000L, 300_000L),
                selected = extraCents,
                label = { MoneyFormatter.format(it) },
                onSelected = { extraCents = it },
            )
            LabelValue("Risparmio IRPEF immediato (${sim.marginalRatePercent}%)", "+${MoneyFormatter.format(sim.irpefSavingCents)}")
            LabelValue("Costo reale netto di tasca tua", MoneyFormatter.format(sim.realNetCostCents))
            Text(
                text = stringResource(R.string.advisor_ui_quota_deducibile_applicata_entro_il, MoneyFormatter.format(sim.deductiblePortionCents)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DeadlineCard(dl: FiscalDeadline) {
    val accent = when (dl.urgency) {
        DeadlineUrgency.URGENT -> Accent.TERTIARY
        DeadlineUrgency.SOON -> Accent.SECONDARY
        DeadlineUrgency.UPCOMING -> Accent.PRIMARY
    }
    val daysLabel = when (dl.daysRemaining) {
        0L -> "Oggi"
        1L -> "Domani"
        else -> "Tra ${dl.daysRemaining} gg"
    }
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
                Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(dl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = DeadlineFmt.format(dl.dueDate),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Pill(daysLabel, accent)
            }
            Text(dl.description, style = MaterialTheme.typography.bodySmall)
            Text(dl.legalReference, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
