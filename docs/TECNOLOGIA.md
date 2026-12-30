# AMA — Tecnología

## Decisión
Kotlin Multiplatform + Compose Multiplatform.

| Destino | Plataforma | Salida |
|---|---|---|
| Android | Móvil de los padres (Android 15) | APK, enviado por WhatsApp |
| Windows | Escritorio. El MSI es de demostración (GitHub Actions); no se entregó a los padres | Instalador MSI |
| Linux | Desarrollo | `./gradlew :desktopApp:run` |
| macOS | Demostración, sin probar por el autor | DMG generado solo en GitHub Actions |

## Por qué
- Un solo código para los tres destinos, con Kotlin e IntelliJ, que ya conoces.
- Sin servidores. Se compila y se prueba en local. GitHub Actions solo repite los tests y genera instaladores de demostración (`WORKFLOWS.md`).
- Compose unifica ratón y dedo.
- Las piezas son vectores dibujados en código (`PieceIcons`), no símbolos Unicode ni imágenes. Los símbolos cambian de aspecto entre sistemas y en Android pueden salir como emoji. Un vector admite cualquier tamaño y cualquier color de partida, y los gráficos se pueden mejorar sin tocar la lógica.

## Versiones (estado a 30-12-2026)
El proyecto compila con la plantilla del asistente de JetBrains (kmp.jetbrains.com). Esta tabla es el único sitio donde se listan las versiones; los demás documentos remiten aquí.

| Pieza | Versión | Nota |
|---|---|---|
| Kotlin | **2.4.21** | Última estable. |
| Gradle (wrapper) | **9.9.4** | Fuera del rango que Kotlin da por probado (Gradle ≤ 9.7.0). |
| Android Gradle Plugin (AGP) | **9.5.3** | Fuera del rango probado (AGP ≤ 9.3.1). Pide Gradle ≥ 9.6.0 y JDK ≥ 17. |
| Compose Multiplatform | **1.12.2** | Última estable. Sin fila explícita para Kotlin 2.4.21. |
| JDK que ejecuta Gradle | **25** (en local, Temurin 25.0.4.1; en GitHub, el último 25) | Solo para ejecutar Gradle y empaquetar. |
| `jvmTarget` | **17** | Lo fija el plugin `ama.jvm17` (ver "JDK 25 y bytecode"). |
| `compileSdk` / `targetSdk` / `minSdk` | **37 / 35 / 26** | Ver "Android 15". |
| Plataforma de Android SDK | **android-37** | Instalada junto a android-36. Build-tools 36.0.0, que AGP 9.5.3 usa por defecto. |
| JUnit | **5.14.4** (`junit-bom`) | Tests de `core` y de escritorio de `shared`. |
| `kotlinx-serialization-json` | **1.13.0** | Guardado JSON en `core`. |
| AsciidoctorJ / `asciidoctorj-pdf` | **3.1.0 / 2.3.28** | Solo para generar el manual. No entran en la aplicación. |
| LikeC4 | **1.62.0** (`docs/diagramas/package.json`) | Solo para generar los diagramas. No entra en la aplicación. |
| Node.js | **22.24** o posterior | Solo para ejecutar LikeC4. |

### Qué se ha comprobado
- **Con un build real:** `:core:test`, `:shared:jvmTest`, `:androidApp:assembleDebug` (genera el APK) y `:desktopApp:compileKotlin`. Todo correcto con Gradle 9.9.4 y AGP 9.5.3 sobre JDK 25 (también `:androidApp:assembleDemo` y `:desktopApp:packageDeb`). Gradle 9.9.4 emite un aviso de funciones obsoletas (incompatibles con Gradle 10), sin errores.
- **A mano:** `./gradlew :desktopApp:run` abre la ventana en Linux. El APK se instala y arranca en un emulador con API 35.
- **`compileSdk` es 37, no 36:** las librerías de AndroidX y Compose de la plantilla exigen compilar contra la API 37. Esto no cambia la compatibilidad con Android 15, que depende de `targetSdk` y `minSdk`.
- **Subir el wrapper con checksum:** `./gradlew wrapper --gradle-version X --gradle-distribution-sha256-sum <sha>`. El checksum se descarga de `https://services.gradle.org/distributions/gradle-X-bin.zip.sha256`. Sin él, el comando falla porque el fichero ya lleva uno.

