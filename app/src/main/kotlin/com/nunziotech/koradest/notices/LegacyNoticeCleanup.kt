package com.nunziotech.koradest.notices

import android.app.job.JobScheduler
import android.content.Context
import androidx.core.content.edit
import com.nunziotech.koradest.core.domain.ApplicationScope
import com.nunziotech.koradest.core.domain.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Singleton
class LegacyNoticeCleanup @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) {
    fun run() {
        scope.launch(dispatcher) {
            runCatching { context.getSystemService(JobScheduler::class.java)?.cancel(LegacyJobId) }
            runCatching {
                context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit {
                    remove(KeyFeed)
                    remove(KeyAnnounced)
                }
            }
        }
    }

    private companion object {
        const val LegacyJobId = 9050
        const val PrefsName = "koradest_remote_notices"
        const val KeyFeed = "feed"
        const val KeyAnnounced = "announced"
    }
}
