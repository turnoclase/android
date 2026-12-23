//
//  TurnoClaseProfesor
//  Copyright 2015 Ion Jaureguialzo Sarasola.
//
//  Licensed under the Apache License, Version 2.0 (the "License");
//  you may not use this file except in compliance with the License.
//  You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
//  Unless required by applicable law or agreed to in writing, software
//  distributed under the License is distributed on an "AS IS" BASIS,
//  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
//  See the License for the specific language governing permissions and
//  limitations under the License.
//

package com.jaureguialzo.turnoclaseprofesor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jaureguialzo.turnoclaseprofesor.ui.components.ListaColaAlumnos
import com.jaureguialzo.turnoclaseprofesor.ui.components.MenuAccionesAula
import com.jaureguialzo.turnoclaseprofesor.ui.dialogs.DialogoConexion
import com.jaureguialzo.turnoclaseprofesor.ui.dialogs.DialogoEtiqueta
import com.jaureguialzo.turnoclaseprofesor.ui.dialogs.DialogoTiempoEspera
import com.jaureguialzo.turnoclaseprofesor.ui.screens.AjustesScreen
import com.jaureguialzo.turnoclaseprofesor.ui.screens.PantallaPrincipalScreen
import com.jaureguialzo.turnoclaseprofesor.ui.theme.Rojo
import com.jaureguialzo.turnoclaseprofesor.ui.theme.TurnoClaseProfesorTheme
import com.jaureguialzo.turnoclaseprofesor.viewmodel.AulaViewModel

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Modo demo explícito (argumento de lanzamiento "demoMode"): datos de muestra, sin red.
        ModoDemo.activo = intent?.getBooleanExtra("demoMode", false) == true
        setContent {
            TurnoClaseProfesorTheme {
                val contexto = LocalContext.current
                // El permiso de red local solo es necesario en builds de debug (emuladores locales)
                // y desde Android 17 (SDK 37): en SDK 36 y anteriores se otorga implícitamente.
                val requierePermiso = BuildConfig.DEBUG && !ModoDemo.activo &&
                    android.os.Build.VERSION.SDK_INT >= 37
                var redLocalConcedido by remember {
                    mutableStateOf(
                        !requierePermiso ||
                            contexto.checkSelfPermission(
                                Manifest.permission.ACCESS_LOCAL_NETWORK
                            ) == PackageManager.PERMISSION_GRANTED
                    )
                }
                var permisoDescartado by remember { mutableStateOf(false) }
                val lanzarPermiso = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { concedido -> redLocalConcedido = concedido }

                // Solicitud del permiso de red local al arrancar (solo debug, sin modo demo).
                LaunchedEffect(requierePermiso) {
                    if (requierePermiso &&
                        contexto.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
                    ) {
                        lanzarPermiso.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                    }
                }

                // No iniciar la conexión hasta tener el permiso de red local (si se requiere).
                val vm: AulaViewModel = viewModel()
                LaunchedEffect(redLocalConcedido) {
                    if (redLocalConcedido) vm.iniciar()
                }

                // Estado de diálogos
                var mostrarMenuAcciones by remember { mutableStateOf(false) }
                var mostrarDialogoConexion by remember { mutableStateOf(false) }
                var mostrarDialogoBorrar by remember { mutableStateOf(false) }
                var mostrarDialogoEtiqueta by remember { mutableStateOf(false) }
                var mostrarDialogoTiempo by remember { mutableStateOf(false) }
                var mostrarListaCola by remember { mutableStateOf(false) }
                var mostrarAjustes by remember { mutableStateOf(false) }

                // Pantalla principal
                PantallaPrincipalScreen(
                    vm = vm,
                    onMostrarMenu = { mostrarMenuAcciones = true },
                    onMostrarCola = { mostrarListaCola = true }
                )

                // Alerta de error de conexión
                if (vm.mostrarAlertaErrorConexion) {
                    AlertDialog(
                        onDismissRequest = { vm.mostrarAlertaErrorConexion = false },
                        title = { Text(stringResource(R.string.dialogo_error_titulo)) },
                        text = { Text(stringResource(R.string.dialogo_error_mensaje)) },
                        confirmButton = {
                            TextButton(onClick = { vm.mostrarAlertaErrorConexion = false }) {
                                Text(stringResource(R.string.dialogo_ok))
                            }
                        }
                    )
                }

                // Diálogo confirmar borrado
                if (mostrarDialogoBorrar) {
                    AlertDialog(
                        onDismissRequest = { mostrarDialogoBorrar = false },
                        title = { Text(stringResource(R.string.dialogo_confirmar_borrado_titulo)) },
                        text = { Text(stringResource(R.string.dialogo_confirmar_borrado_mensaje)) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    vm.borrarAulaReconectar(vm.codigoAula)
                                    mostrarDialogoBorrar = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Rojo)
                            ) {
                                Text(stringResource(R.string.dialogo_confirmar_borrado_boton), color = Color.White)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { mostrarDialogoBorrar = false }) {
                                Text(stringResource(R.string.dialogo_cancelar))
                            }
                        }
                    )
                }

                // Menú de acciones (bottom sheet)
                if (mostrarMenuAcciones) {
                    ModalBottomSheet(
                        onDismissRequest = { mostrarMenuAcciones = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
                    ) {
                        MenuAccionesAula(
                            vm = vm,
                            onEtiquetar = { mostrarDialogoEtiqueta = true },
                            onTiempo = { mostrarDialogoTiempo = true },
                            onConectar = { mostrarDialogoConexion = true },
                            onBorrar = { mostrarDialogoBorrar = true },
                            onAjustes = { mostrarAjustes = true },
                            onCerrar = { mostrarMenuAcciones = false }
                        )
                    }
                }

                // Diálogo conectar a otra aula (bottom sheet)
                if (mostrarDialogoConexion) {
                    ModalBottomSheet(
                        onDismissRequest = { mostrarDialogoConexion = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        DialogoConexion(
                            onConectar = { codigo, pin ->
                                if (vm.codigoAula != codigo) {
                                    vm.buscarAula(codigo = codigo, pin = pin)
                                } else {
                                    vm.mostrarAlertaErrorConexion = true
                                }
                                mostrarDialogoConexion = false
                            },
                            onCancelar = { mostrarDialogoConexion = false }
                        )
                    }
                }

                // Diálogo etiquetar aula (bottom sheet)
                if (mostrarDialogoEtiqueta) {
                    ModalBottomSheet(
                        onDismissRequest = { mostrarDialogoEtiqueta = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        DialogoEtiqueta(
                            etiquetaActual = vm.etiquetaAula,
                            onGuardar = { etiqueta ->
                                vm.actualizarEtiqueta(etiqueta)
                                mostrarDialogoEtiqueta = false
                            },
                            onCancelar = { mostrarDialogoEtiqueta = false }
                        )
                    }
                }

                // Diálogo tiempo de espera (bottom sheet)
                if (mostrarDialogoTiempo) {
                    ModalBottomSheet(
                        onDismissRequest = { mostrarDialogoTiempo = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        DialogoTiempoEspera(
                            tiempos = vm.tiempos,
                            tiempoActual = vm.tiempoEspera,
                            onGuardar = { tiempo ->
                                vm.actualizarTiempoEspera(tiempo)
                                mostrarDialogoTiempo = false
                            },
                            onCancelar = { mostrarDialogoTiempo = false }
                        )
                    }
                }

                // Lista de alumnos en cola (bottom sheet)
                if (mostrarListaCola) {
                    ModalBottomSheet(
                        onDismissRequest = { mostrarListaCola = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        ListaColaAlumnos(
                            vm = vm,
                            onCerrar = { mostrarListaCola = false }
                        )
                    }
                }

                // Ajustes (bottom sheet)
                if (mostrarAjustes) {
                    ModalBottomSheet(
                        onDismissRequest = { mostrarAjustes = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        AjustesScreen(
                            vm = vm,
                            onCerrar = { mostrarAjustes = false }
                        )
                    }
                }
                // Permiso de red local no concedido (solo builds de debug): diálogo de aviso.
                if (requierePermiso && !redLocalConcedido && !permisoDescartado) {
                    AlertDialog(
                        onDismissRequest = { permisoDescartado = true },
                        title = { Text(stringResource(R.string.permiso_red_local_titulo)) },
                        text = { Text(stringResource(R.string.permiso_red_local_mensaje)) },
                        confirmButton = {
                            TextButton(onClick = {
                                lanzarPermiso.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                            }) {
                                Text(stringResource(R.string.permiso_red_local_boton_conceder))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { permisoDescartado = true }) {
                                Text(stringResource(R.string.permiso_red_local_boton_ahora_no))
                            }
                        }
                    )
                }
            }
        }
    }
}
