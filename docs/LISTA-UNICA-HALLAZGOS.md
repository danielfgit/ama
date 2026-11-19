# Lista única de hallazgos previa a la fase 6

Fecha: 18-11-2026. Une los hallazgos de `REVISION-PREVIA-FASE-6.md` sin duplicados. Ordenada por gravedad.
Fuentes: **An** = análisis de mejoras, **Si** = simplificación, **Co** = convenciones, **A, C, D, E**, **Ef** = eficiencia, **Re** = reutilización.
Confianza (alta/media/baja) y gravedad siguen las leyendas de la revisión. El bloque indica dónde lo cubre `PLAN-PREVIA-FASE-6.md` (— = no cubierto).
Los hallazgos no pasaron por la verificación final de `/code-review max`.

> **Actualización 19-11-2026:** el hallazgo 3 está resuelto por el bloque 2. Los hallazgos abiertos sin bloque pasan al bloque 8 del plan.
>
> **Actualización 18-11-2026:** los hallazgos 7, 8 y 20 están resueltos. El 7 con el plugin `ama.jvm17` (bytecode 61). El 8 con `shared` en `./gradlew test`. El 20 con `AGENTS.md`. Ver las filas.

## Gravedad alta

| # | Hallazgo | Fuentes | Conf. | Bloque |
|---|---|---|---|---|
| 1 | **Resuelto 19-11-2026** (spike del bloque 5: `commonMain` de `shared` depende de `core` y compila en metadata, JVM y Android; sin probar en dispositivo). Antes: `core` es un módulo JVM puro y la fase 6 lo quiere en `commonMain` de `shared`. Puede no resolverse. Cambiar la estructura exige aprobación | C, A, An | Baja | 5 (spike) |
| 2 | **Resuelto 19-11-2026** (bloque 3). El guardado lleva `generatorVersion`, el primer Juego, el color y el objetivo y el mínimo de cada Reto. `restore` usa esos Retos y no regenera, así que un cambio del generador no cambia un guardado. Antes: El guardado no lleva versión del generador ni los retos. Si el generador cambia, un guardado reanuda otro Reto sin aviso (81 de 200 semillas cambian el Reto 1) | C, E, An | Media | 3 |
| 3 | **Resuelto 19-11-2026** (bloque 2). `GeneratorConfig.pieceTypes` vale por defecto los 5 tipos de la v1, así que un tipo nuevo no cambia ninguna semilla hasta que una configuración lo incluya. Test `GUIA 8 a v1 save loads when the config has one more piece type`. Las reglas del peón siguen pendientes del autor. Antes: Un tipo nuevo en `PieceType` (peón) cambia la partida de cada semilla | An | Alta | 2 |
| 4 | **Resuelto 19-11-2026.** Caballo congelado: el primer Juego podía poner un caballo en `b2` sin movimientos (13,7–14 % de las partidas). `attempt` descarta ese primer tablero y el bucle de `generate` sortea otro con la misma semilla. Solo cambian las partidas afectadas. Regla en `GUIA.md` §4; test `GUIA 4 the first board never puts a knight on b2` | A, E | Media | 2 |
| 5 | **Resuelto 19-11-2026** (bloque 3). `SavedGame` comprueba sus reglas en `init` (reto actual, tamaños, tiempos, piezas, mínimos, deshacer vacío). El estado se deduce del tablero: `PLAYING`, `CHALLENGE_SOLVED` y `FINISHED`; el reto 7 resuelto sigue siendo el 7. `outcome` queda reservado para la partida perdida por tiempo. Documentado en GUIA §8 y ARQUITECTURA §6. Antes: `SavedGame` no impone sus reglas. Guardar con `currentChallenge = 8` o sin entradas vacías produce un fichero que `restore` rechaza. No hay representación de partida terminada ni de "reto resuelto, esperando Siguiente" | E, D | Media | 3 y 4 (parcial) |
| 6 | **Resuelto 19-11-2026.** `GameSession` en `core` (jugar, deshacer, pista, avanzar, tiempo y guardar), con 14 tests. Reto resuelto o partida terminada no admiten jugar, deshacer ni pista (GUIA §6). Antes: No existe `GameSession` en `core`: la lógica de jugar, deshacer y avanzar iría dentro de Compose | An | Alta | 4 |

