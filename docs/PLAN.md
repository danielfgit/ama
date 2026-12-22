# AMA — Plan de construcción

Reglas en `GUIA.md`, tecnología en `TECNOLOGIA.md`.
Cada fase termina con algo que se puede probar.
Las fases 1 a 9 forman la versión 1.0. Las mejoras de `GUIA.md` §10 se agrupan en versiones posteriores (apartado "Versiones después de la 1.0", al final).

## Fase 1 — Proyecto base
- Proyecto Gradle KMP con el módulo `shared`. El módulo `core` se crea en la fase 2.
- Hola mundo funcionando en Linux y en el móvil Android.
- **Listo cuando:** `./gradlew :desktopApp:run` abre una ventana y el APK se instala en el móvil.

## Fase 2 — Reglas en `core`
- Modelo: Tablero, Pieza, Casilla.
- Movimientos legales de cada pieza (con bloqueo de las deslizantes y sin capturas).
- **Listo cuando:** los tests de cada pieza en tableros de ejemplo pasan.

## Fase 3 — Solver
- BFS desde una posición hasta el reto: mínimo de jugadas y solución paso a paso.
- Tratar como intercambiables las piezas iguales.
- **Listo cuando:** el ejemplo de `notas/AMA.txt` se resuelve y el mínimo cuadra con una comprobación a mano.

## Fase 4 — Generador de partidas
- Elegir las 5 piezas (respetando los máximos) y el color a partir de una semilla.
- Generar los 7 retos encadenados con dificultad creciente.
- **Listo cuando:** la misma semilla da siempre la misma partida, y todos los retos tienen solución y mínimo dentro de su rango.

## Fase 5 — Guardado y notación
- Serialización JSON de la partida.
- Notación larga de coordenadas (y la algebraica para mostrar).
- **Listo cuando:** guardar y cargar devuelve exactamente la misma partida.

## Fase 5b — Rendimiento de los tests y tecnología de test
- Análisis: tiempo por test, coste de Gradle frente al de los tests, y causa de los 40 s de `GameGeneratorTest`.
- Mejoras hechas: corte de profundidad del BFS y `Board` compacto. Las mismas partidas por semilla. No se hizo la tarea aparte de tests lentos ni compartir partidas entre tests: tras las mejoras la suite tarda unos 1,5 s.
- Migrar de JUnit 4 (llegó con `kotlin-test-junit`, el artefacto por defecto de la plantilla) a JUnit 5 (`kotlin-test-junit5` y `useJUnitPlatform()`).
- **Listo cuando:** hay un informe de tiempos con causas, `./gradlew :core:test` corre con JUnit 5 con el mismo número de tests correctos, y la suite normal es más rápida.

## Fase 5c — Preparación de la fase 6
Cambios de poco coste hoy y de mucho coste después de publicar la v1. El detalle, el orden y el estado están en `revisiones/backend_01/PLAN-PREVIA-FASE-6.md`; los hallazgos, en `revisiones/backend_01/REVISION-PREVIA-FASE-6.md`.
- Documentación al día. Deshacer y pista entran en la v1.
- Proteger las semillas: tipos de pieza en `GeneratorConfig` y `drawPieces`.
- Ayudantes de jugadas (`Board.move(Move)`, `Board.play`) y una sola regla para las jugadas que cuentan.
- Formato de guardado: versión del generador, primer Juego y 7 Retos como texto; el lector acepta campos desconocidos; todo error es `SaveException`.
- `GameSession` en `core` (hecho 19-11-2026): jugar, deshacer, pista, reto resuelto, avanzar y guardar. La interfaz no escribe lógica de juego.
- Build: `jvmTarget` 17 en todos los módulos (hecho), limpieza de `shared` y spike de `shared` → `core`.
- Tests que faltan y limpiezas menores.
- **Hecha (cerrada el 20-11-2026):** los hallazgos abiertos (12, 46 y 47) están resueltos.
- **Listo cuando:** `./gradlew test` pasa, el test dorado de la semilla 1 no cambia y las preguntas abiertas del plan previo tienen respuesta del autor.

## Fase 6 — Pantalla de juego
**Hecha (23-11-2026).** Prueba a mano en varios móviles: el diseño, el tacto y el arrastre funcionan. Lo que queda (tamaños, contraste y marco con los padres) está en la fase 10.

