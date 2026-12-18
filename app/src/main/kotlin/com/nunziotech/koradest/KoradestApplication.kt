package com.nunziotech.koradest

import android.app.Application
import com.nunziotech.koradest.games.GameReminderCoordinator
import com.nunziotech.koradest.notices.LegacyNoticeCleanup
import com.nunziotech.koradest.core.push.PushChannels
import com.nunziotech.koradest.core.push.PushTopicSubscriber
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class KoradestApplication : Application() {

    @Inject
    lateinit var gameReminders: GameReminderCoordinator

    @Inject
    lateinit var legacyNoticeCleanup: LegacyNoticeCleanup

    @Inject
    lateinit var pushTopics: PushTopicSubscriber

    override fun onCreate() {
        super.onCreate()
        gameReminders.start()
        legacyNoticeCleanup.run()
        PushChannels.ensure(this)
        pushTopics.ensureSubscribed()
    }
}
