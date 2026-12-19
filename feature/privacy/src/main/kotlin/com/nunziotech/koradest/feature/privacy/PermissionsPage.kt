package com.nunziotech.koradest.feature.privacy

import android.Manifest
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nunziotech.koradest.core.designsystem.component.ConfirmDialog
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

private data class PermissionInfo(val icon: ImageVector, @StringRes val title: Int, @StringRes val reason: Int)

private val Granted = listOf(
    PermissionInfo(Icons.Filled.Public, R.string.permission_internet, R.string.permission_internet_reason),
    PermissionInfo(Icons.Filled.Fingerprint, R.string.permission_biometric, R.string.permission_biometric_reason),
)

private val Never = listOf(
    PermissionInfo(Icons.Filled.CameraAlt, R.string.permission_camera, R.string.permission_camera_reason),
    PermissionInfo(Icons.Filled.Mic, R.string.permission_microphone, R.string.permission_microphone_reason),
    PermissionInfo(Icons.Filled.LocationOn, R.string.permission_location, R.string.permission_location_reason),
    PermissionInfo(Icons.Filled.Contacts, R.string.permission_contacts, R.string.permission_contacts_reason),
    PermissionInfo(Icons.Filled.CalendarMonth, R.string.permission_calendar, R.string.permission_calendar_reason),
    PermissionInfo(Icons.Filled.Sms, R.string.permission_phone, R.string.permission_phone_reason),
    PermissionInfo(Icons.Filled.Folder, R.string.permission_files, R.string.permission_files_reason),
    PermissionInfo(Icons.Filled.Lan, R.string.permission_network, R.string.permission_network_reason),
    PermissionInfo(Icons.Filled.Alarm, R.string.permission_alarm, R.string.permission_alarm_reason),
)

private fun notificationsAllowed(context: Context): Boolean {
    val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return granted && context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
}

private fun Context.openSafely(intent: Intent) {
    runCatching { startActivity(intent) }
}

@Composable
internal fun PermissionsPage(
    reminders: Boolean,
    paymentReminderMinuteOfDay: Int,
    onPaymentReminderTime: (Int) -> Unit,
    onReminders: (Boolean) -> Unit,
) {
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(notificationsAllowed(context)) }
    var explaining by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = notificationsAllowed(context) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = notificationsAllowed(context)
        if (allowed) onReminders(true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Explanation(stringResource(R.string.permissions_intro))
        GroupTitle(stringResource(R.string.permissions_optional), Modifier.semantics { heading() })
        ConsentSwitch(
            title = stringResource(R.string.reminders_title),
            description = stringResource(R.string.reminders_description),
            checked = reminders && allowed,
            onCheckedChange = { enabled ->
                when {
                    !enabled -> onReminders(false)
                    allowed -> onReminders(true)
                    else -> explaining = true
                }
            },
        )
        if (reminders && allowed) {
            Text(
                text = stringResource(R.string.payment_reminder_time_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.payment_reminder_time_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExpressiveFilledTonalButton(
                onClick = { pickingTime = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Text(
                    stringResource(
                        R.string.payment_reminder_time_value,
                        paymentReminderMinuteOfDay / MinutesPerHour,
                        paymentReminderMinuteOfDay % MinutesPerHour,
                    ),
                )
            }
        }
        Pill(
            stringResource(if (allowed) R.string.permission_state_on else R.string.permission_state_off),
            if (allowed) Accent.PRIMARY else Accent.NEUTRAL,
        )
        ExpressiveOutlinedButton(
            onClick = {
                context.openSafely(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.permissions_notification_settings)) }
        GroupTitle(stringResource(R.string.permissions_automatic), Modifier.semantics { heading() })
        Granted.forEach { PermissionRow(it, Accent.SECONDARY) }
        GroupTitle(stringResource(R.string.permissions_never), Modifier.semantics { heading() })
        Never.forEach { PermissionRow(it, Accent.NEUTRAL) }
        ExpressiveButton(
            onClick = {
                context.openSafely(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()),
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget).padding(top = Spacing.S),
        ) { Text(stringResource(R.string.permissions_system)) }
    }
    if (pickingTime) {
        PaymentTimeDialog(
            minuteOfDay = paymentReminderMinuteOfDay,
            onConfirm = {
                onPaymentReminderTime(it)
                pickingTime = false
            },
            onDismiss = { pickingTime = false },
        )
    }
    if (explaining) {
        ConfirmDialog(
            title = stringResource(R.string.reminders_dialog_title),
            message = stringResource(R.string.reminders_dialog_message),
            confirmLabel = stringResource(R.string.reminders_dialog_confirm),
            onConfirm = {
                explaining = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    request.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.openSafely(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }
            },
            onDismiss = { explaining = false },
        )
    }
}

@Composable
private fun PermissionRow(info: PermissionInfo, accent: Accent) {
    ListRow(
        icon = if (accent == Accent.NEUTRAL) Icons.Filled.Block else info.icon,
        accent = accent,
        title = stringResource(info.title),
        subtitle = stringResource(info.reason),
    )
}

private const val MinutesPerHour = 60

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentTimeDialog(
    minuteOfDay: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = minuteOfDay / MinutesPerHour,
        initialMinute = minuteOfDay % MinutesPerHour,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.payment_reminder_time_title)) },
        text = {
            Box(modifier = Modifier.verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = { onConfirm(state.hour * MinutesPerHour + state.minute) },
                modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
            ) { Text(stringResource(R.string.payment_reminder_time_save)) }
        },
        dismissButton = {
            ExpressiveTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
            ) { Text(stringResource(R.string.payment_reminder_time_cancel)) }
        },
    )
}
