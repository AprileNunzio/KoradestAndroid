package com.nunziotech.koradest.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.theme.Dimensions

@Composable
fun ExitGuard(
    enabled: Boolean,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    onAsked: () -> Unit = {},
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val latestAsked by rememberUpdatedState(onAsked)
    BackHandler(enabled = enabled) {
        latestAsked()
        asking = true
    }
    if (asking && enabled) {
        AlertDialog(
            modifier = modifier,
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.ds_exit_title)) },
            text = { Text(stringResource(R.string.ds_exit_message)) },
            confirmButton = {
                ExpressiveTextButton(
                    onClick = {
                        asking = false
                        onExit()
                    },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.ds_exit_confirm)) }
            },
            dismissButton = {
                ExpressiveTextButton(
                    onClick = { asking = false },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.ds_exit_cancel)) }
            },
        )
    }
}
