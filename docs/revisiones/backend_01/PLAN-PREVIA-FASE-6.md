# Plan previa a la fase 6

Fecha: 17-11-2026 (actualizado el 19-11-2026). Estado: **en curso**. Hecho: bloque 1 (documentación), bloque 2 (commit `a0e9a74`), bloque 2b, bloque 5 salvo restos y spike, el caballo en `b2` (hallazgo 4, commit `4611447`) y el bloque 6 (tests de `SaveException`, commit `969e488`; el resto el 19-11-2026). Bloques 3 y 4 hechos el 19-11-2026 (`GameSession`). Bloque 5 hecho. Bloque 7 (rendimiento del BFS) cerrado sin cambios. Bloque 8 (hallazgos menores) hecho salvo el 47, el 12 y el 46, que dependen del móvil o de la fase 6.
Los hallazgos están en `REVISION-PREVIA-FASE-6.md`.

## Objetivo
Dejar una base sólida antes de construir la interfaz de la fase 6. Se hacen ahora los cambios que cuestan poco hoy y mucho después de publicar la v1.

## Decisiones del autor
- Se hacen los cuatro grupos de cambios: sesión de partida, protección de semillas, formato de guardado y documentación.
- Deshacer y pista entran en la v1. Se corrige GUIA §10.
- El guardado contiene la versión del generador, el primer Juego y los 7 Retos como texto. Se cambia primero GUIA §8.
- Cuando llegue el peón, las partidas antiguas se deben poder cargar.

## Reglas de trabajo
- Se cambia primero el documento y después el código (regla de `../../../AGENTS.md`).
- Los tests de `core` se escriben antes del código.
- Un commit por bloque. No se hace push.
- No se cambian reglas de juego, versiones fijadas ni estructura de módulos sin preguntar.
- No se toca `../..`.

## Orden de trabajo

### Bloque 1. Documentación (**hecho 19-11-2026**)
- `../../../docs/GUIA.md` §6, §8 y §10: deshacer y pista en la v1. El guardado lleva versión del generador, primer Juego y retos.
- `../../../docs/ARQUITECTURA.md`: **hecho**. Incluye la regla de versiones del formato y la nota sobre el color configurable. Las secciones de guardado y generador describen el código de hoy y marcan lo que cambia el bloque 3.
- `../../../docs/TECNOLOGIA.md`: una sola tabla de versiones, SDK y plataforma 37, decisiones ya tomadas.
- `../../../docs/SEGUIMIENTO.md`: cerrar la fase 5b y corregir el número de tests.
- `../../../AGENTS.md`: `jvmMain` en lugar de `desktopMain` y `kotlinx-serialization` en el Stack. **Hecho 18-11-2026**, con la regla de `jvmTarget` y la de `./gradlew test`.
- `../../../docs/APRENDER_KOTLIN.md`: sustituir los fragmentos del `Board` antiguo.
- `../../../docs/PLAN.md`: reflejar las tareas nuevas antes de la fase 6.

### Bloque 2. Proteger las semillas (**hecho 19-11-2026**)
- Los tipos de pieza permitidos pasan a `GeneratorConfig`, con los 5 tipos actuales por defecto.
- `pieceSets` usa esa lista y se calcula una sola vez.
- Se extrae `drawPieces(random: SeededRandom)` y `generate` la llama. Se elimina el sorteo duplicado y el parámetro `forcedPieces`. Los tests usan `drawPieces` para alcanzar los 22 conjuntos sin generar partidas completas.
- Test dorado de la semilla 1 sin cambios.
- El caballo en `b2` ya está resuelto (19-11-2026): `attempt` descarta ese primer tablero. Al extraer `drawPieces(random)`, no hay que tocar ese descarte ni el orden del flujo aleatorio.
- El color se sigue sorteando en el mismo punto. Un color configurable lo sustituye en la interfaz.

### Bloque 2b. Ayudantes de jugadas (**hecho 19-11-2026**)
- Nuevos `Board.move(Move)` y `Board.play(List<Move>)`.
- Nueva función que devuelve las jugadas que cuentan de un historial (una jugada deshecha no cuenta).
- `restore`, `movesPerChallenge` y los tests usan esas funciones. La función es `List<HistoryEntry>.countedMoves()`. Test: `MoveHelpersTest`.

