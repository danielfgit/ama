# Revisión previa a la fase 6

Fecha: 17-11-2026 (actualizado el 18-11-2026). Estado: **todos los buscadores han terminado**. Falta la fase de verificación final de `/code-review max`: la detuve para no agotar el límite de uso, así que los hallazgos no pasaron por esa verificación.
Este documento recoge lo que encontró cada agente. No es una especificación. El plan de trabajo está en `PLAN-PREVIA-FASE-6.md`.

Leyenda de confianza: **alta** = verificado leyendo código o ficheros. **media** = deducido con pruebas parciales. **baja** = hipótesis que hay que comprobar.

Leyenda de gravedad (opinión mía, no de los agentes; corrígela si no coincide con tu criterio): **alta** = puede bloquear la fase 6 o la v1, romper guardados o semillas, o obligar a rehacer trabajo. **media** = causa errores confusos, esconde regresiones o contradice una regla del proyecto; barato de arreglar ahora. **baja** = limpieza, detalle menor o riesgo latente sin caso hoy.

La gravedad es independiente de la confianza. Un hallazgo puede tener confianza alta y gravedad baja, o al revés. Las tablas "ya cubiertos por otro agente" (secciones 6.1 y 7.1) no tienen columna: la gravedad está en la tabla donde el hallazgo aparece primero.

## Informes completos

> **Actualización 19-11-2026:** el caballo congelado (secciones 5, 6.1 y 10) está resuelto. `GameGenerator.attempt` descarta el primer tablero con un caballo en `b2` y el bucle de `generate` sortea otro con la misma semilla (commit `4ce01a6`, regla en `../../../docs/GUIA.md` §4). Las cifras de reintentos de este documento (186 y 6 de 20.000 semillas, semillas 69 y 76) describen el generador anterior: ahora ~14 % de las partidas reintentan.

> **Corrección 18-11-2026:** el hallazgo de `jvmTarget` se aplicó con el plugin `ama.jvm17` en `../../../build-logic`. El fichero `~/.gradle/gradle.properties` **sí existe** y fija `org.gradle.java.home=/opt/java/jdk-25`. La frase de la sección 7.1 que dice que no existe es falsa.

Los informes de los buscadores con informe propio están guardados en el repositorio. Cada agente tiene dos ficheros:
- `informes`: el informe final íntegro, en inglés, tal como lo escribió el agente. Está en git.
- `tmp/informes/buscador-X-transcripcion.jsonl`: la transcripción completa del agente, con una línea JSON por evento (unos 3 MB cada una). **No está en git**, porque `../../../tmp` se ignora y las transcripciones contienen rutas de la máquina. Si borras `tmp/`, se pierden. Copia original: `~/.claude/projects/-home-<usuario>-ama/<sesión>/subagents/agent-<id>.jsonl`.

| Agente | Informe final (en git) | Transcripción (solo local) |
|---|---|---|
| Buscador A | `informes` | `../../../tmp/informes/buscador-A-transcripcion.jsonl` |
| Buscador C | `informes` | `../../../tmp/informes/buscador-C-transcripcion.jsonl` |
| Buscador D | `informes` | `../../../tmp/informes/buscador-D-transcripcion.jsonl` |
| Buscador E | `informes` | `../../../tmp/informes/buscador-E-transcripcion.jsonl` |
| Buscador de eficiencia | `informes` | `../../../tmp/informes/buscador-eficiencia-transcripcion.jsonl` |
| Buscador de reutilización | `informes` | `../../../tmp/informes/buscador-reutilizacion-transcripcion.jsonl` |

Las secciones siguientes resumen esos informes. Si hay dudas, el informe íntegro manda. Los demás agentes (análisis de mejoras, simplificación y convenciones) solo están resumidos aquí.

## Resumen por agente

| Agente | Estado | Qué encontró |
|---|---|---|
| Análisis de mejoras (GUIA §10) | Terminado | 2 obstáculos reales, 8 fricciones menores, 4 sin obstáculo |
| Buscador de simplificación | Terminado | 7 limpiezas de código y documentación |
| Buscador de convenciones y documentación | Terminado | 8 hallazgos: 1 de build, 7 de documentación y tests |
| Buscador C (rastreo entre archivos) | Terminado | 8 hallazgos, el más preocupante es la estructura de módulos |
| Buscador A (línea a línea) | Terminado (reanudado) | 9 hallazgos: 1 sobre las reglas del juego, 5 sobre tests, 3 de build y herramientas |
| Buscador E (envoltorios y pares inversos) | Terminado (reanudado) | 14 hallazgos: 9 ya cubiertos por otros agentes y 5 nuevos. Más 12 comprobaciones de ida y vuelta |
| Buscador D (trampas del lenguaje, JVM y Android) | Terminado (reanudado) | 15 hallazgos: 10 ya cubiertos por otros agentes y 5 nuevos. Más una lista de áreas limpias |
| Buscador de reutilización | Terminado (reanudado) | 14 hallazgos: 8 ya cubiertos por otros agentes y 6 nuevos o con aportación nueva. Más una lista de áreas limpias |
| Buscador de eficiencia | Terminado (reanudado) | 15 hallazgos: 10 ya cubiertos por otros agentes y 5 nuevos. Más una lista de áreas limpias |
| Revisión principal `/code-review max` | Detenida por mí | Sin informe final |

## 1. Análisis de mejoras (GUIA §10)

Conclusión: el motor de reglas (tablero, movimientos, BFS) no bloquea ninguna mejora. Los problemas están en las semillas, en el formato de guardado y en la falta de una clase de sesión de partida.

| Mejora | Veredicto | Causa |
|---|---|---|
| 1 Deshacer | Fricción menor | El historial marca la jugada deshecha, pero no guarda cuándo se deshizo |
| 2 Resolver paso a paso | Sin obstáculo | `Solver.solve` devuelve la lista de jugadas desde cualquier tablero |
| 3 Mostrar el mínimo | Sin obstáculo | `Challenge.minMoves` ya existe |
| 4 y 12 Tiempo máximo | Fricción menor | No hay límite de tiempo ni estado de partida en el guardado |
| 5 Varias partidas | Fricción menor | El lector JSON es estricto: rechaza campos nuevos |
| 6 Repetir partidas | **Obstáculo real** | El guardado no tiene versión del generador ni los retos |
| 7 Multijugador | Fricción menor | Faltan jugador, uso de pistas y forma de terminar |
| 8, 11, 13b Gráficos, sonido, animación | Sin obstáculo | `core` no usa símbolos Unicode |
| 9 Peones | **Obstáculo real** | Un tipo nuevo en `PieceType` cambia la partida de cada semilla |
| 10 Tutorial | Fricción menor | `restore` solo reconstruye partidas con semilla |
| 13 Medallas | Fricción menor | Faltan los mismos datos que en la mejora 7 |

