package com.nunziotech.koradest

import android.app.NotificationManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.nunziotech.koradest.boot.BootScreen
import com.nunziotech.koradest.core.appupdate.InAppUpdateController
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.theme.KoradestTheme
import com.nunziotech.koradest.core.security.SecureEraser
import com.nunziotech.koradest.core.domain.repository.HouseholdSyncRepository
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.privacy.OnboardingRoute
import com.nunziotech.koradest.lock.DeviceAuthenticator
import com.nunziotech.koradest.lock.LockScreen
import com.nunziotech.koradest.notifications.DailyPaymentCheckScheduler
import com.nunziotech.koradest.ui.UnreadableDataScreen
import com.nunziotech.koradest.reminders.ReminderScheduler
import com.nunziotech.koradest.update.AppUpdateSnackbarHost
import com.nunziotech.koradest.widget.KoradestWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.system.exitProcess

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @Inject
    lateinit var authenticator: DeviceAuthenticator

    @Inject
    lateinit var reminders: ReminderScheduler

    @Inject
    lateinit var dailyCheckScheduler: DailyPaymentCheckScheduler

    @Inject
    lateinit var householdSync: HouseholdSyncRepository

    @Inject
    lateinit var widgetUpdater: KoradestWidgetUpdater

    @Inject
    lateinit var eraser: SecureEraser

    @Inject
    lateinit var appUpdates: InAppUpdateController

    private val updateLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        consumeShortcut(intent)
        appUpdates.start(lifecycleScope, updateLauncher)
        setContent {
            val theme by viewModel.themePreferences.collectAsStateWithLifecycle()
            val gate by viewModel.gate.collectAsStateWithLifecycle()
            val biometricAvailable by viewModel.biometricAvailable.collectAsStateWithLifecycle()
            val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
            val pendingShortcut by viewModel.pendingShortcut.collectAsStateWithLifecycle()
            val authFailure by viewModel.authFailure.collectAsStateWithLifecycle()
            val assistantMascotEnabled by viewModel.assistantMascotEnabled.collectAsStateWithLifecycle()
            KoradestTheme(preferences = theme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var booted by rememberSaveable { mutableStateOf(false) }
                    var opened by remember { mutableStateOf(false) }
                    if (gate == GateState.Open && !opened) opened = true
                    Crossfade(targetState = booted, label = "boot") { started ->
                        if (!started) {
                            BootScreen(ready = gate != GateState.Loading, onFinished = { booted = true })
                        } else {
                            val locked = gate == GateState.Locked
                            if (gate == GateState.Open || (opened && locked)) {
                                KoradestApp(
                                    biometricAvailable = biometricAvailable,
                                    syncProgress = syncProgress,
                                    onErased = ::terminate,
                                    modifier = if (locked) Modifier.clearAndSetSemantics { } else Modifier,
                                    assistantMascotEnabled = assistantMascotEnabled,
                                    initialShortcut = pendingShortcut,
                                    onShortcutConsumed = viewModel::onShortcutConsumed,
                                )
                            }
                            when {
                                gate == GateState.Loading -> LoadingState()
                                gate == GateState.Onboarding -> OnboardingRoute(onFinished = viewModel::onOnboardingFinished)
                                gate == GateState.Unreadable -> UnreadableDataScreen(
                                    onRetry = ::recreate,
                                    onErase = ::eraseUnreadable,
                                )
                                gate == GateState.Login -> com.nunziotech.koradest.feature.noipa.login.StartupLoginRoute(
                                    onProceed = viewModel::onLoginProceed,
                                )
                                locked && opened -> Dialog(
                                    onDismissRequest = {},
                                    properties = DialogProperties(
                                        dismissOnBackPress = false,
                                        dismissOnClickOutside = false,
                                        usePlatformDefaultWidth = false,
                                        decorFitsSystemWindows = false,
                                    ),
                                ) {
                                    Surface(modifier = Modifier.fillMaxSize()) {
                                        LockScreen(onAuthenticate = ::authenticate, authFailure = authFailure)
                                    }
                                }
                                locked -> LockScreen(onAuthenticate = ::authenticate, authFailure = authFailure)
                            }
                        }
                    }
                    if (booted && gate == GateState.Open) AppUpdateSnackbarHost()
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        consumeShortcut(intent)
    }

    private fun consumeShortcut(intent: android.content.Intent?) {
        val raw = intent?.getStringExtra(ExtraShortcut) ?: return
        HomeShortcut.entries.firstOrNull { it.name == raw }?.let(viewModel::onShortcutReceived)
        intent.removeExtra(ExtraShortcut)
    }

    override fun onStart() {
        super.onStart()
        viewModel.onForegrounded()
    }

    override fun onStop() {
        if (!isChangingConfigurations) viewModel.onBackgrounded()
        super.onStop()
    }

    private fun authenticate() {
        viewModel.onAuthenticationStarted()
        authenticator.authenticate(
            activity = this,
            onSuccess = viewModel::onUnlocked,
            onFailure = viewModel::onAuthenticationFailed,
        )
    }

    private fun eraseUnreadable() {
        runCatching { eraser.eraseAll() }
        terminate()
    }

    private fun terminate() {
        reminders.cancelAll()
        dailyCheckScheduler.cancel()
        runCatching { householdSync.stopBackgroundDiscovery() }
        runCatching { getSystemService(NotificationManager::class.java)?.cancelAll() }
        widgetUpdater.clear()
        finishAndRemoveTask()
        window.decorView.post { exitProcess(0) }
    }

    companion object {
        const val ExtraShortcut = "koradest_shortcut"
    }
}
