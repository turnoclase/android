// Feature test de UI contra la suite de emuladores de Firebase (alumno, punta a punta).
// La app corre con los emuladores (Auth/Firestore/Functions configurados en App.onCreate)
// y ejercita el flujo completo: entrar al aula -> mostrar el turno -> ser atendido.
//
// Las reglas del emulador (copias de las de producción) rechazan escrituras sin
// autenticación, así que el test crea su propia sesión anónima y siembra el aula
// como su propietaria (el alumno la lee por código, que sí está permitido).
package com.jaureguialzo.turnoclase

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.AndroidComposeTestRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class AlumnoFeatureTest {

    private val packageName = "com.jaureguialzo.turnoclase"
    private val aulaCodigo = "BPQR3"

    // Permiso de red local (Android 17 / SDK 37): la app y el test necesitan
    // conectar a los emuladores en 10.0.2.2. PermisoRedLocalRule lo otorga antes de
    // cualquier @Before/test, con orden menor que la rule de composición (que lanza la app).
    @get:Rule
    val permissionRule = PermisoRedLocalRule()

    @get:Rule(order = 1)
    val composeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>(
        activityRule = ActivityScenarioRule(
            Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
        ),
        activityProvider = { rule ->
            var activity: MainActivity? = null
            rule.getScenario().onActivity { activity = it }
            checkNotNull(activity) { "Activity was not set in the ActivityScenarioRule!" }
        }
    )

    @Test
    fun flujoAlumnoPuntaAPunto() {
        runBlocking {
        withTimeout(90_000) {
            // 1. Limpiar las preferencias persistidas (SharedPreferences del paquete)
            limpiarPreferenciasApp()

            // 2. Sesión anónima del test y aula propia con un código único
            val contexto = ApplicationProvider.getApplicationContext<Context>()
            val options = com.google.firebase.FirebaseOptions.fromResource(contexto)
            checkNotNull(options) { "No se pudo leer google-services.json" }
            val seedApp = FirebaseApp.initializeApp(contexto, options, "seed")
            val seedAuth = FirebaseAuth.getInstance(seedApp)
            val seedDb = FirebaseFirestore.getInstance(seedApp)
            seedDb.useEmulator("10.0.2.2", 8080)
            val usuario = seedAuth.signInAnonymously().await().user
            checkNotNull(usuario) { "No se pudo crear la sesión anónima del test" }
            val seedUid = usuario.uid

            val aulaRef = seedDb.collection("profesores").document(seedUid)
                .collection("aulas").document("aula-test-1")
            aulaRef.set(mapOf("codigo" to aulaCodigo, "espera" to 5, "pin" to "1234")).await()

            // 3. Escribir el código y el nombre, y pulsar "Siguiente"
            composeRule.onNodeWithTag("campoAula").performTextInput(aulaCodigo)
            composeRule.onNodeWithTag("campoNombre").performTextInput("Ana")
            composeRule.onNodeWithTag("botonSiguiente").performClick()

            // 4. La pantalla de turno muestra el código de aula
            composeRule.onNodeWithTag("botonCodigoAula").assertTextEquals(aulaCodigo)

            // 5. El turno se muestra correctamente (etiqueta de mensaje visible)
            composeRule.waitUntil("turno mostrado", 30_000) {
                runCatching {
                    composeRule.onNodeWithTag("etiquetaMensaje").fetchSemanticsNode().config
                    true
                }.getOrDefault(false)
            }

            // 6. El profesor atiende al alumno: borra la cola (efecto de la UI por otra app)
            withTimeout(20_000) {
                val snap = aulaRef.collection("cola").get().await()
                for (doc in snap.documents) doc.reference.delete().await()
            }

            // 7. La app del alumno muestra el estado de fin de turno (botón actualizar visible)
            composeRule.waitUntil("fin de turno", 30_000) {
                runCatching {
                    composeRule.onNodeWithTag("botonActualizar").fetchSemanticsNode().config
                    true
                }.getOrDefault(false)
            }
            composeRule.onNodeWithTag("botonActualizar").assertIsDisplayed()
        }
        }
    }

    private fun limpiarPreferenciasApp() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        val contextApp = contexto.createPackageContext(
            packageName,
            Context.CONTEXT_IGNORE_SECURITY
        )
        contextApp.getSharedPreferences("MisPreferencias", Context.MODE_PRIVATE)
            .edit().clear().apply()
    }
}