### Bloque 3. Formato de guardado (**hecho 19-11-2026**)
- El lector acepta campos desconocidos. Los campos opcionales nuevos mantienen la versión 1.
- El guardado incluye versión del generador, primer Juego y los 7 Retos como texto.
- El deshacer pasa a ser un evento propio del historial.
- `restore` convierte todos los errores en `SaveException`, incluidos rangos absurdos. Las comprobaciones baratas van antes de generar.
- `GeneratorConfig` valida los rangos: rango vacío con mensaje propio, máximo de 15 (nivel más profundo), número máximo de rangos (por ejemplo 20). `GameGenerator` acota el filtro de `allowed` al rango alcanzable.
- Se define en GUIA §8 cómo se guarda una partida terminada, una partida perdida por tiempo (mejora 2 de §10) y un reto resuelto que espera "Siguiente". `SavedGame` comprueba sus invariantes (`currentChallenge` entre 1 y 7, tamaños del historial y de los tiempos).
- Test que cita el objetivo del autor: un guardado v1 carga con un tipo de pieza más en la configuración.
- **Cómo quedó (19-11-2026):** el guardado lleva `generatorVersion`, color, primer Juego, objetivos y mínimos; el historial son eventos (`Play` con marca de pista, `Undo`); `SavedGame` comprueba sus reglas en `init`; `restore` no ejecuta el generador. Los contadores de jugadas y pistas se calculan del historial. El estado (en juego, reto resuelto, terminada) se deduce del tablero. `outcome` queda reservado y se ignora. `:core:test`: 133 tests, 0 fallos.

### Bloque 4. Sesión de partida en `core` (**hecho 19-11-2026**)
- Nueva clase pura `GameSession`: jugar, deshacer, pedir pista, detectar "resuelto", avanzar de reto y convertir a `SavedGame`. Debe respetar el modelo del bloque 3: el reto 7 resuelto es `FINISHED` y nunca pasa a 8; la lista de eventos del reto siguiente se añade solo al pulsar "Siguiente".
- Tests primero. La fase 6 usa esta clase y no escribe lógica de juego en Compose.

### Bloque 5. Build (**hecho 19-11-2026**; los cambios de build requieren confirmación del autor)
- `jvmTarget = 17` en `desktopApp` y en `jvm()` de `shared`. **Hecho** (commit `0f4938e`): plugin de convención `ama.jvm17` en `../../../build-logic`, decidido por el autor.
- Limpieza de los restos de la plantilla de `shared`. **Hecho 19-11-2026:** sin `Greeting`, `Platform`, imagen de ejemplo ni tests `1 + 2`; cuatro alias sin uso fuera; `ui-tooling` ya no llega al APK de release. `App` muestra solo el título.
- Comprobar con un spike si `shared` puede depender de `core` desde `commonMain`. Si falla, el autor decide entre convertir `core` en multiplataforma o declarar la dependencia por destino. **Hecho 19-11-2026:** funciona. Con `implementation(project(":core"))` en `commonMain`, una función común que llama a `GameGenerator.generate` compila en `compileCommonMainKotlinMetadata`, JVM y Android; `androidApp:assembleDebug` incluye las clases de `core` en el APK. Destinos de `shared`: solo JVM y Android, así que no hace falta convertir `core` en multiplataforma. El cambio se deshizo: la fase 6 añade la dependencia. Sin probar en un dispositivo.
- Comprobar qué tests ejecuta `./gradlew test` y corregir `../../../AGENTS.md`. **Hecho** (commit `b95e7ec`): `shared` añade `jvmTest` y `testAndroidHostTest`. Los tests de dispositivo quedan fuera.

