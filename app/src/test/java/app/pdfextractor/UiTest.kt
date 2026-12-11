package app.pdfextractor

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Oberflächentests mit Robolectric: Startsprache, Sprachwahl, Einstellungen, Rechts-nach-links. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun clean() {
        ctx.getSharedPreferences("settings", 0).edit().clear().commit()
    }

    private fun launch() = ActivityScenario.launch(MainActivity::class.java)

    @Test fun firstStartMatchesEdition() {
        launch().use {
            if (BuildConfig.FIRST_RUN_LANGUAGE_PICKER) {
                // GitHub-Ausgabe: Englisch + Sprachwahl
                compose.onNodeWithText("Choose the app language").assertIsDisplayed()
                compose.onNodeWithText("Deutsch").performScrollTo().performClick()
                compose.onNodeWithText("Continue").performScrollTo().performClick()
                compose.waitForIdle()
                assertEquals("de", ctx.getSharedPreferences("settings", 0).getString("lang", null))
                // nach dem Neuaufbau: deutsche Oberfläche
                compose.onNodeWithText("PDF öffnen").assertIsDisplayed()
            } else {
                // Private Ausgabe: direkt Deutsch, keine Sprachwahl
                compose.onNodeWithText("PDF öffnen").assertIsDisplayed()
                compose.onNodeWithText("Zurücksetzen").assertIsDisplayed()
                compose.onNodeWithText("Beenden").assertIsDisplayed()
            }
        }
    }

    @Test fun languageListCollapsedThenExpands() {
        ctx.getSharedPreferences("settings", 0).edit().putString("lang", "en").putBoolean("lang_chosen", true).commit()
        launch().use {
            compose.onNodeWithText("Open PDF").assertIsDisplayed()
            compose.onNodeWithContentDescription("Menu").performClick()
            compose.onNodeWithText("Settings").performClick()
            compose.onNodeWithText("Language").assertIsDisplayed()
            // eingeklappt: nur die aktuelle Sprache sichtbar, nicht die anderen
            assertEquals(0, compose.onAllNodesWithText("Русский").fetchSemanticsNodes().size)
            compose.onNodeWithText("Language").performClick()
            compose.onNodeWithText("Русский").assertExists()
            compose.onNodeWithText("اردو").assertExists()
            // Debug-Protokoll-Einstellungen vorhanden
            compose.onNodeWithText("Log permanently").assertExists()
            compose.onNodeWithText("Activate now (until the app is closed)").assertExists()
        }
    }

    @Test fun arabicIsRightToLeft() {
        ctx.getSharedPreferences("settings", 0).edit().putString("lang", "ar").putBoolean("lang_chosen", true).commit()
        launch().use { sc ->
            compose.onNodeWithText("فتح PDF").assertIsDisplayed()
            sc.onActivity { a ->
                assertEquals(android.view.View.LAYOUT_DIRECTION_RTL, a.resources.configuration.layoutDirection)
            }
        }
    }

    @Test fun allElevenLanguagesHaveTexts() {
        val expected = mapOf(
            "de" to "Zurücksetzen", "en" to "Reset", "zh" to "重置", "hi" to "रीसेट करें", "es" to "Restablecer",
            "fr" to "Réinitialiser", "ar" to "إعادة ضبط", "bn" to "রিসেট", "pt" to "Redefinir", "ru" to "Сбросить", "ur" to "ری سیٹ کریں"
        )
        for ((code, text) in expected) {
            ctx.getSharedPreferences("settings", 0).edit().putString("lang", code).commit()
            assertEquals(code, text, app.pdfextractor.util.Lang.wrap(ctx).getString(R.string.reset))
        }
    }
}
