# AMA — Resumen para una auditoría externa

Fecha: 29-12-2026. Versión revisada: 3.5.2 (`ama.version`), rama `develop`, commit `e9f7b8a`.
El código que se ejecuta es el de la etiqueta `v3.5.2`. Después solo han cambiado comentarios, tests, documentos y tareas de compilación.
Este documento resume lo que un auditor necesita saber: permisos, red, datos, entradas externas, dependencias y publicación.
Cada sección nombra su fuente. Lo que no está comprobado aparece como **por confirmar**.

## 1. Resumen

| Tema | Situación |
|---|---|
| Permisos que se piden al usuario | Ninguno |
| Permisos declarados en Android | Solo `VIBRATE`, un permiso normal que Android concede sin preguntar |
| Red | Ninguna. La app no declara `INTERNET` y el código no abre conexiones |
| Servicios externos de la app | Ninguno: sin analítica, sin anuncios y sin informes de fallos remotos |
| Cuentas y datos personales | Sin cuentas. El jugador solo puede escribir un nombre o apodo |
| Contenido personal del autor | Va dentro del APK de los padres y de las compilaciones locales. No está en Git ni en los instaladores públicos (sección 5) |
| Datos que salen del dispositivo | Lo que el jugador envía a mano: una partida, un resultado o el registro. Además, la copia de seguridad de Android, si está activada (sección 4) |
| Registro de errores | Local, sin nombres, sin rutas y sin el texto de las partidas |
| Dependencias | Versiones directas fijadas en un catálogo. Wrapper de Gradle con suma SHA-256. Las bibliotecas de Gradle no tienen verificación de sumas (sección 11) |
| GitHub | Repositorio público, con una Release de demostración. Siete workflows sin contenido personal. Solo uno usa secrets: la clave de demostración (sección 9) |
| Licencia | [`AGPL-3.0-or-later`](../LICENSE). Fuentes tipográficas con SIL Open Font License 1.1 ([licencias/](licencias/)) |

## 2. Permisos

**Android.** El manifiesto (`androidApp/src/main/AndroidManifest.xml`) declara un solo permiso:
- `android.permission.VIBRATE`: una vibración corta al mover (`GUIA.md` §10, mejora 20). Es un permiso normal. Android no pregunta al usuario.

