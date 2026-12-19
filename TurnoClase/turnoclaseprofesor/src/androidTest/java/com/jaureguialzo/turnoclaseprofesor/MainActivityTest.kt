// Test Compose instrumentado del flujo de capturas (demo) del profesor.
// El modo demo se activa con un argumento de lanzamiento explícito ("demoMode"),
// no por la detección de tests ni por otras pistas.
package com.jaureguialzo.turnoclaseprofesor

import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.AndroidComposeTestRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tools.fastlane.screengrab.Screengrab
import tools.fastlane.screengrab.UiAutomatorScreenshotStrategy
import tools.fastlane.screengrab.cleanstatusbar.CleanStatusBar

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class MainActivityTest {

    @get:Rule
    val composeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>(
        activityRule = ActivityScenarioRule(
            Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
                .putExtra("demoMode", true)
        ),
        activityProvider = { rule ->
            var activity: MainActivity? = null
            rule.getScenario().onActivity { activity = it }
            checkNotNull(activity) { "Activity was not set in the ActivityScenarioRule!" }
        }
    )

    @Test
    fun mainActivityTest() {
        CleanStatusBar.enableWithDefaults()
        Screengrab.setDefaultScreenshotStrategy(UiAutomatorScreenshotStrategy())

        try {
            // Pantalla principal (modo demo): código de aula y cola visibles
            composeRule.onNodeWithTag("botonCodigoAula").assertTextEquals("BE131")
            composeRule.onNodeWithTag("botonEnCola").assertTextEquals("0")
            Screengrab.screenshot("00-NuevaAula")

            composeRule.onNodeWithTag("botonEnCola").performClick()
            composeRule.onNodeWithTag("botonEnCola").assertTextEquals("2")
            Screengrab.screenshot("01-Quedan2")

            composeRule.onNodeWithTag("botonEnCola").performClick()
            composeRule.onNodeWithTag("botonEnCola").assertTextEquals("1")
            Screengrab.screenshot("02-Quedan1")

            composeRule.onNodeWithTag("botonEnCola").performClick()
            composeRule.onNodeWithTag("botonEnCola").assertTextEquals("0")
            Screengrab.screenshot("03-Quedan0")

            composeRule.onNodeWithTag("botonEnCola").performClick()
            composeRule.onNodeWithTag("botonEnCola").assertTextEquals("0")
            Screengrab.screenshot("04-Terminado")

            composeRule.onNodeWithTag("botonCodigoAula").performClick()
            composeRule.onNodeWithTag("etiquetaNombre").assertIsDisplayed()
            Screengrab.screenshot("05-Menu")
        } finally {
            CleanStatusBar.disable()
        }
    }
}
