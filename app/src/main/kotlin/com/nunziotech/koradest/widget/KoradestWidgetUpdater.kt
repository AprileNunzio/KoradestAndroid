package com.nunziotech.koradest.widget

import android.content.Context
import androidx.core.content.edit
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class KoradestWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun update(dashboard: Dashboard, hideAmounts: Boolean) {
        val creditText = formatCredit(dashboard, hideAmounts)
        val budgetText = formatBudget(dashboard, hideAmounts)
        val serviceText = formatService(dashboard)
        context.getSharedPreferences(KoradestWidgetProvider.PrefsName, Context.MODE_PRIVATE).edit {
            putString(KoradestWidgetProvider.KeyCredit, creditText)
            putString(KoradestWidgetProvider.KeyBudget, budgetText)
            putString(KoradestWidgetProvider.KeyService, serviceText)
        }
        KoradestWidgetProvider.refreshAll(context)
    }

    fun clear() {
        context.getSharedPreferences(KoradestWidgetProvider.PrefsName, Context.MODE_PRIVATE).edit {
            clear()
        }
        KoradestWidgetProvider.refreshAll(context)
    }

    private fun formatCredit(dashboard: Dashboard, hideAmounts: Boolean): String {
        val next = dashboard.credits.next
        val last = dashboard.credits.last
        val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        return when {
            next != null -> {
                val amount = if (hideAmounts) HiddenAmount else MoneyFormatter.format(next.amountCents)
                val datePart = next.date?.format(formatter)?.let { " ($it)" }.orEmpty()
                context.getString(R.string.widget_next_credit, "$amount$datePart")
            }
            last != null -> {
                val amount = if (hideAmounts) HiddenAmount else MoneyFormatter.format(last.amountCents)
                context.getString(R.string.widget_last_credit, amount)
            }
            else -> context.getString(R.string.widget_credit_placeholder)
        }
    }

    private fun formatBudget(dashboard: Dashboard, hideAmounts: Boolean): String {
        if (!dashboard.budgetStarted) return context.getString(R.string.widget_budget_placeholder)
        val available = dashboard.month.availableCents
        val amount = if (hideAmounts) HiddenAmount else MoneyFormatter.format(abs(available))
        return if (available < 0L) {
            context.getString(R.string.widget_budget_short, amount)
        } else {
            context.getString(R.string.widget_budget_available, amount)
        }
    }

    private fun formatService(dashboard: Dashboard): String {
        val service = dashboard.service ?: return context.getString(R.string.widget_tap_open)
        val name = service.schoolName.ifBlank { service.schoolCode }
        return context.getString(R.string.widget_service_days, name, service.daysThisYear)
    }
}
