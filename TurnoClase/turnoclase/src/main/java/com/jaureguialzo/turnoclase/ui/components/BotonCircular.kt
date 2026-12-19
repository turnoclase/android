// Componentes de UI reutilizables - equivalente a TurnoClaseShared/CirculoUI.swift
package com.jaureguialzo.turnoclase.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// MARK: - Posicionamiento en el borde de un círculo (en píxeles)
// Angulo: 0° = parte superior, sentido horario.
fun posEnBorde(angulo: Double, centroX: Float, centroY: Float, radio: Float): Pair<Int, Int> {
    val rad = Math.toRadians(angulo - 90.0)
    val x = centroX + radio * cos(rad).toFloat()
    val y = centroY + radio * sin(rad).toFloat()
    return Pair(x.roundToInt(), y.roundToInt())
}

// MARK: - BotónCircular (texto)
// Equivalente a BotónCircular en CirculoUI.swift
@Composable
fun BotonCircular(
    titulo: String,
    colorFondo: Color,
    colorTexto: Color,
    tamanyo: Dp,
    fontSize: TextUnit = 17.sp,
    monoespacio: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    var pulsado by remember { mutableStateOf(false) }

    // El círculo se opaca solo cuando el botón está desactivado
    val alphaCirculo by animateFloatAsState(
        targetValue = if (enabled) 1.0f else 0.4f,
        animationSpec = tween(200),
        label = "circulo_alpha"
    )

    // Solo el contenido interior se desvanece al pulsar
    val alphaContenido by animateFloatAsState(
        targetValue = if (pulsado) 0.15f else 1.0f,
        animationSpec = tween(if (pulsado) 100 else 300),
        label = "boton_alpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(tamanyo)
            .graphicsLayer { this.alpha = alphaCirculo }
            .clip(CircleShape)
            .background(colorFondo)
            .pointerInput(enabled) {
                if (enabled) {
                    detectTapGestures(
                        onPress = {
                            pulsado = true
                            val released = tryAwaitRelease()
                            pulsado = false
                            if (released) onClick()
                        }
                    )
                }
            }
    ) {
        val textModifier = Modifier
            .padding(horizontal = 6.dp)
            .graphicsLayer { this.alpha = alphaContenido }
        Text(
            text = titulo,
            color = colorTexto,
            fontSize = fontSize,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            fontFamily = if (monoespacio) FontFamily.Monospace else null,
            modifier = if (testTag != null) textModifier.testTag(testTag) else textModifier
        )
    }
}

// MARK: - BotónCircularIcono (icono de vector)
// Equivalente a BotónCircularIcono en CirculoUI.swift
@Composable
fun BotonCircularIcono(
    painter: Painter,
    colorFondo: Color,
    colorIcono: Color,
    tamanyo: Dp,
    tamanyoIcono: Dp = 32.dp,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    var pulsado by remember { mutableStateOf(false) }

    // El círculo se opaca solo cuando el botón está desactivado
    val alphaCirculo by animateFloatAsState(
        targetValue = if (enabled) 1.0f else 0.4f,
        animationSpec = tween(200),
        label = "circulo_alpha"
    )

    // Solo el icono interior se desvanece al pulsar
    val alphaContenido by animateFloatAsState(
        targetValue = if (pulsado) 0.15f else 1.0f,
        animationSpec = tween(if (pulsado) 100 else 300),
        label = "icono_alpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(tamanyo)
            .graphicsLayer { this.alpha = alphaCirculo }
            .clip(CircleShape)
            .background(colorFondo)
            .pointerInput(enabled) {
                if (enabled) {
                    detectTapGestures(
                        onPress = {
                            pulsado = true
                            val released = tryAwaitRelease()
                            pulsado = false
                            if (released) onClick()
                        }
                    )
                }
            }
    ) {
        val iconModifier = Modifier
            .size(tamanyoIcono)
            .graphicsLayer { this.alpha = alphaContenido }
        Icon(
            painter = painter,
            contentDescription = null,
            tint = colorIcono,
            modifier = if (testTag != null) iconModifier.testTag(testTag) else iconModifier
        )
    }
}

// MARK: - AnimacionPuntos (indicador de carga)
// Equivalente a AnimacionPuntos en CirculoUI.swift
@Composable
fun AnimacionPuntos(
    color: Color = Color.Black,
    tamanyo: Dp = 14.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "puntos")
    val delays = listOf(0, 180, 360)

    Row(
        horizontalArrangement = Arrangement.spacedBy(tamanyo * 0.8f),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.wrapContentSize()
    ) {
        delays.forEachIndexed { i, delayMs ->
            val offsetY by infiniteTransition.animateFloat(
                initialValue = tamanyo.value * 0.9f,
                targetValue = -tamanyo.value * 0.9f,
                animationSpec = infiniteRepeatable(
                    animation = tween(500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(delayMs)
                ),
                label = "puntos_$i"
            )
            Box(
                modifier = Modifier
                    .size(tamanyo)
                    .offset(y = offsetY.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
