// Test Compose instrumentado del flujo de capturas (demo) del alumno.
// El modo demo se activa con un argumento de lanzamiento explícito ("demoMode"),
// no por la detección de tests ni por otras pistas.
package com.jaureguialzo.turnoclase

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
            // Pantalla de login (modo demo): el campo aula muestra BE131
            composeRule.onNodeWithTag("campoAula").assertTextEquals("BE131")
            Screengrab.screenshot("01-PantallaLogin")

            composeRule.onNodeWithTag("botonSiguiente").performClick()

            // Pantalla de turno: botón código con el aula actual
            composeRule.onNodeWithTag("botonCodigoAula").assertTextEquals("BE131")

            composeRule.onNodeWithTag("botonActualizar").performClick()
            composeRule.onNodeWithTag("etiquetaMensaje").assertTextEquals("2")
            Screengrab.screenshot("02-Faltan2")

            composeRule.onNodeWithTag("botonActualizar").performClick()
            composeRule.onNodeWithTag("etiquetaMensaje").assertTextEquals("1")
            Screengrab.screenshot("03-Faltan1")

            composeRule.onNodeWithTag("botonActualizar").performClick()
            composeRule.onNodeWithTag("etiquetaMensaje").assertIsDisplayed()
            Screengrab.screenshot("04-EsTuTurno")

            composeRule.onNodeWithTag("botonActualizar").performClick()
            composeRule.onNodeWithTag("etiquetaMensaje").assertIsDisplayed()
            Screengrab.screenshot("05-Terminado")
        } finally {
            CleanStatusBar.disable()
        }
    }
}