- Dos tableros con piezas vectoriales dibujadas en código (`PieceIcons` en `shared`), no con símbolos Unicode. Los símbolos cambian de aspecto entre sistemas y en Android pueden salir como emoji. Cada pieza es una silueta con un solo relleno, que es el color de la partida, y un contorno azul marino. Las piezas oscuras (`PieceColor.BLACK`) son granate con contorno crema (19-11-2026): el negro se perdía sobre las casillas azul marino.
  - Propuesta (19-11-2026, rama `board-queen-piece`): empezar por la dama con formas simples (corona de cinco puntas, bolas, banda y base). Revisar el resultado en pantalla antes de dibujar las demás.
  - Hecho 19-11-2026: pantalla provisional de tableros (`BoardsScreen` y `BoardView` en `shared`), con la dama en cada tablero. Probada en el emulador, en vertical y apaisado. `GameScreen` la sustituyó en el paso 2 y el botón "Ver tableros" ya no existe: la pantalla de inicio solo tiene "Jugar". `shared` ya depende de `core` en `commonMain`. El tamaño de la pieza es `PIECE_SIZE_FRACTION`.
  - Las demás piezas (rey, torre, alfil, caballo y peón cuando entre en la v1) siguen el mismo estilo. Hecho 19-11-2026: las cinco piezas de la v1 están dibujadas y probadas en el emulador. El peón queda para la mejora 7.
  - Tablero con casillas y marco en Compose, sin imágenes. La imagen `tmp/ama_tablero.png` sirve de guía de diseño, no de base de dibujo.
  - Barra de progreso de los retos en lugar de puntos. Hecha (`ProgressCard`).
- Usa `GameSession` de `core`. `generate`, `restore` y `solve` bloquean el hilo: la interfaz las llama desde `Dispatchers.Default`. Medido en un móvil real (19-11-2026, hallazgo 12): la llamada más lenta tarda unos 150 ms, así que no hace falta pantalla de espera.
- Tocar y tocar, arrastrar, casillas legales resaltadas, contador de movimientos. Se hace en tres pasos:
  1. **Tocar y tocar en el tablero de prueba.** Tocar una pieza del tablero Juego resalta sus destinos (`Board.legalMoves`). Tocar un destino la mueve. Hay contador de movimientos. El tablero Reto no cambia. Sirve para ajustar el resalte y el tamaño de las zonas táctiles. Hecho 19-11-2026 en código (`MoveInput.kt`, `BoardView`, `BoardsScreen`; 7 tests); probado en el KingKong 9. Falta ajustar el resalte con el autor.
  2. **Partida real con `GameSession`.** Un reto generado con semilla sustituye a los tableros de prueba. Entran el mensaje "¡Reto completado!" y deshacer. Hecho 19-11-2026 en código (`GameState`, `GameScreen`, botón "Jugar" con semilla al azar; 7 tests); probado en el emulador. Al girar el móvil se conservaba la semilla, pero no las jugadas. Resuelto en la fase 7: ahora se conservan.
  3. **Devolver la pieza a mano es deshacer** (`GUIA.md` §6 y §8). Se hace en `core`, con tests primero:
     - `GameSession.play`: si la jugada devuelve la pieza desde el destino de la última jugada aplicada hasta su origen, se registra como deshacer (`<`) con el mismo efecto en el contador. Si esa jugada vino de una pista, el contador no cambia.
     - `SavedGame`: rechaza un guardado con una jugada que devuelve a mano la última jugada aplicada.
     - Documentar el cambio en `ARQUITECTURA.md` (formato de guardado).
     - Hecho 20-11-2026 (`isHandReturn` en `SavedGame.kt`, `GameSession.play`; 5 tests). Una pista que hace el camino de vuelta sigue siendo una jugada de pista: no es a mano.
  4. **Arrastrar.** Se hace al final, porque es lo más delicado de ajustar para personas mayores. Debe usar la misma regla del paso 3. Hecho 20-11-2026 (`GameState.onDragStart`/`onDrop`, `BoardView`; 7 tests). Probado en el emulador: mover, devolver (deshacer) y soltar en casilla ilegal. El ajuste fino con los padres va en la fase 10.
  - Panel lateral y encadenado de los 7 retos quedan para la fase 7.
