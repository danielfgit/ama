# AMA — Arquitectura

Visión técnica del proyecto. Las reglas están en `GUIA.md`, las versiones en `TECNOLOGIA.md` y el plan en `PLAN.md`.
Estado: fase 4 hecha. Solo existe `core` con reglas, solver y generador. Lo demás es la plantilla de la fase 1.

## 1. Idea general
- La lógica del juego vive en `core`. No sabe nada de pantallas ni de Android.
- La interfaz vive en `shared` (Compose). Usa `core` (a partir de la fase 6).
- `androidApp` y `desktopApp` son solo "cáscaras": arrancan `shared` en cada plataforma.

```
androidApp ──┐
             ├──> shared ──> core
desktopApp ──┘
```

Las flechas indican "depende de". `core` no depende de nadie. Por eso se prueba rápido y sin móvil.
Hoy `shared` aún no depende de `core`. Esa dependencia se añade en la fase 6.

## 2. Módulos

| Módulo | Tipo | Responsabilidad |
|---|---|---|
| `core` | Kotlin JVM puro | Reglas: tablero, piezas, movimientos. Solver BFS. Después: generador, notación, guardado. |
| `shared` | Kotlin Multiplatform + Compose | Pantallas, tableros dibujados, estado de la interfaz. |
| `androidApp` | Aplicación Android | `MainActivity`: abre `App()` de `shared`. Genera el APK. |
| `desktopApp` | Aplicación de escritorio | `main()`: abre una ventana con `App()`. Genera el MSI. |

Fuera de Gradle: `tools/solver-check/` tiene scripts de Python que verifican el solver. No forman parte del juego.

### Por qué `core` es JVM puro
Android y escritorio ejecutan ambos código JVM. No hace falta Kotlin Multiplatform para `core`.
Regla del proyecto: en `core` se usa la biblioteca estándar de Kotlin, no clases `java.*`. Así se podría mover a KMP con pocos cambios.

### Por qué hay una "cáscara" por plataforma
AGP 9 no admite el plugin de Kotlin Multiplatform y el de aplicación Android en el mismo módulo. Por eso `shared` es una biblioteca y `androidApp` es la aplicación.

## 3. Paquetes
Raíz: `app.zor.ama` (`zor` hace de "compañía", `ama` es el proyecto).

| Paquete | Módulo | Contenido |
|---|---|---|
| `app.zor.ama` | `shared`, `androidApp`, `desktopApp` | Plantilla: `App`, `MainActivity`, `main`. |
| `app.zor.ama.core` | `core` | Reglas del juego y solver. |

El solver está en el mismo paquete (el módulo es pequeño). Generador, notación y guardado (fases 4 y 5) se decidirán cuando lleguen.

## 4. El módulo `core`

### Clases

| Clase | Fichero | Responsabilidad |
|---|---|---|
| `Square` | `Square.kt` | Una casilla del tablero 3x3. |
| `PieceType` | `PieceType.kt` | Tipo de pieza: letra española y máximo por partida. |
| `Board` | `Board.kt` | Posición de las piezas y movimientos legales. |
| `Move` | `Move.kt` | Un movimiento `from → to`. `toString()` da la notación larga `a1-c2`. |
| `Solution` | `Solver.kt` | Lista de movimientos más corta. `minMoves` es su longitud. |
| `Solver` | `Solver.kt` | BFS desde un tablero hasta el reto (`solve`) y BFS completo por niveles (`levels`). |
| `SeededRandom` | `SeededRandom.kt` | Generador aleatorio SplitMix64 con semilla. Propio, para que la semilla dé siempre la misma partida. |
| `PieceColor` | `PieceColor.kt` | Color de las piezas de la partida (blanco o negro). |
| `GeneratorConfig` | `GeneratorConfig.kt` | Rangos de mínimo de jugadas de cada reto. `DEFAULT` es la tabla de `GUIA.md` apartado 5. |
| `Challenge`, `Game` | `Game.kt` | Un reto (juego, reto, rango posible, mínimo) y una partida (semilla, piezas, color, retos). |
| `GameGenerator` | `GameGenerator.kt` | `generate(semilla)` crea una partida completa. |
| `Move.parse`, `toAlgebraic` | `Move.kt`, `Notation.kt` | Notación larga (`a1-c2`) y algebraica para mostrar (`Dc2`). |
| `SavedGame`, `HistoryEntry` | `SavedGame.kt` | Progreso de una partida: semilla, rangos, reto actual, tablero, historial (con jugadas deshechas) y tiempos. |
| `SaveFormat`, `SaveException` | `SaveFormat.kt` | `encode`/`decode` a JSON de texto. `restore` regenera la partida y comprueba el progreso. |