Hallazgos adicionales de este agente:
- **Resuelto 19-11-2026 (`GameSession`).** **No existía una clase de sesión de partida en `core`.** Nada juega, deshace, detecta "resuelto" ni avanza de reto. La fase 6 escribiría esa lógica dentro de Compose. Confianza alta.
- **Dos reglas que se contradicen.** GUIA §6 trata deshacer como parte de la v1. GUIA §10 lo lista como mejora. PLAN fase 7 incluye deshacer y pista. Ya resuelto por el autor: entran en la v1.
- **Documentos desactualizados:** `../../../docs/ARQUITECTURA.md` líneas 4, 46, 220 y 239–241, y `SEGUIMIENTO.md` línea 17.
- **Sin verificar:** si `shared` puede depender de `core` desde `commonMain`. Sin medir: la velocidad en el móvil.
- **Decisiones de reglas que dependen del autor** (peones): si el peón es simétrico o tiene dirección, si depende del color, si sus movimientos son reversibles, su máximo y si son intercambiables. Más: si las jugadas de la pista cuentan, si el "mínimo conseguido" cuenta los movimientos tras deshacer, cómo construir rangos para N retos y cómo puntúa un fin por tiempo.

## 2. Buscador de simplificación

Son limpiezas. Ninguna cambia el comportamiento del juego.

| Dónde | Hallazgo | Confianza | Gravedad |
|---|---|---|---|
| `GameGenerator.kt` | El sorteo de piezas está duplicado (`drawPieces` y `generate`). `forcedPieces` es un gancho solo de tests. `pieceSets()` se recalcula en cada llamada | Alta | Baja |
| `SaveFormat.kt` | `catch (SaveException) { throw e }` no hace nada. El texto se parsea dos veces | Alta | Baja |
| Tests (`GameGeneratorTest`, `BoardTest`, `SolverTest`) | Comentarios antiguos (23 s por partida). Un ayudante repite `Move.parse`. El mismo `fold` de `board.move` aparece tres veces | Alta | Baja |
| `Board.parse` | Doble negación difícil de leer. Un `require` que modifica un mapa. Comentario de `of` desactualizado | Media | Baja |
| `GameGenerator.attempt` | Mapa de candidatos que se copia a lista. Depende de que el mapa conserve el orden | Media | Baja |
| `../../../shared/build.gradle.kts` y `libs.versions.toml` | Restos de la plantilla: dependencias repetidas o sin uso, código `Greeting`, tres tests `1 + 2` | Media | Baja |
| `../../../docs/TECNOLOGIA.md` | Versiones y estado repetidos en varios documentos que ya no coinciden | Media | Media |
| `Notation.toAlgebraic` | La rama `else` no se puede alcanzar con las piezas de la v1 | Baja | Baja |

## 3. Buscador de convenciones y documentación

| Dónde | Hallazgo | Confianza | Gravedad |
|---|---|---|---|
| `../../../desktopApp/build.gradle.kts`, `shared/build.gradle.kts` (`jvm()`) | No fijan `jvmTarget`. Compilan al bytecode del JDK que ejecuta Gradle (versión 69 con JDK 25). Incumple la regla de `../../../AGENTS.md`. `core` y Android sí están en 17 | Alta | Media |
| `../../../docs/GUIA.md` §5, §7, §8 | El guardado real lleva `ranges` y no lleva total ni mínimos. La semilla sola no reproduce la partida. No se cambió primero el documento | Alta | Media |
| `../../../AGENTS.md` | Cita `desktopMain`, pero el conjunto de fuentes se llama `jvmMain`. Falta `kotlinx-serialization` en la sección Stack. **Resuelto 18-11-2026** | Alta | Media |
| `../../../AGENTS.md`, `TECNOLOGIA.md` | Rutas de la máquina del autor en ficheros versionados, contra la regla de `../../../AGENTS.md` | Media | Baja |
| `../../../docs/TECNOLOGIA.md` | Dice que el SDK de Android está pendiente. Recomienda la plataforma 36, pero `compileSdk` es 37. Deja la versión de AGP sin fijar. Se contradice sobre el BFS y los tests de Android | Alta | Media |
| `../../../docs/ARQUITECTURA.md` | Describe la fase 4. Faltan generador, notación y guardado. Dice "sin dependencias" y 0,4 s por partida (real: unos 10 ms) | Alta | Media |
| `../../../docs/SEGUIMIENTO.md` | La fase 5b sigue "En curso". Dice 95 tests; el informe de tests dice 96 | Media | Baja |
| `../../../docs/APRENDER_KOTLIN.md` | Cita código del `Board` antiguo que ya no existe. Repite que el bytecode de escritorio es 17 | Alta | Baja |
| Tests de `core` | Faltan tests que citen: color aleatorio, sorteo uniforme del mínimo, GUIA §7 y primer tablero aleatorio. El test de estadísticas solo imprime. `Map.merge` de Java contra la regla de `core` | Media | Media |
| `../../CONSEJOS_CLAUDE.md` | Dice que no hay git ni `../../../CLAUDE.md`. Ahora existen. No se edita sin que el autor lo pida | Media | Baja |

Nota de esta sesión: al ejecutar `./gradlew :core:test --rerun` el 15-11-2026 conté 98 tests, no 96. Los documentos no coinciden con esa cifra.

## 4. Buscador C (rastreo entre archivos)

| Dónde | Hallazgo | Confianza | Gravedad |
|---|---|---|---|
| `../../../core/build.gradle.kts` | `core` es un módulo JVM puro. La fase 6 quiere usarlo desde `commonMain` de `shared`. El código común puede no ver `Board`, `Game` ni `Solver`. Cambiar la estructura exige aprobación del autor. Se comprueba con un spike | Baja | Alta |
| `../../../AGENTS.md` línea 39 | `./gradlew test` no ejecuta ningún test de `shared`. Solo corre `:core:test`. El test Android de `shared` nunca se ha ejecutado. **Resuelto 18-11-2026:** `shared` añade `jvmTest` y `testAndroidHostTest` a `test` (commit `b95e7ec`) | Media | Media |
| `SaveFormat.restore` | Con rangos absurdos en un fichero editado lanza `IllegalStateException` o bloquea el hilo. Los demás errores sí se convierten en `SaveException` | Media | Media |
| `SaveFormat.kt` | El guardado no tiene versión del generador. Si el generador cambia, se puede reanudar con otro Reto sin aviso. El agente reprodujo el caso en una copia en memoria: el primer tablero coincidía en 197 de 200 semillas y el Reto 1 cambiaba en 81 de 200 | Media | Alta |
| `../../../shared/build.gradle.kts` línea 11 | `jvmTarget` no fijado en el destino `jvm()` (mismo hallazgo que en la sección 3) | Alta | Media |
| `../../../docs/GUIA.md` línea 75 | Dice que el guardado lleva el total; el código lo deriva (mismo hallazgo que en la sección 3) | Alta | Media |
| `../../../docs/ARQUITECTURA.md` y otros | Documentos desactualizados (mismo hallazgo que en la sección 3) | Alta | Media |
| `../../../core/build.gradle.kts` línea 10 | Compilar con JDK 25 y `jvmTarget = 17` no protege la API. Una llamada como `removeFirst()` sobre una lista de Java compila, pero falla en Android anterior a la versión 15. Hoy no hay ningún caso | Baja | Baja |