- Mensaje de felicitación al resolver.
- Barra de estado (hallazgo 47): **cambiado el 20-11-2026.** La app es siempre oscura, azul marino con dorado, como `tmp/ama_tablero.png`. Antes era siempre clara; se probaron los dos estilos con capturas y el autor eligió el oscuro. `MainActivity` pide iconos claros en la barra de estado y en la de navegación con `SystemBarStyle.dark`, también con el móvil en modo claro. Sin probar en el Cubot KingKong 9 con el estilo nuevo. El botón para cambiar de modo es la mejora 13 de `GUIA.md`.
- Diseño de la pantalla (20-11-2026, `Theme.kt`, `GameScreen.kt`):
  - Sin títulos "Reto" y "Juego". El Reto se ve apagado con un velo azul marino (`RETO_DIM_ALPHA`). El marco del Juego brilla con una animación lenta y suave (`FRAME_PULSE_MILLIS`, `FRAME_GLOW_ALPHA`). Con el reto resuelto la animación para y el Reto se ve normal.
  - Vertical: el Reto va pequeño arriba con las tarjetas al lado (Reto n / N con barra de progreso, Movimientos, Pistas); el Juego va grande debajo. Apaisado: los dos tableros lado a lado y un panel a la derecha.
  - Botones grandes: Deshacer, Pista y Volver. Con el reto resuelto, "Siguiente" ocupa el sitio de "Pista". Debajo de los tableros hay una zona de mensajes de altura fija: "¡Reto completado!" o el aviso breve de casilla ilegal (1,5 s).
  - Pista y "Siguiente" entran en la fase 6 (solo el botón). El encadenado completo, el guardado y el resumen final siguen en la fase 7.
  - No hay modo debug: la tarjeta "Dificultad" de la imagen se queda fuera.
- **Listo cuando:** se puede jugar un reto completo con el ratón en escritorio y con el dedo en el móvil.

## Fase 7 — Partida completa
**Hecha (23-11-2026).** Prueba a mano en varios móviles: la configuración, el envío y la apertura de partidas funcionan bien. Los padres harán la prueba final en la fase 10.

Se hace en cuatro pasos, con un commit por paso (rama `fase-7-partida-completa`, 20-11-2026):
1. **Resumen.** `GameSummary` en `core` (tests primero): movimientos, mínimo, pistas y tiempo de cada reto, totales y retos sin pistas (`GUIA.md` §7). El mensaje del reto resuelto muestra el mínimo y las pistas. Con la partida terminada, "Resumen" sustituye a "Siguiente" y abre la tabla final. Hecho.
2. **Reloj por reto** (`GUIA.md` §7). Decidido el 20-11-2026: el ciclo de vida de Compose (`ON_START` arranca, `ON_STOP` para), igual en Android y escritorio. `GameState` suma el tiempo antes de cada jugada, así que el reto recibe el tiempo hasta la jugada que lo resuelve. Hecho.
3. **Guardar, cargar y salir con aviso.** Una partida guardada (`GameStore`). La pantalla de entrada ofrece "Continuar" si hay partida guardada, y "Nueva partida". Salir con cambios ("Volver", botón Atrás de Android o cerrar la ventana) pregunta si se guarda. Girar el móvil ya no pierde las jugadas. Hecho.
4. **Enviar y abrir** (`GUIA.md` §8). "Enviar" junto a "Volver": menú Compartir en Android y fichero en escritorio. "Abrir partida" en la pantalla de entrada; en Android también "Abrir con" desde WhatsApp o el correo. Hecho.
- Pista, deshacer y el botón "Siguiente" ya están en la fase 6.
- Probado en el emulador (20-11-2026): partida entera con pistas hasta el resumen, guardar, continuar, girar, botón Atrás, enviar y abrir con el selector de ficheros. Falta probar en escritorio a mano y cargar la partida en otro dispositivo real.
- **Listo cuando:** se juega una partida entera, se guarda, se envía y se carga en otro dispositivo.

## Fase 8 — Seguridad y registro de errores
**Reestructurado el 20-12-2026:** esta fase era la 8c y ahora es la única de la fase 8. Sus ramas y mensajes antiguos siguen llamándose «8c».
Revisión de seguridad antes de entregar la app a los padres. Hay que revisar todo lo que entra desde fuera de la app: el nombre del jugador, los ficheros de partida que se abren (guardado, desafío, compartir) y los textos que se muestran en pantalla. El nombre del jugador (`FASE-8b.md`, D6) ya está cerrado (23-11-2026); queda revisar el resto de entradas. Estado y pendientes: `SEGUIMIENTO.md`.

