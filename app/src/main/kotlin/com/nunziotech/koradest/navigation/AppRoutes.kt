package com.nunziotech.koradest.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.nunziotech.koradest.R
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object AbsencesRoute

@Serializable
data object BudgetRoute

@Serializable
data object NoipaRoute

@Serializable
data object SchoolRoute

@Serializable
data object ProfileRoute

@Serializable
data object FamilyRoute

@Serializable
data object ServicesRoute

@Serializable
data object PrivacyRoute

@Serializable
data object FirstBandRoute

@Serializable
data object ThirdBandRoute

@Serializable
data object FamilyHubRoute

@Serializable
data object ServicesHubRoute

enum class TopLevelDestination(
    val route: Any,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    HOME(HomeRoute, R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    ABSENCES(AbsencesRoute, R.string.nav_absences, Icons.Outlined.EventBusy, Icons.Filled.EventBusy),
    BUDGET(BudgetRoute, R.string.nav_budget, Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
    NOIPA(NoipaRoute, R.string.nav_noipa, Icons.Outlined.Work, Icons.Filled.Work),
    PRIVACY(PrivacyRoute, R.string.nav_privacy, Icons.Outlined.PrivacyTip, Icons.Filled.PrivacyTip),
}
