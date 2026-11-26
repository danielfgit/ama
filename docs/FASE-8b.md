# Fase 8b — Textos cortados en móviles grandes

Plan general: `PLAN.md`. Estado de todas las fases: `SEGUIMIENTO.md`. Reglas del juego: `GUIA.md`.

## Origen

Hallado el 20-11-2026 al instalar la 2.1.0 en un segundo móvil (WP56, Android 15, pantalla grande): en Ajustes, los botones de dificultad salen cortados («Nor», «Dific», «Expe»). En el emulador y en el Cubot KingKong 9 los botones salen bien. Sin medir todavía la causa: puede ser el tamaño de letra del sistema, la anchura de la pantalla o las densidades de píxeles.

## Tareas

- Revisar todos los textos de botones y tarjetas en los dos móviles, con el tamaño de letra normal y el grande de Android.
- Corregir los botones de dificultad (`DifficultyRow`) con un diseño que no corte el texto. Opciones: dos filas, texto que se ajusta, o iconos representativos con el nombre debajo (por ejemplo, un peón para Fácil, una torre para Normal, un caballo para Difícil y una dama para Experto).
- Comprobar que los demás textos de `Theme.kt` y de las pantallas no cortan en ninguno de los dos móviles.

## Estado

- **Hecho (21-11-2026, `version-2.1-desafio`):** los niveles de Ajustes son botones de color con icono de barras y el nombre debajo (2.1.5). Los márgenes de gestos usan `safeDrawingPadding()`. Probado en el WP56 con el menú, una partida con el reto resuelto y Ajustes, con el tamaño de letra normal.
- **Hecho (23-11-2026):** en el Cubot KingKong 9 con letra 1.3: menú, partida y Ajustes (parte alta) sin textos cortados. Pendiente: el resto de pantallas del Cubot y el WP56 con letra grande.
- **Hecho (23-11-2026), WP56 con letra 1.0, 1.3 y 2.0:** menú, partida, Ajustes, Mis partidas, Medallas y Estadísticas sin textos cortados. Se corrigieron dos fallos que salieron en el WP56 (360x820 dp): la tarjeta «Pistas» salía cortada (ahora «Reto» y su número van en una línea) y «Reiniciar» se cortaba a 2.0 (los botones reducen el texto para caber, `AmaButton`). **Cubot con letra 1.05, 1.3 y 2.0 (23-11-2026):** partida, Ajustes y Mis partidas bien; a 2.0 el texto de ejemplo del nombre se cortaba y ahora encoge para caber. Pendiente: Medallas y Estadísticas en el Cubot y la vista apaisada.
- **Defectos D1 a D6 (23-11-2026):** todos tienen el código hecho. Falta que el autor los vea y los acepte (ver cada uno abajo).
- **Pendiente de esta fase (actualizado 24-11-2026):**
  1. Vista apaisada (D1): no probada.
  2. Medallas y Estadísticas en el Cubot con letra grande: no consta en el registro. El 24-11-2026 se probaron a letra normal (no anotada).
  3. Aviso «Esta partida no cuenta para las medallas» y «Jugar otra vez»: sin probar en el móvil.
  4. Visto bueno del autor a D2 (650 ms), D3 (salto y baile), D4 (brillo) y D5 (sonido real en el móvil).
- **Movido a la fase 8c (D7), cerrado el 24-11-2026:** la extensión `.json` y WhatsApp. Ver `PLAN.md`.

## Defectos nuevos

_Descritos por el autor; cada uno con pantalla, móvil, tamaño de letra y captura si la hay._

### D1. El tablero se encoge cuando las tarjetas crecen

**Hecho (23-11-2026).** Probado en el Cubot KingKong 9 con letra 1.3 y todas las opciones activas: los tableros mantienen su tamaño y las tarjetas caben. Solución: la fila superior (Reto y tarjetas) tiene una altura fija, 1,4 veces el tablero Reto (`TOP_ROW_SCALE`, `GameLayout.kt`), y el tablero Juego se calcula con ella. El panel de tarjetas sigue la letra del sistema hasta 1,0 (`CARDS_MAX_FONT_SCALE`) y, si aun así no cabe, se desplaza. «Pistas» pasa a una línea (etiqueta y valor juntos). Las etiquetas de las tarjetas se reducen para caber en una línea (`TextAutoSize`). Pendiente de ver: vista apaisada.

