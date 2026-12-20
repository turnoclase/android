// Feature test de UI contra la suite de emuladores de Firebase (profesor, punta a punta).
// La app corre con los emuladores (Auth/Firestore/Functions configurados en App.onCreate)
// y ejercita el flujo completo: crear aula vía Functions -> encolar alumno -> atender.
//
// PRERREQUISITO del emulador (simulado aquí porque la rule lanza la app antes de cualquier
// @Before): el backend SHALL exponer el documento `total/aulas` con el campo `contador`
// (ver spec modelo-de-datos). En un emulador fresco ese documento no existe y la función
// `nuevoCodigo` devuelve `{ codigo: "?" }` (comportamiento por diseño, ver spec
// generacion-de-codigos). Para probar el flujo real de creación se siembra el documento
// con `contador = 0` en el constructor, antes de que la actividad arranque.
package com.jaureguialzo.turnoclaseprofesor

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.AndroidComposeTestRule
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.semantics.SemanticsProperties
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class ProfesorFeatureTest {

    private val packageName = "com.jaureguialzo.turnoclaseprofesor"

    init {
        // Inicializar y configurar los emuladores antes de que la app arranque
        // (la rule lanza la app en before(), antes de @Before y de la clase).
        // Usa una instancia nombrada independiente ("seed") para no interferir
        // con la instancia por defecto de la app, que solo puede reconfigurarse
        // (setEmulator/setFirestoreSettings) antes de ser usada.
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        val options = com.google.firebase.FirebaseOptions.fromResource(contexto)
        requireNotNull(options) { "No se pudo leer google-services.json" }
        val seedApp = FirebaseApp.initializeApp(contexto, options, "seed")

        limpiarPreferenciasApp(contexto)

        // Sembrar el contador global de aulas (el backend mantiene este documento)
        val seedDb = FirebaseFirestore.getInstance(seedApp)
        seedDb.useEmulator("10.0.2.2", 8080)
        runBlocking {
            seedDb.collection("total").document("aulas")
                .set(mapOf("contador" to 0)).await()
        }
    }

    @get:Rule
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
    fun flujoProfesorPuntaAPunto() {
        runBlocking {
            withTimeout(120_000) {
                // 1. La app crea el aula vía Functions: el botón de código muestra un código de 5 letras
                composeRule.waitUntil("aula creada", 90_000) {
                    runCatching {
                        val texto = composeRule.onNodeWithTag("botonCodigoAula")
                            .fetchSemanticsNode().config[SemanticsProperties.Text]
                            .firstOrNull()?.text ?: ""
                        texto.length == 5
                    }.getOrDefault(false)
                }
                val codigoAula = composeRule.onNodeWithTag("botonCodigoAula")
                    .fetchSemanticsNode().config[SemanticsProperties.Text]
                    .firstOrNull()?.text ?: ""

                // 2. Localiza el aula creada y siembra un alumno en su cola
                val db = FirebaseFirestore.getInstance()
                val aulasSnap = db.collectionGroup("aulas")
                    .whereEqualTo("codigo", codigoAula).get().await()
                check(!aulasSnap.documents.isEmpty()) { "Aula $codigoAula no encontrada" }
                val aulaRef = aulasSnap.documents[0].reference

                db.collection("alumnos").document("test-alumno-1")
                    .set(mapOf("nombre" to "Ana")).await()

                val colaRef = aulaRef.collection("cola").document("cola-1")
                colaRef.set(
                    mapOf(
                        "alumno" to "test-alumno-1",
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                ).await()

                // 3. La UI muestra 1 alumno en la cola y su nombre
                composeRule.waitUntil("alumno en cola", 30_000) {
                    runCatching {
                        composeRule.onNodeWithTag("etiquetaNombre").fetchSemanticsNode().config
                        true
                    }.getOrDefault(false)
                }
                composeRule.onNodeWithTag("botonEnCola").assertTextEquals("1")
                composeRule.onNodeWithTag("etiquetaNombre").assertTextEquals("Ana")

                // 4. Pulsa "Siguiente": atiende al alumno y la cola vuelve a 0
                composeRule.onNodeWithTag("botonSiguiente").performClick()
                composeRule.waitUntil("cola vaciada", 30_000) {
                    runCatching {
                        val texto = composeRule.onNodeWithTag("botonEnCola")
                            .fetchSemanticsNode().config[SemanticsProperties.Text]
                            .firstOrNull()?.text ?: ""
                        texto == "0"
                    }.getOrDefault(false)
                }
                composeRule.onNodeWithTag("botonEnCola").assertTextEquals("0")

                // 5. Verificar que el documento de la cola se eliminó en el emulador
                withTimeout(10_000) {
                    val snap = colaRef.get().await()
                    assertFalse(snap.exists())
                }
            }
        }
    }

    private fun limpiarPreferenciasApp(contexto: Context) {
        val contextApp = contexto.createPackageContext(
            packageName,
            Context.CONTEXT_IGNORE_SECURITY
        )
        contextApp.getSharedPreferences("MisPreferencias", Context.MODE_PRIVATE)
            .edit().clear().apply()
    }
}
