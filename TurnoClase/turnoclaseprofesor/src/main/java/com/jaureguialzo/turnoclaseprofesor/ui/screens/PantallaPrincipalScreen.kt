// PantallaPrincipalScreen - equivalente a PantallaPrincipal en ContentView.swift de iOS TurnoClaseProfesor
package com.jaureguialzo.turnoclaseprofesor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jaureguialzo.turnoclaseprofesor.R
import com.jaureguialzo.turnoclaseprofesor.ModoDemo
import com.jaureguialzo.turnoclaseprofesor.ui.components.AnimacionPuntos
import com.jaureguialzo.turnoclaseprofesor.ui.components.BotonCircular
import com.jaureguialzo.turnoclaseprofesor.ui.components.BotonCircularIcono
import com.jaureguialzo.turnoclaseprofesor.ui.components.ColaPanel
import com.jaureguialzo.turnoclaseprofesor.ui.components.modoPantallaDividida
import com.jaureguialzo.turnoclaseprofesor.ui.components.posEnBorde
import com.jaureguialzo.turnoclaseprofesor.ui.components.recordarGeometricoCirculo
import com.jaureguialzo.turnoclaseprofesor.ui.theme.Amarillo
import com.jaureguialzo.turnoclaseprofesor.ui.theme.Azul
import com.jaureguialzo.turnoclaseprofesor.ui.theme.Gris
import com.jaureguialzo.turnoclaseprofesor.ui.theme.Rojo
import com.jaureguialzo.turnoclaseprofesor.viewmodel.AulaViewModel
import kotlin.math.roundToInt