Además, registro de errores para dar soporte a distancia (**aprobado por el autor el 24-11-2026**; reglas en `GUIA.md` §10.25; rama `fase-8c-registro`, desde `coherencia-medallas`; un commit por paso):
- Interfaz `AppLog` en `commonMain`, con una implementación por plataforma (`FileAppLog`, como `FileTextStore`). Escribe `ama.log` con rotación a `ama.1.log` (dos ficheros de 100, 200, 500 o 1000 KB como máximo, 200 por defecto): en la carpeta privada de la app en Android, y en la carpeta de datos en escritorio.
- Formato compacto: un registro por línea, campos fijos y sin nombres (fecha y hora ISO 8601, nivel, evento, datos). Niveles ERROR (por defecto), INFO (medalla, desafío enviado y recibido) y DEBUG (partida ganada o perdida).
- Registra: el arranque (versión de la app, sistema, dispositivo), los errores de guardado y de lectura de ficheros, y las excepciones no controladas con su traza.
- No registra: el nombre del jugador, el contenido de las partidas ni las jugadas. Tampoco el mensaje de una excepción (solo su clase y su traza), ni nombres de ficheros ni rutas.
- No añade permisos ni cambia el manifiesto.
- Botón «Enviar registro» en Ajustes (desde la fase 8d, en la pantalla avanzada). Se envía como fichero `ama.log` (`GameFiles.sendLog`), no como texto: 400 KB no caben en WhatsApp.
- Pantalla avanzada, con doble toque en el título «Ajustes»: nivel y tamaño del registro, ver y borrar el registro, datos técnicos y restablecer ajustes.
- Sin servicios externos (no Crashlytics ni Sentry): «no servers» (`AGENTS.md`).
- Pasos: 0 documentos, 1 `core` (`LogLevel`, ajustes), 2 `AppLog` y `FileAppLog`, 3 conectar el registro, 4 pantallas, 5 pruebas y cierre (`ama.version` 2.1.7).

Defecto D7 (movido desde la fase 8b el 23-11-2026): la extensión `.json` abre AMA desde WhatsApp. **Cerrado el 24-11-2026** (`ama.version` 2.1.8).
- Causa (comprobada en el WP56 con `adb`): al tocar el adjunto, WhatsApp lanza `VIEW` con un URI `content://com.whatsapp.provider.media/...` y `typ=application/json`. AMA era la única app que aceptaba ese tipo, así que Android la abría sin preguntar, aunque no fuera la predeterminada.
- Solución: la partida enviada se llama `ama-partida.ama` y sigue siendo JSON (`GUIA.md` §8). AMA usa un tipo propio, `application/vnd.zor.ama+json` (`GAME_MIME`): en el intent de Compartir, en `GameFileProvider` (que sobrescribe `getType`, porque la clase base daría `application/octet-stream`) y en los filtros `VIEW` y `SEND`. Un filtro por nombre (`pathPattern`) no sirve: el URI de WhatsApp no lleva el nombre. `checkFile` acepta solo `.ama`. No hace falta compatibilidad con `.json` (sin producción).
- Probado en el WP56: WhatsApp muestra `ama-partida.ama`, entrega `typ=application/vnd.zor.ama+json` y abre AMA; un `ama-partida.json` antiguo ya no lanza ningún intent. Sin permisos nuevos (solo `VIBRATE`).

Hallazgo S1 (revisión de seguridad, 23-11-2026): la ruta `ACTION_SEND` de `MainActivity` leía cualquier `EXTRA_STREAM` con los permisos de AMA. **Cerrado el 24-11-2026.**
- Causa: la actividad está exportada y `receivedFile` no comprobaba el esquema ni la autoridad del URI.
- Solución: `isReadableSource` (`IncomingFile.kt`) acepta solo `content://` que no sea de la autoridad propia (`<applicationId>.files`). `MainActivity.receivedFile` lo aplica a `VIEW` y `SEND`. Prueba: `IncomingFileTest`.

- **Listo cuando:** la revisión no deja ningún hallazgo abierto, o el autor acepta cada uno por escrito.

## Fase 9 — Mejoras estéticas
**Aplazadas el 20-12-2026** hasta después de la seguridad. Agrupa las antiguas fases 8b y 8d. Los documentos antiguos siguen llamándolas «8b» y «8d» (por ejemplo `FASE-8b.md`).

### 9a — Textos cortados en móviles grandes (antes 8b)
Textos cortados en el WP56 (pantalla grande) y revisión de textos en los dos móviles. Detalle, tareas y estado en `FASE-8b.md`.
- **Listo cuando:** ningún texto de la app se corta en los dos móviles, con el tamaño de letra normal y el grande, y los defectos nuevos de `FASE-8b.md` están corregidos o aceptados por el autor.

