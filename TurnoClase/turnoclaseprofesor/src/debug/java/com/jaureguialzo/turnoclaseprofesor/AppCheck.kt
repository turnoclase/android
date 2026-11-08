package com.jaureguialzo.turnoclaseprofesor

import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Variante debug: proveedor de depuración de App Check (no requiere Play Integrity).
 */
fun installAppCheckProviderFactory(appCheck: FirebaseAppCheck) {
    appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