### `Square`: la casilla
- `data class Square(col, row)`. Ambos van de 0 a 2.
- `col` 0 es la columna `a`. `row` 0 es la fila `1`. `a1` es `Square(0, 0)`, abajo a la izquierda.
- `init { require(...) }` rechaza casillas fuera del tablero. No existe un `Square` inválido.
- `toString()` devuelve `a1`, `b2`… `Square.parse("b2")` hace lo contrario.
- `Square.ALL` es el conjunto de las 9 casillas.

### `PieceType`: el tipo de pieza
- `enum class` con cinco valores: `KING`, `QUEEN`, `ROOK`, `BISHOP`, `KNIGHT`.
- El código usa nombres ingleses. La letra española (`R D T A C`) está en la propiedad `letter`.
- `maxPerGame` guarda el máximo por partida (1 rey, 1 dama, 2 torres, 2 alfiles, 2 caballos).
- `Board.of` comprueba estos máximos y el límite de 5 piezas (`Board.MAX_PIECES`). Lanza `IllegalArgumentException` si no se cumplen.

### `Board`: el tablero
- Clase inmutable. Guarda las 9 casillas en un solo `Int`: 3 bits por casilla, índice `fila * 3 + columna`, 0 = vacía y `ordinal + 1` = pieza.
- La API sigue siendo la de un mapa de casilla a tipo de pieza (`pieceAt`, `occupied`). El `Int` es un detalle interno.
- Los movimientos salen de tablas de rayos calculadas una vez. El orden de los sucesores no cambia: casillas de a1 a c3 y, para cada pieza, sus direcciones en orden fijo.
- Constructor privado. Se crea con `Board.parse("Ta1 Ca2 Ab2 Db3 Rc1")` o con `Board.of(mapa)`.

Operaciones:

| Operación | Qué hace |
|---|---|
| `pieceAt(square)` | Tipo de pieza en la casilla, o `null` si está vacía. |
| `isEmpty(square)` | `true` si no hay pieza. |
| `occupied` | Copia del mapa de casillas ocupadas. Cambiar la copia no cambia el tablero. |
| `legalMoves(from)` | Casillas vacías a las que puede ir la pieza de `from`. Vacío si `from` está vacía. |
| `move(from, to)` | Devuelve **un tablero nuevo** con la pieza movida. Lanza `IllegalArgumentException` si el movimiento es ilegal. |
| `successors()` | Lista de todos los tableros que se alcanzan con un movimiento legal. Es lo que usa el BFS: calcula los movimientos una vez y no repite la validación. El orden depende solo del valor del tablero. |
| `successorsWithMoves()` | Igual que `successors()`, pero cada tablero va con el `Move` que lo produce. Mismo orden. Lo usa el solver para reconstruir la solución. |

## 5. Cómo se identifican las piezas
**Las piezas no tienen identidad.** No existe un objeto "la torre 1". El tablero solo sabe "en `a1` hay una torre".

Consecuencias:
- Dos torres son intercambiables sin hacer nada. Los tableros `Ta1 Tc3` y `Tc3 Ta1` son iguales.
- Comparar el tablero de Juego con el de Reto es una comparación de mapas (`==`). Es lo que pide `GUIA.md` apartado 4.
- El BFS (`Solver`) no necesita normalizar posiciones. Cada tablero distinto es un estado distinto.
- `equals` y `hashCode` de `Board` usan el `Int` compacto. El `hashCode` es el mismo en cada ejecución de la JVM (usa el orden del enum, no su hash de identidad). Sirve como clave en un `Set` o `Map` (BFS).

Coste: no se puede decir "esta torre se movió". Si la interfaz necesita animar una pieza concreta, usará el par `from → to` del movimiento, no una identidad.

## 6. Cómo se calculan los movimientos
Dos familias, en `Board.legalMoves`:

- **Saltos** (rey y caballo): se suman unos desplazamientos fijos `(dc, dr)` a la casilla de origen. Se descartan las casillas fuera del tablero y las ocupadas.
  - Rey: 8 desplazamientos de una casilla.
  - Caballo: 8 desplazamientos en L. No le afectan las piezas intermedias.
