# AMA — Tecnología

## Decisión
Kotlin Multiplatform + Compose Multiplatform.

| Destino | Plataforma | Salida |
|---|---|---|
| Android | Móvil de los padres (Android 15) | APK, enviado por WhatsApp |
| Windows | PC de los padres | Instalador MSI |
| Linux | Desarrollo | `./gradlew :desktopApp:run` |

## Por qué
- Un solo código para los tres destinos, con Kotlin e IntelliJ, que ya conoces.
- Sin CI ni servidores: todo se compila en local.
- Compose unifica ratón y dedo.
- Los símbolos Unicode funcionan ya, y los gráficos bonitos se añaden luego sin tocar la lógica.

## Versiones (estado a 14-11-2026)

| Pieza | Versión | Estado |
|---|---|---|
| Kotlin (plugin Gradle) | **2.4.21** | Es la última estable. |
| Gradle (con Gradle Wrapper) | **9.9.1** | Parche de seguridad de 9.9.0. **Fuera del rango que Kotlin da por probado** (ver abajo). |
| JDK | **25** (Temurin) | Solo para ejecutar Gradle y empaquetar. El bytecode va a Java 17 (ver abajo). |
| Android Gradle Plugin (AGP) | **9.5.x** | Pide Gradle ≥ 9.6.0, JDK ≥ 17 y soporta hasta API 37. |
| Compose Multiplatform | **1.12.2** | Última estable. Sin fila explícita para Kotlin 2.4.21 (ver abajo). |
| Android | `compileSdk` 37, `targetSdk` 35, `minSdk` 26 | Ver sección Android 15. |

### Estado real del proyecto (15-11-2026)
Compila con la plantilla del asistente de JetBrains (kmp.jetbrains.com), con estas versiones:

| Pieza | Versión en uso |
|---|---|
| Kotlin | 2.4.21 |
| Gradle (wrapper) | 9.9.1 |
| AGP | 9.5.1 |
| Compose Multiplatform | 1.12.2 |
| JDK que ejecuta Gradle | Temurin 25.0.4.1 |
| `compileSdk` / `targetSdk` / `minSdk` | 37 / 35 / 26 |
| `jvmTarget` | 17 |
| JUnit (tests de `core` y de escritorio de `shared`) | 5.14.4, con `junit-bom` |

- **Verificado con un build real:** `:shared:jvmTest`, `:androidApp:assembleDebug` (genera el APK) y `:desktopApp:compileKotlin`. Todo correcto con Gradle 9.5.1 y AGP 9.1.1 sobre JDK 25, y también tras subir a Gradle 9.9.1 y a AGP 9.5.1. Gradle 9.9.1 emite un aviso de funciones obsoletas (incompatibles con Gradle 10), sin errores.
- **`compileSdk` es 37, no 36:** las librerías de AndroidX y Compose que usa la plantilla exigen compilar contra la API 37. Esto no cambia la compatibilidad con Android 15, que depende de `targetSdk` y `minSdk`.
- **Build-tools:** AGP 9.5.1 usa `build-tools;36.0.0` por defecto (no hizo falta instalar otra).
- **Escritorio en Linux:** `./gradlew :desktopApp:run` abre la ventana (comprobado a mano; con JDK 21 y no con 25, porque `org.gradle.java.home` aún no estaba configurado).
- **Subir el wrapper con checksum:** `./gradlew wrapper --gradle-version X --gradle-distribution-sha256-sum <sha>`. El checksum se descarga de `https://services.gradle.org/distributions/gradle-X-bin.zip.sha256`. Sin él, el comando falla porque el fichero ya lleva uno.
- **No verificado aún:** el MSI en Windows y el APK en un móvil real.
- **Combinación elegida:** Gradle 9.9.1 y AGP 9.5.1 superan el rango que Kotlin 2.4.21 da por probado (Gradle ≤ 9.7.0, AGP ≤ 9.3.1), pero compilan sin errores. El plan B sigue disponible por si aparece un problema.

### Qué está verificado y qué no
- **Verificado en la documentación oficial**
  - Kotlin 2.4.21 es la versión estable actual.
  - AGP 9.5 acepta Gradle 9.9.1 (su mínimo es 9.6.0; es un suelo, no un techo).
  - AGP 9.5 soporta hasta API 37, que es lo que pide la plantilla.
  - Compose Multiplatform en escritorio necesita JDK ≥ 17 para empaquetar. JDK 25 lo cumple.
