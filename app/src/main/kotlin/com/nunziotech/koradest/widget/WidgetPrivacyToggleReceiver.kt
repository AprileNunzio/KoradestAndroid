package com.nunziotech.koradest.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nunziotech.koradest.core.domain.ApplicationScope
import com.nunziotech.koradest.core.domain.IoDispatcher
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class WidgetPrivacyToggleReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        applicationScope.launch(ioDispatcher) {
            try {
                settings.update { it.copy(hideAmounts = !it.hideAmounts) }
                KoradestWidgetProvider.refreshAll(appContext)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }
}
