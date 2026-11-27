package com.nunziotech.koradest.feature.home.summary

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.School
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.component.LabeledProgress
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.R
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun LazyGridScope.homeSummary(dashboard: Dashboard, onOpen: (HomeShortcut) -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader(stringResource(R.string.home_summary)) }
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    val school = dashboard.school
    if (school == null) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyState(
                icon = Icons.Filled.School,
                title = stringResource(R.string.home_no_school_title),
                message = stringResource(R.string.home_no_school_message),
                actionLabel = stringResource(R.string.home_no_school_action),
                onAction = { onOpen(HomeShortcut.SCHOOL) },
            )
        }
    } else {
        item(span = { GridItemSpan(maxLineSpan) }) {
            KpiCard(
                label = stringResource(R.string.home_school),
                value = school.schoolName,
                supporting = stringResource(R.string.home_school_code, school.mechanographicCode),
                icon = Icons.Filled.School,
            )
        }
        dashboard.service?.let { service ->
            item(span = { GridItemSpan(maxLineSpan.coerceAtMost(2)) }) {
                LabeledProgress(
                    label = stringResource(R.string.home_service),
                    valueText = stringResource(R.string.home_service_value, service.daysServed, service.daysRequired),
                    progress = service.progress,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    item(span = { GridItemSpan(maxLineSpan.coerceAtMost(2)) }) {
        KpiCard(
            label = stringResource(R.string.home_sick),
            value = pluralStringResource(R.plurals.home_days, dashboard.sickLeave.daysInWindow, dashboard.sickLeave.daysInWindow),
            supporting = if (dashboard.sickLeave.tiersApplicable) {
                pluralStringResource(R.plurals.home_days_left, dashboard.sickLeave.daysRemaining, dashboard.sickLeave.daysRemaining)
            } else {
                stringResource(R.string.home_sick_not_applicable)
            },
            icon = Icons.Filled.EventBusy,
        )
    }
    item(span = { GridItemSpan(maxLineSpan.coerceAtMost(2)) }) {
        KpiCard(
            label = stringResource(R.string.home_balance),
            value = MoneyFormatter.format(dashboard.budget.balanceCents),
            supporting = stringResource(R.string.home_balance_support, MoneyFormatter.format(dashboard.budget.incomeCents), MoneyFormatter.format(dashboard.budget.expenseCents)),
            icon = Icons.Filled.AccountBalanceWallet,
        )
    }
    dashboard.nextPayment?.let { payment ->
        item(span = { GridItemSpan(maxLineSpan.coerceAtMost(2)) }) {
            KpiCard(
                label = stringResource(R.string.home_next_payment),
                value = MoneyFormatter.format(payment.netCents),
                supporting = payment.payableOn?.format(dateFormatter),
                icon = Icons.Filled.Paid,
            )
        }
    }
}
