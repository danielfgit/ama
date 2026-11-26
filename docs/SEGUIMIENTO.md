# AMA — Seguimiento del plan

Última actualización: 24-11-2026 (fases 1, 6 y 7 cerradas; fases 8b y 8c en curso; pruebas de `notas/PRUEBAS.md` marcadas)
Plan: `docs/PLAN.md`. Reglas: `docs/GUIA.md`. Tecnología: `docs/TECNOLOGIA.md`.

Estados: **Sin empezar**, **En curso**, **Parcial**, **Hecha**.

## Estado general

| Fase | Nombre | Estado | Referencia |
|---|---|---|---|
| 1 | Proyecto base | Hecha | APK instalado en el móvil real (20-11-2026). El MSI de Windows pasa a la fase 8 (23-11-2026) |
| 2 | Reglas en `core` | Hecha | `:core:test`: 54 tests correctos |
| 3 | Solver | Hecha | `:core:test`: 65 tests correctos |
| 4 | Generador de partidas | Hecha | `:core:test`: 81 tests correctos |
| 5 | Guardado y notación | Hecha | `:core:test`: 96 tests correctos |
| 5b | Rendimiento de los tests y tecnología de test | Hecha | `:core:test`: 116 tests correctos (comprobado 19-11-2026, tras el bloque 6 del plan previo a la fase 6; eran 103), suma de tests 1,5 s (antes 47 s) |
| 5c | Preparación de la fase 6 | Hecha | Cerrada el 20-11-2026: hallazgos 12, 46 y 47 resueltos (`revisiones/backend_01/PLAN-PREVIA-FASE-6.md`). `./gradlew test` el 20-11-2026: 159 tests en `core` y 33 en `shared`, 0 fallos |
| 6 | Pantalla de juego | Hecha | Tableros, piezas, partida real con `GameSession`, pista, "Siguiente", devolver la pieza a mano y arrastrar. `./gradlew test` el 20-11-2026: 163 tests en `core` y 41 en `shared`, 0 fallos. La prueba con los padres pasa a la fase 8 |
| 7 | Partida completa | Hecha | Código el 20-11-2026 (rama `fase-7-partida-completa`). Pruebas en escritorio (`notas/PRUEBAS.md`, 2.1.3) y en varios móviles (23-11-2026) |
| 8b | Textos cortados en móviles grandes | En curso | Textos revisados en el WP56 y el Cubot con letra normal, 1.3 y 2.0; defectos D1 a D6 con código hecho. Falta lo que indica `FASE-8b.md` (vista apaisada, visto bueno del autor) |
| 8c | Revisión de seguridad y registro de errores | En curso | Paso 6 hecho (2.1.8): D6, D7 y S1 cerrados. Falta probar a mano lo que indica la sección |
| 8 | Empaquetado y prueba con los padres | Sin empezar | — |
| 9 | Instrucciones para el usuario | Sin empezar | — |

---

## Fase 1 — Proyecto base

**Listo cuando:** `./gradlew :desktopApp:run` abre una ventana y el APK se instala en el móvil.

**Estado:** Hecha (cerrada el 23-11-2026). El MSI de Windows se prueba en la fase 8.

**Hecho**
- [x] Proyecto KMP creado desde la plantilla de JetBrains (`93df91b`).
- [x] Gradle 9.9.1 y AGP 9.5.1 (`fbe63e5`, `76b1681`).
- [x] `:androidApp:assembleDebug` genera el APK (`tmp/build5.log`).
- [x] `:desktopApp:compileKotlin` compila.
- [x] `:desktopApp:run` abre la ventana (comprobado a mano, según `TECNOLOGIA.md`).
- [x] El APK se instala y arranca en un emulador API 35.
- [x] Decidido: `core` es un módulo JVM puro, sin Kotlin Multiplatform.

**Pendiente**
- [x] Instalar el APK en el móvil real de los padres (comprobado 20-11-2026).
- [ ] Confirmar la combinación de versiones con un build real en Windows (MSI). Pasa a la fase 8 (23-11-2026): ahí está el MSI.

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

### Versión 1.1 — Menú y ajustes

Plan: `tmp/plan-version-1.1.md` (seis pasos, un commit por paso).

- [x] Paso 1 (20-11-2026): menú principal (26) y dedicatoria (23) en `MenuScreen.kt`. Texto provisional en `DEDICATION`. Capturas `tmp/menu-vertical.png`, `tmp/menu-apaisado.png` y `tmp/menu-sin-partida.png` (`DesignShots`).
- [x] Paso 2 (20-11-2026): ajustes (25) y piezas en su sitio (15). `Settings`/`SettingsFormat` y `Board.placedSquares` en `core` (10 tests). Probado en el emulador: el botón Ajustes, el interruptor escribe `ajustes.json`, girar conserva la pantalla y Atrás vuelve al menú. Capturas `tmp/ajustes.png` y `tmp/pantalla-marcas.png`.
- [x] Paso 3 (20-11-2026): mínimo del reto (1). `statCards` (2 tests en `StatCardsTest`). Divergencia con el plan: el mínimo es una línea dentro de la tarjeta Movimientos, no una tarjeta propia, porque en vertical el texto de tres tarjetas se partía. Capturas `tmp/pantalla-minimo-vertical.png` y `tmp/pantalla-minimo-apaisado.png`.
- [x] Paso 4 (20-11-2026): estrellas (14). `stars`, `ChallengeResult.stars` y `GameSummary.totalStars` en `core` (6 tests en `StarsTest`); `challengeStars` y `starsLine` en `shared` (2 tests). `StarRow` dibuja las estrellas con un `Path`. Divergencia: el aviso «¡Partida terminada!» no lleva estrellas, porque el título no cabía en vertical. Capturas `tmp/pantalla-estrellas.png` y `tmp/pantalla-resumen.png`.
- [x] Paso 5 (20-11-2026): modo claro y oscuro (13). Paleta `AmaPalettes.Dia` y `AmaPalettes.of`. `PaletteTest` (3 tests) comprueba el contraste WCAG de 4,5:1 en los dos modos. El aviso breve y el ✓ usan ahora `onBack` en vez de `banner` (en `Dia` el banner es blanco). Los botones con el color de tarjeta llevan borde dorado. Probado en el emulador: iconos oscuros en las barras con el modo claro, y el modo se conserva al reiniciar. Capturas `tmp/claro-*.png` y `tmp/emu-claro-mosaico.png`.
- [x] Paso 6 (20-11-2026): `ama.version` 1.1.0. Probado en el emulador (Android 15):
  - el menú con la dedicatoria y el botón Ajustes;
  - en Ajustes, cada interruptor escribe `ajustes.json` al momento; girar conserva la pantalla; Atrás vuelve al menú;
  - el modo claro cambia los colores y los iconos de las barras, y se conserva al cerrar y abrir la app;
  - abrir una partida desde un fichero no cambia `ajustes.json`;
  - al resolver un reto con pistas sale «2 de 3 estrellas».
- [ ] Sin probar a mano en escritorio (`./gradlew :desktopApp:run`). Las capturas de `DesignShots` sí dibujan todas las pantallas en el escritorio.
- [ ] Sin probar en el Cubot KingKong 9 ni con los padres (fase 8).
- [x] Texto de la dedicatoria: sale de `ama.dedication` en `local.properties` (2.1.9, 26-11-2026).

**Comentarios, decisiones y divergencias**

- **Correcciones de la 2.1.2 tras la revisión de `core` (21-11-2026).** Hallazgos en `tmp/seg-review/findings-core-generator-stats.json`. Cambian `GUIA.md` (mejoras 5, 11 y 21): solo las partidas de un paquete de nivel o el reto del día dan medallas y entran en las mejores partidas (`StatsRecord.levelPack`; un registro sin el campo cuenta), y una comparación con dos nombres iguales los llama «Nombre (1)» y «Nombre (2)». Código: `Settings.gameTimeLimit` es privado, `GameSummary` lee los movimientos y las pistas una sola vez, `Medals` usa solo la biblioteca estándar y un `Undo` sin jugada previa lanza `IllegalArgumentException`.

- **Paso 2.1.3, parte 1: `AppState` (21-11-2026, rama `version-2.1-desafio`).** Refactor sin cambio de comportamiento. `App.kt` pasa de 506 a 181 líneas. El estado, la navegación y las operaciones (`startAgain`, `sendChallenge`, `saveGame`, `recordFinished`, abrir, borrar, ajustes, ficheros recibidos) están en `AppState` (`AppState.kt`) y se prueban sin Compose en `AppStateTest`. `App` solo dibuja, conecta los efectos y elige la pantalla con un `when`. Parte 2: corrección de los 9 hallazgos de la revisión de `shared` (`tmp/seg-review/findings.json`). «Jugar otra vez» en el visor ya no deja un mensaje de error falso y el visor se queda hasta que la partida nueva está lista. `toSaved()` y los ajustes se leen en el hilo principal. «Continuar» se lee fuera del hilo principal al arrancar. Atrás funciona en las pantallas de carga. El diálogo «Reiniciar el reto» pertenece a una partida y se cierra si ya no se puede reiniciar. El reloj de la pantalla solo late con la aplicación visible. Cambia `GUIA.md` §8: en una partida sin terminar el tiempo cuenta como un cambio. `migrateLegacy` ignora un fallo al borrar el fichero antiguo. `GameState.id` es obligatorio. Sin prueba automática: el diálogo de reinicio y el reloj de fondo (son Compose); falta probarlos a mano.

