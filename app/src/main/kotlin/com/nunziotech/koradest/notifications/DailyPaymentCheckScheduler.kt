package com.nunziotech.koradest.notifications

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyPaymentCheckScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scheduler: JobScheduler?
        get() = context.getSystemService(JobScheduler::class.java)

    fun scheduleNext() {
        val jobScheduler = scheduler ?: return
        val pending = runCatching { jobScheduler.getPendingJob(JobId) }.getOrNull()
        if (pending != null) return
        val component = ComponentName(context, DailyPaymentCheckJobService::class.java)
        try {
            val info = JobInfo.Builder(JobId, component)
                .setPeriodic(IntervalMillis, FlexMillis)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setRequiresBatteryNotLow(true)
                .setPersisted(true)
                .setBackoffCriteria(InitialBackoffMillis, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .build()
            jobScheduler.schedule(info)
        } catch (_: SecurityException) {
            runCatching {
                val fallback = JobInfo.Builder(JobId, component)
                    .setPeriodic(IntervalMillis, FlexMillis)
                    .setRequiresBatteryNotLow(true)
                    .build()
                jobScheduler.schedule(fallback)
            }
        } catch (_: IllegalArgumentException) {
            runCatching {
                val fallback = JobInfo.Builder(JobId, component)
                    .setPeriodic(IntervalMillis, FlexMillis)
                    .build()
                jobScheduler.schedule(fallback)
            }
        }
    }

    fun cancel() {
        runCatching { scheduler?.cancel(JobId) }
    }

    private companion object {
        const val JobId = 9030
        val IntervalMillis = TimeUnit.HOURS.toMillis(24)
        val FlexMillis = TimeUnit.HOURS.toMillis(2)
        val InitialBackoffMillis = TimeUnit.SECONDS.toMillis(30)
    }
}
