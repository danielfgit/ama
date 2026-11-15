# AMA — Seguimiento del plan

Última actualización: 15-11-2026
Plan: `docs/PLAN.md`. Reglas: `docs/GUIA.md`. Tecnología: `docs/TECNOLOGIA.md`.

Estados: **Sin empezar**, **En curso**, **Parcial**, **Hecha**.

## Estado general

| Fase | Nombre | Estado | Referencia |
|---|---|---|---|
| 1 | Proyecto base | Parcial | — |
| 2 | Reglas en `core` | Hecha | `:core:test`: 54 tests correctos |
| 3 | Solver | Hecha | `:core:test`: 65 tests correctos |
| 4 | Generador de partidas | Hecha | `:core:test`: 81 tests correctos |
| 5 | Guardado y notación | Sin empezar | — |
| 6 | Pantalla de juego | Sin empezar | — |
| 7 | Partida completa | Sin empezar | — |
| 8 | Empaquetado y prueba con los padres | Sin empezar | — |
| 9 | Instrucciones para el usuario | Sin empezar | — |

---

## Fase 1 — Proyecto base

**Listo cuando:** `./gradlew :desktopApp:run` abre una ventana y el APK se instala en el móvil.

**Estado:** Parcial

**Hecho**
- [x] Proyecto KMP creado desde la plantilla de JetBrains (`93df91b`).
- [x] Gradle 9.9.1 y AGP 9.5.1 (`fbe63e5`, `76b1681`).
- [x] `:androidApp:assembleDebug` genera el APK (`tmp/build5.log`).
- [x] `:desktopApp:compileKotlin` compila.
- [x] `:desktopApp:run` abre la ventana (comprobado a mano, según `TECNOLOGIA.md`).
- [x] El APK se instala y arranca en un emulador API 35.
- [x] Decidido: `core` es un módulo JVM puro, sin Kotlin Multiplatform.

**Pendiente**
- [ ] Instalar el APK en el móvil real de los padres.
- [ ] Confirmar la combinación de versiones con un build real en Windows (MSI).

**Decisiones**
- El módulo `shared` hace el papel de `composeApp`. Se mantiene el nombre de la plantilla.
- El módulo `core` se crea en la fase 2, no en la fase 1.
- El arranque de escritorio es `./gradlew :desktopApp:run`. Se acepta en lugar de `./gradlew run`.
- El emulador no basta para cerrar la fase 1. Hace falta instalar el APK en el móvil real.
- La fase 2 empieza aunque la fase 1 sigue en estado Parcial. Los pendientes de la fase 1 se cierran después.

**Documentación actualizada**
- [x] `composeApp` cambiado por `shared` en `PLAN.md`, `TECNOLOGIA.md` y `AGENTS.md`.
- [x] `./gradlew run` cambiado por `./gradlew :desktopApp:run` en `PLAN.md` y `TECNOLOGIA.md`.
- [x] `TECNOLOGIA.md`: "JVM puro o KMP" quitado de "Pendiente de decidir".

**Comentarios, decisiones y divergencias**

> _(hueco libre)_
>
>
>

---

## Fase 2 — Reglas en `core`

**Listo cuando:** los tests de cada pieza en tableros de ejemplo pasan.

**Estado:** Hecha

**Hecho**
- [x] Módulo `core` creado (JVM puro, Kotlin estándar, sin UI).
- [x] Modelo: `Square`, `PieceType`, `Board` (mapa casilla → tipo de pieza, inmutable).
- [x] Movimientos legales de K, Q, R, B y N.
- [x] Bloqueo de las piezas deslizantes (Q, R, B); el caballo salta.
- [x] Ausencia de capturas.
- [x] Tests que citan `GUIA.md` (54 tests, todos correctos con `./gradlew :core:test`).
- [x] Dos revisiones de código (`/code-review`): primero con Sonnet y después con Fable. Cada una detectó 4 problemas graves y 4 leves. Todos están corregidos.