- **Paso 2.1.4: segunda revisión de `shared` (21-11-2026, rama `version-2.1-desafio`, `ama.version` 2.1.4).** Hallazgos en `tmp/seg-review/informe-review-2.1.md`. Comportamiento: un fichero de la biblioteca que no se puede leer ya no cierra la app (`openFromLibrary`, `continueGame`, `sendFromLibrary`, `challengeFromLibrary`) ni vacía «Mis partidas» (`LibraryIndex.readEntry` captura cualquier error y da una «partida dañada»). Los avisos de «Desafiar» y «Jugar otra vez» salen en el resumen (`SummaryContent.notice`). Un aviso pertenece a la pantalla donde salió: `screen` solo cambia en `go`, que borra `message`, y Ajustes, Estadísticas, Medallas y el visor lo dibujan. El visor recibe `busy`, y salir del visor cancela «Jugar otra vez». Un fichero recibido cierra la comparación y el visor. Girar el móvil ya no marca como guardada una partida que no se pudo guardar. La pregunta «otra vez» pertenece a su partida. Se quita `GameStateSaver`. Además, `loadReplay` descartaba mal el resultado si el jugador salía del visor (carrera que hacía fallar a veces `playingAgainFromTheViewerKeepsTheViewerUntilTheNewGameIsReady`, también en la rama base). Estructura, sin cambio de comportamiento: `LibraryState`, `ReplayState` y `ComparisonState` sacan sus datos de `AppState`; `Screens.kt` tiene un composable por pantalla con sus efectos y `App.kt` solo elige; `GameScreen.kt` se parte en `GameScreen.kt`, `GameLayout.kt` y `GameClockEffects.kt`, y `GameState` delega el reloj en `GameClock`. Las acciones de Mis partidas siguen en `AppState`: necesitan `game`, `busy` y `message`. Sin prueba automática (son Compose): el aviso del resumen, `askingAgain` y las rutas. Falta probarlos a mano: resumen → «Desafiar» sin nombre en Ajustes; diálogo «otra vez» abierto y llega un fichero; visor → «Jugar otra vez» → Volver rápido.

- **Paso 2.1.6: tercera revisión (21-11-2026, rama `version-2.1-correcciones-revision`, `ama.version` 2.1.6).** Hallazgos en `tmp/thir-review/findings.json`; plan en `tmp/plan-2.1.6.md`. No cambia `GUIA.md`. Comportamiento: solo corre una operación a la vez (`AppState.launchWork`, la más nueva gana); un fichero que llega mientras se crea una partida ya no la pierde, y `received` ya no deja `busy` apagado antes de tiempo ni permite dos «Jugar otra vez». `readReceived` captura cualquier fallo al abrir. Un fichero recibido se borra de `AppEvents` solo al terminar de tratarlo, y en Android su `Uri` sobrevive al giro (`MainActivity.onSaveInstanceState`). Pruebas: `AppStateTest` comprueba ahora el rival, el nombre del jugador, el visor cerrado y «Continuar» con un fichero ilegible, y la prueba de «Jugar otra vez» ya no usa hilos reales (`QueueDispatcher`); 7 pruebas nuevas. `ChallengeModeTest` prueba la misma semilla con otros retos. El KDoc de `StatsRecord.of` vuelve a su función. Comprobado: cada corrección falla si se quita (mutaciones a mano). Sin probar a mano: girar el móvil justo después de «Abrir con», y abrir un fichero mientras se crea una partida Experto.

- **Iconos y márgenes en un móvil estrecho (21-11-2026, rama `version-2.1-desafio`).** El autor probó en un WP56 (1080 × 2460 px, 480 dpi, 360 × 820 dp, tres botones de navegación): «Deshacer» y «Rehacer» se cortaban, el Reto se veía pequeño, las tarjetas pisaban el Juego y en Ajustes se cortaban los textos. Medido con `adb`: la barra de navegación declara márgenes de gestos de 45 dp a cada lado y `safeContentPadding()` los suma, así que la app solo veía 270 dp de ancho. Cambios: las ocho pantallas usan `safeDrawingPadding()` (barras y muesca, sin márgenes de gestos); `Portrait` da al Juego el espacio que queda bajo la fila del Reto y las tarjetas, que mide lo que mide la más alta de las dos; «Deshacer» y «Rehacer» son iconos (`AmaIconButton`, `ButtonIcons.kt`) y «Pista» y «Siguiente» siguen con texto en botones de doble ancho; los cuatro niveles de Ajustes son botones de color de verde a rojo con 1 a 4 barras como icono y el elegido con borde, y el nombre del nivel sale en la línea de debajo (`GUIA.md` mejoras 22 y 28). Sin cambio de reglas. `./gradlew test` sin fallos. Capturas `tmp/estrecho-*.png` (360 × 735 dp con todas las líneas de las tarjetas puestas).
  - [x] Probado en el WP56 (21-11-2026, `installDebug`): menú, partida con el reto resuelto («Siguiente» cabe, los iconos no se cortan, el Juego no pisa las tarjetas) y Ajustes (niveles con iconos, textos completos). Capturas `tmp/movil-*.png`. Sin comprobar: que TalkBack lea los nombres de los iconos, y el resto de pantallas con el margen nuevo (Mis partidas, estadísticas, medallas, visor, resumen).
  - En apaisado en 360 dp de alto el panel de la derecha se desplaza (ya era así): «Pista» queda debajo de los dos iconos y hay que bajar para verla. Los botones de texto de la fila pequeña («Volver», «Reiniciar», «Enviar») no cambian.
  - La nota anterior de la 1.5 sobre 19 sp y 4 dp en los tres botones ya no vale.
  - Primero se probó la bombilla para «Pista»; se quitó porque no se entendía. «Pista» vuelve a ser texto.
- **Medallas con dibujo propio (21-11-2026, rama `version-2.1-desafio`).** Cambia `GUIA.md` §10, mejora 11: cada medalla tiene un metal según la dificultad (bronce, plata, oro, platino, diamante), una forma por grupo y un emblema por serie. «Reto del día completado» es una insignia (escarapela). El autor fijó el reparto de metales el mismo día. `MedalTier` en `core` (con test), dibujo en `MedalIcons.kt`. Capturas `tmp/medallas-todas.png` y `tmp/claro-medallas-todas.png`. Falta verlas en un móvil real.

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
> - Rendimiento: unos 0,4 s por partida en el PC (hoy unos 10 ms, tras la fase 5b). Medido en el móvil el 19-11-2026: ninguna llamada pasa de 152 ms.
> - Para la fase 5: el JSON debe guardar la configuración del generador o una versión. Sin ella la semilla no reproduce la partida si cambia la tabla.
> - La excepción de SplitMix64 ya está anotada en `AGENTS.md` (apartado "Architecture rules").

---

## Fase 5 — Guardado y notación

**Listo cuando:** guardar y cargar devuelve exactamente la misma partida.

**Estado:** Hecha (rama `fase-5-guardado`). `:core:test`: 96 tests correctos.

**Hecho**
- [x] Serialización JSON de la partida (`SaveFormat`, `SavedGame`).
- [x] Notación larga de coordenadas (`Move.parse`).
- [x] Notación algebraica para mostrar (`Move.toAlgebraic`).
- [x] Test de ida y vuelta (guardar, cargar, comparar).

**Comentarios, decisiones y divergencias**

> - Se guardan la semilla, los rangos del generador y el progreso. Los retos se regeneran con la semilla. **Superado el 19-11-2026:** hoy el guardado también lleva el primer Juego y los Retos como texto (`GUIA.md` §8).
> - (Superado el 19-11-2026: `restore` ya no regenera, usa los Retos guardados; ver `ARQUITECTURA.md`.) `restore` regenera la partida y comprueba el progreso: reproduce las jugadas de cada reto. Los retos completados deben llegar a su Reto. El actual debe llegar al tablero guardado. Si algo no cuadra, lanza `SaveException`.
> - El fichero lleva `formatVersion` (hoy 1). Una versión desconocida da error.
> - El total de movimientos no se guarda. Es una propiedad derivada del historial (`SavedGame.totalMoves`), para que nunca contradiga las jugadas. Antes divergía de `GUIA.md` apartado 8. Desde el 19-11-2026 la guía dice que el total no se guarda y la divergencia ya no existe.
> - Una jugada deshecha queda en el historial con `~` delante (`~a1-b3`) y no cuenta (`GUIA.md` apartado 6). **Cambiado el 19-11-2026 (bloque 3 previo a la fase 6):** deshacer es un evento propio (`<`), una jugada de pista lleva `*`, el guardado incluye los Retos y `SavedGame` comprueba sus reglas. Ver `ARQUITECTURA.md` "Formato de guardado".
> - Dependencia nueva: `kotlinx-serialization-json` 1.13.0 y su plugin (misma versión que Kotlin). Compila con Kotlin 2.4.21 y `jvmTarget` 17.
> - Notación algebraica: letra y destino (`Dc2`). Si otra pieza igual llega a la misma casilla se añade la columna, o la fila si comparten columna, o la casilla entera.

