package com.nunziotech.koradest.notices

import android.content.Context
import android.content.Intent
import com.nunziotech.koradest.MainActivity
import com.nunziotech.koradest.core.notices.NoticeRepository
import com.nunziotech.koradest.feature.home.HomeShortcut
import dagger.hilt.android.qualifiers.ApplicationContext
import com.nunziotech.koradest.core.push.PushNoticeSync
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushNoticeSyncImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: NoticeRepository,
    private val notifier: NoticeNotifier,
) : PushNoticeSync {
    override fun inboxIntent(): Intent =
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.ExtraShortcut, HomeShortcut.INBOX.name)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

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