### Qué falta por comprobar
- El DMG en un Mac. Ya están probados el MSI en un Windows real y el APK en el móvil real de los padres (20-11-2026).
- Ninguna página oficial dice "soporta JDK 25" para KGP, AGP o Compose. El umbral documentado es JDK 17, que JDK 25 supera. Un arreglo de AGP 9.5 trata un aviso con JDK 25.
- Gradle 9.9.4 y AGP 9.5.3 con Kotlin 2.4.21 quedan por encima del rango probado. Kotlin dice que se pueden usar versiones más nuevas, con posibles avisos o funciones que no funcionen. No hay incompatibilidad documentada, pero tampoco garantía.
- Compose Multiplatform 1.12.2 con Kotlin 2.4.21. JetBrains dice que la última versión de Compose es compatible con la última de Kotlin. El plugin del compilador de Compose debe tener la misma versión que Kotlin.

**La combinación se da por buena: el MSI funciona en Windows y el APK en el móvil real.** Esas pruebas se hicieron con Gradle 9.9.1 y AGP 9.5.1. Con Gradle 9.9.4 y AGP 9.5.3, el autor también probó el MSI en Windows y el APK en el móvil (confirmado el 31-12-2026).

### Plan B si la Fase 1 falla
Combinación totalmente dentro del rango probado de Kotlin 2.4.21:
- Gradle **9.7.0** (el máximo probado).
- AGP **9.3.1** (el máximo probado). Comprobar su Gradle mínimo antes de fijarlo.
- JDK **21** (el que ya tienes instalado) si JDK 25 da problemas.
- Compose Multiplatform: la última estable que compile con Kotlin 2.4.21, o bajar Kotlin a la versión que ese Compose use.

## Actualizaciones de seguridad
Qué está activado en GitHub y por qué está en [SECURITY.md](../SECURITY.md).

- **Avisos.** Dependabot lee las dependencias de `main` y avisa de las vulnerables. Sus pull requests normales van a `develop` (`WORKFLOWS.md`, «`dependabot.yml`»). Las alertas se activan en la web: Settings → Advanced Security.
- **Si el fallo está en una librería de la aplicación** y se puede explotar: corregir, probar en el móvil y publicar una versión.
- **Si el fallo está solo en herramientas de compilación:** subirlas en la siguiente revisión. No hace falta publicar una versión. No forzar a mano las librerías que trae AGP.
- **Kotlin y Compose** se suben juntos y en una versión planificada, con pruebas en el móvil y en el escritorio.
- **Antes de subirlos**, mirar dos límites (comprobados el 30-12-2026):
  - Compose 1.13.0 exige `compileSdk` 37.1 o posterior. Hay que cambiar el catálogo y los workflows, e instalar la plataforma.
  - CodeQL admite Kotlin hasta 2.4.2x. Con un Kotlin posterior, su análisis puede fallar.
- **JDK local.** Dependabot no lo actualiza. Temurin publica correcciones en enero, abril, julio y octubre, y a veces fuera de esas fechas.
- **Escritorio.** El instalador lleva dentro el JDK que ejecutó Gradle. Un instalador ya hecho no cambia: hay que generar otro.