### 9b — Ajustes con pestañas (antes 8d)
Los ajustes eran una lista larga y costaba encontrar uno (**decidido por el autor el 29-11-2026**; reglas en `GUIA.md` §10.25).
- Tres pestañas con icono: «Partida», «Ayudas» y «Aspecto».
- Cada fila: icono dibujado en código, título corto y línea de ayuda.
- «Enviar registro» pasa a la pantalla avanzada.
- No cambian `Settings` ni el formato de guardado. No hay dependencias nuevas.
- **Listo cuando:** `./gradlew test` pasa y las tres pestañas se ven sin cortes en un móvil de 360 dp, en vertical y apaisado.

### 9c — Escritorio y versión visible (añadido el 20-12-2026; decidido el 21-12-2026)
Reglas en `GUIA.md` §10, mejora 39. Se hace en tres partes, cada una en una rama sobre la anterior (`fase-9-parte-1` a `3`); la versión es la **3.5.1**.
- Parte 1: título con la versión, nombre del instalador, tamaño inicial de la ventana, versión en el menú y tecla Esc.
- Parte 2: barra y teclas de desplazamiento; capturas y pruebas pendientes de 9a y 9b.
- Parte 3: flechas y cursor del tablero; cierre y `ama.version` 3.5.1.
- **Listo cuando:** `./gradlew test` pasa, y el escritorio y el móvil se comportan como dice la mejora 39.

## Fase 10 — Entrega a los padres
**Reestructurado el 20-12-2026** (antes fase 8, «Empaquetado y prueba con los padres»). Los instaladores de demostración, la vista previa y la Release en borrador se adelantaron a GitHub Actions (`PLAN-GITHUB-ACTIONS.md`, pasos 4 y 5). La etiqueta `vX.Y.Z` y la Release son del plan de CI. Aquí queda lo que no se puede delegar:
- APK firmado en local con la clave de los padres (nunca en GitHub).
- MSI en el PC Windows: descartado el 22-12-2026. La entrega no lo incluye.
- Ajustar tamaños, contraste, textos y animación del marco con los padres. Incluye la prueba con los padres que estaba en la fase 6.
- **Versión de la entrega: 3.5.2** (decidido el 22-12-2026; antes, 3.5.0 y 3.5.1). El orden de la entrega está en `PLAN-GITHUB-ACTIONS.md` §9.4.
- **Listo cuando:** ambos pueden instalar y jugar sin ayuda.

## Fase 11 — Plan del TFM
Trabajo de fin de máster sobre AMA. Plan vivo fuera de Git: `notas/PLAN-TFM.md` (git-ignorado). No es un plan de Fundae.
- Decisiones previas, repositorio, CI, publicación, contar la evolución del proyecto, material multimedia y entrega.
- Depende de la fase 10 y de que `develop` se una a `main` después de probar el regalo.
- **Entrega prevista:** 23-02-2027.
- **Listo cuando:** la entrega está enviada y la checklist de `notas/RESUMEN-TFM.md` §10 está completa.

## Fase 12 — Instrucciones para el usuario
- Escribirlas a partir de `GUIA.md`, con capturas, en un lenguaje sencillo y letra grande.

## Versiones después de la 1.0
Cada versión agrupa mejoras de `GUIA.md` §10. El número entre paréntesis es el de la mejora, y no cambia. El orden sale de la tabla "Orden de implementación" de `GUIA.md`. Cada versión se prueba en el emulador y, si hay móvil, en el móvil. El empaquetado (APK y MSI) se hace en la fase 10.

**Versión no es release.** Hasta la primera entrega, cada versión es un hito de organización, no una release: nadie ha instalado una versión intermedia y no hay partidas guardadas por ellas. Se hablará de release cuando la aplicación se entregue a los padres (fase 10) y haya instalaciones y partidas guardadas que proteger. Hoy se prevé llamar 1.0 a esa entrega, pero el número lo decide el autor. Mientras tanto no se etiquetan las versiones en git (la etiqueta móvil `preview` de la demostración no es una versión; ver `PLAN-GITHUB-ACTIONS.md`), no se baja `ama.version` y la compatibilidad de guardados entre hitos intermedios no es prioridad (`GUIA.md` §8 sigue mandando).

La versión de la aplicación (`ama.version`) sube el número menor en cada versión. Al cerrar cada versión se comprueba también que `AGENTS.md` sigue siendo cierto. Antes de cada una se decide el contenido exacto con el autor.

### Versión 1.1 — Menú y ajustes
**Hecha (20-11-2026, `ama.version` 1.1.0, rama `version-1.1-menu-ajustes`).** Falta el texto definitivo de la dedicatoria, que escribe el autor.

