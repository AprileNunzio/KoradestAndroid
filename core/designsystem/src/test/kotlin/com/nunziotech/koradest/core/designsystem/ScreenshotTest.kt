package com.nunziotech.koradest.core.designsystem

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.nunziotech.koradest.core.designsystem.theme.KoradestTheme
import com.nunziotech.koradest.core.designsystem.theme.ThemeMode
import com.nunziotech.koradest.core.designsystem.theme.ThemePreferences
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "it-w412dp-h960dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createComposeRule()

    private val outputDirectory = File("build/screenshots").apply { mkdirs() }

    private fun capture(name: String, preferences: ThemePreferences, fontScale: Float = 1f) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                KoradestTheme(preferences) { Showcase() }
            }
        }
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val target = File(outputDirectory, "$name.png")
        target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(target.length() > 10_000)
    }

    @Test
    fun phoneLight() = capture("phone_light", ThemePreferences(ThemeMode.LIGHT, dynamicColor = false))

    @Test
    fun phoneDark() = capture("phone_dark", ThemePreferences(ThemeMode.DARK, dynamicColor = false))

    @Test
    fun phoneHighContrast() = capture("phone_high_contrast", ThemePreferences(ThemeMode.LIGHT, highContrast = true))

    @Test
    fun phoneDynamicColor() = capture("phone_dynamic", ThemePreferences(ThemeMode.LIGHT, dynamicColor = true))

    @Test
    fun phoneFontScale200() = capture("phone_font_200", ThemePreferences(ThemeMode.LIGHT, dynamicColor = false), fontScale = 2f)

    @Test
    fun tabletLight() {
        RuntimeEnvironment.setQualifiers("+w1280dp-h800dp")
        capture("tablet_light", ThemePreferences(ThemeMode.LIGHT, dynamicColor = false))
    }
}