### Bloque 6. Tests y limpiezas
- Tests para color aleatorio, sorteo uniforme del mínimo, GUIA §7 y primer tablero aleatorio. **Hecho 19-11-2026.**
- Test del bucle de reintentos del generador. Desde el 19-11-2026 el bucle también descarta los primeros tableros con un caballo en `b2` (~14 % de las partidas), y el test `GUIA 4 the first board never puts a knight on b2` ya lo ejercita. Las semillas 69 y 76 se calcularon con el generador antiguo: **Hecho 19-11-2026.** Recalculadas en Kotlin: las semillas 5, 8, 69, 76, 30 y 104 descartan 1, 1, 2, 2, 3 y 4 intentos; la semilla 1 ninguno. `attempt` pasa a `internal` para el test.
- Test que fija el orden de movimientos del rey. **Hecho 19-11-2026.**
- `restore` estricto con el historial (hallazgo 30): jugadas deshechas legales y ninguna jugada tras llegar al objetivo. **Hecho 19-11-2026.**
- Partida de prueba de `SaveFormatTest` (hallazgos 28 y 29). **Hecho 19-11-2026** (commits `ef0a752` y `24b194b`). La semilla 42 ya no es degenerada tras el arreglo del caballo en `b2` (3.360 tableros, antes 210); un test lo exige. La partida se genera una vez (`by lazy` en el `companion`).
- Tests de los caminos de `SaveException`: rangos, tiempo negativo, jugada ilegal y textos erróneos. **Hecho 19-11-2026** (commit `969e488`).
- Limpiezas menores del buscador de simplificación. **Hecho 19-11-2026** (también los tests que no comprobaban lo que decían, hallazgos 17, 36, 39 y 42). Queda aparte: tableros de ejemplo repetidos entre ficheros (hallazgo 39, pasa al bloque 8). El hallazgo 23 se resolvió cambiando GUIA §5 (19-11-2026).

### Bloque 7. Rendimiento del BFS (hallazgos 26 y 27; **cerrado 19-11-2026: medido, no compensa; sin cambios de código**)
Fecha del plan: 19-11-2026. Es opcional: hoy una partida se genera en ~10 ms y los dos hallazgos son de confianza media (deducidos, no medidos). Por eso el primer paso mide y el último decide.

**Restricción.** El orden de descubrimiento dentro de cada nivel de `Solver.levels` no puede cambiar. El generador elige tableros por índice en esa lista, y el test dorado de la semilla 1 y todas las semillas guardadas dependen de ese orden. Cualquier cambio debe dejar `levels` idéntico.

**Resultado del paso 1 (19-11-2026, Linux, JDK 25, test temporal ya borrado; `Board.kt` sin cambios).**
- Hallazgo 26: con 5 tableros (120 a 7.560 estados), el hash actual usa menos cubos y tiene cadenas más largas (hasta 12 contra 4 con la mezcla). Pero `Solver.levels` sobre los 5 tableros tarda 7,1–8,5 ms (mejor de 15) con el hash actual y 7,3–9,0 ms con la mezcla. La diferencia queda dentro del ruido (menos del 10 %). **No compensa: se deja `hashCode = code`.**
- Hallazgo 27: se confirma el descarte: 78–89 % de las aristas generadas son tableros ya vistos (105.316 aristas generadas para 12.930 estados: 66.496 + 7.616 + 25.856 + 4.800 + 548). Solo generar todos los sucesores de todos los estados (listas y `Board`, sin conjunto) cuesta 3,1–3,2 ms de los 8,2–8,5 ms de `levels` (~38 %). Es el máximo que se puede ahorrar; el ahorro real es menor, porque la generación de movimientos y las consultas al conjunto siguen. Por partida son 1–2 ms de unos 10 ms.
- Decisión del autor (19-11-2026): se cierran los dos hallazgos sin cambiar código. Los pasos 2 a 6 no se hacen.

1. **Medir antes de cambiar** (sin tocar código de producción). Con un test temporal en `../../../core/src/test` (se borra al terminar):
   - Hallazgo 26: con los 12.930 tableros de `PerformanceTest`, contar cubos usados y la cadena más larga del `HashSet<Board>` con `hashCode = code`, y comparar con una mezcla (`code * 0x9E3779B1`).
   - Hallazgo 27: contar sucesores generados contra tableros nuevos por nivel, para confirmar el 80–88 % descartado.
   - Tiempo de `Solver.levels` sobre los 5 tableros (mejor de 10 tras calentar), línea base de hoy.