- **No verificado: Gradle 9.9.1 con Kotlin 2.4.21.** La tabla de Kotlin lista para 2.4.20–2.4.21 Gradle 7.6.3–9.7.0 y AGP 8.5.2–9.3.1. Gradle 9.9.1 y AGP 9.5 quedan por encima. Kotlin dice que se pueden usar versiones más nuevas, con posibles avisos de deprecación o funciones que no funcionen. No hay ninguna incompatibilidad documentada, pero tampoco una garantía.
- **No verificado: JDK 25.** Ninguna página oficial consultada dice "soporta JDK 25" para KGP, AGP o Compose. Lo único que hay es un arreglo de AGP 9.5 para un aviso con JDK 25. El umbral documentado es JDK 17, que JDK 25 supera.
- **No verificado: Compose Multiplatform 1.12.2 con Kotlin 2.4.21.** JetBrains dice que la última versión de Compose es siempre compatible con la última de Kotlin. El plugin del compilador de Compose debe tener la misma versión que Kotlin (2.4.21).

**Esta combinación se da por buena hasta que la Fase 1 la compruebe con un build real** (Linux, APK en el móvil y MSI en Windows).

### Plan B si la Fase 1 falla
Combinación totalmente dentro del rango probado de Kotlin 2.4.21:
- Gradle **9.7.0** (el máximo probado).
- AGP **9.3.1** (el máximo probado). Comprobar su Gradle mínimo antes de fijarlo.
- JDK **21** (el que ya tienes instalado) si JDK 25 da problemas.
- Compose Multiplatform: la última estable que compile con Kotlin 2.4.21, o bajar Kotlin a la versión que ese Compose use.

## JDK 25 y bytecode
- Gradle se ejecuta con JDK 25 y el compilador de Kotlin corre sobre ese mismo JDK.
- **No usar `kotlin { jvmToolchain(25) }`.** Hace que el `jvmTarget` por defecto sea 25 y Android no puede cargar ese bytecode.
- Todos los módulos compilan con **`jvmTarget = 17`** de forma explícita. El código común lo usan Android (con límite en Java 17) y escritorio, así que manda el más bajo.
- El escritorio puede llevar dentro un runtime JDK 25 (lo añade `jpackage`), y ejecuta sin problema bytecode 17.
- **JDK 25 en Linux (verificado):** `/opt/java/adoptium/jdk-25.0.4.1+1` (Temurin 25.0.4.1). `JAVA_HOME` sigue apuntando a `/java/jdk-21`, que no se toca.
- Gradle usará el JDK 25 con `org.gradle.java.home=/opt/java/adoptium/jdk-25.0.4.1+1` en `~/.gradle/gradle.properties` (fuera del repo, porque la ruta es de esta máquina). En Windows el JDK 25 lo gestiona el usuario: lo tendrá en el `PATH`, y este plan no toca `JAVA_HOME` allí.
- **Android SDK (pendiente en Linux, hoy no hay `ANDROID_HOME` ni `adb`).** Kotlin solo genera bytecode JVM. Para fabricar el APK hace falta el SDK de Android:
  - `android.jar` de la plataforma, contra el que compila el código que usa `Activity` y demás.
  - Build-tools: `d8` (convierte a formato dex), `aapt2` (recursos) y `apksigner` (firma).
  - `adb` (platform-tools) para instalar en el móvil.
  - Basta con las herramientas de línea de comandos (`cmdline-tools`) y `sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"`. No hace falta Android Studio.
  - Sin el SDK solo se puede construir la versión de escritorio. Las fases 2 a 5 (`core`) tampoco lo necesitan.

## Gradle Wrapper
- El wrapper va en el repo: `gradlew`, `gradlew.bat` y `gradle/wrapper/`.
- Fijar versión: `./gradlew wrapper --gradle-version 9.9.1`. Debe quedar en `gradle-wrapper.properties` como `distributionUrl=...gradle-9.9.1-bin.zip`.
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

## Compilación (todo local)
- Linux: desarrollo y pruebas con `./gradlew :desktopApp:run` y `./gradlew test`.
- Android: `./gradlew assembleRelease`. APK firmado con una clave propia, que se guarda fuera del repo para poder actualizar la app.
- Windows: `./gradlew packageMsi`, ejecutado en el PC Windows (jpackage no compila cruzado). El instalador sin firmar muestra el aviso de SmartScreen.

