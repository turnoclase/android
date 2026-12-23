# AGENTS.md — TurnoClase Android

> **Fuente de verdad funcional:** el store `turnoclase-specs` vive en `../specs/` (`openspec store list`).
> Los specs de este repo son:
> - `../specs/openspec/specs/autenticacion-anonima/spec.md` (sesión anónima)
> - `../specs/openspec/specs/modelo-de-datos/spec.md` (esquema de Firestore)
> - `../specs/openspec/specs/gestion-de-aulas/spec.md` (aula del profesor)
> - `../specs/openspec/specs/cola-de-turnos/spec.md` (cola de turnos del alumno)
> - `../specs/openspec/specs/historial-de-aulas/spec.md` (historial del alumno)
>
> **La spec manda**: si el código y la spec difieren, primero se corrige la spec (o se crea una
> tarea de change) y después el código.

## Stack tecnológico

- **Lenguaje:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Backend:** Firebase (Auth, Firestore, App Check con Play Integrity, Cloud Functions)
- **Build:** Gradle 9.x, compileSdk 37, minSdk 24, targetSdk 37, Java 17
- **Despliegue:** Fastlane (lanes `capturas` y `playstore`)

## Dependencias externas

El fichero `private/android/keystore.properties` (del repositorio `private/`) es necesario para compilar en modo
release. Contiene la ruta al keystore y las contraseñas de firma. **Es solo lectura:** nunca leer ni exponer su
contenido; referirse a él únicamente por ruta.

## Comandos habituales

Todos los comandos se ejecutan desde `TurnoClase/`:

```bash
./gradlew assembleDebug      # Compilar en debug
./gradlew assembleRelease    # Compilar en release (requiere keystore del repo private/)
./gradlew test               # Tests unitarios (sin red)
./gradlew connectedAndroidTest  # Tests instrumentados (requiere emulador + emuladores de Firebase)
./gradlew clean              # Limpiar build
```

## Tests

Hay dos flujos de tests **separados** en este repo. Nunca mezclarlos en un mismo commit.

### Flujo 1 — Test auténtico (contra emuladores de Firebase)

El modo auténtico de las apps conectado a la suite de emuladores de Firebase (Auth `9099`,
Firestore `8080`, Functions `5001`, UI `4000`) — nunca contra producción.

**Precondiciones**

- Emuladores arrancados desde el repo `backend/`:
  `firebase emulators:start --only auth,firestore,functions`
  (ver `../backend/AGENTS.md`; puertos y precondiciones documentados ahí).
- Emulador Android (o dispositivo) conectado vía `adb devices`.
- **Android 17 (SDK 37)+**: las apps de debug/test declaran y solicitan en tiempo de ejecución
  `android.permission.ACCESS_LOCAL_NETWORK` en el manifiesto de debug (`src/debug/AndroidManifest.xml`),
  porque desde Android 17 el acceso a la red local (p. ej. a los emuladores en `10.0.2.2`) está restringido.
- Los tests instrumentados otorgan ese permiso a la app antes de lanzarla mediante
  `PermisoRedLocalRule` (`src/androidTest/.../PermisoRedLocalRule.kt`), que es un no-op en SDK 36 y anteriores.

**Comandos** (desde `TurnoClase/`)

```bash
./gradlew test               # Tests unitarios offline (AulaHistoricoRepo, Nombres, geometría...)
./gradlew connectedAndroidTest  # Tests instrumentados contra los emuladores
```

Con varias máquinas virtuales, limitar a una sola con `ANDROID_SERIAL=emulator-55XX`:

```bash
ANDROID_SERIAL=emulator-5556 ./gradlew connectedAndroidTest
```

Clases relevantes:

- `ConexionEmuladoresTest` — conexión a los emuladores (Auth/Firestore/Functions).
- `AlumnoFeatureTest` / `ProfesorFeatureTest` — flujos de punta a punta (entrar → turno →
  ser atendido; crear aula vía Functions → encolar → atender) contra los emuladores.

Notas:

- El seed de `total/aulas` (contador global de aulas) para `ProfesorFeatureTest` lo gestiona el
  propio test en su `init`, mediante una instancia nombrada independiente "seed" de Firebase —
  no hay que tocar la instancia por defecto de la app.
- En un emulador fresco, la función `nuevoCodigo` devuelve `{ codigo: "?" }` si el documento
  `total/aulas` no existe; por eso el test del profesor siembra ese documento antes de que
  la app arranque.

### Flujo 2 — Demo/capturas de pantalla (Fastlane)

Las capturas (Fastlane) se generan con el modo demo explícito — un argumento de lanzamiento
(`demoMode=true`) que la app lee al arrancar, nunca por detección de tests ni por pistas de red.
El demo usa datos de muestra (BE131, PIN 1234, etc.) y no toca Firebase ni la red.

**Comando** (desde `TurnoClase/`, requiere emulador Android conectado):

```bash
./gradlew connectedAndroidTest
```

`MainActivityTest` genera las capturas con Screengrab (`01-PantallaLogin`…`05-Terminado`).
Las capturas resultantes alimentan las lanes `capturas` de Fastlane; no editarlas a mano.

## Estructura del proyecto

```
TurnoClase/
├── build.gradle            # Configuración raíz (versiones SDK compartidas)
├── settings.gradle         # Módulos incluidos
├── turnoclase/             # Módulo app alumno (com.jaureguialzo.turnoclase)
├── turnoclaseprofesor/     # Módulo app profesor (com.jaureguialzo.turnoclaseprofesor)
└── libs/                   # Repositorio Maven local
```

## Convenciones

- El código fuente está en `src/main/java/` de cada módulo (Kotlin).
- Los recursos de Firebase (`google-services.json`) están incluidos en cada módulo; no regenerarlos sin motivo.
- Las dependencias de Firebase se gestionan mediante el BOM (`firebase-bom`).
- No modificar `local.properties` ni los ficheros de caché de Gradle (`.gradle/`).

## Commits

- Mensaje en español, en imperativo y conciso.
- Un commit por característica o cambio cohesionado.
- No incluir ficheros de caché, build artifacts ni ficheros generados.
- **Antes de hacer el commit**, verificar que el proyecto compila (`./gradlew assembleDebug`).

## Consideraciones para agentes

- El repo `private/` es independiente y está en `../../private/` relativo a `TurnoClase/`; referenciarlo solo por ruta.
- No incluir nunca claves, keystores ni credenciales en el código fuente.
- Al modificar código que implementa un spec de este repo, sincronizar la spec y el código en el mismo commit.