## JDK 25 y bytecode
- Gradle se ejecuta con JDK 25 y el compilador de Kotlin corre sobre ese mismo JDK.
- **No usar `kotlin { jvmToolchain(25) }`.** Hace que el `jvmTarget` por defecto sea 25 y Android no puede cargar ese bytecode.
- Todos los módulos JVM compilan con **`jvmTarget = 17`**, que fija el plugin de convención `ama.jvm17` (`build-logic/`). Ningún módulo lo declara por su cuenta. El código común lo usan Android (con límite en Java 17) y escritorio, así que manda el más bajo.
- El mismo plugin pasa **`-Xjdk-release=17`** al compilador de Kotlin. El código compila contra la API de Java 17, no contra la del JDK 25 que ejecuta Gradle. Una API de JDK 21 (por ejemplo `Math.clamp`) da `Unresolved reference` al compilar, en lugar de fallar en un móvil con Android antiguo. No cubre librerías de terceros.
- El escritorio puede llevar dentro un runtime JDK 25 (lo añade `jpackage`), y ejecuta sin problema bytecode 17.
- **JDK 25 en Linux (verificado):** `/opt/java/adoptium/jdk-25.0.4.1+1` (Temurin 25.0.4.1). El enlace simbólico `/opt/java/jdk-25` apunta a esa carpeta. `JAVA_HOME` sigue apuntando a `/java/jdk-21`, que no se toca.
- Gradle usará el JDK 25 con `org.gradle.java.home=/opt/java/adoptium/jdk-25.0.4.1+1` en `~/.gradle/gradle.properties` (fuera del repo, porque la ruta es de esta máquina). En Windows el JDK 25 lo gestiona el usuario: lo tendrá en el `PATH`, y este plan no toca `JAVA_HOME` allí.
- **Android SDK (instalado en Linux, en `~/Android/Sdk`).** Kotlin solo genera bytecode JVM. Para fabricar el APK hacen falta, y están instalados:
  - `android.jar` de la plataforma (`android-37`), contra el que compila el código que usa `Activity` y demás.
  - Build-tools 36.0.0: `d8` (convierte a formato dex), `aapt2` (recursos) y `apksigner` (firma).
  - `adb` (platform-tools) para instalar en el móvil.
  - La ruta del SDK está en `local.properties`, que Git ignora. No hace falta Android Studio.
  - `local.properties` puede llevar también `ama.dedication=<texto>`: la dedicatoria del menú (`GUIA.md` §10, mejora 23). Así el APK de los padres lleva su dedicatoria y el código público no lleva nombres. Mismo `applicationId` y misma firma: el móvil actualiza sin perder partidas.
  - Sin el SDK solo se puede construir la versión de escritorio. Las fases de `core` tampoco lo necesitan.

## Gradle Wrapper
- El wrapper va en el repo: `gradlew`, `gradlew.bat` y `gradle/wrapper/`.
- Fijar versión: `./gradlew wrapper --gradle-version 9.9.4`. Debe quedar en `gradle-wrapper.properties` como `distributionUrl=...gradle-9.9.4-bin.zip`.
- Siempre se usa `./gradlew` (o `gradlew.bat` en Windows). Nunca un Gradle instalado en el sistema.
- Versiones de plugins en un catálogo `gradle/libs.versions.toml`, para tenerlas todas en un sitio.

## Android 15 (API 35)
- Un móvil con Android 15 ejecuta cualquier app con `minSdk` ≤ 35. Hay margen.
- `minSdk` 26 (Android 8): cubre móviles antiguos por si los padres cambian de teléfono, y Compose pide 21 como mínimo.
- `targetSdk` 35: el de Android 15. No hay Play Store, así que ninguna obligación de subirlo.
- `compileSdk` 37: lo exigen las librerías de la plantilla (AndroidX y Compose). AGP 9.5 admite hasta 37.
- Efectos de `targetSdk` 35 que hay que tener en cuenta en la UI:
  - Android 15 fuerza **edge-to-edge**: la app se dibuja bajo las barras del sistema, así que hay que respetar los *insets*. Si no, el tablero puede quedar tapado.
  - Android 15 puede usar páginas de memoria de 16 KB. El proyecto no lleva código nativo propio, así que no debería afectar.
- Comprobar con el móvil real de los padres (o un emulador con API 35) antes de dar el APK por bueno.

