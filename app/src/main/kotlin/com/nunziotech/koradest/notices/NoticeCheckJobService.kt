package com.nunziotech.koradest.notices

import android.app.job.JobParameters
import android.app.job.JobService
import com.nunziotech.koradest.core.domain.ApplicationScope
import com.nunziotech.koradest.core.domain.IoDispatcher
import com.nunziotech.koradest.core.notices.NoticeRepository
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NoticeCheckJobService : JobService() {

    @Inject
    lateinit var repository: NoticeRepository

    @Inject
    lateinit var notifier: NoticeNotifier

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    private val runningJob = AtomicReference<Job?>(null)

    override fun onStartJob(params: JobParameters): Boolean {
        val job = applicationScope.launch(ioDispatcher) {
            var retry = false
            try {
                repository.refresh().forEach { if (notifier.notify(it)) repository.markAnnounced(it.id) }
            } catch (e: CancellationException) {
                retry = true
                throw e
            } catch (_: Exception) {
                retry = true
            } finally {
                runningJob.set(null)
                jobFinished(params, retry)
            }
        }
        runningJob.getAndSet(job)?.cancel()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        runningJob.getAndSet(null)?.cancel()
        return true
    }
}
