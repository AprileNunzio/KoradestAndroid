package com.nunziotech.koradest.core.push

import androidx.core.content.edit
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class KoradestMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var noticeSync: PushNoticeSync

    @Inject
    lateinit var topicSubscriber: PushTopicSubscriber

    @Deprecated("Il token non viene usato: l'iscrizione al topic resta valida")
    override fun onNewToken(token: String) {
        topicSubscriber.ensureSubscribed()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        getSharedPreferences(PushPrefs.Name, MODE_PRIVATE).edit { putLong(PushPrefs.KeyLastMessage, System.currentTimeMillis()) }
        message.notification?.let { ForegroundPushPresenter.show(this, it, message.messageId) }
        when (PushCommand.from(message.data)) {
            PushCommand.RefreshNotices -> runCatching { noticeSync.refreshNow() }
            null -> Unit
        }
    }
}
