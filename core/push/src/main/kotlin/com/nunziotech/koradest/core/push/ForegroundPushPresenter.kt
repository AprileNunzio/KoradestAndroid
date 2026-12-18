package com.nunziotech.koradest.core.push

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.google.firebase.messaging.RemoteMessage

internal object ForegroundPushPresenter {
    private const val IconMetaKey = "com.google.firebase.messaging.default_notification_icon"

    fun show(context: Context, notification: RemoteMessage.Notification, messageId: String?) {
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        PushChannels.ensure(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val id = (messageId ?: System.nanoTime().toString()).hashCode() and Int.MAX_VALUE
        val builder = Notification.Builder(context, PushConfig.UrgentChannelId)
            .setSmallIcon(iconResource(context))
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setStyle(Notification.BigTextStyle().bigText(notification.body))
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
        if (launch != null) {
            builder.setContentIntent(
                PendingIntent.getActivity(
                    context,
                    id,
                    launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }
        runCatching { manager.notify(id, builder.build()) }
    }

    private fun iconResource(context: Context): Int {
        val info: ApplicationInfo? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(
                    context.packageName,
                    PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
            }
        }.getOrNull()
        return info?.metaData?.getInt(IconMetaKey, 0)?.takeIf { it != 0 } ?: context.applicationInfo.icon
    }
}
