package com.nunziotech.koradest.feature.home.advisor

import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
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
                ExpressiveButton(
                    onClick = onOpenExtraCu,
                    modifier = mod.heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(stringResource(R.string.advisor_ui_altra_cu_naspi))
                }
            },
            second = { mod ->
                ExpressiveFilledTonalButton(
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
                    ExpressiveIconButton(onClick = { onRemoveExtraCu(cu.id) }) {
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
                    ExpressiveIconButton(onClick = { onRemoveFiled730(rec.taxYear) }) {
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
internal fun FindingCard(finding: AdvisorFinding) {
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
internal fun DeductionLineCard(line: DeductionLine) {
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
internal fun YearSnapshotCard(snap: YearlyTaxSnapshot) {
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

internal data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
