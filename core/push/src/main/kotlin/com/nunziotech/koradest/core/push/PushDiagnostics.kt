package com.nunziotech.koradest.core.push

data class PushDiagnostics(
    val firebaseReady: Boolean,
    val permissionGranted: Boolean,
    val notificationsEnabled: Boolean,
    val urgentChannelActive: Boolean,
    val topicSubscribed: Boolean,
    val lastError: String?,
    val lastMessageAtMillis: Long?,
)
