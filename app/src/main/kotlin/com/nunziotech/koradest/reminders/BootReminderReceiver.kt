package com.nunziotech.koradest.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nunziotech.koradest.core.domain.usecase.ObserveRemindersUseCase
import com.nunziotech.koradest.notifications.DailyPaymentCheckScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BootReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var observeReminders: ObserveRemindersUseCase

    @Inject
    lateinit var scheduler: ReminderScheduler

    @Inject
    lateinit var dailyCheckScheduler: DailyPaymentCheckScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val reminders = observeReminders().first()
                scheduler.replace(reminders)
                dailyCheckScheduler.scheduleNext()
            } catch (_: Exception) {
                scheduler.cancelAll()
            } finally {
                pending.finish()
            }
        }
    }
}
