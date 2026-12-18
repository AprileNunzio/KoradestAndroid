package com.nunziotech.koradest.core.inbox

data class InboxLog(val messages: List<InboxMessage> = emptyList()) {

    val unreadCount: Int
        get() = messages.count { !it.read }

    fun add(message: InboxMessage): InboxLog {
        if (messages.any { it.id == message.id }) return this
        val sorted = (messages + message).sortedByDescending { it.receivedAtMillis }
        return InboxLog(sorted.take(MaxMessages))
    }

    fun markRead(id: String): InboxLog =
        InboxLog(messages.map { if (it.id == id) it.copy(read = true) else it })

    fun markAllRead(): InboxLog = InboxLog(messages.map { it.copy(read = true) })

    fun remove(id: String): InboxLog = InboxLog(messages.filterNot { it.id == id })

    fun clear(): InboxLog = InboxLog()

    companion object {
        const val MaxMessages = 100
    }
}
