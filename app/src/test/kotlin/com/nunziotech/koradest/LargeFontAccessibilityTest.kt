package com.nunziotech.koradest

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.nunziotech.koradest.core.designsystem.theme.KoradestTheme
import com.nunziotech.koradest.core.designsystem.theme.ThemeMode
import com.nunziotech.koradest.core.designsystem.theme.ThemePreferences
import com.nunziotech.koradest.core.domain.calc.Credit
import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.domain.calc.InstallmentStage
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.core.domain.calc.PendingInstallmentSummary
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.feature.home.HomeScreen
import com.nunziotech.koradest.feature.home.HomeUiState
import com.nunziotech.koradest.lock.AuthFailure
import com.nunziotech.koradest.lock.LockScreen
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LargeFontAccessibilityTest {

    @get:Rule
    val rule = createComposeRule()

    private val theme = ThemePreferences(mode = ThemeMode.LIGHT, dynamicColor = false)

    @Test
    fun homeScreenDisplaysAllCardsAndAmountsAtTwoHundredPercentFontScale() {
        RuntimeEnvironment.setQualifiers("+w360dp-h740dp")
        val now = LocalDateTime.of(2026, 12, 16, 9, 0)
        val currentMonth = YearMonth.of(2026, 12)
        val dashboard = Dashboard(
            now = now,
            userName = "Maria Rossi",
            service = null,
            sickLeave = SickLeaveStats(0, 0, 0, 0, 540, 0f, true),
            credits = CreditSchedule(
                next = Credit(
                    month = YearMonth.of(2027, 1),
                    date = LocalDate.of(2027, 1, 23),
                    amountCents = 120_000L,
                    count = 2,
                ),
                last = Credit(
                    month = currentMonth,
                    date = LocalDate.of(2026, 12, 15),
                    amountCents = 150_000L,
                    count = 1,
                ),
                pendingInstallments = listOf(
                    PendingInstallmentSummary(
                        period = YearMonth.of(2026, 11),
                        amountCents = 45_000L,
                        stage = InstallmentStage.SCHOOL_AUTHORIZED,
                        payableOn = null,
                        isArrears = true,
                        rawStatus = "AUTORIZZATO SCUOLA",
                    ),
                ),
            ),
            month = MonthPicture(
                month = currentMonth,
                receivedCents = 150_000L,
                expectedCents = 0L,
                spentCents = 65_000L,
                toPayCents = 0L,
                availableCents = 85_000L,
                dailyCents = 5_312L,
                remainingDays = 16,
                byCategory = emptyMap(),
                byGroup = emptyMap(),
                limits = emptyList(),
            ),
            budgetStarted = true,
            dueSoon = emptyList(),
        )
        val state = HomeUiState.Content(
            dashboard = dashboard,
            expiredDocumentsCount = 1,
            unclassifiedContractsCount = 1,
        )

        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                KoradestTheme(theme) {
                    HomeScreen(state = state, onOpen = {})
                }
            }
        }

        // All three main cards' amounts (entrate, prossima rata, disponibilità reale) must be reachable and visible
        val currentFormatted = com.nunziotech.koradest.core.designsystem.format.MoneyFormatter.format(150_000L)
        val nextFormatted = com.nunziotech.koradest.core.designsystem.format.MoneyFormatter.format(120_000L)
        val availableFormatted = com.nunziotech.koradest.core.designsystem.format.MoneyFormatter.format(85_000L)
        rule.onNode(hasText(currentFormatted, substring = true)).performScrollTo().assertIsDisplayed()
        rule.onNode(hasText(nextFormatted, substring = true)).performScrollTo().assertIsDisplayed()
        rule.onNode(hasText(availableFormatted, substring = true)).performScrollTo().assertIsDisplayed()

        // No text should overflow horizontally outside the 360dp phone width
        val rootWidth = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
        val clipped = rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { it.config.contains(SemanticsProperties.Text) }
            .filter { it.boundsInRoot.left < -0.5f || it.boundsInRoot.right > rootWidth + 0.5f }
            .map { it.config[SemanticsProperties.Text].joinToString { text -> text.text } }
        assertEquals("Clipped texts at 200% fontScale: $clipped", 0, clipped.size)
    }

    @Test
    fun lockScreenUnlockButtonIsReachableAtTwoHundredPercentFontScale() {
        RuntimeEnvironment.setQualifiers("+w360dp-h640dp")
        val unlockLabel = androidx.test.core.app.ApplicationProvider
            .getApplicationContext<android.content.Context>()
            .getString(R.string.lock_screen_unlock)
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                KoradestTheme(theme) {
                    LockScreen(
                        onAuthenticate = {},
                        authFailure = AuthFailure(cancelled = false, message = "Autenticazione non riuscita, riprova."),
                    )
                }
            }
        }
        rule.onNode(hasText(unlockLabel, substring = true)).performScrollTo().assertIsDisplayed()
    }
}