Lo visual y sencillo. Es la puerta de entrada de todo lo demás.
- Menú principal (26) con Continuar y Nueva partida, y la dedicatoria (23). "Continuar", "Nueva partida" y "Abrir partida" ya están en la pantalla de entrada desde la fase 7: aquí falta el menú con la dedicatoria y el acceso a los ajustes. Paso 1 hecho (20-11-2026): `MenuScreen` con la dedicatoria (texto provisional) y diseño apaisado. El botón Ajustes llega en el paso 2.
- Paso 2 hecho (20-11-2026): pantalla de ajustes (25) con la opción de piezas en su sitio (15). Ajustes en `ajustes.json`, aparte de las partidas. `GameStore` pasa a llamarse `TextStore`, porque guarda la partida y los ajustes.
- Paso 3 hecho (20-11-2026): mínimo del reto (1) como opción. Va como una línea «Mínimo: N» dentro de la tarjeta Movimientos: una tarjeta propia no cabía en vertical al lado del Reto pequeño (el texto se partía).
- Paso 4 hecho (20-11-2026): estrellas (14), dibujadas en código. En el aviso del reto resuelto y en el resumen.
- Paso 5 hecho (20-11-2026): modo claro y oscuro (13). Paleta `Dia`, opción «Modo claro» y los iconos de las barras de Android siguen el modo.
- Paso 6 hecho (20-11-2026): versión 1.1.0 y pruebas en el emulador.
- Pantalla de ajustes (25), construida con su primera opción: piezas en su sitio (15), desactivada por defecto.
- Mínimo del reto (1), como opción de ajustes desactivada por defecto.
- Estrellas por reto (14).
- Modo claro y oscuro (13), segunda opción de ajustes.
- **Listo cuando:** el menú y los ajustes funcionan y las opciones se guardan en un fichero aparte de las partidas.

### Versión 1.2 — Sonido, animaciones y ayuda de juego
**Hecha (20-11-2026, `ama.version` 1.2.0, rama `version-1.2-sonido-animaciones`).** El audio está probado en dispositivos reales (23-11-2026, el autor: «audio ok»). Falta la canción definitiva del padre. Rama `version-1.2-sonido-animaciones`, desde `version-1.1-menu-ajustes`. Los sonidos se generan en código; la canción de la presentación es provisional hasta que el autor dé la definitiva.
- Sonido y animaciones (9): sonidos de jugada, casilla ilegal, reto resuelto, reto con 3 estrellas y partida terminada; canción en bucle en la presentación; pieza que se desliza y animaciones de arranque, reto y final. El sonido necesita código por plataforma: una interfaz `SoundPlayer` en `commonMain` con una implementación por plataforma, pasada a `App` (como `GameFiles` y `TextStore`).
- Ajustes: Sonido y Animaciones (activadas) y Jugadas que faltan (desactivada).
- Jugadas que faltan (19), opción de ajustes.
- **Listo cuando:** el sonido y las animaciones funcionan en Android y escritorio, y hay opción para desactivarlos.

### Versión 1.3 — Jugar con otra persona
**Hecha (20-11-2026, `ama.version` 1.3.0, rama `version-1.3-reto-del-dia`).** Falta comparar el reto del día con otra persona por WhatsApp. Rama desde `main`. Un commit por paso. Plan detallado: `tmp/plan-versiones-1.3-1.5.md`. Decidido el 20-11-2026: el reto del día son siempre 7 retos y sin tiempo; reiniciar pide confirmación; el resultado lleva el nombre del jugador (opción nueva de ajustes).
- Paso 1: reiniciar el reto (18) en `core`: evento `!`, `GameSession.restart()`.
- Paso 2: reiniciar en la interfaz, con confirmación (`Dialogs.kt`) y botón en la fila pequeña.
- Paso 3: semilla del día en `core` (16): `DailyChallenge`.
- Paso 4: botón «Reto del día» en el menú.
- Paso 5: compartir el resultado como texto (17), con las estrellas y el nombre del jugador. Opción «Tu nombre».
- Paso 6: versión 1.3.0 y pruebas en el emulador.
- **Listo cuando:** dos personas juegan el mismo reto del día y comparan el resultado por WhatsApp.

