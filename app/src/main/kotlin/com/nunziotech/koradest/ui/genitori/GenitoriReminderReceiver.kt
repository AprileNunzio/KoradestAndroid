package com.nunziotech.koradest.ui.genitori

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

class GenitoriReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ExtraTitle) ?: return
        val detail = intent.getStringExtra(ExtraDetail).orEmpty()
        val notificationId = intent.getIntExtra(ExtraId, 9100)

        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!allowed) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            manager.createNotificationChannel(
                NotificationChannel(
                    ChannelId,
                    "Mamme e Papà · Scadenze",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Promemoria automatici per gravidanza, congedi scuola e bonus INPS."
                },
            )
            val open = PendingIntent.getActivity(
                context,
                notificationId,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = Notification.Builder(context, ChannelId)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(title)
                .setContentText(detail)
                .setStyle(Notification.BigTextStyle().bigText(detail))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            manager.notify(notificationId, notification)
        }
    }

    companion object {
        const val Action = "com.nunziotech.koradest.GENITORI_REMINDER"
        const val ExtraTitle = "title"
        const val ExtraDetail = "detail"
        const val ExtraId = "id"
        private const val ChannelId = "genitori_milestones"
    }
}
