package com.nunziotech.koradest.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.nunziotech.koradest.MainActivity
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.domain.calc.ReminderKind

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val kind = ReminderKind.entries.firstOrNull { it.name == intent.getStringExtra(ExtraKind) } ?: return
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!allowed) return
        val isPaymentChannel = kind == ReminderKind.CREDIT ||
            kind == ReminderKind.PAYMENT_DUE ||
            kind == ReminderKind.MONTHLY_CHECK
        val channelId = if (isPaymentChannel) ChannelPayments else ChannelDeadlines
        val channelName = context.getString(
            if (isPaymentChannel) R.string.reminder_channel else R.string.reminder_channel_deadlines,
        )
        val channelDesc = context.getString(
            if (isPaymentChannel) R.string.reminder_channel_description else R.string.reminder_channel_deadlines_description,
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        runCatching {
            manager.createNotificationChannel(
                NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = channelDesc },
            )
            val open = PendingIntent.getActivity(
                context,
                kind.ordinal,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE,
            )
            val (titleRes, textRes) = when (kind) {
                ReminderKind.CREDIT -> R.string.reminder_credit_title to R.string.reminder_credit_text
                ReminderKind.PAYMENT_DUE -> R.string.reminder_due_title to R.string.reminder_due_text
                ReminderKind.CONTRACT_END -> R.string.reminder_contract_title to R.string.reminder_contract_text
                ReminderKind.NASPI_DEADLINE -> R.string.reminder_naspi_title to R.string.reminder_naspi_text
                ReminderKind.DOCUMENT_EXPIRY -> R.string.reminder_document_title to R.string.reminder_document_text
                ReminderKind.MONTHLY_CHECK -> R.string.reminder_monthly_check_title to R.string.reminder_monthly_check_text
            }
            val notification = Notification.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(context.getString(titleRes))
                .setContentText(context.getString(textRes))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            manager.notify(kind.ordinal + 1, notification)
        }
    }

    companion object {
        const val Action = "com.nunziotech.koradest.REMINDER"
        const val ExtraKind = "kind"
        private const val ChannelPayments = "reminders"
        private const val ChannelDeadlines = "reminders_deadlines"
    }
}
