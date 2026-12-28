package com.nunziotech.koradest

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.nunziotech.koradest.core.designsystem.component.KoradestNavigationSuite
import com.nunziotech.koradest.core.games.GameIds
import com.nunziotech.koradest.core.designsystem.component.NavDestination
import com.nunziotech.koradest.feature.anagrafica.AnagraficaRoute as ProfileScreenRoute
import com.nunziotech.koradest.feature.assenze.AbsencesRoute as AbsencesScreenRoute
import com.nunziotech.koradest.feature.bilancio.BudgetRoute as BudgetScreenRoute
import com.nunziotech.koradest.feature.home.HomeRoute as HomeScreenRoute
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.hub.HubKind
import com.nunziotech.koradest.feature.home.hub.HubRoute as HubScreenRoute
import com.nunziotech.koradest.feature.home.search.GlobalSearchRoute as SearchScreenRoute
import com.nunziotech.koradest.feature.noipa.NoipaDeepLink
import com.nunziotech.koradest.feature.noipa.NoipaRoute as NoipaScreenRoute
import com.nunziotech.koradest.feature.noipa.PendingPaymentsRoute as PendingPaymentsScreenRoute
import com.nunziotech.koradest.feature.privacy.PrivacyRoute as PrivacyScreenRoute
import com.nunziotech.koradest.feature.servizi.career.CareerRoute as CareerScreenRoute
import com.nunziotech.koradest.feature.home.autofill.AutoFillRoute as AutoFillScreenRoute
import com.nunziotech.koradest.navigation.AutoFillRoute
import com.nunziotech.koradest.feature.home.journey.JourneyRoute as JourneyScreenRoute
import com.nunziotech.koradest.navigation.BudgetRoute
import com.nunziotech.koradest.navigation.JourneyRoute
import com.nunziotech.koradest.navigation.CareerRoute
import com.nunziotech.koradest.navigation.FamilyHubRoute
import com.nunziotech.koradest.navigation.BlocchiRoute
import com.nunziotech.koradest.navigation.GemmeRoute
import com.nunziotech.koradest.navigation.ScopaRoute
import com.nunziotech.koradest.feature.scopa.ScopaRoute as ScopaScreenRoute
import com.nunziotech.koradest.navigation.PetRoute
import com.nunziotech.koradest.feature.korapet.PetRoute as PetScreenRoute
import com.nunziotech.koradest.feature.gemme.GemmeRoute as GemmeScreenRoute
import com.nunziotech.koradest.feature.blocchi.BlocchiRoute as BlocchiScreenRoute
import com.nunziotech.koradest.navigation.GiochiRoute
import com.nunziotech.koradest.navigation.GiochiSettingsRoute
import com.nunziotech.koradest.games.rememberGameCatalog
import com.nunziotech.koradest.feature.giochi.GiochiRoute as GiochiScreenRoute
import com.nunziotech.koradest.feature.giochi.GiochiSettingsRoute as GiochiSettingsScreenRoute
import com.nunziotech.koradest.feature.giochi.GiochiSettingsContent
import com.nunziotech.koradest.navigation.HomeRoute
import com.nunziotech.koradest.navigation.NoipaRoute
import com.nunziotech.koradest.navigation.PendingPaymentsRoute
import com.nunziotech.koradest.navigation.MoreRoute
import com.nunziotech.koradest.navigation.PrivacyRoute
import com.nunziotech.koradest.navigation.SchoolLawsRoute
import com.nunziotech.koradest.navigation.ProfileRoute
import com.nunziotech.koradest.navigation.SearchRoute
import com.nunziotech.koradest.navigation.InboxRoute
import com.nunziotech.koradest.feature.inbox.InboxRoute as InboxScreenRoute
import com.nunziotech.koradest.feature.inbox.InboxBadgeViewModel
import com.nunziotech.koradest.navigation.TopLevelDestination
import com.nunziotech.koradest.reminders.ReminderViewModel
import com.nunziotech.koradest.widget.WidgetSyncViewModel
import kotlinx.collections.immutable.toImmutableList

