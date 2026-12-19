package com.nunziotech.koradest.feature.noipa.installments

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.InstallmentStage
import com.nunziotech.koradest.core.domain.calc.InstallmentStatusReport
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.ui.creditLabel
import com.nunziotech.koradest.feature.noipa.ui.emptySection
import com.nunziotech.koradest.feature.noipa.ui.formatAmount
import com.nunziotech.koradest.feature.noipa.ui.installmentStageLabel
import com.nunziotech.koradest.feature.noipa.ui.sentence
import java.time.LocalDate

internal const val FilterFactor = 100_000
private const val FilterAll = 0
private const val FilterPending = 1
private const val FilterPaid = 2

internal fun installmentsSectionContent(
    state: NoipaUiState,
    choice: Int,
    onChoice: (Int) -> Unit,
    onEvent: (NoipaEvent) -> Unit,
): LazyListScope.() -> Unit = {
    val installments = state.derived.installments
    val years = installments.map { it.period.year }.distinct().sortedDescending()
    if (years.isEmpty()) {
        emptySection(NoipaSection.INSTALLMENTS)
    } else {
        val chosenYear = choice % FilterFactor
        val filterMode = (choice / FilterFactor) % 3
        val year = chosenYear.takeIf { it in years } ?: years.first()
        item(key = "years") {
            ChoiceChips(years, year, { it.toString() }) { picked ->
                onChoice(filterMode * FilterFactor + picked)
            }
        }
        installmentsListContent(
            state = state,
            year = year,
            filterMode = filterMode,
            onFilterSelected = { mode -> onChoice(mode * FilterFactor + year) },
            onEvent = onEvent,
        )
    }
}

private fun LazyListScope.installmentsListContent(
    state: NoipaUiState,
    year: Int,
    filterMode: Int,
    onFilterSelected: (Int) -> Unit,
    onEvent: (NoipaEvent) -> Unit,
) {
    val hidden = state.amountsHidden
    val allReports = state.derived.installmentReports
    val allPending = state.derived.pendingInstallments
    val allPaidInYear = allReports.filter { it.isPaid && it.period.year == year }.sortedByDescending { it.period }
    val allBlockedInYear = allReports.filter {
        it.stage == InstallmentStage.CANCELLED_OR_BLOCKED && it.period.year == year
    }.sortedByDescending { it.period }

    item(key = "installments-overview") {
        InstallmentsOverviewCard(
            year = year,
            allPending = allPending,
            allPaidInYear = allPaidInYear,
            hidden = hidden,
            verifying = state.verifyingPending,
            onVerifyPending = { onEvent(NoipaEvent.VerifyPendingClicked) },
        )
    }
    item(key = "installments-filter") {
        ChoiceChips(
            options = listOf(FilterAll, FilterPending, FilterPaid),
            selected = filterMode,
            label = { mode ->
                when (mode) {
                    FilterPending -> stringResource(R.string.noipa_installments_filter_pending, allPending.size)
                    FilterPaid -> stringResource(R.string.noipa_installments_filter_paid, allPaidInYear.size)
                    else -> stringResource(R.string.noipa_installments_filter_all)
                }
            },
            onSelected = onFilterSelected,
        )
    }
    item(key = "installments-hint") { Explanation(stringResource(R.string.noipa_installments_hint)) }

    if (filterMode != FilterPaid && allPending.isNotEmpty()) {
        item(key = "group-pending") {
            GroupTitle(
                text = stringResource(R.string.noipa_installments_group_pending),
                trailing = allPending.sumOf { it.totalAmountCents }
                    .takeIf { it > 0L }?.let { formatAmount(it, hidden) },
            )
        }
        items(allPending, key = { "pending-${it.period}" }, contentType = { "installment_row" }) { report ->
            InstallmentReportRow(
                report = report,
                today = state.today,
                hidden = hidden,
                onClick = { onEvent(NoipaEvent.InstallmentSelected(report.period)) },
            )
        }
    }

    if (filterMode != FilterPending && allPaidInYear.isNotEmpty()) {
        item(key = "group-paid", contentType = "group_title") {
            GroupTitle(
                text = stringResource(R.string.noipa_installments_group_paid, year),
                trailing = formatAmount(allPaidInYear.sumOf { it.totalAmountCents }, hidden),
            )
        }
        items(allPaidInYear, key = { "paid-${it.period}" }, contentType = { "installment_row" }) { report ->
            InstallmentReportRow(
                report = report,
                today = state.today,
                hidden = hidden,
                onClick = { onEvent(NoipaEvent.InstallmentSelected(report.period)) },
            )
        }
    }

    if (filterMode == FilterAll && allBlockedInYear.isNotEmpty()) {
        item(key = "group-blocked", contentType = "group_title") {
            GroupTitle(text = stringResource(R.string.noipa_installments_group_blocked))
        }
        items(allBlockedInYear, key = { "blocked-${it.period}" }, contentType = { "installment_row" }) { report ->
            InstallmentReportRow(
                report = report,
                today = state.today,
                hidden = hidden,
                onClick = { onEvent(NoipaEvent.InstallmentSelected(report.period)) },
            )
        }
    }
}

