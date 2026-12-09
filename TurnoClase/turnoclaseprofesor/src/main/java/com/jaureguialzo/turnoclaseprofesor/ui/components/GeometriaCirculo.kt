// GeometriaCirculo - geometría del círculo principal y de los botones colgantes
// Réplica de LayoutCirculo.swift de iOS TurnoClaseShared:
// tamaño 0.7 del tamaño mínimo del pane, desplazamiento óptico vertical/horizontal
// (8, -30) / (8, -20) y botones de 72dp (margen 4dp).
package com.jaureguialzo.turnoclaseprofesor.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Geometría del círculo principal (coordenadas del pane, en píxeles). */
data class GeometricoCirculo(
    val tamanyoCirculoDp: Dp,
    val radioPx: Float,
    val centroXPx: Float,
    val centroYPx: Float,
    val tamanyoBotonDp: Dp,
    val botonMitadPx: Int
)

/**
 * Calcula la geometría del círculo para un pane dado en píxeles.
 * Réplica de LayoutCirculo.calcular(pantalla:sizePane:) de iOS.
 */
@Composable
fun recordarGeometricoCirculo(paneWidthPx: Int, paneHeightPx: Int): GeometricoCirculo {
    val density = LocalDensity.current
    val w = paneWidthPx
    val h = paneHeightPx

    val dimMinPx = minOf(w, h)
    val tamanoMaximoPx = dimMinPx - with(density) { 80.dp.toPx() }
    val tamanoPx = maxOf(0f, minOf(dimMinPx * 0.70f, tamanoMaximoPx))
    val radioPx = tamanoPx / 2f

    // Desplazamiento óptico vertical u horizontal (el círculo domina la parte inferior)
    val esVertical = h > w
    val offsetXPx = with(density) { 8.dp.toPx() }
    val offsetYPx = with(density) { if (esVertical) (-30).dp.toPx() else (-20).dp.toPx() }

    val centroXPx = w / 2f + offsetXPx
    val centroYPx = h / 2f + offsetYPx

    val tamanyoBotonDp = 72.dp
    val tamanyoBotonPx = with(density) { tamanyoBotonDp.toPx() }
    val botonMitadPx = (tamanyoBotonPx / 2f).roundToInt()

    return GeometricoCirculo(
        tamanyoCirculoDp = with(density) { tamanoPx.toDp() },
        radioPx = radioPx,
        centroXPx = centroXPx,
        centroYPx = centroYPx,
        tamanyoBotonDp = tamanyoBotonDp,
        botonMitadPx = botonMitadPx
    )
}
