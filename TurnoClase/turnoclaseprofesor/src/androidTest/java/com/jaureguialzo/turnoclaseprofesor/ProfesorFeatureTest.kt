// Feature test de UI contra la suite de emuladores de Firebase (profesor, punta a punta).
// La app corre con los emuladores (Auth/Firestore/Functions configurados en App.onCreate)
// y ejercita el flujo completo: crear aula vía Functions -> encolar alumno -> atender.
//
// PRERREQUISITO del emulador: la función `nuevoCodigo` crea `total/aulas` si no existe,
// así que no hace falta sembrar el contador. Las reglas del emulador (copias de las de
// producción) exigen token de autenticación, así que el test crea su propia sesión
// anónima para sembrar datos (alumno, cola) y leer el aula creada.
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
import com.google.firebase.auth.FirebaseAuth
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

    // Sesión anónima del test (las reglas del emulador rechazan escrituras sin autenticar)
    private var seedUid: String = ""

    init {
        // La rule lanza la app antes de @Before y de la clase; limpiar primero las
        // preferencias del paquete para arrancar limpio.
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        limpiarPreferenciasApp(contexto)
    }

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
    fun flujoProfesorPuntaAPunto() {
        runBlocking {
            val contexto = ApplicationProvider.getApplicationContext<Context>()

            // 1. Sesión anónima del test (los alumnos/colas se escriben autenticados)
            val options = com.google.firebase.FirebaseOptions.fromResource(contexto)
            checkNotNull(options) { "No se pudo leer google-services.json" }
            val seedApp = FirebaseApp.initializeApp(contexto, options, "seed")
            val seedAuth = FirebaseAuth.getInstance(seedApp)
            val seedDb = FirebaseFirestore.getInstance(seedApp)
            seedDb.useEmulator("10.0.2.2", 8080)
            val usuario = seedAuth.signInAnonymously().await().user
            checkNotNull(usuario) { "No se pudo crear la sesión anónima del test" }
            seedUid = usuario.uid

            withTimeout(120_000) {
                // 2. La app crea el aula vía Functions: el botón de código muestra un código de 5 letras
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

                // 3. Localiza el aula creada y siembra un alumno en su cola
                val aulasSnap = seedDb.collectionGroup("aulas")
                    .whereEqualTo("codigo", codigoAula).get().await()
                check(!aulasSnap.documents.isEmpty()) { "Aula $codigoAula no encontrada" }
                val aulaRef = aulasSnap.documents[0].reference

                seedDb.collection("alumnos").document(seedUid)
                    .set(mapOf("nombre" to "Ana")).await()

                val colaRef = aulaRef.collection("cola").document("cola-1")
                colaRef.set(
                    mapOf(
                        "alumno" to seedUid,
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                ).await()

                // 4. La UI muestra 1 alumno en la cola y su nombre
                composeRule.waitUntil("alumno en cola", 30_000) {
                    runCatching {
                        composeRule.onNodeWithTag("etiquetaNombre").fetchSemanticsNode().config
                        true
                    }.getOrDefault(false)
                }
                composeRule.onNodeWithTag("botonEnCola").assertTextEquals("1")
                composeRule.onNodeWithTag("etiquetaNombre").assertTextEquals("Ana")

                // 5. Pulsa "Siguiente": atiende al alumno y la cola vuelve a 0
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

                // 6. Verificar que el documento de la cola se eliminó en el emulador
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
