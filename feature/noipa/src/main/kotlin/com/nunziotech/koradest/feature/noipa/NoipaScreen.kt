package com.nunziotech.koradest.feature.noipa

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.feature.noipa.contracts.ContractDetailScreen
import com.nunziotech.koradest.feature.noipa.declarations.SelfDeclarationRoute
import com.nunziotech.koradest.feature.noipa.seniority.SeniorityRoute
import com.nunziotech.koradest.feature.noipa.severance.SeveranceDetailScreen
import com.nunziotech.koradest.feature.noipa.ui.AnalysisScreen
import com.nunziotech.koradest.feature.noipa.ui.InstallmentDetailScreen
import com.nunziotech.koradest.feature.noipa.ui.LoginChooserSheet
import com.nunziotech.koradest.feature.noipa.ui.NoipaHome
import com.nunziotech.koradest.feature.noipa.ui.NoipaSectionScreen
import com.nunziotech.koradest.feature.noipa.ui.PaymentDetailScreen

private const val HomeKey = "home"
private const val SlideDivisor = 6

sealed interface NoipaDeepLink {
    data class CurrentPayslip(val payslipId: String? = null) : NoipaDeepLink
    data object NextPayment : NoipaDeepLink
    data object Forecast : NoipaDeepLink
}

@Composable
fun NoipaRoute(
    modifier: Modifier = Modifier,
    deepLink: NoipaDeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {},
    viewModel: NoipaViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(deepLink, state.loading) {
        if (deepLink == null || state.loading) return@LaunchedEffect
        when (deepLink) {
            is NoipaDeepLink.CurrentPayslip -> {
                val targetId = deepLink.payslipId
                    ?: state.snapshot.payslips.maxWithOrNull(compareBy({ it.referenceMonth }, { it.producedOn }))?.id
                if (targetId != null) {
                    viewModel.onEvent(NoipaEvent.PayslipSelected(targetId))
                } else {
                    viewModel.onEvent(NoipaEvent.SectionSelected(NoipaSection.PAYSLIPS))
                }
            }
            NoipaDeepLink.NextPayment -> {
                viewModel.onEvent(NoipaEvent.SectionSelected(NoipaSection.PAYMENTS))
            }
            NoipaDeepLink.Forecast -> {
                viewModel.onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.FORECAST))
            }
        }
        onDeepLinkConsumed()
    }
    NoipaScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun NoipaScreen(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit, modifier: Modifier = Modifier) {
    val payslip = state.selectedPayslip
    val certificate = state.selectedCertificate
    val selfDeclaration = state.selectedSelfDeclaration
    val payment = remember(state.selectedPayment, state.derived.payments) {
        state.selectedPayment?.let { reference ->
            state.derived.payments.firstOrNull { it.reference == reference }
        }
    }
    val selectedInstallment = state.selectedInstallment
    val selectedContract = remember(state.selectedContractId, state.derived.contracts) {
        state.selectedContractId?.let { id -> state.derived.contracts.firstOrNull { it.detailId == id } }
    }
    val selectedSeverance = remember(state.selectedSeveranceId, state.derived.severance) {
        state.selectedSeveranceId?.let { id -> state.derived.severance.firstOrNull { it.detailId == id } }
    }
    val snackbar = remember { SnackbarHostState() }
    val saved = rememberSaveableStateHolder()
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
                com.nunziotech.koradest.core.domain.calc.PayslipAnalyzer.previousOf(payslip, state.snapshot.payslips)
            }
            val lastYear = remember(payslip, state.snapshot.payslips) {
                com.nunziotech.koradest.core.domain.calc.PayslipAnalyzer.sameMonthLastYearOf(payslip, state.snapshot.payslips)
            }
            val sameMonth = remember(payslip, state.snapshot.payslips) {
                state.snapshot.payslips
                    .filter { it.referenceMonth == payslip.referenceMonth }
                    .sortedWith(compareByDescending<com.nunziotech.koradest.core.model.Payslip> { it.payableOn }
                        .thenByDescending { it.producedOn }
                        .thenByDescending { it.netCents })
            }
            val linkedPayments = remember(payslip, state.archive.payments) {
                val ymPrefix = "%04d%02d".format(payslip.referenceMonth.year, payslip.referenceMonth.monthValue)
                state.archive.payments.filter { detail ->
                    detail.reference.installment.startsWith(ymPrefix) ||
                        detail.payableOn?.let(java.time.YearMonth::from) == payslip.referenceMonth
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
        certificate != null -> {
            BackHandler { onEvent(NoipaEvent.CertificateSelected(null)) }
            CertificateRoute(
                certificate = certificate,
                onBack = { onEvent(NoipaEvent.CertificateSelected(null)) },
                modifier = modifier,
            )
        }
        selfDeclaration != null -> {
            BackHandler { onEvent(NoipaEvent.SelfDeclarationSelected(null)) }
            SelfDeclarationRoute(
                declaration = selfDeclaration,
                onBack = { onEvent(NoipaEvent.SelfDeclarationSelected(null)) },
                modifier = modifier,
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
        selectedContract != null -> {
            BackHandler { onEvent(NoipaEvent.ContractSelected(null)) }
            Feedback(state, snackbar, onEvent)
            ContractDetailScreen(
                contract = selectedContract,
                detail = state.derived.contractDetailsById[selectedContract.detailId],
                state = state,
                snackbar = snackbar,
                onEvent = onEvent,
                modifier = modifier,
            )
        }
        selectedSeverance != null -> {
            BackHandler { onEvent(NoipaEvent.SeveranceSelected(null)) }
            Feedback(state, snackbar, onEvent)
            SeveranceDetailScreen(
                file = selectedSeverance,
                detail = state.derived.severanceDetailsById[selectedSeverance.detailId],
                state = state,
                snackbar = snackbar,
                onEvent = onEvent,
                modifier = modifier,
            )
        }
        state.analysis == NoipaAnalysis.SENIORITY -> {
            BackHandler { onEvent(NoipaEvent.AnalysisSelected(null)) }
            SeniorityRoute(onBack = { onEvent(NoipaEvent.AnalysisSelected(null)) }, modifier = modifier)
        }
        state.analysis != null -> {
            BackHandler { onEvent(NoipaEvent.AnalysisSelected(null)) }
            AnalysisScreen(analysis = state.analysis, state = state, onEvent = onEvent, modifier = modifier)
        }
        else -> {
            Feedback(state, snackbar, onEvent)
            AnimatedContent(
                targetState = state.section,
                modifier = modifier,
                transitionSpec = {
                    val direction = if (targetState != null) 1 else -1
                    (slideInHorizontally { direction * it / SlideDivisor } + fadeIn()) togetherWith
                        (slideOutHorizontally { -direction * it / SlideDivisor } + fadeOut())
                },
                label = "noipa-section",
            ) { section ->
                saved.SaveableStateProvider(section?.name ?: HomeKey) {
                    if (section == null) {
                        NoipaHome(state = state, snackbar = snackbar, onEvent = onEvent)
                    } else {
                        BackHandler { onEvent(NoipaEvent.SectionSelected(null)) }
                        NoipaSectionScreen(section = section, state = state, snackbar = snackbar, onEvent = onEvent)
                    }
                }
            }
        }
    }
    Dialogs(state, onEvent)
}

@Composable
internal fun Feedback(state: NoipaUiState, snackbar: SnackbarHostState, onEvent: (NoipaEvent) -> Unit) {
    val failure = state.failure?.message()
    val notice = state.notice?.let {
        stringResource(
            when (it) {
                NoipaNotice.SYNCED -> R.string.noipa_synced
                NoipaNotice.SALARY_APPLIED -> R.string.noipa_salary_applied
                NoipaNotice.PENDING_VERIFIED -> R.string.noipa_pending_verified
            },
        )
    }
    LaunchedEffect(failure, notice) {
        val text = failure ?: notice ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        onEvent(NoipaEvent.FeedbackShown)
    }
}

@Composable
internal fun Dialogs(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    if (state.loginChooser) {
        LoginChooserSheet(
            onSelected = { onEvent(NoipaEvent.LoginClicked(it)) },
            onDismiss = { onEvent(NoipaEvent.LoginChooserDismissed) },
        )
    }
    state.consentPrompt?.let {
        ConfirmDialog(
            title = stringResource(R.string.noipa_consent_title),
            message = stringResource(R.string.noipa_consent_message),
            confirmLabel = stringResource(R.string.noipa_consent_grant),
            onConfirm = { onEvent(NoipaEvent.ConsentAnswered(true)) },
            onDismiss = { onEvent(NoipaEvent.ConsentAnswered(false)) },
        )
    }
    if (state.signOutPrompt) {
        ConfirmDialog(
            title = stringResource(R.string.noipa_signout_title),
            message = stringResource(R.string.noipa_signout_message),
            onConfirm = { onEvent(NoipaEvent.SignOutConfirmed) },
            onDismiss = { onEvent(NoipaEvent.SignOutDismissed) },
        )
    }
}
