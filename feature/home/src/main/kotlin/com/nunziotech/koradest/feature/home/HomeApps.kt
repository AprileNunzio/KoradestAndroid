package com.nunziotech.koradest.feature.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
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
            HomeShortcut.ADVISOR, R.string.home_app_advisor, R.string.home_app_advisor_hint,
            Icons.Filled.AccountBalance, Gradients.Berry,
        ),
        HomeApp(
            HomeShortcut.CAREER, R.string.home_app_career, R.string.home_app_career_hint,
            Icons.Filled.WorkspacePremium, Gradients.Violet,
        ),
        HomeApp(
            HomeShortcut.JOURNEY, R.string.journey_title, R.string.journey_hint,
            Icons.Filled.Timeline, Gradients.Forest,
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
    )
}

fun <T> List<T>.sortedByLabel(locale: Locale, label: (T) -> String): List<T> {
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
    return sortedWith { first, second -> collator.compare(label(first), label(second)) }
}
