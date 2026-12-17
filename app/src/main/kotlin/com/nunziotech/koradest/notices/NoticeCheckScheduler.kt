package com.nunziotech.koradest.notices

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import com.nunziotech.koradest.core.notices.NoticeConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoticeCheckScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun ensureScheduled() {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (runCatching { scheduler.getPendingJob(JobId) }.getOrNull() != null) return
        val component = ComponentName(context, NoticeCheckJobService::class.java)
        val interval = TimeUnit.HOURS.toMillis(NoticeConfig.CheckIntervalHours)
        runCatching {
            scheduler.schedule(
                JobInfo.Builder(JobId, component)
                    .setPeriodic(interval, TimeUnit.MINUTES.toMillis(15))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .build(),
            )
        }.onFailure {
            runCatching {
                scheduler.schedule(
                    JobInfo.Builder(JobId, component)
                        .setPeriodic(interval, TimeUnit.MINUTES.toMillis(15))
                        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                        .build(),
                )
            }
        }
    }

    private companion object {
        const val JobId = 9050
    }
}