## Compilación (local; demostración en GitHub Actions)
- **GitHub Actions:** `ci.yml` ejecuta los tests en Linux al fusionar en `develop` o `main`. `installers.yml` genera el `.deb`, el `.msi`, el `.dmg` y un APK de demostración firmado con su propia clave (sin `personal/` y sin dedicatoria). El APK y los instaladores de los padres se compilan en local.
- **Vista previa y Release (GitHub Actions):** `preview.yml` (a mano) publica la pre-release `preview` con los instaladores y `SHA256SUMS.txt`, para descargarlos sin cuenta de GitHub. `release.yml` crea una Release **en borrador** al subir una etiqueta `vX.Y.Z` igual a `ama.version`; el autor la revisa y la publica. Las dos usan `gh`. Los únicos secrets son los de la clave de demostración (`WORKFLOWS.md` §2). Los ficheros salen de `personal-ejemplo/`, sin datos personales.
- Linux: desarrollo y pruebas con `./gradlew :desktopApp:run` y `./gradlew test`.
- Android: `./gradlew assembleRelease`. APK firmado con una clave propia, que se guarda fuera del repo para poder actualizar la app.
- **APK de demostración:** GitHub Actions lo compila y lo firma (`WORKFLOWS.md` §2). En local, `./gradlew :androidApp:assembleDemo` da `androidApp/build/outputs/apk/demo/androidApp-demo-unsigned.apk`. Su `applicationId` es `app.zor.ama.demo` y su etiqueta es «AMA demo». Convive con la app de los padres (`release`, `app.zor.ama`). En local sale sin firmar e incluye `personal/`, si existe. Para instalarlo se firma con la clave de demostración, distinta de la de los padres: `zipalign -p 4 <apk-sin-firmar> alineado.apk`, `apksigner sign --ks <clave-de-demostración> --out ama-demo.apk alineado.apk` y `apksigner verify ama-demo.apk`. Las dos apps declaran el mismo tipo MIME para los ficheros `.ama`: riesgo conocido. Ver `WORKFLOWS.md` §2.
- Windows: `./gradlew packageMsi`, ejecutado en el PC Windows (jpackage no compila cruzado). El instalador sin firmar muestra el aviso de SmartScreen.
- macOS: `./gradlew packageDmg`, solo en un Mac (jpackage no compila cruzado). El autor no tiene Mac: el DMG sale de GitHub Actions (`macos-15`, Apple Silicon) y lo prueba un tercero (una persona con Mac). El icono `desktopApp/icons/ama.icns` no está en Git: `iconutil` solo existe en macOS, así que el workflow lo genera desde `ama.png` antes del build. El workflow monta el DMG, comprueba la app y su versión, y revisa la firma (sin firma de desarrollador, solo la «ad hoc»). La app se llama «AMA» (`packageName`, desde la 3.5.1; antes `app.zor.ama`). **Sin comprobar:** el nombre nuevo dentro del DMG y que Gatekeeper deje abrirla.
- **Tiempos en el móvil (hallazgo 12):** con el móvil o el emulador conectado, `./gradlew :shared:connectedAndroidDeviceTest` y después `adb logcat -d -s AmaTiming`. El test (`CoreTimingTest`) no tiene límites de tiempo: solo mide. Es una compilación debug, así que la app final será igual o más rápida. `core` ya es dependencia de `commonMain` de `shared` (fase 6), así que el test la usa igual que la interfaz.
- **Versión de la aplicación:** una sola línea, `ama.version` en `gradle.properties` (3.5.2 en la versión entregada a los padres). `desktopApp` la usa como `packageVersion` (MSI y deb). `androidApp` la usa como `versionName` y calcula `versionCode = mayor*10000 + menor*100 + parche` (1.0.0 da 10000; 1.2.3 da 10203). Cada número va de 0 a 99; otro formato detiene el build. Para publicar otra versión se cambia solo esa línea.
- El MSI necesita el WiX Toolset. `jpackage` lo exige (WiX 3.0 o posterior; desde el JDK 24 acepta también WiX 4 y 5, y usa el más nuevo que encuentre). Según foros de Compose, el plugin puede descargar WiX 3.11 por sí solo. **Sin comprobar:** esta máquina es Linux. Se comprueba la primera vez que se ejecute `packageMsi` en el PC Windows. Si falla por WiX, instalar WiX 3.14 y ponerlo en el `PATH`.

## Manual de usuario
- La fuente es `docs/manual/manual.adoc` (AsciiDoc). El estilo está en `estilo.css` (HTML) y `tema-pdf.yml` (PDF). Las capturas están en `docs/manual/img/`.
- `./gradlew manual` genera `build/manual/ama-manual.html` y `build/manual/ama-manual.pdf`. También existen `manualHtml` y `manualPdf`. Los ficheros generados no entran en Git.
- El HTML es un solo fichero, con las imágenes y las letras dentro. No necesita red.
- La versión sale de `ama.version`. No se escribe en el texto.
- GitHub Actions genera el manual, lo añade a la vista previa y a la Release, y lo publica en GitHub Pages (`WORKFLOWS.md` §5 y §6).
- Las tareas están en el `build.gradle.kts` raíz. Ejecutan el Asciidoctor de Ruby sobre el JRuby de AsciidoctorJ, sin instalar Ruby. La línea de comandos de AsciidoctorJ no sirve: no tiene `--failure-level` y termina con 0 después de un error. Una imagen que falta detiene la tarea.
- Las capturas son de «AMA demo» (contenido de ejemplo), sin las barras del sistema. Si cambia un texto o una pantalla de la aplicación, se revisan el manual y su captura.