- **Pantalla:** partida (tablero, tarjetas Reto, Movimientos y Pistas, y botones).
- **Móvil:** pantalla más pequeña que el WP56, o cualquier móvil con letra grande. No indicado por el autor.
- **Tamaño de letra:** grande. Con todas las opciones de número de movimientos activas.
- **Qué pasa:** el texto de las tarjetas salta de línea, las tarjetas crecen y empujan el tablero, que se hace muy pequeño.
- **Captura:** no hay captura del fallo. `tmp/fase-8b-defecto-wp56.png` muestra el WP56 con tamaño de letra normal (1.0) y no reproduce el fallo.
- **Causa probable:** el diseño reparte la altura sobrante entre el tablero y el panel de tarjetas, así que el panel crece y el tablero se queda con lo que sobra.
- **Propuesta del autor:** calcular el tablero a partir de la pantalla, no de lo que sobra. Reservar una altura fija para el panel de tarjetas. Si la letra es muy grande, el panel se recorta o tiene desplazamiento, pero el tablero no se encoge.

### D2. La pieza con pista y el rehacer se mueven demasiado rápido

**Hecho (23-11-2026).** La pieza de la pista y del rehacer se desliza en 650 ms (`SLIDE_ASSISTED_MILLIS`); la jugada normal sigue en 180 ms. `GameState.slowSlide` lo indica a `BoardView` (`slideMillis`). Test en `GameStateTest`. Probado en el Cubot con las animaciones activadas; la captura de pantalla es lenta y no mide el tiempo, así que el autor debe juzgar si 650 ms es adecuado. Deshacer no cambia.

- **Pantalla:** partida (movimiento de la pieza al usar pista o rehacer).
- **Móvil:** No indicado por el autor.
- **Tamaño de letra:** No indicado por el autor.
- **Qué pasa:** la animación dura tan poco que apenas se ve. La pieza parece que se teletransporta.
- **Captura:** no aplica (animación).
- **Causa probable:** No medida. Probablemente la duración de la animación es demasiado corta.
- **Propuesta del autor:** No indicada. Ajustar la duración para que el movimiento se vea con claridad.

### D3. El salto al terminar el reto y la partida es inapreciable

**Hecho (23-11-2026), pendiente de que el autor lo vea.** Al resolver el reto, todas las piezas del tablero Juego saltan una vez (30 % de la casilla, 700 ms) y el tablero crece un 8 % (antes 5 %). Al terminar la partida, las piezas dan una vuelta completa una tras otra y saltan (1,6 s) y el tablero crece un 12 % (antes 10 %). Solo con las animaciones activadas. Código: `Celebration`, `HOP_*`, `DANCE_MILLIS` en `Animations.kt`; `BoardView` (`celebration`). No se pudo medir el movimiento con capturas; hay que verlo en el móvil. Los valores están juntos para ajustarlos.

- **Pantalla:** partida (fin de reto y fin de partida).
- **Móvil:** No indicado por el autor.
- **Tamaño de letra:** No indicado por el autor.
- **Qué pasa:** al terminar el reto, el salto de la pieza casi no se nota. Al terminar la partida, pasa lo mismo.
- **Captura:** no aplica (animación).
- **Causa probable:** No medida.
- **Propuesta del autor:** al terminar la partida, las piezas se dan la vuelta, como si bailaran. Es una idea, no una decisión.

### D4. El brillo es demasiado sutil antes de empezar a jugar

**Hecho (23-11-2026).** Probado en el Cubot. Mientras el reto 1 no tiene jugadas, el tablero Juego tiene un halo dorado ancho y más fuerte (`inviting` en `BoardView`, `INVITE_GLOW_*`). También se ve con las animaciones desactivadas. Después de la primera jugada vuelve al brillo de siempre.

- **Pantalla:** partida, antes de la primera jugada.
- **Móvil:** No indicado por el autor.
- **Tamaño de letra:** No indicado por el autor.
- **Qué pasa:** el brillo que indica dónde pulsar es muy sutil. Los usuarios no sabían dónde pulsar. Después, al jugar, el brillo se entiende bien.
- **Captura:** no aplica.
- **Causa probable:** No medida.
- **Propuesta del autor:** que el brillo sea un poco más visible antes de empezar a jugar. Durante la partida, dejarlo como está.

