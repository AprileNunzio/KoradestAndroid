package com.nunziotech.koradest.core.push

import android.content.Intent

interface PushNoticeSync {
    fun refreshNow()

    fun inboxIntent(): Intent
}