El manifiesto final añade otro permiso:
- `app.zor.ama.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. Lo añade la biblioteca AndroidX. Es propio de la app y no da acceso a nada fuera de ella.

Comprobado en los manifiestos finales de `release`, `demo` y `debug` (29-12-2026) y en el APK firmado de la entrega (28-12-2026). Los cuatro tienen los mismos dos permisos. En `demo`, el segundo empieza por `app.zor.ama.demo`.

**Escritorio.** Una aplicación JVM normal. No pide permisos al sistema. Escribe en su carpeta de datos (sección 4) y en el fichero que el jugador elige al enviar.

**Regla del proyecto.** El registro de errores no añade permisos (`GUIA.md` §10, mejora 25).

## 3. Red

- La app no declara el permiso `INTERNET`.
- El código no usa clases de red (`java.net`, clientes HTTP ni sockets). Comprobado con `git grep` el 29-12-2026.
- Las dependencias de la compilación `release` de Android no incluyen ninguna biblioteca de red (29-12-2026).
- Las fuentes tipográficas, las imágenes, la canción y el vídeo van dentro de la app. No se descargan.
- La biblioteca AndroidX `emoji2` puede pedir la fuente de emojis al proveedor de fuentes del sistema. La app no abre esa conexión.
- El reto del día no necesita red: la semilla sale de la fecha del dispositivo (`GUIA.md` §10, mejora 16).
- El desafío entre dos personas tampoco: viaja como fichero, con el menú Compartir (`GUIA.md` §8).
- El proyecto no tiene servidores propios. GitHub Actions solo repite los tests y genera ficheros de demostración (sección 9).

## 4. Datos que se guardan y dónde

| Dato | Fichero | Contenido personal |
|---|---|---|
| Partidas | `partidas/` (un fichero JSON por partida) | El nombre del jugador (`player`) y el de quien envió un desafío (`challengeFrom`), si existen |
| Ajustes | `ajustes.json` | El nombre del jugador, si lo escribió |
| Estadísticas | `estadisticas.json` | Ninguno: resultados de partidas terminadas |
| Registro de errores | `registro/ama.log` y `registro/ama.1.log` | Ninguno (sección 6) |
| Partida antigua | `partida.json` | Solo si existe de una versión antigua. La app la migra a `partidas/` |

**Carpetas**
- **Android:** el almacenamiento privado de la app (`filesDir`). Otras apps no lo pueden leer.
- **Windows:** `%APPDATA%\AMA`.
- **Linux:** `$XDG_DATA_HOME/ama`, o `~/.local/share/ama` si esa variable no existe.
- **macOS:** `~/Library/Application Support/AMA`.

**Caché privada (Android).** La app escribe en ella tres cosas:
- `enviar/`: la última partida enviada (`ama-partida.ama`) y el último registro enviado (`ama.log`).
- `presentacion.wav`: la canción del menú, porque el reproductor de Android necesita un fichero.
- `personal/video.mp4`: el vídeo del Rincón secreto, por el mismo motivo.

La app no borra estos ficheros. Cada escritura sustituye a la anterior. Android puede limpiar la caché.
Solo la carpeta `enviar/` está abierta al `FileProvider` (`file_paths.xml`), y solo para la app que el jugador elige.

**Resultado compartido.** «Compartir resultado» envía un texto con el resultado, que lleva el nombre del jugador si existe (`GUIA.md` §10, mejora 17). En escritorio, el texto va al portapapeles.

**Partida enviada.** El fichero `.ama` lleva el nombre del jugador y el de quien desafía, si existen (`GUIA.md` §8).

**Copia de seguridad de Android.** El manifiesto tiene `android:allowBackup="true"` y no tiene reglas de copia. La versión entregada también.
Si el usuario tiene activada la copia del sistema, Android puede copiar las partidas, los ajustes, las estadísticas y el registro. La caché no entra en la copia.
El autor mantiene esta opción (28-12-2026). Así, un móvil nuevo puede recuperar las partidas desde la copia.

**El nombre del jugador.** Es opcional y está vacío por defecto. Solo admite letras y números, hasta 10 caracteres.
Sirve para mostrarlo en el resultado compartido y en los desafíos (`GUIA.md` §10, mejora 25).

## 5. Contenido personal del autor

Reglas en `GUIA.md` §10, mejoras 23, 33 a 35 y 37 a 39.

- **Qué es:** la carta, las fotos, las fechas, la canción, el vídeo y la imagen del menú. En Android, esa imagen es también el icono. Además, la dedicatoria y los nombres del título de la ventana.
- **Dónde está:** en la carpeta `personal/` y en `local.properties`. Git ignora los dos.
- **Sin esa carpeta,** la compilación usa [personal-ejemplo/](../personal-ejemplo/LEEME.md), con contenido inventado.
- **En el APK de los padres** va dentro y sin cifrar. Quien tenga ese APK puede extraerlo. Por eso se compila en local y no se publica.
- **En una compilación local de demostración** (`assembleDemo`) también va dentro, si existe la carpeta `personal/`. Comprobado en un APK local el 29-12-2026. Ese APK tampoco se publica: los instaladores públicos salen solo de GitHub Actions.
- **En el registro** no entra ningún nombre de fichero ni texto de este contenido.
- **En Git:** el historial no contiene `personal/`, `local.properties` ni claves (`*.jks`, `*.keystore`). Comprobado con `git log --all` el 29-12-2026, con todas las ramas de GitHub.

## 6. Registro de errores

Reglas en `GUIA.md` §10, mejora 25. Se hizo en la fase 8 ([PLAN.md](PLAN.md)).

- **Para qué:** dar soporte a distancia. Si algo falla, el jugador envía el registro al autor.
- **Dónde:** `ama.log` en la carpeta `registro`. Al llegar al tamaño máximo pasa a `ama.1.log`. Como mucho, dos ficheros.
- **Tamaño máximo por fichero:** 100, 200 (por defecto), 500 o 1000 KB.
- **Niveles:**
  - ERROR (por defecto): el arranque, fallos de guardado y de lectura, ficheros que no se abren y excepciones no controladas.
  - INFO: además, medallas ganadas y desafíos enviados o recibidos, con su semilla.
  - DEBUG: además, partidas ganadas o perdidas, con semilla, nivel, retos, jugadas, mínimo, pistas y tiempo.
- **El arranque** escribe la versión de la app, el sistema y el modelo del dispositivo.
- **Lo que nunca escribe:**
  - el nombre del jugador ni el de quien desafía;
  - el texto de las partidas ni las jugadas;
  - nombres de ficheros ni rutas;
  - el mensaje de una excepción. Solo su clase y su traza.
- **Cómo sale del dispositivo:** con «Enviar registro», en una pantalla avanzada. Usa el menú Compartir (Android) o el diálogo de guardar (escritorio). La copia de seguridad de Android también puede incluirlo (sección 4).

**Pruebas automáticas.** Varios tests de `shared` (`AppLogTest`, `AppStateLogTest`, `CrashLoggingTest`) provocan errores con un nombre dentro del mensaje o de la ruta.
Después comprueban que ese nombre no aparece en el registro.

## 7. Entradas externas revisadas (fase 8)

La fase 8 (antes 8c) revisó todo lo que entra desde fuera de la app ([PLAN.md](PLAN.md), fase 8; [COMO-SE-HIZO.md](COMO-SE-HIZO.md), sección 6.5).
El diagrama [abrir una partida recibida](https://danielfgit.github.io/ama/arquitectura/#/view/abrir/) muestra los controles en orden y cada rechazo.

| Entrada | Riesgo | Medida | Estado |
|---|---|---|---|
| Nombre del jugador (D6) | Caracteres raros, textos largos, letras descompuestas | Solo letras y números, hasta 10. Las letras con tilde descompuestas se juntan. El nombre que llega en una partida se limpia con la misma regla | Cerrado (23-11-2026) |
| Fichero de partida recibido | Fichero mal formado o manipulado | El guardado comprueba sus reglas al leerse y repite el historial (`GUIA.md` §8). Un fichero que no las cumple da un error de guardado. La versión de formato desconocida es un error | Cerrado |
| Fichero muy grande | Memoria llena | Límite de 1 MB. La lectura se detiene al pasar el límite, también si el tamaño no se conoce (`readBounded`) | Cerrado |
| Fichero con rangos absurdos | Bloqueo del hilo durante segundos | Límite de 20 retos y de nivel 15 en la configuración del generador (`GameGeneratorTest`, `SaveFormatTest`). `restore` no ejecuta el generador | Cerrado (19-11-2026) |
| Fichero con un historial muy largo | Apertura lenta: unos 4 s con 20 001 eventos | El historial se repite en tiempo lineal (`HistoryTracker`), en unos 65 ms. Lo comprueba `PerformanceTest` | Cerrado (21-11-2026) |
| Tipo de fichero (D7) | Con `.json`, WhatsApp abría AMA para cualquier JSON | Fichero `.ama` con un tipo propio, `application/vnd.zor.ama+json`. Otra extensión se rechaza. Un nombre sin extensión pasa, y decide la comprobación del guardado | Cerrado (24-11-2026) |
| Dirección del fichero recibido (S1) | La actividad leía cualquier `EXTRA_STREAM` con los permisos de AMA | Solo se aceptan direcciones `content://` que no sean del proveedor propio (`isReadableSource`). Test `IncomingFileTest` | Cerrado (24-11-2026) |
| Estadísticas con valores desconocidos | Un nivel desconocido borraba las estadísticas | Los valores desconocidos se convierten en valores conocidos | Cerrado (24-11-2026) |
| Estadísticas que no se pueden leer (fallo de lectura) | El siguiente resultado las sobrescribía | La app vuelve a leer el fichero antes de escribir. Si sigue sin poder, avisa y no escribe | Cerrado (22-12-2026, versión 3.5.2) |
| Fichero de la biblioteca ilegible | Cierre de la app o lista vacía | La partida sale como «Partida dañada» y la app sigue | Cerrado (21-11-2026) |