@Composable
private fun InstallmentsOverviewCard(
    year: Int,
    allPending: List<InstallmentStatusReport>,
    allPaidInYear: List<InstallmentStatusReport>,
    hidden: Boolean,
    verifying: Boolean,
    onVerifyPending: () -> Unit,
) {
    SurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(
                text = stringResource(R.string.noipa_installments_overview_title),
                style = MaterialTheme.typography.titleMedium,
            )
            val pendingTotal = allPending.sumOf { it.totalAmountCents }
            val unpricedCount = allPending.count { it.totalAmountCents <= 0L }
            val pendingValue = when {
                allPending.isEmpty() -> stringResource(R.string.noipa_installments_none_pending)
                pendingTotal > 0L && unpricedCount > 0 ->
                    "${allPending.size} · ${formatAmount(pendingTotal, hidden)} (${pluralStringResource(R.plurals.noipa_installments_unpriced_count, unpricedCount, unpricedCount)})"
                pendingTotal > 0L -> "${allPending.size} · ${formatAmount(pendingTotal, hidden)}"
                else -> pluralStringResource(R.plurals.noipa_pending_installments_count, allPending.size, allPending.size)
            }
            LabelValue(stringResource(R.string.noipa_installments_to_pay_label), pendingValue)
            val paidTotal = allPaidInYear.sumOf { it.totalAmountCents }
            LabelValue(
                stringResource(R.string.noipa_installments_paid_year_label, year),
                "${allPaidInYear.size} · ${formatAmount(paidTotal, hidden)}",
            )
            val oldestArrears = allPending.firstOrNull { it.isArrears }
            if (oldestArrears != null) {
                Explanation(
                    stringResource(
                        R.string.noipa_installments_arrears_notice,
                        monthTitle(oldestArrears.period),
                        stringResource(installmentStageLabel(oldestArrears.stage)),
                    ),
                )
            }
            if (allPending.isNotEmpty()) {
                ExpressiveOutlinedButton(
                    onClick = onVerifyPending,
                    enabled = !verifying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.Xxs)
                        .heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    if (verifying) {
                        ExpressiveLoading(
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(Spacing.Xs))
                        Text(stringResource(R.string.noipa_installments_verifying))
                    } else {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.Xs))
                        Text(stringResource(R.string.noipa_installments_verify_action))
                    }
                }
            }
        }
    }
}

@Composable
internal fun InstallmentReportRow(
    report: InstallmentStatusReport,
    today: LocalDate,
    hidden: Boolean,
    onClick: () -> Unit,
) {
    val stageText = stringResource(installmentStageLabel(report.stage))
    val date = report.collectedOn ?: report.payableOn
    val highlight = when {
        report.verification == com.nunziotech.koradest.core.domain.calc.InstallmentVerification.SETTLED_HISTORICAL ->
            stringResource(R.string.noipa_installment_historical_settled)
        report.isPaid && date != null -> creditLabel(date, today)
        report.isArrears -> "${stringResource(R.string.noipa_installment_arrears_tag)} · $stageText"
        date != null -> "$stageText · ${creditLabel(date, today)}"
        else -> stageText
    }
    val subtitleParts = buildList {
        report.schoolAuthDate?.let { authDate ->
            if (!report.isPaid) {
                add(stringResource(R.string.noipa_installment_school_auth_short, shortDate(authDate)))
            }
        }
        if (report.rawStatus.isNotBlank() && !report.rawStatus.equals(stageText, ignoreCase = true)) {
            add(report.rawStatus)
        }
        if (report.fundsAvailable == false) {
            add(stringResource(R.string.noipa_installment_funds_missing_short))
        } else if (report.schoolAccepted && !report.isPaid && report.fundsAvailable == null && report.schoolAuthDate == null) {
            add(stringResource(R.string.noipa_installment_school_ok_short))
        }
        report.linkedPayments.firstOrNull()?.let { payment ->
            add(sentence(payment.description))
        } ?: report.linkedContracts.firstOrNull()?.let { contract ->
            if (contract.kind.isNotBlank()) add(contract.kind)
        }
    }.distinct()
    val subtitle = subtitleParts.joinToString(" · ").ifBlank { stringResource(R.string.noipa_installment_tap) }
    val amountText = if (report.totalAmountCents > 0L) {
        formatAmount(report.totalAmountCents, hidden)
    } else {
        stringResource(R.string.noipa_installment_amount_pending)
    }
    ListRow(
        icon = Icons.Filled.EventRepeat,
        accent = when {
            report.isPaid -> Accent.PRIMARY
            report.isArrears || report.stage == InstallmentStage.WAITING_FUNDS -> Accent.TERTIARY
            else -> Accent.SECONDARY
        },
        title = monthTitle(report.period),
        subtitle = subtitle,
        highlight = highlight,
        onClick = onClick,
        stackTrailingOnLargeFont = true,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(text = amountText, style = MaterialTheme.typography.titleMedium)
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}
