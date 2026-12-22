// TurnoScreen - equivalente a TurnoView.swift de iOS TurnoClase
package com.jaureguialzo.turnoclase.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jaureguialzo.turnoclase.R
import com.jaureguialzo.turnoclase.ui.components.AnimacionPuntos
import com.jaureguialzo.turnoclase.ui.components.BotonCircular
import com.jaureguialzo.turnoclase.ui.components.BotonCircularIcono
import com.jaureguialzo.turnoclase.ui.components.HistoricoPanel
import com.jaureguialzo.turnoclase.ui.components.modoPantallaDividida
import com.jaureguialzo.turnoclase.ui.components.posEnBorde
import com.jaureguialzo.turnoclase.ui.components.recordarGeometricoCirculo
import com.jaureguialzo.turnoclase.ui.theme.Amarillo
import com.jaureguialzo.turnoclase.ui.theme.Azul
import com.jaureguialzo.turnoclase.ui.theme.Gris
import com.jaureguialzo.turnoclase.ui.theme.Rojo
import com.jaureguialzo.turnoclase.viewmodel.ConexionViewModel
import com.jaureguialzo.turnoclase.viewmodel.EstadoTurno
import kotlin.math.roundToInt

@Composable
fun TurnoScreen(vm: ConexionViewModel) {
    val density = LocalDensity.current

    // Modo dividido: círculo en la mitad derecha + panel izquierdo
    val modoDividido = modoPantallaDividida()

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

                // Panel izquierdo (modo dividido): histórico de aulas
                if (modoDividido) {
                    HistoricoPanel(
                        historico = vm.historicoAulas,
                        onSeleccionar = { aula ->
                            vm.cambiarDeAula(aula.codigo)
                        },
                        codigoActual = vm.codigoAulaActual,
                        onEtiquetarActualizar = { id, etiqueta ->
                            vm.actualizarEtiquetaHistorico(id, etiqueta)
                        },
                        onEliminar = { id -> vm.eliminarDeHistorico(id) },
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

                // Círculo gris principal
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
                        .background(Gris)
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
                            vm.mostrarError -> Text(
                                text = mensajeCentro(vm),
                                fontSize = 22.sp, textAlign = TextAlign.Center, color = Color.Black,
                                modifier = Modifier.padding(horizontal = 20.dp).testTag("etiquetaMensaje")
                            )

                            else -> Text(
                                text = mensajeEstado(vm),
                                fontSize = mensajeFontSize(vm).sp,
                                textAlign = TextAlign.Center, color = Color.Black,
                                modifier = Modifier.padding(horizontal = 20.dp).testTag("etiquetaMensaje"),
                                maxLines = 2,
                                lineHeight = (mensajeFontSize(vm) * 1.1f).sp
                            )
                        }
                    }
                }

                // Botón código de aula (amarillo, 30°)
                val (bx30, by30) = posEnBorde(30.0, centroXPx, centroYPx, radioPx)
                BotonCircular(
                    titulo = vm.codigoAulaActual,
                    colorFondo = Amarillo, colorTexto = Color.Black, tamanyo = tamanyoBotonDp,
                    modifier = Modifier.absoluteOffset {
                        IntOffset(
                            bx30 - botonMitad,
                            by30 - botonMitad
                        )
                    },
                    onClick = {},
                    testTag = "botonCodigoAula"
                )

                // Botón cancelar (rojo, -60°)
                val (bxN60, byN60) = posEnBorde(-60.0, centroXPx, centroYPx, radioPx)
                BotonCircularIcono(
                    painter = painterResource(R.drawable.boton_cancelar),
                    colorFondo = Rojo,
                    colorIcono = Color.White,
                    tamanyo = tamanyoBotonDp,
                    tamanyoIcono = 72.dp,
                    modifier = Modifier.absoluteOffset {
                        IntOffset(
                            bxN60 - botonMitad,
                            byN60 - botonMitad
                        )
                    },
                    onClick = { vm.cancelar() },
                    testTag = "botonCancelar"
                )

                // Botón actualizar/cronómetro/recargar (azul, 150°)
                val (bx150, by150) = posEnBorde(150.0, centroXPx, centroYPx, radioPx)
                when {
                    vm.mostrarCronometro -> BotonCircular(
                        titulo = "%02d:%02d".format(vm.minutosRestantes, vm.segundosRestantes),
                        colorFondo = Azul, colorTexto = Color.White, tamanyo = tamanyoBotonDp,
                        fontSize = 15.sp, monoespacio = true,
                        modifier = Modifier.absoluteOffset {
                            IntOffset(
                                bx150 - botonMitad,
                                by150 - botonMitad
                            )
                        },
                        onClick = {}
                    )

                    vm.errorRed -> BotonCircularIcono(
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
                        onClick = { vm.reintentar() }
                    )

                    else -> BotonCircularIcono(
                        painter = painterResource(R.drawable.boton_actualizar),
                        colorFondo = Azul,
                        colorIcono = Color.White,
                        tamanyo = tamanyoBotonDp,
                        tamanyoIcono = 72.dp,
                        enabled = vm.mostrarBotonActualizar,
                        modifier = Modifier
                            .absoluteOffset { IntOffset(bx150 - botonMitad, by150 - botonMitad) }
                            .alpha(if (vm.mostrarBotonActualizar) 1f else 0f),
                        onClick = { vm.actualizar() },
                        testTag = "botonActualizar"
                    )
                }
            }
        }
    }
}

@Composable
private fun mensajeCentro(vm: ConexionViewModel): String =
    if (vm.errorRed) stringResource(R.string.MENSAJE_ERROR_RED)
    else stringResource(R.string.MENSAJE_ERROR)

@Composable
private fun mensajeEstado(vm: ConexionViewModel): String = when (val e = vm.estadoTurno) {
    is EstadoTurno.EnCola -> "${e.posicion}"
    is EstadoTurno.EsTuTurno -> stringResource(R.string.ES_TU_TURNO)
    is EstadoTurno.VolverAEmpezar -> stringResource(R.string.VOLVER_A_EMPEZAR)
    is EstadoTurno.Esperando -> stringResource(R.string.ESPERA)
    is EstadoTurno.Error -> e.mensaje
}

private fun mensajeFontSize(vm: ConexionViewModel): Float =
    if (vm.estadoTurno is EstadoTurno.EnCola) 72f else 28f
