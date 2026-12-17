package com.nunziotech.koradest

import android.app.Application
import com.nunziotech.koradest.games.GameReminderCoordinator
import com.nunziotech.koradest.notices.NoticeCheckScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class KoradestApplication : Application() {

    @Inject
    lateinit var gameReminders: GameReminderCoordinator

    @Inject
    lateinit var noticeScheduler: NoticeCheckScheduler

    override fun onCreate() {
        super.onCreate()
        gameReminders.start()
        noticeScheduler.ensureScheduled()
    }
}
