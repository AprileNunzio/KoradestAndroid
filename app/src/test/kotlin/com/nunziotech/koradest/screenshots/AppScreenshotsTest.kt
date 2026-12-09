package com.nunziotech.koradest.screenshots

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.nunziotech.koradest.core.designsystem.theme.KoradestTheme
import com.nunziotech.koradest.core.designsystem.theme.ThemeMode
import com.nunziotech.koradest.core.designsystem.theme.ThemePreferences
import com.nunziotech.koradest.feature.assenze.AbsencesScreen
import com.nunziotech.koradest.feature.bilancio.BudgetScreen
import com.nunziotech.koradest.feature.bilancio.BudgetTab
import com.nunziotech.koradest.feature.home.HomeScreen
import com.nunziotech.koradest.feature.noipa.NoipaScreen
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaTab
import com.nunziotech.koradest.feature.servizi.career.CareerScreen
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
class AppScreenshotsTest {

    @get:Rule
    val rule = createComposeRule()

    private val outputDir = File("build/screenshots").apply { mkdirs() }

    private fun capture(
        name: String,
        preferences: ThemePreferences = ThemePreferences(ThemeMode.LIGHT, dynamicColor = false),
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            KoradestTheme(preferences) {
                content()
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val file = File(outputDir, "$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(file.length() > 10_000)
    }

    @Test
    fun homeLight() = capture("screen_home_light") {
        HomeScreen(state = DemoScreenshotFixtures.homeState(), onOpen = {})
    }

    @Test
    fun homeDark() = capture(
        "screen_home_dark",
        ThemePreferences(ThemeMode.DARK, dynamicColor = false),
    ) {
        HomeScreen(state = DemoScreenshotFixtures.homeState(), onOpen = {})
    }

    @Test
    fun noipaHub() = capture("screen_noipa_hub") {
        NoipaScreen(state = DemoScreenshotFixtures.noipaState(tab = NoipaTab.TODAY), onEvent = {})
    }

    @Test
    fun noipaPayments() = capture("screen_noipa_payments") {
        NoipaScreen(state = DemoScreenshotFixtures.noipaState(section = NoipaSection.PAYMENTS), onEvent = {})
    }

    @Test
    fun bilancioToday() = capture("screen_bilancio_today") {
        BudgetScreen(state = DemoScreenshotFixtures.budgetState(BudgetTab.TODAY), onEvent = {})
    }

    @Test
    fun bilancioWealth() = capture("screen_bilancio_wealth") {
        BudgetScreen(state = DemoScreenshotFixtures.budgetState(BudgetTab.WEALTH), onEvent = {})
    }

    @Test
    fun bilancioFamilySync() = capture("screen_bilancio_family_sync") {
        BudgetScreen(state = DemoScreenshotFixtures.budgetState(BudgetTab.FAMILY_SYNC), onEvent = {})
    }

    @Test
    fun careerHub() = capture("screen_career") {
        CareerScreen(state = DemoScreenshotFixtures.careerState(), onEvent = {}, absences = {})
    }

    @Test
    fun absencesHub() = capture("screen_absences") {
        AbsencesScreen(state = DemoScreenshotFixtures.absencesState(), onEvent = {})
    }

    @Test
    fun tabletHome() {
        RuntimeEnvironment.setQualifiers("+w1280dp-h800dp")
        capture("screen_tablet_home") {
            HomeScreen(state = DemoScreenshotFixtures.homeState(), onOpen = {})
        }
    }
}
