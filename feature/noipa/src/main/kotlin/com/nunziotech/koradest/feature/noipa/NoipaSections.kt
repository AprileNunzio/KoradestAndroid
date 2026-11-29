package com.nunziotech.koradest.feature.noipa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.domain.calc.PayslipAnalytics
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun ProfileCard(profile: NoipaProfile) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
            Text(profile.qualification, style = MaterialTheme.typography.bodyMedium)
            if (profile.ibanLastFour.isNotBlank()) {
                Text(
                    text = stringResource(R.string.noipa_iban_last_four, profile.ibanLastFour),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun YearAnalytics(
    payslips: List<Payslip>,
    selectedYear: Int?,
    onYearSelected: (Int) -> Unit,
) {
    val years = remember(payslips) { PayslipAnalytics.years(payslips) }
    val year = selectedYear ?: years.firstOrNull() ?: return
    val breakdown = remember(payslips, year) { PayslipAnalytics.breakdown(payslips, year) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            years.forEach { candidate ->
                FilterChip(
                    selected = candidate == year,
                    onClick = { onYearSelected(candidate) },
                    label = { Text(candidate.toString()) },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                )
            }
        }
        KpiCard(
            label = stringResource(R.string.noipa_year_net, year),
            value = MoneyFormatter.format(breakdown.netCents),
            supporting = pluralStringResource(R.plurals.noipa_payslip_count, breakdown.payslipCount, breakdown.payslipCount),
        )
        if (payslips.any { it.referenceMonth.year == year && it.hasBreakdown }) {
            KpiCard(label = stringResource(R.string.noipa_year_gross), value = MoneyFormatter.format(breakdown.grossCents))
            KpiCard(label = stringResource(R.string.noipa_year_deductions), value = MoneyFormatter.format(breakdown.deductionsCents))
        }
        breakdown.topDeductions.forEach { (description, cents) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.M),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = Spacing.S))
                AmountText(cents = cents, type = MovementType.EXPENSE, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
internal fun PayslipRow(payslip: Payslip, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .semantics { role = Role.Button },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.M),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(monthTitle(payslip.referenceMonth), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = payslip.issueType,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AmountText(cents = payslip.netCents, type = MovementType.INCOME)
        }
    }
}

@Composable
internal fun CertificateRow(certificate: TaxCertificate, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .semantics { role = Role.Button },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.noipa_cu_title, certificate.taxYear), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.noipa_view_pdf),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listOf(
                R.string.noipa_cu_income to certificate.employmentIncomeCents,
                R.string.noipa_cu_irpef to certificate.irpefWithheldCents,
                R.string.noipa_cu_regional to certificate.regionalSurtaxCents,
                R.string.noipa_cu_municipal to certificate.municipalSurtaxCents,
            ).filter { it.second != 0L }.forEach { (label, cents) -> LabeledAmount(stringResource(label), cents) }
        }
    }
}

@Composable
internal fun UpcomingRow(payment: UpcomingPayment) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.M),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(payment.installment, style = MaterialTheme.typography.titleMedium)
                payment.payableOn?.let { date: LocalDate ->
                    Text(
                        text = stringResource(R.string.noipa_payable_on, date.format(formatter)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (payment.status.isNotBlank()) {
                    Text(payment.status, style = MaterialTheme.typography.bodySmall)
                }
            }
            AmountText(cents = payment.netCents, type = MovementType.INCOME)
        }
    }
}

@Composable
internal fun LabeledAmount(label: String, cents: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = Spacing.S))
        AmountText(cents = cents, style = MaterialTheme.typography.bodyMedium)
    }
}

internal fun monthTitle(month: YearMonth): String =
    month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.titlecase() } + " " + month.year
