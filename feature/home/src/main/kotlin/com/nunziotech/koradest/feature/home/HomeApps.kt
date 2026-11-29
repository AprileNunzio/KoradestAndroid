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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import java.text.Collator
import java.util.Locale

data class HomeApp(
    val shortcut: HomeShortcut,
    @StringRes val label: Int,
    @StringRes val subtitle: Int,
    val icon: ImageVector,
    val colors: List<Color>,
)

object HomeApps {
    val all: List<HomeApp> = listOf(
        HomeApp(
            HomeShortcut.FIRST_BAND, R.string.home_app_first_band, R.string.home_app_first_band_hint,
            Icons.Filled.LooksOne, Gradients.Berry,
        ),
        HomeApp(
            HomeShortcut.THIRD_BAND, R.string.home_app_third_band, R.string.home_app_third_band_hint,
            Icons.Filled.Looks3, Gradients.Violet,
        ),
        HomeApp(
            HomeShortcut.ABSENCES, R.string.home_app_absences, R.string.home_app_absences_hint,
            Icons.Filled.EventBusy, Gradients.Sunset,
        ),
        HomeApp(
            HomeShortcut.FAMILY_HUB, R.string.home_app_family_budget, R.string.home_app_family_budget_hint,
            Icons.Filled.AccountBalanceWallet, Gradients.Emerald,
        ),
        HomeApp(
            HomeShortcut.NOIPA, R.string.home_app_noipa, R.string.home_app_noipa_hint,
            Icons.Filled.Work, Gradients.Ocean,
        ),
        HomeApp(
            HomeShortcut.PROFILE, R.string.home_app_profile, R.string.home_app_profile_hint,
            Icons.Filled.Person, Gradients.Slate,
        ),
        HomeApp(
            HomeShortcut.SERVICES_HUB, R.string.home_app_services, R.string.home_app_services_hint,
            Icons.Filled.Calculate, Gradients.Forest,
        ),
    )
}

fun <T> List<T>.sortedByLabel(locale: Locale, label: (T) -> String): List<T> {
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
    return sortedWith { first, second -> collator.compare(label(first), label(second)) }
}
