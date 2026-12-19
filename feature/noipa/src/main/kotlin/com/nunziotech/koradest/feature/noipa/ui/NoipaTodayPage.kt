package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.IconBadge
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.countingCents
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.AdviceKind
import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.feature.noipa.NoipaAnalysis
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.seniority.SeniorityCard
import com.nunziotech.koradest.feature.noipa.support.NoipaNewsCard
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import kotlin.math.abs

internal fun LazyListScope.todayPage(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    item(key = "hero") { Hero(state, onEvent) }
    if (state.isPermanentStaff) {
        item(key = "seniority") {
            SeniorityCard(onClick = { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.SENIORITY)) })
        }
    }
    val details = state.derived.paymentDetailsByRef
    val next = state.derived.nextUpcomingPayment
    if (next != null) {
        item(key = "next-payment") {
            UpcomingPaymentCard(next, details[next.reference], state.today, state.amountsHidden, Modifier.appear(1)) {
                onEvent(NoipaEvent.PaymentSelected(next.reference))
            }
        }
    }
    val pendingReports = state.derived.pendingInstallments
    if (pendingReports.isNotEmpty()) {
        item(key = "pending-installments") {
            val oldest = pendingReports.first()
            val totalPending = pendingReports.sumOf { it.totalAmountCents }
            val stageText = stringResource(installmentStageLabel(oldest.stage))
            val title = if (totalPending > 0L) {
                formatAmount(totalPending, state.amountsHidden)
            } else {
                pluralStringResource(R.plurals.noipa_pending_installments_count, pendingReports.size, pendingReports.size)
            }
            val subtitle = listOf(
                pluralStringResource(R.plurals.noipa_pending_installments_count, pendingReports.size, pendingReports.size),
                "${monthTitle(oldest.period)}: $stageText",
            ).joinToString(" · ")
            ListRow(
                icon = Icons.Filled.CalendarMonth,
                accent = Accent.TERTIARY,
                title = stringResource(R.string.noipa_pending_installments_card_title, title),
                subtitle = subtitle,
                highlight = if (oldest.isArrears) stringResource(R.string.noipa_installment_arrears_tag) else stageText,
                modifier = Modifier.appear(1),
                onClick = { onEvent(NoipaEvent.SectionSelected(NoipaSection.INSTALLMENTS)) },
            ) { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
        }
    }
    val active = state.derived.activeContract
    if (active != null) {
        item(key = "contract") {
            CurrentContract(active, state.today) { onEvent(NoipaEvent.SectionSelected(NoipaSection.CONTRACTS)) }
        }
    }
    state.snapshot.certificates.maxByOrNull { it.taxYear }?.let { certificate ->
        item(key = "certificate") {
            ListRow(
                icon = Icons.Filled.Description,
                accent = Accent.TERTIARY,
                title = stringResource(R.string.noipa_cu_title, certificate.taxYear),
                subtitle = stringResource(R.string.noipa_open_certificate),
                modifier = Modifier.appear(2),
                onClick = { onEvent(NoipaEvent.CertificateSelected(certificate.id)) },
            ) { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
        }
    }
    val advice = adviceFor(state).filterNot { it.kind == AdviceKind.NEXT_PAYMENT }
    if (advice.isNotEmpty()) {
        item(key = "mentor") {
            MentorHeader(advice.size, Modifier.appear(3)) { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.ADVICE)) }
        }
        item(key = "top-advice") { AdviceCard(advice.first(), state.amountsHidden, Modifier.appear(4)) }
    }
    if (state.archive.news.isNotEmpty()) {
        item(key = "noipa-news") {
            NoipaNewsCard(items = state.archive.news, modifier = Modifier.appear(5))
        }
    }
}

