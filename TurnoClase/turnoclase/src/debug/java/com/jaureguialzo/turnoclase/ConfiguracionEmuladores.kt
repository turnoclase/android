// Configuración de emuladores para builds de debug/test.
// Auth (9099) y Firestore (8080) en 127.0.0.1 (el host simula el acceso vía 10.0.2.2).
package com.jaureguialzo.turnoclase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

fun configurarEmuladores() {
    android.util.Log.d("ModoDebug", "Configurando emuladores 10.0.2.2 (auth 9099, firestore 8080)")
    val host = "10.0.2.2" // Emulador de Android → host de la máquina
    FirebaseAuth.getInstance().useEmulator(host, 9099)
    FirebaseFirestore.getInstance().useEmulator(host, 8080)
}
