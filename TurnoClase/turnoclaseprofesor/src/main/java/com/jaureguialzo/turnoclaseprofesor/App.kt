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

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Created by widemos on 19/6/15.
 */
class App : Application() {

    // Forzar IPv4: la pila por defecto de Android usa AF_INET6, que no puede
    // enrutar hacia la subred IPv4 (10.0.2.0/24) de los emuladores de Firebase.
    init {
        System.setProperty("java.net.preferIPv4Stack", "true")
    }

    // Detectar si la conexión de red está activa o no
    override fun onCreate() {
        super.onCreate()

        FirebaseApp.initializeApp(/*context=*/this)
        configurarEmuladores()
        installAppCheckProviderFactory(FirebaseAppCheck.getInstance())

        // Pre-calentar tokens de App Check y Auth en segundo plano al arrancar la app.
        // Así el refresco está listo cuando el profesor abra el aula, evitando que
        // la renovación de tokens agote el timeout de la primera conexión.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                FirebaseAppCheck.getInstance().getToken(false).await()
            }
            runCatching {
                FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()
            }
        }
    }
}
