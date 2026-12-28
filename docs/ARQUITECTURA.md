# AMA — Arquitectura

Visión técnica del proyecto. Las reglas están en `GUIA.md`, las versiones en `TECNOLOGIA.md` y el plan en `PLAN.md`.
**Para las versiones 3.0 a 3.2 mandan las secciones 9b y 9c** cuando chocan con las anteriores.

Estado (26-12-2026, versión 3.5.2, la que se entregó a los padres): `core` tiene reglas, solver, generador, notación, guardado, sesiones de partida y estadísticas. `shared` tiene la interfaz Compose. `androidApp` y `desktopApp` la muestran. Las secciones 9b a 9e resumen lo que añadió cada versión a los módulos, y la sección 10 recoge las decisiones que se midieron antes de programar.

## 1. Idea general
- La lógica del juego vive en `core`. No sabe nada de pantallas ni de Android.
- La interfaz vive en `shared` (Compose). Usa `core` desde la fase 6.
- `androidApp` y `desktopApp` son solo "cáscaras": arrancan `shared` en cada plataforma.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="diagramas/img/oscuro/capas.png">
    <img src="diagramas/img/claro/capas.png" alt="Las capas de AMA: las pantallas usan el estado, el estado usa las reglas de core y las interfaces de plataforma, y cada plataforma implementa esas interfaces" width="900">
  </picture>
</p>

Las flechas indican quién usa a quién. `core` no depende de nadie. Por eso se prueba rápido y sin móvil.
`shared` depende de `core` desde `commonMain` (fase 6).

