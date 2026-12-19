package com.nunziotech.koradest.core.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.nunziotech.koradest.core.designsystem.theme.WidthClass
import com.nunziotech.koradest.core.designsystem.theme.rememberWidthClass
import com.nunziotech.koradest.core.designsystem.R
import kotlinx.collections.immutable.ImmutableList

data class NavDestination(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

@Composable
fun KoradestNavigationSuite(
    destinations: ImmutableList<NavDestination>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val description = stringResource(R.string.ds_navigation_label)
    val layoutType = when (rememberWidthClass()) {
        WidthClass.COMPACT -> NavigationSuiteType.ShortNavigationBarCompact
        WidthClass.MEDIUM -> NavigationSuiteType.WideNavigationRailCollapsed
        WidthClass.EXPANDED -> NavigationSuiteType.WideNavigationRailExpanded
    }
    NavigationSuiteScaffold(
        modifier = modifier.semantics { contentDescription = description },
        layoutType = layoutType,
        navigationSuiteItems = {
            destinations.forEach { destination ->
                val selected = destination.key == selectedKey
                item(
                    selected = selected,
                    onClick = { onSelect(destination.key) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.icon,
                            contentDescription = null,
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        },
        content = content,
    )
}