**Componentes de la compilación `release` (Android)**
- `MainActivity`: exportada, porque es la actividad de inicio. Recibe `VIEW` y `SEND` solo para el tipo propio de AMA.
- `GameFileProvider`: no exportado. Da permiso temporal solo al fichero enviado.
- `ProfileInstallReceiver` (AndroidX): exportado, pero exige el permiso `DUMP`. Las apps normales no lo tienen.
- `InitializationProvider` (AndroidX) y `AndroidContextProvider` (Compose): no exportados.

La compilación `debug` añade dos actividades de vista previa exportadas. No están en `release` ni en `demo`.

## 8. Dependencias

Las versiones de las dependencias directas están fijadas en [`gradle/libs.versions.toml`](../gradle/libs.versions.toml). Ninguna usa rangos. [TECNOLOGIA.md](TECNOLOGIA.md) explica los motivos.

| Dependencia | Uso | Va en la app |
|---|---|---|
| Kotlin (compilador y biblioteca estándar) | Todo el código | Sí (la biblioteca) |
| Compose Multiplatform (runtime, foundation, ui, resources y anotaciones de vista previa) | Interfaz | Sí |
| Compose Material 3 | Interfaz. **Es una versión alfa** | Sí |
| `kotlinx-serialization-json` | Formato de guardado en `core` | Sí |
| `kotlinx-coroutines-swing` | Escritorio | Sí (escritorio) |
| Runtime de Java (Temurin 25) y Skia | Los instaladores de escritorio los llevan dentro | Sí (escritorio) |
| AndroidX Activity Compose | Android | Sí (Android) |
| AndroidX Lifecycle (ViewModel y runtime de Compose) | Ciclo de vida y reloj | Sí |
| Android Gradle Plugin | Compilación Android | No |
| Gradle (wrapper) | Compilación. Descarga con suma SHA-256 fijada | No |
| JUnit 5, JUnit 4 y AndroidX Test Runner | Tests | No |
| AsciidoctorJ y `asciidoctorj-pdf` | Manual de usuario | No |
| LikeC4 (Node.js), con las versiones de `package-lock.json` | Diagramas de arquitectura | No |

