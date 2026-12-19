package com.nunziotech.koradest.feature.servizi.career

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.module.scoring.ServiceKind

@Composable
internal fun PolisImportDialog(preview: PolisPreview, onEvent: (CareerEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(CareerEvent.PolisDismissed) },
        title = { Text(stringResource(R.string.career_polis_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Text(
                    text = stringResource(
                        R.string.career_polis_preview_summary,
                        pluralStringResource(R.plurals.career_polis_services, preview.services.size, preview.services.size),
                        pluralStringResource(R.plurals.career_polis_titles, preview.titles.size, preview.titles.size),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                preview.services.take(12).forEach { service ->
                    val roleLabel = service.role?.let { stringResource(it.labelRes()) }
                        ?: stringResource(
                            if (service.kind == ServiceKind.STATE_ADMINISTRATION) {
                                R.string.career_nature_administration
                            } else {
                                R.string.career_nature_school
                            },
                        )
                    val place = service.schoolName.ifBlank { service.schoolCode }
                    Text(
                        text = buildString {
                            append("• ")
                            append(roleLabel)
                            append(" (")
                            append(shortDate(service.start))
                            append(" – ")
                            append(shortDate(service.end))
                            append(")")
                            if (place.isNotBlank()) {
                                append(" · ")
                                append(place)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                preview.titles.forEach { title ->
                    Text(
                        text = "• ${stringResource(title.kind.labelRes())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            ExpressiveTextButton(onClick = { onEvent(CareerEvent.PolisConfirmed) }) {
                Text(stringResource(R.string.career_import_confirm))
            }
        },
        dismissButton = {
            ExpressiveTextButton(onClick = { onEvent(CareerEvent.PolisDismissed) }) {
                Text(stringResource(R.string.career_cancel))
            }
        },
    )
}
