package com.nunziotech.koradest.feature.home.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.home.HomeApp
import com.nunziotech.koradest.feature.home.HomeShortcut

@Composable
internal fun AppTileRow(
    apps: List<Pair<HomeApp, String>>,
    columns: Int,
    firstIndex: Int,
    onOpen: (HomeShortcut) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        apps.forEachIndexed { index, (app, label) ->
            GradientCard(
                colors = app.colors,
                modifier = Modifier.weight(1f).fillMaxHeight().appear(firstIndex + index),
                watermark = app.icon,
                onClick = { onOpen(app.shortcut) },
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    GlassBadge(app.icon)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnGradient,
                    )
                    Text(
                        text = stringResource(app.subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnGradient,
                    )
                }
            }
        }
        repeat(columns - apps.size) { Spacer(Modifier.weight(1f)) }
    }
}
