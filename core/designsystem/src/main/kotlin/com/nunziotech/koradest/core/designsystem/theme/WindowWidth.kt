package com.nunziotech.koradest.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration

enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

@Composable
fun rememberWidthClass(): WidthClass {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return remember(widthDp) {
        when {
            widthDp < Dimensions.CompactWidthLimit.value -> WidthClass.COMPACT
            widthDp < Dimensions.MediumWidthLimit.value -> WidthClass.MEDIUM
            else -> WidthClass.EXPANDED
        }
    }
}
