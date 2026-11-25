package com.nunziotech.koradest

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nunziotech.koradest.core.designsystem.component.KoradestNavigationSuite
import com.nunziotech.koradest.core.designsystem.component.NavDestination
import com.nunziotech.koradest.feature.assenze.AbsencesRoute as AbsencesScreenRoute
import com.nunziotech.koradest.feature.bilancio.BudgetRoute as BudgetScreenRoute
import com.nunziotech.koradest.feature.home.HomeRoute as HomeScreenRoute
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.noipa.NoipaRoute as NoipaScreenRoute
import com.nunziotech.koradest.feature.scuola.SchoolRoute as SchoolScreenRoute
import com.nunziotech.koradest.navigation.AbsencesRoute
import com.nunziotech.koradest.navigation.BudgetRoute
import com.nunziotech.koradest.navigation.HomeRoute
import com.nunziotech.koradest.navigation.NoipaRoute
import com.nunziotech.koradest.navigation.SchoolRoute
import com.nunziotech.koradest.navigation.TopLevelDestination
import kotlinx.collections.immutable.toImmutableList

@Composable
fun KoradestApp(modifier: Modifier = Modifier, navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = backStackEntry?.destination
    val selected = TopLevelDestination.entries.firstOrNull { top ->
        current?.hasRoute(top.route::class) == true
    } ?: TopLevelDestination.HOME
    val labels = TopLevelDestination.entries.map { stringResource(it.label) }
    val destinations = remember(labels) {
        TopLevelDestination.entries.mapIndexed { index, top ->
            NavDestination(key = top.name, label = labels[index], icon = top.icon, selectedIcon = top.selectedIcon)
        }.toImmutableList()
    }
    KoradestNavigationSuite(
        destinations = destinations,
        selectedKey = selected.name,
        onSelect = { key -> navController.navigateTopLevel(TopLevelDestination.valueOf(key)) },
        modifier = modifier,
    ) {
        NavHost(navController = navController, startDestination = HomeRoute) {
            composable<HomeRoute> {
                HomeScreenRoute(onOpen = { shortcut -> navController.navigateTopLevel(shortcut.toDestination()) })
            }
            composable<AbsencesRoute> { AbsencesScreenRoute() }
            composable<BudgetRoute> { BudgetScreenRoute() }
            composable<NoipaRoute> { NoipaScreenRoute() }
            composable<SchoolRoute> { SchoolScreenRoute() }
        }
    }
}

private fun HomeShortcut.toDestination(): TopLevelDestination = when (this) {
    HomeShortcut.SCHOOL -> TopLevelDestination.SCHOOL
    HomeShortcut.ABSENCES -> TopLevelDestination.ABSENCES
    HomeShortcut.BUDGET -> TopLevelDestination.BUDGET
    HomeShortcut.NOIPA -> TopLevelDestination.NOIPA
}

private fun NavHostController.navigateTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
