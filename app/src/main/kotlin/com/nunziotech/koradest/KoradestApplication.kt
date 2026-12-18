package com.nunziotech.koradest

import android.app.Application
import com.nunziotech.koradest.games.GameReminderCoordinator
import com.nunziotech.koradest.notices.NoticeCheckScheduler
import com.nunziotech.koradest.core.push.PushChannels
import com.nunziotech.koradest.core.push.PushTopicSubscriber
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class KoradestApplication : Application() {

    @Inject
    lateinit var gameReminders: GameReminderCoordinator

    @Inject
    lateinit var noticeScheduler: NoticeCheckScheduler

    @Inject
    lateinit var pushTopics: PushTopicSubscriber

    override fun onCreate() {
        super.onCreate()
        gameReminders.start()
        noticeScheduler.ensureScheduled()
        PushChannels.ensure(this)
        pushTopics.ensureSubscribed()
    }
}