---

## Fase 5b — Rendimiento de los tests y tecnología de test

**Listo cuando:** hay un informe de tiempos con causas, `./gradlew :core:test` corre con JUnit 5 con el mismo número de tests correctos, y la suite normal es más rápida.

**Estado:** Hecha (cerrada el 19-11-2026)

**Dato de partida (15-11-2026, 96 tests):** `GameGeneratorTest` 38,9 s, `PerformanceTest` 4,4 s, `SolverTest` 2,3 s. El resto, menos de 0,2 s. Total de Gradle: 47 s.

**Pendiente**
- [x] Informe de tiempos por test y causa de los 39 s del generador (`notas/INFORME-TESTS.md`).
- [x] Mejoras de rendimiento sin cambiar las partidas por semilla: corte de profundidad en el BFS y `Board` compacto. Las 60 partidas de las semillas 1 a 60 salen idénticas.
- [x] Decidido no hacer: tests lentos en una tarea aparte (`quickTest`), y fixture compartido y en paralelo. Motivo: con las mejoras de la fase, la suite completa tarda unos 1,5 s de tests (unos 3 s en Gradle). El ahorro sería de 1 s o menos y añadiría complejidad. Si la suite vuelve a tardar mucho, se reabre este punto.
- [x] Migrar de JUnit 4 a JUnit 5 y documentar por qué había JUnit 4.

**Comentarios, decisiones y divergencias**

> JUnit 4 llegó por `kotlin-test-junit`, el artefacto por defecto de la plantilla. Los tests solo importan `kotlin.test`.
>
> Optimización (15-11-2026): `Solver.levels(inicio, maxDepth)` y `Board` con un `Int` compacto. Detalle y tiempos en `notas/INFORME-TESTS.md`. Tests nuevos: corte de profundidad del BFS y orden fijo de los sucesores. El test del `hashCode` cambia sus valores literales porque el hash es ahora el `Int` compacto; sigue siendo estable entre ejecuciones.
>
> Migración a JUnit 5 (15-11-2026):
> - JUnit 5.14.4 con `junit-bom`. `kotlin-test-junit5` 2.4.21 trae 5.10.1 por sí solo; el BOM alinea `api`, `engine` y `launcher`.
> - `core`: `kotlin-test-junit5`, `junit-platform-launcher` en `testRuntimeOnly` y `useJUnitPlatform()`. Resultado: 96 tests, 0 fallos, sin `junit:junit` en el classpath. Hoy son 117 (comprobado el 19-11-2026).
> - `shared`: `useJUnitPlatform()` en `jvmTest` y el mismo BOM. 2 tests correctos. `:androidApp:assembleDebug` y `:desktopApp:compileKotlin` siguen compilando.
> - Los tests de dispositivo Android (`androidDeviceTest`) siguen con JUnit 4 y no se ejecutan con `./gradlew test`. `testAndroidHostTest` sí se ejecuta (bloque 5 del plan previo a la fase 6). Las entradas `junit`, `androidx-testExt-junit` y `espresso-core` del catálogo son restos de la plantilla y no se tocan.
> - JUnit 6.x existe, pero no se usa: `kotlin-test-junit5` 2.4.21 está compilado contra 5.10.
> - Tiempos de `GameGeneratorTest`: 39,8 s con JUnit 4; 48,8 s y 42,1 s con JUnit 5 (dos ejecuciones). La diferencia cabe en la variación entre ejecuciones. No se ha medido la varianza. La migración no se ha hecho para ganar velocidad.

---

## Fase 6 — Pantalla de juego

**Listo cuando:** se puede jugar un reto completo con el ratón en escritorio y con el dedo en el móvil.

**Estado:** Hecha (20-11-2026, rama `fase-6-devolver-arrastrar`)

**Hecho** (19-11-2026, rama `board-queen-piece`)
- [x] Dos tableros dibujados en Compose (`BoardView`), con la orientación de `GUIA.md` §1 (`a1` abajo a la izquierda).
- [x] Las cinco piezas de la v1 como vectores propios (`PieceIcons`): dama, rey, torre, alfil y caballo.
- [x] Pantalla provisional `BoardsScreen`, con el botón "Ver tableros" en la pantalla de inicio. Se mantiene la pantalla de presentación. Sustituida por `GameScreen` en el paso 2.
- [x] Paso 1: tocar y tocar, con destinos resaltados y contador (`MoveInput.kt`; probado en el KingKong 9).
- [x] Paso 2 (código y tests): partida real con `GameSession` (`GameState`, `GameScreen`), "Deshacer" y mensaje "¡Reto completado!". Probado en el móvil (20-11-2026).
- [x] `shared` depende de `core` en `commonMain`.
- [x] Probado en el emulador (vertical y apaisado) y en el KingKong 9. El estado de la pantalla sobrevive al giro (`rememberSaveable`).
- [x] Tests: orientación y colores de casillas (`BoardViewTest`) y un dibujo por tipo de pieza (`PieceIconsTest`).

**Hecho** (20-11-2026, rama `game-screen-design`)
- [x] Diseño de la pantalla a partir de `tmp/ama_tablero.png`: estilo oscuro elegido por el autor tras comparar dos estilos con capturas. Detalle en `PLAN.md`, fase 6.
- [x] `Theme.kt` (paleta, tarjetas, barra de progreso, botones grandes), Reto apagado y marco animado en `BoardView`, disposición vertical y apaisada en `GameScreen`.
- [x] Pista, contador de pistas, "Siguiente", fin de partida y aviso de casilla ilegal en `GameState`, con 8 tests nuevos que citan `GUIA.md` §6.
- [x] Probado en el emulador (vertical y apaisado): pista, reto resuelto, "Siguiente" y giro.
- [x] `DesignShots` (test de `desktopApp`): dibuja la pantalla a PNG en `tmp/`. Solo corre con `AMA_SHOTS=1`. `desktopApp` ya tenía `compose.desktop.currentOs` (Skia nativo), así `shared` no lo necesita (revisión de la fase 7, defecto 5).

**Pendiente**
- [x] Devolver la pieza a mano es deshacer, en `core` (paso 3 del plan; `GUIA.md` §6 y §8). Hecho 20-11-2026: 4 tests en `core` y 1 en `shared`.
- [x] Arrastrar (paso 4 del plan). Hecho 20-11-2026: 7 tests en `shared`. Probado en el emulador: arrastrar, devolver arrastrando (deshacer), soltar en casilla ilegal y tocar y tocar.
- [ ] Probar el arrastre con el ratón en escritorio (`./gradlew :desktopApp:run`) y en el Cubot KingKong 9.
- [x] Probar el diseño nuevo en el móvil (Cubot KingKong 9 y móvil de los padres; comprobado 20-11-2026).
- [ ] Probar tamaños, contraste y animación del marco con los padres. Pasa a la fase 8 (decisión del autor, 20-11-2026).
- [ ] Peón: no se dibuja hasta la mejora 7.

**Comentarios, decisiones y divergencias**
- Divergencia con el plan inicial: las piezas no son símbolos Unicode, sino vectores dibujados en código. Los símbolos cambian entre sistemas y en Android pueden salir como emoji.
- `tmp/ama_tablero.png` sirve de guía de diseño, no de base de dibujo.
- Valores a ajustar a mano: `PIECE_SIZE_FRACTION` (tamaño de la pieza en la casilla), `RETO_DIM_ALPHA`, `FRAME_PULSE_MILLIS`, `FRAME_GLOW_ALPHA`, `RETO_SCALE` y los colores de `BoardColors` y `AmaPalettes`.
- Riesgo a probar con los padres: "Siguiente" ocupa el mismo sitio que "Pista". Quien pulse "Pista" dos veces seguidas con la última jugada puede saltarse la felicitación.
- Al girar el móvil se conservaba la semilla pero no las jugadas. Resuelto en la fase 7 (paso 3): ahora se conservan las jugadas.

---

## Fase 7 — Partida completa

**Listo cuando:** se juega una partida entera, se guarda, se envía y se carga en otro dispositivo.

**Estado:** Hecha (23-11-2026). El código se hizo el 20-11-2026 (rama `fase-7-partida-completa`). Las pruebas a mano están hechas; quedan dos puntos de la revisión de código (abajo).

**Hecho**
- [x] Paso 1: resumen de cada reto y resumen final, con total y pistas aparte (`GameSummary` en `core`, `SummaryScreen.kt`; 6 tests en `core` y 3 en `shared`).
- [x] Paso 2: reloj por reto conectado al ciclo de vida (`GameState`, `ChallengeClock`; 6 tests con `TestTimeSource`).
- [x] Paso 3: guardar, cargar y salir con aviso (`GameStore`, `FileGameStore`, `SaveDialog`, `PlatformBackHandler`; 7 tests). Girar el móvil conserva las jugadas.
- [x] Paso 4: enviar y abrir la partida (`GameFiles`, `AndroidGameFiles`, `DesktopGameFiles`, `FileProvider` y filtros de intent).
- [x] Probado en el emulador: partida entera con pistas hasta el resumen (total 35, tiempos de 0:19 a 0:49), guardar, "Continuar", girar, botón Atrás, "Enviar" (menú Compartir) y "Abrir partida" con el selector de ficheros.
- Deshacer, pista y "Siguiente" ya estaban hechos en la fase 6.

