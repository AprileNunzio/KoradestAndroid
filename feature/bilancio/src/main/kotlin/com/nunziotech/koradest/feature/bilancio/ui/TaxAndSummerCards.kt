package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.SummerFundPlan
import com.nunziotech.koradest.core.domain.calc.Tax730Summary
import com.nunziotech.koradest.feature.bilancio.R

@Composable
internal fun Tax730Card(summary: Tax730Summary, hidden: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val report = com.nunziotech.koradest.core.domain.calc.Tax730Calculator.buildCafReport(summary, emptyList())
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(report.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.budget_730_title, summary.taxYear), style = MaterialTheme.typography.titleMedium)
            if (summary.medicalCents > 0L) {
                LabelValue(stringResource(R.string.budget_730_medical), money(summary.medicalCents, hidden))
            }
            if (summary.educationCents > 0L) {
                LabelValue(stringResource(R.string.budget_730_education), money(summary.educationCents, hidden))
            }
            if (summary.insuranceCents > 0L) {
                LabelValue(stringResource(R.string.budget_730_insurance), money(summary.insuranceCents, hidden))
            }
            if (summary.mortgageInterestCents > 0L) {
                LabelValue(stringResource(R.string.budget_730_mortgage), money(summary.mortgageInterestCents, hidden))
            }
            if (summary.otherDeductibleCents > 0L) {
                LabelValue(stringResource(R.string.budget_730_other), money(summary.otherDeductibleCents, hidden))
            }
            if (summary.fondoEsperoCents > 0L) {
                LabelValue(stringResource(R.string.budget_730_espero), money(summary.fondoEsperoCents, hidden))
            }
            if (summary.untraceableExcludedCents > 0L) {
                LabelValue(stringResource(R.string.budget_730_untraceable), money(summary.untraceableExcludedCents, hidden))
            }
            LabelValue(stringResource(R.string.budget_730_eligible), money(summary.totalEligibleCents, hidden))
            LabelValue(stringResource(R.string.budget_730_recovery), money(summary.estimatedRecoveryCents, hidden))
            summary.certificate?.let { cu ->
                LabelValue(stringResource(R.string.budget_730_cu_income), money(cu.employmentIncomeCents, hidden))
                LabelValue(stringResource(R.string.budget_730_cu_irpef), money(cu.irpefWithheldCents, hidden))
            }
            androidx.compose.material3.OutlinedButton(
                onClick = { exportLauncher.launch("koradest-730-${summary.taxYear}.txt") },
            ) {
                Text(stringResource(R.string.budget_730_export_caf))
            }
            Explanation(stringResource(R.string.budget_730_hint))
        }
    }
}

@Composable
internal fun SummerFundCard(plan: SummerFundPlan, hidden: Boolean) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.budget_summer_title), style = MaterialTheme.typography.titleMedium)
            LabelValue(stringResource(R.string.budget_summer_target), money(plan.targetTwoMonthsCents, hidden))
            LabelValue(
                stringResource(R.string.budget_summer_monthly),
                money(plan.monthlySavingSuggestedCents, hidden),
            )
            Explanation(
                stringResource(
                    R.string.budget_summer_hint,
                    pluralStringResource(R.plurals.budget_months, plan.monthsUntilJuly, plan.monthsUntilJuly),
                ),
            )
        }
    }
}
