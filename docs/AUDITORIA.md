# AMA — Resumen para una auditoría externa

Fecha: 2-12-2026. Versión revisada: 3.2.6 (`ama.version`), rama `develop`.
Este documento resume lo que un auditor necesita saber: permisos, red, datos, entradas externas y dependencias.
Cada punto enlaza a su fuente. Lo que no está comprobado aparece como **por confirmar**.

## 1. Resumen

| Tema | Situación |
|---|---|
| Permisos que se piden al usuario | Ninguno |
| Permisos declarados en Android | Solo `VIBRATE`, un permiso normal que Android concede sin preguntar |
| Red | Ninguna. La app no declara `INTERNET` y el código no abre conexiones |
| Servicios externos | Ninguno: sin analítica, sin anuncios y sin informes de fallos remotos |
| Cuentas y datos personales | Sin cuentas. El único dato personal posible es el nombre o apodo que el jugador escribe |
| Datos que salen del dispositivo | Solo lo que el jugador envía a mano con el menú Compartir: una partida o el registro de errores |
| Registro de errores | Local, sin nombres, sin rutas y sin el texto de las partidas |
| Dependencias | Versiones fijadas en un catálogo. Wrapper de Gradle con suma SHA-256 |
| Licencia | `AGPL-3.0-or-later`. Fuentes tipográficas con SIL Open Font License 1.1 |

## 2. Permisos

**Android.** El manifiesto (`androidApp/src/main/AndroidManifest.xml`) declara un solo permiso:
- `android.permission.VIBRATE`: una vibración corta al mover (`GUIA.md` §10, mejora 20). Es un permiso normal. Android no pregunta al usuario.

