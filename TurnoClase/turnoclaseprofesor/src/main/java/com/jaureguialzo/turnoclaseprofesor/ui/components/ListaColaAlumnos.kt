// ListaColaAlumnos - equivalente a ListaColaAlumnos en ContentView.swift de iOS
// Contenido del bottom sheet de pantalla completa: se reutiliza ColaContenido
// (lista + botón Vaciar cola + diálogo).
package com.jaureguialzo.turnoclaseprofesor.ui.components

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
import com.jaureguialzo.turnoclaseprofesor.R
import com.jaureguialzo.turnoclaseprofesor.viewmodel.AulaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaColaAlumnos(
    vm: AulaViewModel,
    onCerrar: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cola_espera_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onCerrar) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.dialogo_cancelar)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        ColaContenido(
            vm = vm,
            modifier = Modifier.padding(paddingValues)
        )
    }
}
