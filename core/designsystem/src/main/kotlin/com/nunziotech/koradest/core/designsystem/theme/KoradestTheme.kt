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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private const val EasyReadingMinFontScale = 1.2f

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class ThemePreferences(
    val mode: ThemeMode = ThemeMode.LIGHT,
    val dynamicColor: Boolean = true,
    val highContrast: Boolean = false,
    val easyReading: Boolean = false,
    val textScale: Float = 1.0f,
    val uiScale: Float = 1.0f,
    val accent: ThemeAccent = ThemeAccent.CLASSIC,
)

fun resolveColorScheme(
    dark: Boolean,
    highContrast: Boolean,
    dynamicColor: Boolean,
    dynamicScheme: ((Boolean) -> ColorScheme)?,
    accent: ThemeAccent = ThemeAccent.CLASSIC,
): ColorScheme = when {
    highContrast && accent == ThemeAccent.AZURE -> if (dark) AzureHighContrastDarkColors else AzureHighContrastLightColors
    highContrast && accent == ThemeAccent.ROSE -> if (dark) RoseHighContrastDarkColors else RoseHighContrastLightColors
    highContrast -> if (dark) KoradestHighContrastDarkColors else KoradestHighContrastLightColors
    accent == ThemeAccent.AZURE -> if (dark) AzureDarkColors else AzureLightColors
    accent == ThemeAccent.ROSE -> if (dark) RoseDarkColors else RoseLightColors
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
    val effectiveHighContrast = preferences.highContrast || preferences.easyReading
    val colorScheme = remember(dark, effectiveHighContrast, preferences.dynamicColor, dynamicScheme == null, preferences.accent) {
        resolveColorScheme(dark, effectiveHighContrast, preferences.dynamicColor, dynamicScheme, preferences.accent)
    }
    val reduceMotion = rememberReduceMotion() || preferences.easyReading
    val motionScheme = if (reduceMotion) ReducedMotionScheme else MotionScheme.expressive()
    val currentDensity = LocalDensity.current
    val uiScale = preferences.uiScale.coerceIn(0.80f, 1.25f)
    val textScale = preferences.textScale.coerceIn(0.80f, 1.50f)
    val scaledDensity = currentDensity.density * uiScale
    val baseFontScale = currentDensity.fontScale * textScale
    val effectiveFontScale = if (preferences.easyReading) {
        maxOf(baseFontScale, EasyReadingMinFontScale)
    } else {
        baseFontScale
    }
    val effectiveDensity = if (uiScale != 1.0f || textScale != 1.0f || preferences.easyReading) {
        Density(
            density = scaledDensity,
            fontScale = effectiveFontScale,
        )
    } else {
        currentDensity
    }
    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalDensity provides effectiveDensity,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = KoradestShapes,
            typography = KoradestTypography,
            content = content,
        )
    }
}
