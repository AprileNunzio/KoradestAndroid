package com.nunziotech.koradest.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.AppCard
import com.nunziotech.koradest.core.designsystem.component.ErrorState
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.component.LabeledProgress
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.theme.KoradestTheme
import com.nunziotech.koradest.core.designsystem.theme.ThemePreferences
import com.nunziotech.koradest.core.model.MovementType
import org.junit.Assert.assertEquals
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
@Config(sdk = [36], qualifiers = "it-w412dp-h900dp-xxhdpi")
class ComponentsTest {

    @get:Rule
    val rule = createComposeRule()

    private val brand = ThemePreferences(dynamicColor = false)

    private fun hasHeading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun screenTitleAndSectionHeadersAreHeadings() {
        rule.setContent { KoradestTheme(brand) { Showcase() } }
        rule.onNode(hasText(ShowcaseTags.Title) and hasHeading()).assertIsDisplayed()
        rule.onNode(hasText("Panoramica") and hasHeading()).assertIsDisplayed()
    }

    @Test
    fun interactiveElementsMeetMinimumTouchTarget() {
        rule.setContent { KoradestTheme(brand) { Showcase() } }
        rule.onNodeWithContentDescription("Indietro").assertTouchHeightIsEqualTo(48.dp).assertTouchWidthIsEqualTo(48.dp)
        rule.onNodeWithText("Impostazioni").assertHasClickAction().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun amountsAreNotConveyedByColorAlone() {
        rule.setContent {
            KoradestTheme(brand) {
                Column {
                    AmountText(cents = 150_000, type = MovementType.INCOME)
                    AmountText(cents = 4_550, type = MovementType.EXPENSE)
                }
            }
        }
        rule.onNode(hasContentDescription("Entrata di 1.500,00 euro", substring = false)).assertIsDisplayed()
        rule.onNode(hasContentDescription("Uscita di 45,50 euro", substring = false)).assertIsDisplayed()
    }

    @Test
    fun kpiCardIsAnnouncedAsSingleItem() {
        rule.setContent { KoradestTheme(brand) { KpiCard("Netto", "1.500,00 €", supporting = "Il 23") } }
        rule.onNode(hasContentDescription("Netto: 1.500,00 €. Il 23")).assertIsDisplayed()
    }

    @Test
    fun progressExposesSpokenPercentage() {
        rule.setContent { KoradestTheme(brand) { LabeledProgress("Comporto", "27 giorni", 0.05f) } }
        rule.onNode(hasContentDescription("Comporto: 27 giorni, 5%")).assertIsDisplayed()
    }

    @Test
    fun invalidFieldExposesErrorSemantics() {
        rule.setContent {
            KoradestTheme(brand) { KoradestTextField(value = "x", onValueChange = {}, label = "Importo", errorMessage = "Non valido") }
        }
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)).assertIsDisplayed()
        rule.onNodeWithText("Non valido").assertIsDisplayed()
    }

    @Test
    fun errorStateOffersRetry() {
        var retried = false
        rule.setContent { KoradestTheme(brand) { ErrorState(message = "Rete assente", onRetry = { retried = true }) } }
        rule.onNodeWithText("Riprova").assertTouchHeightIsEqualTo(48.dp).performClick()
        assertTrue(retried)
    }

    @Test
    fun loadingStateIsAnnounced() {
        rule.setContent { KoradestTheme(brand) { LoadingState() } }
        rule.onNode(hasContentDescription("Caricamento in corso")).assertIsDisplayed()
    }

    @Test
    fun navigationMarksSelectedDestination() {
        rule.setContent { KoradestTheme(brand) { Showcase(selectedKey = "budget") } }
        rule.onNode(hasText("Bilancio") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).assertIsSelected()
    }

    @Test
    fun navigationAdaptsToLargeScreens() {
        RuntimeEnvironment.setQualifiers("+w1280dp-h800dp")
        rule.setContent { KoradestTheme(brand) { Showcase() } }
        rule.onNodeWithText("Scuola").assertIsDisplayed()
        rule.onNodeWithText("Netto mensile").assertIsDisplayed()
    }

    @Test
    fun contentDoesNotOverflowAtTwoHundredPercentFontScale() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                KoradestTheme(brand) {
                    Column {
                        SectionHeader("Panoramica generale")
                        KpiCard("Netto mensile", "1.500,00 €", supporting = "Accredito il giorno 23 del mese")
                        AppCard("Certificazione unica", Icons.Filled.School, onClick = {}, subtitle = "Scarica e consulta le CU")
                        AmountText(cents = 123_456, type = MovementType.EXPENSE)
                        Text("Fine")
                    }
                }
            }
        }
        val rootWidth = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
        val clipped = rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { it.config.contains(SemanticsProperties.Text) }
            .filter { it.boundsInRoot.left < -0.5f || it.boundsInRoot.right > rootWidth + 0.5f }
            .map { it.config[SemanticsProperties.Text].joinToString { text -> text.text } }
        assertEquals(clipped.toString(), 0, clipped.size)
    }

    @Test
    fun richComponentsDoNotOverflowAtTwoHundredPercentFontScale() {
        RuntimeEnvironment.setQualifiers("+w360dp-h740dp")
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                KoradestTheme(brand) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        com.nunziotech.koradest.core.designsystem.rich.GroupTitle("Riepilogo mensile", trailing = "1.500,00 €")
                        com.nunziotech.koradest.core.designsystem.rich.SummaryCard(
                            label = "Stipendio netto",
                            value = "1.850,00 €",
                            colors = com.nunziotech.koradest.core.designsystem.rich.Gradients.Ocean,
                            icon = Icons.Filled.School,
                            supporting = "Accredito previsto il 23",
                        )
                        com.nunziotech.koradest.core.designsystem.rich.ListRow(
                            icon = Icons.Filled.School,
                            accent = com.nunziotech.koradest.core.designsystem.rich.Accent.PRIMARY,
                            title = "Cedolino dicembre 2026",
                            subtitle = "Pagato il 15 dic",
                            leading = {
                                com.nunziotech.koradest.core.designsystem.rich.MonthBadge(
                                    month = java.time.YearMonth.of(2026, 12),
                                    colors = com.nunziotech.koradest.core.designsystem.rich.Gradients.Ocean,
                                )
                            },
                            stackTrailingOnLargeFont = true,
                            trailing = { Text("1.850,00 €") },
                        )
                        com.nunziotech.koradest.core.designsystem.rich.StatGrid(
                            listOf(
                                com.nunziotech.koradest.core.designsystem.rich.Stat("Giorni lavorati", "180"),
                                com.nunziotech.koradest.core.designsystem.rich.Stat("Assenze", "12"),
                            ),
                        )
                        com.nunziotech.koradest.core.designsystem.rich.LabelValue("Disponibilità residua", "850,00 €")
                    }
                }
            }
        }
        val rootWidth = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
        val clipped = rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { it.config.contains(SemanticsProperties.Text) }
            .filter { it.boundsInRoot.left < -0.5f || it.boundsInRoot.right > rootWidth + 0.5f }
            .map { it.config[SemanticsProperties.Text].joinToString { text -> text.text } }
        assertEquals(clipped.toString(), 0, clipped.size)
    }
}
