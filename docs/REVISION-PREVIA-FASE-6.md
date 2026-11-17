# Revisión previa a la fase 6

Fecha: 17-11-2026. Estado: **incompleta**. Los límites de uso detuvieron varios agentes.
Este documento recoge lo que encontró cada agente. No es una especificación. El plan de trabajo está en `PLAN-PREVIA-FASE-6.md`.

Leyenda de confianza: **alta** = verificado leyendo código o ficheros. **media** = deducido con pruebas parciales. **baja** = hipótesis que hay que comprobar.

## Resumen por agente

| Agente | Estado | Qué encontró |
|---|---|---|
| Análisis de mejoras (GUIA §10) | Terminado | 2 obstáculos reales, 8 fricciones menores, 4 sin obstáculo |
| Buscador de simplificación | Terminado | 7 limpiezas de código y documentación |
| Buscador de convenciones y documentación | Terminado | 8 hallazgos: 1 de build, 7 de documentación y tests |
| Buscador C (rastreo entre archivos) | Terminado | 8 hallazgos, el más preocupante es la estructura de módulos |
| Buscador A (línea a línea) | Detenido por el límite | Sin informe. Solo una mención en el resumen del agente principal |
| Buscador E (envoltorios y pares inversos) | Detenido por el límite | Sin informe. Solo una mención en el resumen del agente principal |
| Buscador D (trampas del lenguaje) | Detenido por el límite | Nada |
| Buscador de reutilización | Detenido por el límite | Nada |
| Buscador de eficiencia | Detenido por el límite | Nada |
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
- **No existe una clase de sesión de partida en `core`.** Nada juega, deshace, detecta "resuelto" ni avanza de reto. La fase 6 escribiría esa lógica dentro de Compose. Confianza alta.
- **Dos reglas que se contradicen.** GUIA §6 trata deshacer como parte de la v1. GUIA §10 lo lista como mejora. PLAN fase 7 incluye deshacer y pista. Ya resuelto por el autor: entran en la v1.
- **Documentos desactualizados:** `ARQUITECTURA.md` líneas 4, 46, 220 y 239–241, y `SEGUIMIENTO.md` línea 17.
- **Sin verificar:** si `shared` puede depender de `core` desde `commonMain`. Sin medir: la velocidad en el móvil.
- **Decisiones de reglas que dependen del autor** (peones): si el peón es simétrico o tiene dirección, si depende del color, si sus movimientos son reversibles, su máximo y si son intercambiables. Más: si las jugadas de la pista cuentan, si el "mínimo conseguido" cuenta los movimientos tras deshacer, cómo construir rangos para N retos y cómo puntúa un fin por tiempo.

## 2. Buscador de simplificación

Son limpiezas. Ninguna cambia el comportamiento del juego.

| Dónde | Hallazgo | Confianza |
|---|---|---|
| `GameGenerator.kt` | El sorteo de piezas está duplicado (`drawPieces` y `generate`). `forcedPieces` es un gancho solo de tests. `pieceSets()` se recalcula en cada llamada | Alta |
| `SaveFormat.kt` | `catch (SaveException) { throw e }` no hace nada. El texto se parsea dos veces | Alta |
| Tests (`GameGeneratorTest`, `BoardTest`, `SolverTest`) | Comentarios antiguos (23 s por partida). Un ayudante repite `Move.parse`. El mismo `fold` de `board.move` aparece tres veces | Alta |
| `Board.parse` | Doble negación difícil de leer. Un `require` que modifica un mapa. Comentario de `of` desactualizado | Media |
| `GameGenerator.attempt` | Mapa de candidatos que se copia a lista. Depende de que el mapa conserve el orden | Media |
| `shared/build.gradle.kts` y `libs.versions.toml` | Restos de la plantilla: dependencias repetidas o sin uso, código `Greeting`, tres tests `1 + 2` | Media |
| `docs/TECNOLOGIA.md` | Versiones y estado repetidos en varios documentos que ya no coinciden | Media |
| `Notation.toAlgebraic` | La rama `else` no se puede alcanzar con las piezas de la v1 | Baja |

## 3. Buscador de convenciones y documentación

