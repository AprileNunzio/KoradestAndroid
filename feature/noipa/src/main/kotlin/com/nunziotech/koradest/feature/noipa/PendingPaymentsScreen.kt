package com.nunziotech.koradest.feature.noipa

import androidx.activity.compose.BackHandler
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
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
                                ExpressiveButton(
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
                                ExpressiveOutlinedButton(
                                    onClick = { onEvent(NoipaEvent.VerifyPendingClicked) },
                                    enabled = !state.verifyingPending,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Dimensions.MinTouchTarget),
                                ) {
                                    if (state.verifyingPending) {
                                        ExpressiveLoading(
                                            modifier = Modifier.size(16.dp),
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
