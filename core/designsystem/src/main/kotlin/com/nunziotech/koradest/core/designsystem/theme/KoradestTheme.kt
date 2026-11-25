package com.nunziotech.koradest.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class ThemePreferences(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val highContrast: Boolean = false,
)

fun resolveColorScheme(
    dark: Boolean,
    highContrast: Boolean,
    dynamicColor: Boolean,
    dynamicScheme: ((Boolean) -> ColorScheme)?,
): ColorScheme = when {
    highContrast -> if (dark) KoradestHighContrastDarkColors else KoradestHighContrastLightColors
    dynamicColor && dynamicScheme != null -> dynamicScheme(dark)
    dark -> KoradestDarkColors
    else -> KoradestLightColors
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KoradestTheme(
    preferences: ThemePreferences = ThemePreferences(),
    content: @Composable () -> Unit,
) {
    val dark = when (preferences.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val dynamicScheme: ((Boolean) -> ColorScheme)? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            { isDark -> if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context) }
        } else {
            null
        }
    val colorScheme = remember(dark, preferences, dynamicScheme == null) {
        resolveColorScheme(dark, preferences.highContrast, preferences.dynamicColor, dynamicScheme)
    }
    val reduceMotion = rememberReduceMotion()
    val motionScheme = if (reduceMotion) ReducedMotionScheme else MotionScheme.expressive()
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = KoradestShapes,
            typography = KoradestTypography,
            content = content,
        )
    }
}
