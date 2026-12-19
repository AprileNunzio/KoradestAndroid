package com.nunziotech.koradest.feature.servizi.career.summary

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.durationText
import com.nunziotech.koradest.feature.servizi.career.labelRes
import com.nunziotech.koradest.feature.servizi.career.shortCode
import com.nunziotech.koradest.module.scoring.milestone.Milestone24Status
import com.nunziotech.koradest.module.scoring.milestone.Profile24MonthsMilestone

@Composable
internal fun Milestones24MonthsCard(
    milestones: List<Profile24MonthsMilestone>,
) {
    if (milestones.isEmpty()) return
    SurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(
                text = stringResource(R.string.career_m24_card_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.career_m24_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            milestones.forEach { item ->
                MilestoneRow(item)
            }
        }
    }
}

@Composable
private fun MilestoneRow(item: Profile24MonthsMilestone) {
    val badgeText = when (item.status) {
        Milestone24Status.PERMANENT_ROLE -> stringResource(R.string.career_m24_status_permanent)
        Milestone24Status.REACHED -> stringResource(R.string.career_m24_status_reached)
        Milestone24Status.ALMOST_THERE -> stringResource(R.string.career_m24_status_almost)
        Milestone24Status.IN_PROGRESS -> stringResource(R.string.career_m24_status_progress)
    }
    val badgeAccent = when (item.status) {
        Milestone24Status.PERMANENT_ROLE -> Accent.SECONDARY
        Milestone24Status.REACHED -> Accent.PRIMARY
        Milestone24Status.ALMOST_THERE -> Accent.TERTIARY
        Milestone24Status.IN_PROGRESS -> Accent.NEUTRAL
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        val title = "${item.profile.shortCode()} · ${stringResource(item.profile.labelRes())}"
        if (isLargeFontScale()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Pill(text = badgeText, accent = badgeAccent)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Pill(text = badgeText, accent = badgeAccent)
            }
        }
        ExpressiveLinearProgress(
            wavy = false,
            progress = { if (item.status == Milestone24Status.PERMANENT_ROLE) 1f else item.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
        )
        val detail = when (item.status) {
            Milestone24Status.PERMANENT_ROLE -> stringResource(
                R.string.career_m24_detail_permanent,
                durationText(item.days),
            )
            Milestone24Status.REACHED -> item.reachedOn?.let {
                stringResource(R.string.career_m24_detail_reached_on, durationText(item.days), shortDate(it))
            } ?: stringResource(R.string.career_m24_detail_reached, durationText(item.days))
            Milestone24Status.ALMOST_THERE, Milestone24Status.IN_PROGRESS -> {
                val missing = pluralStringResource(R.plurals.career_days, item.missingDays, item.missingDays)
                item.reachedOn?.let {
                    stringResource(
                        R.string.career_m24_detail_missing_projected,
                        durationText(item.days),
                        missing,
                        shortDate(it),
                    )
                } ?: stringResource(R.string.career_m24_detail_missing, durationText(item.days), missing)
            }
        }
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
