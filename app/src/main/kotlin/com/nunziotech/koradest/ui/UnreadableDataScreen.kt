package com.nunziotech.koradest.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

@Composable
fun UnreadableDataScreen(
    onRetry: () -> Unit,
    onErase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.L),
        verticalArrangement = Arrangement.spacedBy(Spacing.M, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.unreadable_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.unreadable_message),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        ExpressiveButton(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.unreadable_retry)) }
        ExpressiveOutlinedButton(
            onClick = { confirming = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.unreadable_erase)) }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.unreadable_erase_title)) },
            text = { Text(stringResource(R.string.unreadable_erase_message)) },
            confirmButton = {
                ExpressiveTextButton(
                    onClick = onErase,
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.unreadable_erase_confirm)) }
            },
            dismissButton = {
                ExpressiveTextButton(
                    onClick = { confirming = false },
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.unreadable_cancel)) }
            },
        )
    }
}
