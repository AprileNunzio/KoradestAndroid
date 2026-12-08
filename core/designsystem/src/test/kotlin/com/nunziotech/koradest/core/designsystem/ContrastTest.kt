package com.nunziotech.koradest.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.nunziotech.koradest.core.designsystem.theme.KoradestDarkColors
import com.nunziotech.koradest.core.designsystem.theme.KoradestHighContrastDarkColors
import com.nunziotech.koradest.core.designsystem.theme.KoradestHighContrastLightColors
import com.nunziotech.koradest.core.designsystem.theme.KoradestLightColors
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {

    private fun ratio(a: Color, b: Color): Double {
        val first = a.luminance().toDouble() + 0.05
        val second = b.luminance().toDouble() + 0.05
        return maxOf(first, second) / minOf(first, second)
    }

    private fun textPairs(s: ColorScheme): Map<String, Pair<Color, Color>> = mapOf(
        "primary" to (s.primary to s.onPrimary),
        "primaryContainer" to (s.primaryContainer to s.onPrimaryContainer),
        "secondary" to (s.secondary to s.onSecondary),
        "secondaryContainer" to (s.secondaryContainer to s.onSecondaryContainer),
        "tertiary" to (s.tertiary to s.onTertiary),
        "tertiaryContainer" to (s.tertiaryContainer to s.onTertiaryContainer),
        "error" to (s.error to s.onError),
        "errorContainer" to (s.errorContainer to s.onErrorContainer),
        "background" to (s.background to s.onBackground),
        "surface" to (s.surface to s.onSurface),
        "surfaceVariant" to (s.surfaceVariant to s.onSurfaceVariant),
        "inverse" to (s.inverseSurface to s.inverseOnSurface),
        "lowest" to (s.surfaceContainerLowest to s.onSurface),
        "low" to (s.surfaceContainerLow to s.onSurface),
        "container" to (s.surfaceContainer to s.onSurface),
        "high" to (s.surfaceContainerHigh to s.onSurface),
        "highest" to (s.surfaceContainerHighest to s.onSurface),
        "highVariant" to (s.surfaceContainerHigh to s.onSurfaceVariant),
        "surfaceOnPrimaryText" to (s.surface to s.primary),
        "highOnPrimaryText" to (s.surfaceContainerHigh to s.primary),
        "surfaceOnErrorText" to (s.surface to s.error),
    )

    private fun componentPairs(s: ColorScheme): Map<String, Pair<Color, Color>> = mapOf(
        "outlineOnSurface" to (s.outline to s.surface),
        "outlineOnHigh" to (s.outline to s.surfaceContainerHigh),
        "primaryOnSurface" to (s.primary to s.surface),
        "errorOnSurface" to (s.error to s.surface),
    )

    private fun check(name: String, scheme: ColorScheme, textMin: Double, componentMin: Double) {
        textPairs(scheme).forEach { (pair, colors) ->
            val value = ratio(colors.first, colors.second)
            assertTrue("$name/$pair text contrast $value < $textMin", value >= textMin)
        }
        componentPairs(scheme).forEach { (pair, colors) ->
            val value = ratio(colors.first, colors.second)
            assertTrue("$name/$pair component contrast $value < $componentMin", value >= componentMin)
        }
    }

    @Test
    fun lightSchemeMeetsWcagAa() = check("light", KoradestLightColors, 4.5, 3.0)

    @Test
    fun darkSchemeMeetsWcagAa() = check("dark", KoradestDarkColors, 4.5, 3.0)

    @Test
    fun highContrastLightMeetsWcagAaa() = check("hcLight", KoradestHighContrastLightColors, 7.0, 4.5)

    @Test
    fun highContrastDarkMeetsWcagAaa() = check("hcDark", KoradestHighContrastDarkColors, 7.0, 4.5)
}
