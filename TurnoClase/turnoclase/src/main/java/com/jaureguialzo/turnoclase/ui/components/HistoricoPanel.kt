// HistoricoPanel - panel del histórico de aulas (lado izquierdo del modo dividido)
// Réplica de HistoricoPanel.swift de iOS (cabecera + botón editar + lista con
// swipe-to-delete). El contenido interno (historia + diálogo de etiqueta) también
// se reutiliza en el bottom sheet de pantalla completa.
package com.jaureguialzo.turnoclase.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jaureguialzo.turnoclase.R
import com.jaureguialzo.turnoclase.model.AulaHistorico
import com.jaureguialzo.turnoclase.ui.theme.Gris
import com.jaureguialzo.turnoclase.ui.theme.Rojo

/** Panel del histórico en el modo dividido (cabecera + lista con swipe a eliminar). */
@Composable
fun HistoricoPanel(
    historico: List<AulaHistorico>,
    onSeleccionar: (AulaHistorico) -> Unit,
    onEtiquetarActualizar: (String, String) -> Unit,
    onEliminar: (String) -> Unit,
    codigoActual: String = "",
    modifier: Modifier = Modifier
) {
    var modoEdicion by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        // Cabecera plana: título centrado + botón de edición (si hay aulas)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.historico_titulo),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
            )
            if (historico.isNotEmpty()) {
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

        HistoricoContenido(
            historico = historico,
            onSeleccionar = onSeleccionar,
            onEtiquetarActualizar = onEtiquetarActualizar,
            onEliminar = onEliminar,
            modoEdicion = modoEdicion,
            codigoActual = codigoActual,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Contenido del histórico (lista + diálogos). Reutilizable en paneles y sheets. */
@Composable
fun HistoricoContenido(
    historico: List<AulaHistorico>,
    onSeleccionar: (AulaHistorico) -> Unit,
    onEtiquetarActualizar: (String, String) -> Unit,
    onEliminar: (String) -> Unit,
    modoEdicion: Boolean = false,
    codigoActual: String = "",
    modifier: Modifier = Modifier
) {
    var aulaParaEtiquetar by remember { mutableStateOf<AulaHistorico?>(null) }
    var textoEtiqueta by remember { mutableStateOf("") }
    var mostrarDialogoEtiqueta by remember { mutableStateOf(false) }

    if (mostrarDialogoEtiqueta && aulaParaEtiquetar != null) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEtiqueta = false },
            title = { Text(stringResource(R.string.historico_etiqueta_titulo)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.historico_etiqueta_mensaje),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = textoEtiqueta,
                        onValueChange = { if (it.length <= 20) textoEtiqueta = it },
                        label = { Text(stringResource(R.string.historico_etiqueta_placeholder)) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    aulaParaEtiquetar?.let { onEtiquetarActualizar(it.id, textoEtiqueta.trim()) }
                    mostrarDialogoEtiqueta = false
                }) {
                    Text(stringResource(R.string.guardar))
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoEtiqueta = false }) {
                    Text(stringResource(R.string.cancelar))
                }
            }
        )
    }

    if (historico.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🕓", fontSize = 48.sp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.historico_vacio),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        LazyColumn(modifier = modifier) {
            itemsIndexed(historico, key = { _, a -> a.id }) { _, aula ->
                val dismissState = rememberSwipeToDismissBoxState()
                LaunchedEffect(dismissState.currentValue) {
                    if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                        onEliminar(aula.id)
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
                                contentDescription = stringResource(R.string.eliminar),
                                tint = Rojo
                            )
                        }
                    },
                    enableDismissFromStartToEnd = false
                ) {
                    FilaAulaHistorico(
                        aula = aula,
                        esActual = aula.codigo == codigoActual,
                        modoEdicion = modoEdicion,
                        onSeleccionar = {
                            if (!modoEdicion) onSeleccionar(aula)
                        },
                        onEtiquetar = {
                            if (!modoEdicion) {
                                aulaParaEtiquetar = aula
                                textoEtiqueta = aula.etiqueta
                                mostrarDialogoEtiqueta = true
                            }
                        },
                        onEliminar = { onEliminar(aula.id) }
                    )
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun FilaAulaHistorico(
    aula: AulaHistorico,
    esActual: Boolean = false,
    modoEdicion: Boolean,
    onSeleccionar: () -> Unit,
    onEtiquetar: () -> Unit,
    onEliminar: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Código de aula en cápsula gris (equivalente a iOS);
        // rojo con texto blanco cuando es el aula conectada
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (esActual) Rojo else Gris)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .pointerInput(aula.id, modoEdicion) { detectTapGestures { onSeleccionar() } }
        ) {
            Text(
                text = aula.codigo,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (esActual) Color.White else Color.Black
            )
        }

        // Etiqueta (tappable para editar, incluyendo el espacio en blanco a la derecha)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(aula.id, modoEdicion) { detectTapGestures { onEtiquetar() } }
        ) {
            if (aula.etiqueta.isNotEmpty()) {
                Text(text = aula.etiqueta, style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(
                    text = stringResource(R.string.historico_sin_etiqueta),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontStyle = FontStyle.Italic
                )
            }
        }

        // Botón de eliminar en modo edición (equivalente a las acciones de borrado de iOS)
        if (modoEdicion) {
            IconButton(
                onClick = onEliminar,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.eliminar),
                    tint = Rojo
                )
            }
        }
    }
}
