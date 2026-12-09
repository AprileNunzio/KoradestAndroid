package com.nunziotech.koradest.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.nunziotech.koradest.MainActivity
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.security.SecurePreferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class KoradestWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var securePreferences: SecurePreferences

    @Inject
    lateinit var settings: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ActionTogglePrivacy) {
            super.onReceive(context, intent)
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    settings.update { it.copy(hideAmounts = !it.hideAmounts) }
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(ComponentName(context, KoradestWidgetProvider::class.java))
                    renderWidgets(context, manager, ids)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Never crash broadcast receiver on storage/widget failure
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                renderWidgets(context, appWidgetManager, appWidgetIds)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Never crash widget update broadcast
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun renderWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val hidden = runCatching { settings.observe().first().hideAmounts }.getOrDefault(false)
        val creditKey = if (hidden) KeyCreditHidden else KeyCreditVisible
        val budgetKey = if (hidden) KeyBudgetHidden else KeyBudgetVisible
        val credit = runCatching { securePreferences.getString(creditKey) }.getOrNull()
            ?: context.getString(R.string.widget_credit_placeholder)
        val budget = runCatching { securePreferences.getString(budgetKey) }.getOrNull()
            ?: context.getString(R.string.widget_budget_placeholder)
        val service = runCatching { securePreferences.getString(KeyService) }.getOrNull()
            ?: context.getString(R.string.widget_tap_open)
        val privacyLabel = context.getString(
            if (hidden) R.string.widget_privacy_show else R.string.widget_privacy_hide,
        )

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val toggleIntent = Intent(context, KoradestWidgetProvider::class.java).apply {
            action = ActionTogglePrivacy
        }
        val togglePending = PendingIntent.getBroadcast(
            context,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_koradest).apply {
                setTextViewText(R.id.widget_credit, credit)
                setTextViewText(R.id.widget_budget, budget)
                setTextViewText(R.id.widget_service, service)
                setTextViewText(R.id.widget_privacy_toggle, privacyLabel)
                setOnClickPendingIntent(R.id.widget_root, openPending)
                setOnClickPendingIntent(R.id.widget_privacy_toggle, togglePending)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        const val LegacyPrefsName = "koradest_widget_display"
        const val ActionTogglePrivacy = "com.nunziotech.koradest.WIDGET_TOGGLE_PRIVACY"
        const val KeyCreditVisible = "widget.credit.visible"
        const val KeyCreditHidden = "widget.credit.hidden"
        const val KeyBudgetVisible = "widget.budget.visible"
        const val KeyBudgetHidden = "widget.budget.hidden"
        const val KeyService = "widget.service"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, KoradestWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, KoradestWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        fun clearAllNow(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, KoradestWidgetProvider::class.java))
                if (ids.isEmpty()) return
                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openPending = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                for (appWidgetId in ids) {
                    val views = RemoteViews(context.packageName, R.layout.widget_koradest).apply {
                        setTextViewText(R.id.widget_credit, context.getString(R.string.widget_credit_placeholder))
                        setTextViewText(R.id.widget_budget, context.getString(R.string.widget_budget_placeholder))
                        setTextViewText(R.id.widget_service, context.getString(R.string.widget_tap_open))
                        setTextViewText(R.id.widget_privacy_toggle, context.getString(R.string.widget_privacy_hide))
                        setOnClickPendingIntent(R.id.widget_root, openPending)
                    }
                    manager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }
}
