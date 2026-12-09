// ColaPanel - panel de la cola de espera (lado izquierdo del modo dividido)
// Réplica de ColaPanel.swift y ColaContenido de iOS TurnoClaseProfesor:
// cabecera (título + botón editar) + divisor + contenido (lista + nado Vaciar cola).
// El contenido interno también se reutiliza en el bottom sheet de pantalla completa.
package com.jaureguialzo.turnoclaseprofesor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jaureguialzo.turnoclaseprofesor.R
import com.jaureguialzo.turnoclaseprofesor.model.AlumnoCola
import com.jaureguialzo.turnoclaseprofesor.ui.theme.Azul
import com.jaureguialzo.turnoclaseprofesor.ui.theme.Gris
import com.jaureguialzo.turnoclaseprofesor.ui.theme.Rojo
import com.jaureguialzo.turnoclaseprofesor.viewmodel.AulaViewModel

/** Panel de la cola en el modo dividido (cabecera + lista + botón Vaciar cola). */
@Composable
fun ColaPanel(
    vm: AulaViewModel,
    modifier: Modifier = Modifier
) {
    var modoEdicion by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        // Cabecera plana: título centrado + botón de edición (si hay alumnos)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.cola_espera_titulo),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
            )
            if (vm.alumnosEnCola.isNotEmpty()) {
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { modoEdicion = !modoEdicion }) {
                        Text(
                            text = stringResource(
                                if (modoEdicion) R.string.listo else R.string.editar
                            )
                        )
                    }
                }
            }
        }

        // Divisor horizontal
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.Gray.copy(alpha = 0.25f))
        )

        ColaContenido(
            vm = vm,
            modoEdicion = modoEdicion,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Contenido de la cola (lista + botón Vaciar cola + diálogo). Reutilizable en paneles y sheets. */
@Composable
fun ColaContenido(
    vm: AulaViewModel,
    modoEdicion: Boolean = false,
    modifier: Modifier = Modifier
) {
    var mostrarDialogoVaciar by remember { mutableStateOf(false) }

    if (mostrarDialogoVaciar) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoVaciar = false },
            title = { Text(stringResource(R.string.cola_vaciar_dialogo_titulo)) },
            text = { Text(stringResource(R.string.cola_vaciar_dialogo_mensaje)) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.vaciarCola()
                        mostrarDialogoVaciar = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rojo)
                ) {
                    Text(stringResource(R.string.cola_vaciar_confirmar), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoVaciar = false }) {
                    Text(stringResource(R.string.dialogo_cancelar))
                }
            }
        )
    }

    Box(modifier = modifier) {
        if (vm.alumnosEnCola.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🚫", fontSize = 48.sp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.cola_vacia),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Encabezado con código y etiqueta
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = vm.codigoAula,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (vm.etiquetaAula.isNotEmpty()) {
                        Text(
                            text = vm.etiquetaAula,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(vm.alumnosEnCola, key = { _, a -> a.id }) { index, alumno ->
                        val dismissState = rememberSwipeToDismissBoxState()
                        LaunchedEffect(dismissState.currentValue) {
                            if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                                vm.eliminarAlumnoDeCola(alumno)
                            }
                        }
                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(end = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.dialogo_ok),
                                        tint = Rojo
                                    )
                                }
                            },
                            enableDismissFromStartToEnd = false
                        ) {
                            FilaAlumnoCola(
                                index = index,
                                alumno = alumno,
                                modoEdicion = modoEdicion,
                                onEliminar = { vm.eliminarAlumnoDeCola(alumno) }
                            )
                        }
                        HorizontalDivider()
                    }
                }

                Button(
                    onClick = { mostrarDialogoVaciar = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Rojo),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cola_vaciar_boton),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaAlumnoCola(index: Int, alumno: AlumnoCola, modoEdicion: Boolean, onEliminar: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Número de posición en círculo
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (index == 0) Azul else Gris)
        ) {
            Text(
                text = "${index + 1}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (index == 0) Color.White else Color.Black
            )
        }
        Text(
            text = alumno.nombre,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )

        // Botón de eliminar en modo edición (equivalente a las acciones de borrado de iOS)
        if (modoEdicion) {
            IconButton(
                onClick = onEliminar,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.dialogo_ok),
                    tint = Rojo
                )
            }
        }
    }
}
