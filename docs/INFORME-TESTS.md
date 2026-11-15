# AMA — Informe de tiempos de los tests

Fecha: 15-11-2026. Rama: `fase-5-guardado`. Fase 5b, primer punto.
Medición: `./gradlew :core:test --rerun --no-build-cache` (JDK 25, Linux). Tiempos de `core/build/test-results/test/*.xml`.
Salida completa: `tmp/test-run-baseline.log`.

## Resumen

- 96 tests, todos correctos.
- Suma de los tiempos de los tests: 46,7 s. Tiempo total de Gradle: 48 s.
- `GameGeneratorTest` tarda 39,8 s. Es el 85 % del tiempo de los tests.
- `PerformanceTest` tarda 4,5 s y `SolverTest` 2,3 s. El resto tarda menos de 0,2 s en total.
- La cifra de 95 tests de `SEGUIMIENTO.md` era de antes de la fase 5. Hoy hay 96.

## Tiempo por clase de test

| Clase | Tiempo | Tests |
|---|---|---|
| `GameGeneratorTest` | 39,8 s | 11 |
| `PerformanceTest` | 4,5 s | 2 |
| `SolverTest` | 2,3 s | 12 |
| `SaveFormatTest` | 0,13 s | 9 |
| Resto (11 clases) | < 0,2 s | 62 |

## Tiempo por test (los 10 más lentos)

| Tiempo | Clase | Test |
|---|---|---|
| 23,9 s | `GameGeneratorTest` | GUIA 4 seven chained challenges |
| 8,0 s | `GameGeneratorTest` | GUIA 2 every valid set of pieces generates a game |
| 4,2 s | `GameGeneratorTest` | GUIA 5 same seed gives the same game |
| 3,2 s | `PerformanceTest` | generating 5 games stays within the time limit |
| 3,1 s | `GameGeneratorTest` | GUIA 5 every challenge is solvable with the stated minimum |
| 1,9 s | `SolverTest` | GUIA 5 levels give the minimum of every board and agree with solve |
| 1,3 s | `PerformanceTest` | BFS over the state space of 5 boards stays within the time limit |
| 0,6 s | `GameGeneratorTest` | GUIA 5 golden game for seed 1 never changes |
| 0,1 s | `SolverTest` | las tres pruebas del ejemplo y del determinismo |

## Causa de los 39 s de `GameGeneratorTest`

El tiempo no viene de un test lento. Viene de cuántas partidas se generan y de lo que cuesta cada una.

**1. El fixture compartido cuesta 24 s.** La propiedad `GAMES` genera las partidas de las semillas 1 a 60 (60 partidas) la primera vez que se usa. El primer test que la usa paga todo el coste. Por eso "GUIA 4 seven chained challenges" aparece con 23,9 s. Ese test, en sí, es casi instantáneo.

**2. Otros tests generan partidas propias:**

| Test | Partidas generadas | Tiempo |
|---|---|---|
| Fixture `GAMES` (semillas 1–60) | 60 | ~24 s |
| Todas las combinaciones de piezas | 22 | 8,0 s |
| Misma semilla, 4 semillas × 2 veces | 8 | 4,2 s |
| Golden, semilla 1 | 1 | 0,6 s |
| Y en `PerformanceTest`: 1 de calentamiento + 5 | 6 | 3,2 s |

En total se generan unas 97 partidas por ejecución. Cada una tarda unos 0,41 s.

**3. Cada partida hace 7 BFS completos.** `GameGenerator.attempt` llama a `Solver.levels` una vez por reto. Cada llamada recorre todo el espacio de estados alcanzable desde el tablero actual. Medido sobre 10 tableros:

- Estados por BFS: entre 420 y 7 560.
- Tiempo por BFS: entre 3,5 ms y 267 ms. Media: 70 ms.
- Por partida: 7 BFS, unos 0,41 s.

**4. Cada estado cuesta 8–35 µs.** Esto viene de `Board`, no del algoritmo:

- Cada sucesor copia el `HashMap` completo (`moved()`).
- `hashCode()` recorre las 5 entradas en cada llamada. No se guarda en caché.
- `legalMoves()` crea un `Set` nuevo por pieza.
- `levels()` guarda cada tablero en un `HashSet` y en listas.

**5. No hay reintentos.** Las 60 semillas terminan en el primer intento. El tiempo no sube por el bucle de `MAX_ATTEMPTS`.

**6. Hay trabajo repetido.** Las semillas 1 a 5 se generan en `PerformanceTest` y en `GameGeneratorTest`. La semilla 1 se genera en el golden y en el fixture.

## Qué no se ha medido

- Una sola ejecución. No hay varianza. Hace falta repetir la medición antes de comparar cambios con precisión.
- El tiempo en el móvil. Se mide solo en el PC.
- Cuánto baja el tiempo con cada mejora. Cada una es una hipótesis hasta medirla.

## Ideas para los siguientes puntos de la fase 5b

Son propuestas. No se han implementado.

- Quitar trabajo repetido: que `PerformanceTest` y el golden usen el fixture `GAMES`. Ahorro esperado: unos 4 s.
- Bajar el coste de `Board`: guardar el `hashCode` y evitar copias. Ahorro posible: varias veces, sin cambiar la lógica.
- Parar `levels()` al llegar al máximo del rango del reto. Hay que medir la profundidad máxima antes de decidir.
- Tests lentos en una tarea aparte, para que `./gradlew :core:test` sea rápido.
- Protección: el test golden de la semilla 1 y el de determinismo deben seguir pasando. Así se confirma que las partidas por semilla no cambian.
- ~~Tests con JUnit 5~~: hecho. Ver "Resultados tras la migración a JUnit 5".

## Resultados tras la migración a JUnit 5

Cambio: JUnit 5.14.4 con `junit-bom`, `kotlin-test-junit5` y `useJUnitPlatform()` en `core` y en `shared` (`jvmTest`). Detalles en `docs/SEGUIMIENTO.md`, fase 5b.

| Medición | Tests | Fallos | Suma de tests | `GameGeneratorTest` | `PerformanceTest` | `SolverTest` |
|---|---|---|---|---|---|---|
| Antes (JUnit 4, referencia) | 96 | 0 | 46,7 s | 39,8 s | 4,5 s | 2,3 s |
| Después, ejecución 1 | 96 | 0 | 56,3 s | 48,8 s | 4,5 s | 2,4 s |
| Después, ejecución 2 | 96 | 0 | 49,8 s | 42,1 s | — | — |

- `shared` `jvmTest`: 2 tests, 0 fallos.
- `:androidApp:assembleDebug` y `:desktopApp:compileKotlin` compilan.
- El classpath de test de `core` ya no contiene `junit:junit`. Se usa `junit-jupiter-engine` 5.14.4.
- Las dos ejecuciones con JUnit 5 tardan más que la referencia. No se ha medido la varianza entre ejecuciones, así que no se puede decir si la migración cambia el tiempo. La migración no pretendía mejorar la velocidad.
- El número de tests correctos se mantiene (96), que era el criterio de `PLAN.md`.

## Método

Se añadió una sonda temporal, `ProbeTmpTest`, que midió los intentos por semilla y el coste de `Solver.levels`. La sonda se borró después. Su salida está en `tmp/probe-generator.txt`.
