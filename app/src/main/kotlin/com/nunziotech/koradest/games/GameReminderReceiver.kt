package com.nunziotech.koradest.games

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.nunziotech.koradest.MainActivity
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.games.GameSettingsRepository
import com.nunziotech.koradest.feature.home.HomeShortcut
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class GameReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: GameSettingsRepository

    @Inject
    lateinit var scheduler: GameReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Action) return
        val settings = settingsRepository.settings.value
        if (!settings.remindersEnabled) {
            scheduler.cancel()
            return
        }
        scheduler.schedule(settings)
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        runCatching { notify(context) }
    }

    private fun notify(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                ChannelId,
                context.getString(R.string.games_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.games_channel_description) },
        )
        val open = PendingIntent.getActivity(
            context,
            NotificationId,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.ExtraShortcut, HomeShortcut.GAMES.name),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(context, ChannelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(context.getString(R.string.games_reminder_title))
            .setContentText(context.getString(R.string.games_reminder_text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(NotificationId, notification)
    }

    companion object {
        const val Action = "com.nunziotech.koradest.GAME_REMINDER"
        private const val ChannelId = "games_reminders"
        private const val NotificationId = 9141
    }
}
