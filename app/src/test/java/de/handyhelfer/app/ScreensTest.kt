package de.handyhelfer.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import de.handyhelfer.app.model.AppSettings
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.model.GuideStep
import de.handyhelfer.app.ui.screens.GuideEditorScreen
import de.handyhelfer.app.ui.screens.GuideViewerScreen
import de.handyhelfer.app.ui.theme.HandyHelferTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h740dp-xhdpi")
class ScreensTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var opened: String? = null

    private fun showViewer(guide: Guide, fontScale: Float = 1f, settings: AppSettings = AppSettings(doubleTapProtection = false)) {
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                HandyHelferTheme {
                    GuideViewerScreen(
                        guide = guide,
                        settings = settings,
                        isSpeaking = false,
                        resolveImage = { null },
                        onSpeak = { _, _ -> },
                        onStopSpeaking = {},
                        isAppInstalled = { it == "com.whatsapp" },
                        onOpenApp = { opened = it },
                        onCallHelper = {},
                        onClose = {}
                    )
                }
            }
        }
    }

    private fun assertTextFits(text: String) {
        val results = mutableListOf<TextLayoutResult>()
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        val layout = results.single()
        assertTrue(
            "„$text“ ist abgeschnitten",
            layout.multiParagraph.maxIntrinsicWidth <= layout.layoutInput.constraints.maxWidth
        )
        assertEquals("„$text“ bricht um", 1, layout.lineCount)
    }

    private val threeSteps = Guide(
        title = "Test",
        steps = listOf(GuideStep(text = "Eins"), GuideStep(text = "Zwei"), GuideStep(text = "Drei"))
    )

    private fun navigationFitsAt(fontScale: Float) {
        showViewer(threeSteps, fontScale)
        assertTextFits("Zurück")
        assertTextFits("Weiter")
    }

    @Test fun `Navigation passt bei normaler Schrift`() = navigationFitsAt(1f)
    @Test fun `Navigation passt bei 130 Prozent`() = navigationFitsAt(1.3f)
    @Test fun `Navigation passt bei 150 Prozent`() = navigationFitsAt(1.5f)
    @Test fun `Navigation passt bei 200 Prozent`() = navigationFitsAt(2f)

    @Test
    fun `leere Schritte werden uebersprungen`() {
        showViewer(threeSteps.copy(steps = listOf(GuideStep(text = "Eins"), GuideStep(text = " "), GuideStep(text = "Drei"))))
        rule.onNodeWithText("Schritt 1 von 2").assertIsDisplayed()
        rule.onNodeWithText("Weiter").performClick()
        rule.onNodeWithText("Drei").assertIsDisplayed()
    }

    @Test
    fun `Bild-Schritt ohne Text zeigt weder Textfeld noch Vorlesen`() {
        showViewer(threeSteps.copy(steps = listOf(GuideStep(text = "", imageFileName = "x.jpg"))))
        rule.onNodeWithText("Vorlesen lassen").assertDoesNotExist()
    }

    @Test
    fun `App-Knopf oeffnet nur installierte Apps`() {
        showViewer(
            threeSteps.copy(
                steps = listOf(
                    GuideStep(text = "Eins", appPackage = "com.whatsapp", appLabel = "WhatsApp"),
                    GuideStep(text = "Zwei", appPackage = "nicht.da", appLabel = "Fehlt")
                )
            )
        )
        rule.onNodeWithText("WhatsApp öffnen").performClick()
        assertEquals("com.whatsapp", opened)
        rule.onNodeWithText("Weiter").performClick()
        rule.onNodeWithText("Fehlt öffnen").assertDoesNotExist()
    }

    private var saved: Guide? = null
    private var cancelled = false

    private fun showEditor(guide: Guide) {
        rule.setContent {
            HandyHelferTheme {
                GuideEditorScreen(
                    initialGuide = guide,
                    savedGuide = guide,
                    resolveImage = { null },
                    onImportImage = { null },
                    onSave = { saved = it },
                    onEditStep = { _, _ -> },
                    onCancel = { cancelled = true }
                )
            }
        }
    }

    @Test
    fun `ohne Aenderung schliesst der Pfeil sofort`() {
        showEditor(threeSteps)
        rule.onNodeWithContentDescription("Zurück").performClick()
        assertTrue(cancelled)
    }

    @Test
    fun `mit Aenderung fragen Pfeil und Zurueck-Geste nach`() {
        showEditor(threeSteps)
        rule.onNodeWithText("Test").performTextReplacement("Geändert")

        rule.onNodeWithContentDescription("Zurück").performClick()
        rule.onNodeWithText("Änderungen speichern?").assertIsDisplayed()
        assertFalse(cancelled)
        rule.onNodeWithText("Verwerfen").performClick()
        assertTrue(cancelled)
        assertEquals(null, saved)
    }

    @Test
    fun `Zurueck-Geste kann speichern`() {
        showEditor(threeSteps)
        rule.onNodeWithText("Test").performTextReplacement("Geändert")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Änderungen speichern?").assertIsDisplayed()
        rule.runOnIdle { assertEquals(null, saved) }
    }
}
