package com.nunziotech.koradest.notifications

import android.app.job.JobParameters
import android.app.job.JobService
import com.nunziotech.koradest.core.domain.ApplicationScope
import com.nunziotech.koradest.core.domain.IoDispatcher
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DailyPaymentCheckJobService : JobService() {

    @Inject
    lateinit var monitor: PaymentStatusMonitor

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    private val runningJob = AtomicReference<Job?>(null)

    override fun onStartJob(params: JobParameters): Boolean {
        val job = applicationScope.launch(ioDispatcher) {
            var reschedule = false
            try {
                monitor.evaluateAndNotify(allowRemoteVerify = true)
            } catch (e: CancellationException) {
                reschedule = true
                throw e
            } catch (_: Exception) {
                reschedule = true
            } finally {
                runningJob.set(null)
                jobFinished(params, reschedule)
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
