package com.nunziotech.koradest.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nunziotech.koradest.core.domain.ApplicationScope
import com.nunziotech.koradest.core.domain.IoDispatcher
import com.nunziotech.koradest.core.domain.usecase.ObserveRemindersUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.notifications.DailyPaymentCheckScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BootReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var observeReminders: ObserveRemindersUseCase

    @Inject
    lateinit var observeSettings: ObserveSettingsUseCase

    @Inject
    lateinit var scheduler: ReminderScheduler

    @Inject
    lateinit var dailyCheckScheduler: DailyPaymentCheckScheduler

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        applicationScope.launch(ioDispatcher) {
            try {
                val enabled = observeSettings().first().reminders
                val reminders = observeReminders().first()
                scheduler.replace(reminders)
                if (enabled) dailyCheckScheduler.scheduleNext() else dailyCheckScheduler.cancel()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                scheduler.cancelAll()
            } finally {
                pending.finish()
            }
        }
    }
}
