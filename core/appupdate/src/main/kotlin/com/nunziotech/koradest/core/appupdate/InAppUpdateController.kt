package com.nunziotech.koradest.core.appupdate

import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.ktx.AppUpdateResult
import com.google.android.play.core.ktx.isFlexibleUpdateAllowed
import com.google.android.play.core.ktx.requestUpdateFlow
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Singleton
class InAppUpdateController @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val manager = runCatching { AppUpdateManagerFactory.create(context) }.getOrNull()
    private val mutableState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    private var pendingInstall: AppUpdateResult.Downloaded? = null
    private var job: Job? = null
    private var offered = false

    val state: StateFlow<AppUpdateState> = mutableState.asStateFlow()

    fun start(scope: CoroutineScope, launcher: ActivityResultLauncher<IntentSenderRequest>) {
        val manager = manager ?: return
        if (job?.isActive == true) return
        job = scope.launch {
            try {
                manager.requestUpdateFlow().collect { result ->
                    when (result) {
                        is AppUpdateResult.Available -> offerOnce(result, launcher)
                        is AppUpdateResult.Downloaded -> {
                            pendingInstall = result
                            mutableState.value = AppUpdateState.ReadyToInstall
                        }
                        is AppUpdateResult.InProgress -> Unit
                        AppUpdateResult.NotAvailable -> mutableState.value = AppUpdateState.Idle
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.value = AppUpdateState.Idle
            }
        }
    }

    suspend fun completeUpdate() {
        val downloaded = pendingInstall ?: return
        try {
            downloaded.completeUpdate()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            mutableState.value = AppUpdateState.Idle
        }
    }

    fun dismiss() {
        mutableState.value = AppUpdateState.Idle
    }

    private fun offerOnce(
        result: AppUpdateResult.Available,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ) {
        if (offered || !result.updateInfo.isFlexibleUpdateAllowed) return
        offered = true
        runCatching { result.startFlexibleUpdate(launcher) }
    }
}
