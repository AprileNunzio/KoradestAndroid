package com.nunziotech.koradest

import android.os.Bundle
import android.os.Process
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.boot.BootScreen
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.theme.KoradestTheme
import com.nunziotech.koradest.feature.privacy.OnboardingRoute
import com.nunziotech.koradest.lock.DeviceAuthenticator
import com.nunziotech.koradest.lock.LockScreen
import com.nunziotech.koradest.reminders.ReminderScheduler
import com.nunziotech.koradest.widget.KoradestWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @Inject
    lateinit var authenticator: DeviceAuthenticator

    @Inject
    lateinit var reminders: ReminderScheduler

    @Inject
    lateinit var widgetUpdater: KoradestWidgetUpdater

    override fun onCreate(savedInstanceState: Bundle?) {
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val theme by viewModel.themePreferences.collectAsStateWithLifecycle()
            val gate by viewModel.gate.collectAsStateWithLifecycle()
            val biometricAvailable by viewModel.biometricAvailable.collectAsStateWithLifecycle()
            val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
            KoradestTheme(preferences = theme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var booted by rememberSaveable { mutableStateOf(false) }
                    Crossfade(targetState = booted, label = "boot") { started ->
                        if (!started) {
                            BootScreen(ready = gate != GateState.Loading, onFinished = { booted = true })
                        } else {
                            when (gate) {
                                GateState.Loading -> LoadingState()
                                GateState.Onboarding -> OnboardingRoute(onFinished = viewModel::onOnboardingFinished)
                                GateState.Locked -> LockScreen(onAuthenticate = ::authenticate)
                                GateState.Login -> com.nunziotech.koradest.feature.noipa.login.StartupLoginRoute(
                                    onProceed = viewModel::onLoginProceed,
                                )
                                GateState.Open -> KoradestApp(
                                    biometricAvailable = biometricAvailable,
                                    syncProgress = syncProgress,
                                    onErased = ::terminate,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onForegrounded()
    }

    override fun onStop() {
        viewModel.onBackgrounded()
        super.onStop()
    }

    private fun authenticate() {
        authenticator.authenticate(this, onSuccess = viewModel::onUnlocked, onFailure = {})
    }

    private fun terminate() {
        reminders.cancelAll()
        widgetUpdater.clear()
        finishAndRemoveTask()
        Process.killProcess(Process.myPid())
    }
}