### Versión 1.4 — Varias partidas
**Hecha (20-11-2026, `ama.version` 1.4.0, rama `version-1.4-varias-partidas`).** Falta probar en escritorio a mano y en un móvil real. Rama `version-1.4-varias-partidas`, desde el último commit de la 1.3. Un commit por paso. Plan detallado: `tmp/plan-versiones-1.3-1.5.md`. Decidido el 20-11-2026: se quitan la pregunta al salir y el aviso de reemplazar; «Mis partidas» es una pantalla propia con la lista, sin buscar ficheros; borrar con confirmación y estadísticas aparte; visor jugada a jugada y «Jugar otra vez» en cuatro sitios; mejor total = menos jugadas de más.
- Paso 1: biblioteca de partidas y guardado automático (24).
- Paso 2: pantalla «Mis partidas» (3), con borrar, enviar y abrir un fichero.
- Paso 3: estadísticas (21).
- Paso 4: ver partidas (4): visor jugada a jugada.
- Paso 5: «Jugar otra vez» en cuatro sitios.
- Paso 6: versión 1.4.0 y pruebas en el emulador.
- **Listo cuando:** se cierra la aplicación sin aviso y la partida se recupera.

### Versión 1.5 — Tiempo y accesibilidad
**Hecha (20-11-2026, `ama.version` 1.5.0, rama `version-1.5-tiempo-accesibilidad`).** Falta oír el tic-tac en un dispositivo real y que los padres lean el texto y el tablero (fase 10). Rama `version-1.5-tiempo-accesibilidad`, desde el último commit de la 1.4. Un commit por paso. Plan detallado: `tmp/plan-versiones-1.3-1.5.md`. Decidido el 20-11-2026: sin tamaño de texto ni de tablero (ya se ven bien); vibración activada y alto contraste desactivado; rehacer solo justo después de deshacer (`>`); la dama gana el quinto pico.
- Paso 1: número de retos y tiempo máximo en `core` (2): `GeneratorConfig.forChallenges`, `TimeLimit`, campos `timeLimit` y `outcome` del guardado, estado perdida por tiempo.
- Paso 2: el tiempo en la interfaz: ajustes, etiqueta del tiempo, partida perdida y estadísticas.
- Paso 3: aviso de tiempo (10): sonidos `TICK` y `TIME_UP`.
- Paso 4: accesibilidad (20): alto contraste, vibración, y el quinto pico de la dama.
- Paso 5: rehacer (22).
- Paso 6: versión 1.5.0 y pruebas en el emulador.
- **Listo cuando:** una partida con tiempo activado se puede perder y ganar, y los padres leen bien el texto y el tablero (esto último se comprueba en la fase 10).

### Versión 1.6 — Medallas y resaltado
**Hecha (20-11-2026, `ama.version` 1.6.0, rama `version-1.6-medallas-resaltado`).** Falta jugar partidas reales hasta ganar medallas en un móvil.

Rama `version-1.6-medallas-resaltado`, desde el último commit de la 1.5. Un commit por paso. Plan detallado: `tmp/plan-version-1.6.md`. Decidido el 20-11-2026: medallas por partida, acumuladas y del reto del día, sin retroactivas y derivadas de las estadísticas; pantalla propia en Mis partidas; el resaltado marca la mejor y la peor fila del resumen.
- Medallas (11), reglas completas en `GUIA.md` §10.11: por partida perfecta, una por nivel («Fácil», «Normal», «Difícil», «Experto»; cambiado el 24-11-2026, ver `FASE-8b.md`), acumuladas (partidas 1/10/50, retos de oro 1/10/50/100, estrellas 50/100/250) y del reto del día (completado, rachas de 3 y 7 días). Sin medalla propia por reto. Derivadas de `estadisticas.json`, sin retroactivas (campo `forMedals`), sin medallas por partidas perdidas.
- Mejor y peor reto en el resumen (`GUIA.md` §7): se marcan dos filas con las palabras «Mejor» y «Peor», por jugadas de más y pistas. No se marca una jugada suelta, porque el solver da muchos empates.
- Paso 0: documentos (`GUIA.md` §7 y §10.11).
- Paso 1: mejor y peor reto en `core` (`Highlights.kt`).
- Paso 2: resaltado en el resumen.
- Paso 3: medallas en `core` (`Medals.kt`, campo `forMedals`).
- Paso 4: pantalla «Medallas» y medallas nuevas en el resumen.
- Paso 5: versión 1.6.0 y pruebas en el emulador.
- **Listo cuando:** una persona se ve recompensada.

### Versión 2.0 — Peones y dificultad
**Hecha (20-11-2026, `ama.version` 2.0.0, rama `version-2.0-peones-dificultad`).** Probada en el emulador: ajustes (cuatro niveles, Personalizado, Peones), partida Difícil de 10 retos con peones y tiempo, pistas y reto del día en Difícil. Falta arrancar el escritorio a mano, jugar en un móvil real y que los padres prueben los niveles (fase 10). La sonda de niveles está en `tmp/informes/sonda-niveles-2.0.txt`: Experto con peones da p99 de 7 intentos, y el límite de la prueba se subió de 5 a 10 solo con peones (unos 10 ms por partida). En el paso 2 se partió «Reto 1 / 10» en dos líneas (`ProgressCard`), porque no cabía.