- `core` solo depende de la biblioteca estándar de Kotlin y de `kotlinx-serialization-json`.
- No hay bibliotecas de red, analítica, anuncios ni informes de fallos.
- Las dependencias transitivas no están en el catálogo, y no hay fichero de bloqueo de Gradle. Un ejemplo es `kotlinx-coroutines` en Android.
- Los repositorios de dependencias son Google Maven (limitado a `androidx`, `com.android` y `com.google`), Maven Central y el portal de plugins de Gradle.
- LikeC4 viene de npm. `package-lock.json` fija la versión y la suma de cada paquete. La instalación no ejecuta scripts (`--ignore-scripts`).
- Las imágenes de los diagramas se dibujan solo en local, con un navegador que descarga Playwright.
- Dependabot propone cada semana versiones nuevas de las acciones de GitHub. No vigila las dependencias de Gradle ni las de npm.

## 9. GitHub y publicación

El detalle de cada workflow está en [WORKFLOWS.md](WORKFLOWS.md).

- **Repositorio público.** Todo lo que está en Git lo puede leer cualquiera.
- **Ramas:** `main` y `develop` no tienen protección en GitHub (29-12-2026).
- **Siete workflows:** `ci`, `installers`, `preview`, `release`, `manual`, `diagrams` y `pages`.
- **Secrets:** solo la clave que firma el APK de demostración, en el *environment* `demo-signing`, limitado a `main` y a las etiquetas `v*`. La clave de los padres no está en GitHub.
- **Sin `personal/`.** `preview` y `release` comprueban que esa carpeta no existe antes de publicar. Usan el token temporal que da GitHub.
- **Permisos:** solo lectura por defecto. Solo los jobs que publican tienen más: `contents: write`, o `pages: write` e `id-token: write`.
- **Acciones:** solo de `actions/*` y `gradle/*`, fijadas por SHA.
- **Instaladores públicos:** son de demostración y llevan `SHA256SUMS.txt`. El APK se firma con la clave de demostración, pero el de la Release 3.5.2 es anterior y no está firmado. El MSI no tiene firma y el DMG solo tiene firma «ad hoc».
- **Release pública:** «AMA 3.5.2», del 28-12-2026, con `.apk`, `.deb`, `.dmg`, `.msi` y las sumas. No lleva el manual, porque es anterior a él. La vista previa `preview`, del 29-12-2026, sí lo lleva, y su APK está firmado.
- **Manual de usuario y diagramas:** están publicados en GitHub Pages. No llevan datos personales ni cargan nada de internet.
- **APK de los padres:** se compila y se firma en local. La clave está fuera del repositorio: se guarda en local y Git la ignora.

