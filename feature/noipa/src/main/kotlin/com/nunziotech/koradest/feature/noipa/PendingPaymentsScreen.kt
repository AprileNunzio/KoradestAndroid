package com.nunziotech.koradest.feature.noipa

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.help.HelpGroupTitle
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SectionLoadingCard
import com.nunziotech.koradest.core.designsystem.rich.SummaryCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.PayslipAnalyzer
import com.nunziotech.koradest.core.domain.calc.SchoolPayment
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.UpcomingPayment
import com.nunziotech.koradest.feature.noipa.installments.InstallmentReportRow
import com.nunziotech.koradest.feature.noipa.ui.DetailCard
import com.nunziotech.koradest.feature.noipa.ui.InstallmentDetailScreen
import com.nunziotech.koradest.feature.noipa.ui.NoipaAmountsToggle
import com.nunziotech.koradest.feature.noipa.ui.PaymentDetailScreen
import com.nunziotech.koradest.feature.noipa.ui.ResponsiveDetailContainer
import com.nunziotech.koradest.feature.noipa.ui.dueSentence
import com.nunziotech.koradest.feature.noipa.ui.formatAmount
import com.nunziotech.koradest.feature.noipa.ui.installmentStageLabel
import com.nunziotech.koradest.feature.noipa.ui.sentence
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
fun PendingPaymentsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NoipaViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PendingPaymentsScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun PendingPaymentsScreen(
    state: NoipaUiState,
    onEvent: (NoipaEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val payslip = state.selectedPayslip
    val payment = remember(state.selectedPayment, state.derived.payments) {
        state.selectedPayment?.let { reference ->
            state.derived.payments.firstOrNull { it.reference == reference }
        }
    }
    val selectedUpcoming = state.selectedUpcomingPayment
    val selectedInstallment = state.selectedInstallment
    val snackbar = remember { SnackbarHostState() }

    when {
        state.pane == NoipaPane.LOGIN -> LoginScreen(
            provider = state.provider,
            busy = state.busy,
            failure = state.failure,
            onPageReached = { onEvent(NoipaEvent.LoginPageReached) },
            onFeedbackShown = { onEvent(NoipaEvent.FeedbackShown) },
            onCompleted = { onEvent(NoipaEvent.LoginCompleted) },
            onCancelled = { onEvent(NoipaEvent.LoginCancelled) },
            onExternalSignIn = { onEvent(NoipaEvent.ExternalSignInStarted) },
            modifier = modifier,
        )
        payslip != null -> {
            BackHandler { onEvent(NoipaEvent.PayslipSelected(null)) }
            val previous = remember(payslip, state.snapshot.payslips) {
                PayslipAnalyzer.previousOf(payslip, state.snapshot.payslips)
            }
            val lastYear = remember(payslip, state.snapshot.payslips) {
                PayslipAnalyzer.sameMonthLastYearOf(payslip, state.snapshot.payslips)
            }
            val sameMonth = remember(payslip, state.snapshot.payslips) {
                state.snapshot.payslips
                    .filter { it.referenceMonth == payslip.referenceMonth }
                    .sortedWith(
                        compareByDescending<Payslip> { it.payableOn }
                            .thenByDescending { it.producedOn }
                            .thenByDescending { it.netCents },
                    )
            }
            val linkedPayments = remember(payslip, state.archive.payments) {
                val ymPrefix = "%04d%02d".format(payslip.referenceMonth.year, payslip.referenceMonth.monthValue)
                state.archive.payments.filter { detail ->
                    detail.reference.installment.startsWith(ymPrefix) ||
                        detail.payableOn?.let(YearMonth::from) == payslip.referenceMonth
                }
            }
            val autoOpenMessageId = state.pendingMessageOpen
                ?.takeIf { it.first == payslip.id }
                ?.second
            PayslipDetailRoute(
                payslip = payslip,
                previousPayslip = previous,
                lastYearPayslip = lastYear,
                amountsHidden = state.amountsHidden,
                onToggleAmounts = { onEvent(NoipaEvent.AmountsToggled) },
                onBack = { onEvent(NoipaEvent.PayslipSelected(null)) },
                modifier = modifier,
                sameMonthPayslips = sameMonth,
                linkedPayments = linkedPayments,
                onSelectPayslip = { id -> onEvent(NoipaEvent.PayslipSelected(id)) },
                autoOpenMessageId = autoOpenMessageId,
                onAutoOpenConsumed = { onEvent(NoipaEvent.PendingMessageConsumed) },
            )
        }
        payment != null -> {
            BackHandler { onEvent(NoipaEvent.PaymentSelected(null)) }
            Feedback(state, snackbar, onEvent)
            PaymentDetailScreen(
                payment = payment,
                state = state,
                snackbar = snackbar,
                onEvent = onEvent,
                modifier = modifier,
            )
        }
        selectedUpcoming != null -> {
            BackHandler { onEvent(NoipaEvent.UpcomingPaymentSelected(null)) }
            Feedback(state, snackbar, onEvent)
            UpcomingPaymentDetailScreen(
                payment = selectedUpcoming,
                state = state,
                snackbar = snackbar,
                onEvent = onEvent,
                modifier = modifier,
            )
        }
        selectedInstallment != null -> {
            BackHandler { onEvent(NoipaEvent.InstallmentSelected(null)) }
            Feedback(state, snackbar, onEvent)
            InstallmentDetailScreen(
                period = selectedInstallment,
                state = state,
                snackbar = snackbar,
                onEvent = onEvent,
                modifier = modifier,
            )
        }
        else -> {
            Feedback(state, snackbar, onEvent)
            PendingPaymentsList(
                state = state,
                snackbar = snackbar,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier,
            )
        }
    }
    Dialogs(state, onEvent)
}

@Composable
private fun PendingPaymentsList(
    state: NoipaUiState,
    snackbar: SnackbarHostState,
    onEvent: (NoipaEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hidden = state.amountsHidden
    val derived = state.derived
    val details = derived.paymentDetailsByRef
    val uncreditedPayments = derived.uncreditedPayments
    val uncreditedAnnounced = derived.uncreditedAnnouncedPayments
    val uncreditedPayslips = derived.uncreditedPayslips
    val pendingInstallments = derived.pendingInstallments
    val hasStandalonePayments = uncreditedPayments.isNotEmpty() ||
        uncreditedAnnounced.isNotEmpty() ||
        uncreditedPayslips.isNotEmpty()

    ScreenScaffold(
        title = stringResource(R.string.noipa_pending_payments_title),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = { NoipaAmountsToggle(hidden) { onEvent(NoipaEvent.AmountsToggled) } },
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            ResponsiveDetailContainer(modifier = Modifier.padding(padding)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    if (state.syncProgress.isLoadingPayments) {
                        item(key = "pending-loading") {
                            SectionLoadingCard(
                                title = stringResource(R.string.noipa_section_loading_title),
                                detail = stringResource(
                                    R.string.noipa_section_loading_detail,
                                    stringResource(R.string.noipa_pending_payments_title),
                                ),
                            )
                        }
                    }

                    if (!derived.hasUncreditedItems) {
                        if (!state.syncProgress.isLoadingPayments) {
                            item(key = "pending-empty") {
                                EmptyState(
                                    icon = Icons.Filled.EventAvailable,
                                    title = stringResource(R.string.noipa_pending_payments_empty_title),
                                    message = stringResource(R.string.noipa_pending_payments_empty_message),
                                )
                            }
                            item(key = "pending-refresh") {
                                Button(
                                    onClick = { onEvent(NoipaEvent.RefreshClicked) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Dimensions.MinTouchTarget),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(Spacing.Xs))
                                    Text(stringResource(R.string.noipa_update))
                                }
                            }
                        }
                    } else {
                        item(key = "pending-summary") {
                            PendingSummaryCard(
                                state = state,
                                hidden = hidden,
                            )
                        }
                        item(key = "pending-hint") {
                            Explanation(stringResource(R.string.noipa_pending_payments_hint))
                        }
                        if (pendingInstallments.isNotEmpty()) {
                            item(key = "pending-verify") {
                                OutlinedButton(
                                    onClick = { onEvent(NoipaEvent.VerifyPendingClicked) },
                                    enabled = !state.verifyingPending,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Dimensions.MinTouchTarget),
                                ) {
                                    if (state.verifyingPending) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(Modifier.width(Spacing.Xs))
                                        Text(stringResource(R.string.noipa_installments_verifying))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Sync,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(Spacing.Xs))
                                        Text(stringResource(R.string.noipa_installments_verify_action))
                                    }
                                }
                            }
                        }

                        if (hasStandalonePayments) {
                            val paymentsSubtotal = uncreditedPayments.sumOf {
                                details[it.reference]?.netCents ?: it.amountCents
                            } + uncreditedAnnounced.sumOf { it.netCents } + uncreditedPayslips.sumOf { it.netCents }
                            item(key = "group-incoming-payments") {
                                HelpGroupTitle(
                                    text = stringResource(R.string.noipa_pending_group_payments),
                                    help = HelpText(
                                        title = stringResource(R.string.noipa_pending_group_payments),
                                        body = stringResource(R.string.noipa_pending_group_payments_help_body),
                                        why = stringResource(R.string.noipa_pending_group_payments_help_why),
                                    ),
                                    trailing = paymentsSubtotal.takeIf { it > 0L }?.let { formatAmount(it, hidden) },
                                )
                            }
                            items(
                                count = uncreditedPayments.size,
                                key = { index ->
                                    val p = uncreditedPayments[index]
                                    "uncredited-pay-$index-${p.reference ?: "noref"}-${p.paidIn}-${p.competence}-${p.amountCents}"
                                },
                            ) { index ->
                                val item = uncreditedPayments[index]
                                val detail = details[item.reference]
                                UncreditedPaymentRow(
                                    payment = item,
                                    detail = detail,
                                    today = state.today,
                                    hidden = hidden,
                                    onClick = {
                                        val ref = item.reference
                                        if (ref != null) {
                                            onEvent(NoipaEvent.PaymentSelected(ref))
                                        } else {
                                            onEvent(
                                                NoipaEvent.UpcomingPaymentSelected(
                                                    UpcomingPayment(
                                                        installment = "%04d%02d".format(item.paidIn.year, item.paidIn.monthValue),
                                                        period = item.competence,
                                                        netCents = detail?.netCents ?: item.amountCents,
                                                        irpefCents = detail?.irpefCents ?: 0L,
                                                        payableOn = detail?.payableOn,
                                                        orderNumber = detail?.orderNumber.orEmpty(),
                                                        sidiCode = "",
                                                        status = listOf(sentence(item.description), item.status)
                                                            .filter { it.isNotBlank() }
                                                            .joinToString(" · "),
                                                    ),
                                                ),
                                            )
                                        }
                                    },
                                )
                            }
                            items(
                                count = uncreditedAnnounced.size,
                                key = { index ->
                                    val a = uncreditedAnnounced[index]
                                    "uncredited-announced-$index-${a.installment}-${a.orderNumber}-${a.netCents}"
                                },
                            ) { index ->
                                val announced = uncreditedAnnounced[index]
                                UncreditedAnnouncedRow(
                                    payment = announced,
                                    today = state.today,
                                    hidden = hidden,
                                    onClick = { onEvent(NoipaEvent.UpcomingPaymentSelected(announced)) },
                                )
                            }
                            items(
                                items = uncreditedPayslips,
                                key = { "uncredited-payslip-${it.id}" },
                            ) { slip ->
                                UncreditedPayslipRow(
                                    payslip = slip,
                                    dueDate = slip.payableOn ?: derived.creditDates[slip.referenceMonth to slip.netCents],
                                    today = state.today,
                                    hidden = hidden,
                                    onClick = { onEvent(NoipaEvent.PayslipSelected(slip.id)) },
                                )
                            }
                        }

                        if (pendingInstallments.isNotEmpty()) {
                            item(key = "group-pending-installments") {
                                HelpGroupTitle(
                                    text = stringResource(R.string.noipa_pending_group_installments),
                                    help = HelpText(
                                        title = stringResource(R.string.noipa_pending_group_installments),
                                        body = stringResource(R.string.noipa_pending_group_installments_help_body),
                                        why = stringResource(R.string.noipa_pending_group_installments_help_why),
                                    ),
                                    trailing = pendingInstallments.sumOf { it.totalAmountCents }
                                        .takeIf { it > 0L }
                                        ?.let { formatAmount(it, hidden) },
                                )
                            }
                            items(
                                items = pendingInstallments,
                                key = { "pending-inst-${it.period}" },
                                contentType = { "installment_row" },
                            ) { report ->
                                InstallmentReportRow(
                                    report = report,
                                    today = state.today,
                                    hidden = hidden,
                                    onClick = { onEvent(NoipaEvent.InstallmentSelected(report.period)) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingSummaryCard(
    state: NoipaUiState,
    hidden: Boolean,
) {
    val derived = state.derived
    val details = derived.paymentDetailsByRef
    val totalCount = derived.uncreditedItemCount
    val totalCents = derived.uncreditedTotalCents
    val unpricedCount = derived.pendingInstallments.count { it.totalAmountCents <= 0L }
    val oldestArrears = derived.pendingInstallments.firstOrNull { it.isArrears }
    val earliestDate = remember(derived, state.today) {
        buildList {
            derived.uncreditedPayments.forEach { p ->
                val d = details[p.reference]?.payableOn ?: details[p.reference]?.collectedOn
                if (d != null && !d.isBefore(state.today)) add(d)
            }
            derived.pendingInstallments.forEach { r ->
                val d = r.payableOn
                if (d != null && !d.isBefore(state.today)) add(d)
            }
            derived.uncreditedAnnouncedPayments.forEach { a ->
                val d = a.payableOn
                if (d != null && !d.isBefore(state.today)) add(d)
            }
            derived.uncreditedPayslips.forEach { p ->
                val d = p.payableOn ?: derived.creditDates[p.referenceMonth to p.netCents]
                if (d != null && !d.isBefore(state.today)) add(d)
            }
        }.minOrNull()
    }

    val headline = if (totalCents > 0L) {
        formatAmount(totalCents, hidden)
    } else {
        pluralStringResource(R.plurals.noipa_pending_items_count, totalCount, totalCount)
    }
    val detailParts = buildList {
        if (earliestDate != null) {
            add(stringResource(R.string.noipa_pending_next_credit_on, shortDate(earliestDate)))
        }
        if (unpricedCount > 0 && totalCents > 0L) {
            add(pluralStringResource(R.plurals.noipa_installments_unpriced_count, unpricedCount, unpricedCount))
        }
        if (oldestArrears != null) {
            add(
                stringResource(
                    R.string.noipa_installments_arrears_notice,
                    monthTitle(oldestArrears.period),
                    stringResource(installmentStageLabel(oldestArrears.stage)),
                ),
            )
        }
    }

    GradientCard(
        colors = if (oldestArrears != null) Gradients.Sunset else Gradients.Violet,
        modifier = Modifier.fillMaxWidth().appear(0),
        watermark = Icons.Filled.EventAvailable,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            val largeFont = isLargeFontScale()
            val countPill = pluralStringResource(R.plurals.noipa_pending_items_count, totalCount, totalCount)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    GlassBadge(Icons.Filled.EventAvailable)
                    Text(
                        text = stringResource(R.string.noipa_pending_payments_summary_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnGradient,
                    )
                }
                if (!largeFont) {
                    GlassPill(countPill)
                }
            }
            if (largeFont) {
                GlassPill(countPill)
            }
            FittedSingleLineText(
                text = headline,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
                minFontSize = 18.sp,
            )
            if (detailParts.isNotEmpty()) {
                Text(
                    text = detailParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient.copy(alpha = 0.92f),
                )
            }
        }
    }
}

@Composable
private fun UncreditedPaymentRow(
    payment: SchoolPayment,
    detail: PaymentDetail?,
    today: LocalDate,
    hidden: Boolean,
    onClick: () -> Unit,
) {
    val amount = detail?.netCents ?: payment.amountCents
    val subtitle = listOf(
        sentence(payment.description),
        monthTitle(payment.competence),
        payment.status,
    ).filter { it.isNotBlank() }.distinct().joinToString(" · ")
    val due = detail?.payableOn ?: detail?.collectedOn
    val highlight = when {
        due != null && due == today -> stringResource(R.string.noipa_pending_today)
        else -> dueSentence(payment, detail, today)
    }
    ListRow(
        icon = Icons.Filled.Payments,
        accent = Accent.PRIMARY,
        title = formatAmount(amount, hidden),
        subtitle = subtitle,
        highlight = highlight,
        onClick = onClick,
    ) {
        Icon(Icons.Filled.ChevronRight, contentDescription = null)
    }
}

@Composable
private fun UncreditedAnnouncedRow(
    payment: UpcomingPayment,
    today: LocalDate,
    hidden: Boolean,
    onClick: () -> Unit,
) {
    val periodLabel = payment.period?.let { monthTitle(it) }
        ?: payment.installment.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.noipa_upcoming_title)
    val subtitle = listOfNotNull(
        periodLabel,
        payment.status.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    val highlight = upcomingDateLabel(payment.payableOn, payment.period, today)
    ListRow(
        icon = Icons.Filled.Schedule,
        accent = Accent.PRIMARY,
        title = if (payment.netCents > 0L) {
            formatAmount(payment.netCents, hidden)
        } else {
            stringResource(R.string.noipa_installment_amount_pending)
        },
        subtitle = subtitle,
        highlight = highlight,
        onClick = onClick,
    ) {
        Icon(Icons.Filled.ChevronRight, contentDescription = null)
    }
}

@Composable
private fun UncreditedPayslipRow(
    payslip: Payslip,
    dueDate: LocalDate?,
    today: LocalDate,
    hidden: Boolean,
    onClick: () -> Unit,
) {
    val subtitle = payslip.issueType.ifBlank { stringResource(R.string.noipa_payslip_default_issue) }
    val highlight = upcomingDateLabel(dueDate, payslip.referenceMonth, today)
    ListRow(
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        accent = Accent.PRIMARY,
        title = monthTitle(payslip.referenceMonth),
        subtitle = subtitle,
        highlight = highlight,
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            if (payslip.netCents > 0L) {
                Text(formatAmount(payslip.netCents, hidden), style = MaterialTheme.typography.titleMedium)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
private fun upcomingDateLabel(date: LocalDate?, month: YearMonth?, today: LocalDate): String = when {
    date != null && date == today -> stringResource(R.string.noipa_pending_today)
    date != null && date.isAfter(today) -> {
        val days = ChronoUnit.DAYS.between(today, date).toInt()
        pluralStringResource(R.plurals.noipa_due_in_days, days, shortDate(date), days)
    }
    date != null -> stringResource(R.string.noipa_due_on, shortDate(date))
    month != null -> stringResource(R.string.noipa_expected_month, monthTitle(month))
    else -> stringResource(R.string.noipa_date_unknown)
}

@Composable
internal fun UpcomingPaymentDetailScreen(
    payment: UpcomingPayment,
    state: NoipaUiState,
    snackbar: SnackbarHostState,
    onEvent: (NoipaEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hidden = state.amountsHidden
    val matchingPayslip = remember(payment, state.snapshot.payslips) {
        val targetMonth = payment.period ?: payment.payableOn?.let(YearMonth::from)
        state.snapshot.payslips.firstOrNull { slip ->
            (targetMonth != null && slip.referenceMonth == targetMonth && slip.netCents == payment.netCents) ||
                (payment.payableOn != null && slip.payableOn == payment.payableOn && slip.netCents == payment.netCents)
        }
    }
    val label = payment.period?.let { monthTitle(it) }
        ?: payment.installment.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.noipa_upcoming_title)
    val supporting = upcomingDateLabel(payment.payableOn, payment.period, state.today)

    ScreenScaffold(
        title = stringResource(R.string.noipa_payment_detail),
        modifier = modifier,
        onBack = { onEvent(NoipaEvent.UpcomingPaymentSelected(null)) },
        snackbarHostState = snackbar,
        actions = { NoipaAmountsToggle(hidden) { onEvent(NoipaEvent.AmountsToggled) } },
    ) { padding ->
        ResponsiveDetailContainer(modifier = Modifier.padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                item(key = "upcoming-summary") {
                    SummaryCard(
                        label = label,
                        value = if (payment.netCents > 0L) {
                            formatAmount(payment.netCents, hidden)
                        } else {
                            stringResource(R.string.noipa_installment_amount_pending)
                        },
                        colors = Gradients.Ocean,
                        icon = Icons.Filled.Payments,
                        supporting = supporting,
                    )
                }
                if (matchingPayslip != null) {
                    item(key = "upcoming-payslip") {
                        ListRow(
                            icon = Icons.Filled.PictureAsPdf,
                            accent = Accent.PRIMARY,
                            title = stringResource(R.string.noipa_related_payslip),
                            subtitle = monthTitle(matchingPayslip.referenceMonth),
                            onClick = { onEvent(NoipaEvent.PayslipSelected(matchingPayslip.id)) },
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = null)
                        }
                    }
                }
                item(key = "upcoming-amounts") {
                    DetailCard(
                        title = stringResource(R.string.noipa_amounts),
                        hint = stringResource(R.string.noipa_amounts_hint),
                        rows = listOf(
                            R.string.noipa_net to if (payment.netCents > 0L) formatAmount(payment.netCents, hidden) else "",
                            R.string.noipa_irpef to if (payment.irpefCents > 0L) formatAmount(payment.irpefCents, hidden) else "",
                        ),
                    )
                }
                item(key = "upcoming-data") {
                    DetailCard(
                        title = stringResource(R.string.noipa_payment_data),
                        rows = listOf(
                            R.string.noipa_status to payment.status,
                            R.string.noipa_step_payable to payment.payableOn?.let(::shortDate).orEmpty(),
                            R.string.noipa_competence to payment.period?.let { monthTitle(it) }.orEmpty(),
                            R.string.noipa_emission_month to payment.installment,
                            R.string.noipa_order_number to payment.orderNumber,
                            R.string.noipa_contract_sidi to payment.sidiCode,
                        ),
                    )
                }
            }
        }
    }
}
