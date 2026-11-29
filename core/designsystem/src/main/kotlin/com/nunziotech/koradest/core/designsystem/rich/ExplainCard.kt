package com.nunziotech.koradest.core.designsystem.rich

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.theme.Spacing

const val HiddenAmount = "\u2022\u2022\u2022\u2022\u2022"

@Composable
fun ExplainCard(
    icon: ImageVector,
    accent: Accent,
    title: String,
    message: String,
    more: String,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    SurfaceCard(modifier = modifier, onClick = { open = !open }) {
        Column(modifier = Modifier.padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(icon, accent)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(
                    imageVector = if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = stringResource(if (open) R.string.ds_explain_hide else R.string.ds_explain_show),
                )
            }
            AnimatedVisibility(visible = open) { Explanation(more) }
        }
    }
}