## Estructura de módulos
AGP 9 no admite el plugin de Kotlin Multiplatform en el mismo módulo que el plugin de aplicación Android. La plantilla del asistente de JetBrains (kmp.jetbrains.com) ya genera la estructura correcta; hay que partir de ella.
- `core`: **Kotlin puro, sin UI.** Como Android y escritorio son ambos JVM, puede ser un módulo `kotlin("jvm")` normal, sin Kotlin Multiplatform. Decidido: módulo JVM puro; se crea en la Fase 2.
  - Modelo (Tablero, Pieza, Casilla).
  - Movimientos legales.
  - BFS (mínimo de jugadas y solución paso a paso).
  - Generador de partidas con semilla.
  - Notación y guardado (JSON).
  - Tests JUnit 5 (`kotlin-test-junit5`).
- `shared`: módulo de interfaz (Compose Multiplatform): pantallas, tableros y estado.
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
- El espacio de búsqueda es pequeño (5 piezas en 9 casillas). El BFS termina casi al instante.

Requisitos para `Board`:
- `equals` y `hashCode` deben ser correctos y estables, porque los tableros vistos van en un `Set`.
- `Board` es inmutable. `Board.move` devuelve un tablero nuevo.
- `Board.occupied` crea una copia en cada llamada. Dentro del BFS conviene usar `pieceAt` y `legalMoves`, que no copian.
- `Board.successors()` devuelve todos los tableros que se alcanzan con un movimiento. El BFS debe usarlo en lugar de llamar a `legalMoves` y `move`. Calcula los movimientos una vez y no repite la validación. `Board.successorsWithMoves()` da además el `Move` de cada tablero; lo usa el solver.
- `Solver.levels(inicio)` es el BFS completo: devuelve los tableros agrupados por mínimo de jugadas. Lo usa el generador de la Fase 4. `Solver.levels(inicio, maxDepth)` se detiene en ese nivel y devuelve lo mismo que `levels(inicio).take(maxDepth + 1)`. El generador lo llama con el final del rango del reto.
- Dentro de `Board`, el estado es un `Int` compacto (3 bits por casilla) y los movimientos usan una tabla de rayos (fase 5b). La codificación, la tabla y la razón del cambio están en `docs/ARQUITECTURA.md`. Si se cambia, el orden de los sucesores debe quedar igual, o cambian las partidas de cada semilla.
- `Board.pieceCounts()` cuenta las piezas por tipo sin copiar el mapa.
- Aleatorio: `core` usa `SeededRandom` (SplitMix64), no `kotlin.random.Random`, porque su algoritmo puede cambiar entre versiones de Kotlin.
- El BFS ya usa la representación compacta. Si vuelve a ser lento, mide primero con `PerformanceTest`.

## Específico por plataforma
- **Guardar y cargar ficheros:** diálogo de ficheros en escritorio; almacenamiento privado de la app en Android.
- **Enviar partida:** Android usa el menú Compartir (share intent); escritorio guarda un fichero o copia el texto.

## Librerías previstas
- `kotlinx-serialization` (JSON), en uso desde la fase 5 (1.13.0, módulo `core`).
- `kotlinx-coroutines` (temporizador).
- Pruebas: JUnit 5.14.4 (con `junit-bom` y `useJUnitPlatform()`), más `kotlin-test`. Los tests de Android (`androidDeviceTest`, `androidHostTest`) siguen con JUnit 4, porque `AndroidJUnitRunner` no admite JUnit 5. Hoy no tienen tests.
- Sin inyección de dependencias, Spring ni base de datos. El proyecto es pequeño.

## Pendiente de decidir
- Versión exacta de AGP 9.5.x (la última parche en el momento de crear el proyecto).
- Si la Fase 1 confirma o no la combinación principal (si no, pasa al plan B).

## Fuentes
- [Compatibilidad de Kotlin con Gradle, AGP y JDK](https://kotlinlang.org/docs/gradle-configure-project.html)
- [Android Gradle plugin 9.5 (requisitos)](https://developer.android.com/build/releases/agp-9-5-0-release-notes)
- [Compose Multiplatform: compatibilidad y versiones](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html)
- [Guía de compatibilidad de Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html)
- [Gradle 9.9.0: guía de actualización](https://docs.gradle.org/9.9.0/userguide/upgrading_version_9.html)