2. **Hallazgo 26 (`Board.hashCode`).** Si la mezcla mejora el tiempo un 10 % o más, cambiar `hashCode` a una mezcla multiplicativa fija del `Int`. `equals` no cambia. El valor sigue siendo el mismo en cada ejecución. Nadie recorre un `HashMap` de tableros para elegir (ARQUITECTURA §6), así que el orden de `levels` no cambia. Si no llega al 10 %, se deja como está y se anota "medido, no compensa".
3. **Hallazgo 27 (un `Board` por arista).** Solo si el paso 1 confirma que compensa (objetivo: 20 % menos de tiempo en `levels`):
   - `Board`: añadir `internal` el código empaquetado y `fromCode`, y un `internal inline fun forEachSuccessorCode`, con el mismo orden que `successors()`.
   - `Solver.levels`: trabajar con `IntArray` por nivel y un conjunto de `Int` propio (direccionamiento abierto), y crear el `Board` solo de cada tablero nuevo.
   - `Solver.solve` queda igual (se llama pocas veces: pista y tests). Si el cambio de `levels` basta, no se toca.
4. **Tests (primero).**
   - Un test que compara `levels` con una versión de referencia escrita en el test (BFS con `successors()` y `HashSet<Board>`), nivel a nivel y en el mismo orden, para varios tableros y `maxDepth`.
   - Los tests existentes pasan sin cambios: el dorado de la semilla 1, `SolverTest`, `GameGeneratorTest` y `SaveFormatTest`.
   - `PerformanceTest`: actualizar la línea base y el límite (12 veces el mejor tiempo medido) y el comentario.
5. **Documentación al terminar.**
   - `../../../docs/ARQUITECTURA.md`: §6 sobre `hashCode` (líneas ~152–178), tabla de `Board` (~107–108) y descripción de `levels` (~273).
   - `../../../docs/TECNOLOGIA.md`: sección BFS (~117–121).
   - `LISTA-UNICA-HALLAZGOS.md`: filas 26 y 27 como resueltas, o como "medido, no compensa" con las cifras.
   - Este bloque: cifras reales y commit.
6. **Verificación.** `JAVA_HOME=/opt/java/adoptium/jdk-25.0.4.1+1 ./gradlew test --rerun`: 0 fallos. Un commit para el bloque.


### Bloque 8. Hallazgos menores pendientes (añadido 19-11-2026)
Son los hallazgos abiertos de `LISTA-UNICA-HALLAZGOS.md` que ningún bloque cubría. Orden: gravedad y después número. Un commit por hallazgo.

**Sin intervención del autor** (no cambian reglas de juego, versiones, build ni estructura):
1. **Hecho 19-11-2026.** Hallazgo 31 (media): `decode` acepta un BOM UTF-8 al principio. `Board.parse` trata U+FEFF, U+200B, U+200E y U+200F como separadores. Primero GUIA §9 (notación) y después el código. Tests primero.
2. **Hecho 19-11-2026.** Hallazgo 35 (media): `../../../tools/solver-check/brute_solver.py` termina con código distinto de 0 si falla una autocomprobación. Actualizar su `README.md`.
3. **Hecho 19-11-2026.** Hallazgo 37 (media): la conversión casilla–índice pasa a `Square` (`index` y `Square.at(i)`), sin depender del orden de `Square.ALL`. Hoy está en `Board` (`index`, `indexOrNull`, `SQUARES`, `raysFor`). El test dorado de la semilla 1 no debe cambiar.
4. **Hecho 19-11-2026.** Hallazgo 39, resto (media): tableros de ejemplo repetidos entre ficheros de test pasan a `TestSupport.kt`.
5. **Hecho 19-11-2026.** Hallazgo 49 (baja): `Range.toString` y vuelta con límites negativos. Hoy `GeneratorConfig` rechaza esos rangos; basta con un test que lo fije.
6. **Hecho 19-11-2026.** Hallazgo 40 (baja): test exhaustivo de movimientos en `./gradlew test` contra una tabla generada, para no depender de la receta manual de `../../../tools/solver-check`.
7. **Hecho 19-11-2026** (solo documento; se comprueba en el PC Windows). Hallazgo 48 (baja): comprobar si el MSI exige WiX Toolset y anotarlo en `../../../docs/TECNOLOGIA.md`.

