package com.nunziotech.koradest.core.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object PushChannels {
    fun ensure(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            PushConfig.UrgentChannelId,
            context.getString(R.string.push_channel_urgent),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.push_channel_urgent_description)
            enableVibration(true)
            setShowBadge(true)
        }
        runCatching { manager.createNotificationChannel(channel) }
    }
}
