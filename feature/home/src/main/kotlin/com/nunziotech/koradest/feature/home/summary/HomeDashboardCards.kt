package com.nunziotech.koradest.feature.home.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.InfoHelp
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.feature.home.R
import java.time.YearMonth

private const val MaxBadgeCount = 99

@Composable
internal fun HomeTopBar(
    userName: String,
    amountsHidden: Boolean,
    onToggleAmounts: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
    unreadAlerts: Int = 0,
    onOpenInbox: () -> Unit = {},
) {
    val firstName = userName.trim().substringBefore(' ').takeIf { it.isNotBlank() }
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = Spacing.Xxs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (firstName != null) {
                stringResource(R.string.home_header_greeting, firstName)
            } else {
                stringResource(R.string.home_header_greeting_generic)
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenInbox) {
                BadgedBox(
                    badge = {
                        if (unreadAlerts > 0) {
                            Badge { Text(if (unreadAlerts > MaxBadgeCount) "$MaxBadgeCount+" else unreadAlerts.toString()) }
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = pluralStringResource(R.plurals.home_inbox_unread, unreadAlerts, unreadAlerts),
                    )
                }
            }
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search_title))
            }
            IconButton(onClick = onToggleAmounts) {
                Icon(
                    imageVector = if (amountsHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = stringResource(
                        if (amountsHidden) R.string.home_show_amounts else R.string.home_hide_amounts,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun HomeUrgentAlertsStrip(
    expiredDocumentsCount: Int,
    unclassifiedContractsCount: Int,
    onOpenProfile: () -> Unit,
    onOpenCareer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (expiredDocumentsCount <= 0 && unclassifiedContractsCount <= 0) return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        if (expiredDocumentsCount > 0) {
            UrgentAlertRow(
                text = pluralStringResource(
                    R.plurals.home_alert_expired_docs,
                    expiredDocumentsCount,
                    expiredDocumentsCount,
                ),
                error = true,
                onClick = onOpenProfile,
            )
        }
        if (unclassifiedContractsCount > 0) {
            UrgentAlertRow(
                text = pluralStringResource(
                    R.plurals.home_alert_unclassified_contracts,
                    unclassifiedContractsCount,
                    unclassifiedContractsCount,
                ),
                error = false,
                onClick = onOpenCareer,
            )
        }
    }
}

@Composable
private fun UrgentAlertRow(text: String, error: Boolean, onClick: () -> Unit) {
    val container = if (error) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val content = if (error) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = container,
        contentColor = content,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (error) Icons.Filled.Error else Icons.Filled.Warning,
                contentDescription = null,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
internal fun CurrentMonthPaymentBigCard(
    dashboard: Dashboard?,
    amountsHidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillCardHeight: Boolean = false,
) {
    val sync = com.nunziotech.koradest.core.designsystem.rich.LocalNoipaSyncProgress.current
    val payslip = dashboard?.currentPayslip
    val monthPayslips = dashboard?.currentMonthPayslips.orEmpty()
    val fallbackCredit = dashboard?.credits?.last
    val month = payslip?.referenceMonth ?: fallbackCredit?.month ?: dashboard?.now?.toLocalDate()?.let(YearMonth::from)
    val amountCents = dashboard?.currentMonthTotalNetCents
        ?: payslip?.netCents
        ?: fallbackCredit?.monthTotalCents
        ?: fallbackCredit?.amountCents
    val date = payslip?.payableOn ?: fallbackCredit?.date
    val payslipCount = when {
        monthPayslips.isNotEmpty() -> monthPayslips.size
        fallbackCredit != null -> fallbackCredit.monthCount
        else -> 0
    }
    val noticesCount = dashboard?.currentMonthNoticesCount ?: 0
    val loadingThisCard = sync.isLoadingPayslips || (amountCents == null && sync.active)
    val primaryText = when {
        amountCents == null && loadingThisCard -> stringResource(R.string.home_card_loading_title)
        amountCents == null -> stringResource(R.string.home_card_current_payment_empty)
        amountsHidden -> HiddenAmount
        else -> MoneyFormatter.format(amountCents)
    }
    val deltaCents = dashboard?.currentPayslipDeltaCents
    val prevMonth = dashboard?.previousPayslipMonth
    val deltaPart = if (deltaCents != null && prevMonth != null) {
        val formattedDelta = when {
            amountsHidden -> HiddenAmount
            deltaCents > 0L -> "+${MoneyFormatter.format(deltaCents)}"
            deltaCents < 0L -> "−${MoneyFormatter.format(kotlin.math.abs(deltaCents))}"
            else -> MoneyFormatter.format(0L)
        }
        stringResource(
            R.string.home_card_delta_vs,
            formattedDelta,
            com.nunziotech.koradest.core.designsystem.rich.shortMonth(prevMonth),
        )
    } else {
        null
    }
    val countPart = if (payslipCount > 1) {
        pluralStringResource(R.plurals.home_card_payslips_count, payslipCount, payslipCount)
    } else {
        null
    }
    val noticePart = if (noticesCount > 0) {
        pluralStringResource(R.plurals.home_card_noipa_notices, noticesCount, noticesCount)
    } else {
        null
    }
    val syncPart = if (sync.isLoadingPayslips || sync.isLoadingPayments) {
        stringResource(R.string.home_card_updating_online)
    } else {
        null
    }
    val datePart = date?.let { stringResource(R.string.home_card_current_payment_paid_on, shortDate(it)) }
    val detailText = when {
        amountCents == null && loadingThisCard -> stringResource(R.string.home_card_loading_payslips_hint)
        amountCents == null -> stringResource(R.string.home_card_current_payment_empty_hint)
        else -> listOfNotNull(countPart, datePart, deltaPart, noticePart, syncPart).joinToString(" · ")
            .ifBlank { stringResource(R.string.home_card_current_payment_action) }
    }
    val actionLabel = if (payslipCount > 1) {
        stringResource(R.string.home_card_current_payment_action_multi)
    } else {
        stringResource(R.string.home_card_current_payment_action)
    }
    HomeBigFeatureCard(
        title = stringResource(R.string.home_card_current_payment_title),
        badgeText = if (loadingThisCard && amountCents == null) {
            stringResource(R.string.home_card_loading_badge)
        } else {
            month?.let(::monthTitle)
        },
        headline = primaryText,
        detail = detailText,
        actionLabel = actionLabel,
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        colors = Gradients.Ocean,
        index = 0,
        onClick = onClick,
        fillCardHeight = fillCardHeight,
        modifier = modifier,
        help = homeHelp(R.string.home_help_current_title, R.string.home_help_current_body, R.string.home_help_current_why),
    )
}

@Composable
internal fun NextPaymentBigCard(
    dashboard: Dashboard?,
    amountsHidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillCardHeight: Boolean = false,
) {
    val sync = com.nunziotech.koradest.core.designsystem.rich.LocalNoipaSyncProgress.current
    val credits = dashboard?.credits
    val next = credits?.next
    val pending = credits?.pendingInstallments.orEmpty()
    val pendingCount = pending.size
    val pendingTotalCents = credits?.pendingTotalCents ?: 0L
    val arrearsCount = credits?.arrearsCount ?: 0
    val oldestPending = credits?.oldestPending
    val today = dashboard?.now?.toLocalDate()
    val expectedMonth = next?.month ?: oldestPending?.period ?: today?.let { YearMonth.from(it).plusMonths(1) }
    val loadingNext = sync.isLoadingPayments
    val primaryText = when {
        next == null && pendingCount == 0 && loadingNext -> stringResource(R.string.home_card_loading_title)
        next != null -> if (amountsHidden) HiddenAmount else MoneyFormatter.format(next.monthTotalCents)
        pendingCount > 0 && pendingTotalCents > 0L -> if (amountsHidden) HiddenAmount else MoneyFormatter.format(pendingTotalCents)
        pendingCount > 0 -> pluralStringResource(R.plurals.home_card_pending_rates_count, pendingCount, pendingCount)
        else -> stringResource(R.string.home_card_next_payment_empty)
    }
    val countPart = if (next != null && next.monthCount > 1) {
        pluralStringResource(R.plurals.home_card_installments_count, next.monthCount, next.monthCount)
    } else {
        null
    }
    val pendingPart = if (oldestPending != null) {
        val stageLabel = stringResource(homeStageLabel(oldestPending.stage))
        val monthLabel = com.nunziotech.koradest.core.designsystem.rich.shortMonth(oldestPending.period)
        if (pendingCount > 1) {
            pluralStringResource(
                R.plurals.home_card_pending_multi_summary,
                pendingCount,
                pendingCount,
                monthLabel,
                stageLabel,
            )
        } else {
            stringResource(R.string.home_card_pending_single_summary, monthLabel, stageLabel)
        }
    } else {
        null
    }
    val schedulePart = when {
        next == null && pendingCount == 0 && loadingNext -> stringResource(R.string.home_card_loading_payments_hint)
        next == null && pendingCount == 0 -> stringResource(R.string.home_card_next_payment_empty_hint)
        next != null && next.date != null && today != null -> {
            val days = next.daysFrom(today)
            val dateText = shortDate(next.date!!)
            when {
                days == null -> stringResource(R.string.home_card_next_payment_date, dateText)
                days <= 0 -> stringResource(R.string.home_card_next_payment_today)
                else -> pluralStringResource(R.plurals.home_card_next_payment_days, days, days, dateText)
            }
        }
        next != null -> stringResource(R.string.home_card_next_payment_action)
        else -> null
    }
    val syncPart = if ((next != null || pendingCount > 0) && loadingNext) {
        stringResource(R.string.home_card_updating_online)
    } else {
        null
    }
    val detailText = listOfNotNull(countPart, schedulePart, pendingPart, syncPart)
        .joinToString(" · ")
        .ifBlank { stringResource(R.string.home_card_next_payment_action) }
    val badgeText = when {
        next == null && pendingCount == 0 && loadingNext -> stringResource(R.string.home_card_loading_badge)
        arrearsCount > 0 && oldestPending != null -> pluralStringResource(
            R.plurals.home_card_arrears_badge,
            arrearsCount,
            arrearsCount,
            com.nunziotech.koradest.core.designsystem.rich.shortMonth(oldestPending.period),
        )
        pendingCount > 0 && next == null -> pluralStringResource(R.plurals.home_card_pending_rates_count, pendingCount, pendingCount)
        else -> expectedMonth?.let(::monthTitle)
    }
    val actionLabel = if (pendingCount > 0) {
        stringResource(R.string.home_card_pending_rates_action)
    } else {
        stringResource(R.string.home_card_next_payment_action)
    }
    HomeBigFeatureCard(
        title = stringResource(R.string.home_card_next_payment_title),
        badgeText = badgeText,
        headline = primaryText,
        detail = detailText,
        actionLabel = actionLabel,
        icon = Icons.Filled.EventAvailable,
        colors = if (arrearsCount > 0 && next == null) Gradients.Sunset else Gradients.Violet,
        index = 1,
        onClick = onClick,
        fillCardHeight = fillCardHeight,
        modifier = modifier,
        help = homeHelp(R.string.home_help_next_title, R.string.home_help_next_body, R.string.home_help_next_why),
    )
}

private fun homeStageLabel(stage: com.nunziotech.koradest.core.domain.calc.InstallmentStage): Int = when (stage) {
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.ELABORATING -> R.string.home_stage_elaborating
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.SCHOOL_AUTHORIZED -> R.string.home_stage_school_auth
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.WAITING_FUNDS -> R.string.home_stage_waiting_funds
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.PAYMENT_AUTHORIZED -> R.string.home_stage_payment_auth
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.PAID -> R.string.home_stage_paid
    com.nunziotech.koradest.core.domain.calc.InstallmentStage.CANCELLED_OR_BLOCKED -> R.string.home_stage_blocked
}

@Composable
internal fun RealAvailabilityBigCard(
    dashboard: Dashboard?,
    amountsHidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillCardHeight: Boolean = false,
) {
    val sync = com.nunziotech.koradest.core.designsystem.rich.LocalNoipaSyncProgress.current
    val month = dashboard?.month
    val started = dashboard?.budgetStarted == true
    val availableCents = month?.availableCents ?: 0L
    val negative = started && availableCents < 0L
    val primaryText = when {
        !started && sync.isLoadingPayments -> stringResource(R.string.home_card_loading_title)
        !started -> MoneyFormatter.format(0L)
        amountsHidden -> HiddenAmount
        else -> MoneyFormatter.format(availableCents)
    }
    val dailyText = when {
        !started && sync.isLoadingPayments -> stringResource(R.string.home_card_loading_budget_hint)
        started && month != null -> {
            val daily = if (amountsHidden) HiddenAmount else MoneyFormatter.format(month.dailyCents)
            val base = if (negative) stringResource(R.string.home_card_real_balance_short)
            else stringResource(R.string.home_card_real_balance_daily, daily)
            if (sync.isLoadingPayments) "$base · ${stringResource(R.string.home_card_updating_online)}" else base
        }
        else -> stringResource(R.string.home_card_real_balance_empty_hint)
    }
    val spentPill = if (started && month != null && month.spentCents > 0L) {
        val spent = if (amountsHidden) HiddenAmount else MoneyFormatter.format(month.spentCents)
        stringResource(R.string.home_card_real_balance_spent, spent)
    } else if (sync.isLoadingPayments) {
        stringResource(R.string.home_card_loading_badge)
    } else {
        null
    }
    HomeBigFeatureCard(
        title = stringResource(R.string.home_card_real_balance_title),
        badgeText = spentPill,
        headline = primaryText,
        detail = dailyText,
        actionLabel = stringResource(R.string.home_card_real_balance_action),
        icon = Icons.Filled.AccountBalanceWallet,
        colors = if (negative) Gradients.Sunset else Gradients.Emerald,
        index = 2,
        onClick = onClick,
        fillCardHeight = fillCardHeight,
        modifier = modifier,
        help = homeHelp(R.string.home_help_real_balance_title, R.string.home_help_real_balance_body, R.string.home_help_real_balance_why),
    )
}

@Composable
private fun HomeBigFeatureCard(
    title: String,
    badgeText: String?,
    headline: String,
    detail: String,
    actionLabel: String,
    icon: ImageVector,
    colors: List<Color>,
    index: Int,
    onClick: () -> Unit,
    fillCardHeight: Boolean,
    modifier: Modifier = Modifier,
    help: HelpText? = null,
) {
    val largeFont = com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale()
    GradientCard(
        colors = colors,
        modifier = modifier.fillMaxWidth().appear(index),
        watermark = icon,
        onClick = onClick,
    ) {
        Column(
            modifier = (if (fillCardHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).padding(Spacing.M),
            verticalArrangement = if (fillCardHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(Spacing.S),
        ) {
            if (badgeText != null && largeFont) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        GlassBadge(icon)
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                            modifier = Modifier.weight(1f),
                        )
                        help?.let { HelpOnGradient(it) }
                    }
                    GlassPill(badgeText)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        GlassBadge(icon)
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                        )
                        help?.let { HelpOnGradient(it) }
                    }
                    if (badgeText != null) {
                        GlassPill(badgeText)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText(
                    text = headline,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                    minFontSize = androidx.compose.ui.unit.TextUnit(18f, androidx.compose.ui.unit.TextUnitType.Sp),
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient.copy(alpha = 0.92f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = OnGradient.copy(alpha = 0.88f),
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = OnGradient,
                )
            }
        }
    }
}

@Composable
private fun HelpOnGradient(help: HelpText) {
    CompositionLocalProvider(LocalContentColor provides OnGradient) { InfoHelp(help) }
}

@Composable
private fun homeHelp(@androidx.annotation.StringRes title: Int, @androidx.annotation.StringRes body: Int, @androidx.annotation.StringRes why: Int): HelpText =
    HelpText(title = stringResource(title), body = stringResource(body), why = stringResource(why))