## Diagramas
- La fuente es un solo fichero, `docs/diagramas/ama.c4`. Contiene el modelo C4 de la aplicación y sus vistas, en el lenguaje de [LikeC4](https://likec4.dev). El estilo está en `estilo.css`.
- `./gradlew diagramas` comprueba la fuente y genera la web en `build/diagramas/ama-diagramas.html`. Es un solo fichero, con las letras dentro. No necesita red ni GitHub.
- `./gradlew diagramasVer` abre la web en local y la actualiza al guardar la fuente. Se detiene con Ctrl+C.
- `./gradlew diagramasImagenes` dibuja las imágenes de los documentos en `docs/diagramas/img/`, en claro y oscuro. Entran en Git, porque GitHub no dibuja ficheros `.c4`. Hay que ejecutarla si cambia una de esas vistas: ningún workflow lo comprueba.
- **Node.js** no se instala con el proyecto. La tarea lo busca en `ama.node.home` de `local.properties` y después en el `PATH`. Solo hace falta para los diagramas.
- La primera ejecución necesita red: descarga LikeC4 y, para las imágenes, un navegador. Todo queda en `build/diagramas/`.
- **Comprobaciones.** Un error o un aviso de LikeC4 detiene la tarea. También la detiene un enlace a un fichero del repositorio que no existe. Un fichero `.kt` de `core` o `shared` sin diagrama solo da un aviso, en `build/diagramas/sin-diagrama.txt`.
- Las flechas no se comprueban solas. Si cambia una dependencia entre clases, se corrige a mano.

## Estructura de módulos
AGP 9 no admite el plugin de Kotlin Multiplatform en el mismo módulo que el plugin de aplicación Android. La plantilla del asistente de JetBrains (kmp.jetbrains.com) ya genera la estructura correcta; hay que partir de ella.
- `core`: **Kotlin puro, sin UI.** Como Android y escritorio son ambos JVM, puede ser un módulo `kotlin("jvm")` normal, sin Kotlin Multiplatform. Decidido: módulo JVM puro; creado en la Fase 2.
  - Modelo (Tablero, Pieza, Casilla).
  - Movimientos legales.
  - BFS (mínimo de jugadas y solución paso a paso).
  - Generador de partidas con semilla.
  - Notación y guardado (JSON).
  - Tests JUnit 5 (`kotlin-test-junit5`).
- `shared`: módulo de interfaz (Compose Multiplatform): pantallas, tableros y estado. Depende de `core` desde `commonMain` (19-11-2026: probado en un emulador y en un móvil Android; en escritorio compila y pasan los tests. La ventana abrió en la fase 1, pero con `core` y la pantalla de juego no se ha comprobado a mano).
- `androidApp`: el módulo de aplicación Android.
- `desktopApp`: la aplicación de escritorio (o equivalente de la plantilla).

## BFS (búsqueda en anchura)
BFS significa *Breadth-First Search*. El algoritmo explora todas las posiciones del puzzle por niveles.
- Nivel 0: el tablero inicial.
- Nivel 1: los tableros que se alcanzan con 1 movimiento. Nivel 2: con 2 movimientos, y así sucesivamente.
- El algoritmo guarda los tableros ya vistos en un conjunto (`Set`). Así no repite posiciones.
- Se detiene cuando encuentra el tablero objetivo.

Uso en AMA (Fase 3, módulo `core`):
- El primer nivel que contiene el objetivo da el **mínimo de movimientos**. `docs/GUIA.md` exige ese mínimo para cada reto.
- Si el BFS agota todos los tableros sin encontrar el objetivo, el reto no tiene solución. El generador lo descarta.
- El BFS también devuelve la solución paso a paso.
- En 3x3 el espacio de búsqueda es pequeño y el BFS termina casi al instante. En 4x4 es mucho mayor: ver `ARQUITECTURA.md`, sección 10.

Requisitos para `Board`:
- `equals` y `hashCode` deben ser correctos y estables, porque los tableros vistos van en un `Set`.
- `Board` es inmutable. `Board.move` devuelve un tablero nuevo.
- `Board.occupied` crea una copia en cada llamada, y `legalMoves` crea un conjunto nuevo. Dentro del BFS se usa `successors()`.
- `Board.successors()` devuelve todos los tableros que se alcanzan con un movimiento. Calcula los movimientos una vez y no repite la validación. `Board.successorsWithMoves()` da además el `Move` de cada tablero; lo usa el solver.
- `Solver.levels(inicio)` es el BFS completo: devuelve los tableros agrupados por mínimo de jugadas. Lo usa el generador de la Fase 4. `Solver.levels(inicio, maxDepth)` se detiene en ese nivel y devuelve lo mismo que `levels(inicio).take(maxDepth + 1)`. El generador lo llama con el final del rango del reto.
- Dentro de `Board`, el estado es un `Long` compacto (3 bits por casilla, 48 bits como máximo en 4x4) y los movimientos usan una tabla de rayos (fase 5b). La codificación, la tabla y la razón del cambio están en `docs/ARQUITECTURA.md`. Si se cambia, el orden de los sucesores debe quedar igual, o cambian las partidas de cada semilla.
- `Board.pieceCounts()` cuenta las piezas por tipo sin copiar el mapa.
- Aleatorio: `core` usa `SeededRandom` (SplitMix64), no `kotlin.random.Random`, porque su algoritmo puede cambiar entre versiones de Kotlin.
- El BFS ya usa la representación compacta. Si vuelve a ser lento, mide primero con `./gradlew :core:performanceTest`, que imprime los tiempos. Esa tarea no forma parte de `./gradlew test`, porque un tiempo depende de la máquina. El número de tableros alcanzables (12.930) sí se comprueba en `./gradlew test` (`SolverTest`).

## Específico por plataforma
- **Guardar y cargar (fase 7):** una partida guardada en un fichero. Android: almacenamiento privado de la app (`filesDir`). Escritorio: `%APPDATA%\AMA` en Windows, `~/Library/Application Support/AMA` en Mac y `$XDG_DATA_HOME/ama` (o `~/.local/share/ama`) en Linux.
- **Enviar partida (fase 7):** Android usa el menú Compartir con `GameFileProvider` (un `FileProvider`) y abre un fichero recibido con el selector de ficheros o con "Abrir con" (filtros `VIEW` y `SEND` para `application/vnd.zor.ama+json`; el fichero es `.ama` con JSON dentro). Escritorio guarda y abre un fichero con los diálogos de AWT (`FileDialog`).
- **Botón Atrás de Android:** `BackHandler` de `androidx.activity:activity-compose` (1.13.0, ya en el catálogo), en `androidMain` de `shared`.
- **Reloj:** el ciclo de vida de `lifecycle-runtime-compose` (`LocalLifecycleOwner`) en las dos plataformas.

## Librerías previstas
- `kotlinx-serialization` (JSON), en uso desde la fase 5 (1.13.0, módulo `core`).
- `kotlinx-coroutines`: tareas en segundo plano de la interfaz (`Dispatchers.Default`). El reloj no lo usa: usa `kotlin.time.TimeSource`.
- Pruebas: JUnit 5.14.4 (con `junit-bom` y `useJUnitPlatform()`), más `kotlin-test`. Los tests de dispositivo Android (`androidDeviceTest`) siguen con JUnit 4, porque `AndroidJUnitRunner` no admite JUnit 5, y necesitan un móvil o emulador. `./gradlew test` ejecuta los tests de `core` y los de `shared` (`jvmTest` y `testAndroidHostTest`).
- Sin inyección de dependencias, Spring ni base de datos. El proyecto es pequeño.

## Pendiente de decidir
- Si el MSI en Windows y el APK en el móvil real confirman la combinación principal (si no, pasa al plan B).

## Fuentes
- [Compatibilidad de Kotlin con Gradle, AGP y JDK](https://kotlinlang.org/docs/gradle-configure-project.html)
- [Android Gradle plugin 9.5 (requisitos)](https://developer.android.com/build/releases/agp-9-5-0-release-notes)
- [Compose Multiplatform: compatibilidad y versiones](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html)
- [Guía de compatibilidad de Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html)
- [Gradle 9.9.0: guía de actualización](https://docs.gradle.org/9.9.0/userguide/upgrading_version_9.html)