**Decisiones**
- Paquete `app.zor.ama.core`. Para ello se movió todo el proyecto de `app.zor` a `app.zor.ama` (`namespace`, `applicationId`, `mainClass`, `packageName`). El APK se instala ahora como app nueva.
- `core/build.gradle.kts` fija también `sourceCompatibility`/`targetCompatibility` de Java en 17. Sin eso, Gradle con JDK 25 falla por destinos JVM inconsistentes, y no se usa `jvmToolchain`.

**Comentarios, decisiones y divergencias**

> _(hueco libre)_
>
>
>

---

## Fase 3 — Solver

**Listo cuando:** el ejemplo de `notas/AMA.txt` se resuelve y el mínimo cuadra con una comprobación a mano.

**Estado:** Hecha (rama `fase-3-solver`, commit `acf18f0` más las correcciones de la revisión)

**Pendiente**
- [x] BFS desde una posición hasta el reto, con mínimo de jugadas.
- [x] Solución paso a paso.
- [x] Piezas iguales tratadas como intercambiables.
- [x] Comprobación a mano del ejemplo de `notas/AMA.txt`.

**Comentarios, decisiones y divergencias**

> - `Solver.solve(inicio, reto)` en `core/.../Solver.kt`. Devuelve `Solution` (lista de `Move`) o `null` si no hay solución.
> - Comprobación a mano del ejemplo. Juego `Ca1 Da2 Rb1 Tc2 Ac3`, reto `Ta1 Ca2 Ab2 Db3 Rc1`.
>   - Cota inferior: caballo a1→a2 necesita 3 (ciclo a1-b3-c1-a2-c3-b1-a3-c2). Torre c2→a1 necesita 2. Alfil, dama y rey, 1 cada uno. Total 8.
>   - Secuencia legal de 8: `a1-b3`, `b3-c1`, `a2-b3`, `c2-a2`, `a2-a1`, `c1-a2`, `b1-c1`, `c3-b2`.
>   - Mínimo = 8. El BFS da 8 (`SolverTest`).
> - Decisión: tableros con piezas distintas lanzan `IllegalArgumentException` (error de programación). Un reto inalcanzable devuelve `null`.
> - Revisión de código (`/code-review`) tras el commit `acf18f0`. Corregido:
>   - Este estado decía "sin commit".
>   - Nuevo test de intercambiabilidad dentro del BFS: `Ca1 Cb3` → `Cb3 Cc1` en 2 jugadas (sin intercambio serían 6).
>   - El test de 0 jugadas ya no cita GUIA 5: es contrato del solver. El generador (fase 4) debe rechazar retos de 0 jugadas.
>   - El test de determinismo compara con la lista fija de jugadas del ejemplo. El BFS devuelve justo la secuencia comprobada a mano.
>   - El `Move` se guarda al crear cada sucesor (`Board.successorsWithMoves()`). `Move` pasa a `Move.kt`.
> - Pendiente para la fase 4 (de la misma revisión): BFS completo con distancia a cada tablero para el generador; `occupied` copia el mapa en `pieceCounts`; `PerformanceTest` tiene su propio bucle BFS y no mide `Solver`.
> - Verificación independiente (`tools/solver-check/`). Un subagente escribió un solver en Python sin ver el código de `core`. Solo leyó `GUIA.md`.
>   - Método distinto: recorre todos los tableros y repite la relajación de distancias (Bellman-Ford). Sin cola ni BFS. 12 autocomprobaciones de movimientos correctas.
>   - 600 pares aleatorios con semilla fija (500 de 5 piezas, 100 de 2 a 4). Mínimos idénticos en los 600. Todas las soluciones del BFS son legales.
>   - Distribución: 329 sin solución, 7 de 0 jugadas, máximo 11 jugadas.
>   - Para la fase 4: el 55 % de los pares aleatorios no tiene solución. El generador debe elegir el reto entre los tableros alcanzables desde el inicio. El máximo (11) supera el rango más alto de la tabla (6–9).
> - 65 tests en `core`, todos pasan.

---

## Fase 4 — Generador de partidas

**Listo cuando:** la misma semilla da siempre la misma partida, y todos los retos tienen solución y mínimo dentro de su rango.

**Estado:** Hecha