El manifiesto final de la compilación de depuración añade otro permiso:
- `app.zor.ama.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. Lo añade la biblioteca AndroidX. Es propio de la app y no da acceso a nada fuera de ella.

**Por confirmar:** el manifiesto final de la compilación release. Debe tener los mismos permisos.

**Escritorio.** Una aplicación JVM normal. No pide permisos al sistema. Solo escribe en su carpeta de datos (sección 4).

**Regla del proyecto.** El registro de errores no añade permisos (`GUIA.md` §10, mejora 25). La revisión 8c comprobó en el APK que el único permiso seguía siendo `VIBRATE` ([SEGUIMIENTO.md](SEGUIMIENTO.md), fase 8c).

## 3. Red

- La app no declara el permiso `INTERNET`.
- El código no usa clases de red (`java.net`, clientes HTTP ni sockets). Comprobado con `git grep` el 2-12-2026.
- Las fuentes tipográficas, la imagen del menú y la canción van dentro de la app. No se descargan.
- El reto del día no necesita red: la semilla sale de la fecha del dispositivo (`GUIA.md` §10, mejora 16).
- El desafío entre dos personas tampoco: viaja como fichero, con el menú Compartir (`GUIA.md` §8).
- El proyecto no tiene CI ni servidores ([TECNOLOGIA.md](TECNOLOGIA.md)).

## 4. Datos que se guardan y dónde

| Dato | Fichero | Contenido personal |
|---|---|---|
| Partidas | `partidas/` (un fichero JSON por partida) | El nombre del jugador (`player`) y el de quien envió un desafío (`challengeFrom`), si existen |
| Ajustes | `ajustes.json` | El nombre del jugador, si lo escribió |
| Estadísticas | `estadisticas.json` | Ninguno: resultados de partidas terminadas |
| Registro de errores | `registro/ama.log` y `registro/ama.1.log` | Ninguno (sección 5) |
| Partida antigua | `partida.json` | Solo si existe de una versión antigua. La app la migra a `partidas/` |

**Carpetas**
- **Android:** el almacenamiento privado de la app (`filesDir`). Otras apps no lo pueden leer.
- **Windows:** `%APPDATA%\AMA`.
- **Linux:** `$XDG_DATA_HOME/ama`, o `~/.local/share/ama` si esa variable no existe.

**Ficheros de envío (Android).** «Enviar» escribe una copia en la caché de la app, carpeta `enviar/`.
Solo esa carpeta está abierta al `FileProvider` (`file_paths.xml`), y solo para la app que el jugador elige.
**Por confirmar:** cuándo se borra esa copia. Hoy queda en la caché hasta el siguiente envío o hasta que Android limpie la caché.

**Copia de seguridad de Android.** El manifiesto tiene `android:allowBackup="true"`.
Si el usuario tiene activada la copia de seguridad del sistema, Android puede copiar las partidas y los ajustes.
**Por decidir:** si la entrega mantiene esa opción, o si la desactiva o la limita con reglas de copia.

**El nombre del jugador.** Es opcional y está vacío por defecto. Solo admite letras y números, hasta 10 caracteres.
Sirve para mostrarlo en el resultado compartido y en los desafíos (`GUIA.md` §10, mejora 25).

## 5. Registro de errores

Reglas en `GUIA.md` §10, mejora 25. Decidido en la fase 8c ([PLAN.md](PLAN.md), fase 8c).

- **Para qué:** dar soporte a distancia. Si algo falla, el jugador envía el registro al autor.
- **Dónde:** `ama.log` en la carpeta `registro`. Al llegar al tamaño máximo pasa a `ama.1.log`. Como mucho, dos ficheros.
- **Tamaño máximo por fichero:** 100, 200 (por defecto), 500 o 1000 KB.
- **Niveles:**
  - ERROR (por defecto): el arranque, fallos de guardado y de lectura, ficheros que no se abren y excepciones no controladas.
  - INFO: además, medallas ganadas y desafíos enviados o recibidos.
  - DEBUG: además, partidas ganadas o perdidas, con semilla, nivel, jugadas, pistas y tiempo.
- **El arranque** escribe la versión de la app, el sistema y el modelo del dispositivo.
- **Lo que nunca escribe:**
  - el nombre del jugador ni el de quien desafía;
  - el texto de las partidas ni las jugadas;
  - nombres de ficheros ni rutas;
  - el mensaje de una excepción. Solo su clase y su traza.
- **Cómo sale del dispositivo:** solo con «Enviar registro», en una pantalla avanzada. Usa el menú Compartir (Android) o el diálogo de guardar (escritorio).

**Pruebas automáticas.** Varios tests de `shared` (`AppLogTest`, `AppStateLogTest`, `CrashLoggingTest`) provocan errores con un nombre dentro del mensaje o de la ruta.
Después comprueban que ese nombre no aparece en el registro.

## 6. Entradas externas revisadas (fase 8c)

La fase 8c revisó todo lo que entra desde fuera de la app ([PLAN.md](PLAN.md), fase 8c; [FASE-8b.md](FASE-8b.md)).

| Entrada | Riesgo | Medida | Estado |
|---|---|---|---|
| Nombre del jugador (D6) | Caracteres raros, textos largos, letras descompuestas | Solo letras y números, hasta 10. Las letras con tilde descompuestas se juntan. El nombre que llega en una partida se limpia con la misma regla | Cerrado (23-11-2026) |
| Fichero de partida recibido | Fichero mal formado o manipulado | El guardado comprueba sus reglas al leerse y repite el historial (`GUIA.md` §8). Un fichero que no las cumple da un error de guardado. La versión de formato desconocida es un error | Cerrado |
| Fichero con rangos absurdos | Bloqueo del hilo durante segundos | Límite de 20 retos y de nivel 15 en la configuración del generador. `restore` no ejecuta el generador | Cerrado (19-11-2026, hallazgos 9 a 11 de [backend_01](revisiones/backend_01/LISTA-UNICA-HALLAZGOS.md)) |
| Fichero con un historial muy largo | Apertura lenta: 4,1 s con 20 001 eventos (revisión `xhigh` del 20-11-2026) | El historial se repite en tiempo lineal (`HistoryTracker`) | Cerrado (21-11-2026) |
| Tipo de fichero (D7) | Con `.json`, WhatsApp abría AMA para cualquier JSON | Fichero `.ama` con un tipo propio, `application/vnd.zor.ama+json`. Solo se acepta `.ama` | Cerrado (24-11-2026) |
| Dirección del fichero recibido (S1) | La actividad leía cualquier `EXTRA_STREAM` con los permisos de AMA | Solo se aceptan direcciones `content://` que no sean del proveedor propio (`isReadableSource`). Test `IncomingFileTest` | Cerrado (24-11-2026) |
| Estadísticas con valores desconocidos | Un nivel desconocido borraba las estadísticas | Los valores desconocidos se convierten en valores conocidos | Cerrado (24-11-2026) |
| Fichero de la biblioteca ilegible | Cierre de la app o lista vacía | La partida sale como «partida dañada» y la app sigue | Cerrado (21-11-2026) |

**Componentes exportados (Android)**
- `MainActivity`: exportada, porque es la actividad de inicio. Recibe `VIEW` y `SEND` solo para el tipo propio de AMA.
- `GameFileProvider`: no exportado. Da permiso temporal solo al fichero enviado.

## 7. Dependencias

Todas las versiones están fijadas en `gradle/libs.versions.toml`. Ninguna usa rangos de versiones.

