package com.nunziotech.koradest.feature.noipa

import androidx.activity.compose.BackHandler
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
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
import com.nunziotech.koradest.core.domain.calc.ContractEstimateConfidence
import com.nunziotech.koradest.core.domain.calc.ContractEstimateSource
import com.nunziotech.koradest.core.domain.calc.ContractPaymentEstimate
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
    val ignored = state.ignoredPendingKeys
    val uncreditedPayments = remember(derived.uncreditedPayments, ignored) {
        derived.uncreditedPayments.filterNot { pendingPaymentKey(it) in ignored }
    }
    val uncreditedAnnounced = remember(derived.uncreditedAnnouncedPayments, ignored) {
        derived.uncreditedAnnouncedPayments.filterNot { pendingAnnouncedKey(it) in ignored }
    }
    val uncreditedPayslips = remember(derived.uncreditedPayslips, ignored) {
        derived.uncreditedPayslips.filterNot { pendingPayslipKey(it) in ignored }
    }
    val pendingInstallments = remember(derived.pendingInstallments, ignored) {
        derived.pendingInstallments.filterNot { pendingInstallmentKey(it.period) in ignored }
    }
    val contractEstimates = remember(derived.contractPaymentEstimates, ignored) {
        derived.contractPaymentEstimates.filterNot { it.key in ignored }
    }
    val hasStandalonePayments = uncreditedPayments.isNotEmpty() ||
        uncreditedAnnounced.isNotEmpty() ||
        uncreditedPayslips.isNotEmpty()
    val hasOfficialItems = hasStandalonePayments || pendingInstallments.isNotEmpty()
    val hasVisibleItems = hasOfficialItems || contractEstimates.isNotEmpty()
    var pendingIgnore by remember { mutableStateOf<Pair<String, String>?>(null) }
    var confirmStep by remember { mutableIntStateOf(0) }
    var selectedEstimate by remember { mutableStateOf<ContractPaymentEstimate?>(null) }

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

                    if (!hasVisibleItems) {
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
                        if (hasOfficialItems) {
                            item(key = "pending-summary") {
                                PendingSummaryCard(
                                    state = state,
                                    hidden = hidden,
                                )
                            }
                            item(key = "pending-hint") {
                                Explanation(stringResource(R.string.noipa_pending_payments_hint))
                            }
                        }
                        item(key = "pending-swipe-hint") {
                            Text(
                                text = stringResource(R.string.noipa_pending_swipe_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = Spacing.Xxs),
                            )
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
                                val key = pendingPaymentKey(item)
                                val label = "${sentence(item.description).ifBlank { "Pagamento" }} (${item.paidIn})"
                                SwipeToIgnoreRow(
                                    onSwipeIgnore = {
                                        pendingIgnore = key to label
                                        confirmStep = 1
                                    },
                                ) {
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
                            }
                            items(
                                count = uncreditedAnnounced.size,
                                key = { index ->
                                    val a = uncreditedAnnounced[index]
                                    "uncredited-announced-$index-${a.installment}-${a.orderNumber}-${a.netCents}"
                                },
                            ) { index ->
                                val announced = uncreditedAnnounced[index]
                                val key = pendingAnnouncedKey(announced)
                                val label = "Pagamento ${announced.installment}"
                                SwipeToIgnoreRow(
                                    onSwipeIgnore = {
                                        pendingIgnore = key to label
                                        confirmStep = 1
                                    },
                                ) {
                                    UncreditedAnnouncedRow(
                                        payment = announced,
                                        today = state.today,
                                        hidden = hidden,
                                        onClick = { onEvent(NoipaEvent.UpcomingPaymentSelected(announced)) },
                                    )
                                }
                            }
                            items(
                                items = uncreditedPayslips,
                                key = { "uncredited-payslip-${it.id}" },
                            ) { slip ->
                                val key = pendingPayslipKey(slip)
                                val label = "Cedolino ${slip.referenceMonth}"
                                SwipeToIgnoreRow(
                                    onSwipeIgnore = {
                                        pendingIgnore = key to label
                                        confirmStep = 1
                                    },
                                ) {
                                    UncreditedPayslipRow(
                                        payslip = slip,
                                        dueDate = slip.payableOn ?: derived.creditDates[slip.referenceMonth to slip.netCents],
                                        today = state.today,
                                        hidden = hidden,
                                        onClick = { onEvent(NoipaEvent.PayslipSelected(slip.id)) },
                                    )
                                }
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
                                val key = pendingInstallmentKey(report.period)
                                val label = "Rata ${monthTitle(report.period)}"
                                SwipeToIgnoreRow(
                                    onSwipeIgnore = {
                                        pendingIgnore = key to label
                                        confirmStep = 1
                                    },
                                ) {
                                    InstallmentReportRow(
                                        report = report,
                                        today = state.today,
                                        hidden = hidden,
                                        onClick = { onEvent(NoipaEvent.InstallmentSelected(report.period)) },
                                    )
                                }
                            }
                        }

                        if (!hasOfficialItems && contractEstimates.isNotEmpty()) {
                            item(key = "only-estimates-banner") {
                                Explanation(stringResource(R.string.noipa_pending_only_estimates_banner))
                            }
                        }

                        if (contractEstimates.isNotEmpty()) {
                            item(key = "group-contract-estimates") {
                                HelpGroupTitle(
                                    text = stringResource(R.string.noipa_pending_group_contract_estimates),
                                    help = HelpText(
                                        title = stringResource(R.string.noipa_pending_group_contract_estimates),
                                        body = stringResource(R.string.noipa_pending_group_contract_estimates_help_body),
                                        why = stringResource(R.string.noipa_pending_group_contract_estimates_help_why),
                                    ),
                                    trailing = contractEstimates.sumOf { it.estimatedNetCents }
                                        .takeIf { it > 0L }
                                        ?.let { "~ ${formatAmount(it, hidden)}" },
                                )
                            }
                            items(
                                items = contractEstimates,
                                key = { it.key },
                                contentType = { "contract_estimate_row" },
                            ) { estimate ->
                                val label = "${monthTitle(estimate.period)} (${estimate.contractLabel})"
                                SwipeToIgnoreRow(
                                    onSwipeIgnore = {
                                        pendingIgnore = estimate.key to label
                                        confirmStep = 1
                                    },
                                ) {
                                    ContractEstimateRow(
                                        estimate = estimate,
                                        hidden = hidden,
                                        onClick = { selectedEstimate = estimate },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val target = pendingIgnore
    if (target != null && confirmStep == 1) {
        AlertDialog(
            onDismissRequest = {
                pendingIgnore = null
                confirmStep = 0
            },
            title = { Text(stringResource(R.string.noipa_pending_ignore_step1_title)) },
            text = { Text(stringResource(R.string.noipa_pending_ignore_step1_message, target.second)) },
            confirmButton = {
                TextButton(onClick = { confirmStep = 2 }) {
                    Text(stringResource(R.string.noipa_pending_ignore_continue))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingIgnore = null
                        confirmStep = 0
                    },
                ) {
                    Text(stringResource(R.string.noipa_pending_ignore_cancel))
                }
            },
        )
    } else if (target != null && confirmStep == 2) {
        AlertDialog(
            onDismissRequest = {
                pendingIgnore = null
                confirmStep = 0
            },
            title = { Text(stringResource(R.string.noipa_pending_ignore_step2_title)) },
            text = { Text(stringResource(R.string.noipa_pending_ignore_step2_message, target.second)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(NoipaEvent.IgnorePendingItem(target.first))
                        pendingIgnore = null
                        confirmStep = 0
                    },
                ) {
                    Text(
                        text = stringResource(R.string.noipa_pending_ignore_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingIgnore = null
                        confirmStep = 0
                    },
                ) {
                    Text(stringResource(R.string.noipa_pending_ignore_cancel))
                }
            },
        )
    }

    selectedEstimate?.let { estimate ->
        ContractEstimateDetailDialog(
            estimate = estimate,
            hidden = hidden,
            onDismiss = { selectedEstimate = null },
        )
    }
}

@Composable
private fun ContractEstimateRow(
    estimate: ContractPaymentEstimate,
    hidden: Boolean,
    onClick: () -> Unit,
) {
    val sourceLabel = contractEstimateSourceLabel(estimate.source)
    val confidenceLabel = contractEstimateConfidenceLabel(estimate.confidence)
    val payDateText = shortDate(estimate.expectedPayDate)
    val paySentence = if (estimate.isShortSubstitution) {
        stringResource(R.string.noipa_contract_est_pay_date_short, payDateText)
    } else {
        stringResource(R.string.noipa_contract_est_pay_date, payDateText)
    }
    val periodRange = stringResource(
        R.string.noipa_contract_est_period_days,
        shortDate(estimate.periodStart),
        shortDate(estimate.periodEnd),
        estimate.workedDays,
        estimate.monthDays,
    )
    val accent = when (estimate.confidence) {
        ContractEstimateConfidence.HIGH -> Accent.PRIMARY
        ContractEstimateConfidence.MEDIUM -> Accent.SECONDARY
        ContractEstimateConfidence.LOW -> Accent.TERTIARY
    }
    ListRow(
        icon = Icons.Filled.Schedule,
        accent = accent,
        title = monthTitle(estimate.period),
        subtitle = "${estimate.contractLabel}\n$periodRange\n$paySentence",
        highlight = "$sourceLabel · $confidenceLabel",
        onClick = onClick,
        stackTrailingOnLargeFont = true,
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "~ ${formatAmount(estimate.estimatedNetCents, hidden)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

@Composable
private fun ContractEstimateDetailDialog(
    estimate: ContractPaymentEstimate,
    hidden: Boolean,
    onDismiss: () -> Unit,
) {
    val deductions = (estimate.estimatedGrossCents - estimate.estimatedNetCents).coerceAtLeast(0L)
    val hoursText = estimate.actualHours?.let {
        val actual = if (it % 1.0 == 0.0) {
            it.toInt().toString()
        } else {
            String.format(java.util.Locale.getDefault(), "%.1f", it)
        }
        val full = if (estimate.fullHours % 1.0 == 0.0) {
            estimate.fullHours.toInt().toString()
        } else {
            String.format(java.util.Locale.getDefault(), "%.1f", estimate.fullHours)
        }
        "${actual}h / ${full}h"
    } ?: "—"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.noipa_contract_est_detail_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                Text(
                    text = "${monthTitle(estimate.period)} · ${estimate.contractLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                DetailStatLine(stringResource(R.string.noipa_contract_est_detail_gross), formatAmount(estimate.estimatedGrossCents, hidden))
                DetailStatLine(stringResource(R.string.noipa_contract_est_detail_deductions), "− ${formatAmount(deductions, hidden)}")
                DetailStatLine(stringResource(R.string.noipa_contract_est_detail_net), "~ ${formatAmount(estimate.estimatedNetCents, hidden)}", emphasized = true)
                DetailStatLine(stringResource(R.string.noipa_contract_est_detail_days), "${estimate.workedDays} / ${estimate.monthDays}")
                DetailStatLine(stringResource(R.string.noipa_contract_est_detail_hours), hoursText)
                DetailStatLine(
                    stringResource(R.string.noipa_contract_est_detail_source),
                    "${contractEstimateSourceLabel(estimate.source)} (${contractEstimateConfidenceLabel(estimate.confidence)})",
                )
                Text(
                    text = stringResource(R.string.noipa_contract_est_detail_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.Xs),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.noipa_contract_est_close))
            }
        },
    )
}

@Composable
private fun DetailStatLine(
    label: String,
    value: String,
    emphasized: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun contractEstimateSourceLabel(source: ContractEstimateSource): String = when (source) {
    ContractEstimateSource.CONTRACT_INSTALLMENT_GROSS -> stringResource(R.string.noipa_contract_est_source_gross)
    ContractEstimateSource.PAYSLIP_MEDIAN_PRORATED -> stringResource(R.string.noipa_contract_est_source_payslips)
    ContractEstimateSource.CCNL_TABLE_ESTIMATE -> stringResource(R.string.noipa_contract_est_source_ccnl)
}

@Composable
private fun contractEstimateConfidenceLabel(confidence: ContractEstimateConfidence): String = when (confidence) {
    ContractEstimateConfidence.HIGH -> stringResource(R.string.noipa_contract_est_confidence_high)
    ContractEstimateConfidence.MEDIUM -> stringResource(R.string.noipa_contract_est_confidence_medium)
    ContractEstimateConfidence.LOW -> stringResource(R.string.noipa_contract_est_confidence_low)
}

private fun pendingInstallmentKey(period: YearMonth): String = "inst:$period"

private fun pendingPaymentKey(payment: SchoolPayment): String {
    val ref = payment.reference?.let { "${it.enrolment}-${it.installment}-${it.emission}" }.orEmpty()
    return "pay:${payment.paidIn}|${payment.competence}|${payment.amountCents}|$ref"
}

private fun pendingAnnouncedKey(announced: UpcomingPayment): String =
    "ann:${announced.installment}|${announced.orderNumber}|${announced.netCents}"

private fun pendingPayslipKey(payslip: Payslip): String = "slip:${payslip.id}"

@Composable
private fun SwipeToIgnoreRow(
    onSwipeIgnore: () -> Unit,
    content: @Composable () -> Unit,
) {
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { 88.dp.toPx() }
    val maxSwipePx = with(LocalDensity.current) { 128.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large),
    ) {
        if (offsetX.value < -4f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = Spacing.M),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Text(
                        text = stringResource(R.string.noipa_pending_ignore_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offsetX.value }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (offsetX.value + delta).coerceIn(-maxSwipePx, 0f)
                            offsetX.snapTo(next)
                        }
                    },
                    onDragStopped = {
                        val trigger = offsetX.value <= -thresholdPx
                        scope.launch {
                            offsetX.animateTo(0f)
                            if (trigger) onSwipeIgnore()
                        }
                    },
                ),
        ) {
            content()
        }
    }
}