## 5. Buscador A (línea a línea)

Este agente usó una copia del generador escrita en Python, en memoria, para medir estadísticas. La copia reproduce las 60 partidas guardadas (480 líneas, 0 diferencias). Las cifras de estadísticas no se han ejecutado en Kotlin. Cada hallazgo indica qué se verificó leyendo y qué se dedujo.

| Dónde | Hallazgo | Confianza | Gravedad |
|---|---|---|---|
| `GameGenerator.kt:51` | **Resuelto 19-11-2026.** **Caballo congelado.** El primer Juego puede poner un caballo en `b2`, donde no tiene ningún movimiento. Eso inmoviliza también un alfil de esquina. Ejemplo: la semilla 42 (`Tb1 Cb2 Cb3 Dc2 Ac3`) deja `Cb2` y `Ac3` quietos en los 7 retos. El juego tiene solo 210 tableros alcanzables. En 3000 partidas simuladas, 412 (13,7 %) tienen al menos una pieza inmóvil, 185 (6,2 %) tienen dos o más y 9 tienen tres. GUIA no dice que esto sea intencionado. Corregirlo cambia la partida de cada semilla, así que conviene decidirlo antes de que existan guardados. Decide el autor, porque toca las reglas | Media | Alta |
| `GameGeneratorTest.kt:116` | Ningún test ejecuta el bucle de reintentos del generador ni su excepción final. Las semillas 1 a 60 aciertan al primer intento. En la copia, las semillas 69, 76, 154, 220 y 258 necesitan un segundo intento (cerca del 1 % de las partidas). Un cambio en cómo un reintento usa el generador aleatorio cambiaría esas partidas sin avisar | Media | Media |
| `BoardTest.kt:196` | Ningún test fija el orden de movimientos del rey. Ese orden decide la partida de 34 de las 60 semillas guardadas (las que contienen rey). La única partida de referencia, la semilla 1, no tiene rey. Invertir el orden del rey cambia 34 de 60 partidas y deja los tests en verde | Media | Media |
| `GameGenerator.kt:60` | El sorteo salta los niveles sin tablero libre. GUIA §5 dice que cada valor sale con la misma probabilidad. En 1,25 % de los retos simulados hay valores del rango permitido que no pueden salir (ejemplo: semilla 57, reto 7, rango 7–9, solo sale 7). El modo debug mostraría mínimos imposibles | Baja | Baja |
| `BoardTest.kt:70`, `GameGeneratorTest.kt:107`, `BlockingTest.kt:9` | Tests que no comprueban lo que dicen. El test de GUIA §3 mueve la misma torre dos veces y nunca dos piezas distintas. El test de estadísticas no tiene aserciones y usa APIs solo de Java. Un comentario habla de `Ra2`, pero la casilla `a2` tiene un caballo. El sorteo uniforme de GUIA §5 no tiene test | Media | Media |
| `core/build.gradle.kts:4` | `core` es un módulo JVM y la fase 6 lo quiere usar desde `commonMain` (mismo hallazgo que el buscador C). Recomienda probarlo antes de la fase 6 | Baja | Alta |
| `tools/solver-check/brute_solver.py:159` | Si falla una autocomprobación, el script solo imprime `FAIL`, escribe los resultados y termina con código 0. `import sys` no se usa | Media | Baja |
| `GeneratorConfig.kt:7` | Un rango vacío como `5..4` produce el mensaje "debe empezar en 1 o más", que señala el problema equivocado. Hay que separar las dos comprobaciones | Alta | Baja |
| `shared/build.gradle.kts:34` | `implementation(libs.compose.uiTooling)` en `androidMain` mete herramientas de depuración en la versión de release. `androidApp` ya usa `debugImplementation` | Baja | Baja |

## 6. Buscador E (envoltorios y pares inversos)

Este agente también usó una copia del generador en Python, en memoria, y no ejecutó Kotlin. Marca cada dato como leído (R), comprobado en memoria (M) o deducido (I).
Comprobó el código tras los commits de documentación y confirma que el código no ha cambiado desde `7b1c26a`.

Respuesta a tu pregunta: **los cuatro puntos que mencionaba el agente principal sí estaban cubiertos** por A y C. E aporta más datos en varios de ellos y cinco hallazgos nuevos.

### 6.1 Hallazgos ya cubiertos por otro agente

| Tema | Cubierto por | Qué añade E |
|---|---|---|
| `SaveFormat.restore` lanza `IllegalStateException` o se bloquea con rangos absurdos (`SaveFormat.kt:85`) | Buscador C | `"ranges":["20-20"]` escapa como error no controlado (M). `"1-2147483647"` recorre unos 2.100 millones de enteros por reto. Las comprobaciones baratas de las líneas 86–91 podrían ir antes de generar la partida. Solo existe un tipo `SaveException`, con texto en inglés: la interfaz no distingue "versión nueva" de "fichero dañado" sin leer el texto | 
| **Resuelto 19-11-2026.** Caballo congelado (`GameGenerator.kt:45-51`) | Buscador A | En 6000 semillas, el 14,0 % de las partidas aceptadas tiene una pieza inmóvil. En esas partidas hay de media 510 tableros alcanzables, frente a 3007 en las demás. Los 198 reintentos del generador en 20.000 semillas empiezan todos con un caballo en `b2`. Los conjuntos con dos caballos lo sufren en un 20–27 % de las partidas; los 4 conjuntos sin caballo, nunca. Propone tres opciones: documentarlo en GUIA, volver a sortear el primer tablero (cambia unas 15 % de las semillas) o restringir dónde van los caballos. Decide el autor |
| `jvmTarget` no fijado | Convenciones y C | Comprobó los bytes de las clases: versión 61 en `core`, en el destino Android de `shared` y en `androidApp`; versión 69 en el destino `jvm()` de `shared` y en `desktopApp`. Con JDK 21 saldría 65. Una configuración de ejecución del IDE con JDK 21 fallaría con `UnsupportedClassVersionError` |
| Reintentos del generador sin test (`GameGeneratorTest.kt:116`) | Buscador A | Estadística sobre 20.000 semillas: 19.808 aciertan al primer intento, 186 necesitan dos y 6 necesitan tres. Candidatas concretas: semilla 69 (`RAACC`) y semilla 76 (`DAACC`). Son predicciones de la copia en Python: hay que confirmarlas en Kotlin antes de fijarlas como tests de referencia |
| El guardado no tiene versión del generador (`SaveFormat.kt:22-31`) | Buscador C | Si se corrige el caballo congelado, cambia la partida de las semillas afectadas. Un guardado antiguo fallaría con "las jugadas no llevan a...", aunque el fichero esté bien |
| `../../../docs/GUIA.md` §8 frente al guardado real | Convenciones y C | Sin novedades |
| GUIA §5 "cada valor sale con la misma probabilidad" (`GameGenerator.kt:60-65`) | Buscador A | En 3000 semillas, el rango permitido pierde un valor en 161 partidas en el reto 7 (casi siempre el 9). Las partidas con caballo congelado están sobrerrepresentadas. Confianza media |
| Documentos desactualizados | Convenciones y C | Añade que `../../../docs/PLAN.md` línea 33 lista mejoras que `SEGUIMIENTO.md` línea 189 dice que no se hicieron |
| Rama `else` de `toAlgebraic` inalcanzable (`Notation.kt:18`) | Simplificación | Sin novedades |

