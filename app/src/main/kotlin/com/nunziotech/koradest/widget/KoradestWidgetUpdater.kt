package com.nunziotech.koradest.widget

import android.content.Context
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.security.SecurePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class KoradestWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val securePreferences: SecurePreferences,
) {
    private data class WidgetSnapshot(
        val creditVisible: String,
        val creditHidden: String,
        val budgetVisible: String,
        val budgetHidden: String,
        val serviceText: String,
    )

    @Volatile
    private var lastSnapshot: WidgetSnapshot? = null

    @Volatile
    private var legacyCleared: Boolean = false

    suspend fun update(dashboard: Dashboard) {
        val snapshot = WidgetSnapshot(
            creditVisible = formatCredit(dashboard, hideAmounts = false),
            creditHidden = formatCredit(dashboard, hideAmounts = true),
            budgetVisible = formatBudget(dashboard, hideAmounts = false),
            budgetHidden = formatBudget(dashboard, hideAmounts = true),
            serviceText = formatService(dashboard),
        )
        if (snapshot == lastSnapshot) return
        if (!legacyCleared) {
            runCatching { context.deleteSharedPreferences(KoradestWidgetProvider.LegacyPrefsName) }
            legacyCleared = true
        }
        securePreferences.putStrings(
            mapOf(
                KoradestWidgetProvider.KeyCreditVisible to snapshot.creditVisible,
                KoradestWidgetProvider.KeyCreditHidden to snapshot.creditHidden,
                KoradestWidgetProvider.KeyBudgetVisible to snapshot.budgetVisible,
                KoradestWidgetProvider.KeyBudgetHidden to snapshot.budgetHidden,
                KoradestWidgetProvider.KeyService to snapshot.serviceText,
            ),
        )
        lastSnapshot = snapshot
        KoradestWidgetProvider.refreshAll(context)
    }

    fun clear() {
        lastSnapshot = null
        runCatching { context.deleteSharedPreferences(KoradestWidgetProvider.LegacyPrefsName) }
        KoradestWidgetProvider.clearAllNow(context)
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
