package com.nunziotech.koradest.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.home.summary.CurrentMonthPaymentBigCard
import com.nunziotech.koradest.feature.home.summary.HomeTopBar
import com.nunziotech.koradest.feature.home.summary.NextPaymentBigCard
import com.nunziotech.koradest.feature.home.summary.RealAvailabilityBigCard

private val MinBigCardHeight = 168.dp
private val CompactScreenMinHeight = 740.dp

@Composable
fun HomeRoute(
    onOpen: (HomeShortcut) -> Unit,
    modifier: Modifier = Modifier,
    unreadAlerts: Int = 0,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onOpen = onOpen,
        unreadAlerts = unreadAlerts,
        onToggleAmounts = viewModel::onToggleAmounts,
        onDismissChecklist = viewModel::onDismissChecklist,
        onDismissWelcome = viewModel::onDismissWelcome,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpen: (HomeShortcut) -> Unit,
    modifier: Modifier = Modifier,
    unreadAlerts: Int = 0,
    onToggleAmounts: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onDismissChecklist: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onDismissWelcome: () -> Unit = {},
) {
    val content = state as? HomeUiState.Content
    val dashboard = content?.dashboard
    val amountsHidden = content?.amountsHidden ?: false

    Scaffold(modifier = modifier) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val hasUrgentAlerts = (content?.expiredDocumentsCount ?: 0) > 0 || (content?.unclassifiedContractsCount ?: 0) > 0
            val horizontalPadding = if (maxWidth >= Dimensions.MediumWidthLimit) Spacing.L else Spacing.M
            val fitToScreen = maxHeight >= CompactScreenMinHeight &&
                maxWidth >= 360.dp &&
                fontScale <= 1.05f &&
                !hasUrgentAlerts
            val containerModifier = Modifier
                .widthIn(max = Dimensions.ContentMaxWidth)
                .fillMaxSize()
                .let { if (fitToScreen) it else it.verticalScroll(rememberScrollState()) }
                .padding(horizontal = horizontalPadding, vertical = Spacing.S)

            Column(
                modifier = containerModifier,
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                val cardModifier = if (fitToScreen) {
                    Modifier.weight(1f).heightIn(min = MinBigCardHeight)
                } else {
                    Modifier.heightIn(min = MinBigCardHeight)
                }
                HomeTopBar(
                    userName = dashboard?.userName.orEmpty(),
                    amountsHidden = amountsHidden,
                    onToggleAmounts = onToggleAmounts,
                    onOpenSearch = { onOpen(HomeShortcut.SEARCH) },
                    unreadAlerts = unreadAlerts,
                    onOpenInbox = { onOpen(HomeShortcut.INBOX) },
                )
                com.nunziotech.koradest.feature.home.summary.HomeUrgentAlertsStrip(
                    expiredDocumentsCount = content?.expiredDocumentsCount ?: 0,
                    unclassifiedContractsCount = content?.unclassifiedContractsCount ?: 0,
                    onOpenProfile = { onOpen(HomeShortcut.PROFILE) },
                    onOpenCareer = { onOpen(HomeShortcut.CAREER) },
                )
                CurrentMonthPaymentBigCard(
                    dashboard = dashboard,
                    amountsHidden = amountsHidden,
                    onClick = { onOpen(HomeShortcut.CURRENT_PAYSLIP) },
                    fillCardHeight = fitToScreen,
                    modifier = cardModifier,
                )
                NextPaymentBigCard(
                    dashboard = dashboard,
                    amountsHidden = amountsHidden,
                    onClick = { onOpen(HomeShortcut.NEXT_PAYMENT) },
                    onOpenForecast = { onOpen(HomeShortcut.NEXT_PAYMENT_FORECAST) },
                    fillCardHeight = fitToScreen,
                    modifier = cardModifier,
                )
                RealAvailabilityBigCard(
                    dashboard = dashboard,
                    amountsHidden = amountsHidden,
                    onClick = { onOpen(HomeShortcut.BUDGET) },
                    fillCardHeight = fitToScreen,
                    modifier = cardModifier,
                )
                com.nunziotech.koradest.core.designsystem.rich.ListRow(
                    icon = Icons.Filled.AccountBalance,
                    accent = com.nunziotech.koradest.core.designsystem.rich.Accent.PRIMARY,
                    title = stringResource(R.string.home_app_advisor),
                    subtitle = stringResource(R.string.home_app_advisor_hint),
                    onClick = { onOpen(HomeShortcut.ADVISOR) },
                    trailing = {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                        )
                    },
                )
            }
        }
    }
}
