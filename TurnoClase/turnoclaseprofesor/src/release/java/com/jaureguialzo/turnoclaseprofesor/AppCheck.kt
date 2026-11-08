package com.jaureguialzo.turnoclaseprofesor

import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Variante release: Play Integrity como proveedor de App Check.
 */
fun installAppCheckProviderFactory(appCheck: FirebaseAppCheck) {
    appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
}