### D5. El aviso sonoro del tiempo empieza siempre a los 30 s

**Hecho (23-11-2026).** Hoy empezaba a los 15 s (no a los 30 s). Ahora empieza a 1/4 del tiempo del reto, con mínimo de 15 s (`ticStartMillis`, `GameClock.kt`); va de un tic por segundo a cuatro por segundo al llegar a cero. El rojo del tiempo sigue en los últimos 15 s. Regla en `GUIA.md` §10, mejora 10. Probado con tests (`TimeSoundsTest`); el sonido real queda por oír en el móvil.

- **Pantalla:** partida (cuenta atrás con sonido).
- **Móvil:** No indicado por el autor.
- **Tamaño de letra:** No indicado por el autor.
- **Qué pasa:** el sonido empieza cuando quedan 30 s, con independencia del tiempo total disponible.
- **Captura:** no aplica (sonido).
- **Causa probable:** No medida. El umbral de 30 s está fijo en el código.
- **Propuesta del autor:** que el inicio del sonido sea proporcional al tiempo disponible, por ejemplo, un cuarto del tiempo total. Además, la frecuencia debe subir hasta llegar a cero, al final de la cuenta.

### D6. El nombre admite cualquier texto y se escribe tal cual

**Hecho (23-11-2026).** Regla en `GUIA.md` §10, mejora 25. El autor decidió: letras con tildes, ñ y ü; máximo 10; el nombre antiguo se limpia al leerlo. Código: `Settings.filterName` (al escribir) y `Settings.cleanName` (al usar y al leer ficheros, incluidos `player` y `challengeFrom`). El campo muestra la primera letra en mayúscula con una transformación visual, porque cambiar el texto mientras el teclado compone una palabra hace perder letras (visto en el Cubot). Texto de ayuda bajo el campo. Probado en el Cubot.

**Revisión de seguridad (23-11-2026), corregido:** una letra que haría el nombre más largo que 10 ya no se admite (antes borraba la última); el cursor no salta al rechazar un carácter (`nameEdit`, `SettingsScreen.kt`); el nombre descompuesto (A + tilde suelta) se junta (`Settings.nameChars`); `GUIA.md` §8 y §10 dicen lo mismo que el código. **Límite aceptado:** dos nombres que empiezan igual en 10 caracteres quedan iguales (ver `GUIA.md` §10, mejora 25).

- **Pantalla:** Ajustes («Tu nombre»). El nombre sale en el resultado que se comparte, en la línea de la partida y en los desafíos (`challengeFrom`).
- **Móvil:** No aplica (afecta a todos).
- **Tamaño de letra:** No aplica.
- **Qué pasa:** el campo acepta cualquier carácter hasta 20. El nombre viaja dentro de las partidas compartidas, así que es un vector de ataque. Además, un nombre en minúsculas sale en minúsculas.
- **Captura:** no aplica.
- **Causa probable:** la regla actual (`GUIA.md` §10, mejoras 17 y 25) solo fija el máximo de 20 caracteres. No restringe el contenido ni la capitalización. `SettingsScreen.kt` solo corta a `Settings.NAME_MAX`.
- **Propuesta del autor:**
  - Solo letras y números, con un máximo de 10 caracteres. Se rechaza cualquier otro carácter en la entrada, no solo al guardar.
  - La primera letra se pone en mayúscula por defecto.
  - Antes de programarlo, cambiar `GUIA.md` §10 (el documento de reglas manda sobre el código). Los textos de ayuda y «Escriba su nombre o nick» deben decir el nuevo límite.
  - Un nombre guardado con el límite antiguo (20 caracteres o símbolos) debe seguir leyéndose. Decidir si se recorta o se conserva tal cual.
- **Pendiente de decidir por el autor:** si se admiten tildes y la «ñ» (son letras en español, pero «solo letras» no lo dice). Sin esa decisión no se puede escribir la regla exacta.

### D7. La extensión `.json` abre AMA desde WhatsApp

**Movido a la fase 8c (23-11-2026, decisión del autor) y cerrado allí el 24-11-2026:** la partida enviada pasa a la extensión `.ama`. El detalle está en `PLAN.md`, fase 8c.

