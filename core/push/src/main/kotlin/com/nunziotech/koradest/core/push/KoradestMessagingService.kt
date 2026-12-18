package com.nunziotech.koradest.core.push

import androidx.core.content.edit
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.nunziotech.koradest.core.inbox.InboxMessage
import com.nunziotech.koradest.core.inbox.InboxRepository
import com.nunziotech.koradest.core.inbox.InboxSource
import dagger.hilt.android.AndroidEntryPoint
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class KoradestMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var noticeSync: PushNoticeSync

    @Inject
    lateinit var topicSubscriber: PushTopicSubscriber

    @Inject
    lateinit var inbox: InboxRepository

    @Deprecated("Il token non viene usato: l'iscrizione al topic resta valida")
    override fun onNewToken(token: String) {
        topicSubscriber.ensureSubscribed()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        getSharedPreferences(PushPrefs.Name, MODE_PRIVATE).edit { putLong(PushPrefs.KeyLastMessage, System.currentTimeMillis()) }
        val command = PushCommand.from(message.data)
        if (command is PushCommand.Alert && command.mandatory) runCatching { noticeSync.register(command) }
        val visible = when {
            command is PushCommand.Alert -> Triple(command.id, command.title, command.body)
            message.notification != null -> Triple(
                message.messageId,
                message.notification?.title.orEmpty(),
                message.notification?.body.orEmpty(),
            )
            else -> null
        } ?: return
        val (rawId, title, body) = visible
        val id = rawId ?: UUID.randomUUID().toString()
        inbox.add(InboxMessage("push:$id", title, body, System.currentTimeMillis(), InboxSource.PUSH))
        PushPresenter.show(this, id, title, body, inbox.unreadCount(), noticeSync.inboxIntent())
    }
}
