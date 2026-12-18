package com.nunziotech.koradest.core.push

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import com.google.firebase.FirebaseApp
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushDiagnosticsReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun read(): PushDiagnostics {
        val prefs = context.getSharedPreferences(PushPrefs.Name, Context.MODE_PRIVATE)
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager?.getNotificationChannel(PushConfig.UrgentChannelId)
        return PushDiagnostics(
            firebaseReady = FirebaseApp.getApps(context).isNotEmpty(),
            permissionGranted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
            notificationsEnabled = manager?.areNotificationsEnabled() == true,
            urgentChannelActive = channel != null && channel.importance != NotificationManager.IMPORTANCE_NONE,
            topicSubscribed = prefs.getBoolean(PushPrefs.KeySubscribed, false),
            lastError = prefs.getString(PushPrefs.KeyError, null),
            lastMessageAtMillis = prefs.getLong(PushPrefs.KeyLastMessage, 0L).takeIf { it > 0L },
        )
    }
}
