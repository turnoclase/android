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
 * Cálculo puro de la geometría del círculo (sin dependencia de Compose ni de Density).
 *
 * @param paneWidthPx Ancho del pane en píxeles.
 * @param paneHeightPx Alto del pane en píxeles.
 * @param densidad px por dp (e.g. 2.0 para densidad mdpi).
 * @param offsetOpticoDp Desplazamiento óptico en dp (x, y). Si es null se deriva de la
 *   orientación (vertical: (8, -30); horizontal: (8, -20)).
 */
fun calcularGeometricoCirculo(
    paneWidthPx: Int,
    paneHeightPx: Int,
    densidad: Float,
    offsetOpticoDp: Pair<Float, Float>? = null
): GeometricoCirculo {
    val w = paneWidthPx.toFloat()
    val h = paneHeightPx.toFloat()

    val dimMinPx = minOf(w, h)
    val tamanoMaximoPx = dimMinPx - 80f * densidad
    val tamanoPx = maxOf(0f, minOf(dimMinPx * 0.70f, tamanoMaximoPx))
    val radioPx = tamanoPx / 2f

    // Desplazamiento óptico vertical u horizontal (el círculo domina la parte inferior)
    val esVertical = h > w
    val (offsetXDp, offsetYDp) = offsetOpticoDp ?: if (esVertical) Pair(8f, -30f) else Pair(8f, -20f)
    val offsetXPx = offsetXDp * densidad
    val offsetYPx = offsetYDp * densidad

    val centroXPx = w / 2f + offsetXPx
    val centroYPx = h / 2f + offsetYPx

    val tamanyoBotonDp = 72.dp
    val tamanyoBotonPx = 72f * densidad
    val botonMitadPx = (tamanyoBotonPx / 2f).roundToInt()

    return GeometricoCirculo(
        tamanyoCirculoDp = (tamanoPx / densidad).dp,
        radioPx = radioPx,
        centroXPx = centroXPx,
        centroYPx = centroYPx,
        tamanyoBotonDp = tamanyoBotonDp,
        botonMitadPx = botonMitadPx
    )
}

/**
 * Calcula la geometría del círculo para un pane dado en píxeles.
 * Réplica de LayoutCirculo.calcular(pantalla:sizePane:) de iOS.
 */
@Composable
fun recordarGeometricoCirculo(paneWidthPx: Int, paneHeightPx: Int): GeometricoCirculo {
    val density = LocalDensity.current
    return calcularGeometricoCirculo(paneWidthPx, paneHeightPx, density.density)
}
