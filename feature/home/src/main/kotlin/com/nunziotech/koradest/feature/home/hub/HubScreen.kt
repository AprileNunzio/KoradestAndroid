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
import androidx.compose.foundation.layout.padding
import com.nunziotech.koradest.core.designsystem.component.AdaptiveGrid
import com.nunziotech.koradest.core.designsystem.component.AppCard
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.R

data class HubEntry(
    val shortcut: HomeShortcut,
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    val icon: ImageVector,
)

enum class HubKind(@StringRes val title: Int, val entries: List<HubEntry>) {
    FAMILY(
        R.string.home_app_family_budget,
        listOf(
            HubEntry(HomeShortcut.BUDGET, R.string.home_open_budget, R.string.hub_budget_subtitle, Icons.Filled.AccountBalanceWallet),
            HubEntry(HomeShortcut.FAMILY, R.string.hub_family_title, R.string.hub_family_subtitle, Icons.Filled.FamilyRestroom),
        ),
    ),
    SERVICES(
        R.string.home_app_services,
        listOf(
            HubEntry(HomeShortcut.SCHOOL, R.string.home_open_school, R.string.home_open_school_subtitle, Icons.Filled.School),
            HubEntry(HomeShortcut.SERVICES, R.string.hub_services_title, R.string.hub_services_subtitle, Icons.Filled.Calculate),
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
            kind.entries.forEach { entry ->
                item(key = entry.shortcut.name) {
                    AppCard(
                        title = stringResource(entry.title),
                        subtitle = stringResource(entry.subtitle),
                        icon = entry.icon,
                        onClick = { onOpen(entry.shortcut) },
                    )
                }
            }
        }
    }
}
