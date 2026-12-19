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
./gradlew test               # Tests unitarios
./gradlew connectedAndroidTest  # Tests de instrumentación (requiere emulador)
./gradlew clean              # Limpiar build
```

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
