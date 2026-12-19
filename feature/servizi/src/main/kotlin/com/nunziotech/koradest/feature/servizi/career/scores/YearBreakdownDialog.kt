package com.nunziotech.koradest.feature.servizi.career.scores

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.PointsFormatter
import com.nunziotech.koradest.feature.servizi.career.contractLabel
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServiceLine
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.YearTotal
import java.time.LocalDate

internal fun periodsForSchoolYear(services: List<ServicePeriod>, schoolYear: Int): List<ServicePeriod> {
    val start = LocalDate.of(schoolYear, 9, 1)
    val end = LocalDate.of(schoolYear + 1, 8, 31)
    return services
        .filter { !it.end.isBefore(start) && !it.start.isAfter(end) }
        .sortedBy { it.start }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun YearBreakdownDialog(
    year: YearTotal,
    lines: List<ServiceLine>,
    periods: List<ServicePeriod>,
    onDismiss: () -> Unit,
) {
    val totalDays = lines.sumOf { it.days }
    val totalMonths = lines.sumOf { it.months }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.career_school_year, year.schoolYear, (year.schoolYear + 1) % 100),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                LabelValue(
                    stringResource(R.string.career_annual_detail_points),
                    PointsFormatter.format(year.milli),
                )
                LabelValue(
                    stringResource(R.string.career_annual_detail_duration),
                    stringResource(
                        R.string.career_annual_row_subtitle,
                        pluralStringResource(R.plurals.career_months, totalMonths, totalMonths),
                        pluralStringResource(R.plurals.career_days, totalDays, totalDays),
                    ),
                )
                if (year.capped) {
                    Pill(text = stringResource(R.string.career_annual_capped_notice), accent = Accent.SECONDARY)
                }

                if (lines.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.career_annual_detail_lines),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    lines.forEach { line ->
                        val kindLabel = stringResource(
                            when (line.kind) {
                                ServiceKind.PROFILE_SPECIFIC -> R.string.career_service_kind_specific
                                ServiceKind.OTHER_SCHOOL -> R.string.career_service_kind_other_school
                                ServiceKind.STATE_ADMINISTRATION -> R.string.career_service_kind_pa
                                ServiceKind.UNCLASSIFIED -> R.string.career_unclassified_badge
                            },
                        )
                        val sectorLabel = stringResource(
                            if (line.sector == SchoolSector.STATE) R.string.career_sector_state else R.string.career_sector_non_state,
                        )
                        val header = if (line.kind == ServiceKind.STATE_ADMINISTRATION) {
                            kindLabel
                        } else {
                            "$kindLabel · $sectorLabel"
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                            LabelValue(header, PointsFormatter.format(line.milli))
                            Text(
                                text = stringResource(
                                    R.string.career_annual_row_subtitle,
                                    pluralStringResource(R.plurals.career_months, line.months, line.months),
                                    pluralStringResource(R.plurals.career_days, line.days, line.days),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (periods.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.career_annual_detail_contracts),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    periods.forEach { period ->
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                            Text(
                                text = period.schoolName.ifBlank {
                                    period.role?.let { stringResource(it.labelRes()) }
                                        ?: stringResource(R.string.career_nature_school)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${shortDate(period.start)} → ${shortDate(period.end)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                            ) {
                                period.role?.let { Pill(stringResource(it.labelRes()), Accent.PRIMARY) }
                                period.contract?.let { Pill(stringResource(contractLabel(it)), Accent.SECONDARY) }
                                if (period.schoolCode.isNotBlank()) Pill(period.schoolCode, Accent.NEUTRAL)
                                if (period.weeklyHours < period.fullHours) {
                                    Pill("${period.weeklyHours}/${period.fullHours}h", Accent.NEUTRAL)
                                }
                            }
                            if (period.protocol.isNotBlank()) {
                                Explanation(stringResource(R.string.career_protocol_row, period.protocol))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            ExpressiveTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.career_close))
            }
        },
    )
}
