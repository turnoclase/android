// Test de conexión a los emuladores en builds de debug/test.
// La app under test arranca (sistema de emuladores configurado en App.onCreate)
// y el test demuestra que la build de debug realmente habla con Auth/Functions/Firestore.
package com.jaureguialzo.turnoclase

import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConexionEmuladoresTest {

    // Permiso de red local (Android 17 / SDK 37): la app y el test necesitan
    // conectar a los emuladores en 10.0.2.2. PermisoRedLocalRule lo otorga antes de
    // cualquier @Before/test, con orden menor que la rule del escenario (que lanza la app).
    @get:Rule
    val permissionRule = PermisoRedLocalRule()

    @get:Rule(order = 1)
    val scenarioRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun connectivityToEmulatorProbe() {
        try {
            java.net.Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress("10.0.2.2", 9099), 5000)
            }
            android.util.Log.d("ModoDebug", "TCP 10.0.2.2:9099 OK")
        } catch (e: Exception) {
            android.util.Log.e("ModoDebug", "TCP 10.0.2.2:9099 failed: ${e.message}")
            throw e
        }
    }

    @Test
    fun signInAnonymouslyAgainstEmulator() = runBlocking {
        val result = withTimeout(15_000) {
            FirebaseAuth.getInstance().signInAnonymously().await()
        }
        assertNotNull(result.user)
    }

    @Test
    fun firestoreEmulatorReachable() = runBlocking {
        // Escritura/lectura de prueba contra el emulador de Firestore (sin red real).
        val db = FirebaseFirestore.getInstance()
        val ref = db.collection("alumnos").document("test-probe")
        ref.set(mapOf("nombre" to "test")).await()
        val snap = ref.get().await()
        assertNotNull(snap.get("nombre") as? String)
        ref.delete().await()
        Unit
    }

    @Test
    fun functionsEmulatorReachable() = runBlocking {
        val result = withTimeout(15_000) {
            FirebaseFunctions.getInstance("europe-west1")
                .getHttpsCallable("nuevoCodigo")
                .call()
                .await()
        }
        assertNotNull(result.data)
    }
}
