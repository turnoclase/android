//
//  TurnoClase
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

package com.jaureguialzo.turnoclase

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jaureguialzo.turnoclase.ui.screens.PantallaInicialScreen
import com.jaureguialzo.turnoclase.ui.screens.TurnoScreen
import com.jaureguialzo.turnoclase.ui.theme.TurnoClaseTheme
import com.jaureguialzo.turnoclase.viewmodel.ConexionViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Modo demo explícito (argumento de lanzamiento "demoMode"): datos de muestra, sin red.
        ModoDemo.activo = intent?.getBooleanExtra("demoMode", false) == true
        setContent {
            TurnoClaseTheme {
                val contexto = LocalContext.current
                // El permiso de red local solo es necesario en builds de debug (emuladores locales).
                // Solo Android 17 (SDK 37): en SDK 36 y anteriores el acceso a la red local
                // se otorga implícitamente con INTERNET y este permiso no existe.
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
                val vm: ConexionViewModel = viewModel()
                LaunchedEffect(redLocalConcedido) {
                    if (redLocalConcedido) vm.iniciar()
                }

                if (vm.mostrandoTurno) {
                    TurnoScreen(vm)
                } else {
                    PantallaInicialScreen(vm, permisoRedLocalConcedido = redLocalConcedido)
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