**Hecho**
- [x] Elegir 5 piezas (respetando los máximos) y el color, a partir de una semilla.
- [x] Generar los 7 retos encadenados, con dificultad creciente.
- [x] Verificar cada reto con el solver.
- [x] Test de determinismo con la misma semilla (partida dorada de la semilla 1).
- [x] Mejoras de la fase 3: `Solver.levels` (6), `Board.pieceCounts` (7), `PerformanceTest` mide el solver (8).

**Comentarios, decisiones y divergencias**

> - Decisiones: primer Juego al azar; generador propio SplitMix64; se sortea primero el mínimo de jugadas y después el tablero; el mínimo no baja; un Reto no repite ningún Reto anterior de la partida ni el primer Juego (corregido tras la revisión de código). Todo está en `GUIA.md` apartado 5.
> - "Distancia" y "dificultad" son un solo concepto: el mínimo de jugadas.
> - Modo debug: `Challenge` ya trae número, rango posible y mínimo. La interfaz se hace en las fases 6–7.
> - Muestra de 60 semillas (retos 1 a 7, mínimo: nº de retos): reto 1 {2:34, 3:26}; reto 4 {4:9, 5:27, 6:24}; reto 7 {6:4, 7:17, 8:22, 9:17}. Todos los valores de cada rango salen. Con "el mínimo no baja" los valores bajos de cada rango salen menos. Tabla de `GUIA.md` sin cambios por ahora.
> - Rendimiento: unos 0,4 s por partida en el PC. En el móvil falta medirlo.
> - Para la fase 5: el JSON debe guardar la configuración del generador o una versión. Sin ella la semilla no reproduce la partida si cambia la tabla.
> - La excepción de SplitMix64 ya está anotada en `AGENTS.md` (apartado "Architecture rules").

---

## Fase 5 — Guardado y notación

**Listo cuando:** guardar y cargar devuelve exactamente la misma partida.

**Estado:** Sin empezar

**Pendiente**
- [ ] Serialización JSON de la partida.
- [ ] Notación larga de coordenadas.
- [ ] Notación algebraica para mostrar.
- [ ] Test de ida y vuelta (guardar, cargar, comparar).

**Comentarios, decisiones y divergencias**

> _(hueco libre)_
>
>
>

---

## Fase 6 — Pantalla de juego

**Listo cuando:** se puede jugar un reto completo con el ratón en escritorio y con el dedo en el móvil.

**Estado:** Sin empezar

**Pendiente**
- [ ] Dos tableros con símbolos Unicode.
- [ ] Tocar y tocar, arrastrar, casillas legales resaltadas.
- [ ] Contador de movimientos.
- [ ] Mensaje de felicitación al resolver.

**Comentarios, decisiones y divergencias**

> _(hueco libre)_
>
>
>

---

## Fase 7 — Partida completa

**Listo cuando:** se juega una partida entera, se guarda, se envía y se carga en otro dispositivo.

**Estado:** Sin empezar

**Pendiente**
- [ ] Encadenar los 7 retos, con resumen final y total.
- [ ] Guardar, cargar y salir con aviso.
- [ ] Enviar la partida (Compartir en Android, fichero en escritorio).
- [ ] Deshacer y resolver paso a paso.

**Comentarios, decisiones y divergencias**

> _(hueco libre)_
>
>
>

---

## Fase 8 — Empaquetado y prueba con los padres

**Listo cuando:** ambos pueden instalar y jugar sin ayuda.

**Estado:** Sin empezar

**Pendiente**
- [ ] APK firmado (clave fuera del repositorio).
- [ ] MSI en el PC Windows.
- [ ] Ajustar tamaños, contraste y textos con los padres.

**Comentarios, decisiones y divergencias**

> _(hueco libre)_
>
>
>

---

## Fase 9 — Instrucciones para el usuario

**Estado:** Sin empezar

**Pendiente**
- [ ] Redactar las instrucciones a partir de `GUIA.md`.
- [ ] Añadir capturas.
- [ ] Usar lenguaje sencillo y letra grande.

**Comentarios, decisiones y divergencias**

> _(hueco libre)_
>
>
>

---

## Después

Mejoras del apartado 10 de `GUIA.md`, por orden de prioridad.

**Comentarios, decisiones y divergencias**

> _(hueco libre)_
>
>
>