**Pendiente**
- [x] Probar en escritorio a mano (`./gradlew :desktopApp:run`): cerrar la ventana con cambios, "Enviar" y "Abrir partida" con los diálogos, reloj con la ventana minimizada. Hecho (`notas/PRUEBAS.md`, 2.1.3: recorrido completo, fichero recibido, reloj en segundo plano).
- [x] Enviar una partida y cargarla en otro dispositivo real (criterio "Listo cuando"). Hecho en varios móviles (autor, 23-11-2026). No se ha anotado si el envío fue por WhatsApp o por correo.
- [x] Probar en el Cubot KingKong 9 y en el móvil de los padres. Hecho en varios móviles (autor, 23-11-2026).

**Revisión de código de la fase 7 (20-11-2026, `/code-review high`, informe en `tmp/code-review-high.md`)**
- [x] Defecto 5: `DesignShots` pasa a `desktopApp`; `shared` ya no depende de Skia nativo.
- [x] Defecto 8: `FileGameStore` reemplaza el fichero con `Files.move(REPLACE_EXISTING, ATOMIC_MOVE)`.
- [x] Defecto 9: `XDG_DATA_HOME` vacía cuenta como ausente (`desktopSaveDir`, 4 tests en `PlatformTest`).
- [x] Defecto 10: `AGENTS.md` permite interfaces en `commonMain` para objetos que necesitan la Activity o la ventana.
- [x] Defecto 1: el resultado del selector va a `AppEvents`, no a un campo de la instancia. Sobrevive a recrear la actividad.
- [x] Defecto 2: `launchMode="singleTask"` y `onNewIntent`. "Abrir con" con AMA abierta pregunta si se guarda.
- [x] Defecto 3: lectura fuera del hilo principal y con límite de 1 MB (`readBounded`).
- [x] Defecto 7: un fichero que no se puede leer da un mensaje (`FILE_UNREADABLE`).
- [x] Punto nuevo: validación previa de tamaño y extensión (`checkFile`, 7 tests en `IncomingFileTest`; regla en GUIA §8).
- [x] Defecto 4: aviso antes de reemplazar la partida guardada (`saveReplacesOther`, `fromStore`; regla en GUIA §8).
- [x] Defecto 6: girar el móvil conserva el resumen abierto y la pregunta de guardar (`GameStateSaver`, `LeaveSaver`; 6 tests en `RestoreTest`).
- [x] Probado en el emulador (Android 15, 20-11-2026): fichero de 2,5 MB con el selector da el mensaje de tamaño; `.jpg` da «no es una partida»; partida válida abre `Reto 1 / 7`; girar con la partida abierta y con el aviso de reemplazo abierto conserva todo; «Guardar» con otra partida guardada avisa; «Enviar» a AMA con cambios sin guardar pregunta «¿Guardar la partida antes de salir?»; girar con el selector abierto y elegir el fichero abre la partida.
- [ ] Pendiente en el móvil real: «Abrir con» desde WhatsApp o el correo (el emulador no concede permiso sobre la URI de otra app), vídeo grande desde la galería, y girar con el resumen final abierto.

**Comentarios, decisiones y divergencias**
- Decisión (20-11-2026): el reloj usa el ciclo de vida de Compose. `ON_START` lo arranca y `ON_STOP` lo para, en Android y en escritorio. Era la pregunta abierta del plan.
- Decisión: una sola partida guardada (varias partidas son la mejora 3). Guardar sustituye la anterior. Abrir un fichero recibido no la cambia hasta que el jugador elige "Guardar" al salir.
- Decisión: solo el tiempo no cuenta como cambio sin guardar. Salir sin jugar no pregunta, y ese tiempo se pierde.
- Divergencia con `PLAN.md` (versión 1.1, mejora 26): la pantalla de entrada ya tiene "Continuar" y "Nueva partida", porque cargar una partida lo necesita. Añade "Abrir partida". La mejora 26 queda para la dedicatoria, los ajustes y la ayuda.
- Las Descargas del emulador se usaron para probar el selector; el fichero de prueba se borró después.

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

## Fase 8b — Textos cortados en móviles grandes

Detalle, tareas y estado en `FASE-8b.md`. Hecho: arreglo de los niveles y de los márgenes (21-11-2026); textos probados con letra normal, 1.3 y 2.0 en el WP56 y en el Cubot (23-11-2026); defectos D1 a D6 con código hecho (23-11-2026). Pendiente: vista apaisada, el visto bueno del autor a D2, D3, D4 y D5, y las pruebas de medallas del 24-11-2026 (`FASE-8b.md`, «Pendiente de esta fase»).

- **Coherencia de medallas y estadísticas (24-11-2026, rama `coherencia-medallas`).** Hallazgos de `/code-review medium`. Cambian `GUIA.md` §10 (mejoras 11 y 21): «Por partida perfecta» pasa a una medalla por nivel (se quitan «Sin pistas» y «Casi perfecta»); las partidas repetidas y los desafíos recibidos no dan medallas (`StatsRecord.repeated`); un reto del día solo cuenta con la configuración diaria; las mejores partidas van primero por nivel; y la nota de Estadísticas y Medallas explica qué no cuenta. Pruebas: `./gradlew test` y `:core:performanceTest` sin fallos. Probado en el Cubot (KingKong 9): Medallas y Estadísticas. Falta probar a mano «Jugar otra vez» y el aviso del resumen. Pendiente: el nivel no sale en la línea de cada mejor partida, así que el nuevo orden no se ve en pantalla.

## Fase 8c — Revisión de seguridad y registro de errores

Detalle y decisiones en `PLAN.md` (fase 8c) y `GUIA.md` §10.25. Rama `fase-8c-registro`, desde `coherencia-medallas`, un commit por paso (24-11-2026). `ama.version` 2.1.8.

- [x] Paso 0: documentos (`GUIA.md` §10.25, `PLAN.md`).
- [x] Paso 1: `core`: `LogLevel`, `Settings.logLevel` y `logSizeKb`, `resetKeepingName` (7 tests en `LogSettingsTest`).
- [x] Paso 2: `AppLog`, `FileAppLog` (`ama.log` y `ama.1.log`, 100 a 1000 KB), `installCrashLogging` (25 tests nuevos en `shared`).
- [x] Paso 3: el registro conectado: errores de guardado, lectura y ficheros (ERROR); medalla, desafío enviado y recibido (INFO); partida ganada o perdida (DEBUG). 20 tests en `AppStateLogTest`, que comprueban que el nombre «Maica» nunca sale en el registro.
- [x] Paso 4: botón «Enviar registro» en Ajustes y pantalla avanzada con doble toque en el título (13 tests en `AdvancedStateTest`).
- [x] Paso 5 (24-11-2026): `ama.version` 2.1.7, documentos y pruebas. `./gradlew test` y `:core:performanceTest`: 418 tests en `core` (más 5 de rendimiento) y 345 en `shared`, 0 fallos. APK: solo el permiso `VIBRATE`, igual que antes; el manifiesto no cambió.
- [x] Probado en el emulador (Android 15): doble toque en «Ajustes» abre la pantalla avanzada (con `adb` hay que lanzar los dos toques casi a la vez); nivel DEBUG guardado en `ajustes.json`; «Ver registro» muestra la línea `start` (versión 2.1.7, Android 15, dispositivo); «Enviar registro» abre Compartir con `ama.log` y AMA no sale como destino; una partida de 1 reto con 2 pistas deja `DEBUG won seed=… level=EASY challenges=1 moves=2 min=2 hints=2 time=10` y ninguna línea con el nombre; «Borrar registro» pide confirmación, el diálogo sobrevive al giro y deja la carpeta vacía.
- [x] Probado en escritorio (Linux): `:desktopApp:run` escribe `registro/ama.log` con `app=desarrollo`. El lanzador del distribuible (`createDistributable`) pasa `-Djpackage.app-version=2.1.7`, así que el MSI mostrará la versión.
- [ ] Falta probar a mano: el WP56 y el Cubot con letra grande (la fila «Enviar registro» y la pantalla avanzada), una medalla en INFO en una partida de paquete de nivel, y el MSI en Windows.
- [x] Paso 6 (24-11-2026): D7 y S1 cerrados, `ama.version` 2.1.8. La partida enviada es `ama-partida.ama` (JSON) con el tipo `application/vnd.zor.ama+json` (`GAME_MIME`, `GameFileProvider`); `checkFile` acepta solo `.ama`; `isReadableSource` rechaza `file://` y las direcciones del proveedor propio. `./gradlew test`: 770 tests, 0 fallos (incluye `IncomingFileTest`). Probado en el WP56: Compartir ofrece `ama-partida.ama`; en WhatsApp, tocar el `.ama` lanza `VIEW typ=application/vnd.zor.ama+json` y abre AMA; tocar un `.json` antiguo no lanza nada. Sin permisos nuevos.
- [ ] Falta probar a mano: abrir un `.ama` por correo o desde un gestor de ficheros, y el menú Compartir de un `.ama` en otra app. Si otra app entrega el `.ama` como `application/octet-stream`, AMA no sale como destino (límite del filtro por tipo).