| Dónde | Hallazgo | Confianza |
|---|---|---|
| `desktopApp/build.gradle.kts`, `shared/build.gradle.kts` (`jvm()`) | No fijan `jvmTarget`. Compilan al bytecode del JDK que ejecuta Gradle (versión 69 con JDK 25). Incumple la regla de `AGENTS.md`. `core` y Android sí están en 17 | Alta |
| `docs/GUIA.md` §5, §7, §8 | El guardado real lleva `ranges` y no lleva total ni mínimos. La semilla sola no reproduce la partida. No se cambió primero el documento | Alta |
| `AGENTS.md` | Cita `desktopMain`, pero el conjunto de fuentes se llama `jvmMain`. Falta `kotlinx-serialization` en la sección Stack | Alta |
| `AGENTS.md`, `TECNOLOGIA.md` | Rutas de la máquina del autor en ficheros versionados, contra la regla de `AGENTS.md` | Media |
| `docs/TECNOLOGIA.md` | Dice que el SDK de Android está pendiente. Recomienda la plataforma 36, pero `compileSdk` es 37. Deja la versión de AGP sin fijar. Se contradice sobre el BFS y los tests de Android | Alta |
| `docs/ARQUITECTURA.md` | Describe la fase 4. Faltan generador, notación y guardado. Dice "sin dependencias" y 0,4 s por partida (real: unos 10 ms) | Alta |
| `docs/SEGUIMIENTO.md` | La fase 5b sigue "En curso". Dice 95 tests; el informe de tests dice 96 | Media |
| `docs/APRENDER_KOTLIN.md` | Cita código del `Board` antiguo que ya no existe. Repite que el bytecode de escritorio es 17 | Alta |
| Tests de `core` | Faltan tests que citen: color aleatorio, sorteo uniforme del mínimo, GUIA §7 y primer tablero aleatorio. El test de estadísticas solo imprime. `Map.merge` de Java contra la regla de `core` | Media |
| `notas/CONSEJOS_CLAUDE.md` | Dice que no hay git ni `CLAUDE.md`. Ahora existen. No se edita sin que el autor lo pida | Media |

Nota de esta sesión: al ejecutar `./gradlew :core:test --rerun` el 15-11-2026 conté 98 tests, no 96. Los documentos no coinciden con esa cifra.

## 4. Buscador C (rastreo entre archivos)

| Dónde | Hallazgo | Confianza |
|---|---|---|
| `core/build.gradle.kts` | `core` es un módulo JVM puro. La fase 6 quiere usarlo desde `commonMain` de `shared`. El código común puede no ver `Board`, `Game` ni `Solver`. Cambiar la estructura exige aprobación del autor. Se comprueba con un spike | Baja |
| `AGENTS.md` línea 39 | `./gradlew test` no ejecuta ningún test de `shared`. Solo corre `:core:test`. El test Android de `shared` nunca se ha ejecutado | Media |
| `SaveFormat.restore` | Con rangos absurdos en un fichero editado lanza `IllegalStateException` o bloquea el hilo. Los demás errores sí se convierten en `SaveException` | Media |
| `SaveFormat.kt` | El guardado no tiene versión del generador. Si el generador cambia, se puede reanudar con otro Reto sin aviso. El agente reprodujo el caso en una copia en memoria: el primer tablero coincidía en 197 de 200 semillas y el Reto 1 cambiaba en 81 de 200 | Media |
| `shared/build.gradle.kts` línea 11 | `jvmTarget` no fijado en el destino `jvm()` (mismo hallazgo que en la sección 3) | Alta |
| `docs/GUIA.md` línea 75 | Dice que el guardado lleva el total; el código lo deriva (mismo hallazgo que en la sección 3) | Alta |
| `docs/ARQUITECTURA.md` y otros | Documentos desactualizados (mismo hallazgo que en la sección 3) | Alta |
| `core/build.gradle.kts` línea 10 | Compilar con JDK 25 y `jvmTarget = 17` no protege la API. Una llamada como `removeFirst()` sobre una lista de Java compila, pero falla en Android anterior a la versión 15. Hoy no hay ningún caso | Baja |

## 5. Buscadores A y E (sin informe)

El resumen del agente principal, antes de pararlo, decía que A y E coincidían en estos puntos. No he visto su texto. Todo está sin verificar:
- Manejo de errores en `SaveFormat.restore` (coincide con el buscador C).
- Un "caballo congelado". No sé qué significa.
- `jvmTarget` (coincide con las secciones 3 y 4).
- Una ruta de reintento del generador sin test.

## 6. Pendiente de esta revisión

- Reanudar o repetir los buscadores D, de reutilización y de eficiencia, que no dejaron nada.
- Recuperar el informe de A y E.
- Confirmar con un spike si `shared` puede depender de `core` desde `commonMain`.
- Confirmar con `./gradlew test --dry-run` qué tests ejecuta `./gradlew test`.
