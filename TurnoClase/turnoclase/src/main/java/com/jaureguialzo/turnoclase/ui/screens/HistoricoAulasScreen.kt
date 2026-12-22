// HistoricoAulasScreen - equivalente a HistoricoAulasView.swift de iOS
// Contenido del bottom sheet de pantalla completa: se reutiliza HistoricoContenido
// (cabecera de la app y lista con swipe a eliminar + diálogo de etiqueta).
package com.jaureguialzo.turnoclase.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.jaureguialzo.turnoclase.R
import com.jaureguialzo.turnoclase.model.AulaHistorico
import com.jaureguialzo.turnoclase.ui.components.HistoricoContenido

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoricoAulasScreen(
    historico: List<AulaHistorico>,
    onSeleccionar: (AulaHistorico) -> Unit,
    onEtiquetarActualizar: (String, String) -> Unit,
    onEliminar: (String) -> Unit,
    onCerrar: () -> Unit,
    codigoActual: String = ""
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.historico_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onCerrar) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.cerrar)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        HistoricoContenido(
            historico = historico,
            onSeleccionar = { aula ->
                onSeleccionar(aula)
                onCerrar()
            },
            onEtiquetarActualizar = onEtiquetarActualizar,
            onEliminar = onEliminar,
            codigoActual = codigoActual,
            modifier = Modifier.padding(paddingValues)
        )
    }
}