| Dependencia | Versión | Uso |
|---|---|---|
| Kotlin (compilador y biblioteca estándar) | 2.4.21 | Todo el código |
| Compose Multiplatform (runtime, foundation, ui, resources) | 1.12.2 | Interfaz |
| Compose Material 3 | 1.12.0-alpha03 | Interfaz. **Es una versión alfa** |
| `kotlinx-serialization-json` | 1.13.0 | Formato de guardado en `core` |
| `kotlinx-coroutines-swing` | 1.11.0 | Escritorio |
| AndroidX Activity Compose | 1.13.0 | Android |
| AndroidX Lifecycle (ViewModel y runtime de Compose) | 2.11.0 | Ciclo de vida y reloj |
| Android Gradle Plugin | 9.5.1 | Compilación Android |
| Gradle (wrapper) | 9.9.1 | Compilación. Descarga con suma SHA-256 fijada |
| JUnit | 5.14.4 | Tests de `core` y `shared` (no va en la app) |
| JUnit 4 y AndroidX Test Runner | 4.13.2 y 1.7.0 | Tests en el dispositivo (no van en la app) |

- `core` solo depende de la biblioteca estándar de Kotlin y de `kotlinx-serialization-json`.
- No hay bibliotecas de red, analítica, anuncios ni informes de fallos.
- Los repositorios de dependencias son Google Maven (limitado a `androidx`, `com.android` y `com.google`), Maven Central y el portal de plugins de Gradle.
- La tecnología y sus motivos están en [TECNOLOGIA.md](TECNOLOGIA.md).

## 8. Pruebas y revisiones

- **Pruebas automáticas:** `./gradlew test` ejecuta 503 tests en `core` y 393 en `shared`, sin fallos (2-12-2026).
  Cada regla de `GUIA.md` debe tener un test en `core` que la cite.
- **Pruebas manuales:** en el emulador (Android 15), en varios móviles Android y en el escritorio Linux. El detalle está en [SEGUIMIENTO.md](SEGUIMIENTO.md).
- **Revisiones de código:** una revisión al cerrar cada fase o grupo de versiones. Los informes están en [revisiones/](revisiones/):
  - [backend_01/](revisiones/backend_01/): revisión previa a la pantalla de juego, con 51 hallazgos (18-11-2026).
  - [versiones_1.1-2.1/](revisiones/versiones_1.1-2.1/): hallazgos de las revisiones de la 2.1 (20-11-2026).
  - [REVISION-3.x.md](revisiones/REVISION-3.x.md) y [PLAN-REVISION-3.x.md](revisiones/PLAN-REVISION-3.x.md): versiones 3.0 a 3.2 (29-11-2026).
  - [revision-develop-2026-11-30.md](revisiones/revision-develop-2026-11-30.md) y su [plan](revisiones/PLAN-REVISION-DEVELOP-2026-11-30.md) (30-11-2026).
  - [revision-develop-contra-main-2026-12-01.md](revisiones/revision-develop-contra-main-2026-12-01.md): revisión con verificación de cada hallazgo (1-12-2026).
- La revisión de seguridad de la fase 8c no tiene un informe propio. Sus resultados están en `PLAN.md`, `FASE-8b.md` y `SEGUIMIENTO.md`.

## 9. Lo que falta

**Pruebas a mano pendientes** (fase 8c, [SEGUIMIENTO.md](SEGUIMIENTO.md)):
- Abrir un `.ama` desde el correo y desde un gestor de ficheros.
- El menú Compartir de un `.ama` desde otra app.
- El instalador de Windows (MSI), con el registro y la carpeta de datos.

**Límites conocidos y aceptados**
- Si otra app entrega el `.ama` como `application/octet-stream`, AMA no aparece como destino. Es un límite del filtro por tipo.
- Dos nombres que empiezan igual en sus 10 primeros caracteres quedan iguales (`GUIA.md` §10, mejora 25). El nombre no identifica a la persona.
- Si `estadisticas.json` no se puede leer, el siguiente resultado lo sobrescribe. Pendiente por decisión del autor ([SEGUIMIENTO.md](SEGUIMIENTO.md)).

**Para la entrega (fase 8)**
- APK firmado con una clave fuera del repositorio. Hoy solo existe el APK de depuración.
- Instalador de Windows sin firma: Windows mostrará el aviso de SmartScreen.
- Decidir la copia de seguridad de Android (`allowBackup`, sección 4).
- Revisar el manifiesto final de la compilación release (sección 2).
- Sustituir Compose Material 3 alfa por una versión estable, si existe una compatible. **Por confirmar.**

**Por confirmar**
- Cuándo se borra la copia de un envío en la caché (sección 4).
- No hay verificación de dependencias de Gradle (`verification-metadata.xml`). Solo el wrapper lleva suma SHA-256.
- No se ha hecho un análisis automático de vulnerabilidades de las dependencias.
