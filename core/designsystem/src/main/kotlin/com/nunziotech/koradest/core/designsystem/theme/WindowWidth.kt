package com.nunziotech.koradest.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

@Composable
fun rememberWidthClass(): WidthClass {
    val widthPx = LocalWindowInfo.current.containerSize.width
    val density = LocalDensity.current.density
    return remember(widthPx, density) {
        val widthDp = widthPx / density.coerceAtLeast(1f)
        when {
            widthDp < Dimensions.CompactWidthLimit.value -> WidthClass.COMPACT
            widthDp < Dimensions.MediumWidthLimit.value -> WidthClass.MEDIUM
            else -> WidthClass.EXPANDED
        }
    }
}

@Composable
fun isWideDesktop(): Boolean = rememberWidthClass() == WidthClass.EXPANDED
