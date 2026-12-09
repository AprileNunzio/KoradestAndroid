package com.nunziotech.koradest.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DailyPaymentCheckReceiver : BroadcastReceiver() {

    @Inject
    lateinit var monitor: PaymentStatusMonitor

    @Inject
    lateinit var scheduler: DailyPaymentCheckScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ActionDailyCheck) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                monitor.evaluateAndNotify(allowRemoteVerify = true)
            } finally {
                scheduler.scheduleNext()
                pending.finish()
            }
        }
    }

    companion object {
        const val ActionDailyCheck = "com.nunziotech.koradest.DAILY_PAYMENT_CHECK"
    }
}