### 6.2 Hallazgos nuevos de E

| Dónde | Hallazgo | Confianza | Gravedad |
|---|---|---|---|
| `SavedGame.kt:12-19`, `SaveFormat.kt:33` | `SavedGame` no comprueba sus propias reglas: que historial y tiempos tengan `currentChallenge` elementos, que `currentChallenge` esté entre 1 y 7 ni que los rangos sean válidos. Solo `restore` lo comprueba. Si la interfaz guarda con `currentChallenge = 8` tras el reto 7, o avanza sin añadir las entradas vacías, `encode` genera un texto que `restore` rechaza después. Ese guardado no se puede volver a abrir. Una partida terminada no tiene representación documentada: la única pista es el test (`currentChallenge = 7` con el tablero igual al último Reto) | Media | Alta |
| `SaveFormatTest.kt:10-11` | **Resuelto 19-11-2026** (hallazgo 4 cambió la partida; la semilla 42 alcanza ahora 3.360 tableros y un test lo exige). La semilla 42 del test de guardado es una partida degenerada: dos piezas inmóviles y solo 210 tableros alcanzables. Los tests de guardar, cargar y de tamaño nunca prueban una partida normal | Alta | Baja |
| `SaveFormatTest.kt:92` | Hay caminos de `SaveException` sin test: rangos inválidos en `restore` (`SaveFormat.kt:83`), tiempo negativo (`:91`), jugada ilegal en el historial (`:97`) y texto erróneo de tablero, jugada o rango en `decode`. Solo se prueban errores de sintaxis y `{}`. Si se borra el `catch` de las líneas 94–98, ningún test falla | Alta | Media |
| `SaveFormat.kt:92-100` | **Resuelto 19-11-2026** (ver hallazgo 30 de la lista única). `restore` era indulgente en dos casos: acepta una jugada deshecha que nunca fue legal (`a1-a1`) y acepta jugadas de ida y vuelta sobrantes tras llegar al Reto. Afectaría a la mejora de repetir partidas guardadas | Baja | Baja |
| `SaveFormat.kt:49` | Un fichero guardado con BOM UTF-8 (por ejemplo, por el Bloc de notas antiguo de Windows) probablemente falla en `decode`. No se ha ejecutado | Baja | Baja |

### 6.3 Comprobaciones de ida y vuelta (E)

Todas en memoria con la copia en Python, salvo indicación.

| Par | Alcance | Se cumple |
|---|---|---|
| `Board.toString` y `Board.parse` | 193.402 tableros | Sí, 0 diferencias |
| Movimientos del `Board` frente a GUIA §3 | 193.401 tableros, geometría independiente | Sí, 0 diferencias |
| `Move.toString` y `Move.parse` | 81 de 81 pares | Sí |
| Marca `~` más jugada | 162 casos | Sí |
| Rango a texto `"a-b"` y vuelta | límites no negativos, vacíos y `Int.MAX_VALUE` | Sí |
| Rango a texto y vuelta | cualquier límite negativo | **No** (`-3..5` da tres partes). Sin impacto hoy, porque `GeneratorConfig` exige mínimo 1 |
| `SavedGame` a JSON y vuelta | casos de test | Sí. Semillas y tiempos extremos sin probar (deducido) |
| Mover y deshacer | 1.465.824 jugadas legales | Sí, 0 fallos |
| `solve` frente a `levels` | 2385 pares | Sí |
| `levels(maxDepth)` frente a `levels().take(...)` | 6 profundidades, 60 inicios | Sí |
| `toAlgebraic` | 139.860 tableros, 1.050.000 jugadas | Sí, 0 cadenas ambiguas |
| Semilla a `Game` | segunda llamada idéntica, incluidas las semillas 69 y 76 | Sí |

Para decodificar y restaurar con la semilla 42:
- **Se aceptan, correcto:** partida nueva, a mitad de reto, reto resuelto sin avanzar, avanzado con la entrada vacía, partida terminada con `current = 7`, deshacer cada jugada, deshacer y repetir, y una jugada deshecha en medio.
- **Se rechazan, correcto:** tiempo negativo, entrada vacía olvidada al avanzar y partida terminada con `current = 8` (estos dos últimos son huecos de representación).

### 6.4 Lo que E no encontró

E no menciona cuatro hallazgos de A: el orden de movimientos del rey sin test, los tests que no comprueban lo que dicen, la salida del script de `brute_solver.py` y `ui-tooling` en la versión de release.

## 7. Buscador D (trampas del lenguaje, JVM y Android)

Este agente trabajó sin leer los informes de los otros, así que su lista es independiente. Usó la misma copia en Python del generador, bytecode de los `.jar` ya compilados y lectura de ficheros. No ejecutó Gradle, ni el emulador, ni una versión de release. Vio que el repositorio estaba en el commit `858545c`: desde el commit `7b1c26a` solo cambiaron `../../../docs` y `.gitignore`.

### 7.1 Hallazgos ya cubiertos por otro agente

