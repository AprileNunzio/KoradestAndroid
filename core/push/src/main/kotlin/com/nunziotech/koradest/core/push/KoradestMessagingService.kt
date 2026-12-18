package com.nunziotech.koradest.core.push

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

    override fun onNewToken(token: String) {
        topicSubscriber.ensureSubscribed()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        when (PushCommand.from(message.data)) {
            PushCommand.RefreshNotices -> runCatching { noticeSync.refreshNow() }
            null -> Unit
        }
    }
}
