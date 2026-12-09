// ModoDividido - detección del modo de pantalla dividida
// (círculo centrado en la mitad derecha + panel a la izquierda)
//
// Heurística local: landscape y ancho de pantalla >= 600dp.
// (La detección por clases de ventana con androidx.window se descarta a favor de
// esta heurística: sin dependencia extra y compatible con minSdk 24.)
package com.jaureguialzo.turnoclase.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

@Composable
fun modoPantallaDividida(): Boolean {
    val config = LocalConfiguration.current
    return config.screenWidthDp >= 600 && config.screenWidthDp >= config.screenHeightDp
}