| Tema | Cubierto por | Qué añade D |
|---|---|---|
| `jvmTarget` no fijado (`shared/build.gradle.kts:11`, `desktopApp`) | Convenciones, C y E | Bytecode de los `.jar`: versión 69 en `shared-jvm.jar` y `desktopApp.jar`, 61 en `core.jar`. El historial de git muestra que el único `jvmTarget` que se añadió a `shared` es el de Android. Además, `../../../local.properties` tiene una clave `org.gradle.java.home` que Gradle no lee (`~/.gradle/gradle.properties` sí existe, con `org.gradle.java.home=/opt/java/jdk-25`; esta frase estaba mal), así que la configuración de `AGENTS.md` no está activa |
| `restore` lanza `IllegalStateException` (`SaveFormat.kt:85`) | C y E | Con 7 rangos `50-60` hace 1000 recorridos BFS y 4.951.800 estados visitados: unos 3,8 s en el PC, más en el móvil. En Android bloquearía el hilo principal (ANR). Un rango como `1-2000000000` recorre unos 2.000 millones de enteros por reto |
| BOM al decodificar (`SaveFormat.kt:49`) | E | Confirma el fallo leyendo el analizador de kotlinx 1.13.0: solo trata como blancos 32, 10, 13 y 9. Añade que `Board.parse` (`Board.kt:165`) tampoco trata como separadores U+FEFF, U+200B ni U+200E/F: un tablero pegado con un carácter invisible produce un error que muestra un token idéntico a uno válido. Confianza media |
| `docs/GUIA.md:75` frente al guardado | Convenciones y C | Sin novedades |
| `../../../docs/ARQUITECTURA.md` y `APRENDER_KOTLIN.md` desactualizados | Convenciones, C y E | Sin novedades |
| `../../../docs/TECNOLOGIA.md` con afirmaciones falsas (SDK, plataforma 36, AGP) | Convenciones | Sin novedades |
| Test de estadísticas sin aserciones (`GameGeneratorTest.kt:107`) | A y convenciones | Añade que Gradle oculta la salida de `println`, porque no hay `testLogging`. Además, `PerformanceTest.kt:41-42,52` comprueba límites de 150 ms y 500 ms en la suite normal; el propio comentario de la clase acepta que pueden fallar en máquinas lentas |
| `ui-tooling` en la versión de release (`shared/build.gradle.kts:34`) | A | Dice que `PreviewActivity` probablemente está exportada. No se ha construido una versión de release |
| Rutas de la máquina en ficheros versionados | Convenciones | Las encuentra en `AGENTS.md:17-18`, `TECNOLOGIA.md:75-76` y también en `docs/PLAN-PREVIA-FASE-6.md:71`, que escribí yo. Confianza baja |
| Sin `-Xjdk-release` (`core/build.gradle.kts:8`) | C | Confirma con `javap` que `Solver.kt:27` usa `kotlin.collections.ArrayDeque.removeFirst` y no el miembro de JDK 21. Todos los `java.*` que usa `core` son de nivel Java 8. Riesgo latente, sin casos hoy |

### 7.2 Hallazgos nuevos de D (todos de confianza baja)

| Dónde | Hallazgo | Gravedad |
|---|---|---|
| `MainActivity.kt:12`, `App.kt:25,29` | `enableEdgeToEdge()` usa el estilo automático, que sigue el modo noche del teléfono. `App()` dibuja siempre el tema claro. En modo oscuro del sistema, los iconos de la barra de estado serían claros sobre un fondo claro. Se comprueba con `adb shell cmd uimode night yes` en el emulador con API 35 y una captura. No se ha probado | Baja |
| `../../../.gitignore`, `Board.kt:9`, `ARQUITECTURA.md:154`, `SEGUIMIENTO.md:187,196`, `README.md:14` | El commit `858545c` ignora `../..`, pero cuatro ficheros de esa carpeta siguen versionados y documentos entregables los citan. Los ficheros nuevos de `notas/` no se versionan, y un `git rm --cached` posterior rompería esas referencias | Baja |
| `TECNOLOGIA.md:103` | Describe `./gradlew packageMsi` en Windows, pero no menciona que hace falta el WiX Toolset para construir el `.msi`. Una búsqueda sin distinguir mayúsculas no encuentra "wix" en ningún documento. Que jpackage lo necesite es una deducción, no se ha ejecutado | Baja |
| `SaveFormat.kt:99` | `restore` acepta un reto actual ya resuelto, porque `expected = saved.board` coincide con el objetivo. El formato no tiene una marca de "resuelto, esperando Siguiente". Un guardado hecho en la pantalla de felicitación se carga bien, y la aplicación debe tratar ese caso aparte. GUIA §8 no dice qué significa ese estado. Se relaciona con el hallazgo de E sobre la partida terminada | Media |
| `core/src/test/.../BoardTest.kt` | No hay un test exhaustivo de las reglas de movimiento contra un generador sencillo. Hoy se cubren con posiciones escritas a mano más pruebas indirectas. La comprobación exhaustiva de 139.860 tableros tardó 3,7 s en Python: sería barata como test permanente en Kotlin. Es una sugerencia | Baja |

### 7.3 Áreas que D revisó y encontró limpias

- **Reglas de movimiento.** Comparó la copia en Python de las tablas de rayos de `Board.kt` con el resolvedor independiente `../../../tools/solver-check/brute_solver.py`. Cubrió todas las colocaciones de los 22 conjuntos de piezas (139.860 tableros) y encontró 0 diferencias. La copia reproduce las 60 partidas guardadas, los tamaños de nivel de `tmp/levels-depth.txt` y los 12.930 estados de `PerformanceTest`.
- **Reintentos del generador.** En 20.000 semillas: 19.808 aciertan al primer intento, 186 necesitan dos y 6 necesitan tres. Los 198 intentos fallidos empiezan con un caballo en `b2` y solo ocurren en conjuntos con dos alfiles. `MAX_ATTEMPTS = 1000` sobra con la configuración por defecto.
- **SplitMix64.** Las constantes con signo equivalen a las de referencia. El muestreo por rechazo no tiene sesgo.
- **Determinismo.** Todos los `HashSet` y `HashMap` de `core` se usan solo para pertenencia. Los resultados ordenados salen de estructuras que conservan el orden de inserción.
- **Trampas de Kotlin.** Orden de inicialización del `companion`, retornos no locales, `+=` sobre listas, aritmética de caracteres y desplazamientos, `uppercaseChar`, `require` con efecto secundario en `Board.kt:180` y orden de los `catch` en `SaveFormat`: sin problemas.
- **Android.** La concatenación de cadenas con `StringConcatFactory` ya pasó por D8 en una clase de `shared`. `enableEdgeToEdge()` se llama antes de `super.onCreate`. Se aplica `safeContentPadding()`. La biblioteca nativa `libandroidx.graphics.path.so` tiene alineación de 16 KB en arm64-v8a y x86_64 (las ABI de 32 bits no se comprobaron).
- **Wrapper y git.** `gradlew` tiene permisos 755, `distributionSha256Sum` está presente y `.gitattributes` trata los finales de línea.
- **Tests registrados.** Hay 98 anotaciones `@Test`, y los resultados guardados muestran 15 suites con 0 fallos. D no volvió a ejecutarlos.
- **Compose Desktop.** `mainClass` coincide con `MainKt` y `packageVersion = "1.0.0"` es válido para MSI.

### 7.4 Lo que D no verificó

No ejecutó Gradle, el emulador ni una versión de release. Los hallazgos de modo oscuro y de `ui-tooling` se apoyan en lectura y conocimiento. El requisito de WiX y el tratamiento de `../../../local.properties` por Gradle vienen de su conocimiento, no de una comprobación.