## 10. Pruebas y revisiones

- **Pruebas automáticas (28-12-2026, sin fallos):** 545 tests en `core`, 463 en `shared` y 11 en `desktopApp`. Además, 9 tests de tiempo con `./gradlew :core:performanceTest` (29-12-2026, sin fallos).
  El workflow `ci` también pasó en `develop` y en `main` el 28-12-2026.
  Cada regla de `GUIA.md` debe tener un test en `core` que la cite.
- **Límite de esas pruebas:** los tests de `shared` corren en la JVM de escritorio. El código propio de Android (`androidMain`) no tiene tests automáticos. Se prueba a mano.
- **Pruebas manuales:** en el emulador (Android 15), en varios móviles Android y en el escritorio Linux. El MSI está probado en un Windows real. Las pruebas en Android incluyen abrir un `.ama` desde el correo y desde un gestor de ficheros, y recibirlo con Compartir.
- **Revisiones de código:** una revisión al cerrar cada fase o grupo de versiones. [COMO-SE-HIZO.md](COMO-SE-HIZO.md) (sección 6.1) resume las principales:
  - Revisión previa a la pantalla de juego, con 51 hallazgos (18-11-2026).
  - Revisión de `develop` contra `main`, con verificación de cada hallazgo (1-12-2026). Sus 7 fallos importantes se corrigieron en la 3.2.6.
  - Revisión de la 3.5.1. Sus correcciones son la 3.5.2, la versión entregada ([CHANGELOG.md](../CHANGELOG.md)).
- Los informes de las revisiones y el seguimiento de las fases son notas del autor. No están en el repositorio.
- La revisión de seguridad de la fase 8 no tiene un informe propio. Sus resultados están en la sección 7.

## 11. Lo que falta

**Entrega (fase 10).** Hecha el 24-12-2026 con la versión 3.5.2, solo como APK. El APK está firmado (esquemas v2 y v3) y no es depurable. El instalador de Windows no se entregó.

**Límites conocidos y aceptados**
- Si otra app entrega el `.ama` como `application/octet-stream`, AMA no aparece como destino. Es un límite del filtro por tipo.
- Dos nombres que empiezan igual en sus 10 primeros caracteres quedan iguales (`GUIA.md` §10, mejora 25). El nombre no identifica a la persona.
- «AMA» y «AMA demo» declaran el mismo tipo para los ficheros `.ama` ([TECNOLOGIA.md](TECNOLOGIA.md)).
- El instalador de Windows no está firmado: Windows muestra el aviso de SmartScreen.
- La copia de seguridad de Android sigue activada (`allowBackup`, sección 4).

**Por decidir**
- Un `estadisticas.json` que se lee, pero con un JSON roto, cuenta como vacío. El siguiente resultado lo sobrescribe.
- Un `ajustes.json` roto o ilegible da los ajustes por defecto, sin nombre. El siguiente cambio de ajustes lo sobrescribe.
- Sustituir Compose Material 3 alfa por una versión estable. La 1.13.0 exige Compose Multiplatform 1.13.0, y el proyecto usa la 1.12.2 (29-12-2026). Hay que subir las dos a la vez.
- Proteger las ramas `main` y `develop` en GitHub.

**Por confirmar**
- El DMG en un Mac: nadie lo ha probado.
- El manual y el APK firmado dentro de `release`: ese workflow no se ha ejecutado desde que los incluye.

**Sin hacer**
- No hay verificación de dependencias de Gradle (`verification-metadata.xml`). Solo el wrapper lleva suma SHA-256.
- No se ha hecho un análisis automático de vulnerabilidades de las dependencias.