## Gravedad media

| # | Hallazgo | Fuentes | Conf. | Bloque |
|---|---|---|---|---|
| 7 | **Resuelto 18-11-2026** (tests pendientes). `jvmTarget` no estaba fijado en `desktopApp` ni en `jvm()` de `shared`: bytecode 69 con JDK 25. Se aplicó la regla única `build-logic/` (plugin `ama.jvm17`). Corrección: `~/.gradle/gradle.properties` **sí existe** (`org.gradle.java.home=/opt/java/jdk-25`), y el informe D se equivocó. `org.gradle.java.home` en `local.properties` no se lee, y se borró | Co, C, D, E, Ef, Re | Alta | 5 |
| 8 | **Resuelto 18-11-2026.** `./gradlew test` no ejecutaba los tests de `shared`. Ahora ejecuta `jvmTest` y `testAndroidHostTest` (102 tests en total, 0 fallos). Los tests de `shared` siguen siendo la plantilla (`1 + 2`) | C | Media | 5 |
| 9 | **Resuelto 19-11-2026** (bloque 3). `restore` ya no ejecuta el generador y todo error es `SaveException`. `GeneratorConfig` limita a 20 rangos y rechaza rangos inalcanzables, así que `decode` falla en menos de 0,5 s. Antes: `restore` lanza `IllegalStateException` o bloquea el hilo con rangos absurdos (hasta 5–25 s en el PC; ANR en Android). Hay que mover las comprobaciones baratas antes de generar, limitar el número de rangos y convertir todo en `SaveException` | C, E, D, Ef | Media | 3 (falta el límite de rangos) |
| 10 | **Resuelto 19-11-2026** (bloque 3). `GeneratorConfig` rechaza rangos que empiezan por encima de 15 (`MAX_LEVEL`). Antes: El generador reintenta 1000 veces con un BFS completo aunque el fallo sea seguro (por ejemplo `[30-30]`: 2–5 s). Rechazar rangos inalcanzables en `GeneratorConfig` (el nivel máximo es 15) | Ef | Media | — |
| 11 | **Resuelto 19-11-2026** (bloque 3). El generador acota el filtro de `allowed` a `MAX_LEVEL`. Test con `2..Int.MAX_VALUE`. Antes: `allowed.filter` recorre cada entero del rango (2.100 millones con `1-2147483647`) | Ef, C, E, D | Media | — |
| 12 | `generate`, `restore` y `solve` bloquean el hilo. La interfaz debe llamarlas desde `Dispatchers.Default`. Falta medir en un móvil | Ef | Media | — (nota para la fase 6) |
| 13 | **Resuelto 19-11-2026** (bloque 2b: `Board.move(Move)`, `Board.play` y `countedMoves()`). Antes: la regla "una jugada deshecha no cuenta" y el `fold` de jugadas están escritos en cuatro sitios. Faltan `Board.move(Move)`, `Board.play(lista)` y una función de jugadas contadas, antes del bloque 3 | Re | Alta | 2b |
| 14 | **Resuelto 19-11-2026** (`drawPieces(random, config)` se conserva y los tests la usan). Antes, aviso al plan: el bloque 2 borra `drawPieces` y `forcedPieces`, la única vía barata para que los tests alcancen los 22 conjuntos. Extraer `drawPieces(random)` en lugar de borrarla | Re | Media | 2 (hay que corregirlo) |
| 15 | **Resuelto 19-11-2026.** Test del bucle de reintentos en `GameGeneratorTest`: las semillas 5, 8, 69, 76, 30 y 104 descartan 1, 1, 2, 2, 3 y 4 intentos (calculadas en Kotlin; 69 y 76 coinciden con el cálculo antiguo). La semilla 1 no necesita ninguno. `attempt` pasa a `internal`. Probado: quitar el descarto del caballo en `b2` rompe el test. Antes: Ningún test ejecuta el bucle de reintentos del generador. Candidatas: semillas 69 y 76 (por confirmar en Kotlin) | A, E | Media | — |
| 16 | **Resuelto 19-11-2026.** `KingMovesTest` fija el orden de `legalMoves` del rey (esquina y centro). Probado: invertir las direcciones rompe el test. Antes: Ningún test fija el orden de movimientos del rey. Invertirlo cambia 34 de 60 partidas y los tests siguen en verde | A | Media | — |
| 17 | **Resuelto 19-11-2026.** Tests nuevos: color aleatorio, sorteo uniforme del mínimo (estadístico, con margen de 5 desviaciones), GUIA §7 y primer tablero aleatorio. Corregidos: el test de GUIA §3 "sin turnos" mueve ahora dos piezas alternadas, las estadísticas tienen aserciones, el comentario de `Ra2` nombra bien las piezas y `Map.merge` de Java sale de los tests. Antes: Tests que no comprueban lo que dicen (GUIA §3, estadísticas sin aserciones, comentario de `Ra2`) y tests que faltan (color aleatorio, sorteo uniforme, GUIA §7, primer tablero aleatorio). `Map.merge` de Java contra la regla de `core` | A, Co, D | Media | — |
| 18 | **Resuelto 19-11-2026.** Cuatro tests nuevos en `SaveFormatTest` (rangos, tiempo negativo, jugada ilegal, textos erróneos). Probado: quitar esos tres `throw` rompe 3 tests. Antes: caminos de `SaveException` sin test (rangos, tiempo negativo, jugada ilegal, textos erróneos). Borrar el `catch` de `restore` no rompe ningún test | E | Alta | — |
| 19 | **Resuelto 19-11-2026** (documento; el código sigue en el bloque 3). `GUIA.md` §8 describe ahora el guardado con versión del generador, primer Juego y Retos; commit `aab03a7`. Antes: GUIA §5, §7 y §8 no coinciden con el guardado real (no hay total ni mínimos; la semilla sola no reproduce la partida) | Co, C, E | Alta | 1 |
| 20 | **Resuelto 18-11-2026.** `AGENTS.md`: `desktopMain` pasa a `jvmMain`; `kotlinx-serialization` añadido al Stack | Co, A, Re | Alta | 1 |
| 21 | **Resuelto 19-11-2026** (bloque 1). Antes: `TECNOLOGIA.md`: SDK "pendiente", plataforma 36 (real 37), AGP sin fijar, contradicciones sobre BFS y tests Android, versiones repetidas, `legalMoves` "no copia" (sí crea un `LinkedHashSet`) | Co, Si, Re | Alta | 1 |
| 22 | **Resuelto 19-11-2026** (bloque 1). Antes: `ARQUITECTURA.md` describe la fase 4: faltan generador, notación y guardado; "0,4 s por partida" (real ~10 ms); lista de tests incompleta | Co, C, D, E, Ef, Re | Alta | 1 |
| 23 | **Resuelto 19-11-2026.** GUIA §5 describe el sorteo real: solo entran los valores con tablero libre. El código no cambia. Test estadístico del reto 1 (rango 2..3, 105 a 195 de 300 partidas). Antes: GUIA §5 "cada valor sale con la misma probabilidad": el sorteo salta niveles sin tablero libre (1,25 % de los retos) | A, E | Media | 6 |

