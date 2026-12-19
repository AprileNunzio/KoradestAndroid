package com.nunziotech.koradest.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.nunziotech.koradest.core.designsystem.theme.ThemeAccent
import com.nunziotech.koradest.core.designsystem.theme.resolveColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

class TonalSchemeTest {

    private fun contrast(a: Color, b: Color): Float {
        val hi = maxOf(a.luminance(), b.luminance())
        val lo = minOf(a.luminance(), b.luminance())
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun pairs(scheme: ColorScheme) = listOf(
        scheme.primary to scheme.onPrimary,
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.secondary to scheme.onSecondary,
        scheme.secondaryContainer to scheme.onSecondaryContainer,
        scheme.tertiary to scheme.onTertiary,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
        scheme.surface to scheme.onSurface,
        scheme.surfaceVariant to scheme.onSurfaceVariant,
        scheme.error to scheme.onError,
        scheme.errorContainer to scheme.onErrorContainer,
    )

    @Test
    fun accentSchemesMeetAaContrast() {
        for (accent in listOf(ThemeAccent.AZURE, ThemeAccent.ROSE)) {
            for (dark in listOf(false, true)) {
                for (highContrast in listOf(false, true)) {
                    val scheme = resolveColorScheme(dark, highContrast, false, null, accent)
                    val minimum = if (highContrast) 7f else 4.5f
                    pairs(scheme).forEach { (background, foreground) ->
                        assertTrue("$accent dark=$dark hc=$highContrast", contrast(background, foreground) >= minimum)
                    }
                }
            }
        }
    }

    @Test
    fun azureLeansBlueAndRoseLeansRed() {
        val azure = resolveColorScheme(false, false, false, null, ThemeAccent.AZURE).primary
        val rose = resolveColorScheme(false, false, false, null, ThemeAccent.ROSE).primary
        assertTrue(azure.blue > azure.red)
        assertTrue(rose.red > rose.green)
    }
}
