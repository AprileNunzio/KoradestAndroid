package com.nunziotech.koradest

import android.app.Application
import com.nunziotech.koradest.games.GameReminderCoordinator
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class KoradestApplication : Application() {

    @Inject
    lateinit var gameReminders: GameReminderCoordinator

    override fun onCreate() {
        super.onCreate()
        gameReminders.start()
    }
}