## 8. Buscador de eficiencia

Este agente usó la misma copia en Python del generador, que reproduce la partida de la semilla 1. Marca cada dato como leído, comprobado en memoria o deducido. Los tiempos salen de las cifras de `PerformanceTest` (12.930 estados en 9–13 ms). No midió nada en un móvil. No modificó ficheros ni ejecutó Gradle. Corrigió un número de línea de su primer informe: el filtro de `allowed` está en la línea 60, no en la 58.

### 8.1 Hallazgos ya cubiertos por otro agente

| Dónde | Cubierto por | Qué añade el buscador | Gravedad |
|---|---|---|---|
| `SaveFormat.kt:85` | C, E y D | `restore` ejecuta el generador antes de las comprobaciones baratas, y `GeneratorConfig` no limita el número de rangos. Con 10.000 rangos `1-9` un intento fallido expande entre 6,2 y 26,7 millones de tableros (de 5 a 25 s en el PC, deducido). Una partida inválida normal paga un intento completo: unos 10 ms. Propone mover las líneas 86–91 antes de generar, limitar el número de rangos (por ejemplo 20) y limitar `last` a 15 | Media |
| `GameGenerator.kt:37` | C, E y D | 1000 reintentos con un BFS completo cada uno, aunque el fallo sea seguro. Con `[30-30]` hace de 2,47 a 4,95 millones de expansiones (de 2 a 5 s en el PC, deducido). El nivel más profundo de los 22 conjuntos de piezas es 15 (calculado exacto). La tabla por defecto va bien. Propone rechazar rangos inalcanzables en `GeneratorConfig` y convertir el fallo en `SaveException` | Media |
| `shared/build.gradle.kts:11`, `desktopApp` | Convenciones, C, D y E | Versión de clase 69 en `desktopApp` y en el destino `jvm()` de `shared`; 61 en `core`. Los registros del demonio muestran demonios de Gradle con JDK 21 y con JDK 25. `../../../tmp/run.log` dice "JVM has changed" | Media |
| `GameGenerator.kt:60` | C, E y D | `allowed.filter` recorre cada entero del rango, aunque solo pueden coincidir 16 valores. Con `1-2147483647` son 2.100 millones de vueltas por reto. Propone `allowed.first..minOf(allowed.last, levels.lastIndex)` | Media |
| `docs/ARQUITECTURA.md:220` | Convenciones, C, D y E | "0,4 s por partida" es unas 40 veces mayor que lo real. La misma tabla del documento dice 52 ms para 5 partidas | Media |
| `GameGenerator.kt:12,25` | Simplificación | `pieceSets()` se reconstruye en cada llamada: 151 llamadas recursivas. El test del sorteo la llama 2000 veces. En producción, una vez por partida, sin coste | Baja |
| `SaveFormat.kt:49,53` | Simplificación | `decode` analiza el texto dos veces. Los guardados pesan menos de 2 KB: unos 0,1–0,3 ms | Baja |
| `PerformanceTest.kt:42,52` | D | Comprueba tiempos reales en la suite normal (límites de 150 ms y 500 ms). Propone etiquetarlos y ejecutarlos en una tarea aparte | Baja |
| `GameGenerator.kt:61` | Simplificación | `associateWith` filtra todos los niveles permitidos, pero solo se usa el elegido. En 600 partidas recorre 6124 elementos y necesita 2250. Propone buscar primero qué niveles tienen un tablero libre y filtrar solo el elegido, sin cambiar la secuencia aleatoria | Baja |
| `shared/build.gradle.kts:34` | A y D | `ui-tooling` llega al classpath de release. Estima menos de 1 MB. No construyó una versión de release | Baja |

### 8.2 Hallazgos nuevos del buscador de eficiencia

| Dónde | Hallazgo | Confianza | Gravedad |
|---|---|---|---|
| `GameGenerator.kt:27`, `SaveFormat.restore`, `Solver.solve` | Son llamadas que bloquean el hilo. Las fases 6 y 7 las llamarán desde el código de la interfaz, y solo existen tiempos del PC. En 3000 semillas, una partida expande de media 6700 tableros (máximo 17.000) y crea 54.500 objetos `Board` (máximo 159.000). En un móvil serán decenas o pocos cientos de milisegundos (deducido), lo bastante para perder fotogramas en un `onClick`. Una pista con `solve` expande de media 3956 aristas y hasta 44.850. Propone ejecutarlas en `Dispatchers.Default`, generar una vez por partida y medir en el móvil | Media | Media |
| `Solver.kt:54` y `:28` | `levels()` crea un `Board` por arista, y `solve()` también crea un `Move` y un `Pair`. El 88 % de los tableros creados en `levels` se descarta (unos 0,9 MB de basura por partida), y el 80 % en `solve`. Es rápido en el PC, pero es el mayor coste de memoria en un móvil. Propone una función interna que dé el código entero y comprobar `seen` antes de crear objetos | Media | Baja |
| `Board.kt:92` | `hashCode()` devuelve el código empaquetado, que reparte mal los tableros en los cubos de `HashSet` y `HashMap`. Con las reglas de OpenJDK, en el conjunto `RDTAC` usa el 23 % de los cubos, con una cadena máxima de 12. Con una multiplicación mezcladora: 37 % y cadena máxima de 6. Estima un 5–15 % menos de tiempo de BFS (deducido). No cambia las semillas, porque ningún orden depende del hash. Solo cambian los valores del test `hashCode is stable between JVM runs` | Media | Baja |
| `SaveFormatTest.kt:11` | **Resuelto 19-11-2026** (partida en el `companion` con `by lazy`). `private val game = GameGenerator.generate(seed)` es una propiedad de instancia: JUnit 5 regenera la partida en cada método. Son 9 generaciones de la semilla 42 en lugar de 1. El ahorro es de unos 40 ms. `GameGeneratorTest` ya evita este problema con un `by lazy` en el `companion` | Alta | Baja |
| `gradle.properties:3,6` | `org.gradle.parallel` no está activado y los montones de Gradle y de Kotlin son de 3 GB cada uno. Una compilación más el emulador (2 GB) se acerca al límite de la máquina (15.780 MB en total, 4319 MB libres durante su comprobación). Es un consejo, no un defecto | Baja | Baja |

### 8.3 Áreas que el buscador de eficiencia revisó y encontró limpias

