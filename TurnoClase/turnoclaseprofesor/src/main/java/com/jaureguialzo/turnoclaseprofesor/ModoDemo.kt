// Modo demo — flag explícito leído al arrancar la app (argumento de lanzamiento "demoMode").
// Permite generar las capturas de pantalla de Fastlane sin red ni emuladores,
// aislado del flujo auténtico de tests.
package com.jaureguialzo.turnoclaseprofesor

object ModoDemo {
    @Volatile
    var activo: Boolean = false
}
