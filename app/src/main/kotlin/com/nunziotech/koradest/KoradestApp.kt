package com.nunziotech.koradest

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nunziotech.koradest.core.designsystem.component.KoradestNavigationSuite
import com.nunziotech.koradest.core.designsystem.component.NavDestination
import com.nunziotech.koradest.feature.anagrafica.AnagraficaRoute as ProfileScreenRoute
import com.nunziotech.koradest.feature.assenze.AbsencesRoute as AbsencesScreenRoute
import com.nunziotech.koradest.feature.bilancio.BudgetRoute as BudgetScreenRoute
import com.nunziotech.koradest.feature.famiglia.FamigliaRoute as FamilyScreenRoute
import com.nunziotech.koradest.feature.home.HomeRoute as HomeScreenRoute
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.hub.HubKind
import com.nunziotech.koradest.feature.home.hub.HubRoute as HubScreenRoute
import com.nunziotech.koradest.feature.home.search.GlobalSearchRoute as SearchScreenRoute
import com.nunziotech.koradest.feature.noipa.NoipaRoute as NoipaScreenRoute
import com.nunziotech.koradest.feature.privacy.PrivacyRoute as PrivacyScreenRoute
import com.nunziotech.koradest.feature.servizi.career.CareerRoute as CareerScreenRoute
import com.nunziotech.koradest.feature.home.autofill.AutoFillRoute as AutoFillScreenRoute
import com.nunziotech.koradest.navigation.AutoFillRoute
import com.nunziotech.koradest.feature.home.journey.JourneyRoute as JourneyScreenRoute
import com.nunziotech.koradest.navigation.BudgetRoute
import com.nunziotech.koradest.navigation.JourneyRoute
import com.nunziotech.koradest.navigation.CareerRoute
import com.nunziotech.koradest.navigation.FamilyHubRoute
import com.nunziotech.koradest.navigation.FamilyRoute
import com.nunziotech.koradest.navigation.HomeRoute
import com.nunziotech.koradest.navigation.NoipaRoute
import com.nunziotech.koradest.navigation.PrivacyRoute
import com.nunziotech.koradest.navigation.ProfileRoute
import com.nunziotech.koradest.navigation.SearchRoute
import com.nunziotech.koradest.navigation.TopLevelDestination
import com.nunziotech.koradest.reminders.ReminderViewModel
import com.nunziotech.koradest.widget.WidgetSyncViewModel
import kotlinx.collections.immutable.toImmutableList

@Composable
fun KoradestApp(
    biometricAvailable: Boolean,
    syncProgress: com.nunziotech.koradest.core.model.NoipaSyncProgress,
    onErased: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    hiltViewModel<ReminderViewModel>()
    hiltViewModel<WidgetSyncViewModel>()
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
        androidx.compose.foundation.layout.Column {
            com.nunziotech.koradest.ui.NoipaLiveSyncBar(progress = syncProgress)
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                modifier = Modifier.weight(1f),
            ) {
                composable<HomeRoute> {
                    HomeScreenRoute(onOpen = { shortcut -> navController.open(shortcut) })
                }
                composable<FamilyHubRoute> {
                    HubScreenRoute(kind = HubKind.FAMILY, onOpen = { navController.open(it) }, onBack = { navController.popBackStack() })
                }
                composable<SearchRoute> {
                    SearchScreenRoute(onOpen = { navController.open(it) }, onBack = { navController.popBackStack() })
                }
                composable<AutoFillRoute> { AutoFillScreenRoute(onBack = { navController.popBackStack() }) }
                composable<JourneyRoute> { JourneyScreenRoute(onBack = { navController.popBackStack() }) }
                composable<CareerRoute> { CareerScreenRoute(absences = { AbsencesScreenRoute(embedded = true) }) }
                composable<BudgetRoute> { BudgetScreenRoute() }
                composable<NoipaRoute> { NoipaScreenRoute() }
                composable<ProfileRoute> { ProfileScreenRoute(onBack = { navController.popBackStack() }) }
                composable<FamilyRoute> { FamilyScreenRoute(onBack = { navController.popBackStack() }) }
                composable<PrivacyRoute> {
                    PrivacyScreenRoute(
                        biometricAvailable = biometricAvailable,
                        onErased = onErased,
                        appVersion = BuildConfig.VERSION_NAME,
                    )
                }
            }
        }
    }
}

private fun NavHostController.open(shortcut: HomeShortcut) {
    when (shortcut) {
        HomeShortcut.AUTOFILL -> navigate(AutoFillRoute) { launchSingleTop = true }
        HomeShortcut.JOURNEY -> navigate(JourneyRoute) { launchSingleTop = true }
        HomeShortcut.CAREER -> navigateTopLevel(TopLevelDestination.CAREER)
        HomeShortcut.BUDGET -> navigateTopLevel(TopLevelDestination.BUDGET)
        HomeShortcut.NOIPA -> navigateTopLevel(TopLevelDestination.NOIPA)
        HomeShortcut.PROFILE -> navigate(ProfileRoute) { launchSingleTop = true }
        HomeShortcut.FAMILY -> navigate(FamilyRoute) { launchSingleTop = true }
        HomeShortcut.FAMILY_HUB -> navigate(FamilyHubRoute) { launchSingleTop = true }
        HomeShortcut.SEARCH -> navigate(SearchRoute) { launchSingleTop = true }
        HomeShortcut.SETTINGS -> navigateTopLevel(TopLevelDestination.PRIVACY)
    }
}

private fun NavHostController.navigateTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
