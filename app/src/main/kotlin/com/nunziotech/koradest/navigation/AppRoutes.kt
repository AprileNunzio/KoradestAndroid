package com.nunziotech.koradest.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.nunziotech.koradest.R
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object CareerRoute

@Serializable
data object AutoFillRoute

@Serializable
data object JourneyRoute

@Serializable
data object BudgetRoute

@Serializable
data object NoipaRoute

@Serializable
data object PendingPaymentsRoute

@Serializable
data object ProfileRoute


@Serializable
data object PrivacyRoute

@Serializable
data object MoreRoute

@Serializable
data object SchoolLawsRoute

@Serializable
data object SchoolCalendarRoute

@Serializable
data object GenitoriRoute

@Serializable
data object FamilyHubRoute

@Serializable
data object SearchRoute

@Serializable
data object InboxRoute

@Serializable
data object AdvisorRoute

@Serializable
data object KoraGameRoute

@Serializable
data object BlocchiRoute

@Serializable
data object ScopaRoute

@Serializable
data object GemmeRoute

@Serializable
data object PetRoute

@Serializable
data class KoraChatRoute(val initialPrompt: String? = null)

@Serializable
data object GiochiRoute

@Serializable
data object GiochiSettingsRoute

enum class TopLevelDestination(
    val route: Any,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    HOME(HomeRoute, R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    NOIPA(NoipaRoute, R.string.nav_noipa, Icons.Outlined.Work, Icons.Filled.Work),
    BUDGET(BudgetRoute, R.string.nav_budget, Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
    CAREER(CareerRoute, R.string.nav_career, Icons.Outlined.WorkspacePremium, Icons.Filled.WorkspacePremium),
    PRIVACY(MoreRoute, R.string.nav_more, Icons.Outlined.GridView, Icons.Filled.GridView),
}