**Comentarios, decisiones y divergencias**

- Divergencia con el plan: `sendGame`, `sendChallenge` y `sendFromLibrary` no registran `send-file` cuando `send` da falso. Los `GameFiles` de cada plataforma ya registran el fallo con su excepción y su traza; una segunda línea sin datos sería ruido.
- Los `runCatching` de `refreshOpponent`, `StatsRecord.of(… today())`, `claimPlayer`, `ReplayState` y `ComparisonState` no se tocaron: no acaban en un fallo que el jugador vea como error de guardado o de lectura.
- `start` se escribe una vez por arranque de la app, no al girar el móvil.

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

### Versión 1.2 — Sonido, animaciones y jugadas que faltan

Rama `version-1.2-sonido-animaciones`, desde `version-1.1-menu-ajustes`. Un commit por paso.

- [x] Documentos (20-11-2026): decisiones en `GUIA.md` (mejoras 9, 10, 19 y 25) y `PLAN.md`.
- [x] Paso 1: `Settings` gana `sound`, `animations` (activadas) y `showMovesLeft` (desactivada). `GameSession.movesLeft()` (4 tests en `GameSessionTest`, 3 en `SettingsTest`).
- [x] Paso 2: `SoundBank` genera los cinco sonidos con tonos sinusoidales (6 tests en `SoundBankTest`).
- [x] Paso 3: `SoundPlayer` (interfaz en `commonMain`), `DesktopSoundPlayer` (`javax.sound`) y `AndroidSoundPlayer` (`AudioTrack` y `MediaPlayer`). `MenuMusic` repite `presentacion.wav` en el menú y los ajustes, y para en segundo plano. La canción es **provisional**: 29 s generados con un script (`tmp/make_song.py`, fuera de Git).
- [x] Paso 4: `GameState.onSound` avisa de jugada, casilla ilegal, reto resuelto, reto con 3 estrellas y partida terminada (11 tests en `GameSoundsTest`). `App` solo reproduce con Sonido activado.
- [x] Paso 5: animaciones. La pieza se desliza (`singleMove`, 5 tests en `SlideTest`; no al soltar un arrastre), los tableros y el menú aparecen, el tablero Juego «salta» al resolver y más al terminar, y el resumen aparece. Con Animaciones desactivado también se quieta el brillo del marco.
- [x] Paso 6: tres filas nuevas en Ajustes. «Faltan: N» es una segunda línea de la tarjeta Movimientos (2 tests en `StatCardsTest`, 1 en `GameStateTest`). El BFS corre solo con la opción activada y una vez por cambio.
- [x] Paso 7: `ama.version` 1.2.0.
- [x] Probado en el emulador (Android 15, sin audio, 20-11-2026): el menú aparece, `dumpsys media.player` muestra la canción en bucle (`looping(true)`) y para al entrar en la partida; con cuatro pistas el reto se resuelve («2 de 3 estrellas») sin errores en `logcat`. Capturas `tmp/emu-1.2-*.png`.
- [x] Oído en un móvil real (autor, 23-11-2026: «audio ok»).
- [ ] Falta probar a mano en Windows (escritorio): el volumen, el bucle de la canción y el fin de cada sonido. El escritorio arrancó 60 s sin errores.
- [ ] Pendiente del autor: la canción de su padre. Se sustituye `shared/src/commonMain/composeResources/files/presentacion.wav` (WAV mono, unos 2,6 MB por minuto).

**Comentarios, decisiones y divergencias**

- Divergencia con el plan: la canción no se genera con `ffmpeg` sino con un script de Python, porque una melodía corta es más fácil de escribir como script. La canción real sí se convierte con `ffmpeg`.
- El sonido «con 3 estrellas» exige el mínimo y ninguna pista (`stars()`).
- El `AndroidSoundPlayer` no libera los `AudioTrack` al cerrar la actividad; el sistema los libera con el proceso.

---

### Versión 1.3 — Jugar con otra persona

Rama `version-1.3-reto-del-dia`, desde `main`. Plan: `tmp/plan-versiones-1.3-1.5.md` (cubre 1.3, 1.4 y 1.5). Un commit por paso.

- [x] Paso 0 (20-11-2026): decisiones en `GUIA.md` §10 (mejoras 16, 17, 18 y 25) y `PLAN.md`.
- [x] Paso 1 (20-11-2026): reiniciar el reto (18) en `core`. `HistoryEvent.Restart` (`!`), `GameSession.restart()` y `canRestart`. 10 tests nuevos en `GameSessionTest` y `SaveFormatTest`. `./gradlew test`: 205 tests en `core`, 108 en `shared`, 0 fallos.
- [x] Paso 2 (20-11-2026): reiniciar en la interfaz. `GameState.restart()`, `ChoiceDialog` y `RestartDialog` (`Dialogs.kt`; `App.kt` usa `ChoiceDialog` para la pregunta de guardar), botón «Reiniciar» en la fila pequeña (vertical) y en el panel (apaisado). 4 tests nuevos en `GameStateTest`. `./gradlew test`: 205 tests en `core`, 112 en `shared`, 0 fallos. Capturas `tmp/pantalla-reiniciar-*.png` y `tmp/claro-reiniciar.png`.
- [x] Paso 3 (20-11-2026): semilla del día en `core`. `DayDate`, `DailyChallenge.seed`, `dateOf`, `game` y `randomSeed` (11 tests en `DailyChallengeTest`). `./gradlew test`: 216 tests en `core`, 0 fallos.
- [x] Paso 4 (20-11-2026): reto del día en la interfaz. `today()` (`expect/actual`), botón «Reto del día» en el menú (verde, entre Continuar y Nueva partida), `GameState.dailyDate`, línea «Reto del día 20-11-2026» en el resumen y «Nueva partida» con `DailyChallenge.randomSeed()`. 3 tests nuevos en `shared`. Capturas `tmp/menu-vertical.png` y `tmp/menu-apaisado.png`.
- [x] Paso 5 (20-11-2026): compartir el resultado (17) y nombre del jugador. `Settings.playerName` con `cleanName` (20 caracteres, sin espacios alrededor, sin cortar un carácter a la mitad; 5 tests), `resultText` y `shareMessage` (`ShareText.kt`, 7 tests), `GameFiles.shareText` (Android: menú Compartir con `text/plain`; escritorio: portapapeles), botón «Compartir resultado» en el resumen y fila «Tu nombre» en Ajustes. `./gradlew test`: 221 tests en `core`, 122 en `shared`, 0 fallos. Capturas `tmp/resumen-reto-del-dia.png` y `tmp/ajustes.png`.
- [x] Paso 6 (20-11-2026): `ama.version` 1.3.0 y documentos (GUIA §10, PLAN, ARQUITECTURA, TECNOLOGIA). `./gradlew test`: 221 tests en `core`, 122 en `shared`, 0 fallos; `:core:performanceTest`: 2 tests correctos.
- [x] Probado en el emulador (Android 15, 20-11-2026): el menú con «Reto del día»; el reto del día de hoy tiene el mismo Reto y el mismo Juego que la captura de escritorio de la semilla `20261120`; una pista y «Reiniciar» pregunta «¿Reiniciar el reto?» (sobrevive al giro y conserva la jugada), confirmar devuelve el tablero al inicio con el contador en 1 y Pistas en 1 y desactiva Deshacer y Reiniciar; la partida entera con pistas llega al resumen con «Reto del día 20-11-2026»; «Compartir resultado» abre el menú Compartir con el texto de cuatro líneas; «¿Guardar la partida antes de salir?» sigue funcionando con `ChoiceDialog`; «Tu nombre» escribe `playerName` en `ajustes.json`. Sin errores de la app en `logcat`. Capturas `tmp/emu-1.3-*.png`.
- [x] El escritorio (`./gradlew :desktopApp:run`) arranca y sigue vivo a los 40 s, sin errores (`tmp/desktop-run-1.3.log`).
- [ ] Sin probar a mano en escritorio: «Compartir resultado» (portapapeles) ni «Reiniciar».
- [ ] Pendiente del autor: comparar el reto del día con otra persona por WhatsApp (criterio «Listo cuando»). El nombre en el texto compartido solo se vio en los tests, no en el emulador.

**Comentarios, decisiones y divergencias**

