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
import com.nunziotech.koradest.feature.servizi.ServiziRoute as ServicesScreenRoute
import com.nunziotech.koradest.feature.servizi.firstband.FirstBandRoute as FirstBandScreenRoute
import com.nunziotech.koradest.feature.servizi.thirdband.ThirdBandRoute as ThirdBandScreenRoute
import com.nunziotech.koradest.feature.home.HomeRoute as HomeScreenRoute
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.hub.HubKind
import com.nunziotech.koradest.feature.home.hub.HubRoute as HubScreenRoute
import com.nunziotech.koradest.feature.noipa.NoipaRoute as NoipaScreenRoute
import com.nunziotech.koradest.feature.privacy.PrivacyRoute as PrivacyScreenRoute
import com.nunziotech.koradest.feature.scuola.SchoolRoute as SchoolScreenRoute
import com.nunziotech.koradest.navigation.AbsencesRoute
import com.nunziotech.koradest.navigation.BudgetRoute
import com.nunziotech.koradest.navigation.FamilyHubRoute
import com.nunziotech.koradest.navigation.FamilyRoute
import com.nunziotech.koradest.navigation.FirstBandRoute
import com.nunziotech.koradest.navigation.ThirdBandRoute
import com.nunziotech.koradest.navigation.ServicesHubRoute
import com.nunziotech.koradest.navigation.ServicesRoute
import com.nunziotech.koradest.navigation.HomeRoute
import com.nunziotech.koradest.navigation.NoipaRoute
import com.nunziotech.koradest.navigation.PrivacyRoute
import com.nunziotech.koradest.navigation.ProfileRoute
import com.nunziotech.koradest.navigation.SchoolRoute
import com.nunziotech.koradest.navigation.TopLevelDestination
import com.nunziotech.koradest.reminders.ReminderViewModel
import kotlinx.collections.immutable.toImmutableList

@Composable
fun KoradestApp(
    biometricAvailable: Boolean,
    onErased: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    hiltViewModel<ReminderViewModel>()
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
                HomeScreenRoute(onOpen = { shortcut -> navController.open(shortcut) })
            }
            composable<FamilyHubRoute> {
                HubScreenRoute(kind = HubKind.FAMILY, onOpen = { navController.open(it) }, onBack = { navController.popBackStack() })
            }
            composable<ServicesHubRoute> {
                HubScreenRoute(kind = HubKind.SERVICES, onOpen = { navController.open(it) }, onBack = { navController.popBackStack() })
            }
            composable<AbsencesRoute> { AbsencesScreenRoute() }
            composable<BudgetRoute> { BudgetScreenRoute() }
            composable<NoipaRoute> { NoipaScreenRoute() }
            composable<SchoolRoute> { SchoolScreenRoute(onBack = { navController.popBackStack() }) }
            composable<ProfileRoute> { ProfileScreenRoute(onBack = { navController.popBackStack() }) }
            composable<FamilyRoute> { FamilyScreenRoute(onBack = { navController.popBackStack() }) }
            composable<ServicesRoute> { ServicesScreenRoute(onBack = { navController.popBackStack() }) }
            composable<FirstBandRoute> { FirstBandScreenRoute(onBack = { navController.popBackStack() }) }
            composable<ThirdBandRoute> { ThirdBandScreenRoute(onBack = { navController.popBackStack() }) }
            composable<PrivacyRoute> { PrivacyScreenRoute(biometricAvailable = biometricAvailable, onErased = onErased) }
        }
    }
}

private fun NavHostController.open(shortcut: HomeShortcut) {
    when (shortcut) {
        HomeShortcut.SCHOOL -> navigate(SchoolRoute) { launchSingleTop = true }
        HomeShortcut.ABSENCES -> navigateTopLevel(TopLevelDestination.ABSENCES)
        HomeShortcut.BUDGET -> navigateTopLevel(TopLevelDestination.BUDGET)
        HomeShortcut.NOIPA -> navigateTopLevel(TopLevelDestination.NOIPA)
        HomeShortcut.PROFILE -> navigate(ProfileRoute) { launchSingleTop = true }
        HomeShortcut.FAMILY -> navigate(FamilyRoute) { launchSingleTop = true }
        HomeShortcut.SERVICES -> navigate(ServicesRoute) { launchSingleTop = true }
        HomeShortcut.FIRST_BAND -> navigate(FirstBandRoute) { launchSingleTop = true }
        HomeShortcut.THIRD_BAND -> navigate(ThirdBandRoute) { launchSingleTop = true }
        HomeShortcut.FAMILY_HUB -> navigate(FamilyHubRoute) { launchSingleTop = true }
        HomeShortcut.SERVICES_HUB -> navigate(ServicesHubRoute) { launchSingleTop = true }
    }
}

private fun NavHostController.navigateTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