@Composable
fun PantallaPrincipalScreen(
    vm: AulaViewModel,
    onMostrarMenu: () -> Unit,
    onMostrarCola: () -> Unit
) {
    val density = LocalDensity.current
    var swipeAcumulado by remember { mutableFloatStateOf(0f) }

    // Modo dividido: círculo en la mitad derecha + panel izquierdo
    val modoDividido = modoPantallaDividida()

    // En modo dividido la cola ya se ve en el panel izquierdo (sin bottom sheet)
    val onMostrarColaReal = if (modoDividido) ({}) else onMostrarCola

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Área segura: contenido no invade las barras del sistema ni el recorte de pantalla
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                // Ancho y alto del área segura (todo el contenido se dibuja dentro)
                val w = constraints.maxWidth
                val h = constraints.maxHeight

            // Pane del círculo: mitad derecha en modo dividido, toda la pantalla en pantalla completa
            val mitad = w / 2
            val paneOriginX = if (modoDividido) mitad else 0
            val paneWidth = if (modoDividido) mitad else w
            val paneHeight = h

            // Tamaños del panel en dp (mitad y h están en píxeles)
            val mitadDp = with(density) { mitad.toDp() }
            val hDp = with(density) { h.toDp() }

                val layout = recordarGeometricoCirculo(paneWidth, paneHeight)

                val centroXPx = paneOriginX + layout.centroXPx
                val centroYPx = layout.centroYPx
                val radioPx = layout.radioPx
                val tamanyoCirculoDp = layout.tamanyoCirculoDp
                val tamanyoBotonDp = layout.tamanyoBotonDp
                val botonMitad = layout.botonMitadPx

                // Panel izquierdo (modo dividido): cola de espera
                if (modoDividido) {
                    ColaPanel(
                        vm = vm,
                        modifier = Modifier.size(mitadDp, hDp)
                    )
                    // Divisor centrado en la bisagra
                    Box(
                        modifier = Modifier
                            .size(1.dp, hDp)
                            .absoluteOffset { IntOffset(mitad, 0) }
                            .background(Color.Gray.copy(alpha = 0.25f))
                    )
                }

                // Círculo amarillo principal con gesto de swipe
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(tamanyoCirculoDp)
                        .absoluteOffset {
                            IntOffset(
                                (centroXPx - radioPx).roundToInt(),
                                (centroYPx - radioPx).roundToInt()
                            )
                        }
                        .clip(CircleShape)
                        .background(Amarillo)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = { swipeAcumulado = 0f },
                                onDragCancel = { swipeAcumulado = 0f }
                            ) { _, dragAmount ->
                                swipeAcumulado += dragAmount
                                if (swipeAcumulado < -80f) {
                                    swipeAcumulado = 0f; vm.aulaSiguiente()
                                } else if (swipeAcumulado > 80f) {
                                    swipeAcumulado = 0f; vm.aulaAnterior()
                                }
                            }
                        }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.persona),
                        contentDescription = null,
                        tint = Color.Black.copy(alpha = 0.025f),
                        modifier = Modifier.size(tamanyoCirculoDp * 0.60f)
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(tamanyoCirculoDp - 32.dp)
                    ) {
                        when {
                            vm.cargando -> AnimacionPuntos(color = Color.Black, tamanyo = 10.dp)
                            vm.errorRed -> Text(
                                text = stringResource(R.string.error_no_network),
                                fontSize = 22.sp, textAlign = TextAlign.Center, color = Color.Black,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )

                            else -> Text(
                                text = vm.nombreAlumno,
                                textAlign = TextAlign.Center,
                                color = Color.Black,
                                maxLines = 1,
                                autoSize = TextAutoSize.StepBased(
                                    minFontSize = 14.sp,
                                    maxFontSize = 51.sp
                                ),
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .fillMaxWidth()
                                    .testTag("etiquetaNombre")
                            )
                        }
                    }
                }

                // Botón código (gris, -60°)
                val (bxN60, byN60) = posEnBorde(-60.0, centroXPx, centroYPx, radioPx)
                BotonCircular(
                    titulo = vm.codigoAula,
                    colorFondo = Gris, colorTexto = Color.Black, tamanyo = tamanyoBotonDp,
                    modifier = Modifier.absoluteOffset {
                        IntOffset(
                            bxN60 - botonMitad,
                            byN60 - botonMitad
                        )
                    },
                    onClick = { vm.feedbackTactilLigero(); onMostrarMenu() },
                    testTag = "botonCodigoAula"
                )

                // Botón cola (rojo, 30°)
                val (bx30, by30) = posEnBorde(30.0, centroXPx, centroYPx, radioPx)
                BotonCircular(
                    titulo = "${vm.enCola}",
                    colorFondo = Rojo, colorTexto = Color.White, tamanyo = tamanyoBotonDp,
                    modifier = Modifier.absoluteOffset {
                        IntOffset(
                            bx30 - botonMitad,
                            by30 - botonMitad
                        )
                    },
                    onClick = {
                        vm.feedbackTactilLigero()
                        if (ModoDemo.activo) vm.mostrarSiguiente(avanzarCola = true)
                        else onMostrarColaReal()
                    },
                    testTag = "botonEnCola"
                )

                // Botón siguiente/recargar (azul, 150°)
                val (bx150, by150) = posEnBorde(150.0, centroXPx, centroYPx, radioPx)
                if (vm.errorRed) {
                    BotonCircularIcono(
                        painter = painterResource(R.drawable.boton_actualizar),
                        colorFondo = Azul,
                        colorIcono = Color.White,
                        tamanyo = tamanyoBotonDp,
                        tamanyoIcono = 72.dp,
                        modifier = Modifier.absoluteOffset {
                            IntOffset(
                                bx150 - botonMitad,
                                by150 - botonMitad
                            )
                        },
                        onClick = { vm.feedbackTactilLigero(); vm.reintentar() },
                        testTag = "botonSiguiente"
                    )
                } else {
                    BotonCircularIcono(
                        painter = painterResource(R.drawable.boton_siguiente),
                        colorFondo = Azul,
                        colorIcono = Color.White,
                        tamanyo = tamanyoBotonDp,
                        tamanyoIcono = 72.dp,
                        modifier = Modifier.absoluteOffset {
                            IntOffset(
                                bx150 - botonMitad,
                                by150 - botonMitad
                            )
                        },
                        onClick = { vm.feedbackTactilLigero(); vm.mostrarSiguiente(avanzarCola = true) },
                        testTag = "botonSiguiente"
                    )
                }

                // PageControl / indicador (bajo el círculo)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset(
                                (centroXPx - with(density) { 120.dp.toPx() }).roundToInt(),
                                (centroYPx + radioPx + with(density) { 28.dp.toPx() }).roundToInt()
                            )
                        }
                        .width(240.dp)
                        .height(26.dp)
                ) {
                    when {
                        vm.mostrarIndicador -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp), strokeWidth = 2.dp
                        )

                        vm.numAulas > 1 && !vm.invitado -> PageControl(
                            currentPage = vm.aulaActual, totalPages = vm.numAulas
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PageControl(currentPage: Int, totalPages: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalPages) { i ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        if (i == currentPage) Color.Gray.copy(0.6f) else Color.Gray.copy(0.25f)
                    )
            )
        }
    }
}
