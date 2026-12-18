package com.nunziotech.koradest.core.push

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

internal object PushPresenter {
    private const val IconMetaKey = "com.google.firebase.messaging.default_notification_icon"

    fun show(context: Context, key: String, title: String, body: String, unread: Int, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!manager.areNotificationsEnabled()) return
        PushChannels.ensure(context)
        val id = key.hashCode() and Int.MAX_VALUE
        val open = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(context, PushConfig.UrgentChannelId)
            .setSmallIcon(iconResource(context))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setNumber(unread)
            .setBadgeIconType(Notification.BADGE_ICON_SMALL)
            .setContentIntent(open)
            .setAutoCancel(true)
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
