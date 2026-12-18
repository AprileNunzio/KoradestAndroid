package com.nunziotech.koradest.notices

import com.nunziotech.koradest.core.notices.NoticeRepository
import com.nunziotech.koradest.core.push.PushNoticeSync
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushNoticeSyncImpl @Inject constructor(
    private val repository: NoticeRepository,
    private val notifier: NoticeNotifier,
) : PushNoticeSync {
    override fun refreshNow() {
        repository.refresh(bypassCache = true).forEach {
            if (notifier.notify(it)) repository.markAnnounced(it.id)
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PushNoticeModule {
    @Binds
    abstract fun noticeSync(impl: PushNoticeSyncImpl): PushNoticeSync
}
