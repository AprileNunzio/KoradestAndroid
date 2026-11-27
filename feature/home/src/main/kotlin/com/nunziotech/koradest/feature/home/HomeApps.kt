package com.nunziotech.koradest.feature.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Looks3
import androidx.compose.material.icons.filled.LooksOne
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.nunziotech.koradest.core.designsystem.component.TileTone
import java.text.Collator
import java.util.Locale

data class HomeApp(
    val shortcut: HomeShortcut,
    @StringRes val label: Int,
    val icon: ImageVector,
    val tone: TileTone,
)

object HomeApps {
    val all: List<HomeApp> = listOf(
        HomeApp(HomeShortcut.FIRST_BAND, R.string.home_app_first_band, Icons.Filled.LooksOne, TileTone.Tertiary),
        HomeApp(HomeShortcut.THIRD_BAND, R.string.home_app_third_band, Icons.Filled.Looks3, TileTone.Secondary),
        HomeApp(HomeShortcut.ABSENCES, R.string.home_app_absences, Icons.Filled.EventBusy, TileTone.Primary),
        HomeApp(HomeShortcut.FAMILY_HUB, R.string.home_app_family_budget, Icons.Filled.AccountBalanceWallet, TileTone.Tertiary),
        HomeApp(HomeShortcut.NOIPA, R.string.home_app_noipa, Icons.Filled.Work, TileTone.Secondary),
        HomeApp(HomeShortcut.PROFILE, R.string.home_app_profile, Icons.Filled.Person, TileTone.Primary),
        HomeApp(HomeShortcut.SERVICES_HUB, R.string.home_app_services, Icons.Filled.Calculate, TileTone.Tertiary),
    )
}

fun <T> List<T>.sortedByLabel(locale: Locale, label: (T) -> String): List<T> {
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
    return sortedWith { first, second -> collator.compare(label(first), label(second)) }
}