## Gravedad baja

| # | Hallazgo | Fuentes | Conf. | Bloque |
|---|---|---|---|---|
| 24 | **Resuelto 19-11-2026.** Antes: `GameGenerator`: sorteo duplicado, `forcedPieces` solo para tests, `pieceSets()` recalculado (151 llamadas) | Si, Ef | Alta | 2 |
| 25 | **Resuelto 19-11-2026** (bloque 3). `decode` analiza el texto una vez (`decodeFromJsonElement`) y se quitó el `catch` inútil. Quedan dos `try/catch` con sentido. Antes: `SaveFormat.decode` analiza el texto dos veces; `catch (SaveException) { throw e }` inútil; tres bloques `try/catch` repetidos | Si, Ef, Re | Alta | 3 |
| 26 | `Board.hashCode()` reparte mal los cubos (5–15 % más lento el BFS, deducido) **Cerrado 19-11-2026: medido, no compensa.** Con mezcla multiplicativa el BFS no mejora más que el ruido (menos del 10 %); el código no cambia. Ver bloque 7 | Ef | Media | 7 (cerrado) |
| 27 | `Solver.levels()` y `solve()` crean un `Board` por arista; el 80–88 % se descarta. **Medido 19-11-2026:** el descarte se confirma (78–89 %), pero el ahorro máximo es ~38 % de `levels` (1–2 ms por partida). **Cerrado 19-11-2026** por decisión del autor: no compensa, sin cambios de código. Ver bloque 7 | Ef | Media | 7 (cerrado) |
| 28 | **Resuelto 19-11-2026.** La partida de `SaveFormatTest` está en el `companion` con `by lazy`: se genera una vez. Antes: `SaveFormatTest` regenera la partida en cada método (propiedad de instancia, no `by lazy`) | Ef | Alta | — |
| 29 | **Resuelto 19-11-2026** (efecto del hallazgo 4; no hizo falta cambiar de semilla). Con el descarte del caballo en `b2`, la semilla 42 es otra partida (`Q R B N N`) con 3.360 tableros alcanzables, no 210. Test nuevo en `SaveFormatTest` que exige más de 1.000, para que no vuelva a degenerar. Antes: La semilla 42 de `SaveFormatTest` es una partida degenerada (dos piezas inmóviles). Los tests de guardado no prueban una partida normal | E | Alta | — |
| 30 | **Resuelto 19-11-2026.** `restore` repite el historial con una función propia: cada jugada, también la deshecha, debe ser legal, y ninguna jugada puede hacerse con el tablero ya en el objetivo. Regla en `GUIA.md` §8. Dos tests nuevos; sin el arreglo fallan. Antes: `restore` acepta una jugada deshecha que nunca fue legal y jugadas de ida y vuelta sobrantes | E | Baja | — |
| 31 | **Resuelto 19-11-2026.** `decode` ignora un BOM UTF-8 al principio. `Board.parse` trata U+FEFF, U+200B, U+200E y U+200F como separadores. Regla en GUIA §9; dos tests nuevos (fallaban antes del arreglo). Antes: BOM UTF-8 hace fallar `decode`; `Board.parse` no trata U+FEFF, U+200B ni U+200E/F como separadores | E, D | Media | 8 (hecho) |
| 32 | **Resuelto 19-11-2026** (bloque 3). Mensaje propio para el rango vacío. Antes: `GeneratorConfig`: un rango vacío (`5..4`) da el mensaje equivocado | A | Alta | — |
| 33 | **Resuelto 19-11-2026** (bloque 5: fuera de `androidMain`; comprobado en el APK de release). Antes: `ui-tooling` en `androidMain` llega a la versión de release | A, D, Ef | Baja | 5 (parcial) |
| 34 | **Resuelto 19-11-2026** (bloque 5). Antes: restos de la plantilla en `shared`: `Greeting`, tres tests `1 + 2`, cinco alias sin uso, dependencias repetidas | Si, Co, Re | Media | 5 |
| 35 | **Resuelto 19-11-2026.** `brute_solver.py` termina con código 1 si falla una autocomprobación y no escribe resultados. Probado con una autocomprobación rota (código 1) y con el script normal (600 casos, igual que antes). Antes: `brute_solver.py` termina con código 0 aunque falle una autocomprobación | A | Media | 8 (hecho) |
| 36 | **Resuelto 19-11-2026.** `SolverTest.moves` usa `Move.parse` (rechaza `"a1-b3-c2"`) y se borra el test duplicado de la notación larga, que ya está en `NotationTest`. Antes: `SolverTest.moves` acepta `"a1-b3-c2"` sin error; test duplicado en `SolverTest.kt:98` | Re | Alta | — |
| 37 | **Resuelto 19-11-2026.** `Square.index`, `Square.at(i)`, `Square.CELLS` y `Square.indexOrNull` son la única conversión; `Board` ya no tiene `SQUARES` ni cuentas `% 3` y `/ 3`. `Square.ALL` se construye desde esa tabla. Cuatro tests nuevos en `SquareTest`; la partida de la semilla 1 y los 154 tests pasan. Antes: La conversión casilla–índice está en seis sitios; `SQUARES` depende del orden de `Square.ALL` | Re | Media | 8 (hecho) |
| 38 | **Resuelto 19-11-2026.** `ama.version` en `gradle.properties` es la única versión. `androidApp` la usa como `versionName` y calcula `versionCode` (1.0.0 da 10000). `desktopApp` la usa como `packageVersion`. Probado con aapt2 en el APK (10000 / 1.0.0 y, con `-Pama.version=1.2.3`, 10203 / 1.2.3), en el `.deb` (1.0.0 y 1.2.3) y con un valor malo (`1.2` detiene el build). El MSI no se pudo probar en Linux. Antes: La versión de la aplicación está repetida (Android y MSI) | Re | Baja | 8 (hecho) |
| 39 | **Resuelto 19-11-2026.** Tres tableros compartidos en `TestSupport.kt` (`EXAMPLE_CHALLENGE`, `TWO_ROOKS_TWO_BISHOPS`, `TWO_BISHOPS_TWO_KNIGHTS`) en lugar de 12 copias en `SolverTest`, `NotationTest` y `PerformanceTest`. Los tests que comprueban el texto del tablero (`BoardTest`) y los tableros de dos piezas (`Ta1 Rc3`) mantienen su literal, porque una constante los haría menos claros. 154 tests, 0 fallos. Antes, parcial 19-11-2026: las aserciones `"x" in e.message!!` de `BoardTest` usan `assertContains`. **Pendiente:** tableros de ejemplo repetidos entre ficheros. Antes: aserciones de mensajes con `"x" in e.message!!`; tableros de ejemplo repetidos entre ficheros | Re | Media | 6 y 8 (hecho) |
| 40 | **Resuelto 19-11-2026.** `ExhaustiveMovesTest`: 7.335 casos (5 tipos × 9 casillas × 163 patrones de bloqueo, con 4 piezas o menos) contra un oráculo con la geometría del ajedrez, sin rayos. Comprueba también que `successors()` suma los movimientos de todas las piezas. Probado: quitar un salto del caballo rompe el test. `tools/solver-check` sigue como verificación manual de las distancias del BFS; su README lo dice. Antes: `tools/solver-check`: la mitad en Kotlin es una receta manual. Sin test exhaustivo de movimientos en `./gradlew test` | Re, D | Baja | 8 (hecho) |
| 41 | `PerformanceTest` comprueba tiempos reales (150 ms y 500 ms) en la suite normal. Gradle oculta `println` **Propuesta 19-11-2026:** tiempos a `:core:performanceTest` con `@Tag`; el recuento de estados queda en `test`. | D, Ef | Media | 8 (propuesta) |
| 42 | **Resuelto 19-11-2026.** Comentario "23 s por partida" corregido; `Board.parse` sin doble negación; `attempt` sin mapa copiado a lista (mismo orden, la partida de la semilla 1 no cambia); la rama `else` de `toAlgebraic` se conserva con un comentario: es inalcanzable con 2 piezas iguales, pero un tipo con más piezas (peones) la necesita. Antes: comentarios antiguos en tests (23 s por partida); `Board.parse` con doble negación; `attempt` con mapa copiado a lista; rama `else` inalcanzable en `toAlgebraic` | Si, E | Media | — |
| 43 | **Resuelto 19-11-2026** (bloque 1). Antes: `SEGUIMIENTO.md`: fase 5b "En curso", 95 frente a 96 (real 98) tests. `PLAN.md` línea 33 contradice `SEGUIMIENTO.md` línea 189 | Co, E | Media | 1 |
| 44 | **Resuelto 19-11-2026** (bloque 1). Antes: `APRENDER_KOTLIN.md`: código del `Board` antiguo; el ejercicio 2 contradice `BoardTest.kt:138`; el ejercicio 3 ya está hecho | Co, E, Re | Alta | 1 |
| 45 | **Decidido 19-11-2026:** se mantienen las rutas de la máquina en `AGENTS.md`, `TECNOLOGIA.md` y `PLAN-PREVIA-FASE-6.md`. La regla de `AGENTS.md` sobre rutas se refiere a dónde escribe el agente, no a las rutas que aparecen en los documentos | Co, D | Media | — |
| 46 | `notas/` está en `.gitignore`, pero cuatro ficheros siguen versionados y documentos los citan. `CONSEJOS_CLAUDE.md` está desactualizado | Co, D | Media | — (no se toca) |
| 47 | `enableEdgeToEdge()` con modo oscuro del sistema: iconos claros sobre fondo claro (sin probar) | D | Baja | 8 |
| 48 | **Resuelto 19-11-2026** (documento). `TECNOLOGIA.md` explica que el MSI necesita WiX y qué hacer si falla. Sin comprobar en Windows: queda para la primera ejecución de `packageMsi` en el PC. Antes: `TECNOLOGIA.md` no menciona que el MSI exige WiX Toolset (deducido) | D | Baja | 8 (hecho) |
| 49 | **Resuelto 19-11-2026.** Sin cambio de código: `GeneratorConfig` ya rechaza rangos que empiezan por menos de 1, así que un guardado no puede contener un límite negativo. Test nuevo `GUIA 8 negative range limits never reach the text form` (el guardado y la configuración los rechazan; `-3--1`, `-3-1` y `2--1` en un fichero dan `SaveException`). Antes: `Range.toString` y vuelta falla con límites negativos (sin impacto hoy) | E | Alta | 8 (hecho) |
| 50 | **Resuelto 19-11-2026.** `ama.jvm17` pasa `-Xjdk-release=17`. Probado: `Math.clamp` (JDK 21) da `Unresolved reference`; el código actual compila en todos los módulos y los 156 tests pasan. Antes: Sin `-Xjdk-release`: una API de JDK 21 compila pero falla en Android < 15. Hoy no hay casos | C, D | Baja | 8 (hecho) |
| 51 | `gradle.properties`: sin `parallel`; montones de 3 GB cada uno (consejo) **Propuesta 19-11-2026:** solo `org.gradle.parallel=true` (gana 1–1,5 s de ~10 s); montones sin cambio. | Ef | Baja | 8 (propuesta) |

