package com.nunziotech.koradest.core.designsystem.rich

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

data class Guide(
    @StringRes val title: Int,
    @StringRes val summary: Int,
    @StringRes val what: Int,
    @StringRes val how: Int,
    @StringRes val todo: Int,
    @StringRes val words: Int,
)

@Composable
fun GuideCard(
    guide: Guide,
    modifier: Modifier = Modifier,
    onMarkRead: (() -> Unit)? = null,
) {
    var open by rememberSaveable(guide.title) { mutableStateOf(false) }
    var wasOpened by rememberSaveable(guide.title) { mutableStateOf(false) }
    Card(
        onClick = {
            if (open) {
                open = false
                if (wasOpened && onMarkRead != null) onMarkRead()
            } else {
                open = true
                wasOpened = true
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .semantics(mergeDescendants = true) { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(guide.title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(stringResource(guide.summary), style = MaterialTheme.typography.bodySmall)
                }
                Icon(
                    imageVector = if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = stringResource(if (open) R.string.ds_explain_hide else R.string.ds_explain_show),
                )
            }
            AnimatedVisibility(visible = open) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    GuidePart(R.string.ds_guide_what, guide.what)
                    GuidePart(R.string.ds_guide_how, guide.how)
                    GuidePart(R.string.ds_guide_todo, guide.todo)
                    GuidePart(R.string.ds_guide_words, guide.words)
                    if (onMarkRead != null) {
                        ExpressiveFilledTonalButton(
                            onClick = onMarkRead,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimensions.MinTouchTarget),
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.padding(end = Spacing.Xs).size(18.dp),
                            )
                            Text(stringResource(R.string.ds_guide_mark_read))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidePart(@StringRes title: Int, @StringRes body: Int) {
    Column {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(body), style = MaterialTheme.typography.bodyMedium)
    }
}
