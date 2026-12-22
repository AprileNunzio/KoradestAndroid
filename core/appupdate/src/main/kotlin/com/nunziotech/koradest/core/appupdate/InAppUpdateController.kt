package com.nunziotech.koradest.core.appupdate

import android.app.Activity
import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.AppUpdateResult
import com.google.android.play.core.ktx.isFlexibleUpdateAllowed
import com.google.android.play.core.ktx.isImmediateUpdateAllowed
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

    fun start(scope: CoroutineScope, activity: Activity) {
        val manager = manager ?: return
        if (job?.isActive == true) return
        job = scope.launch {
            try {
                manager.requestUpdateFlow().collect { result ->
                    when (result) {
                        is AppUpdateResult.Available -> offerOnce(result, activity)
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

    /**
     * Resumes a forced immediate update if Play reports an update already in progress
     * (e.g. after returning from background) so the app updates before continuing.
     */
    fun resumeIfNeeded(activity: Activity) {
        val manager = manager ?: return
        runCatching {
            manager.appUpdateInfo.addOnSuccessListener { info ->
                val availability = info.updateAvailability()
                val shouldResumeImmediate =
                    availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS ||
                        (availability == UpdateAvailability.UPDATE_AVAILABLE &&
                            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE))
                if (shouldResumeImmediate) {
                    runCatching {
                        manager.startUpdateFlowForResult(
                            info,
                            activity,
                            AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE),
                            RequestCode,
                        )
                    }
                }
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

    private companion object {
        const val RequestCode = 7301
    }

    private fun offerOnce(
        result: AppUpdateResult.Available,
        activity: Activity,
    ) {
        if (offered) return
        val info = result.updateInfo
        when {
            info.isImmediateUpdateAllowed -> {
                offered = true
                runCatching { result.startImmediateUpdate(activity, RequestCode) }
            }
            info.isFlexibleUpdateAllowed -> {
                offered = true
                runCatching { result.startFlexibleUpdate(activity, RequestCode) }
            }
        }
    }
}
