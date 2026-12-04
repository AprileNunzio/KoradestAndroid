package com.nunziotech.koradest.feature.servizi.career.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R

private data class GlossaryTerm(
    @StringRes val termRes: Int,
    @StringRes val meaningRes: Int,
)

private val GlossaryTerms = listOf(
    GlossaryTerm(R.string.glossary_rpd_term, R.string.glossary_rpd_desc),
    GlossaryTerm(R.string.glossary_cia_term, R.string.glossary_cia_desc),
    GlossaryTerm(R.string.glossary_comporto_term, R.string.glossary_comporto_desc),
    GlossaryTerm(R.string.glossary_art70_term, R.string.glossary_art70_desc),
    GlossaryTerm(R.string.glossary_ciad_term, R.string.glossary_ciad_desc),
    GlossaryTerm(R.string.glossary_24m_term, R.string.glossary_24m_desc),
    GlossaryTerm(R.string.glossary_june_aug_term, R.string.glossary_june_aug_desc),
    GlossaryTerm(R.string.glossary_notal_term, R.string.glossary_notal_desc),
    GlossaryTerm(R.string.glossary_gps_term, R.string.glossary_gps_desc),
)

@Composable
internal fun SchoolGlossaryDialog(onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val resolved = GlossaryTerms.map { stringResource(it.termRes) to stringResource(it.meaningRes) }
    val filtered = if (query.isBlank()) {
        resolved
    } else {
        val needle = query.trim().lowercase()
        resolved.filter { (term, desc) ->
            term.lowercase().contains(needle) || desc.lowercase().contains(needle)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.career_glossary_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.career_glossary_search)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(R.string.career_glossary_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        filtered.forEachIndexed { idx, (term, desc) ->
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(text = desc, style = MaterialTheme.typography.bodySmall)
                            }
                            if (idx < filtered.lastIndex) HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.career_glossary_close))
            }
        },
    )
}
