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

class KoradestWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        val credit = prefs.getString(KeyCredit, null) ?: context.getString(R.string.widget_credit_placeholder)
        val budget = prefs.getString(KeyBudget, null) ?: context.getString(R.string.widget_budget_placeholder)
        val service = prefs.getString(KeyService, null) ?: context.getString(R.string.widget_tap_open)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_koradest).apply {
                setTextViewText(R.id.widget_credit, credit)
                setTextViewText(R.id.widget_budget, budget)
                setTextViewText(R.id.widget_service, service)
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        const val PrefsName = "koradest_widget_display"
        const val KeyCredit = "credit"
        const val KeyBudget = "budget"
        const val KeyService = "service"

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
    }
}
