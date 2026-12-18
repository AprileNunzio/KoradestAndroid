package com.nunziotech.koradest.notices

import android.content.Context
import android.content.Intent
import com.nunziotech.koradest.MainActivity
import com.nunziotech.koradest.core.notices.NoticeFactory
import com.nunziotech.koradest.core.notices.NoticeRepository
import com.nunziotech.koradest.core.push.PushCommand
import com.nunziotech.koradest.feature.home.HomeShortcut
import dagger.hilt.android.qualifiers.ApplicationContext
import com.nunziotech.koradest.core.push.PushNoticeSync
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushNoticeSyncImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: NoticeRepository,
    private val clock: Clock,
) : PushNoticeSync {
    override fun inboxIntent(): Intent =
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.ExtraShortcut, HomeShortcut.INBOX.name)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    override fun register(alert: PushCommand.Alert) {
        val id = alert.id ?: return
        NoticeFactory.create(
            id = id,
            title = alert.title,
            body = alert.body,
            mandatory = alert.mandatory,
            expiresAtEpochMs = alert.expiresAt?.toEpochMilli(),
            url = alert.url,
            receivedAt = clock.instant(),
        )?.let(repository::receive)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PushNoticeModule {
    @Binds
    abstract fun noticeSync(impl: PushNoticeSyncImpl): PushNoticeSync
}
