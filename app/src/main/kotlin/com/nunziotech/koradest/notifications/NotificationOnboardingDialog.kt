package com.nunziotech.koradest.notifications

import android.Manifest
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.security.SecurePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class NotificationOnboardingViewModel @Inject constructor(
    private val preferences: SecurePreferences,
    private val dailyScheduler: DailyPaymentCheckScheduler,
    private val updateSettings: UpdateSettingsUseCase,
) : ViewModel() {

    private val mutableVisible = MutableStateFlow(false)
    val visible: StateFlow<Boolean> = mutableVisible.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val shown = preferences.getString(KeyOnboardingShown) == ValueTrue
                val skips = preferences.getString(KeySkips)?.toIntOrNull() ?: 0
                if (!shown && skips < MaxSkips) {
                    mutableVisible.value = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableVisible.value = false
            }
        }
    }

    fun onCompleted(enabled: Boolean) {
        mutableVisible.value = false
        viewModelScope.launch {
            try {
                if (enabled) {
                    preferences.putString(KeyOnboardingShown, ValueTrue)
                    updateSettings { it.copy(reminders = true) }
                    dailyScheduler.scheduleNext()
                } else {
                    val skips = (preferences.getString(KeySkips)?.toIntOrNull() ?: 0) + 1
                    preferences.putString(KeySkips, skips.toString())
                    if (skips >= MaxSkips) preferences.putString(KeyOnboardingShown, ValueTrue)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private companion object {
        const val KeyOnboardingShown = "notif_onboarding_shown"
        const val ValueTrue = "1"
        const val KeySkips = "notif_onboarding_skips"
        const val MaxSkips = 3
    }
}

@Composable
fun NotificationOnboardingHost(
    viewModel: NotificationOnboardingViewModel = hiltViewModel(),
) {
    val visible by viewModel.visible.collectAsStateWithLifecycle()
    if (!visible) return
    val context = LocalContext.current
    val alreadyGranted = PaymentStatusMonitor.hasNotificationPermission(context)
    if (alreadyGranted) {
        LaunchedEffect(Unit) {
            viewModel.onCompleted(enabled = true)
        }
        return
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onCompleted(enabled = granted)
    }

    AlertDialog(
        onDismissRequest = { viewModel.onCompleted(enabled = alreadyGranted) },
        icon = {
            Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = stringResource(R.string.notif_onboarding_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Text(
                    text = stringResource(R.string.notif_onboarding_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                BenefitRow(stringResource(R.string.notif_onboarding_point_payments))
                BenefitRow(stringResource(R.string.notif_onboarding_point_deadlines))
                BenefitRow(stringResource(R.string.notif_onboarding_point_privacy))
            }
        },
        confirmButton = {
            ExpressiveButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !alreadyGranted) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.onCompleted(enabled = true)
                    }
                },
            ) {
                Text(stringResource(R.string.notif_onboarding_enable))
            }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = { viewModel.onCompleted(enabled = alreadyGranted) }) {
                Text(stringResource(R.string.notif_onboarding_later))
            }
        },
    )
}

@Composable
private fun BenefitRow(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        Text(text = "•", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}
