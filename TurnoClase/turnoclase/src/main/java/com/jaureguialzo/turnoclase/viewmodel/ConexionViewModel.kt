// ConexionViewModel - equivalente a ConexionViewModel.swift de iOS
// Gestiona la lógica de conexión al aula y la cola del alumno.
package com.jaureguialzo.turnoclase.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.jaureguialzo.turnoclase.ModoDemo
import com.jaureguialzo.turnoclase.Nombres
import com.jaureguialzo.turnoclase.R
import com.jaureguialzo.turnoclase.model.AulaHistorico
import com.jaureguialzo.turnoclase.model.AulaHistoricoRepo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.Date

// MARK: - Estado de la pantalla de turno (equivalente a EstadoTurno en iOS)
sealed class EstadoTurno {
    data class EnCola(val posicion: Int) : EstadoTurno()
    object EsTuTurno : EstadoTurno()
    object VolverAEmpezar : EstadoTurno()
    data class Esperando(val segundosRestantes: Int) : EstadoTurno()
    data class Error(val mensaje: String) : EstadoTurno()
}

class ConexionViewModel(application: Application) : AndroidViewModel(application) {

    // MARK: - Estado UI (pantalla inicial)
    var codigoAula by mutableStateOf("")
    var nombreUsuario by mutableStateOf("")
    var placeholder by mutableStateOf(Nombres().aleatorio())
    var historicoAulas by mutableStateOf(listOf<AulaHistorico>())

    // MARK: - Navegación
    var mostrandoTurno by mutableStateOf(false)

    // MARK: - Estado pantalla de turno
    var codigoAulaActual by mutableStateOf("")
    var estadoTurno: EstadoTurno by mutableStateOf(EstadoTurno.EnCola(0))
    var minutosRestantes by mutableIntStateOf(0)
    var segundosRestantes by mutableIntStateOf(0)
    var mostrarCronometro by mutableStateOf(false)
    var mostrarBotonActualizar by mutableStateOf(false)
    var mostrarError by mutableStateOf(false)
    var cargando by mutableStateOf(true)
    var errorRed by mutableStateOf(false)

    // MARK: - Propiedades internas
    private val duracionMinimaCarga = 1000L
    private var inicioCarga = 0L

    private val prefs = application.getSharedPreferences("MisPreferencias", Context.MODE_PRIVATE)

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance().also {
        it.firestoreSettings = FirebaseFirestoreSettings.Builder()
             .setPersistenceEnabled(false)
             .build()
     }
    private val mAuth = FirebaseAuth.getInstance()
    private val appCheck = FirebaseAppCheck.getInstance()