- **Camino caliente del BFS.** No copia mapas. `occupied` solo se usa en `toString()`. `forEachMove` y `forEachSuccessor` son funciones internas `inline`, sin objetos de cierre. La tabla `RAYS` se construye una vez (unos 10 KB).
- **Corte de profundidad de `Solver.levels`.** El bucle se detiene antes de expandir el último nivel. Un test lo compara con la búsqueda completa.
- **`Solver.solve`.** Se detiene al primer acierto. El `Pair` de `parent` se crea una vez por tablero descubierto (780 de media).
- **Reintentos con la tabla por defecto.** Los 198 intentos fallidos en 20.000 semillas empiezan todos con un caballo en `b2`. Cada uno cuesta unos 5 ms.
- **`SeededRandom.nextInt`.** Trabajo constante por llamada.
- **`Board.move`, `legalMoves`, `toAlgebraic`, `toString`, `Board.of`, `Board.parse`, `Move.parse`, `Square.parse`.** Se usan por toque, por jugada o al guardar, no en bucles.
- **`SavedGame.movesPerChallenge` y `totalMoves`.** Costo lineal en el historial, que es corto.
- **Suite de tests.** Unos 1,3 s en total. El montón de 512 MB del proceso de test basta.
- **Cachés de Gradle.** La caché de configuración y la de compilación están activadas. Los fallos de caché aparecen solo tras editar `libs.versions.toml` o `../../../shared/build.gradle.kts`, y tras un cambio de JVM.
- **Código de plantilla** de `shared`, `androidApp` y `desktopApp`: sin trabajo al arrancar.
- **`../../../tools/solver-check`.** Se ejecuta fuera de la compilación y tarda unos 20 s.
- **API de JDK 21.** `core` no importa clases `java.*`. `Solver.kt:27` usa el `ArrayDeque` de Kotlin.

### 8.4 Lo que el buscador de eficiencia no comprobó

Tiempos reales en un móvil, arranque en frío, R8 y tamaño de la versión de release, el MSI de Windows, y cualquier cosa que exija ejecutar Gradle. Por eso no sabe si Gradle ignora `org.gradle.java.home` en `../../../local.properties` ni si `ui-tooling` entra en la versión de release.

## 9. Buscador de reutilización

Este agente comparó el repositorio con el informe de esta revisión y con `PLAN-PREVIA-FASE-6.md`. Marca cada hallazgo como leído, comprobado en memoria o deducido. No ejecutó Kotlin ni Gradle. Comprobó en memoria las versiones de clase con `od`, las tablas de direcciones de `Board.kt` frente a `brute_solver.py`, los alias del catálogo frente a los `*.kts` y el comportamiento de `split('-')` con desestructuración.

### 9.1 Hallazgos ya cubiertos por otro agente

| Dónde | Cubierto por | Qué añade el buscador | Gravedad |
|---|---|---|---|
| `shared/build.gradle.kts:11`, `desktopApp` | Convenciones, C, D, E y eficiencia | La regla de `jvmTarget 17` se copia en cada módulo. El bloque 5 del plan añade dos copias más (cinco en total). Propone una sola regla en la raíz: `subprojects { tasks.withType<KotlinCompile>().configureEach { compilerOptions.jvmTarget.set(JvmTarget.JVM_17) } }`. No la probó con el Kotlin integrado de AGP | Media |
| `GameGenerator.kt:25` | Simplificación | `drawPieces` repite el primer sorteo de `generate`. **Aviso para el plan:** el bloque 2 elimina `drawPieces` y `forcedPieces`, y esas son las únicas vías baratas para que los tests alcancen los 22 conjuntos (`GameGeneratorTest.kt:87` y `:95`). Una partida cuesta unos 10 ms, así que recorrer semillas con `generate` sería lento. Propone extraer `drawPieces(random: SeededRandom)`, llamarla desde `generate` y dejar que los tests la usen, en lugar de borrarla | Media |
| `AGENTS.md:30` | Convenciones y A | Sin novedades. `desktopMain` no existe; el conjunto de fuentes es `jvmMain` | Media |
| `../../../docs/TECNOLOGIA.md` | Simplificación y convenciones | Kotlin 2.4.21 aparece en 9 líneas y Gradle 9.9.1 en 7. La línea 134 dice que `legalMoves` "no copia", pero crea un `LinkedHashSet` (`Board.kt:30`). Las líneas 61 y 154 siguen siendo ciertas y no están desactualizadas | Media |
| `../../../docs/ARQUITECTURA.md` | Convenciones, C, D, E y eficiencia | Añade la línea 24 ("Después: generador, notación, guardado") y la lista de tests de las líneas 225–228, que omite `NotationTest` y `SaveFormatTest` | Media |
| `SaveFormat.kt:49` | Simplificación y eficiencia | El análisis doble no es un problema de CPU, sino de mantenimiento: cualquier arreglo de entrada (BOM, límite de tamaño) tendría que ir antes de las dos lecturas. Además, la traducción de errores está escrita como tres bloques `try/catch`. Propone `decodeFromJsonElement` y una función auxiliar `saveError(prefix) { ... }`. No compiló la API | Baja |
| `shared/.../SharedCommonTest.kt:10` y los tres tests `1 + 2` | Simplificación y convenciones | Los alias del catálogo sin uso son exactamente cinco: `junit`, `androidx-testExt-junit`, `androidx-espresso-core`, `androidx-core-ktx` y `androidx-appcompat`. `SEGUIMIENTO.md:202` solo documenta los tres primeros. `uiToolingPreview` se declara en `androidMain` (línea 33) y en `commonMain` (línea 42), y `uiTooling` dos veces para Android (líneas 34 y 59) | Baja |
| `../../../docs/APRENDER_KOTLIN.md` | Convenciones y E | Añade la línea 52 (`while (current != null && ...)`). El ejercicio 3 ya está hecho en `BoardTest.kt:223`. El ejercicio 2 ("acepte minúsculas") contradice `BoardTest.kt:138`, que exige rechazar una letra de pieza en minúscula | Baja |

### 9.2 Hallazgos nuevos, o con aportación nueva