## Ajuste de medallas

Pedido por el autor (sin fecha). Cambia el metal de varias medallas y una condición. Las reglas están en `GUIA.md` §10, mejora 11; el documento se cambia antes que el código.

- **Grupo «Por partida perfecta»** (antes «Por partida»; cambiado el 24-11-2026, ver abajo): una medalla por nivel, con el metal fijo de ese nivel. Fácil, bronce; Normal, plata; Difícil, oro; Experto, platino (cambiado a platino el 24-11-2026 a petición del autor; antes diamante).
- **Primera partida:** no tiene metal fijo. El metal depende del nivel en que se jugó la primera partida que cuenta para medallas (§5, paquete de nivel). Fácil, bronce; Experto, diamante, con los mismos escalones de arriba.
- **Casi perfecta y Sin pistas:** quitadas el 24-11-2026 (ver abajo). Ya no existen.
- **50 estrellas:** pasa de bronce a plata.
- **100 estrellas:** pasa de plata a oro.
- **Racha de 7 días:** pasa de platino a oro.

Tabla de metales resultante (las medallas por partida van aparte, según el nivel):

| Metal | Medallas |
|---|---|
| Bronce | Por partida perfecta: Fácil |
| Plata | Por partida perfecta: Normal, 10 partidas, 50 estrellas, racha de 3 días |
| Oro | Por partida perfecta: Difícil, 50 partidas, 1 reto de oro, 10 retos de oro, 100 estrellas, racha de 7 días |
| Platino | Por partida perfecta: Experto, 50 retos de oro, 250 estrellas |
| Diamante | 100 retos de oro |

Según nivel de la primera partida: Primera partida (sin metal fijo).

Código afectado: `core/.../Medals.kt`. Hay que cambiar el nombre del grupo a «Por partida perfecta» (en `Medals.kt` y en la pantalla de medallas) y el metal de sus medallas, que pasa de ser fijo a depender del nivel de la partida ganada, y el de «Primera partida», que depende del nivel de la primera partida (`StatsRecord.levelPack`, con el primer nivel ganado para cada medalla), la condición de «Casi perfecta», y los metales de 50 estrellas, 100 estrellas y racha de 7 días. Hay que cambiar también `MedalsTest`. Las descripciones de la pantalla salen de `Medals.kt`. `GUIA.md` §10, mejora 11, ya está cambiada (23-11-2026). **Hecho el código (23-11-2026):** `Medal.tier` es nulo en las medallas que dependen del nivel; `medalTiersOf` calcula el metal (primer nivel ganado); `StatsRecord.level` guarda el nivel (sin él cuenta como Fácil); las pantallas usan `Statistics.medalTiers` y `EarnedMedal`. Probado en el Cubot: la pantalla de medallas. Tests en `MedalsTest` y `MedalsScreenTest`.

**Cambio del 24-11-2026 (decidido por el autor):** «Sin pistas» y «Casi perfecta» se quitan. El grupo «Por partida perfecta» pasa a cuatro medallas, una por nivel (Fácil, Normal, Difícil, Experto), cada una con el metal fijo de su nivel. Una partida cuenta si es de ese nivel, con el mínimo de jugadas en todos los retos y 0 pistas. Quedan 17 medallas. Código: `Medal.PERFECT_EASY` a `PERFECT_EXPERT` (Experto con metal platino), `Medals.kt`, icono de corona en las cuatro (`MedalIcons.kt`). Además en el mismo cambio: las partidas repetidas («Jugar otra vez» con una semilla ya ganada, o un desafío recibido) no dan medallas (`StatsRecord.repeated`); un reto del día solo cuenta con la configuración diaria; las mejores partidas van primero por nivel; y las pantallas Estadísticas y Medallas dicen qué partidas no cuentan. Probado en el Cubot (KingKong 9, 24-11-2026): la pantalla Medallas (17 medallas, las 4 por nivel) y Estadísticas. Sin probar en el móvil: el aviso «Esta partida no cuenta para las medallas» en el resumen, y «Jugar otra vez».

## Listo cuando

Ningún texto de la app se corta en los dos móviles, con el tamaño de letra normal y el grande, y los defectos nuevos están corregidos o aceptados por el autor.
