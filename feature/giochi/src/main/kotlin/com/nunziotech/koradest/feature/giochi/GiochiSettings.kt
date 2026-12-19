package com.nunziotech.koradest.feature.giochi

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.games.GameSettings

@Composable
fun GiochiSettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(
        title = stringResource(R.string.giochi_settings_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Box(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimensions.ContentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                GiochiSettingsContent()
            }
        }
    }
}

@Composable
fun GiochiSettingsContent(
    modifier: Modifier = Modifier,
    viewModel: GiochiViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onRemindersChanged(granted)
    }
    GiochiSettingsPanel(
        settings = state.settings,
        onRemindersChanged = { enabled ->
            val needsPermission = enabled &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.onRemindersChanged(enabled)
            }
        },
        onReminderTimeChanged = viewModel::onReminderTimeChanged,
        onReducedEffectsChanged = viewModel::onReducedEffectsChanged,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GiochiSettingsPanel(
    settings: GameSettings,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderTimeChanged: (Int, Int) -> Unit,
    onReducedEffectsChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        SettingSwitch(
            title = stringResource(R.string.giochi_setting_reminders),
            description = stringResource(R.string.giochi_setting_reminders_hint),
            checked = settings.remindersEnabled,
            onCheckedChange = onRemindersChanged,
        )
        if (settings.remindersEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(
                    text = stringResource(R.string.giochi_setting_time),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.giochi_setting_time_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ExpressiveFilledTonalButton(
                    onClick = { pickingTime = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Text(
                        text = stringResource(
                            R.string.giochi_setting_time_value,
                            settings.reminderHour,
                            settings.reminderMinute,
                        ),
                    )
                }
            }
        }
        SettingSwitch(
            title = stringResource(R.string.giochi_setting_reduced),
            description = stringResource(R.string.giochi_setting_reduced_hint),
            checked = settings.reducedEffects,
            onCheckedChange = onReducedEffectsChanged,
        )
    }
    if (pickingTime) {
        val pickerState = rememberTimePickerState(
            initialHour = settings.reminderHour,
            initialMinute = settings.reminderMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text(stringResource(R.string.giochi_setting_time)) },
            text = {
                Box(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) { TimePicker(state = pickerState) }
            },
            confirmButton = {
                ExpressiveTextButton(
                    onClick = {
                        onReminderTimeChanged(pickerState.hour, pickerState.minute)
                        pickingTime = false
                    },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.giochi_action_save)) }
            },
            dismissButton = {
                ExpressiveTextButton(
                    onClick = { pickingTime = false },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.giochi_action_cancel)) }
            },
        )
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ExpressiveSwitch(checked = checked, onCheckedChange = null)
    }
}
