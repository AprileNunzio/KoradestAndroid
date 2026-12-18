package com.nunziotech.koradest.core.push

import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushDiagnosticsReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    @Suppress("DEPRECATION")
    fun copyToken(onResult: (Boolean) -> Unit) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            onResult(false)
            return
        }
        runCatching {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    val clip = ClipData.newPlainText(TokenLabel, token)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        clip.description.extras = PersistableBundle().apply {
                            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                        }
                    }
                    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
                    onResult(true)
                }
                .addOnFailureListener { onResult(false) }
        }.onFailure { onResult(false) }
    }

    fun read(): PushDiagnostics {
        val prefs = context.getSharedPreferences(PushPrefs.Name, Context.MODE_PRIVATE)
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager?.getNotificationChannel(PushConfig.UrgentChannelId)
        return PushDiagnostics(
            firebaseReady = FirebaseApp.getApps(context).isNotEmpty(),
            notificationsEnabled = manager?.areNotificationsEnabled() == true,
            urgentChannelActive = channel != null && channel.importance != NotificationManager.IMPORTANCE_NONE,
            topicSubscribed = prefs.getBoolean(PushPrefs.KeySubscribed, false),
            lastError = prefs.getString(PushPrefs.KeyError, null),
            lastMessageAtMillis = prefs.getLong(PushPrefs.KeyLastMessage, 0L).takeIf { it > 0L },
        )
    }

    private companion object {
        const val TokenLabel = "fcm"
    }
}
