// Test unitario offline de calcularGeometricoCirculo (sin red ni emulación de Android).
package com.jaureguialzo.turnoclaseprofesor.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometriaCirculoTest {

    private val densidad = 2.0f // px por dp

    @Test
    fun `caso vertical usa offset vertical y tamano correcto`() {
        val layout = calcularGeometricoCirculo(800, 1400, densidad)
        // dimMin = 800; tamanoMaximo = 800 - 80*2 = 640; tamano = min(800*0.7=560, 640) = 560
        assertEquals(560f, layout.radioPx * 2, 0.001f)
        // centro = (w/2 + 8*2, h/2 - 30*2)
        assertEquals(400f + 16f, layout.centroXPx, 0.001f)
        assertEquals(700f - 60f, layout.centroYPx, 0.001f)
        // botón 72dp
        assertEquals(72f, layout.tamanyoBotonDp.value, 0.001f)
        assertEquals(72, layout.botonMitadPx)
    }

    @Test
    fun `caso horizontal usa offset horizontal`() {
        val layout = calcularGeometricoCirculo(1400, 800, densidad)
        // dimMin = 800 → tamano = 560 (igual que en el caso vertical)
        assertEquals(560f, layout.radioPx * 2, 0.001f)
        // centro = (w/2 + 8*2, h/2 - 20*2)
        assertEquals(700f + 16f, layout.centroXPx, 0.001f)
        assertEquals(400f - 40f, layout.centroYPx, 0.001f)
    }

    @Test
    fun `offset optico explicito tiene prioridad sobre la orientacion`() {
        val layout = calcularGeometricoCirculo(800, 1400, densidad, offsetOpticoDp = Pair(1f, 2f))
        // centro = (w/2 + 1*2, h/2 + 2*2)
        assertEquals(400f + 2f, layout.centroXPx, 0.001f)
        assertEquals(700f + 4f, layout.centroYPx, 0.001f)
    }

    @Test
    fun `tamano minimo exigido por el margen de botones`() {
        // pane 200x200: dimMin = 200; tamanoMaximo = 200 - 160 = 40; tamano = min(140, 40) = 40
        val layout = calcularGeometricoCirculo(200, 200, densidad)
        assertEquals(40f, layout.radioPx * 2, 0.001f)
    }

    @Test
    fun `tamano nunca es negativo`() {
        // pane 100x100: dimMin = 100; tamanoMaximo = 100 - 160 = -60; tamano = max(0, min(70, -60)) = 0
        val layout = calcularGeometricoCirculo(100, 100, densidad)
        assertEquals(0f, layout.radioPx, 0.001f)
        assertTrue(layout.tamanyoCirculoDp.value >= 0f)
    }
}