private val NoipaDeepLinkSaver = Saver<NoipaDeepLink?, String>(
    save = { link ->
        when (link) {
            null -> ""
            is NoipaDeepLink.CurrentPayslip -> "payslip:${link.payslipId.orEmpty()}"
            NoipaDeepLink.NextPayment -> "next_payment"
            NoipaDeepLink.Forecast -> "forecast"
        }
    },
    restore = { raw ->
        when {
            raw.isEmpty() -> null
            raw == "next_payment" -> NoipaDeepLink.NextPayment
            raw == "forecast" -> NoipaDeepLink.Forecast
            raw.startsWith("payslip:") -> NoipaDeepLink.CurrentPayslip(
                raw.removePrefix("payslip:").ifEmpty { null },
            )
            else -> null
        }
    },
)

@Composable
fun KoradestApp(
    biometricAvailable: Boolean,
    syncProgress: com.nunziotech.koradest.core.model.NoipaSyncProgress,
    onErased: () -> Unit,
    modifier: Modifier = Modifier,
    assistantMascotEnabled: Boolean = true,
    initialShortcut: HomeShortcut? = null,
    onShortcutConsumed: () -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    hiltViewModel<ReminderViewModel>()
    hiltViewModel<WidgetSyncViewModel>()
    com.nunziotech.koradest.notifications.NotificationOnboardingHost()
    val gameCatalog = rememberGameCatalog()
    com.nunziotech.koradest.notices.MandatoryNoticeHost()
    val unreadAlerts by hiltViewModel<InboxBadgeViewModel>().unreadCount.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = backStackEntry?.destination
    val direct = TopLevelDestination.entries.firstOrNull { top ->
        current?.hasRoute(top.route::class) == true
    }
    var originName by rememberSaveable { mutableStateOf(TopLevelDestination.HOME.name) }
    LaunchedEffect(direct) { if (direct != null) originName = direct.name }
    val selected = direct ?: TopLevelDestination.valueOf(originName)
    val labels = TopLevelDestination.entries.map { stringResource(it.label) }
    val destinations = remember(labels) {
        TopLevelDestination.entries.mapIndexed { index, top ->
            NavDestination(key = top.name, label = labels[index], icon = top.icon, selectedIcon = top.selectedIcon)
        }.toImmutableList()
    }
    var pendingNoipaDeepLink by rememberSaveable(stateSaver = NoipaDeepLinkSaver) {
        mutableStateOf<NoipaDeepLink?>(null)
    }
    val openShortcut: (HomeShortcut) -> Unit = { shortcut ->
        when (shortcut) {
            HomeShortcut.CURRENT_PAYSLIP -> {
                pendingNoipaDeepLink = NoipaDeepLink.CurrentPayslip()
                navController.navigateTopLevel(TopLevelDestination.NOIPA)
            }
            HomeShortcut.NEXT_PAYMENT_FORECAST -> {
                pendingNoipaDeepLink = NoipaDeepLink.Forecast
                navController.navigateTopLevel(TopLevelDestination.NOIPA)
            }
            HomeShortcut.NEXT_PAYMENT -> {
                navController.navigate(PendingPaymentsRoute) { launchSingleTop = true }
            }
            else -> navController.open(shortcut)
        }
    }
    val latestOpenShortcut by rememberUpdatedState(openShortcut)
    val latestOnShortcutConsumed by rememberUpdatedState(onShortcutConsumed)
    LaunchedEffect(initialShortcut) {
        if (initialShortcut != null) {
            latestOpenShortcut(initialShortcut)
            latestOnShortcutConsumed()
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        com.nunziotech.koradest.core.designsystem.rich.LocalNoipaSyncProgress provides syncProgress,
    ) {
        KoradestNavigationSuite(
            destinations = destinations,
            selectedKey = selected.name,
            onSelect = { key -> navController.navigateTopLevel(TopLevelDestination.valueOf(key)) },
            modifier = modifier,
        ) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                com.nunziotech.koradest.ui.NoipaLiveSyncBar(progress = syncProgress)
                val navModifier = if (syncProgress.active) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .consumeWindowInsets(androidx.compose.foundation.layout.WindowInsets.statusBars)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                }
                val navigateBack: () -> Unit = { navController.navigateBackSafely() }
                androidx.compose.foundation.layout.Box(modifier = navModifier) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable<HomeRoute> {
                            HomeScreenRoute(onOpen = openShortcut, unreadAlerts = unreadAlerts)
                        }
                        composable<FamilyHubRoute> {
                            HubScreenRoute(kind = HubKind.FAMILY, onOpen = openShortcut, onBack = navigateBack)
                        }
                        composable<InboxRoute> {
                            InboxScreenRoute(onBack = navigateBack)
                        }
                        composable<SearchRoute> {
                            SearchScreenRoute(onOpen = openShortcut, onBack = navigateBack)
                        }
                        composable<com.nunziotech.koradest.navigation.AdvisorRoute> {
                            com.nunziotech.koradest.feature.home.advisor.AdvisorRoute(onBack = navigateBack)
                        }
                        composable<com.nunziotech.koradest.navigation.KoraGameRoute> {
                            com.nunziotech.koradest.feature.gioco.KoraGameRoute(onBack = navigateBack)
                        }
                        composable<GiochiRoute> {
                            GiochiScreenRoute(
                                games = gameCatalog,
                                onOpenGame = { id ->
                                    when (id) {
                                        GameIds.KoraParole -> navController.navigate(
                                            com.nunziotech.koradest.navigation.KoraGameRoute,
                                        ) { launchSingleTop = true }
                                        GameIds.Tetris -> navController.navigate(BlocchiRoute) {
                                            launchSingleTop = true
                                        }
                                        GameIds.MatchThree -> navController.navigate(GemmeRoute) {
                                            launchSingleTop = true
                                        }
                                        GameIds.Tamagotchi -> navController.navigate(PetRoute) {
                                            launchSingleTop = true
                                        }
                                        GameIds.Scopa -> navController.navigate(ScopaRoute) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onOpenSettings = {
                                    navController.navigate(GiochiSettingsRoute) { launchSingleTop = true }
                                },
                                onBack = navigateBack,
                            )
                        }
                        composable<ScopaRoute> {
                            ScopaScreenRoute(onBack = navigateBack)
                        }
                        composable<PetRoute> {
                            PetScreenRoute(onBack = navigateBack)
                        }
                        composable<GemmeRoute> {
                            GemmeScreenRoute(onBack = navigateBack)
                        }
                        composable<BlocchiRoute> {
                            BlocchiScreenRoute(onBack = navigateBack)
                        }
                        composable<GiochiSettingsRoute> {
                            GiochiSettingsScreenRoute(onBack = navigateBack)
                        }
                        composable<AutoFillRoute> { AutoFillScreenRoute(onBack = navigateBack) }
                        composable<JourneyRoute> { JourneyScreenRoute(onBack = navigateBack) }
                        composable<CareerRoute> {
                            CareerScreenRoute(
                                absences = { AbsencesScreenRoute(embedded = true) },
                                onOpenProfile = { navController.navigate(ProfileRoute) { launchSingleTop = true } },
                            )
                        }
                        composable<BudgetRoute> { BudgetScreenRoute() }
                        composable<NoipaRoute> {
                            NoipaScreenRoute(
                                deepLink = pendingNoipaDeepLink,
                                onDeepLinkConsumed = { pendingNoipaDeepLink = null },
                            )
                        }
                        composable<PendingPaymentsRoute> {
                            PendingPaymentsScreenRoute(onBack = navigateBack)
                        }
                        composable<ProfileRoute> { ProfileScreenRoute(onBack = navigateBack) }
                        composable<com.nunziotech.koradest.navigation.KoraChatRoute> { backStack ->
                            val route = backStack.toRoute<com.nunziotech.koradest.navigation.KoraChatRoute>()
                            com.nunziotech.koradest.feature.korapet.KoraChatRoute(
                                onBack = navigateBack,
                                initialPrompt = route.initialPrompt,
                            )
                        }
                        composable<MoreRoute> {
                            com.nunziotech.koradest.ui.MoreScreen(
                                onOpenChat = {
                                    navController.navigate(com.nunziotech.koradest.navigation.KoraChatRoute()) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenSchoolLaws = { navController.navigate(SchoolLawsRoute) { launchSingleTop = true } },
                                onOpenCalendar = {
                                    navController.navigate(com.nunziotech.koradest.navigation.SchoolCalendarRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenGenitori = {
                                    navController.navigate(com.nunziotech.koradest.navigation.GenitoriRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenGames = { navController.navigate(GiochiRoute) { launchSingleTop = true } },
                                onOpenSettings = { navController.navigate(PrivacyRoute) { launchSingleTop = true } },
                            )
                        }
                        composable<com.nunziotech.koradest.navigation.GenitoriRoute> {
                            com.nunziotech.koradest.ui.genitori.GenitoriScreen(
                                onBack = navigateBack,
                                onAskKora = { prompt ->
                                    navController.navigate(
                                        com.nunziotech.koradest.navigation.KoraChatRoute(initialPrompt = prompt),
                                    ) { launchSingleTop = true }
                                },
                                onOpenSchoolLaws = {
                                    navController.navigate(SchoolLawsRoute) { launchSingleTop = true }
                                },
                            )
                        }
                        composable<com.nunziotech.koradest.navigation.SchoolCalendarRoute> {
                            com.nunziotech.koradest.ui.calendar.SchoolCalendarScreen(onBack = navigateBack)
                        }
                        composable<SchoolLawsRoute> {
                            com.nunziotech.koradest.ui.SchoolLawsScreen(
                                onBack = navigateBack,
                                onAskKora = { prompt ->
                                    navController.navigate(
                                        com.nunziotech.koradest.navigation.KoraChatRoute(initialPrompt = prompt),
                                    ) { launchSingleTop = true }
                                },
                                onOpenGenitori = {
                                    navController.navigate(com.nunziotech.koradest.navigation.GenitoriRoute) {
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }
                        composable<PrivacyRoute> {
                            PrivacyScreenRoute(
                                biometricAvailable = biometricAvailable,
                                onErased = onErased,
                                appVersion = BuildConfig.VERSION_NAME,
                                gamesSettings = { GiochiSettingsContent() },
                            )
                        }
                    }

                    val hideMascot = current?.hasRoute(com.nunziotech.koradest.navigation.KoraGameRoute::class) == true ||
                        current?.hasRoute(com.nunziotech.koradest.navigation.KoraChatRoute::class) == true ||
                        current?.hasRoute(GiochiRoute::class) == true ||
                        current?.hasRoute(BlocchiRoute::class) == true ||
                        current?.hasRoute(GemmeRoute::class) == true ||
                        current?.hasRoute(PetRoute::class) == true ||
                        current?.hasRoute(ScopaRoute::class) == true ||
                        current?.hasRoute(GiochiSettingsRoute::class) == true
                    if (assistantMascotEnabled && !hideMascot) {
                        val koraTip = koraTipForDestination(current, openShortcut)
                        com.nunziotech.koradest.core.designsystem.rich.KoraAssistantOverlay(
                            mood = koraTip.mood,
                            title = koraTip.title,
                            message = koraTip.message,
                            actionLabel = koraTip.actionLabel,
                            onAction = koraTip.onAction,
                            playLabel = stringResource(R.string.kora_games_label),
                            onPlay = {
                                navController.navigate(GiochiRoute) {
                                    launchSingleTop = true
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

private data class KoraTip(
    val mood: com.nunziotech.koradest.core.designsystem.rich.KoraMood,
    val title: String,
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

@Composable
private fun koraTipForDestination(
    destination: androidx.navigation.NavDestination?,
    openShortcut: (HomeShortcut) -> Unit,
): KoraTip = when {
    destination?.hasRoute(com.nunziotech.koradest.navigation.AdvisorRoute::class) == true -> KoraTip(
        mood = com.nunziotech.koradest.core.designsystem.rich.KoraMood.CELEBRATING,
        title = stringResource(R.string.kora_tip_advisor_title),
        message = stringResource(R.string.kora_tip_advisor_message),
    )
    destination?.hasRoute(NoipaRoute::class) == true -> KoraTip(
        mood = com.nunziotech.koradest.core.designsystem.rich.KoraMood.THINKING,
        title = stringResource(R.string.kora_tip_noipa_title),
        message = stringResource(R.string.kora_tip_noipa_message),
        actionLabel = stringResource(R.string.kora_tip_action_advisor),
        onAction = { openShortcut(HomeShortcut.ADVISOR) },
    )
    destination?.hasRoute(BudgetRoute::class) == true -> KoraTip(
        mood = com.nunziotech.koradest.core.designsystem.rich.KoraMood.HAPPY,
        title = stringResource(R.string.kora_tip_budget_title),
        message = stringResource(R.string.kora_tip_budget_message),
        actionLabel = stringResource(R.string.kora_tip_budget_action),
        onAction = { openShortcut(HomeShortcut.ADVISOR) },
    )
    destination?.hasRoute(CareerRoute::class) == true -> KoraTip(
        mood = com.nunziotech.koradest.core.designsystem.rich.KoraMood.THINKING,
        title = stringResource(R.string.kora_tip_career_title),
        message = stringResource(R.string.kora_tip_career_message),
        actionLabel = stringResource(R.string.kora_tip_career_action),
        onAction = { openShortcut(HomeShortcut.ADVISOR) },
    )
    destination?.hasRoute(PrivacyRoute::class) == true -> KoraTip(
        mood = com.nunziotech.koradest.core.designsystem.rich.KoraMood.HAPPY,
        title = stringResource(R.string.kora_tip_privacy_title),
        message = stringResource(R.string.kora_tip_privacy_message),
    )
    else -> KoraTip(
        mood = com.nunziotech.koradest.core.designsystem.rich.KoraMood.HAPPY,
        title = stringResource(R.string.kora_tip_default_title),
        message = stringResource(R.string.kora_tip_default_message),
        actionLabel = stringResource(R.string.kora_tip_action_advisor),
        onAction = { openShortcut(HomeShortcut.ADVISOR) },
    )
}

private fun NavHostController.navigateBackSafely() {
    val entry = currentBackStackEntry ?: return
    if (!entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
    if (previousBackStackEntry != null) {
        popBackStack()
    } else if (!entry.destination.hasRoute(HomeRoute::class)) {
        navigateTopLevel(TopLevelDestination.HOME)
    }
}

private fun NavHostController.open(shortcut: HomeShortcut) {
    when (shortcut) {
        HomeShortcut.AUTOFILL -> navigate(AutoFillRoute) { launchSingleTop = true }
        HomeShortcut.JOURNEY -> navigate(JourneyRoute) { launchSingleTop = true }
        HomeShortcut.ADVISOR -> navigate(com.nunziotech.koradest.navigation.AdvisorRoute) { launchSingleTop = true }
        HomeShortcut.CAREER -> navigateTopLevel(TopLevelDestination.CAREER)
        HomeShortcut.BUDGET -> navigateTopLevel(TopLevelDestination.BUDGET)
        HomeShortcut.NOIPA, HomeShortcut.CURRENT_PAYSLIP ->
            navigateTopLevel(TopLevelDestination.NOIPA)
        HomeShortcut.NEXT_PAYMENT -> navigate(PendingPaymentsRoute) { launchSingleTop = true }
        HomeShortcut.NEXT_PAYMENT_FORECAST -> navigateTopLevel(TopLevelDestination.NOIPA)
        HomeShortcut.PROFILE -> navigate(ProfileRoute) { launchSingleTop = true }
        HomeShortcut.FAMILY -> navigate(BudgetRoute) { launchSingleTop = true }
        HomeShortcut.FAMILY_HUB -> navigate(FamilyHubRoute) { launchSingleTop = true }
        HomeShortcut.SEARCH -> navigate(SearchRoute) { launchSingleTop = true }
        HomeShortcut.INBOX -> navigate(InboxRoute) { launchSingleTop = true }
        HomeShortcut.SETTINGS -> navigateTopLevel(TopLevelDestination.PRIVACY)
        HomeShortcut.GAMES -> navigate(GiochiRoute) { launchSingleTop = true }
    }
}

private fun NavHostController.navigateTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