## Decisiones que dependen del autor

- Caballo en `b2` (hallazgo 4): **decidido y resuelto 19-11-2026.**
- Estructura de módulos (hallazgo 1): **no hace falta decidir.** El spike funciona (19-11-2026).
- Reglas del peón: simétrico o con dirección, color, reversibilidad, máximo, intercambiabilidad.
- La pista: ¿cuentan sus jugadas? ¿El "mínimo conseguido" cuenta los movimientos tras deshacer?
- Rangos para un número de retos distinto de 7.
- Puntuación del fin por tiempo: **decidido 19-11-2026.** El jugador pierde la partida (GUIA §10, mejora 2).
- Rutas de la máquina en documentos (hallazgo 45): **decidido 19-11-2026, se mantienen.**

## Cambios que sugiero al plan

> **19-11-2026:** los cinco cambios ya están en `PLAN-PREVIA-FASE-6.md`. El 1 (bloque 2), el 3 y el 4 (bloque 3) están hechos. El 5 está hecho en parte (tests de `SaveException`).

1. Bloque 2: no borrar `drawPieces`; extraer `drawPieces(random)` (14).
2. Antes del bloque 3: añadir `Board.move(Move)`, `Board.play` y la función de jugadas contadas (13).
3. Bloque 3: añadir límite de rangos y validación de `GeneratorConfig` (9, 10, 11, 32).
4. Bloque 3 y 4: definir la representación de partida terminada y de reto resuelto (5).
5. Bloque 6: añadir tests de reintentos, orden del rey y errores de `SaveException` (15, 16, 18).

## Qué no cubre esta lista

Áreas revisadas y limpias están en las secciones 7.3, 8.3 y 9.3 de `REVISION-PREVIA-FASE-6.md`. Las comprobaciones de ida y vuelta están en la 6.3.
