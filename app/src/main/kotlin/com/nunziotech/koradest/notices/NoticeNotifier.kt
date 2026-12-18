package com.nunziotech.koradest.notices

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.nunziotech.koradest.MainActivity
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.inbox.InboxMessage
import com.nunziotech.koradest.core.inbox.InboxRepository
import com.nunziotech.koradest.core.inbox.InboxSource
import com.nunziotech.koradest.core.notices.RemoteNotice
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoticeNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val inbox: InboxRepository,
) {
    fun notify(notice: RemoteNotice): Boolean {
        inbox.add(InboxMessage("notice:${notice.id}", notice.title, notice.body, System.currentTimeMillis(), InboxSource.NOTICE))
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return runCatching {
            val channelId = if (notice.mandatory) ChannelMandatory else ChannelOptional
            manager.createNotificationChannel(
                NotificationChannel(
                    ChannelMandatory,
                    context.getString(R.string.notice_channel_mandatory),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    ChannelOptional,
                    context.getString(R.string.notice_channel_optional),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
            val id = notice.id.hashCode() and Int.MAX_VALUE
            val open = PendingIntent.getActivity(
                context,
                id,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val builder = Notification.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(notice.title)
                .setContentText(notice.body)
                .setStyle(Notification.BigTextStyle().bigText(notice.body))
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open)
                .setAutoCancel(!notice.mandatory)
            builder.setNumber(inbox.unreadCount())
            manager.notify(id, builder.build())
            true
        }.getOrDefault(false)
    }

    private companion object {
        const val ChannelMandatory = "notices_mandatory"
        const val ChannelOptional = "notices_optional"
    }
}
