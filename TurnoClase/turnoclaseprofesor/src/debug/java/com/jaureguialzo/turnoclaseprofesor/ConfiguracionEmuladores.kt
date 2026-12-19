// Configuración de emuladores para builds de debug/test.
// Auth (9099), Firestore (8080) y Functions (5001) en 127.0.0.1 (el host simula el acceso vía 10.0.2.2).
package com.jaureguialzo.turnoclaseprofesor

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

fun configurarEmuladores() {
    val host = "10.0.2.2" // Emulador de Android → host de la máquina
    FirebaseAuth.getInstance().useEmulator(host, 9099)
    FirebaseFirestore.getInstance().useEmulator(host, 8080)
    FirebaseFunctions.getInstance("europe-west1").useEmulator(host, 5001)
}
