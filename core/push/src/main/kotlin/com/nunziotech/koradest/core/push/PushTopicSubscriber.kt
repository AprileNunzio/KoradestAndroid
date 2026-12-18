package com.nunziotech.koradest.core.push

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushTopicSubscriber @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun ensureSubscribed() {
        if (FirebaseApp.getApps(context).isEmpty()) return
        val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KeySubscribed, false)) return
        runCatching {
            FirebaseMessaging.getInstance()
                .subscribeToTopic(PushConfig.Topic)
                .addOnSuccessListener { prefs.edit { putBoolean(KeySubscribed, true) } }
        }
    }

    private companion object {
        const val PrefsName = "koradest_push"
        const val KeySubscribed = "topic_avvisi_v1"
    }
}