- Aclaración de `GUIA.md` §10.18: tras reiniciar, el contador vale las pistas usadas en el reto, también las que se deshicieron. Antes decía «aplicadas», que no cubría una pista deshecha.
- `DesignShots` dibujaba los tableros invisibles desde la 1.2: `ImageComposeScene` no avanza el reloj de las animaciones y `appear` empieza en transparente. Ahora dibuja con Animaciones desactivado y con el botón «Enviar».
- Los tres botones de la fila pequeña (Volver, Reiniciar, Enviar) usan texto de 18 sp y 4 dp de relleno (`AmaButton` gana `fontSize` y `horizontalPadding`): a 22 sp «Reiniciar» no cabe en 360 dp. En apaisado, Reiniciar y Enviar comparten una fila; el panel sigue desplazándose en un móvil de 360 dp de alto, como antes.
- El nombre se guarda tal como se escribe (hasta 20 caracteres) y se limpia al leer el fichero y al compartir. Así se puede escribir un espacio entre dos palabras.
- Menú apaisado: con cinco botones la columna de la derecha se desplaza en un móvil de 360 dp de alto (Ajustes queda abajo). Sin partida guardada, «Reto del día» queda el primero y «Jugar» el segundo, como pedía el plan (entre Continuar y Nueva partida).
- El diálogo «¿Reiniciar el reto?» no sale en las capturas (es una ventana aparte). Se prueba en el emulador en el paso 6.

### Versión 1.4 — Varias partidas

Rama `version-1.4-varias-partidas`, desde la 1.3. Plan: `tmp/plan-versiones-1.3-1.5.md`. Un commit por paso.

- [x] Paso 0 (20-11-2026): decisiones en `GUIA.md` (§8 y §10, mejoras 3, 4, 21, 24 y 26) y `PLAN.md`.
- [x] Paso 1 (20-11-2026): biblioteca de partidas y guardado automático (24). `GameLibrary`, `MemoryGameLibrary` y `FileGameLibrary` (un fichero por partida en `partidas/`), `LibraryIndex.kt` (`libraryRows`, `latestUnfinished`, `findBySeed`, `migrateLegacy`), `newGameId`, `TextStore.delete()`, `nowMillis()` y `formatDateTime()`. `GameState` gana `id`, `onSave`, `onFinished` y `hasEvents` y pierde `hasUnsavedChanges`, `markSaved` y `forgetSaved`. `App` guarda tras cada cambio, ya no pregunta al salir (se quitan `Leave`, `LeaveSaver`, `saveReplacesOther` y el diálogo de guardar) y «Continuar» abre la partida sin terminar más reciente. 16 tests nuevos (`GameLibraryTest`, `LibraryIndexTest`, `MigrationTest`, 5 en `GameStateTest`); `SaveTest` y `RestoreTest` adaptados. `./gradlew test`: 221 tests en `core`, 141 en `shared`, 0 fallos.
- [x] Probado en el emulador (Android 15): un `partida.json` de la 1.3 pasa a `partidas/p-….json` y aparece «Continuar»; con una pista dada y la app matada con `am force-stop`, «Continuar» recupera el reto con Movimientos 1 y Pistas 1.
- [x] Paso 2 (20-11-2026): «Mis partidas» (3). `LibraryScreen` (tarjetas, diálogo de botones y confirmación de borrar), `LibraryCard` (`libraryCard`, `libraryActions`, `libraryActionText`), `movesText`, `ChoiceDialog` con desplazamiento y altura de botón, y el botón «Mis partidas» en el menú en lugar de «Abrir partida» (que pasa a «Abrir un fichero» dentro de la pantalla). 6 tests nuevos en `LibraryCardTest`. `./gradlew test`: 221 tests en `core`, 148 en `shared`, 0 fallos. Capturas `tmp/mis-partidas*.png`.
- [x] Probado en el emulador: la lista con tres partidas (reto del día y dos partidas), el diálogo de una partida (Continuar, Enviar, Borrar, Cancelar), «¿Borrar esta partida?» y el borrado (3 → 2 ficheros en `partidas/`).
- [x] Paso 3 (20-11-2026): estadísticas (21). En `core`: `StatsRecord` (`of`), `Statistics` (`add`, `best`, totales) y `StatsFormat` (13 tests en `StatisticsTest`). En `shared`: `StatsScreen` y sus textos (`extraMovesText`, `bestGameText`; 4 tests en `StatsTextTest`), el botón «Estadísticas» en «Mis partidas», `statsStore` en `App` y el registro al terminar la partida (`GameState.onFinished`). Fichero `estadisticas.json` (Android: archivos privados; escritorio: la carpeta de datos). `./gradlew test`: 234 tests en `core`, 152 en `shared`, 0 fallos. Capturas `tmp/estadisticas*.png`.
- [x] Probado en el emulador: al terminar el reto del día con pistas se escribió `estadisticas.json` con un registro (semilla `20261120`, 36 jugadas, mínimo 36, 36 pistas, 14 estrellas, 0 retos en el mínimo).
- [x] Paso 4 (20-11-2026): ver partidas (4). En `core`: `ReplayStep`, `SavedGame.replaySteps` y `replayChallenge` (10 tests en `ReplayTest`); `SaveFormat.restore` usa ahora `replayChallenge`, así que la regla de repetir un historial está en un solo sitio. En `shared`: `ReplayScreen` (Anterior, Siguiente, Reproducir/Pausa a un paso por segundo, Reto anterior, Reto siguiente y Volver; en apaisado los botones van apilados), sus textos (`replayEventText`, `replayChallengeValue`, `replayStepValue`; 5 tests en `ReplayTextTest`), la acción «Ver jugadas» de «Mis partidas» y el color `danger` de la paleta (botón «Borrar» rojo; `PaletteTest` comprueba su contraste). `./gradlew test`: 244 tests en `core`, 157 en `shared`, 0 fallos. Capturas `tmp/visor*.png`.
- [x] Probado en el emulador: «Ver jugadas» abre el visor («Reto 1 / 7», «Paso 1 de 1», «Pista Ca3»); «Volver» deja en «Mis partidas». Un fichero recibido con el selector («Abrir un fichero») entra en la biblioteca con un identificador nuevo y se abre sin preguntar nada.
- [x] Paso 5 (20-11-2026): «Jugar otra vez» (4) en los cuatro sitios. `playAgain` (`LibraryIndex.kt`; parte de los Retos guardados, conserva la semilla y la versión del generador; 6 tests en `PlayAgainTest`), la acción «Jugar otra vez» del diálogo de «Mis partidas», un botón en el visor, otro en el resumen final y el icono `AgainButton` (flecha circular dibujada en código) arriba en la pantalla de juego, con la pregunta «¿Empezar esta partida otra vez desde el reto 1?» (`AgainDialog`). `./gradlew test`: 244 tests en `core`, 163 en `shared`, 0 fallos. Capturas `tmp/pantalla-reiniciar-*.png` y `tmp/icono-otra-vez.png`.
- [x] Probado en el emulador: «Jugar otra vez» desde «Mis partidas» abre una partida con el mismo Reto y Juego del reto 1, y tras una pista la biblioteca pasa de 3 a 4 ficheros; el icono arriba a la derecha abre la pregunta, «Seguir jugando» la cierra.
- [x] Paso 6 (20-11-2026): `ama.version` 1.4.0 y documentos (GUIA §10, PLAN, ARQUITECTURA, TECNOLOGIA). `./gradlew test`: 244 tests en `core`, 163 en `shared`, 0 fallos; `:core:performanceTest`: 2 tests correctos.
- [x] Probado en el emulador (Android 15, 1.4.0), resumen: migración de `partida.json`; recuperar la partida tras `am force-stop` («Listo cuando» de la versión); «Mis partidas» con tres y cuatro partidas, el diálogo, «¿Borrar esta partida?» y el borrado; un fichero recibido con el selector; estadísticas escritas al terminar una partida; el visor; «Jugar otra vez» desde «Mis partidas» y desde el icono; girar el móvil en el visor conserva el paso. Sin errores de la app en `logcat`.
- [x] El escritorio arranca y sigue vivo a los 45 s sin errores. Al arrancar migró el `partida.json` antiguo de esta máquina a `~/.local/share/ama/partidas/`.
- [ ] Sin probar a mano en escritorio: los diálogos y «Compartir resultado» (portapapeles).
- [ ] Sin probar en un móvil real: el guardado tras cerrar la app desde el sistema (el emulador usó `am force-stop`) ni «Abrir con» desde WhatsApp.

**Comentarios, decisiones y divergencias**

- En el diálogo de «Mis partidas», «Cancelar" pasa a color crema para que el verde sea «Jugar otra vez».
- Al volver de un fichero recibido el jugador llega al menú, no a «Mis partidas» (el fichero se abre desde cualquier pantalla).
- El registro no guarda la fecha del reto del día: sale de la semilla (`DailyChallenge.dateOf`).
- Una partida recibida que ya estaba terminada no entra en las estadísticas: solo cuenta la que se termina con una jugada en este dispositivo (`onFinished` solo sale de `played()`).
- Divergencia con el plan: «Ver jugadas» y «Jugar otra vez» no están todavía en el diálogo; entran en los pasos 4 y 5. «Estadísticas» entra en el paso 3.
- En apaisado, «Mis partidas» pone el título y los botones a la izquierda y la lista a la derecha, para ver más de una tarjeta.
- Divergencia con el plan: `partida.json` se borra después de copiarlo (`TextStore.delete()`), no se renombra a `.migrada`. Solo se mueve si la partida abre (`openSave`), y un fichero roto se deja donde está.
- Mientras no llega «Mis partidas» (paso 2), el menú conserva el botón «Abrir partida».