**Con intervención del autor.** Propuestas preparadas el 19-11-2026. Ninguna está aplicada. Cada una dice qué cambia, qué se probó y qué decide el autor.

- **Hallazgo 50: `-Xjdk-release=17`. Hecho 19-11-2026** (decidido por el autor).
  - Cambio: una línea en `build-logic/.../ama.jvm17.gradle.kts`: `compilerOptions.freeCompilerArgs.add("-Xjdk-release=17")` en las tareas `KotlinJvmCompile`.
  - Probado el 19-11-2026 (cambio revertido): con `Math.clamp` (solo JDK 21), `core` compila sin el flag y falla con el flag (`Unresolved reference 'clamp'`). Con el flag, el código actual compila en `core`, `shared` (JVM y Android), `desktopApp` y `androidApp`. Los tests no se compilaron en esa prueba.
  - Efecto: una API de JDK 21 o 25 deja de compilar en lugar de fallar en un móvil. Hoy no hay ningún caso.
  - Límite: no cubre código Java (no hay) ni librerías. Decide el autor: sí o no. Sigue la regla de `../../../AGENTS.md`: no se cambia el build sin preguntar.
- **Hallazgo 38: versión de la aplicación en un solo sitio. Hecho 19-11-2026** (decidido por el autor).
  - Hoy: `androidApp` tiene `versionName = "1.0"` y `versionCode = 1`; `desktopApp` tiene `packageVersion = "1.0.0"`.
  - Cambio: `ama.version=1.0.0` en `../../../gradle.properties` del repositorio. `desktopApp` usa `packageVersion = ama.version`. `androidApp` usa `versionName = ama.version` y `versionCode` calculado: `mayor * 10000 + menor * 100 + parche` (1.0.0 da 10000). El MSI exige tres números y el mayor menor o igual que 255; `1.0.0` lo cumple.
  - Con la caché de configuración, la propiedad se lee con `providers.gradleProperty`.
  - Decide el autor: el formato de `versionCode`. Con 10000 para la v1, el primer APK ya instalado (código 1) se puede actualizar, porque el código sube.
- **Hallazgo 41: `PerformanceTest` en la suite normal. Hecho 19-11-2026** (decidido por el autor: separar).
  - Hoy: dos aserciones de tiempo (150 ms y 500 ms) pueden fallar en una máquina lenta u ocupada sin que el código cambie. Gradle oculta lo que imprime el test.
  - Cambio: dejar en `./gradlew test` la aserción determinista (12.930 estados alcanzables, que comprueba las reglas) y mover las dos de tiempo a una tarea `:core:performanceTest`, con `@Tag("performance")` de JUnit 5 y `showStandardStreams = true` para ver los tiempos. `test` excluye esa etiqueta.
  - Coste: una tarea nueva en `../../../core/build.gradle.kts` y que el test importe `org.junit.jupiter.api.Tag` (la regla de usar `kotlin.test` no lo cubre; `kotlin-test-junit5` ya lo trae). Alternativa sin cambio de build: dejarlo como está. El comentario del test ya acepta el riesgo.
  - Decide el autor: separar o dejar. Si se separa, `../../../AGENTS.md` y `TECNOLOGIA.md` deben decir cómo se ejecuta.
