# Sonrisa Sana – Android (Kotlin)

Versión Android nativa del sistema web **Sonrisa Sana** (PHP + MySQL), escrita en
Kotlin con Jetpack Compose, conectada a la API del servidor.

## Cómo abrirlo y generar el APK

1. Abrir **Android Studio** → *File > Open* → seleccionar la carpeta `SonrisaSana`.
2. Esperar a que termine el *Gradle Sync* (descarga dependencias la primera vez; requiere internet).
   Si Android Studio ofrece actualizar AGP/Kotlin, puedes aceptar o ignorar.
3. Ejecutar en un emulador o teléfono: botón ▶ **Run 'app'**.
4. Generar el APK: *Build > Build App Bundle(s) / APK(s) > Build APK(s)*.
   El archivo queda en `app/build/outputs/apk/debug/app-debug.apk`.
   Para un APK firmado: *Build > Generate Signed App Bundle / APK…*.

Requisitos: Android Studio reciente (Ladybug o superior), JDK 17 (incluido en Android Studio).
El APK funciona desde Android 8.0 (API 26).

## Cómo se conecta (v1.1)

La app ya **no guarda datos en el teléfono**. Usa la misma API PHP (`api/index.php`) que la web y la
app de escritorio, así los tres comparten la base de datos MySQL.

1. En el login se escribe la dirección del servidor (la carpeta donde está `index.php`, por ejemplo
   `midominio.com/Public`) y el usuario y clave de la web (el admin por defecto es `admin`).
2. Cada 5 segundos la app revisa si hubo cambios (`snapshot` con versión), así lo que se crea,
   edita o borra en la web o en el escritorio aparece solo.
3. Las reglas las pone el servidor: horario ocupado, fechas pasadas, documento repetido, etc.
   Los errores salen en el mensaje de abajo.
4. Cancelar una cita la pasa a estado "cancelada" (el servidor no las borra).
5. Si se cierra la app hay que ingresar de nuevo (la sesión vive en el servidor).

Cambios en el código: se quitó Room (`Daos.kt`, `AppDatabase.kt`) y se agregó `data/ServidorApi.kt`;
`AppViewModel.kt` ahora lee y escribe por la API.

## Pendientes conocidos

- El teléfono necesita internet para todo (no hay modo sin conexión).
- Los errores de validación salen en el mensaje de abajo, no marcados campo por campo.
- `usesCleartextTraffic` está activo para poder probar con http; en producción dejar solo https.
