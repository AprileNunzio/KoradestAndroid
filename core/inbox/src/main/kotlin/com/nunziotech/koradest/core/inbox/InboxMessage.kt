package com.nunziotech.koradest.core.inbox

import kotlinx.serialization.Serializable

@Serializable
enum class InboxSource { PUSH, NOTICE }

@Serializable
data class InboxMessage(
    val id: String,
    val title: String,
    val body: String,
    val receivedAtMillis: Long,
    val source: InboxSource,
    val read: Boolean = false,
)