### Versión 1.5 — Tiempo y accesibilidad

Rama `version-1.5-tiempo-accesibilidad`, desde la 1.4. Plan: `tmp/plan-versiones-1.3-1.5.md`. Un commit por paso.

- [x] Paso 0 (20-11-2026): decisiones en `GUIA.md` (§6, §8, §9 y §10, mejoras 2, 10, 20, 22 y 25) y `PLAN.md`.
- [x] Paso 1 (20-11-2026): número de retos y tiempo máximo en `core` (2). `GeneratorConfig.forChallenges` (la fórmula de §5), `TimeLimit` y `timeLimitMillis`, campos opcionales `timeLimit` y `outcome` del guardado (`SavedGame.timeLimit` y `lostByTime`), `GameStatus.LOST`, `GameSession.start(game, timeLimit)`, `remainingMillis` y `addTime` que para en el límite y pierde la partida, `GameSummary.lost`, `Settings` (`challengeCount`, `timeLimitOn`, `timeLimit`, `vibration`, `highContrast`) y `StatsRecord.lost` con `Statistics.gamesLost`. 38 tests nuevos (`ChallengeCountTest`, `TimeLimitTest`, `LostByTimeTest` y los de `SettingsTest` y `StatisticsTest`). `./gradlew test`: 284 tests en `core`, 163 en `shared`, 0 fallos. `PerformanceTest`: 20 partidas de 20 retos en 0,6 s.
- [x] Paso 2 (20-11-2026): el tiempo en la interfaz (2). `GameState` (`tick`, `remainingMillis`, `lost`, `locked`, `hasTimeLimit`; la pérdida se anuncia una vez con `onFinished`), etiqueta «Tiempo» (`TimePill`, roja en los últimos 15 s) en una fila superior con el icono de «otra vez», aviso «¡Se acabó el tiempo!», «Resumen» sustituye a «Pista», resumen «Partida perdida por tiempo» sin totales ni «Compartir resultado», tarjeta «Perdida por tiempo» en «Mis partidas» («Continuar» la salta), «Perdidas por tiempo» en las estadísticas, y en Ajustes «Número de retos» (− y +), «Tiempo máximo en cada reto» y el nivel «Relajado / Normal / Difícil». «Nueva partida» usa esos ajustes; el reto del día no; «Jugar otra vez» conserva el tiempo de la partida. 14 tests nuevos en `shared` (`TimeLimitStateTest`, más los de `PlayAgainTest`, `LibraryCardTest` y `LibraryIndexTest`). `./gradlew test`: 284 tests en `core`, 178 en `shared`, 0 fallos. Capturas `tmp/tiempo-*.png` y `tmp/ajustes-tiempo.png`.
- [x] Probado en el emulador (Android 15): con 1 reto y tiempo Difícil, el reto 1 / 1 da «Tiempo 1:12» (mínimo 3, 1:15 menos unos segundos); sin tocar nada la partida se pierde al llegar a 0:00 con el aviso y «Resumen»; el resumen dice «Partida perdida por tiempo» sin totales; `estadisticas.json` lleva un registro con `"lost": true`. «Jugar otra vez» desde el resumen conserva el nivel y, con tres pistas, la partida se gana con el reloj parado en 1:09.
- [x] Paso 3 (20-11-2026): aviso de tiempo (10). `Sound.TICK` (un clic corto) y `Sound.TIME_UP` (tres notas que bajan) en `SoundBank`; `tickIntervalMillis` (de 1000 ms a 15 s a 250 ms al final); `GameState.tick` emite el tic en los últimos 15 s solo con el reloj en marcha, y `TIME_UP` una vez al perder. `App` los reproduce solo con Sonido activado (el mismo `onSound`). 9 tests nuevos (`TimeSoundsTest` y uno en `SoundBankTest`).
- [ ] Sin oír en un dispositivo real: el emulador va sin audio, así que el volumen y el ritmo del tic-tac solo se probaron con tests.
- [x] Paso 4 (20-11-2026): accesibilidad (20) y dama. Paleta `AmaPalettes.AltoContraste` (fondo negro, texto blanco, amarillo; `PaletteTest` exige 7:1 o más), `AmaPalettes.of(lightMode, highContrast)` (el alto contraste manda sobre el modo claro) e iconos de las barras de Android según `isLightBackground`; interfaz `Haptics` con `NoHaptics` y `AndroidHaptics` (30 ms con `VibrationEffect.createOneShot`, permiso `VIBRATE`); `GameState.onHaptic` con cada cambio del tablero (jugada, pista, deshacer y reiniciar; no con la casilla ilegal ni con los tics); filas «Vibrar al mover» (solo si el dispositivo vibra) y «Alto contraste» en Ajustes; la dama gana el quinto pico bajo la bola central (`PieceIconsTest` cuenta cinco picos y cinco bolas). 6 tests nuevos. `./gradlew test`: 284 tests en `core`, 192 en `shared`, 0 fallos. Capturas `tmp/contraste-*.png`.
- [x] Probado en el emulador: `dumpsys vibrator_manager` registra una vibración de 30 ms de `app.zor.ama` al pedir una pista.
- [ ] Sin probar a mano: el alto contraste en el móvil (iconos de las barras) y la vibración en un móvil real.
- [x] Paso 5 (20-11-2026): rehacer (22). En `core`: `HistoryEvent.Redo` (`>`), `historyState` (el único sitio que ejecuta un historial: jugadas aplicadas y jugadas deshechas que se pueden rehacer), `undonePlays`, `moveCounter` con rehacer (una jugada suma 1, una pista no cambia nada), `replayChallenge` con la pila de tableros deshechos, `GameSession.redo` y `canRedo`. En `shared`: `GameState.redo` y `canRedo` (sonido, vibración y guardado como cualquier cambio del tablero), botón «Rehacer» entre «Deshacer» y «Pista» (tres botones en una línea con texto de 19 sp; en apaisado, uno bajo otro) y «Rehacer» en el visor. 17 tests nuevos. `./gradlew test`: 298 tests en `core`, 196 en `shared`, 0 fallos. Capturas `tmp/rehacer-*.png`.
- [x] Probado en el emulador: pista, deshacer (Movimientos 1, Pistas 1, «Rehacer» activo y «Deshacer» apagado) y rehacer (la pieza vuelve, Movimientos 1 y Pistas 1 sin cambio, «Rehacer» apagado).
- [x] Paso 6 (20-11-2026): `ama.version` 1.5.0 y documentos (GUIA §10, PLAN, ARQUITECTURA, TECNOLOGIA). `./gradlew test`: 298 tests en `core`, 196 en `shared`, 0 fallos; `:core:performanceTest`: 3 tests correctos (20 partidas de 20 retos en menos de 1 s).
- [x] Probado en el emulador (Android 15, 1.5.0), resumen: ganar y perder con tiempo (Difícil, 1 reto); estadísticas con una partida perdida; «Jugar otra vez» conserva el nivel; vibración de 30 ms registrada por `dumpsys`; alto contraste con iconos claros en las barras; rehacer (una pista rehecha no cambia el contador); el reloj sigue al girar. Sin errores de la app en `logcat`.
- [x] El escritorio arranca y sigue vivo a los 45 s sin errores (`tmp/desktop-run-1.5.log`).
- [ ] Sin probar: el tic-tac y el sonido de fallo con audio (el emulador va sin audio); la vibración en un móvil real; los diálogos y el tiempo en escritorio a mano.
- [ ] Pendiente del autor (fase 8): comprobar con los padres que leen bien el texto y el tablero, también con alto contraste.

**Comentarios, decisiones y divergencias**

- Los tres botones de la fila grande usan 19 sp y 4 dp de relleno: a 22 sp «Deshacer» no cabe en un tercio de 360 dp. Con un móvil más estrecho de 320 dp el texto de «Deshacer» ajustaría justo.
- Divergencia con el plan: la dama no tiene un «quinto pico bajo la bola central» entre `L15 11` y `L30 11` con un solo punto, sino dos valles (`19.5 21` y `25.5 21`) y un pico en `22.5 10`.
- Divergencia con el plan: la etiqueta del tiempo no es una tarjeta más de la columna (en vertical no cabía una cuarta tarjeta): va en una fila superior, con el icono de «otra vez» a la derecha.
- `GameState.solved` ya no incluye la partida perdida: es el reto resuelto de verdad. `locked` es «el tablero no se puede jugar» (resuelto, terminada o perdida).
- La altura del aviso bajo los tableros sube de 60 a 64 dp: el texto de dos líneas se cortaba por abajo.
- El campo reservado `outcome` de la 1.0 ya no se ignora: `lost-by-time` es la partida perdida. Un valor que la versión no conoce se ignora, y un guardado con `outcome` sin `timeLimit` o con otro tiempo que el máximo es un error de guardado.
- Un guardado con tiempo máximo exige que el tiempo de todo reto sea menor que su máximo, salvo el del reto perdido, que es justo el máximo.

### Versión 1.6 — Medallas y resaltado

Plan: `tmp/plan-version-1.6.md`. Rama `version-1.6-medallas-resaltado`.