     // Red: reconectamos en segundo plano cuando vuelve la conexión para no dejar al
     // alumno atascado en un estado de error por pérdida de red.
    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private var callbackRegistrado = false
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            viewModelScope.launch {
                if (mostrandoTurno && errorRed) reintentar()
                Log.d(TAG, "Red disponible")
             }
         }
     }

    var uid: String? = null
    var refAula: DocumentReference? = null
    var refPosicion: DocumentReference? = null
    private var listenerAula: ListenerRegistration? = null
    private var listenerCola: ListenerRegistration? = null
    private var listenerPosicion: ListenerRegistration? = null

    var pedirTurno = true
    var atendido = false
    var encolando = false
    var ultimaPeticion: Date? = null
    var segundosEspera = 300 // 5 minutos por defecto

    private var timerJob: Job? = null
    private var pantallaJob: Job? = null

    // MARK: - Inicialización

    fun iniciar() {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        if (!callbackRegistrado) {
            connectivityManager.registerNetworkCallback(request, networkCallback)
            callbackRegistrado = true
         }

        codigoAula = prefs.getString("codigoAula", "") ?: ""
        nombreUsuario = prefs.getString("nombreUsuario", "") ?: ""
        historicoAulas = AulaHistoricoRepo.cargar(prefs)

        if (ModoDemo.activo) {
            // Modo demo explícito: datos de muestra, sin red.
            codigoAula = "BE131"
            nombreUsuario = placeholder
        }
    }

    val puedeConectar: Boolean get() = codigoAula.length == 5 && nombreUsuario.length >= 2

    val nombreEfectivo: String get() = nombreUsuario.ifEmpty { placeholder }

    // MARK: - Conectar al aula

    fun conectar() {
        val codigo = codigoAula.uppercase()
        val nombre = nombreEfectivo

        prefs.edit().apply {
            putString("codigoAula", codigo)
            putString("nombreUsuario", nombre)
        }.apply()

        codigoAulaActual = codigo

        if (ModoDemo.activo) {
            // Modo demo explícito: transición inmediata con datos de muestra, sin red.
            codigoAulaActual = "BE131"
            reiniciarCronometro()
            estadoTurno = EstadoTurno.EnCola(n)
            cargando = false
            mostrarError = false
            errorRed = false
            mostrarBotonActualizar = true
            mostrandoTurno = true
            return
        }

        pedirTurno = true
        atendido = false
        encolando = false
        ultimaPeticion = null
        iniciarCarga()
        mostrandoTurno = true   // Transición inmediata, sin esperar a la red
        mostrarError = false
        errorRed = false
        estadoTurno = EstadoTurno.EnCola(0)
        reiniciarCronometro()

        viewModelScope.launch {
            try {
                // Timeout más holgado en arranque en frío: App Check + Auth pueden necesitar
                // renovar tokens de red simultáneamente tras días de inactividad.
                val result = withTimeout(20_000) {
                    mAuth.signInAnonymously().await()
                 }
                // Tras días de inactividad el token de App Check (y a veces el de Auth)
                // puede seguir caducado; forzamos la renovación para que las siguientes
                // peticiones a Firestore no fallen con un token expirado.
                refrescarTokens()
                uid = mAuth.currentUser?.uid ?: result.user?.uid
                Log.d(TAG, "Registrado como usuario con UID: $uid")
                viewModelScope.launch { actualizarAlumno(nombre) }
                encolarAlumno(codigo)
             } catch (e: Exception) {
                Log.e(TAG, "Error de inicio de sesión: ${e.message}")
                errorRed = true
                estadoTurno = EstadoTurno.Error(
                    getApplication<Application>().getString(R.string.MENSAJE_ERROR_RED)
                )
                actualizarUI()
            }
        }
    }

    // MARK: - Registrar alumno en Firestore

    private suspend fun actualizarAlumno(nombre: String) {
        try {
            db.collection("alumnos").document(uid!!)
                .set(mapOf("nombre" to nombre), SetOptions.merge()).await()
            Log.d(TAG, "Alumno actualizado")
        } catch (e: Exception) {
            Log.e(TAG, "Error al actualizar el alumno: ${e.message}")
        }
    }

    // MARK: - Buscar aula y encolar

    fun encolarAlumno(codigo: String) {
        viewModelScope.launch {
            try {
                val querySnapshot = withTimeout(10_000) {
                    db.collectionGroup("aulas")
                        .whereEqualTo("codigo", codigo)
                        .limit(1)
                        .get(Source.SERVER).await()
                }
                if (querySnapshot.documents.isNotEmpty()) {
                    Log.d(TAG, "Conectado a aula existente")
                    errorRed = false
                    conectarListenerAula(querySnapshot.documents[0])
                } else {
                    Log.e(TAG, "Aula no encontrada")
                    errorRed = false
                    estadoTurno = EstadoTurno.Error(
                        getApplication<Application>().getString(R.string.MENSAJE_ERROR)
                    )
                    actualizarUI()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Primer intento fallido al conectar al aula: ${e.message}. Reintentando en 2,5 s...")
                // Reintento automático silencioso: el SDK puede necesitar unos segundos para
                // completar el refresco de tokens de App Check / Auth en arranque en frío.
                // El primer fallo suele deberse a un token de App Check inválido, así que
                // se fuerza su renovación antes de repetir la lectura.
                try {
                    delay(2_500)
                    val sesionNueva = refrescarTokens()
                    if (sesionNueva) {
                        // Sesión recreada tras fallo de renovación: actualizar el UID.
                        uid = mAuth.currentUser?.uid
                    }
                    val querySnapshot = withTimeout(10_000) {
                        db.collectionGroup("aulas")
                            .whereEqualTo("codigo", codigo)
                            .limit(1)
                            .get(Source.SERVER).await()
                    }
                    if (querySnapshot.documents.isNotEmpty()) {
                        Log.d(TAG, "Conectado a aula existente (reintento automático)")
                        errorRed = false
                        conectarListenerAula(querySnapshot.documents[0])
                    } else {
                        Log.e(TAG, "Aula no encontrada (reintento automático)")
                        errorRed = false
                        estadoTurno = EstadoTurno.Error(
                            getApplication<Application>().getString(R.string.MENSAJE_ERROR)
                        )
                        actualizarUI()
                    }
                } catch (e2: Exception) {
                    Log.e(TAG, "Error al recuperar datos: ${e2.message}")
                    errorRed = true
                    estadoTurno = EstadoTurno.Error(
                        getApplication<Application>().getString(R.string.MENSAJE_ERROR_RED)
                    )
                    actualizarUI()
                }
            }
        }
    }

    // MARK: - Listeners

    private fun conectarListenerAula(document: DocumentSnapshot) {
        if (listenerAula != null) return
        listenerAula = document.reference.addSnapshotListener { snapshot, _ ->
            if (snapshot != null && snapshot.exists() &&
                snapshot.data?.get("codigo") as? String == codigoAulaActual
            ) {
                refAula = snapshot.reference
                segundosEspera = ((snapshot.data?.get("espera") as? Long ?: 5) * 60).toInt()
                errorRed = false
                historicoAulas = AulaHistoricoRepo.registrarConexion(codigoAulaActual, prefs)
                conectarListenerCola()
            } else {
                Log.d(TAG, "El aula ha desaparecido")
                desconectarListeners()
                abandonarCola()
            }
        }
    }

    private fun conectarListenerCola() {
        if (listenerCola != null || refAula == null) return
        listenerCola = refAula!!.collection("cola").addSnapshotListener { _, error ->
            if (error != null) {
                Log.e(TAG, "Error al recuperar datos: ${error.message}")
            } else {
                buscarAlumnoEnCola()
            }
        }
    }

    private fun conectarListenerPosicion(refPos: DocumentReference) {
        if (listenerPosicion != null) return
        listenerPosicion = refPos.addSnapshotListener { snapshot, _ ->
            if (snapshot != null && !snapshot.exists()) {
                atendido = true
                Log.d(TAG, "Nos han borrado de la cola")
                // Fix Bug 2: actualizar la UI inmediatamente sin esperar a listenerCola
                viewModelScope.launch { manejarAtendido() }
            }
        }
    }

    // MARK: - Lógica de cola

    private fun buscarAlumnoEnCola() {
        viewModelScope.launch {
            try {
                val resultados = refAula!!.collection("cola")
                    .whereEqualTo("alumno", uid!!)
                    .limit(1)
                    .get(Source.SERVER).await()
                procesarCola(resultados)
            } catch (e: Exception) {
                Log.e(TAG, "Error al recuperar datos: ${e.message}")
                errorRed = true
                estadoTurno = EstadoTurno.Error(
                    getApplication<Application>().getString(R.string.MENSAJE_ERROR_RED)
                )
                actualizarUI()
            }
        }
    }

    private fun procesarCola(querySnapshot: QuerySnapshot) {
        val docs = querySnapshot.documents

        if (docs.isNotEmpty()) {
            Log.d(TAG, "Alumno encontrado, ya está en la cola")
            pedirTurno = false
            refPosicion = docs[0].reference
            conectarListenerPosicion(docs[0].reference)
            actualizarPantalla()

        } else if (pedirTurno) {
            // Fix Bug 2: eliminar !atendido de la condición para evitar el re-encolado
            // involuntario cuando listenerCola llega antes que listenerPosicion
            if (encolando) return
            pedirTurno = false
            encolando = true
            Log.d(TAG, "Alumno no encontrado, lo añadimos")

            viewModelScope.launch {
                recuperarUltimaPeticion()
                if (tiempoEsperaRestante() > 0) {
                    encolando = false
                    estadoTurno = EstadoTurno.Esperando(tiempoEsperaRestante())
                    mostrarCronometro = true
                    mostrarBotonActualizar = false
                    mostrarError = false
                    iniciarCronometro()
                    actualizarUI()
                } else {
                    mostrarCronometro = false
                    mostrarBotonActualizar = false
                    mostrarError = false
                    reiniciarCronometro()
                    borrarUltimaPeticion()
                    try {
                        val ref = refAula!!.collection("cola").add(
                            mapOf(
                                "alumno" to uid!!,
                                "timestamp" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        refPosicion = ref
                        desconectarListenerPosicion()
                        conectarListenerPosicion(ref)
                        actualizarPantalla()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error al añadir el documento: ${e.message}")
                    }
                    encolando = false
                }
            }

        } else {
            Log.d(TAG, "La cola se ha vaciado tras ser atendido")
            if (!encolando) viewModelScope.launch { manejarAtendido() }
        }
    }

    // Fix Bug 3: función extraída con job propio para evitar condiciones de carrera entre
    // invocaciones concurrentes de actualizarPantalla
    private fun actualizarPantalla() {
        if (refAula == null || refPosicion == null) {
            estadoTurno = EstadoTurno.Error(
                getApplication<Application>().getString(R.string.MENSAJE_ERROR)
            )
            actualizarUI()
            return
        }
        pantallaJob?.cancel()
        pantallaJob = viewModelScope.launch {
            try {
                val posDoc = refPosicion!!.get(Source.SERVER).await()
                if (!posDoc.exists()) {
                    // Fix Bug 1: el documento fue eliminado (atendido), actualizar estado
                    atendido = true
                    manejarAtendido()
                    return@launch
                }
                if (!isActive) return@launch
                val ts = posDoc.data?.get("timestamp") ?: return@launch
                val querySnapshot = refAula!!.collection("cola")
                    .whereLessThanOrEqualTo("timestamp", ts)
                    .get(Source.SERVER).await()
                if (!isActive) return@launch
                val posicion = querySnapshot.documents.size
                Log.d(TAG, "Posición en la cola: $posicion")
                when {
                    posicion > 1 -> estadoTurno = EstadoTurno.EnCola(posicion - 1)
                    posicion == 1 -> estadoTurno = EstadoTurno.EsTuTurno
                }
                terminarCarga()
                actualizarUI()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error al actualizar pantalla: ${e.message}")
                terminarCarga()
            }
        }
    }

    private suspend fun manejarAtendido() {
        Log.d(TAG, "La cola se ha vaciado tras ser atendido")
        recuperarUltimaPeticion()
        if (segundosEspera > 0 && tiempoEsperaRestante() > 0) {
            estadoTurno = EstadoTurno.Esperando(tiempoEsperaRestante())
            mostrarCronometro = true
            mostrarBotonActualizar = false
            mostrarError = false
            iniciarCronometro()
            actualizarUI()
        } else {
            Log.d(TAG, "Mostrando botón para volver a pedir turno")
            reiniciarCronometro()
            borrarUltimaPeticion()
            estadoTurno = EstadoTurno.VolverAEmpezar
            mostrarCronometro = false
            mostrarBotonActualizar = true
            mostrarError = false
            terminarCarga()
        }
    }

    private fun actualizarUI() {
        terminarCarga()
        when (estadoTurno) {
            is EstadoTurno.Esperando -> {
                mostrarCronometro = true
                mostrarBotonActualizar = false
                mostrarError = false
            }

            is EstadoTurno.Error -> {
                mostrarCronometro = false
                mostrarBotonActualizar = false
                mostrarError = true
            }

            else -> {
                mostrarCronometro = false
                mostrarBotonActualizar = false
                mostrarError = false
            }
        }
    }

    // MARK: - Botones de la pantalla de turno

    fun reintentar() {
        Log.d(TAG, "Reintentando conexión...")
        mostrarError = false
        iniciarCarga()
        desconectarListeners()

        val codigo = codigoAulaActual
        val nombre = nombreEfectivo

        // Siempre pasa por signInAnonymously para garantizar que el ID token está fresco,
        // independientemente de si uid ya existía. Devuelve el usuario cacheado si ya hay
        // sesión anónima abierta, pero refresca el token si está caducado.
        viewModelScope.launch {
            try {
                val result = withTimeout(20_000) {
                    mAuth.signInAnonymously().await()
                  }
                // Asegurar que el token de App Check y de Auth estén frescos antes de
                // reconectar, incluso si la sesión ya existía.
                refrescarTokens()
                uid = mAuth.currentUser?.uid ?: result.user?.uid
                actualizarAlumno(nombre)
                encolarAlumno(codigo)
              } catch (e: Exception) {
                Log.e(TAG, "Error al reintentar sign-in: ${e.message}")
                terminarCarga()
              }
          }
    }

    fun cancelar() {
        Log.d(TAG, "Cancelando...")
        reiniciarCronometro()
        desconectarListeners()
        abandonarCola()
    }

    fun actualizar() {
        if (ModoDemo.activo) {
            // Modo demo explícito: simula la progresión de turnos sin red.
            when {
                n > 0 -> estadoTurno = EstadoTurno.EnCola(n)
                n == 0 -> estadoTurno = EstadoTurno.EsTuTurno
                else -> estadoTurno = EstadoTurno.VolverAEmpezar
            }
            mostrarCronometro = false
            mostrarError = false
            n -= 1
            return
        }
        if (atendido) {
            Log.d(TAG, "Pidiendo nuevo turno")
            iniciarCarga()
            desconectarListeners()
            atendido = false
            pedirTurno = true
            encolando = false
            encolarAlumno(codigoAulaActual)
        } else {
            Log.d(TAG, "Ya tenemos turno")
        }
    }

    // MARK: - Cambio rápido de aula

    /// Cambia al aula indicada en el panel histórico: cierra la conexión actual
    /// (eliminando la posición del aula anterior) y solicita turno en el aula nuevo.
    /// Permanece en la pantalla de turno, sin volver a la pantalla inicial.
    fun cambiarDeAula(codigo: String) {
        val codigoNuevo = codigo.uppercase()
        if (codigoNuevo == codigoAulaActual) return

        Log.d(TAG, "Cambiando de aula: $codigoAulaActual -> $codigoNuevo")
        desconectarListeners()
        eliminarPosicionActual()

        // Estado interno para el aula nuevo (mismo flujo que actualizar())
        pedirTurno = true
        atendido = false
        encolando = false
        ultimaPeticion = null
        errorRed = false
        mostrarError = false
        estadoTurno = EstadoTurno.EnCola(0)
        codigoAulaActual = codigoNuevo
        codigoAula = codigoNuevo
        prefs.edit().putString("codigoAula", codigoNuevo).apply()
        reiniciarCronometro()

        iniciarCarga()

        viewModelScope.launch {
            try {
                // Timeout más holgado en arranque en frío: App Check + Auth pueden necesitar
                // renovar tokens de red simultáneamente tras días de inactividad.
                val result = withTimeout(20_000) {
                    mAuth.signInAnonymously().await()
                }
                // Asegurar que el token de App Check y de Auth estén frescos antes de
                // encolar en el aula nuevo.
                refrescarTokens()
                uid = mAuth.currentUser?.uid ?: result.user?.uid
                Log.d(TAG, "Registrado como usuario con UID: $uid")
                actualizarAlumno(nombreEfectivo)
                encolarAlumno(codigoNuevo)
            } catch (e: Exception) {
                Log.e(TAG, "Error al cambiar de aula: ${e.message}")
                errorRed = true
                estadoTurno = EstadoTurno.Error(
                    getApplication<Application>().getString(R.string.MENSAJE_ERROR_RED)
                )
                mostrarError = true
                terminarCarga()
            }
        }
    }

    /// Elimina la posición en el aula actual (best-effort, en segundo plano).
    private fun eliminarPosicionActual() {
        val posRef = refPosicion ?: return
        viewModelScope.launch {
            try {
                withTimeout(5_000) {
                    posRef.delete().await()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error al borrar de la cola: ${e.message}")
            }
        }
    }

    private fun abandonarCola() {
        mostrandoTurno = false
        codigoAulaActual = ""
        val posRef = refPosicion ?: return
        viewModelScope.launch {
            try {
                posRef.delete().await()
            } catch (e: Exception) {
                Log.e(TAG, "Error al borrar de la cola: ${e.message}")
            }
        }
    }

    fun desconectarListeners() {
        listenerAula?.remove(); listenerAula = null
        listenerCola?.remove(); listenerCola = null
        listenerPosicion?.remove(); listenerPosicion = null
        pantallaJob?.cancel(); pantallaJob = null
    }

    private fun desconectarListenerPosicion() {
        listenerPosicion?.remove()
        listenerPosicion = null
    }

    // MARK: - Cronómetro

    fun iniciarCronometro() {
        if (timerJob != null) return
        tickCronometro()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                tickCronometro()
            }
        }
    }

    fun reiniciarCronometro() {
        timerJob?.cancel()
        timerJob = null
        minutosRestantes = 0
        segundosRestantes = 0
        mostrarCronometro = false
    }

    private fun tiempoEsperaRestante(): Int {
        val ultima = ultimaPeticion ?: return -1
        val elapsedSeconds = maxOf(0L, (Date().time - ultima.time) / 1000)
        return (segundosEspera - elapsedSeconds).toInt()
    }

    private fun tickCronometro() {
        val restante = tiempoEsperaRestante()
        if (restante >= 0) {
            minutosRestantes = restante / 60
            segundosRestantes = restante % 60
        } else {
            reiniciarCronometro()
            borrarUltimaPeticion()
            estadoTurno = EstadoTurno.VolverAEmpezar
            mostrarCronometro = false
            mostrarBotonActualizar = true
            mostrarError = false
            atendido = true
        }
    }

    // MARK: - Última petición (tiempo de espera)

    private suspend fun recuperarUltimaPeticion() {
        if (uid == null || refAula == null) return
        try {
            val doc = refAula!!.collection("espera").document(uid!!).get().await()
            if (doc.exists()) {
                val ts = doc.get("timestamp") as? Timestamp
                ultimaPeticion = ts?.toDate()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al recuperar última petición: ${e.message}")
        }
    }

    private fun borrarUltimaPeticion() {
        ultimaPeticion = null
        if (uid == null || refAula == null) return
        viewModelScope.launch {
            try {
                refAula!!.collection("espera").document(uid!!).delete().await()
            } catch (e: Exception) {
                Log.e(TAG, "Error al borrar última petición: ${e.message}")
            }
        }
    }

    // MARK: - Propiedades internas del modo demo
    /// Contador del modo demo: arranca en 2 para simular el histórico de pantallas.
    var n = 2

    // MARK: - Duración mínima de carga

    fun iniciarCarga() {
        inicioCarga = System.currentTimeMillis()
        cargando = true
    }

    fun terminarCarga() {
        val transcurrido = System.currentTimeMillis() - inicioCarga
        val restante = duracionMinimaCarga - transcurrido
        if (restante > 0) {
            viewModelScope.launch {
                delay(restante)
                cargando = false
            }
        } else {
            cargando = false
        }
    }

    // MARK: - Histórico de aulas

    fun actualizarEtiquetaHistorico(id: String, etiqueta: String) {
        historicoAulas = AulaHistoricoRepo.actualizarEtiqueta(id, etiqueta, prefs)
    }

    fun eliminarDeHistorico(id: String) {
        historicoAulas = AulaHistoricoRepo.eliminar(id, prefs)
    }

    override fun onCleared() {
        super.onCleared()
        desconectarListeners()
        timerJob?.cancel()
        pantallaJob?.cancel()
        if (callbackRegistrado) {
            runCatching {
                connectivityManager.unregisterNetworkCallback(networkCallback)
             }
            callbackRegistrado = false
         }
     }

     // Refresca el token de App Check (Play Integrity) y el ID token de Auth
     // forzando la renovación contra el servidor. Tras días de inactividad ambos
     // tokens suelen estar caducados y el SDK solo los renueva si se pide una
     // renovación forzada; de lo contrario las peticiones a Firestore siguen con
     // un token expirado y fallan hasta que se cierra la app y se arranca de nuevo.
     //
     // Si el SDK rechaza la sesión (p. ej. la sesión guardada pertenece a otra
     // instancia del emulador), cierra la sesión y crea una cuenta anónima nueva.
     //
     // Returns: true si la sesión se recreó (es nueva); false si se mantuvo.
    private suspend fun refrescarTokens(): Boolean {
        runCatching {
            appCheck.getToken(true).await()
          }
        val currentUser = mAuth.currentUser ?: return false
        try {
            currentUser.getIdToken(true).await()
            return false
        } catch (e: Exception) {
            // Solo recrear la sesión si el token es inválido/caducado. Otros errores
            // (red, timeout) se ignoran para no cerrar la sesión guardada.
            // El SDK no mapea `INVALID_REFRESH_TOKEN` a una excepción específica: lo
            // entrega como FirebaseException cuyo mensaje indica el error.
            val mensaje = e.message ?: ""
            if (e !is FirebaseAuthInvalidUserException && !mensaje.contains("INVALID_REFRESH_TOKEN")) {
                Log.e(TAG, "No se pudo refrescar el token: $mensaje")
                return false
            }
            mAuth.signOut()
            return try {
                val nueva = mAuth.signInAnonymously().await()
                Log.i(TAG, "Sesión recreada tras fallo de renovación del token")
                nueva.user != null
            } catch (e2: Exception) {
                Log.e(TAG, "Error al recrear la sesión: ${e2.message}")
                false
            }
        }
       }

     companion object {
        private const val TAG = "ConexionViewModel"
      }
   }

