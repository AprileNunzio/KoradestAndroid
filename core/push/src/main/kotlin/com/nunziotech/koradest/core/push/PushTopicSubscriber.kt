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
        val prefs = context.getSharedPreferences(PushPrefs.Name, Context.MODE_PRIVATE)
        if (prefs.getBoolean(PushPrefs.KeySubscribed, false)) return
        subscribe()
    }

    fun resubscribe() {
        if (FirebaseApp.getApps(context).isEmpty()) return
        context.getSharedPreferences(PushPrefs.Name, Context.MODE_PRIVATE).edit {
            putBoolean(PushPrefs.KeySubscribed, false)
            remove(PushPrefs.KeyError)
        }
        subscribe()
    }

    private fun subscribe() {
        val prefs = context.getSharedPreferences(PushPrefs.Name, Context.MODE_PRIVATE)
        runCatching {
            FirebaseMessaging.getInstance()
                .subscribeToTopic(PushConfig.Topic)
                .addOnSuccessListener {
                    prefs.edit {
                        putBoolean(PushPrefs.KeySubscribed, true)
                        remove(PushPrefs.KeyError)
                    }
                }
                .addOnFailureListener {
                    prefs.edit { putString(PushPrefs.KeyError, it.javaClass.simpleName) }
                }
        }.onFailure {
            prefs.edit { putString(PushPrefs.KeyError, it.javaClass.simpleName) }
        }
    }
}