@Composable
private fun CurrentContract(contract: SchoolContract, today: LocalDate, onClick: () -> Unit) {
    val total = ChronoUnit.DAYS.between(contract.start, contract.end) + 1
    val elapsed = ChronoUnit.DAYS.between(contract.start, today) + 1
    val entrance = entranceProgress(contract.start)
    SurfaceCard(modifier = Modifier.appear(1), onClick = onClick) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.School, Accent.SECONDARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.noipa_current_contract), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.noipa_period, shortDate(contract.start), shortDate(contract.end)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
            ExpressiveLinearProgress(
                wavy = false,
                progress = { (elapsed.toFloat() / total).coerceIn(0f, 1f) * entrance },
                modifier = Modifier.fillMaxWidth().height(10.dp),
            )
            Text(
                text = stringResource(R.string.noipa_days_left, (total - elapsed).toInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun Hero(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    val paid = remember(state.snapshot.payslips) { state.snapshot.payslips.filter { it.netCents > 0L } }
    val latest = paid.firstOrNull()
    val difference = remember(paid) {
        val months = paid.groupBy { it.referenceMonth }.toSortedMap().values.map { entries -> entries.sumOf { it.netCents } }
        if (months.size < 2) null else months[months.lastIndex] - months[months.lastIndex - 1]
    }
    GradientCard(
        colors = Gradients.Hero,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.AccountBalanceWallet,
        onClick = latest?.let { { onEvent(NoipaEvent.PayslipSelected(it.id)) } },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            val name = state.snapshot.profile?.displayName.orEmpty()
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassBadge(Icons.Filled.AccountBalanceWallet)
                Column {
                    Text(
                        text = if (name.isBlank()) stringResource(R.string.noipa_hello)
                        else stringResource(R.string.noipa_hello_name, name),
                        style = MaterialTheme.typography.titleMedium,
                        color = OnGradient,
                    )
                    if (latest != null) {
                        Text(
                            text = stringResource(R.string.noipa_latest_salary, monthTitle(latest.referenceMonth)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnGradient,
                        )
                    }
                }
            }
            if (latest != null) {
                val shown = countingCents(latest.netCents)
                FittedSingleLineText(
                    text = if (state.amountsHidden) HiddenAmount else MoneyFormatter.format(shown),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnGradient,
                )
                if (difference != null && difference != 0L && !state.amountsHidden) {
                    GlassPill(
                        text = stringResource(
                            if (difference > 0L) R.string.noipa_more_than_before else R.string.noipa_less_than_before,
                            MoneyFormatter.format(abs(difference)),
                        ),
                        icon = if (difference > 0L) Icons.AutoMirrored.Filled.TrendingUp
                        else Icons.AutoMirrored.Filled.TrendingDown,
                    )
                }
            }
            val credit = latest?.let {
                state.derived.creditDates[it.referenceMonth to it.netCents]
            }
            if (credit != null) {
                GlassPill(creditLabel(credit, state.today), icon = Icons.Filled.CalendarMonth)
            }
            if (latest != null) {
                Text(
                    text = stringResource(R.string.noipa_tap_to_open),
                    style = MaterialTheme.typography.labelLarge,
                    color = OnGradient,
                )
            }
        }
    }
}

@Composable
internal fun SyncCard(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    val connected = state.session is SessionState.Active
    val synced = state.archive.syncedAt?.let {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault())
            .format(it)
    }
    val statusTitle = stringResource(if (state.busy) R.string.noipa_syncing else R.string.noipa_saved_on_phone)
    val statusDetail = if (state.busy) liveSyncStageText(state.syncProgress)
    else if (synced != null) stringResource(R.string.noipa_last_sync, synced)
    else stringResource(R.string.noipa_never_synced)
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            if (isLargeFontScale()) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    Text(text = statusTitle, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ExpressiveFilledTonalButton(
                        onClick = { onEvent(NoipaEvent.RefreshClicked) },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs).size(18.dp))
                        Text(stringResource(R.string.noipa_update))
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = statusTitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = statusDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ExpressiveFilledTonalButton(
                        onClick = { onEvent(NoipaEvent.RefreshClicked) },
                        enabled = !state.busy,
                        modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs).size(18.dp))
                        Text(stringResource(R.string.noipa_update))
                    }
                }
            }
            if (connected && !state.busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(stringResource(R.string.noipa_session_active), Accent.SECONDARY)
                }
            }
        }
    }
}
