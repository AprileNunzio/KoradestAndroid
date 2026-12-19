package com.nunziotech.koradest.feature.assenze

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
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.domain.calc.LeaveSummary
import com.nunziotech.koradest.core.domain.calc.NaspiEstimate

@Composable
internal fun LeaveSummaryCard(leave: LeaveSummary) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.absences_leave_title), style = MaterialTheme.typography.titleMedium)
            LabelValue(
                stringResource(R.string.absences_leave_vacation),
                stringResource(
                    R.string.absences_leave_ratio,
                    leave.remainingVacationDays,
                    leave.accruedVacationDays,
                ),
            )
            LabelValue(
                stringResource(R.string.absences_leave_former),
                stringResource(
                    R.string.absences_leave_ratio,
                    leave.remainingFormerHolidays,
                    leave.accruedFormerHolidays,
                ),
            )
            LabelValue(
                stringResource(
                    if (leave.personalLeavePaid) R.string.absences_leave_personal else R.string.absences_leave_personal_unpaid,
                ),
                stringResource(
                    R.string.absences_leave_used,
                    leave.personalLeaveUsed,
                    leave.personalLeaveAllowance,
                ),
            )
            LabelValue(
                stringResource(R.string.absences_leave_104),
                stringResource(
                    R.string.absences_leave_used,
                    leave.law104MonthDays,
                    leave.law104MonthAllowance,
                ),
            )
            if (leave.brunettaDaysThisYear > 0) {
                LabelValue(
                    stringResource(R.string.absences_leave_brunetta),
                    stringResource(R.string.absences_leave_days_short, leave.brunettaDaysThisYear),
                )
            }
            if (leave.monetizableLeavePossible && leave.remainingVacationDays > 0) {
                Explanation(stringResource(R.string.absences_leave_monetizable))
            }
        }
    }
}

@Composable
internal fun NaspiCard(naspi: NaspiEstimate, amountsHidden: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val icsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/calendar"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = com.nunziotech.koradest.core.domain.calc.IcsCalendarExporter.forNaspi(naspi)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.absences_naspi_title), style = MaterialTheme.typography.titleMedium)
            LabelValue(stringResource(R.string.absences_naspi_end), shortDate(naspi.contractEnd))
            LabelValue(
                stringResource(R.string.absences_naspi_window),
                stringResource(
                    R.string.absences_naspi_window_value,
                    shortDate(naspi.optimalDeadline),
                    shortDate(naspi.finalDeadline),
                ),
            )
            if (naspi.estimatedDurationWeeks > 0) {
                LabelValue(
                    stringResource(R.string.absences_naspi_duration),
                    pluralStringResource(R.plurals.absences_naspi_weeks, naspi.estimatedDurationWeeks, naspi.estimatedDurationWeeks),
                )
            }
            naspi.estimatedMonthlyCents?.let { monthly ->
                LabelValue(
                    stringResource(R.string.absences_naspi_monthly),
                    if (amountsHidden) HiddenAmount else MoneyFormatter.format(monthly),
                )
            }
            val sixthMonth = naspi.monthlySchedule.firstOrNull { it.decalageApplied }
            if (sixthMonth != null) {
                LabelValue(
                    stringResource(R.string.absences_naspi_decalage_month, sixthMonth.monthIndex),
                    if (amountsHidden) HiddenAmount else MoneyFormatter.format(sixthMonth.amountCents),
                )
            }
            androidx.compose.material3.OutlinedButton(
                onClick = { icsLauncher.launch("koradest-naspi-${naspi.contractEnd}.ics") },
            ) {
                Text(stringResource(R.string.absences_naspi_export_ics))
            }
            if (!naspi.meetsContributionRequirement) {
                Explanation(stringResource(R.string.absences_naspi_requirement_missing))
            }
            if (naspi.grossEstimatedFromNet) {
                Explanation(stringResource(R.string.absences_naspi_gross_estimated))
            }
            Explanation(stringResource(R.string.absences_naspi_disclaimer))
        }
    }
}