Todos los diagramas están en la [web de diagramas](https://danielfgit.github.io/ama/arquitectura/). Cada caja enlaza su fichero de código. También se generan en local, sin GitHub, con `./gradlew diagramas` (`TECNOLOGIA.md`, «Diagramas»).

## 2. Módulos
Diagramas: [módulos](https://danielfgit.github.io/ama/arquitectura/#/view/modulos/) y [componentes principales](https://danielfgit.github.io/ama/arquitectura/#/view/componentes/).

| Módulo | Tipo | Responsabilidad |
|---|---|---|
| `core` | Kotlin JVM puro | Reglas: tablero, piezas, movimientos. Solver BFS, generador, notación y guardado JSON. |
| `shared` | Kotlin Multiplatform + Compose | Pantallas, tableros dibujados, estado de la interfaz. |
| `androidApp` | Aplicación Android | `MainActivity`: abre `App()` de `shared` y cambia los iconos de las barras del sistema según el modo claro u oscuro. Genera el APK. |
| `desktopApp` | Aplicación de escritorio | `main()`: abre una ventana con `App()`. Genera el MSI. |

`build-logic/` es un build incluido con el plugin de convención `ama.jvm17`. Fija `jvmTarget` 17 en todos los módulos JVM. Cada módulo lo aplica con `id("ama.jvm17")`.

Fuera de Gradle: `tools/solver-check/` tiene scripts de Python que verifican el solver. `tools/sample-photos/` genera las fotos del contenido de ejemplo. No forman parte del juego.

### Por qué `core` es JVM puro
Android y escritorio ejecutan ambos código JVM. No hace falta Kotlin Multiplatform para `core`.
Regla del proyecto: en `core` se usa la biblioteca estándar de Kotlin, no clases `java.*`. Así se podría mover a KMP con pocos cambios.

### Por qué hay una "cáscara" por plataforma
AGP 9 no admite el plugin de Kotlin Multiplatform y el de aplicación Android en el mismo módulo. Por eso `shared` es una biblioteca y `androidApp` es la aplicación.

## 3. Paquetes
Raíz: `app.zor.ama` (`zor` hace de "compañía", `ama` es el proyecto).

| Paquete | Módulo | Contenido |
|---|---|---|
| `app.zor.ama` | `shared`, `androidApp`, `desktopApp` | Interfaz de `shared` (`App`, `BoardView`, `PieceIcons`), `MainActivity` y `main`. |
| `app.zor.ama.core` | `core` | Reglas del juego, solver, generador, notación y guardado. |

El solver, el generador, la notación y el guardado están en el mismo paquete (el módulo es pequeño).

## 4. El módulo `core`
Diagrama: [áreas de `core`](https://danielfgit.github.io/ama/arquitectura/#/view/core/), con sus clases.

### Clases

Todos los ficheros están en `core/src/main/kotlin/app/zor/ama/core/`.

| Clase o función | Fichero | Responsabilidad |
|---|---|---|
| `Square` | `Square.kt` | Una casilla, de a1 a d4. `Square.parse`, `index` (`fila * 4 + columna`) y `Square.at`. |
| `BoardShape` | `BoardShape.kt` | El tamaño del tablero (`SMALL` 3x3, `LARGE` 4x4): sus casillas, el máximo de piezas y la tabla de rayos. |
| `PieceType` | `PieceType.kt` | Tipo de pieza: letra española y máximo por partida. `fromLetter`. |
| `PieceColor` | `PieceColor.kt` | Color de las piezas: `WHITE` o `BLACK`. |
| `Board` | `Board.kt` | Posición de las piezas y movimientos legales. Ver "`Board`: el tablero". |
| `Move` | `Move.kt` | Un movimiento `from → to`. `toString()` da la notación larga `a1-c2`. `Move.parse` la lee. |
| `toAlgebraic` | `Notation.kt` | Notación algebraica para mostrar (`Dc2`). Añade el origen solo si hace falta. |
| `Solution` | `Solver.kt` | Lista de movimientos más corta. `minMoves` es su longitud. |
| `Solver` | `Solver.kt` | BFS desde un tablero hasta el reto (`solve`) y BFS completo por niveles (`levels`). |
| `SeededRandom` | `SeededRandom.kt` | Generador aleatorio SplitMix64 con semilla. Propio, para que la semilla dé siempre la misma partida. |
| `GeneratorConfig` | `GeneratorConfig.kt` | Rango de mínimo de jugadas de cada reto. `DEFAULT` es la tabla de `GUIA.md` apartado 5. Valida los rangos (ver "Configuración del generador"). `forChallenges(n)` da la configuración de una partida de 1 a 20 retos con la fórmula de `GUIA.md` §5 (con 7 es `DEFAULT`). |
| `Challenge` | `Game.kt` | Un reto: número, tablero de inicio, objetivo, rango posible y mínimo de jugadas. |
| `Game` | `Game.kt` | Una partida completa: semilla, piezas, color y los 7 retos. |
| `GameGenerator` | `GameGenerator.kt` | `generate(semilla, config)` crea una partida completa. |
| `HistoryEvent` | `SavedGame.kt` | Un evento del historial: `Play(move, hint)`, `Undo`, `Restart` (reiniciar el reto, `!`), `Redo` (rehacer la última jugada deshecha, `>`), `Look` (mirar el Reto tapado, `?`, solo en una partida a ciegas) o `SoftHint` (pista suave, `~`). `Look` suma 1 al contador y `SoftHint` 1 a las pistas; ninguno cambia el tablero ni anula un rehacer. `HistoryTracker` (interna) es el único sitio que ejecuta un historial evento a evento (jugadas aplicadas, jugadas que se pueden rehacer, contador y pistas) en tiempo lineal; `historyState()`, `moveCounter()` y el replay (`replayChallenge`) la usan, y `appliedPlays()` y `undonePlays()` salen de `historyState()`. `appliedMoves()` da las jugadas que siguen aplicadas (único sitio de esa regla), `moveCounter()` el contador de GUIA §6 y `hintCount()` las pistas. |
| `GameStatus` | `SavedGame.kt` | `PLAYING`, `CHALLENGE_SOLVED` (espera "Siguiente"), `FINISHED` o `LOST` (perdida por tiempo). Se deduce del tablero, salvo `LOST`, que sale de `SavedGame.lostByTime`. |
| `SavedGame` | `SavedGame.kt` | Progreso de una partida: versión del generador, semilla, rangos, color, primer Juego, objetivos y mínimos, reto actual, tablero, historial y tiempos. Comprueba sus reglas en `init`. `timeLimit` (el tiempo máximo de esa partida, o ninguno) y `lostByTime` son opcionales; si hay tiempo máximo, todo reto tiene un tiempo menor que su máximo, salvo el de la partida perdida, que es justo el máximo. `SavedGame.start(game, timeLimit)` crea el guardado inicial. `toGame()` reconstruye la partida. |
| `TimeLimit`, `timeLimitMillis` | `TimeLimit.kt` | Los tres niveles del tiempo máximo (`RELAXED` ×2, `NORMAL` ×1, `HARD` ×0,5) y el tiempo de un reto: 60 s + 30 s por jugada del mínimo, por el factor (`GUIA.md` §10, mejora 2). |
| `SaveFormat` | `SaveFormat.kt` | `encode` y `decode` a JSON de texto. `restore` comprueba el progreso contra los Retos guardados y devuelve la partida, sin ejecutar el generador. `VERSION` vale 1. |
| `GameSession` | `GameSession.kt` | Reglas de juego para la interfaz: `play` (devolver la pieza a mano es `undo`), `undo`, `redo`, `restart`, `hint`, `next`, `addTime` (con tiempo máximo para en el límite y pierde la partida), `remainingMillis`, `legalMoves`, `toSaved`, `look` (mirar el Reto tapado), `softHint` y `markedSquare` (la pieza que señala la pista suave). `start(game, timeLimit, player, blind)` y `resume(saved)` la crean. Su estado es un `SavedGame`, así que el guardado siempre coincide con la pantalla. No usa reloj ni hilos; ejecutan el BFS `hint`, `markedSquare` y `movesLeft` («Faltan»); `softHint` solo escribe su evento (`marking` mira el historial, sin BFS). La interfaz pide la marca y «Faltan» a `Search`, en `Dispatchers.Default` (`BackgroundSearch.kt`). |
| `SaveException` | `SaveFormat.kt` | Error de un guardado que no se puede leer o no encaja con la partida. |
| `GameSummary`, `ChallengeResult`, `stars` | `GameSummary.kt` | `GameSummary.lost` es la partida perdida por tiempo (nunca está terminada).  Estrellas de un reto (`GUIA.md` §10, mejora 14: 3 con el mínimo, 2 hasta el mínimo + 2, 1 con más; con pistas, 2 como máximo) y `totalStars`. Resumen de `GUIA.md` §7: movimientos, mínimo, pistas y tiempo de cada reto empezado, totales y retos resueltos sin pistas. `SavedGame.summary` lo calcula a partir del guardado; no se guarda. `GameSession.summary` lo expone. |
| `DayDate`, `DailyChallenge` | `DailyChallenge.kt` | Reto del día (`GUIA.md` §10, mejora 16). `DayDate` es un día del calendario (años 2000 a 2999, `toString` da `20-11-2026`). `DailyChallenge.seed` da `año × 10000 + mes × 100 + día`, `dateOf` hace el camino contrario (null si la semilla no es una fecha), `game(fecha)` genera la partida de 7 retos y `randomSeed` sortea la semilla de una partida normal sin que parezca una fecha. |
| `Medal`, `MedalGroup`, `MedalTier`, `medalsOf` | `Medals.kt` | Medallas (`GUIA.md` §10, mejora 11): 17 medallas con id estable en tres grupos (cuatro «Por partida perfecta», una por nivel). Cada una tiene su metal (`MedalTier`: bronce, plata, oro, platino, diamante) según la dificultad; «Reto del día completado» es una insignia (`MedalTier.BADGE`). Se derivan de los registros de estadísticas con `forMedals` (partidas ganadas desde la 1.6); `Statistics.medals` las da todas y `medalsEarnedBy(gameId)` las que ganó una partida. Rachas con `DayDate.epochDay`. |
| `bestChallenge`, `worstChallenge` | `Highlights.kt` | Mejor y peor reto del resumen (`GUIA.md` §7): menos y más jugadas de más, después pistas; empate al primero. |
| `StatsRecord`, `Statistics`, `StatsFormat` | `Statistics.kt` | Estadísticas (`GUIA.md` §10, mejora 21). `StatsRecord` copia el resumen de una partida terminada o perdida por tiempo (`of`, con `lost`, `dailyOnDay`: si un reto del día se terminó el día de su fecha, para las rachas, y `repeated`: una partida repetida o un desafío recibido, que no da medallas); `Statistics` suma los registros (uno por partida, `add`; las perdidas cuentan aparte en `gamesLost`), calcula las 3 mejores (menos jugadas de más, después menos pistas y la más antigua) y los totales; `StatsFormat` las guarda como JSON y nunca falla. |
| `ReplayStep`, `replaySteps`, `replayChallenge` | `Replay.kt` | Los pasos de un reto de una partida (mejora 4): el inicio y un paso por evento, con el tablero, el contador y las pistas. `replayChallenge` es el único sitio donde se repite un historial: lo usan `SaveFormat.restore` (último tablero) y el visor (todos). |
| `StuckHint` | `StuckHint.kt` | Cuándo sale el aviso «Toque una pieza para moverla» (`TEXT`, `GUIA.md` §10, mejora 8): reto 1 en juego, sin eventos, sin pieza elegida y 20 s de reloj desde que se soltó la última pieza (`releasedAtMillis`). |
| `HintButton`, `HintFrame` | `HintButton.kt` | El botón «Pista» (mejoras 8 y 31): su texto («Mover» con la pieza señalada), su marco (naranja con la marca, dorado si el jugador se atasca) y si late (atascado y con animaciones). |
| `RetoFade` | `RetoFade.kt` | El Reto de una partida a ciegas (mejora 30): la duración de la primera vista (5 s) y de «Mirar» (3 s), el orden de lectura de las piezas y la opacidad de cada una al final de la vista. `RetoBoard` (`shared`) lo dibuja con `GameState.lookElapsedMillis()`. |
| `JourneyText` | `JourneyText.kt` | Los textos del Viaje y de las opciones cerradas (mejora 32): estrellas, «Faltan N estrellas», «Bloqueado. …» para el lector de pantalla, la línea de una variante y de un tema, y «Nuevo tema» para un tema cerrado. |
| `ClockRule` | `ClockRule.kt` | Cuándo corre el reloj (`GUIA.md` §7): reto en juego, aplicación visible y sin la explicación de primeros pasos abierta. `GameScreen` no compone `ChallengeClock` mientras está abierta. |
| `Settings`, `SettingsFormat` | `Settings.kt` | `savedFor(journey)` (32): lo que se guarda, con las variantes cerradas en su valor por defecto. Opciones del jugador (`GUIA.md` §10, mejora 25): `markPlaced` (15), `showMinimum` (1), `lightMode` (13), `sound`, `animations`, `showMovesLeft`, `playerName` (17, `cleanName`: 20 caracteres como máximo), `challengeCount` (de 1 a 20) con `timeLimitOn` y `timeLimit` (2, `gameTimeLimit` es el tiempo de las partidas nuevas), `vibration` (20, activada) `highContrast` (20), `logLevel` y `logSizeKb` (registro de errores, mejora 25: `LogLevel` en `LogLevel.kt`, tamaños de `Settings.LOG_SIZES`; un tamaño que no está en la lista toma el valor por defecto) `tutorialSeen` (8, la explicación de la primera partida ya se vio) y `resetKeepingName()` (restablecer, conserva el nombre y `tutorialSeen`). Las que dan información empiezan desactivadas. JSON aparte de las partidas. `decode` nunca falla: un campo que falta toma su valor por defecto, uno desconocido se ignora, un valor que no se conoce (un nivel de tiempo nuevo) toma el valor por defecto y un fichero roto da `Settings()`. |
| `SlidingPuzzle` | `SlidingPuzzle.kt` | El puzle deslizante del Rincón secreto (`GUIA.md` §10, mejora 34): estado inmutable de 9 casillas (0 = hueco), `move`, `shuffled(seed)` con `SeededRandom` y `hint`. La distancia sale de una tabla de 362.880 bytes (rango de Lehmer), hecha con un BFS hacia atrás desde la solución, una sola vez. No usa `Solver`. |
| `SurpriseDates`, `SurpriseDate` | `SurpriseDates.kt` | Las fechas de `fechas.txt` (mejora 35): `parse` ignora las líneas mal escritas; `forDay(DayDate)` da los textos de un día. |
| `SecretLetter`, `LetterPart` | `SecretLetter.kt` | La carta (mejora 33): párrafos y fotos, con los marcadores `[foto: nombre]` o repartidas por igual. `photoList` lee `fotos.txt`. |
| `SecretTaps` | `SecretTaps.kt` | Los 7 toques seguidos que abren el Rincón secreto (mejora 33), con 2 s como mucho entre dos. Solo en memoria. `count` da la intensidad del halo del menú. |
| `HelpExample`, `HelpExamples` | `HelpExamples.kt` | Los mini tableros de la Ayuda (`GUIA.md` §10, mejora 27): un tablero, la pieza que se explica y sus casillas (`targets`, de `Board.legalMoves`). Una pieza por tipo, la torre bloqueada por un alfil y la torre y el caballo junto a un agujero en 4x4. |

### `Square`: la casilla
- `data class Square(col, row)`. Ambos van de 0 a 3. Qué casillas tiene un tablero lo dice su `BoardShape`.
- `col` 0 es la columna `a`. `row` 0 es la fila `1`. `a1` es `Square(0, 0)`, abajo a la izquierda.
- `init { require(...) }` rechaza casillas fuera del tablero. No existe un `Square` inválido.
- `toString()` devuelve `a1`, `b2`… `Square.parse("b2")` hace lo contrario.
- `BoardShape.squares` son las casillas del tablero, en orden de `index`.
- `index` (0 a 15, `fila * 4 + columna`) y `Square.at(i)` son la conversión casilla–índice.

### `PieceType`: el tipo de pieza
- `enum class` con seis valores: `KING`, `QUEEN`, `ROOK`, `BISHOP`, `KNIGHT` y `PAWN` (desde la 2.0).
- El código usa nombres ingleses. La letra española (`R D T A C P`) está en la propiedad `letter`.
- `maxPerGame` guarda el máximo por partida (1 rey, 1 dama, 2 torres, 2 alfiles, 2 caballos, 2 peones).
- `Board.of` comprueba estos máximos y el máximo de piezas del tablero (`BoardShape.maxPieces`: 6 en 3x3, 5 en 4x4). Lanza `IllegalArgumentException` si no se cumplen.

### `Board`: el tablero
- Clase inmutable, con su `BoardShape`. Guarda las casillas en un solo `Long` (ver "Codificación compacta del tablero" más abajo).
- La API sigue siendo la de un mapa de casilla a tipo de pieza (`pieceAt`, `occupied`). El `Long` es un detalle interno.
- Los movimientos salen de una tabla de rayos calculada una vez (ver sección 6).
- Constructor privado. Se crea con `Board.parse("Ta1 Ca2 Ab2 Db3 Rc1")` o con `Board.of(mapa)`.

Operaciones:

| Operación | Qué hace |
|---|---|
| `pieceAt(square)` | Tipo de pieza en la casilla, o `null` si está vacía. |
| `isEmpty(square)` | `true` si no hay pieza. |
| `occupied` | Copia del mapa de casillas ocupadas. Cambiar la copia no cambia el tablero. |
| `legalMoves(from)` | Casillas vacías a las que puede ir la pieza de `from`. Vacío si `from` está vacía. |
| `move(from, to)` | Devuelve **un tablero nuevo** con la pieza movida. Lanza `IllegalArgumentException` si el movimiento es ilegal. |
| `move(move)` | Igual que `move(from, to)` con un `Move`. |
| `play(moves)` | Aplica una lista de jugadas en orden. Lanza `IllegalArgumentException` en la primera ilegal. |
| `successors()` | Lista de todos los tableros que se alcanzan con un movimiento legal. Es lo que usa el BFS: calcula los movimientos una vez y no repite la validación. El orden depende solo del valor del tablero. |
| `successorsWithMoves()` | Igual que `successors()`, pero cada tablero va con el `Move` que lo produce. Mismo orden. Lo usa el solver para reconstruir la solución. |
| `pieceCounts()` | Número de piezas de cada tipo. |
| `placedSquares(target)` | Casillas donde este tablero y `target` tienen una pieza del mismo tipo (`GUIA.md` §10, mejora 15). Solo cuenta el tipo, así que dos piezas iguales son intercambiables. |
| `Board.of(mapa)` | Crea un tablero desde un mapa y una forma. Comprueba los máximos por partida y el de la forma. |
| `Board.parse(texto)` | Lee un tablero como `Ta1 Ca2 Ab2`. Lanza `IllegalArgumentException` si el texto no es válido. |

### Codificación compacta del tablero
Antes, `Board` guardaba un `Map<Square, PieceType>`. Desde la fase 5b guarda un solo número, llamado `code`. Los dos describen el mismo tablero. Desde la 3.0 el número es un `Long` (antes `Int`): 16 casillas de 3 bits son 48 bits.

**Índice de casilla.** Cada casilla tiene un índice de 0 a 15: `fila * 4 + columna`, en los dos tamaños. Es `Square.index`, y `Square.at` hace lo contrario. En 3x3 se usan los índices 0-2, 4-6 y 8-10; la columna d y la fila 4 no existen en esa `BoardShape`.

| | a | b | c | d |
|---|---|---|---|---|
| fila 4 | 12 | 13 | 14 | 15 |
| fila 3 | 8 | 9 | 10 | 11 |
| fila 2 | 4 | 5 | 6 | 7 |
| fila 1 | 0 | 1 | 2 | 3 |

**Valor de casilla.** Cada casilla ocupa 3 bits del `Long`. La casilla de índice `i` usa los bits `3i` a `3i+2`.

| Valor | Significado |
|---|---|
| 0 | Casilla vacía (o agujero, que no es casilla de la forma) |
| 1 | Rey (`R`) |
| 2 | Dama (`D`) |
| 3 | Torre (`T`) |
| 4 | Alfil (`A`) |
| 5 | Caballo (`C`) |
| 6 | Peón (`P`) |

El valor de una pieza es `PieceType.ordinal + 1`. El 0 queda libre para "vacía". Se usan 48 de los 64 bits.

**Equivalencia con el mapa.**

| Mapa | `Long` |
|---|---|
| casilla ausente del mapa | valor 0 en esa casilla |
| `a1 → ROOK` | `3` en los bits 0–2 |
| `b2 → KNIGHT` | `5` en los bits 15–17 (b2 tiene índice 5) |
| `{a1: ROOK, b2: KNIGHT}` (`Ta1 Cb2`) | `3 + (5 << 15) = 163843` |
| tablero vacío | `0` |

**Operaciones.**
- Leer la casilla `i`: `(code >>> 3i) & 7` (`Board.cellOf`).
- Mover de `from` a `to`: borrar los 3 bits de `from` y escribir el valor en `to`. Es `(code & ~(7 << 3·from)) | (valor << 3·to)` (`Board.movedCode`). No se copia ningún mapa.
- `occupied` recorre las casillas de la forma y construye un mapa nuevo. Es una copia.

**Un tablero, un `Long` y una forma.** Cada tablero tiene una sola codificación: las casillas vacías valen 0 y no hay orden de inserción. `equals` compara el `Long` y la `BoardShape`; `hashCode` sale del `Long`. Dos torres siguen siendo intercambiables, porque el número solo dice "hay una torre en `a1`".

**Por qué se cambió** (fase 5b, todavía con un `Int` de 9 casillas). El BFS visita hasta 7 560 tableros por llamada, y cada partida hace 7 llamadas. Con el mapa, cada tablero costaba entre 8 y 35 µs por tres motivos principales:
- Cada sucesor copiaba el `HashMap` entero.
- `hashCode` recorría las 5 entradas en cada llamada.
- `legalMoves` creaba un `Set` nuevo por pieza, y los saltos del rey y del caballo creaban además listas intermedias.

Con el número, un sucesor es una operación de bits y un objeto `Board` pequeño. Medido en el PC (JDK 25, Linux), en 3x3:

| Medida | Mapa | `Int` + rayos |
|---|---|---|
| BFS sobre los 5 tableros de `PerformanceTest` | 225–255 ms | 9–13 ms |
| Generar 5 partidas | unos 2 s | unos 52 ms |
| `./gradlew :core:test` (suma de tests) | 47 s | 1,5 s |

Los tiempos en el móvil están en la sección 10.

**Restricción.** El orden de los sucesores no puede cambiar. El BFS descubre los tableros en ese orden y el generador elige por índice. Si el orden cambia, la misma semilla da otra partida y falla el test golden de la semilla 1. `BoardTest` fija el orden con un ejemplo.

## 4b. El módulo `shared`
Diagrama: [áreas de `shared`](https://danielfgit.github.io/ama/arquitectura/#/view/shared/), con sus clases.

Ficheros en `shared/src/commonMain/kotlin/app/zor/ama/`. Tests en `shared/src/jvmTest/kotlin/app/zor/ama/`.

| Elemento | Fichero | Responsabilidad |
|---|---|---|
| `App` | `App.kt` | Dibuja y conecta: crea el `AppState` (guardado con `rememberSaveable` y `appStateSaver`), lanza sus efectos (`LaunchedEffect`) y elige la pantalla con un `when`: comparación, partida o `Screen`. Cada pantalla es un composable de `Screens.kt`. Recibe la biblioteca de partidas (`library`), la partida de la 1.3 o anterior (`legacyStore`), los ajustes, las estadísticas, los ficheros, los eventos y el sonido. No tiene lógica de guardado ni de navegación. |
| `AppState` | `AppState.kt` | Estado de la app y lo que hace con él, sin pantallas: `game`, `screen` (`Screen`), `busy`, `message`, `settings`, `stats`, y los estados de pantalla `libraryState`, `replay` y `compare`. Es estado de Compose, así que se prueba sin Compose (`AppStateTest`). `screen` solo cambia en `go`, que borra `message`: un aviso pertenece a la pantalla donde salió (todas las pantallas lo dibujan). Un fichero de la biblioteca que no se puede leer nunca cierra la app: sale «La partida guardada no se puede abrir» (GUIA.md §8). «Jugar otra vez» desde el visor se cancela si el jugador sale del visor. **Guarda la partida tras cada cambio** (`bindGame`: `GameState.onSave`, solo con eventos) y nunca pregunta al salir: Volver, Atrás y cerrar la ventana la dejan guardada (al cerrar suma el tiempo con `stopClock`). «Continuar» abre `latestUnfinished`; «Reto del día» abre la partida de hoy de la biblioteca que es propia (`findBySeed`, mismo `player`) o la crea con `DailyChallenge.game(today())`; «Nueva partida» usa `DailyChallenge.randomSeed()`. Un fichero recibido (`received`, leído en `Dispatchers.Default`) es una partida más de la biblioteca, con identificador nuevo; se guarda al llegar aunque no tenga eventos y se abre sin preguntar. `saveGame` no vuelve a escribir una partida cuyo texto es el que ya está en la biblioteca (`GameState.lastSavedText`). El texto incluye el tiempo, así que una partida sin terminar que estuvo abierta se escribe otra vez al salir (GUIA.md §8). Al terminar una partida (`GameState.onFinished`, `recordFinished`) añade su registro a las estadísticas. También tiene `startAgain` (el aviso de un fallo va a donde dice quien llama: el resumen lo dibuja), `sendChallenge`, `openSave` y `readReceived`. La partida abierta, su identificador, el resumen abierto, si su texto está en la biblioteca (una partida que no se pudo guardar se vuelve a escribir tras girar), la pantalla, la partida vista y las partidas comparadas sobreviven al giro (`appStateSaver`). Un fichero recibido cierra la comparación y el visor. **Solo corre una operación a la vez** (`launchWork`): la más nueva gana y cancela la anterior, así que un resultado tardío nunca sustituye lo que ve el jugador; `busy` se apaga en un `finally`. Salir del visor cancela solo el «Jugar otra vez» del visor, no un fichero recibido. `received` da el fichero por tratado (`onHandled`) solo al terminar, y `readReceived` convierte cualquier fallo al abrir en «Ese fichero no es una partida de AMA». |
| `LibraryState` | `LibraryState.kt` | Lo que la app sabe de la biblioteca: `version` (sube con cada guardado o borrado), `cards` (Mis partidas, null mientras se leen), `continueId` (la partida de «Continuar») y la migración de la partida de la 1.3 o anterior. Lee fuera del hilo principal. |
| `ReplayState` | `ReplayState.kt` | El visor: `id` (sobrevive al giro), `saved` y `load`, que lee la partida y la comprueba con el BFS de `restore`. Si el jugador sale mientras lee, descarta el resultado. |
| `ComparisonState` | `ComparisonState.kt` | Las dos partidas comparadas: `key` (`comparisonKey`, sobrevive al giro), `comparison`, `open`, `close` y `load`. |
| `SecretState`, `LetterState`, `PhotoState`, `VideoState` | `SecretState.kt` | El Rincón secreto (`GUIA.md` §10, mejoras 33 y 34): lee la carta, la lista de fotos y cada foto fuera del hilo principal, y guarda el puzle abierto (`photo`, `puzzle`, `moves`; sobreviven al giro). Un fallo solo deja el código `read-personal` en el registro. |
| `PersonalFiles`, `ResourcePersonalFiles` | `PersonalFiles.kt` | Lee el contenido personal desde los recursos de Compose (`files/personal/`). La tarea `preparePersonal` de `shared/build.gradle.kts` lo junta con los recursos, desde `personal/` (que Git ignora) o `personal-ejemplo/`. |
| `SecretScreen`, `LetterScreen`, `PhotoPickScreen`, `PuzzleScreen` | `SecretScreens.kt` | Las pantallas del Rincón: dos botones, la carta (lista perezosa), las miniaturas y el puzle (tablero, modelo, «Pista», «Desordenar»). |
| `HelpScreen`, `HelpText` | `HelpScreen.kt` | La Ayuda y «Acerca de» (`GUIA.md` §10, mejora 27, `Screen.HELP`): siete secciones que se desplazan, con un `BoardView` sin toques por ejemplo de `HelpExamples`. El tablero va al lado del texto si hay 480 dp de ancho y encima si no. `HelpText` tiene las frases y lo que lee el lector de pantalla de cada mini tablero (`describe`). «Ver los primeros pasos otra vez» llama a `AppState.showFirstStepsAgain`. |
| `ComparisonRoute`, `GameRoute`, `MenuRoute`, `LibraryRoute`, `ReplayRoute`, `SettingsRoute`, `StatsRoute`, `MedalsRoute` | `Screens.kt` | Un composable por pantalla. Cada uno lee de `AppState` lo que necesita y lanza sus efectos: `LibraryRoute` lee las tarjetas, `MenuRoute` la partida de «Continuar», `ReplayRoute` el visor, `ComparisonRoute` la comparación y `GameRoute` el rival del resumen. `GameRoute` pone el sonido y la vibración a la partida abierta. |
| `MenuScreen` | `MenuScreen.kt` | Menú principal (`GUIA.md` §10, mejoras 26 y 23): imagen, dedicatoria (`DEDICATION`, constante que genera la tarea `generateDedication` de `shared/build.gradle.kts` a partir de `ama.dedication` en `local.properties`; vacía, no se muestra) y los botones Continuar (si hay una partida sin terminar), Reto del día, Nueva partida, Mis partidas, Viaje, Ajustes y Ayuda. En apaisado, la imagen va a la izquierda y la columna de botones se desplaza. |
| `SettingsScreen`, `LocalSettings` | `SettingsScreen.kt` | Pantalla de ajustes (mejora 25): el título, tres pestañas, las filas de la pestaña elegida y "Volver". Cada cambio se guarda en el momento. Cada fila tiene icono, título corto y ayuda (`RowLabel`). En pantalla baja (menos de 480 dp de alto), el título y las pestañas van en una fila y se desplazan con la lista. Cada pestaña conserva su desplazamiento. `LocalSettings` lleva los ajustes a la pantalla de juego. |
| `SettingsTab`, `SettingsRow`, `settingsRows` | `SettingsTabs.kt` | Las pestañas («Partida», «Ayudas», «Aspecto») y las filas con su título y ayuda. `settingsRows` da las filas visibles de una pestaña según los ajustes y si el dispositivo vibra. La pestaña elegida vive en `AppState.settingsTab` y sobrevive al giro y a la pantalla avanzada. |
| `TutorialOverlay`, `TutorialStep`, `TutorialTargets`, `Modifier.tutorialTarget` | `Tutorial.kt` | La explicación de la primera partida (`GUIA.md` §10, mejora 8): capa oscura con un hueco sobre cada tablero del paso, globo con texto grande y un botón en el mayor espacio libre. Los tableros escriben su posición en `TutorialTargets` solo mientras está abierta. |
| `drawTabIcon`, `drawRowIcon` | `SettingsIcons.kt` | Los iconos de las pestañas y las filas de ajustes, dibujados en código con un color. El peón usa la forma de `PieceIcons.PAWN`. |
| `AppLog`, `LineAppLog`, `MemoryAppLog`, `NoAppLog`, `LogEvent`, `attempt` | `AppLog.kt` | Registro de errores para dar soporte a distancia (`GUIA.md` §10, mejora 25). `AppLog` es la interfaz: `configure(nivel, KB)`, `always` (el arranque), `debug`, `info`, `error(evento, excepción)`, `read`, `tail` y `clear`. `LineAppLog` pone el filtro de nivel y el formato: una línea por entrada, `fecha-ISO-8601 NIVEL evento dato clave=valor`, y la traza en líneas con tabulador (30 frames, 5 causas). Nunca guarda el mensaje de una excepción, solo su clase y la traza. `attempt(evento) { … }` sustituye a `runCatching { … }.getOrNull()` y registra el fallo (un trabajo cancelado no es fallo). `FileAppLog` (`androidMain` y `jvmMain`) escribe `ama.log` y `ama.1.log` en `registro/` (Android: `filesDir`; escritorio: `desktopLogDir()`), con rotación por tamaño. `installCrashLogging` (`expect`/`actual`) registra `crash` y llama al manejador anterior. `DeviceInfo` (`androidDeviceInfo`, `desktopDeviceInfo`) da versión, sistema y dispositivo para la línea `start` y para «Datos técnicos». |
| `AdvancedScreen` | `AdvancedScreen.kt` | Pantalla avanzada (mejora 25), con doble toque en el título «Ajustes» (`Screen.ADVANCED`): nivel y tamaño del registro, ver las últimas 100 líneas (`AppState.logView`), «Enviar registro», borrar el registro y restablecer los ajustes (los dos con `ChoiceDialog`) y datos técnicos. No tiene botón en el menú. |
| `TextStore`, `MemoryTextStore` | `TextStore.kt` | Un texto guardado en un sitio, con `load`, `save` y `delete`. Lo usan los ajustes (`ajustes.json`), las estadísticas (`estadisticas.json`) y la partida de la 1.3 o anterior que se migra (`partida.json`). `FileTextStore` (en `androidMain` y `jvmMain`) la escribe en un fichero: primero un temporal y después lo renombra. Android: `filesDir`. Escritorio: `%APPDATA%\AMA` en Windows, `~/Library/Application Support/AMA` en Mac y `$XDG_DATA_HOME/ama` (o `~/.local/share/ama/`) en Linux (`desktopDataDir`). |
| `GameLibrary`, `MemoryGameLibrary`, `FileGameLibrary`, `newGameId` | `GameLibrary.kt`, `FileGameLibrary.kt` | Las partidas guardadas (`GUIA.md` §8, Mis partidas). Un texto por partida con su identificador (`p-<milisegundos>-<4 cifras>`). `FileGameLibrary` (en `androidMain` y `jvmMain`) guarda un `<id>.json` por partida en `partidas/`, con la escritura atómica de `FileTextStore`, y nunca deja que un identificador no válido (`isValidGameId`) llegue al sistema de ficheros. `list()` da la partida guardada última primero. |
| `libraryRows`, `latestUnfinished`, `findBySeed`, `migrateLegacy`, `playAgain` | `LibraryIndex.kt` | Funciones de la biblioteca que no necesitan pantalla: leer todas las partidas sin BFS (una que no se lee, por texto roto o por error de lectura, es una «partida dañada» y no rompe el resto de la lista), la última sin terminar, la última con una semilla, mover `partida.json` a la biblioteca (solo si abre) y crear una partida nueva con los Retos de otra (`playAgain`, conserva la semilla y la versión del generador). |
| `LibraryCard`, `libraryCard`, `libraryActions` | `LibraryCard.kt` | El texto de la tarjeta de cada partida (título, fecha y estado) y los botones de su diálogo, en funciones puras con tests. |
| `LibraryScreen` | `LibraryScreen.kt` | «Mis partidas» (mejora 3): una tarjeta grande por partida, un diálogo de botones (Continuar o Abrir, Ver jugadas, Jugar otra vez, Enviar, Borrar, Cancelar) y la confirmación de borrar. Arriba, Estadísticas y «Abrir un fichero». En apaisado, los botones van a la izquierda y la lista a la derecha. |
| `StatsScreen` | `StatsScreen.kt` | Estadísticas (mejora 21): partidas terminadas, retos en el mínimo, estrellas y las 3 mejores partidas (menos jugadas de más). |
| `ReplayScreen` | `ReplayScreen.kt` | Visor jugada a jugada (mejora 4): Reto y Juego de un reto de una partida guardada, con Anterior, Siguiente, Reproducir (un paso por segundo), Reto anterior, Reto siguiente, Jugar otra vez y Volver. Las piezas se deslizan con `BoardView`. No cambia la partida. |
| `Sound`, `SoundBank`, `Pcm` | `SoundBank.kt` | Los siete sonidos (jugada, casilla ilegal, reto resuelto, reto con 3 estrellas, partida terminada, `TICK` del tiempo y `TIME_UP` al perder), generados en código con tonos sinusoidales: PCM de 16 bits, mono, 22.050 Hz. Siempre iguales. |
| `SoundPlayer`, `SilentSoundPlayer` | `SoundPlayer.kt` | Interfaz que reproduce los sonidos y la canción. `DesktopSoundPlayer` (`javax.sound.sampled`) y `AndroidSoundPlayer` (`AudioTrack` y `MediaPlayer`) nunca lanzan error: sin dispositivo de audio callan. `App` la recibe como `sounds`. |
| `MenuMusic` | `MenuMusic.kt` | La canción `files/presentacion.wav` mientras no hay partida abierta, con Sonido activado y la aplicación visible. Con `ama.dedication` suena una vez por arranque (`songStarts`; girar el móvil no la repite); sin él, en bucle. |
| `PERSONAL_BUILD`, `isPersonalBuild` | `PersonalBuild.kt` | La versión personal: solo la decide `ama.dedication` (`DEDICATION` no vacía). La usan el menú, la canción y los textos y botones del Rincón. |
| `Slide`, `singleMove`, `appear`, `pop` | `Animations.kt` | Las animaciones de la mejora 9. Todas reciben `enabled` (la opción Animaciones). |
| `GameFiles` | `GameFiles.kt` | Enviar y abrir una partida como fichero (`ama-partida.ama`, contenido JSON, tipo `GAME_MIME`). `AndroidGameFiles` (`androidMain`): menú Compartir con `GameFileProvider` (un `FileProvider` que da `GAME_MIME` a los `.ama`) y selector de ficheros. `DesktopGameFiles` (`jvmMain`): diálogos de guardar y abrir. `sendLog(texto)` envía el registro como fichero `ama.log` (Android: el mismo `shareFile` que la partida, con `text/plain`; escritorio: diálogo de guardar; sin permisos ni filtros nuevos). `shareText(texto)` comparte el resultado (menú Compartir en Android, portapapeles en escritorio). `open()` no devuelve el texto: deja el fichero en `AppEvents.received`, y así los ficheros de "Abrir partida", "Abrir con" y Compartir siguen el mismo camino. `IncomingFile.kt` (`commonMain`): `checkFile` (tamaño máximo 1 MB y extensión, GUIA §8) y `readBounded` (lectura con límite) e `isReadableSource` (solo `content://` de otra app, hallazgo S1). En Android la actividad es `singleTask` y `onNewIntent` entrega el fichero a la aplicación ya abierta. El fichero sigue en `AppEvents.received` hasta que `App` lo da por tratado; `AndroidGameFiles.pending` guarda su `Uri` y `MainActivity` lo conserva en el `Bundle`, así que girar el móvil mientras se lee no lo pierde. |
| `windowTitle`, `TITLE_NAMES` | `WindowTitle.kt`, generado | El título de la ventana de escritorio (mejora 39). `TITLE_NAMES` sale de `ama.title.names` en `local.properties`, como `DEDICATION`. |
| `BackStack`, `DesktopBack` | `DesktopBack.kt` (`jvmMain`) | La pila de manejadores de Atrás en escritorio. `PlatformBackHandler` registra el suyo; la tecla Esc de la ventana llama al último. `ChoiceDialog` también registra el suyo, porque la ventana recibe Esc antes que un diálogo. |
| `WindowKeys`, `DesktopKeyboard`, `FocusHolder` | `DesktopKeyboard.kt` (`jvmMain`) | El teclado de escritorio: las teclas que la ventana recibe primero, las flechas que mueven el foco y el contenedor que guarda el foco cuando ningún botón lo tiene. |
| `LocalFocusRing`, `FocusRingIndication`, `amaFocusRing` | `FocusRing.kt` | El anillo de foco. Solo la ventana de escritorio da un valor a `LocalFocusRing`; en Android es nulo. `AmaTheme` lo aplica dentro de `MaterialTheme`, que si no lo sustituye. |
| `amaVerticalScroll`, `amaLazyScroll` | `ScrollSupport.kt`, `Scroll.jvm.kt`, `Scroll.android.kt` | `expect`: el desplazamiento de todas las pantallas. En escritorio añade la barra y las teclas; en Android es el normal. |
| `PlatformBackHandler`, `today` | `Platform.kt` | `expect`: el botón Atrás de Android (`BackHandler` de `activity-compose`; en escritorio, la tecla Esc, con `BackStack`) y la fecha de hoy del dispositivo para el reto del día (`java.time.LocalDate`). |
| `Haptics`, `NoHaptics`, `AndroidHaptics` | `Haptics.kt`, `AndroidHaptics.kt` | La vibración (mejora 20): una interfaz en `commonMain` con una implementación por plataforma, pasada a `App`. `AndroidHaptics` da 30 ms con `VibrationEffect.createOneShot` y usa el permiso `VIBRATE`; `available` es falso si el móvil no vibra, y entonces la fila de Ajustes no sale. Escritorio usa `NoHaptics`. |
| `ChoiceDialog`, `RestartDialog`, `AgainDialog` | `Dialogs.kt` | Pregunta con botones grandes, uno por línea. La usan «¿Reiniciar el reto?» (mejora 18: reiniciar no se puede deshacer, así que siempre pregunta), «¿Empezar esta partida otra vez?» y los diálogos de Mis partidas (los botones de una partida y la confirmación de borrar). |
| `resultText`, `shareMessage` | `ShareText.kt` | El resultado de una partida terminada como texto para WhatsApp o el correo (mejora 17): título (reto del día con fecha, o «Partida de N retos»), nombre del jugador, jugadas, pistas y estrellas. `GameFiles.shareText` lo envía: menú Compartir en Android, portapapeles en escritorio. |
| `SummaryContent` | `SummaryScreen.kt` | Resumen final (`GUIA.md` §7): tabla con movimientos, mínimo, pistas y tiempo de cada reto, fila de totales y "N retos de 7 sin pistas". Se abre pulsando el aviso de partida terminada o perdida. Lleva la fecha si es un reto del día y el botón "Compartir resultado". Dibuja el aviso (`notice`) de «Desafiar» y «Jugar otra vez», porque el aviso de debajo de los tableros no se ve con el resumen abierto. |
| `GameScreen` | `GameScreen.kt` | Pantalla de juego (`GameContent`): el resumen final, los diálogos de reiniciar y de «otra vez» (cada uno pertenece a una partida) y el aviso que se borra solo. Dibuja la disposición con `Portrait` o `Landscape`. |
| `Portrait`, `Landscape`, `TopRow`, `StatCards`, `Controls`, `MessageArea` | `GameLayout.kt` | La disposición de la pantalla de juego: tablero Reto (fijo y apagado), tablero Juego (se toca), tarjetas de reto, movimientos y pistas, y botones "Deshacer" y "Rehacer" (iconos), "Pista" o "Siguiente" (texto, con el reto resuelto), y "Volver", "Reiniciar" y "Enviar". En apaisado los tableros van lado a lado con un panel a la derecha; en vertical, el Reto pequeño arriba con las tarjetas al lado y el Juego grande debajo. Una zona de altura fija muestra "¡Reto completado!" o el aviso de casilla ilegal. |
| `rememberMovesLeft`, `rememberMarkedSquare`, `rememberReplayMark` | `BackgroundSearch.kt` | El BFS de «Faltan», de la marca de la pista suave y del visor, en `Dispatchers.Default` y nunca en la composición: en 4x4 puede tardar 66 ms en el móvil de prueba (revisión 3.0, punto 3). «Faltan» nunca enseña el valor del reto anterior; mientras busca por primera vez, la línea dice «Faltan: …». |
| `findOpponent`, `libraryCards`, `comparisonKey`, `winnerText` | `ComparePick.kt` | Comparar dos partidas (mejora 5): la partida con la que se compara una terminada, las tarjetas con ese dato, la clave que sobrevive al giro y «Gana …» o «Empate». |
| `ComparisonScreen` | `ComparisonScreen.kt` | La tabla de la comparación: un reto por fila, movimientos, estrellas, pistas y tiempo de cada jugador; el mejor resultado en dorado. |
| `boardLabel`, `difficultyName`, `difficultyDescription`, `levelLine` | `DifficultyText.kt` | Los textos de los niveles (mejora 28) y del tablero 4x4 (mejora 29). |
| `HourglassCard` | `Hourglass.kt` | El reloj de arena del menú mientras se crea una partida lenta (mejora 29). |
| `MedalsScreen`, `MedalCard`, `NewMedals`, `NewMarks` | `MedalsScreen.kt` | Las medallas (mejora 11): la pantalla, la tarjeta de cada medalla y los avisos de medallas y distintivos nuevos del resumen. |
| `ChallengeClock`, `GameTicker` | `GameClockEffects.kt` | Conectan el reloj al ciclo de vida de la aplicación (ver «Cómo corre el reloj») y lo hacen latir cada 200 ms con tiempo máximo. |
| `GameClock` | `GameClock.kt` | El reloj del reto: la marca de tiempo, `flush` (suma el tiempo a `GameSession.addTime`) y el tic-tac (`ticDue`). También `formatRemaining`, `tickIntervalMillis` e `isUrgent`. No tiene sonidos ni pantalla. |
| `Theme.kt` | `Theme.kt` | `AmaPalette`: `Noche` (oscura, por defecto), `Dia` (clara, mejora 13) y `AltoContraste` (negra con amarillo, mejora 20, 7:1 o más); `AmaPalettes.of(lightMode, highContrast)` elige según los ajustes y el alto contraste manda sobre el modo claro. `danger` es el rojo de «Borrar» y del tiempo que se acaba. `AgainButton` es la flecha circular de «Jugar otra vez». Un botón con el color de tarjeta lleva borde dorado. `StarRow` (estrellas dibujadas con un `Path`), `InfoCard` (con una línea opcional, por ejemplo «Mínimo: N»), `ProgressCard`, `AmaButton` (botón grande; `frame` le pone un marco de color, por ejemplo el naranja de «Mover» con la pista suave) y `AmaIconButton` (el mismo botón con un dibujo en vez de texto y una descripción para el lector de pantalla). Diseño pulido (`docs/DISENO.md`, paso 4): `AmaPalette.polished` (falso solo en alto contraste), `amaBackground`, `amaCard`, `goldBorderBrush`, `cardTop` y `bannerTop`; los botones tienen relieve y se hunden al pulsar. |
| `DesignTokens.kt` | `DesignTokens.kt` | `AmaTokens`: colores (oro, azul, marfil, granate), radios y grosores del diseño «Azul y oro pulido» (`docs/DISENO.md` §3 y §5). `goldBrush` da el degradado de oro pulido. `BoardColors` y `PieceIcons.Outline` toman sus colores de aquí. `PieceShading` (en `PieceIcons.kt`) da la luz, la sombra y el contorno de las piezas con volumen; `BoardColors.shadingOf` la elige por color. |
| `Celebrations.kt` | `Celebrations.kt` | Luz de las celebraciones (`docs/DISENO.md`, paso 5): `drawSparkles` (destellos de oro al resolver un reto) y `drawConfetti` (confeti al terminar la partida). `BoardView` las dibuja sobre el tablero de Juego, solo con Animaciones. |
| `Typography.kt` | `Typography.kt` | `AmaFonts` (Nunito para textos y números, Playfair Display para títulos; ficheros en `composeResources/font`, licencias OFL en `docs/licencias`), `amaTypography()` y `AmaTheme`, el tema de Material que usan `App` y `DesignShots`. |
| `drawUndoIcon`, `drawRedoIcon`, `drawLevelIcon` | `ButtonIcons.kt` | Los iconos de los botones, dibujados en código con un color (como las estrellas, un carácter puede salir como emoji en Android). `drawLevelIcon` dibuja de 1 a 4 barras para el nivel de dificultad. |
| `MedalIcon`, `drawMedal`, `MedalEmblem` | `MedalIcons.kt` | El dibujo de cada medalla, en código: la forma del grupo (medalla con cinta, escudo, sol) o una escarapela para la insignia, un emblema por serie y los colores de su metal. Platino y diamante llevan destellos. Una medalla sin ganar sale en gris. |
| `GameState` | `GameState.kt` | Hace observable un `GameSession` y guarda la pieza seleccionada, sus destinos y el aviso breve de una casilla ilegal. `onTap` atiende los toques; `onDragStart` y `onDrop`, el arrastre. Las dos vías llaman a `GameSession.play`, así que devolver la pieza a mano es deshacer también al arrastrar. No tiene reglas de juego: legalidad, contadores, deshacer, pista, "Siguiente" y "resuelto" salen de `GameSession`. También lleva su identificador de la biblioteca (`id`), el reloj del reto (`startClock`, `stopClock`, con un `GameClock`), `hasEvents` (una partida sin eventos no se guarda) `tick` (cada 200 ms con tiempo máximo: suma el tiempo, mueve el tiempo que queda, hace el tic-tac de los últimos 15 s y anuncia la partida perdida), `remainingMillis`, `lost`, `locked` y cuatro avisos: `onSave` (tras cada cambio y al parar el reloj), `onHaptic` (con cada cambio del tablero), `onFinished` (una jugada termina la partida, o se pierde por tiempo: las estadísticas la cuentan una vez). Una partida perdida bloquea el tablero (`locked`) pero no está «resuelta» (`solved`). Partida a ciegas (3.1): `retoHidden` (el Reto está tapado), `look`, `hideReto` y `lookMillis` (5 s gratis al empezar un reto sin eventos, 3 s tras «Mirar»). `untouched` dice que en el reto no se ha movido ninguna pieza (el brillo de la primera jugada). `movesLeft` y `markedSquare` guardan su BFS hasta el siguiente cambio. |
| `tap`, `TapResult` | `MoveInput.kt` | Función pura: qué hace un toque en una casilla (seleccionar, quitar la selección, mover o ignorar). |
| `BoardView` | `BoardView.kt` | Dibuja un tablero de `core` (3x3 o 4x4, con sus agujeros): casillas, marco y piezas. `highlighted` marca el tablero donde juega el jugador con un marco que brilla despacio. `dimmed` pone un velo azul marino (el Reto). `selected` y `targets` resaltan la pieza y sus destinos; `onSquareTap` hace tocable el tablero. Con `onDragStart` y `onDrop` las piezas se arrastran: la pieza sigue al dedo, un poco más grande (`DRAG_SCALE`), y su casilla se ve vacía. `squareAtPosition` da la casilla bajo el dedo. Soltar en la misma casilla deja la pieza seleccionada, como un toque. |
| `squareAt`, `isDarkSquare` | `BoardView.kt` | Funciones puras: la casilla que se ve en una fila de pantalla y el color de una casilla. |
| `BoardColors` | `BoardView.kt` | Colores del tablero, del marco (activo y apagado) y de las piezas blancas y negras. |
| `PieceIcons` | `PieceIcons.kt` | Dibujo vectorial de cada tipo de pieza. |

### Cómo corre el reloj (`GUIA.md` §7)
- `GameState` guarda una marca de tiempo (`TimeSource.Monotonic`). Antes de cada cambio del tablero, de "Siguiente", de guardar y de leer los tiempos, suma a `GameSession.addTime` el tiempo desde la marca. Así un reto recibe su tiempo hasta la jugada que lo resuelve.
- `GameSession.addTime` ignora el tiempo con el reto resuelto o la partida terminada, así que la espera hasta "Siguiente" no cuenta.
- `ChallengeClock` (en `GameClockEffects.kt`) observa el ciclo de vida: `ON_START` arranca el reloj y `ON_STOP` lo para. En Android, `ON_STOP` llega con la app en segundo plano o la pantalla apagada. En escritorio, con la ventana minimizada. Salir de la pantalla de juego también lo para. Mientras se ve la explicación de primeros pasos, `GameScreen` no compone `ChallengeClock` (`ClockRule.runs`), así que el reloj está parado; al cerrarla, `ON_START` lo arranca.
- Solo el tiempo no cuenta como cambio sin guardar: salir sin jugar no pregunta, y ese tiempo se pierde si no se guarda.

### Cómo se dibuja el tablero
- Con Compose, sin imágenes: una cuadrícula de `Box` cuadrados. Escala a cualquier pantalla y cada casilla es una zona táctil exacta.
- La pantalla cuenta las filas de arriba abajo y `Square.row` cuenta de abajo arriba. `squareAt(filaDePantalla, col)` hace la conversión en un solo sitio, para que `a1` quede abajo a la izquierda (`GUIA.md` §1).
- Una casilla es oscura cuando `col + row` es par, así que `a1` es oscura, como en un tablero real.
- El tamaño de la pieza dentro de la casilla es `PIECE_SIZE_FRACTION` (0,95).

### Cómo se dibujan las piezas
- Cada pieza es un `ImageVector` en una cuadrícula de 45 x 45, escrito como trazados SVG en el código. No hay ficheros de imagen.
- Una pieza tiene partes con relleno (el color de la partida, `PieceColor`) y contorno azul marino (crema en las piezas oscuras, que son granate, `BoardColors.outlineOf`), y detalles que se pintan solo con el color del contorno (la ranura del alfil, el ojo del caballo).
- Todas las piezas comparten la misma base y la misma banda (`FOOT`), así que quedan alineadas en la casilla.
- `PieceIcons.piece(tipo, relleno)` devuelve el dibujo, o `null` si esa pieza aún no está dibujada. Están dibujadas todas, incluido el peón (mejora 7).
- Por qué vectores y no Unicode: los símbolos Unicode cambian de aspecto en Android, Windows y Linux, y en Android pueden salir como emoji. Un vector se ve igual en los tres y admite el color de la partida.

### Tests de `shared`
- `BoardViewTest`: orientación de las filas, color de las casillas y colores de las piezas.
- `MoveInputTest`: qué hace un toque en una casilla (seleccionar, quitar la selección, mover o ignorar).
- `GameStateTest`: tocar y tocar, arrastrar, devolver la pieza a mano, contador, deshacer, pista, contador de pistas, "Siguiente", fin de partida y aviso de casilla ilegal.
- `SummaryTest`: el resumen final, el detalle del reto resuelto y el formato del tiempo.
- `ClockTest`: el reloj corre solo con el reto en juego y la app visible, y sigue desde el tiempo guardado. Usa `TestTimeSource`.
- `SaveTest`: una partida sin eventos no se guarda, guardar y abrir dan la misma partida, fichero roto y `FileTextStore` (escribe en `build/test-files/`, nunca en la carpeta temporal del sistema).
- `GameLibraryTest`, `LibraryIndexTest`, `MigrationTest`: la biblioteca de partidas (memoria y ficheros, identificadores seguros), leerla sin BFS, «Continuar», el reto del día de hoy y la migración de `partida.json`.
- `LibraryCardTest`, `StatsTextTest`, `ReplayTextTest`, `ShareTextTest`, `PlayAgainTest`: los textos de las tarjetas, las estadísticas, el visor y el resultado compartido, y «Jugar otra vez».
- `DesignShots` (en `desktopApp/src/test`, no en `shared`): no es un test del juego. Dibuja la pantalla a PNG en `tmp/` si existe la variable `AMA_SHOTS`. Así `shared` no depende de Skia nativo.
- `PieceIconsTest`: cada tipo de `PieceType` tiene dibujo, con la cuadrícula de 45 y el número de trazados esperado.
- Lo que se ve en pantalla se comprueba a mano, en el emulador y en el móvil.

## 5. Cómo se identifican las piezas
**Las piezas no tienen identidad.** No existe un objeto "la torre 1". El tablero solo sabe "en `a1` hay una torre".

Consecuencias:
- Dos torres son intercambiables sin hacer nada. Los tableros `Ta1 Tc3` y `Tc3 Ta1` son iguales.
- Comparar el tablero de Juego con el de Reto es una comparación de mapas (`==`). Es lo que pide `GUIA.md` apartado 4.
- El BFS (`Solver`) no necesita normalizar posiciones. Cada tablero distinto es un estado distinto.
- `equals` y `hashCode` de `Board` usan el `Long` compacto. El `hashCode` es el mismo en cada ejecución de la JVM (usa el orden del enum, no su hash de identidad). Sirve como clave en un `Set` o `Map` (BFS).

Coste: no se puede decir "esta torre se movió". Si la interfaz necesita animar una pieza concreta, usará el par `from → to` del movimiento, no una identidad.

## 6. Cómo se calculan los movimientos
Diagrama: [mover una pieza](https://danielfgit.github.io/ama/arquitectura/#/view/jugada/), del toque al fichero guardado.

Dos familias, en `Board.legalMoves`:

- **Saltos** (rey y caballo): se suman unos desplazamientos fijos `(dc, dr)` a la casilla de origen. Se descartan las casillas fuera del tablero y las ocupadas.
  - Rey: 8 desplazamientos de una casilla.
  - Caballo: 8 desplazamientos en L. No le afectan las piezas intermedias.
- **Deslizamientos** (torre, alfil, dama): por cada dirección se avanza casilla a casilla. Se para al salir del tablero o al llegar a una casilla ocupada. **La ocupada no se incluye**, porque no hay capturas.
  - Torre: 4 direcciones ortogonales.
  - Alfil: 4 diagonales.
  - Dama: las 8.

No existen jaque, turnos ni "rey en peligro" (`GUIA.md` apartado 3). Por eso el rey puede ir a cualquier casilla vacía vecina.

### Tabla de rayos
Las dos familias comparten una estructura: el **rayo**.

- Un **rayo** es la lista ordenada de casillas que se alcanzan desde un origen en una dirección. Va de la casilla más cercana a la más lejana.
- `BoardShape.hasFrozenGroup(piezas)` dice si alguna pieza, o un grupo de piezas, no podría moverse en toda la partida. El generador lo usa para descartar el primer Juego (`GUIA.md` §4).
- La **tabla de rayos** es `BoardShape.rays[tipo de pieza][casilla de origen]`. Da la lista de rayos de esa pieza en esa casilla, en un orden fijo de direcciones.
- Cada `BoardShape` calcula la suya una sola vez: 6 tipos por 16 índices. Solo contiene casillas de esa forma (sin agujeros ni casillas fuera del 3x3). Un rayo vacío se descarta.

Ejemplos en 3x3 (índices de casilla, `fila * 4 + columna`):

| Pieza y origen | Rayos | Explicación |
|---|---|---|
| Torre en `a1` (0) | `[1, 2]`, `[4, 8]` | Este: `b1`, `c1`. Norte: `a2`, `a3`. Oeste y sur quedan fuera y se descartan. |
| Caballo en `b3` (9) | `[2]`, `[0]` | Dos saltos válidos: `c1` y `a1`. Cada salto es un rayo de una casilla. |

**Uso.** Para generar los movimientos de la pieza en `from`, se recorre cada rayo de la casilla más cercana a la más lejana:
- Si la casilla está vacía, es un movimiento legal.
- Si está ocupada, el recorrido de ese rayo se detiene. La casilla ocupada no se incluye (no hay capturas) ni las que quedan detrás.
- Los saltos del rey y del caballo son rayos de longitud 1. Por eso una pieza intermedia no les afecta.

**Orden.** El orden de los rayos es el de las listas de direcciones del código: ortogonales (este, oeste, norte, sur), diagonales `(1,1)`, `(1,-1)`, `(-1,1)`, `(-1,-1)`, y los 8 saltos del caballo. Los sucesores salen por casilla de origen, en orden de índice (de `a1` a `c3` en 3x3, a `d4` en 4x4).

**Por qué.** Antes, cada llamada calculaba las coordenadas de cada casilla, comprobaba si estaba dentro del tablero y creaba un `Set`. Ahora las casillas válidas se calculan una vez y el recorrido solo mira el `Int`.

### Configuración del generador
`GeneratorConfig` valida sus rangos en el constructor:
- Debe haber al menos un rango.
- Cada rango empieza en 1 o más y no está vacío.
- El máximo de cada rango no baja respecto al anterior.

- Un rango vacío (`5..4`) tiene su propio mensaje.
- Ningún rango empieza por encima de `MAX_LEVEL` (15, el nivel más profundo). Un rango que termina por encima es válido: el generador lo recorta a 15, así que `2..Int.MAX_VALUE` no recorre dos mil millones de enteros.
- Como máximo `MAX_RANGES` (20) rangos.

### Desafío (versión 2.1, `GUIA.md` §8 y mejora 5)
- `SavedGame.player` y `SavedGame.challengeFrom` son campos opcionales del guardado (`SaveFormat`: `player`, `challengeFrom`).
- `SavedGame.restarted()` es la partida desde el reto 1 con los mismos Retos (lo usa «Jugar otra vez»). `SavedGame.asChallenge(from)` la envía como desafío.
- `compare(a, b)` (`Comparison.kt`) da la tabla reto a reto y el ganador, o null si las partidas no se pueden comparar.

### Dificultad (versión 2.0, `GUIA.md` §5 y mejora 28)
- `Difficulty` (`EASY`, `NORMAL`, `HARD`, `EXPERT`) tiene el nivel *k*, los retos y el tiempo del paquete y el tope de retos de Personalizado.
- `GeneratorConfig.forLevel(level, count, pieceTypes)` da los rangos. `forChallenges(count)` es `forLevel(EASY, count)` y `DEFAULT` no cambia, así que las semillas de Fácil dan la misma partida.
- `GeneratorConfig` tiene un campo para excluir conjuntos de piezas (vacío por defecto). Difícil y Experto excluyen QRRBB y KRRBB.
- `Difficulty.of(ranges)` deduce el nivel de una partida guardada: el formato de guardado no lleva el nivel.
- `Settings.difficulty`, `Settings.custom` y `Settings.pawns` dan la configuración de una partida nueva (`newGameConfig()` y `newGameTimeLimit()`). El reto del día no los usa.
- `PieceType.PAWN` va al final del enum. La versión del generador no cambia: sin peones, la semilla da la misma partida.

### Color
El color de las piezas solo es estético (`GUIA.md` §2). El generador lo sigue sorteando en el mismo punto, justo después de elegir las piezas, para que la partida de cada semilla no cambie. Cuando el color sea configurable por jugador, la interfaz sustituirá el valor del generador. El color se guarda con la partida (campo `color`), así que un guardado no depende del generador.

### Formato de guardado
`SaveFormat.encode` escribe JSON. Campos de la versión 1:

| Campo | Contenido |
|---|---|
| `formatVersion` | `1`. |
| `generatorVersion` | `GameGenerator.VERSION` con que se creó la partida. |
| `seed` | Semilla de la partida. |
| `ranges` | Rangos de cada reto, como `"2-3"`. Su número es el número de retos. |
| `color` | `WHITE` o `BLACK`. |
| `firstBoard` | Primer Juego, en texto. |
| `targets`, `minMoves` | Objetivo y mínimo de cada reto. El inicio de cada reto es el objetivo del anterior. |
| `currentChallenge` | Reto actual, de 1 al número de retos. |
| `board` | Tablero del Juego actual, en texto (`Ta1 Ca2`). |
| `moves` | Una lista de eventos por reto: `a1-c2` jugada, `a1-c2*` jugada de pista, `<` deshacer, `!` reiniciar, `>` rehacer, `?` mirar (3.1) y `~` pista suave (3.1). |
| `timesMillis` | Tiempo de cada reto, en milisegundos. |
| `timeLimit` | Opcional (1.5): `RELAXED`, `NORMAL` o `HARD`. Sin él, la partida no tiene tiempo máximo. Un valor que no se conoce se ignora. |
| `player`, `challengeFrom` | Opcionales (2.1): nombre del jugador y de quien envió la partida como desafío, de 1 a 20 caracteres. |
| `blind` | Opcional (3.1): `true` en una partida a ciegas. Solo una partida con él puede tener eventos `?`. |
| `custom` | Opcional (3.2.6): `true` en una partida creada con «Personalizado». No cuenta para las medallas (`StatsRecord.levelPack`). |
| `outcome` | Opcional (1.5): `"lost-by-time"` en una partida perdida. Exige `timeLimit`, el tiempo del reto actual igual a su máximo y el tablero fuera del objetivo. Un valor que no se conoce se ignora. |

**Lectura (`decode`).** Primero se lee `formatVersion`. Si existe y no vale 1, se lanza `SaveException`. Si falta, se acepta. Cualquier otro error de formato también se convierte en `SaveException`.

**Formato del historial (`moves`).** Cada reto es una lista de textos, en orden. `a1-c2` es una jugada del jugador, `a1-c2*` una jugada de pista, `<` deshace la última jugada aplicada y `!` reinicia el reto (quita todas las jugadas aplicadas; sin jugadas aplicadas no vale) y `>` rehace la última jugada deshecha (solo justo después de deshacer: una jugada, una pista o un reinicio la anulan). `?` es una mirada al Reto tapado (suma 1 al contador) y `~` una pista suave (suma 1 a las pistas); no cambian el tablero, no anulan un rehacer y no puede haber ninguno con el tablero ya en el objetivo. Devolver a mano la pieza de la última jugada aplicada a su origen también se guarda como `<` (`GUIA.md` §6): `GameSession.play` lo convierte en deshacer y `isHandReturn` es el único sitio de esa regla. Ejemplo de un reto: `["a1-c2", "c2-b3", "<", "c2-a3*"]`. El contador de ese reto vale 3 (jugada, jugada, pista; el deshacer de una jugada del jugador resta 1). Lo calculan `appliedMoves()`, `moveCounter()` y `hintCount()` de `SavedGame.kt`; el texto lo escribe y lee `SaveFormat`.

**El lector ignora los campos que no conoce** (`ignoreUnknownKeys`). `decode` analiza el texto una sola vez. El campo `outcome` está reservado para la partida perdida por tiempo (GUIA §10).

**Reglas de versiones del formato:**
- `formatVersion` sube solo si un cambio impide leer los guardados antiguos. Añadir un campo opcional no la sube: el lector acepta los campos que no conoce y el guardado antiguo sigue cargando.
- `generatorVersion` es otro número. Sube cada vez que un cambio en `GameGenerator` altera la partida de alguna semilla.
- El guardado lleva el primer Juego y los Retos como texto (`GUIA.md` §8). `restore` usa esos Retos y no los regenera, así que una partida guardada sigue cargando aunque el generador cambie. La semilla y `generatorVersion` sirven para reproducir una partida desde cero.
- Los tipos de pieza van como texto (`Ta1`), no como números. Un tipo nuevo, como el peón, no cambia el significado de los guardados antiguos.

**Comprobaciones de `SavedGame`.** Al construirse (también desde `decode`) comprueba: rangos válidos (`GeneratorConfig`), `currentChallenge` entre 1 y el número de retos, eventos y tiempos con `currentChallenge` elementos, tiempos sin negativos, mismas piezas en todos los tableros, cada mínimo dentro de su rango ningún deshacer ni reinicio sin jugada y ninguna jugada del jugador que devuelve a mano la última jugada aplicada (`GUIA.md` §6 y §8; esa jugada se guarda como `<`). Una pista que hace ese mismo camino sí es una jugada: no es a mano. Un `SavedGame` que rompe una regla lanza `IllegalArgumentException`; `decode` lo convierte en `SaveException`.

**Estados.** `status` se deduce del tablero: `PLAYING`, `CHALLENGE_SOLVED` (tablero igual al objetivo y quedan retos; espera "Siguiente") o `FINISHED` (objetivo del último reto, con `currentChallenge` igual al último; no existe el reto 8). La lista de eventos del reto siguiente se añade solo al pulsar "Siguiente".

**Restauración (`restore`).** No ejecuta el generador, así que es rápida con cualquier guardado. Comprueba que ningún objetivo repite un tablero, que cada mínimo es la distancia real del BFS, que cada reto completado llega a su objetivo y que el reto actual llega al tablero guardado. Cualquier fallo es `SaveException`.

## 7. El solver
- `Solver.solve(inicio, reto)` devuelve una `Solution` más corta, o `null` si el reto no se alcanza.
- Lanza `IllegalArgumentException` si los dos tableros no tienen las mismas piezas.
- Si inicio y reto son iguales, devuelve 0 movimientos.
- Desde la 3.0, la búsqueda sale de los dos extremos y crece por el lado más pequeño. Todas las jugadas se pueden deshacer, así que es válido.
- Da la misma solución que el BFS desde el inicio (`GUIA.md` §6): de los tableros de encuentro elige el primero en orden de descubrimiento y, desde él, la primera jugada que acerca. `SearchTest` lo compara con el BFS sencillo.
- Trabaja con códigos de tablero (`Long`) y los guarda en `LongSet` y `LongList` (`LongCollections.kt`). No crea objetos `Board` durante la búsqueda.
- Es determinista: los sucesores tienen orden fijo, así que la misma entrada da la misma solución. Un test lo fija con la lista exacta de jugadas del ejemplo.
- `Solver.levels(inicio, maxDepth)` devuelve los tableros agrupados por número mínimo de jugadas, nivel a nivel. Sin `maxDepth` recorre todo. El generador lo usa para elegir el mínimo de cada reto.
- Hay retos sin solución: un alfil no cambia de color y un caballo en `b2` no se mueve.

## 7b. El generador
Diagrama: [generar una partida](https://danielfgit.github.io/ama/arquitectura/#/view/generar/).

- `GameGenerator.generate(seed, config)` usa un único `SeededRandom` en orden fijo: piezas, color, primer Juego y, por cada reto, el mínimo y el tablero.
- Piezas: se elige una de las combinaciones válidas de 5 piezas (`GeneratorConfig.pieceSets`, construida una vez a partir de `pieceTypes`), todas con la misma probabilidad.
- Primer Juego: las 5 piezas en 5 casillas al azar.
- Cada reto: `Solver.levels(juego)` da los tableros por mínimo de jugadas. Se sortea el mínimo dentro del rango posible (rango de la tabla sin los valores menores que el mínimo anterior). Después se sortea un tablero de ese nivel que no sea un Reto anterior ni el primer Juego. Siempre se elige por índice en una lista, nunca recorriendo un `HashMap`.
- Si un intento no llega a 7 retos, se repite con otro primer Juego (máximo 1000 intentos).
- Rendimiento: unos 10 ms por partida en el PC de desarrollo (5 partidas en unos 52 ms, ver "Codificación compacta del tablero").
- Por qué un generador propio: el algoritmo de `kotlin.random.Random(seed)` puede cambiar con una versión de Kotlin. Entonces la misma semilla daría otra partida.

## 8. Tests de `core`
- Ubicación: `core/src/test/kotlin/app/zor/ama/core/`.
- Un fichero por pieza (`KingMovesTest`…) y por regla (`BlockingTest`, `NoCapturesTest`, `BoardTest`, `SquareTest`).
- `SolverTest` comprueba el solver, incluido el ejemplo de `GUIA.md` §9 (mínimo 8).
- `PerformanceTest` (etiqueta `performance`) mide `Solver.levels` sobre 5 tableros y la generación de 5 partidas, con una línea base de tiempo en esta máquina. Solo se ejecuta con `./gradlew :core:performanceTest`. El recuento de tableros alcanzables está en `SolverTest` y sí corre en `./gradlew test`.
- `GameGeneratorTest` y `SeededRandomTest` comprueban el generador, con una partida dorada de la semilla 1 y valores de referencia de SplitMix64.
- `DailyChallengeTest` comprueba el reto del día, `StatisticsTest` las estadísticas y `ReplayTest` los pasos del visor. `ChallengeCountTest`, `TimeLimitTest` y `LostByTimeTest` comprueban el número de retos y el tiempo máximo (`PerformanceTest` mide también partidas de 20 retos).
- `NotationTest` comprueba la notación larga y la algebraica. `SaveFormatTest` comprueba el guardado JSON y la restauración. `GameSessionTest` comprueba jugar, deshacer, pista, avanzar y reanudar. `GameSummaryTest` comprueba el resumen de §7.
- `BoardTest`, `BlockingTest`, `NoCapturesTest` y las pruebas de cada pieza cubren las reglas de movimiento.
- El nombre de cada test cita el apartado de la guía: `` `GUIA 3 knight jumps over pieces` ``.
- `TestSupport.kt` tiene ayudas: `sq("a1")`, `squares("a1", "b2")`, `board("Ta1 Rb2")`.
- Se ejecutan con `./gradlew :core:test`. El 20-11-2026 (versión 1.6) pasan 326 tests, sin fallos. `PerformanceTest` no entra: se ejecuta con `:core:performanceTest`.

## 9. Decisiones de diseño
- **Tablero inmutable.** `move` devuelve un tablero nuevo. Deshacer y el BFS se vuelven triviales: basta guardar tableros anteriores.
- **Un `Long` en lugar de un mapa o una matriz.** La API sigue siendo la de un mapa. Por dentro, 16 casillas de 3 bits caben en un `Long` (hasta la 3.0, 9 casillas en un `Int`): la igualdad y el hash son directos y un movimiento no copia nada. La razón y las medidas están en "Codificación compacta del tablero".
- **`require` para errores de uso.** Un movimiento ilegal es un fallo del programador, no del jugador. La interfaz usará `legalMoves` antes de llamar a `move`.
- **Pocas dependencias en `core`.** La biblioteca estándar de Kotlin y `kotlinx-serialization-json` (para el guardado). En los tests, `kotlin-test` y JUnit 5.

## 9b. Versión 3.0: tableros grandes

Las reglas están en `GUIA.md` §10, mejora 29. La codificación del tablero (§4) ya describe el `Long` y los índices 0-15.

- **Forma.** Cada `Board` tiene una `BoardShape`. Dos tableros con las mismas piezas y distinto tamaño no son iguales.
- **Índices.** `Square.index` es `fila * 4 + columna` en los dos tamaños. El orden de las jugadas en 3x3 no cambia.
- **Código.** 16 casillas de 3 bits en un `Long`.
- **Rayos.** `BoardShape.rays`. `BoardShape.forEachSuccessor` es el bucle más usado: no hace llamadas.
- **Configuración.** `GeneratorConfig` lleva `side`, `pieceCount` y `holeCount`. `Settings` lleva `boardSize`, `pieceCount` y `holes`.
- **Guardado.** Campo `size` (`"4x4"`), solo en 4x4. Campo `holes` (`"b2 c3"`), solo con agujeros.
- **Agujeros.** Son parte de la `BoardShape`: no son casillas, así que los rayos paran antes y los saltos no caen en ellos. `GameGenerator.drawShape` los sortea después del color.
- **Estadísticas.** `StatsRecord` lleva `boardSize`, `pieceCount` y `pawns`. `Statistics.bestBySize` y `Statistics.medalMarks`.

## 9c. Versiones 3.1 y 3.2 (con la 3.2.1 a la 3.2.5)

- **3.1 (mejoras 30 y 31).** Dos eventos nuevos en el historial, `HistoryEvent.Look` (`?`) y `HistoryEvent.SoftHint` (`~`). `SavedGame.blind`. `GameSession.look`, `softHint` y `markedSquare`. En `shared`, `GameState` decide si el Reto está tapado (`retoHidden`) y `GameContent` lleva los segundos.
- **3.2 (mejora 32).** `Journey.kt` (`Journey`, `Prize`, `BoardTheme`, `Variant`), calculado desde `Statistics`. `Settings.boardTheme`. En `shared`, `JourneyScreen.kt`, `BoardThemes.kt` (`LocalBoardTheme`, colores y dibujo de las casillas). `Statistics.prizesEarnedBy(gameId)` da los premios que ganó una partida; el resumen los avisa con `NewPrizes` (`JourneyScreen.kt`).
- **3.2.2 (mejora 32).** `Settings.allowedBy(journey)` pone en su valor por defecto las variantes cerradas; `AppState.newGame` lo usa. `Settings.unlockAll` es «Abrir todo». `AppState.journey` lo aplica al Viaje.
- **3.2.3 (mejora 32).** `BoardTheme.STEEL_BRONZE` («Acero y bronce») sustituye a `TILE`, y `BoardTheme.NACRE_EBONY` («Nácar y ébano») es nuevo. Su dibujo está en `BoardThemes.kt`. Un tema cerrado no enseña su nombre (`JourneyText.themeTitle`).
- **3.2.4 (mejora 8).** `Settings.tutorialSeen`, `StuckHint` y, en `shared`, `Tutorial.kt` (la explicación en 3 pasos) y el aviso de `GameLayout.kt`.
- **3.2.5 (revisión del 30-11-2026).** `Settings.savedFor(journey)`: `AppState.changeSettings` y el arranque guardan las variantes cerradas en su valor por defecto. Pasan a `core` `RetoFade`, `HintButton`, `JourneyText` y `ClockRule`. `GameSession.softHint` ya no ejecuta el BFS.

## 9d. Versión 3.3: sorpresas (mejoras 33, 34 y 35)

- **Contenido personal fuera del repositorio.** La carta, las fotos, las fechas y la canción viven en `personal/`, que Git ignora. La tarea `preparePersonal` (`Sync`) copia `src/commonMain/composeResources` y esa carpeta (o `personal-ejemplo/`) a `build/generated/ama/composeResources`, escribe `files/personal/fotos.txt` y pone `cancion.wav` como `files/presentacion.wav`. `compose.resources.customDirectory` usa esa carpeta. Al ejecutarse, borra la copia de Compose a los assets de Android, que no quita ficheros viejos.
- **`core`.** `SlidingPuzzle` (con su BFS propio), `SurpriseDates`, `SecretLetter` y `SecretTaps`.
- **`shared`.** `AppState` lleva la navegación (`Screen.SECRET`, `LETTER`, `PUZZLE_PICK` y `PUZZLE`), los toques (`secretTap`) y la felicitación (`loadSurprise`, `greetings`, `greetingConfetti`). `SecretState` lee los ficheros y guarda el puzle. `Restored` añade la foto, el puzle, los movimientos y si el confeti ya cayó.

## 9e. Versión 3.4: ayuda y acerca de (mejora 27)

- **`core`.** `HelpExamples`: los mini tableros salen de las reglas, no se dibujan a mano.
- **`shared`.** `HelpScreen.kt` y `Screen.HELP` (`AppState.openHelp`, `showFirstStepsAgain`). El menú tiene «Ayuda». `GameState.onDrop` da `PIECES_DO_NOT_CAPTURE` al soltar una pieza encima de otra. `AmaButton(wrap = true)` deja un texto largo en varias líneas. El globo de la explicación (`Tutorial.kt`) cabe en el espacio libre y su texto se reduce si hace falta.

## 10. Decisiones medidas antes de programar (versión 3.0, tableros 4x4)

El 29-11-2026 se midió el coste del 4x4 antes de escribir código. Se usó una sonda de un solo uso, que no forma parte del repositorio, en el PC y en un móvil real. Los números salen de esas medidas.

| Riesgo | Resultado | Decisión |
|---|---|---|
| Memoria del BFS en Android | El caso más grande ocupaba unos 216 MB de los 256 MB por app. | Tableros en un `Long` y conjuntos compactos (`LongCollections`): unos 102 MB. |
| Tiempo de crear una partida | Con 5 piezas, 17 de 100 partidas de Difícil y Experto pasaban de 2 s. Con 6 piezas, un solo BFS completo tardaba 3,47 s (compilación debug). | Las 6 piezas solo en 3x3. En 4x4, Difícil y Experto excluyen `RDTCC`, `RDTAC` y `RDTTC`. El límite de 2 s se mantiene. |
| Pista, «Faltan» y carga en 4x4 | La mediana de la pista bajó de 987 µs a 341 µs con la búsqueda desde los dos extremos. | Búsqueda bidireccional. Todo cálculo de más de 50 ms sale del hilo de la interfaz. |
| Partida 4x4 más lenta | 1,6 s en el móvil de pruebas con la compilación release. | Se mide siempre en release, que es lo que se entrega. |
| Compatibilidad | Cambiar el orden de los sucesores o añadir un tipo de pieza cambia las semillas. | Tests dorados y de compatibilidad. Las partidas sin agujeros no cambian. |

Había tres opciones para el límite de 2 s: quitar tres conjuntos en 4x4 (elegida), subir el límite a unos 4 s, o bajar los rangos en 4x4. Se descartó subir el límite porque el jugador esperaría más, y bajar los rangos porque daba retos más cortos y no se había medido.

El margen de la opción elegida no es grande: la medida varió un 15 % entre dos ejecuciones.