| Dónde | Hallazgo | Confianza | Gravedad |
|---|---|---|---|
| `SaveFormat.kt:95`, `SavedGame.kt:21`, `SolverTest.kt:17`, `SaveFormatTest.kt:22` | La regla "una jugada deshecha no cuenta" y el `fold` que aplica una lista de jugadas a un tablero están escritos por separado en `restore`, en `movesPerChallenge` y en dos tests. No existen `Board.move(Move)` ni una función de repetición. El bloque 3 del plan convierte el deshacer en un evento propio y el bloque 4 añade `GameSession`: cada lugar necesitará la misma regla. Si se actualiza uno y no otro, `totalMoves` no coincide con el tablero que `restore` acepta. Los tests copian el `fold`, así que pueden seguir en verde probando su propia copia. Propone `Board.move(Move)`, `Board.play(List<Move>)` y una función que devuelva las jugadas que cuentan de un historial, antes del bloque 3 | Alta | Media |
| `SolverTest.kt:19` | `moves` es un segundo analizador de la notación, más débil que `Move.parse`. `val (from, to) = it.split('-')` ignora partes sobrantes: `"a1-b3-c2"` se convierte en `a1-b3` sin error. Comprobado con una emulación de la semántica de Kotlin, sin ejecutarla. Además, `SolverTest.kt:98` repite la aserción de `Move.toString` que ya está en `NotationTest.kt:12`. Propone `text.map(Move::parse)` y borrar el test duplicado | Alta | Baja |
| `Board.kt:108` | La conversión casilla–índice está escrita en seis sitios. `SQUARES = Square.ALL.toList()` solo funciona porque `Square.ALL` se recorre por filas, y el tipo `Set<Square>` oculta esa condición. Si alguien reordena `Square.ALL` (por ejemplo por columnas), `index()` seguiría igual, pero `SQUARES[i]` devolvería otra casilla. `GameGenerator.attempt` mezclaría otra lista y cada semilla daría otra partida. Los tests actuales (`KingMovesTest` y la partida de referencia de la semilla 1) lo detectarían, así que es un coste latente de mantenimiento. Propone poner la conversión en `Square` (propiedad `index` y `Square.at(i)`) | Media | Baja |
| `desktopApp/build.gradle.kts:25`, `androidApp/build.gradle.kts:30-31` | La versión de la aplicación se declara por separado: `versionCode 1` y `versionName "1.0"` en Android, y `packageVersion "1.0.0"` en el MSI. El identificador `app.zor.ama` se repite en cuatro sitios más. En la fase 8, si se sube una versión y no la otra, el APK y el MSI llevarían versiones distintas. Windows Installer podría no sustituir una instalación con la misma versión (deducido, no probado). Propone una sola `appVersion` en `../../../gradle.properties` o en el catálogo | Baja | Baja |
| `BoardTest.kt:140` y otros | Siete aserciones usan `assertTrue("x" in e.message!!, e.message)`. `kotlin.test.assertContains` daría un mensaje de fallo propio, y `!!` convierte un mensaje ausente en un `NullPointerException`. El test de estadísticas repite `groupingBy{}.eachCount()` con `Map.merge` de Java. El tablero `Ta1 Ca2 Ab2 Db3 Rc1` aparece 8 veces en 5 ficheros, y `Ta1 Tb1 Ac3 Aa3 Rb2` 4 veces en 3 ficheros, aunque `SolverTest.kt:12-13` ya lo llama `exampleTarget`. Sin cambio de comportamiento. No comprobó que `assertContains` exista para `CharSequence` en kotlin-test 2.4.21 | Media | Baja |
| `tools/solver-check/README.md:17` | La mitad en Kotlin de la comprobación independiente del resolvedor es solo una receta manual: escribir un test temporal, ejecutarlo y borrarlo. Cada nueva comprobación reconstruye el código a mano. D y E rehicieron la comprobación con sus propias copias en Python. Ningún test de `./gradlew test` protege las reglas de movimiento salvo las posiciones escritas a mano | Baja | Baja |

### 9.3 Áreas que el buscador de reutilización revisó y encontró limpias

- **Tablas de direcciones.** `Board.kt` y `brute_solver.py` tienen las mismas tablas de torre, alfil y caballo, en el mismo orden. Las ocho direcciones del rey son las mismas con otro orden, lo que no importa. La duplicación es intencionada, porque `brute_solver.py` se escribió de forma independiente.
- **Bucles del BFS.** `Solver.solve` y `Solver.levels` son dos bucles, pero se comprueban entre sí: `SolverTest`, `PerformanceTest` y `../../../tools/solver-check`.
- **Generación de jugadas.** `legalMoves`, `successors` y `successorsWithMoves` comparten `forEachMove` y `forEachSuccessor`: la lógica de jugadas está escrita una sola vez.
- **Análisis de texto.** `Move.parse` llama a `Square.parse`. `Board.parse` llama a `Square.parse` y a `PieceType.fromLetter`.
- **Espacios en `Board.parse`.** El bucle propio de `isWhitespace` no se puede sustituir por `Regex("\\s+")`, porque `\s` de Java no reconoce el espacio duro y `BoardTest.kt:131` depende de ese caso (deducido de la semántica del JDK).
- **`SeededRandom` y el barajado de Fisher-Yates propio.** Son intencionados, según `../../../AGENTS.md`. El `shuffle` de la biblioteca estándar exige `kotlin.random.Random`.
- **`ArrayDeque` de `Solver.kt`.** No tiene imports, así que `removeFirst` es el miembro del `ArrayDeque` de Kotlin.
- **Rangos de `GameGeneratorTest`.** `maxOf(table.first, previous)..table.last` es una copia deliberada del oráculo de GUIA §5. Los tests usan `GeneratorConfig.DEFAULT` y no copian la tabla.
- **Rangos en `SaveFormat`.** El par `"2-3"` de codificar y decodificar es simétrico. `Board.toString`/`parse` y `Move.toString`/`parse` tienen una sola definición cada uno.
- **Ayudantes de test.** Los tests construyen tableros con `TestSupport.kt`. Las únicas llamadas directas a `Square.parse` están en `SquareTest`, que lo prueba.
- **Ficheros de compilación.** Los niveles de SDK de `androidApp` y `shared` salen solo del catálogo. `kotlin-test`, `kotlin-test-junit5` y el plugin de serialización usan `version.ref = "kotlin"`. Un único `junit-bom` fija JUnit. Ningún literal de versión está repetido entre los `*.kts`.
- **`Board.of` y `pieceCounts()`.** Ambos cuentan piezas por tipo, pero `Board.of` se ejecuta antes de que exista un `Board` y no está en el camino del BFS. Lo dejó como está.
- **Legalidad en `toAlgebraic`.** Repite la comprobación de una línea de `Board.move`, pero solo hay dos usos: no compensa un ayudante.
- **Cifras de rendimiento.** Los tiempos de `../../../docs/ARQUITECTURA.md`, `INFORME-TESTS.md` y el comentario de `PerformanceTest` coinciden.

### 9.4 Lo que el buscador de reutilización no comprobó

No ejecutó Kotlin ni Gradle. Quedan sin comprobar: que la regla de raíz de `jvmTarget` funcione con AGP, el mensaje exacto del compilador para `desktopMain`, que `assertContains` exista para `CharSequence` y el comportamiento de Windows Installer con una versión repetida. No revisó `informes`, que se añadieron después de su primera pasada.

## 10. Pendiente de esta revisión
- Recalcular en Kotlin las semillas de reintento antes de fijarlas como tests. Las semillas 69 y 76 son del generador anterior al arreglo del caballo.
- ~~Decidir el caballo congelado antes de escribir guardados reales.~~ **Hecho 19-11-2026** (commit `4ce01a6`).
- Confirmar con un spike si `shared` puede depender de `core` desde `commonMain`.
- Confirmar con `./gradlew test --dry-run` qué tests ejecuta `./gradlew test`. **Hecho 18-11-2026:** solo `:core:test`. Corregido con `shared` (commit `b95e7ec`).
