package com.nunziotech.koradest.core.push

import android.content.Intent

interface PushNoticeSync {
    fun register(alert: PushCommand.Alert)

    fun inboxIntent(): Intent
}
