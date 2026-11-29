package com.nunziotech.koradest.feature.home.hub

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.School
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.component.AdaptiveGrid
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.R

data class HubEntry(
    val shortcut: HomeShortcut,
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    val icon: ImageVector,
    val colors: List<Color>,
)

enum class HubKind(@StringRes val title: Int, val entries: List<HubEntry>) {
    FAMILY(
        R.string.home_app_family_budget,
        listOf(
            HubEntry(HomeShortcut.BUDGET, R.string.home_open_budget, R.string.hub_budget_subtitle, Icons.Filled.AccountBalanceWallet, Gradients.Emerald),
            HubEntry(HomeShortcut.FAMILY, R.string.hub_family_title, R.string.hub_family_subtitle, Icons.Filled.FamilyRestroom, Gradients.Berry),
        ),
    ),
    SERVICES(
        R.string.home_app_services,
        listOf(
            HubEntry(HomeShortcut.SCHOOL, R.string.home_open_school, R.string.home_open_school_subtitle, Icons.Filled.School, Gradients.Violet),
            HubEntry(HomeShortcut.SERVICES, R.string.hub_services_title, R.string.hub_services_subtitle, Icons.Filled.Calculate, Gradients.Forest),
        ),
    ),
}

@Composable
fun HubRoute(
    kind: HubKind,
    onOpen: (HomeShortcut) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(title = stringResource(kind.title), modifier = modifier, onBack = onBack) { padding ->
        AdaptiveGrid(modifier = Modifier.padding(padding)) {
            kind.entries.forEachIndexed { index, entry ->
                item(key = entry.shortcut.name) {
                    HubCard(entry, index, onClick = { onOpen(entry.shortcut) })
                }
            }
        }
    }
}

@Composable
private fun HubCard(entry: HubEntry, index: Int, onClick: () -> Unit) {
    GradientCard(colors = entry.colors, modifier = Modifier.appear(index), watermark = entry.icon, onClick = onClick) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            GlassBadge(entry.icon)
            Text(
                text = stringResource(entry.title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
            )
            Text(stringResource(entry.subtitle), style = MaterialTheme.typography.bodyLarge, color = OnGradient)
        }
    }
}