Rama `version-2.0-peones-dificultad`, desde el último commit de la 1.6 (`cecbe05`). Un commit por paso. Plan detallado: `~/.claude/plans/haz-el-plan-para-parsed-kernighan.md`. Decidido el 20-11-2026: dificultad como paquete (Fácil, Normal, Difícil, Experto; mejora 28) con «Personalizado»; peones como opción de ajustes desactivada; el reto del día pasa a Difícil. Los niveles se miden con una sonda antes de darlos por buenos: si sale distinto de la simulación, se pregunta al autor.
- Paso 0: documentos (`GUIA.md`, `PLAN.md`, `ARQUITECTURA.md`).
- Paso 1: niveles en `core` (`Difficulty`, `GeneratorConfig.forLevel`, ajustes y migración) y sonda de rendimiento.
- Paso 2: niveles en la interfaz (ajustes, nivel a la vista).
- Paso 3: reto del día en Difícil.
- Paso 4: peón en `core` (movimiento, sorteo, guardado, notación).
- Paso 5: peón en la interfaz (dibujo y opción «Peones»).
- Paso 6: versión 2.0.0 y pruebas en el emulador y en escritorio.
- **Listo cuando:** se juega en cada nivel y con peones, y el reto del día es Difícil.
- Negras: el sorteo es justo (50/50 en 200 000 semillas). El autor lo prueba mejor antes de decidir si se cambia el granate o se añade una opción de color.

### Versión 2.1 — Desafío (multijugador sin perfiles)
**Hecha (20-11-2026, `ama.version` 2.1.0, rama `version-2.1-desafio`).** Probada en el emulador con una sola cuenta: nombre en ajustes, partida de 1 reto, «Desafiar» desde Mis partidas (el selector de Android abre AMA, que es el único destino del emulador), el desafío recibido dice «Desafío de Maica», terminarlo y «Comparar» con la partida original. Falta enviar un desafío entre dos dispositivos reales por WhatsApp y probar el escritorio a mano. Con dos partidas del mismo nombre, la tabla muestra el mismo nombre en las dos columnas. El 21-11-2026 dos revisiones de código llevaron a correcciones en la misma rama (guardado, sesión, rachas del reto del día): ver `SEGUIMIENTO.md`.

Rama `version-2.1-desafio`, desde el último commit de la 2.0. Multijugador (5) como desafío entre dos personas, con la opción «Tu nombre». Sin perfiles.
- Paso 0: documentos (§10.5 y §8 de `GUIA.md`).
- Paso 1: `core`: campos `player` y `challengeFrom`, `SavedGame.asChallenge`, `Comparison`.
- Paso 2: «Desafiar» en el resumen y en Mis partidas.
- Paso 3: «Comparar» y `ComparisonScreen`.
- Paso 4: versión 2.1.0 y pruebas en el emulador.
- **Listo cuando:** dos personas se desafían por WhatsApp y comparan reto a reto.

### Versión 2.2 — Ayuda y tutorial
- Ayuda y acerca de (27), con el botón Ayuda en el menú.
- Tutorial o modo demo (8). Se hace cuando la interfaz ya no cambia mucho.
- **Listo cuando:** una persona nueva aprende a jugar sin ayuda.

### Versiones 3.x — Tableros grandes, jugabilidad y sorpresas
La 3.0, la 3.1 y la 3.2 están hechas (29-11-2026); la 3.2.1 a la 3.2.4 también (30-11-2026), y la 3.2.5 también (30-11-2026); la 3.2.6 está hecha en el código (1-12-2026). El detalle y los pasos están en `PLAN-VERSIONES-3.md`. El estado, en `SEGUIMIENTO.md`.
- 3.0 tableros grandes (29), 3.1 jugabilidad (30, 31), 3.2 viaje con premios (32), 3.2.1 correcciones de las revisiones, 3.2.2 desbloqueos (32), 3.2.3 temas de lujo (32), 3.2.4 primeros pasos (8, adelantada), 3.2.5 correcciones de la revisión del 30-11-2026, 3.2.6 correcciones de la revisión de `develop` contra `main`, 3.3 sorpresas (33, 34, 35), 3.4 ayuda y tutorial (antes 2.2).