- **Deslizamientos** (torre, alfil, dama): por cada dirección se avanza casilla a casilla. Se para al salir del tablero o al llegar a una casilla ocupada. **La ocupada no se incluye**, porque no hay capturas.
  - Torre: 4 direcciones ortogonales.
  - Alfil: 4 diagonales.
  - Dama: las 8.

No existen jaque, turnos ni "rey en peligro" (`GUIA.md` apartado 3). Por eso el rey puede ir a cualquier casilla vacía vecina.

## 7. El solver
- `Solver.solve(inicio, reto)` devuelve una `Solution` más corta, o `null` si el reto no se alcanza.
- Lanza `IllegalArgumentException` si los dos tableros no tienen las mismas piezas.
- Si inicio y reto son iguales, devuelve 0 movimientos.
- BFS con una cola y un mapa `tablero → (tablero anterior, Move)`. Se para al encontrar el reto.
- Reconstruye la solución recorriendo el mapa hacia atrás desde el reto. El `Move` se guarda al crear cada sucesor (`successorsWithMoves()`), así que no hay que deducirlo.
- Es determinista: `successorsWithMoves()` tiene orden fijo, así que la misma entrada da la misma solución. Un test lo fija con la lista exacta de jugadas del ejemplo.
- Hay retos sin solución: un alfil no cambia de color y un caballo en `b2` no se mueve.

## 7b. El generador
- `GameGenerator.generate(seed, config)` usa un único `SeededRandom` en orden fijo: piezas, color, primer Juego y, por cada reto, el mínimo y el tablero.
- Piezas: se elige una de las combinaciones válidas de 5 piezas (`pieceSets()`), todas con la misma probabilidad.
- Primer Juego: las 5 piezas en 5 casillas al azar.
- Cada reto: `Solver.levels(juego)` da los tableros por mínimo de jugadas. Se sortea el mínimo dentro del rango posible (rango de la tabla sin los valores menores que el mínimo anterior). Después se sortea un tablero de ese nivel que no sea un Reto anterior ni el primer Juego. Siempre se elige por índice en una lista, nunca recorriendo un `HashMap`.
- Si un intento no llega a 7 retos, se repite con otro primer Juego (máximo 1000 intentos).
- Rendimiento: unos 0,4 s por partida en el PC de desarrollo.
- Por qué un generador propio: el algoritmo de `kotlin.random.Random(seed)` puede cambiar con una versión de Kotlin. Entonces la misma semilla daría otra partida.

## 8. Tests de `core`
- Ubicación: `core/src/test/kotlin/app/zor/ama/core/`.
- Un fichero por pieza (`KingMovesTest`…) y por regla (`BlockingTest`, `NoCapturesTest`, `BoardTest`, `SquareTest`).
- `SolverTest` comprueba el solver, incluido el ejemplo de `notas/AMA.txt` (mínimo 8).
- `PerformanceTest` mide `Solver.levels` sobre 5 tableros y la generación de 5 partidas, con una línea base de tiempo en esta máquina.
- `GameGeneratorTest` y `SeededRandomTest` comprueban el generador, con una partida dorada de la semilla 1 y valores de referencia de SplitMix64.
- El nombre de cada test cita el apartado de la guía: `` `GUIA 3 knight jumps over pieces` ``.
- `TestSupport.kt` tiene ayudas: `sq("a1")`, `squares("a1", "b2")`, `board("Ta1 Rb2")`.
- Se ejecutan con `./gradlew :core:test`. Hay 81 tests.

## 9. Decisiones de diseño
- **Tablero inmutable.** `move` devuelve un tablero nuevo. Deshacer y el BFS se vuelven triviales: basta guardar tableros anteriores.
- **Mapa en lugar de matriz 3x3.** Con 5 piezas en 9 casillas, el mapa es corto y su igualdad es directa.
- **`require` para errores de uso.** Un movimiento ilegal es un fallo del programador, no del jugador. La interfaz usará `legalMoves` antes de llamar a `move`.
- **Sin dependencias en `core`.** Solo la biblioteca estándar (más `kotlin-test` y JUnit 5 en los tests).

## 10. Lo que falta (según `PLAN.md`)
- Fase 5: guardado JSON y notación.
- Fase 6 y 7: interfaz en `shared`.