- [x] Paso 0 (20-11-2026): documentos (`GUIA.md` §7 y §10.11, `PLAN.md`, `ARQUITECTURA.md`).
- [x] Paso 1 (20-11-2026): mejor y peor reto en `core` (`Highlights.kt`: `GameSummary.bestChallenge` y `worstChallenge`). 7 tests nuevos (`HighlightsTest`). `./gradlew test`: 0 fallos.
- [x] Paso 2 (20-11-2026): resaltado en el resumen (`SummaryScreen.kt`: `RowMark`, `rowMark`). Borde y fondo con `p.hint` (mejor) y `p.danger` (peor) de la paleta, sin colores nuevos, y la palabra «Mejor reto» / «Peor reto» en `onCard`. 1 test nuevo en `SummaryTest`. `./gradlew test`: 0 fallos. Capturas `tmp/pantalla-resumen.png` y `tmp/claro-resumen.png`; falta ver el alto contraste.
- [x] Paso 3 (20-11-2026): medallas en `core` (`Medals.kt`: `Medal`, `MedalGroup`, `medalsOf`; `Statistics.medals` y `newMedals`; `StatsRecord.forMedals`; `DayDate.epochDay` para las rachas). 17 tests nuevos (`MedalsTest`). `./gradlew test`: 0 fallos.
- [x] Paso 4 (20-11-2026): pantalla «Medallas» (`MedalsScreen.kt`: tarjetas ganadas en dorado, con ✓, y las que faltan apagadas, con –; tres grupos) y botón «Medallas» en Mis partidas. Resumen final con «¡Medallas nuevas!» (`NewMedals`), calculado con `Statistics.medalsEarnedBy(gameId)` (derivado, así sale igual al girar el móvil o reabrir el resumen). Capturas `tmp/medallas*.png`, `tmp/claro-medallas.png`, `tmp/contraste-medallas.png`, `tmp/resumen-medallas.png`. Divergencia con el plan: `newMedals(record)` se sustituyó por `medalsEarnedBy(gameId)`. `./gradlew test`: 0 fallos.
- [x] Paso 5 (20-11-2026): `ama.version` 1.6.0 y documentos (GUIA, PLAN, ARQUITECTURA, TECNOLOGIA). `./gradlew test`: 326 tests en `core`, 198 en `shared`, 0 fallos; `:core:performanceTest` correcto.
- [x] Probado en el emulador (Android 15, 1.6.0, alto contraste): `versionName` 1.6.0; el botón «Medallas» en Mis partidas y la pantalla con 0 de 16 medallas con las partidas de la 1.5 (sin retroactivas). Capturas `tmp/emu-1.6-*.png`.
- [ ] Sin probar a mano: ganar una medalla jugando una partida entera en el emulador o en un móvil, y el resumen con «¡Medallas nuevas!» en pantalla real (se comprobó solo con `DesignShots` y con los tests de `core`).

**Comentarios, decisiones y divergencias (1.6)**

- `newMedals(record)` del plan se sustituyó por `Statistics.medalsEarnedBy(gameId)`: se deriva de los registros, así el resumen muestra lo mismo al girar el móvil o reabrirlo.
- Las marcas del resumen usan los colores `hint` y `danger` de cada paleta, sin colores nuevos.

### Versión 2.1 — Desafío: pruebas a mano

Pruebas de `notas/PRUEBAS.md` (21-11-2026, ramas `version-2.1-desafio` y `version-2.1-correcciones-revision`). Estado de cada prueba según el autor (23-11-2026).

- 2.1.1 (escritorio):
  - [x] Desafío recibido y salir sin jugar.
  - [x] Partida vieja y salir sin cambios.
- 2.1.3 (refactor de `AppState`):
  - [x] Recorrido completo tras el refactor.
  - [x] Ver jugadas y Jugar otra vez.
  - [x] Jugar otra vez con un fallo.
  - [x] Atrás durante la carga.
  - [x] Diálogo de reinicio en partida con tiempo.
  - [x] Reloj en segundo plano (escritorio).
  - [x] Continuar al arrancar.
  - [x] Partida sin terminar abierta y cerrada.
  - [x] Fichero recibido.
  - [x] Migración con `partida.json` de solo lectura (Windows).
  - [x] Giro del teléfono (Android).
  - [x] Diálogos al girar y al cerrar.
- 2.1.4 (segunda revisión de `shared`):
  - [x] Desafiar sin nombre.
  - [ ] Jugar otra vez en el resumen (con un fallo, si se puede provocar).
  - [x] Aviso al cambiar de pantalla.
  - [x] Visor y Jugar otra vez.
  - [x] Diálogo «¿Empezar esta partida otra vez?» con fichero recibido.
  - [x] Comparación y fichero recibido.
  - [ ] Fichero que no se lee (si se puede provocar).
  - [x] Estadísticas y Medallas con aviso.
  - [ ] Girar con guardado fallido (Android; si se puede provocar).
  - [x] Recorrido completo tras la 2.1.4.
  - [x] Estructura de pantallas.
- 2.1.5 (márgenes, iconos y niveles):
  - [x] Pista en el móvil.
  - [x] Iconos apagados.
  - [ ] TalkBack: los iconos y los niveles se leen con su nombre.
  - [x] Apaisado.
  - [x] Resto de pantallas con el margen nuevo.
  - [x] Partida con todas las líneas de las tarjetas.
  - [x] Colores de los niveles.
- 2.1.6 (tercera revisión), todas pendientes:
  - [ ] Abrir con y girar (Android).
  - [ ] Fichero mientras se crea una partida Experto.
  - [ ] Doble toque en «Jugar otra vez» del visor.
  - [ ] Fichero y salida rápida del visor.
  - [ ] Error inesperado al abrir un fichero (si se puede provocar).

## Versiones después de la 1.0

Mejoras de `GUIA.md` §10, agrupadas en versiones en `PLAN.md`. Cada versión tendrá aquí su sección cuando empiece.

| Versión | Contenido | Estado |
|---|---|---|
| 1.1 | Menú, dedicatoria, ajustes, piezas en su sitio, mínimo, estrellas, modo claro y oscuro | Hecha (20-11-2026, 1.1.0, rama `version-1.1-menu-ajustes`); falta el texto definitivo de la dedicatoria |
| 1.2 | Sonido y animaciones, jugadas que faltan | Hecha (20-11-2026, 1.2.0, rama `version-1.2-sonido-animaciones`); audio probado en móvil (23-11-2026). Falta la canción del padre y el audio en Windows |
| 1.3 | Reto del día, compartir resultado, reiniciar reto | Hecha (20-11-2026, 1.3.0, rama `version-1.3-reto-del-dia`); falta compararlo con otra persona por WhatsApp |
| 1.4 | Guardado automático, varias partidas, estadísticas, ver partidas | Hecha (20-11-2026, 1.4.0, rama `version-1.4-varias-partidas`); falta probarla en escritorio a mano y en un móvil real |
| 1.5 | Tiempo y número de retos, aviso de tiempo, accesibilidad, rehacer | Hecha (20-11-2026, 1.5.0, rama `version-1.5-tiempo-accesibilidad`); falta oír el tic-tac y la vibración en un móvil real y la prueba con los padres |
| 1.6 | Medallas y resaltado del mejor y peor reto | Hecha (20-11-2026, 1.6.0, rama `version-1.6-medallas-resaltado`); falta ganar medallas jugando en un móvil real |
| 2.0 | Peones y dificultad (cuatro niveles, Personalizado, peones) | Hecha (20-11-2026, 2.0.0, rama `version-2.0-peones-dificultad`); falta que los padres prueben los niveles (fase 8) |
| 2.1 | Desafío (multijugador sin perfiles) | Hecha (20-11-2026, 2.1.0, rama `version-2.1-desafio`); pruebas a mano en la sección de la 2.1 (abajo) |
| 2.2 | Ayuda y tutorial | Sin empezar |

**Pendientes del autor**

- [x] Dedicatoria configurable (`ama.dedication` en `local.properties`, 2.1.9). Versión 1.1.
- [ ] Canción de la presentación (`shared/src/commonMain/composeResources/files/presentacion.wav`, provisional). Versión 1.2. Se convierte con `ffmpeg` a WAV mono.

**Comentarios, decisiones y divergencias**

- **Correcciones de la 2.1 tras dos revisiones de código (21-11-2026, rama `version-2.1-desafio`).** Hallazgos en `tmp/seg-review/` y `tmp/seg-xreview/`, plan en `tmp/seg-xreview/plan.md`. Cambian `GUIA.md` §8 y §10 (mejoras 11 y 16): un fichero recibido se guarda al llegar; un valor nuevo de `timeLimit` o `outcome` obliga a subir `formatVersion` (en la versión 1 es un error de guardado); las rachas del reto del día cuentan solo si se terminó el día de su fecha (`StatsRecord.dailyOnDay`); «Reto del día» solo abre una partida propia. Código: el replay del historial es lineal (`HistoryTracker`), `claimPlayer` solo escribe en un desafío sin jugar y `GameState` ya no pierde una partida en silencio al guardar. Pendiente por decisión del autor: un `estadisticas.json` que falla al leerse se sobrescribe con el registro siguiente.

> _(hueco libre)_
>
>
>
