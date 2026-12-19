package com.nunziotech.koradest.core.designsystem.help

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.WidthClass
import com.nunziotech.koradest.core.designsystem.theme.rememberWidthClass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoHelp(help: HelpText, modifier: Modifier = Modifier) {
    var open by rememberSaveable(help.title) { mutableStateOf(false) }
    val wide = rememberWidthClass() != WidthClass.COMPACT
    ExpressiveIconButton(onClick = { open = true }, modifier = modifier) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = stringResource(R.string.ds_help_open, help.title),
            modifier = Modifier.size(20.dp),
        )
    }
    if (open && wide) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(help.title, modifier = Modifier.semantics { heading() }) },
            text = { HelpContent(help, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { ExpressiveTextButton(onClick = { open = false }) { Text(stringResource(R.string.ds_help_close)) } },
        )
    } else if (open) {
        ModalBottomSheet(onDismissRequest = { open = false }) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.M)
                    .padding(bottom = Spacing.L),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(help.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                HelpContent(help)
                ExpressiveTextButton(onClick = { open = false }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ds_help_close))
                }
            }
        }
    }
}

@Composable
private fun HelpContent(help: HelpText, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(help.body, style = MaterialTheme.typography.bodyLarge)
        help.why?.let { HelpSection(stringResource(R.string.ds_help_why), it) }
        help.example?.let { HelpSection(stringResource(R.string.ds_help_example), it) }
    }
}

@Composable
private fun HelpSection(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