- **Hallazgo 51: `../../../gradle.properties`. Hecho 19-11-2026** (decidido por el autor: solo `parallel`).
  - Medido el 19-11-2026 (8 núcleos, 15 GB de RAM, 6 GB libres): `./gradlew test --rerun-tasks` tarda 12,4 y 9,9 s sin `parallel`, y 10,2 y 8,7 s con él. Gana 1 a 1,5 s de unos 10 s. Con tres módulos, la ganancia es pequeña, pero no tiene riesgo conocido.
  - Montones: tras un `assembleDebug` completo, el demonio de Gradle usa 1,8 GB y el de Kotlin 1,0 GB. El tope de 3 GB sirve de margen para `assembleRelease` con R8 (no medido). No propongo bajarlo.
  - Cambio: una línea, `org.gradle.parallel=true`. Decide el autor: sí o no.
  - Aparte: `~/.gradle/gradle.properties` apunta a `/opt/java/jdk-25`, y `../../../AGENTS.md` cita `/opt/java/adoptium/jdk-25.0.4.1+1`. Ese fichero es del autor. **Comprobado 19-11-2026:** `/opt/java/jdk-25` es un enlace al JDK de adoptium. `AGENTS.md` cita ahora el enlace.
- **Hallazgo 47:** trasladado el 19-11-2026 a la fase 6 de `../../../docs/PLAN.md`. Se prueba con la interfaz real.
- **Hallazgo 12:** `CoreTimingTest` (test de dispositivo en `shared`) mide `generate`, guardar y cargar, y `solve`, y escribe los tiempos en Logcat (etiqueta `AmaTiming`). Emulador (19-11-2026): ninguna llamada pasa de 115 ms. Móvil real (Cubot KingKong 9, Android 14, 19-11-2026): ninguna pasa de 152 ms; la primera de cada tipo es la más lenta (carga de clases), y las siguientes están entre 1 y 30 ms de mediana. Conclusión: no hace falta pantalla de espera, pero la fase 6 sigue llamando a `core` desde `Dispatchers.Default`. **Hallazgo 46:** cerrado el 19-11-2026 por decisión del autor (se deja como está).

## Preguntas abiertas para el autor
- Estructura de módulos: **resuelto 19-11-2026.** El spike funciona; `core` sigue como módulo JVM.
- Rutas de la máquina en `../../../AGENTS.md` y `TECNOLOGIA.md`: **decidido 19-11-2026, se mantienen.**
- Reglas del peón: **decidido 19-11-2026** (GUIA §10, mejora 7). Una casilla en vertical, adelante o atrás; sin doble paso ni promoción; no depende del color; reversible; máximo 2; intercambiables; siguen siendo 5 piezas.
- Pista: **decidido 19-11-2026** (GUIA §6). La jugada de pista suma 1. Deshacerla no cambia el contador. Hay contador de pistas. El contador ya no coincide con las jugadas aplicadas. No se guarda aparte: se calcula del historial de eventos (`moveCounter()`, `hintCount()`), y cada jugada indica si vino de una pista.
- Caballo en `b2` en el primer Juego: **resuelto 19-11-2026.** Se vuelve a sortear el primer tablero con la misma semilla (GUIA §4). Solo cambian las partidas afectadas; el test dorado de la semilla 1 no cambia.
- Rangos para un número de retos distinto de 7: **decidido 19-11-2026** (GUIA §5). Fórmula que reproduce la tabla de 7 retos; desde el reto 8, 7–10.
- Fin por tiempo: **decidido 19-11-2026.** El jugador pierde la partida (GUIA §10, mejora 2). Es una mejora posterior a la v1. El bloque 3 debe dejar sitio en `SavedGame` para una partida perdida por tiempo, sin cambiar de versión.

## Nota para la fase 6
`generate`, `restore` y `solve` bloquean el hilo. La interfaz las llama desde `Dispatchers.Default` y se mide el tiempo en el móvil.

## Verificación
- `JAVA_HOME=/opt/java/adoptium/jdk-25.0.4.1+1 ./gradlew :core:test --rerun`: 0 fallos, con los tests actuales y los nuevos.
- El test dorado de la semilla 1 pasa sin cambios.
- Guardar y cargar devuelve la misma partida, también con campos desconocidos.
- Un fichero con rangos absurdos produce `SaveException` y no bloquea.
- Después del bloque 5: los destinos de escritorio generan bytecode 61 (Java 17). **Comprobado 18-11-2026** para `core`, `shared` (JVM y Android), `desktopApp` y `androidApp`.
