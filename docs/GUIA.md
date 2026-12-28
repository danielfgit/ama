# AMA — Ajedrez Maestro y Aprendiz · Reglas del juego

Juego de puzles de ajedrez en un tablero pequeño (3x3 o 4x4).
Este documento es la fuente de verdad de las **reglas**. De aquí salen los tests del `core` y, al final, las instrucciones para el usuario.

## Índice
- **Reglas básicas:** §1 Tablero · §2 Piezas · §3 Movimientos · §4 Retos · §5 Generación de retos · §6 Interacción · §7 Puntuación · §8 Guardar y salir · §9 Notación
- **Mejoras (§10).** La mejora N está en el apartado 10.N: 10.1 Mínimo de jugadas del reto · 10.2 Tiempo máximo y número de retos · 10.3 Varias partidas («Mis partidas») · 10.4 Ver y repetir partidas · 10.5 Desafío entre dos personas · 10.6 Piezas vectoriales · 10.7 Peones · 10.8 Tutorial y primeros pasos · 10.9 Sonido y animaciones · 10.10 Sonidos del tiempo · 10.11 Medallas · 10.12 Número reservado · 10.13 Modo claro · 10.14 Estrellas por reto · 10.15 Marcar las piezas en su sitio · 10.16 Reto del día · 10.17 Compartir el resultado · 10.18 Reiniciar el reto · 10.19 Jugadas que faltan · 10.20 Accesibilidad · 10.21 Estadísticas · 10.22 Rehacer · 10.23 Dedicatoria · 10.24 Guardado automático · 10.25 Pantalla de ajustes · 10.26 Menú principal · 10.27 Ayuda y acerca de · 10.28 Dificultad · 10.29 Tableros grandes · 10.30 Reto a ciegas · 10.31 Pista suave · 10.32 Viaje con premios · 10.33 Rincón secreto y carta · 10.34 Puzle deslizante · 10.35 Sorpresa en fechas · 10.36 Piezas rivales · 10.37 Vídeo en el Rincón secreto · 10.38 Imagen personal · 10.39 Escritorio y versión visible
- **Pendiente:** §11 Pendiente de confirmar

## 1. Tablero
- Dos tamaños, siempre cuadrados (mejora 29, §10): **3x3** (por defecto; columnas a–c, filas 1–3) y **4x4** (columnas a–d, filas 1–4). `a1` abajo a la izquierda.
- En 4x4 puede haber **agujeros** (mejora 29): casillas que no existen en el tablero.
- Dos tableros en pantalla: **Reto** (fijo, solo se mira) y **Juego** (interactivo).

<img src="img/capturas/partida-3x3.jpg" alt="Partida en un tablero de 3x3: arriba el Reto, abajo el Juego, con una torre elegida, sus casillas posibles y las piezas en su sitio marcadas en verde" height="420">

*Arriba, el Reto. Abajo, el Juego.*

## 2. Piezas
- Piezas posibles: Rey (R), Dama (D), Torre (T), Alfil (A), Caballo (C). **Sin peones por defecto.** El peón (P) es opcional: entra en el sorteo solo con la opción «Peones» de los ajustes (mejora 7, §10).
- Máximo por tipo: 1 rey, 1 dama, 2 torres, 2 alfiles, 2 caballos y, con la opción «Peones», 2 peones.
- Cada partida usa **5 piezas elegidas al azar** y **las mismas durante todos los retos**. En 3x3 se puede elegir jugar con **6 piezas** (mejora 29, §10). En 4x4 siempre son 5.
- **Cómo se eligen las piezas:** se forman todos los conjuntos con ese número de piezas que respetan los máximos por tipo. Se sortea uno, y todos tienen la misma probabilidad. Este sorteo forma parte de la versión del generador (§8). Un conjunto se nombra con las letras de §9 (R, D, T, A, C), por ejemplo `RDTCC`: rey, dama, torre y 2 caballos.

  | Piezas | Conjuntos sin peones | Con peones | Conjuntos que no entran en Difícil y Experto |
  |---|---|---|---|
  | 5, en 3x3 | 22 | 70 | `DTTAA` y `RTTAA` (mejora 28) |
  | 6, solo en 3x3 | 13 | 61 | ninguno |
  | 5, en 4x4 | 22 | 70 | `DTTAA`, `RTTAA`, `RDTCC`, `RDTAC` y `RDTTC` (mejoras 28 y 29) |
- Todas las piezas son del mismo color. El color se elige al azar por partida (solo estético) y más adelante será configurable por jugador.

## 3. Movimientos
- Movimiento oficial de cada pieza (rey 1 casilla, dama/torre/alfil deslizan, caballo salta en L). El peón (mejora 7) se mueve una casilla en vertical, adelante o atrás.
- Las piezas deslizantes no pueden saltar sobre otras. El caballo sí.
- Un **agujero** (solo en 4x4, mejora 29) no es una casilla: ninguna pieza puede parar en él. Las piezas deslizantes no lo cruzan. El caballo salta por encima.
- **No hay capturas**: no se puede mover a una casilla ocupada.
- No existen jaque, turnos ni "rey en peligro".
- El jugador mueve una pieza cada vez. Cada movimiento suma 1.

## 4. Retos
- Un reto es una disposición de las piezas de la partida en el tablero.
- Objetivo: dejar el tablero de Juego igual que el de Reto. Dos torres (o dos alfiles/caballos) son intercambiables.
- El jugador intenta hacerlo con el menor número de movimientos.
- Al conseguirlo: se anuncia, se felicita, se suman sus movimientos al total y se enseña cuántos eran el mínimo.
- **La partida solo avanza al resolver el reto.** No se puede saltar ni abandonar. Si el jugador se atasca, puede pedir una pista (ver apartado 6).
- **Encadenado:** el Juego del reto siguiente empieza donde terminó el anterior, que es igual al Reto resuelto. El nuevo Reto es otra disposición de las mismas piezas y no repite ningún Reto anterior de la partida ni el primer Juego. Así la partida nunca vuelve a la posición con la que empezó.
- **Primer Juego:** en el reto 1 no hay un reto anterior. El Juego empieza con las piezas en casillas al azar (sin agujeros). **Se descarta si alguna pieza no podría moverse en toda la partida.** Es el caso de una pieza sin ningún movimiento en el tablero vacío (sin las otras piezas, con sus agujeros). Es también el caso de un grupo de piezas que se bloquean entre sí: una pieza queda bloqueada para siempre si la primera casilla de cada uno de sus movimientos está ocupada por otra pieza también bloqueada para siempre (decidido el 1-12-2026, versión 3.2.6). Se sortea otro.
  - En 3x3 el único caso es un caballo en `b2` (el centro). En 4x4 sin agujeros no hay ningún caso.
  - Basta con comprobarlo en el primer Juego. Todos los movimientos se pueden deshacer: si desde una casilla no sale ningún movimiento, tampoco llega ninguno. Ningún Reto pone una pieza ahí.
  - Por la misma razón, en 3x3 el caballo solo recorre las 8 casillas del borde. Y un alfil nunca cambia de color de casilla. Sin agujeros no hacen falta más reglas: el Reto siempre es alcanzable (§5). Con agujeros, dos piezas pueden bloquearse entre sí (por ejemplo, dos peones en `b1` y `b2` con un agujero en `b3`): por eso existe el descarte de grupos.
- La partida son **7 retos** (configurable en una mejora). En 4x4 el número de retos lo fija el nivel: 7 en Fácil y Normal, 10 en Difícil y Experto (mejora 29).

## 5. Generación de retos
Diagrama: [generar una partida](https://danielfgit.github.io/ama/arquitectura/#/view/generar/).

- Las reglas de este apartado valen para los dos tamaños, con 5 y con 6 piezas. Los rangos de mínimo de jugadas son los mismos.
- **Orden del sorteo:** piezas, color, agujeros (si los hay), primer Juego y retos. Las piezas, el color y los agujeros no se vuelven a sortear cuando se descarta un intento. Sin agujeros no se sortea nada para ellos, así que una partida de 3x3 con 5 piezas no cambia.
- **Mínimo de jugadas:** el menor número de movimientos para dejar el Juego igual que el Reto. Es la **dificultad** del reto: un reto de 6 jugadas es más difícil que uno de 3. No hay otra medida de dificultad.
- Cada reto se comprueba con un BFS: tiene solución y se conoce el mínimo de jugadas.
- **Cómo se calcula el mínimo:** el BFS ordena por niveles los tableros alcanzables desde el Juego. El nivel 0 es el Juego. El nivel 1 son los tableros a 1 movimiento, el nivel 2 los tableros nuevos a 2 movimientos, y así sucesivamente. El nivel de un tablero es su mínimo de jugadas.
- **Cómo se elige el Reto:** el Reto es siempre un tablero alcanzable desde el Juego, así que siempre tiene solución. Se elige en dos pasos:
  1. Se sortea el mínimo de jugadas entre los valores del rango posible que tienen al menos un tablero libre (un tablero que no se ha usado antes en la partida). Cada uno de esos valores sale con la misma probabilidad. Si ningún valor tiene tablero libre, se descarta **todo el intento**: el primer Juego y los retos ya sorteados. Después se sortea un intento nuevo desde el primer Juego. Las piezas y el color no se vuelven a sortear. El intento nuevo sigue usando el mismo generador aleatorio de la semilla, sin reiniciarlo, así que no repite el intento descartado y la partida sigue siendo determinista. Tras 1000 intentos descartados, la semilla no sirve y la generación falla.
  2. Se sortea un tablero de ese nivel.
- Hay retos cortos: **algunas piezas pueden empezar ya en su sitio**. El Juego nunca empieza igual que el Reto, así que el mínimo es de **1 jugada o más**.
- Dificultad creciente: el mínimo de jugadas sube a lo largo de la partida. Valores iniciales, configurables:

  | Reto | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
  |---|---|---|---|---|---|---|---|
  | Mínimo de jugadas | 2–3 | 2–4 | 3–5 | 4–6 | 4–7 | 5–8 | 6–9 |

- **Otro número de retos** (mejora 2 de §10; decidido el 19-11-2026). El rango del reto *n* sale de una fórmula que reproduce la tabla anterior:
  - Máximo: *n* + 2, sin pasar de 10.
  - Ancho: 1 + ⌊(*n* + 1) / 3⌋, sin pasar de 3.
  - Mínimo: máximo − ancho, nunca menos de 2.

  | Reto | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 en adelante |
  |---|---|---|---|---|---|---|---|---|---|
  | Mínimo de jugadas | 2–3 | 2–4 | 3–5 | 4–6 | 4–7 | 5–8 | 6–9 | 7–10 | 7–10 |

  Con 7 retos la partida no cambia. Con menos, se usan los primeros rangos. Con más, la dificultad se queda en 7–10: casi todos los tableros tienen como máximo 9 a 12 jugadas hasta el más lejano (medido el 19-11-2026 con 660 tableros; ninguno pasó de 13), así que un rango más alto haría fallar muchos sorteos. El máximo es 20 retos.

- **Niveles de dificultad** (mejora 28, §10; decidido el 20-11-2026). La tabla de arriba es el nivel *Fácil*. Con el nivel *k* (Fácil 0, Normal 1, Difícil 2, Experto 3) la fórmula de otro número de retos se cambia así: máximo = mín(*n* + 2 + 2*k*, 10 + *k*); ancho y mínimo como antes. Con *k* = 0 da la tabla de arriba, así que las partidas de Fácil no cambian.

  | Nivel | Reto 1 | 2 | 3 | 4 | 5 | 6 | 7 |
  |---|---|---|---|---|---|---|---|
  | Fácil | 2–3 | 2–4 | 3–5 | 4–6 | 4–7 | 5–8 | 6–9 |
  | Normal | 4–5 | 4–6 | 5–7 | 6–8 | 6–9 | 7–10 | 8–11 |
  | Difícil | 6–7 | 6–8 | 7–9 | 8–10 | 8–11 | 9–12 | 9–12 |
  | Experto | 8–9 | 8–10 | 9–11 | 10–12 | 10–13 | 10–13 | 10–13 |

- **El mínimo nunca baja:** los rangos se solapan. El rango posible de un reto es su rango de la tabla, sin los valores menores que el mínimo del reto anterior. Nunca queda vacío, porque el máximo de cada rango nunca baja. Ejemplo de una partida:

  | Reto | Rango de la tabla | Rango posible | Mínimo que sale |
  |---|---|---|---|
  | 1 | 2–3 | 2–3 | 3 |
  | 2 | 2–4 | 3–4 | 3 |
  | 3 | 3–5 | 3–5 | 5 |
  | 4 | 4–6 | 5–6 | 5 |
  | 5 | 4–7 | 5–7 | 7 |
  | 6 | 5–8 | 7–8 | 7 |
  | 7 | 6–9 | 7–9 | 8 |

  Los valores de la tabla se ajustarán tras generar muestras reales. Con 5 o 6 piezas en 9 casillas el espacio es pequeño, así que el BFS es instantáneo. En 4x4 es mucho mayor: crear una partida debe tardar menos de 2 s en el móvil (mejora 29).
- Toda la partida es **determinista a partir de una semilla** (piezas, color, primer Juego y todos los retos). Los movimientos del jugador no influyen, porque el Juego siempre acaba igual que el Reto. Con la semilla se resuelven el multijugador y el envío de partidas.

## 6. Interacción
- Tocar una pieza resalta sus casillas legales. Tocar un destino la mueve. También se puede arrastrar.
- Casillas ilegales: no pasa nada y se muestra un aviso breve.
- **Soltar una pieza encima de otra** (decidido el 1-12-2026, versión 3.4). Si el jugador arrastra una pieza y la suelta en una casilla ocupada, el aviso breve dice «Las piezas no se comen. Elija una casilla libre.» (§3: no hay capturas). Tocar otra pieza con una pieza elegida no cambia: si esa pieza se puede mover, pasa a ser la elegida; si no, el aviso dice «Esa casilla no vale».
- **Deshacer** (alcance inicial): restaura la posición anterior. Queda constancia en el historial: deshacer es un evento propio, no borra ni marca la jugada anterior. Si la jugada deshecha es del jugador, **resta** 1 al contador. Si la jugada deshecha vino de una pista, el contador **no cambia** (pedir la pista y deshacerla cuesta 1).
- **Devolver la pieza a mano es deshacer** (alcance inicial). Si el jugador mueve la misma pieza desde la casilla de destino de la última jugada aplicada hasta su casilla de origen, esa jugada cuenta como deshacer: se registra como deshacer y tiene el mismo efecto en el contador. Así, quien no usa el botón Deshacer no paga más. Ejemplo: `a1-c2` y después `c2-a1` deja el contador como estaba. Si la última jugada aplicada vino de una pista, devolverla a mano no cambia el contador, igual que el botón.
- **Rehacer** (mejora 22, §10; decidido el 20-11-2026): vuelve a aplicar la última jugada deshecha. Es un evento propio del historial (`>`). Solo se puede justo después de deshacer: una jugada, una pista o un reinicio nuevos lo anulan, y también la anulan los reinicios (tras reiniciar no hay nada que rehacer). «Mirar» (`?`) y la pista suave (`~`) no lo anulan, porque no cambian el tablero (mejoras 30 y 31). Varios deshacer seguidos se rehacen de uno en uno, la última deshecha primero. Contador: rehacer una jugada del jugador **suma** 1; rehacer una pista **no cambia** el contador (ni el de pistas), igual que deshacerla. Devolver a mano la pieza de una jugada rehecha es deshacer, como con cualquier última jugada aplicada.
- **Con el reto resuelto** (esperando "Siguiente"), la partida terminada o la partida perdida por tiempo no se puede jugar, deshacer, rehacer, reiniciar ni pedir pista. Solo queda pulsar "Siguiente", si hay más retos, o pulsar el aviso de partida terminada o perdida para abrir el resumen.
- **Pista** (alcance inicial): el juego hace la siguiente jugada de una solución con el mínimo de jugadas desde el Juego actual (el BFS ya la calcula). Esa jugada suma 1 al contador, como una jugada normal. Si el jugador pide pistas seguidas, el reto se resuelve paso a paso.
- **La pista es determinista:** si hay varias jugadas óptimas, se elige siempre la misma. Es la primera que encuentra el BFS, que recorre las jugadas en un orden fijo. Desde el mismo tablero y con el mismo Reto, la pista es siempre la misma, en cualquier dispositivo.
- **Contador de pistas** (alcance inicial): el juego cuenta aparte las pistas usadas y lo muestra. Deshacer una jugada de pista no lo cambia. Así, un reto resuelto con pistas se distingue de uno resuelto sin ayuda.
- **Pista suave** (mejora 31, §10): con esa opción, «Pista» primero señala la pieza y no mueve nada. Es un evento propio del historial (`~`).
- **Mirar** (mejora 30, §10): solo en una partida a ciegas. Enseña el Reto y suma 1 jugada. Es un evento propio del historial (`?`).
- **Contador e historial:** el contador de jugadas ya no coincide con el número de jugadas que siguen aplicadas. Cada jugada del historial indica si vino de una pista, y el contador y el de pistas se calculan a partir del historial, así que nunca lo contradicen.

## 7. Puntuación
- Total = suma de movimientos de todos los retos (menos es mejor). Se guarda también el mínimo posible de cada reto.
- **Resumen con pistas aparte** (alcance inicial). Cada jugada de pista suma 1, como una jugada normal. Por eso el total no distingue la ayuda: resolver un reto solo con pistas da justo el mínimo. El resumen de cada reto y el resumen final muestran también las pistas usadas. El resumen final indica cuántos retos se resolvieron sin ninguna pista.
- **Estrellas por reto** (mejora 14, §10).
- **Mejor y peor reto** (decidido el 20-11-2026, versión 1.6). La tabla del resumen marca una fila como «Mejor» y otra como «Peor». Se ordenan los retos resueltos por jugadas de más (movimientos − mínimo) y, a igual valor, por pistas. Mejor = el menor; peor = el mayor; empate: el primero. No se marca nada con menos de 2 retos resueltos, si todos valen lo mismo o si la partida se perdió por tiempo. La marca lleva la palabra, además del color. No se marca una jugada suelta: con el solver cada jugada cambia la distancia al reto en +1, 0 o −1 y habría muchos empates. **Hecho** en la versión 1.6 (`Highlights.kt`): borde y fondo de color con las palabras «Mejor reto» y «Peor reto».
- Se registra el tiempo por reto aunque no haya límite.
- **Cuándo corre el reloj:** solo con el reto en juego y la aplicación visible en pantalla. Se para con el reto resuelto, con la partida terminada, con la aplicación en segundo plano o cerrada y mientras se ve la explicación de primeros pasos (§10, mejora 8). Al cargar una partida guardada, el reloj sigue desde el tiempo guardado.

## 8. Guardar y salir
- **Guardado automático** (versión 1.4, mejora 24, §10): la aplicación guarda sola cada partida. No hay botón «Guardar» ni pregunta al salir. Las partidas guardadas están en «Mis partidas» (mejora 3, §10).
- Una partida guardada contiene:
  - la **semilla** y la **versión del generador** con que se creó,
  - los **rangos** de mínimo de jugadas de cada reto (su número es el número de retos),
  - el **color** de las piezas,
  - el **tamaño del tablero** (campo `size`, con el valor `"4x4"`; sin él, 3x3. El campo `board` ya es el tablero de Juego) y los **agujeros** (campo `holes`, por ejemplo `"b2 c3"`; sin él, ninguno). El número de piezas no tiene campo: sale de los tableros,
  - el **primer Juego** y el **objetivo y el mínimo de cada Reto**, escritos como texto (por ejemplo `Ta1 Ca2 Ab2 Db3 Rc1`),
  - el reto actual (de 1 al número de retos) y el tablero de Juego,
  - los eventos de cada reto (jugadas, jugadas de pista y deshacer) y el tiempo de cada reto.
- El total de movimientos y los contadores no se guardan: se calculan a partir de los eventos, para que nunca los contradigan.
- **Reto a ciegas y pista suave** (versión 3.1, mejoras 30 y 31). Un campo opcional `blind` (`true`) dice que la partida es a ciegas; solo una partida con él puede tener eventos `?`. Los eventos `?` y `~` no cambian el tablero, y no puede haber ninguno con el tablero ya en el objetivo. Hasta la primera entrega, `formatVersion` sigue en 1.
- **Partida «Personalizado»** (versión 3.2.6, mejora 11). Un campo opcional `custom` (`true`) dice que la partida se creó con «Personalizado» activado. Una partida con él no cuenta para las medallas. Sin el campo, la partida cuenta por sus retos y su tiempo, como antes. «Jugar otra vez» y los desafíos lo conservan.
- **Tableros grandes y formato** (mejora 29, decidido el 29-11-2026). `formatVersion` y la versión del generador siguen en 1 hasta la primera entrega a los padres. Hasta entonces, las partidas de prueba no se conservan. Una partida 3x3 de 5 piezas se guarda como antes.
- **El guardado comprueba sus propias reglas** al crearse y al leerse: tamaño 3x3 o 4x4; casillas dentro del tablero; 5 o 6 piezas (6 solo en 3x3); agujeros solo en 4x4, 2 como máximo, y ninguna pieza en un agujero; reto actual entre 1 y el número de retos; eventos y tiempos con tantos elementos como el reto actual (un reto nuevo añade su lista vacía solo al pulsar "Siguiente"); tiempos sin negativos; todos los tableros con las mismas piezas; cada mínimo dentro de su rango; ningún deshacer sin jugada que deshacer (y, con la mejora 18, ningún reinicio sin jugada que reiniciar; con la mejora 22, ningún rehacer sin una jugada deshecha que rehacer); ninguna jugada que devuelve a mano la última jugada aplicada (se guarda como deshacer, §6). Al leerlo se repite el historial: cada jugada, también la que luego se deshace, es legal en su momento, y no hay ninguna jugada con el tablero ya en el objetivo del reto. Un fichero que no las cumple es un error de guardado, y la aplicación nunca escribe uno.
- **Estado de la partida.** No se guarda: se deduce del tablero.
  - *En juego:* el tablero de Juego no es el objetivo del reto actual.
  - *Reto resuelto, esperando "Siguiente":* el tablero es el objetivo y quedan retos. El reto actual no cambia hasta pulsar "Siguiente".
  - *Terminada:* el tablero es el objetivo del último reto. El reto actual sigue siendo el último (nunca existe un reto después del último).
- **Tiempo máximo y partida perdida (mejora 2, §10).** Dos campos opcionales, que no cambian la versión del formato mientras sus valores sean los de esta lista, y que las versiones anteriores ignoran cuando no están:
  - `timeLimit`: `RELAXED`, `NORMAL` o `HARD`. Sin él, la partida no tiene tiempo máximo.
  - `outcome`: `"lost-by-time"` cuando la partida se perdió.
  - Un valor nuevo de cualquiera de los dos obliga a subir la versión del formato (`formatVersion`). En la versión 1, un valor que no está en la lista es un error de guardado. Así una versión antigua dice «versión desconocida» y no ignora una regla que cambia el estado de la partida.
  - El guardado las comprueba: `outcome` solo con `timeLimit`; con `outcome` el tablero no es el objetivo y el tiempo del reto actual es justo el máximo del reto (el tiempo se para ahí); sin `outcome`, el tiempo de todos los retos es menor que su máximo.
  - Estado *perdida por tiempo*: es el estado cuando hay `outcome` (se deduce del campo, no del tablero). El reto actual sigue siendo el reto en que se perdió.
- **Jugador y desafío (versión 2.1, mejora 5, §10).** Dos campos opcionales, que no cambian la versión del formato y que las versiones anteriores ignoran:
  - `player`: el nombre del jugador de esta partida (opción «Tu nombre»), de 10 caracteres como máximo, con la regla del nombre (mejora 25). Se escribe al empezar la partida. Sin nombre, no hay campo. Una partida recibida como desafío lo escribe quien la abre, solo si el desafío está sin jugar (sin ningún evento): una partida jugada que vuelve a su retador conserva el nombre de quien la jugó.
  - `challengeFrom`: el nombre de quien envió la partida como desafío, con el mismo límite. Una partida normal no lo tiene.
  - Un nombre con caracteres no válidos o más largo que el límite no es un error de guardado: al leer el fichero se limpia y se corta con la regla del nombre (mejora 25), y si no queda nada, no hay nombre. La partida se abre.
- **Por qué se guardan el primer Juego y los Retos.** La semilla sola solo reproduce la partida mientras el generador no cambie. Con los Retos en el fichero, una partida guardada se puede reanudar aunque el generador cambie en una versión posterior del juego.
- **Compatibilidad.** Una partida guardada con una versión anterior del juego se debe poder cargar siempre, también cuando existan nuevas piezas (como el peón). Un fichero con campos que esta versión no conoce se carga y esos campos se ignoran. Un valor nuevo de `timeLimit` o `outcome` no es un campo nuevo: cambia las reglas de la partida y obliga a subir `formatVersion`.
- Formato: fichero de texto (JSON) pequeño, que se puede enviar por WhatsApp o email.
  - *Extensión `.ama`* (24-11-2026, defecto D7): el fichero que se envía se llama `ama-partida.ama`. Su contenido es el mismo JSON de siempre. Con la extensión `.json`, WhatsApp abría AMA al tocar cualquier fichero JSON. Los ficheros internos de «Mis partidas» (`<id>.json`), `ajustes.json` y `estadisticas.json` no cambian: no salen de la aplicación.
  - *Tipo MIME propio* (`application/vnd.zor.ama+json`): Android no conoce la extensión `.ama`, así que AMA declara su tipo al enviar y en su `FileProvider`. AMA solo se ofrece como destino para ese tipo. No pide ningún permiso nuevo.
  - Android: menú Compartir.
  - Escritorio: guardar y abrir fichero.
- **Abrir un fichero.** Antes de leerlo, la aplicación hace dos comprobaciones y nunca se cierra por un fichero malo:
  - *Tamaño:* un fichero de más de 1 MB no se abre («Ese fichero es demasiado grande para ser una partida de AMA»). Un guardado real pesa unos pocos KB. La lectura también se detiene al pasar el límite cuando el tamaño no se conoce.
  - *Extensión:* si el nombre tiene extensión y no es `.ama`, no se abre (un `.json` tampoco) («Ese fichero no es una partida de AMA»). Un nombre sin extensión sí pasa, porque WhatsApp y el correo a veces la quitan. En ese caso decide la comprobación del guardado (arriba).
  - *Origen* (hallazgo S1): en Android, un fichero recibido por «Abrir con» o Compartir solo se lee si su dirección es `content://` de otra aplicación. Se rechazan `file://` y las direcciones del proveedor de la propia AMA, para que otra app no pueda hacer que AMA lea sus ficheros privados como una partida recibida.
  - Un fichero que no se puede leer da el mensaje «No se pudo leer el fichero». Cancelar el selector no da ningún mensaje.
  - Un fichero recibido es una partida más: entra en «Mis partidas» con un identificador nuevo y se abre. No pregunta nada, porque la partida que estaba abierta ya está guardada (también en Android con la aplicación ya abierta). Abrir el mismo fichero dos veces da dos partidas. Se guarda al llegar, aunque no tenga ningún evento (un desafío sin jugar): si el jugador sale antes de la primera jugada, la partida sigue en «Mis partidas».
  - Una partida recibida que ya estaba terminada no cuenta en las estadísticas (mejora 21, §10): solo cuentan las partidas que se terminan en este dispositivo.
- **Mis partidas** (versión 1.4, mejora 3, §10). Cada partida es un fichero propio con su identificador (`p-<milisegundos>-<4 cifras>`) en una carpeta de la aplicación, con el formato de este apartado. No hay un límite de partidas.
  - **Cuándo se guarda:** tras cada jugada, deshacer, reiniciar, pista y «Siguiente», y al pasar la aplicación a segundo plano o cerrarla (así se guarda el tiempo). Solo se guarda una partida con al menos un evento: abrir una partida nueva y salir sin jugar no deja ninguna entrada. Hay una excepción: una partida recibida se guarda al llegar (ver «Abrir un fichero»). Una partida perdida por tiempo antes de la primera jugada no se guarda y no cuenta en las estadísticas. Abrir una partida terminada o perdida y salir sin cambios no la vuelve a escribir, así que no cambia su fecha en «Mis partidas». En una partida sin terminar, el tiempo cuenta como un cambio: al salir se suma el tiempo que estuvo abierta, se escribe otra vez y la partida pasa a ser la más reciente (la de «Continuar»). Un error al guardar muestra el aviso «No se pudo guardar la partida» y la partida sigue.
  - **Continuar** abre la partida sin terminar que se guardó más recientemente. Sin ninguna, el botón no sale.
  - **Borrar** una partida pide confirmación («¿Borrar esta partida?», con «Borrar» y «No borrar»). Borrar no cambia las estadísticas (mejora 21).
  - Un fichero guardado que no se puede leer aparece como «Partida dañada» y solo se puede borrar. La aplicación nunca se cierra por él.
  - **Una partida de la versión 1.3 o anterior** (`partida.json`) pasa a «Mis partidas» la primera vez que se abre la versión 1.4, solo si es válida. Después se borra `partida.json`. Un fichero roto se deja donde está.
- **Girar el teléfono** (o cualquier recreación de la pantalla) no pierde nada: ni las jugadas, ni el resumen final abierto, ni la pantalla en la que está el jugador (Mis partidas, estadísticas, ver una partida).

## 9. Notación
- Letras en español: R, D, T, A, C (y P, mejora 7). Columnas a–c y filas 1–3 en 3x3; columnas a–d y filas 1–4 en 4x4.
- Se guardan las jugadas en notación larga de coordenadas, por ejemplo `a1-c2`. En el historial guardado, una jugada de pista lleva `*` (`a1-c2*`) y deshacer es `<`. Con la mejora 18, reiniciar el reto es `!`. Con la mejora 22, rehacer es `>`. Con la mejora 30, mirar el Reto es `?`. Con la mejora 31, la pista suave es `~`. Devolver la pieza a mano también se guarda como `<` (§6). Se podrá mostrar también la algebraica estándar (`Dc2`).
- Por ejemplo, el reto del documento original se escribe `Ta1 Ca2 Ab2 Db3 Rc1`.
- Al leer un tablero escrito, cualquier espacio de Unicode separa las piezas. También separan el espacio de ancho cero (U+200B) y las marcas de dirección (U+200E, U+200F), que aparecen al pegar texto desde mensajes. Al leer un guardado, una marca de orden de bytes UTF-8 (U+FEFF) al principio del texto se ignora.

## 10. Mejoras (después del alcance inicial)

### 10.1 Mínimo de jugadas del reto (mejora 1)
Mostrar el mínimo de jugadas del reto en curso. Da información, así que es una opción del jugador en la pantalla de ajustes (25), **desactivada por defecto** (decidido el 20-11-2026). **Hecho** en la versión 1.1: una línea «Mínimo: N» dentro de la tarjeta Movimientos.

### 10.2 Tiempo máximo y número de retos (mejora 2)
Tiempo máximo por reto y configuración del número de retos (rangos para otro número de retos en §5).
- El tiempo máximo es **opcional** y viene desactivado por defecto (decidido el 20-11-2026). Sin él, el tiempo solo se registra (§7).
- El tiempo máximo crece con la dificultad (decidido el 20-11-2026): **60 s + 30 s × mínimo de jugadas del reto**. Un reto de 2 jugadas da 2:00 y uno de 10 jugadas da 6:00.

  | Mínimo | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
  |---|---|---|---|---|---|---|---|---|---|
  | Tiempo | 2:00 | 2:30 | 3:00 | 3:30 | 4:00 | 4:30 | 5:00 | 5:30 | 6:00 |

- Un multiplicador en los ajustes (25) cambia la dificultad: relajado ×2, normal ×1, difícil ×0,5.
- **En 4x4 el tiempo es un 25 % mayor** en los tres ritmos (decidido el 29-11-2026, mejora 29). Un reto con mínimo 10 y ritmo normal da 7:30 en vez de 6:00; uno con mínimo 2 da 2:30 en vez de 2:00. El 25 % se revisa al probarlo con los padres.
- El tiempo máximo sale del mínimo del reto y del tamaño del tablero, que ya están en el guardado. No se guarda un tiempo por reto.
- El reloj cuenta como en §7. Pedir una pista o deshacer no lo para.
- El tiempo activado y su multiplicador son una regla de esa partida y van en el guardado, no en el fichero de ajustes. Son un campo opcional, como `outcome` (§8), que la versión 1 ignora. Así una partida cargada no cambia de dificultad según los ajustes de quien la abre.
- Con el tiempo activado, si se agota, el jugador **pierde** la partida: la partida termina sin total de movimientos.
- **Número de retos** (decidido el 20-11-2026): de 1 a 20, 7 por defecto, con la fórmula de §5. En 4x4 no se elige: lo fija el nivel (mejora 29). Es otra opción de ajustes (25), con botones − y +. Lo usan «Nueva partida» y nada más: el reto del día son siempre 7 retos y sin tiempo (mejora 16), y «Jugar otra vez» usa los retos y el tiempo de la partida que se repite.
- **Tiempo máximo en los ajustes** (25): un interruptor «Tiempo máximo» (desactivado) y, con él activado, tres botones «Relajado», «Normal» y «Difícil». Se copian al guardado de las partidas nuevas.
- **El tiempo se muestra** como una etiqueta «Tiempo 2:30» con lo que queda del reto actual, solo con tiempo máximo. En los últimos 15 s se pone roja (mejora 10).
- **Partida perdida:** aviso «¡Se acabó el tiempo!», el tablero queda bloqueado y «Pista» queda apagado. Pulsar el aviso abre el resumen. El resumen dice «Partida perdida por tiempo» y enseña los retos empezados sin la fila de totales, sin estrellas totales y sin «Compartir resultado»; sí tiene «Jugar otra vez». En «Mis partidas» dice «Perdida por tiempo» y se abre como una partida terminada. «Continuar» no la abre.
- **Estadísticas (21):** una partida perdida cuenta aparte, como «Partidas perdidas por tiempo». No cuenta en las partidas terminadas, ni en las mejores, ni en los retos en el mínimo ni en las estrellas.
- **Hecho** en la versión 1.5.

### 10.3 Varias partidas («Mis partidas») (mejora 3)
**Guardar y cargar varias partidas** (decidido el 20-11-2026; **hecho** en la versión 1.4, `LibraryScreen.kt`). Pantalla «Mis partidas», como la lista de una máquina recreativa: una tarjeta grande por partida, la más reciente arriba, para cargarla, verla, repetirla, enviarla o borrarla sin buscar ficheros en el móvil. Reglas de guardado en §8.
- Cada tarjeta muestra la fecha y la hora, «Reto del día 20-11-2026» o «Partida», y el estado: «Reto 3 / 7», o «Terminada · 41 jugadas · 14 de 21 estrellas». Una partida dañada dice «Partida dañada».
- Tocar una tarjeta abre una lista de botones grandes: **Continuar** (si no está terminada) o **Abrir** (si lo está), **Ver jugadas** (mejora 4), **Jugar otra vez** (mejora 4), **Enviar**, **Borrar** y **Cancelar**.
- Arriba: **Estadísticas** (mejora 21) y **Abrir un fichero**, para lo que llega por otra vía. «Abrir con» desde WhatsApp o el correo sigue abriendo la partida directamente.
- «Reto del día» (mejora 16) continúa la partida de hoy si ya existe (la más reciente con la semilla de hoy, también si está terminada); si no, la crea.

### 10.4 Ver y repetir partidas (mejora 4)
**Ver y repetir partidas** (decidido el 20-11-2026; **hecho** en la versión 1.4, `ReplayScreen.kt` y `playAgain`).
- **Ver jugadas:** un visor jugada a jugada de una partida guardada, por retos. Muestra el Reto y el Juego como en la partida, «Reto 2 / 7 · Paso 5 de 12» y el evento («Jugada Dc2», «Pista Dc2», «Deshacer», «Reiniciar»). Botones: Anterior, Siguiente, Reproducir/Pausa (un paso por segundo, con la pieza que se desliza), Reto anterior, Reto siguiente, Jugar otra vez y Volver. El paso 0 es el inicio del reto. El visor no cambia la partida.
- **Jugar otra vez:** empieza una partida nueva con los mismos Retos y el mismo primer Juego, desde el reto 1, con un identificador nuevo. Usa los Retos guardados, no el generador. Está en cuatro sitios: el diálogo de Mis partidas, el visor, el resumen final y un icono (flecha circular) arriba en la pantalla de juego. El icono pregunta «¿Empezar esta partida otra vez desde el reto 1?»; la partida en curso queda guardada en Mis partidas.

### 10.5 Desafío entre dos personas (mejora 5)
Multijugador. Decidido el 20-11-2026: se hace como **desafío**, sin perfiles (versión 2.1). Los perfiles en el mismo móvil y el color por jugador quedan para más adelante.
- Una persona envía una partida sin jugar («Desafiar»), con su nombre (opción «Tu nombre», 25). La otra la juega y devuelve la partida terminada con «Enviar».
- Al abrir una partida terminada de otra persona, si hay una propia terminada con los mismos retos, se ofrece «Comparar»: tabla reto a reto.
- Gana quien hizo menos jugadas (los mínimos son iguales). Empate: menos pistas y, después, menos tiempo. Cada reto se compara con la misma regla. Si todo empata, es empate.
- Solo se pueden comparar dos partidas **terminadas** con el mismo tablero (tamaño y agujeros), el mismo primer Juego y los mismos Retos (no importa la semilla ni el nombre). Una partida perdida por tiempo no se compara.
- Si las dos partidas tienen el mismo nombre (por ejemplo, una partida y su «Jugar otra vez»), la tabla los llama «Nombre (1)» y «Nombre (2)».
- Un desafío es la partida sin jugar: los mismos Retos desde el reto 1, con el tiempo máximo de la original. Lleva el nombre de quien lo envía (`challengeFrom`).
- Sin nombre en los ajustes, los nombres de la tabla son «Jugador 1» y «Jugador 2».
- «Desafiar» necesita un nombre en los ajustes: sin él, la aplicación pide escribirlo antes.
- El guardado lleva dos campos opcionales: `player` y `challengeFrom` (§8).

### 10.6 Piezas vectoriales (mejora 6)
Gráficos bonitos en lugar de símbolos Unicode. **Hecho** el 19-11-2026: las cinco piezas son dibujos vectoriales. El peón se dibuja con la mejora 7.

### 10.7 Peones (mejora 7)
Peones como variante. Reglas decididas el 19-11-2026:
- El peón (P) se mueve **una casilla en vertical, hacia delante o hacia atrás**, a elección del jugador. No se mueve en diagonal ni en horizontal.
- Sin doble paso y sin promoción.
- Su movimiento no depende del color de las piezas.
- Todo movimiento del peón es reversible, como el de las demás piezas: la jugada contraria lo deshace.
- Máximo 2 peones por partida. Dos peones son intercambiables, como dos torres (§4).
- La partida tiene las piezas de §2 (5, o 6 en 3x3 con la mejora 29). El peón solo añade un tipo más al sorteo de piezas.
- No necesita una regla como la del caballo en `b2`: en vertical siempre tiene una casilla vecina. Solo otra pieza puede bloquearla, y ese bloqueo se puede deshacer, salvo con agujeros: dos peones pueden bloquearse entre sí para siempre, y el descarte del primer Juego (§4) lo evita.
- Con la variante activada, las partidas guardadas sin peones se siguen cargando igual (§8).
- Es una opción de ajustes (25), «Peones», **desactivada** por defecto (decidido el 20-11-2026). Se gana en el Viaje (32). Solo afecta a las partidas nuevas. El reto del día no lleva peones.
- La versión del generador no cambia: sin peones, la misma semilla da la misma partida.

### 10.8 Tutorial y primeros pasos (mejora 8)
Hacer un tutorial o modo demo. El modo demo queda para después de la prueba con los padres (fase 10), si hace falta (decidido el 1-12-2026).
- **Primeros pasos** (decidido el 30-11-2026, versión 3.2.4). Casi nadie sabía qué hacer en la pantalla de juego: los tableros no tienen texto y nada dice que el Reto es el modelo. Se adelanta esta parte. La ayuda (27) llega en la 3.4.
- **Explicación en 3 pasos.** Sale al abrir la primera partida en este aparato, en el reto 1 sin ningún evento. Una capa oscura deja ver solo lo que se explica, con un globo de texto grande y un botón. Los pasos, uno cada vez:
  1. Ilumina el Reto: «Este es el modelo. No se toca.» Botón «Siguiente».
  2. Ilumina el Juego: «Este es su tablero. Toque una pieza y después una casilla marcada. Las piezas no se comen: todas son del mismo equipo.» Botón «Siguiente». La última frase se añade en la versión 3.4 (decidido el 1-12-2026).
  3. Ilumina los dos: «Deje su tablero igual que el modelo, con los menos movimientos posibles.» Botón «¡A jugar!».
- Se ve una sola vez: al pulsar «¡A jugar!» se guarda en los ajustes. La fila «Explicación» de Ajustes › Ayudas la vuelve a activar para la próxima partida. «Restablecer ajustes» no la cambia.
- Mientras se ve, el reloj no corre (§7) y el tablero no se puede tocar. No suma jugadas ni deja nada en el historial. Al girar el móvil sigue en el mismo paso. No sale al ver la repetición de una partida ni al comparar dos.
- **Aviso si se atasca.** En el reto 1, si pasan 20 s de reloj sin ningún evento y sin ninguna pieza elegida, la zona de mensajes dice «Toque una pieza para moverla» y el botón «Pista» late y lleva un marco dorado (sin animaciones, solo el marco). Los 20 s cuentan desde que se suelta la última pieza elegida (decidido el 30-11-2026, versión 3.2.5). Se quita al elegir una pieza o con el primer evento (también «Pista»). No cuenta como pista.

### 10.9 Sonido y animaciones (mejora 9)
**Sonido y animaciones.** Incluye la antigua mejora 12 (unidas el 20-11-2026). Decidido el 20-11-2026:
- Los sonidos se generan en código (tonos sintetizados), sin ficheros. La única excepción es la canción de la pantalla de presentación.
- Sonidos: al mover (también al deshacer y con la pista), de casilla ilegal (junto al aviso breve), de reto resuelto, de reto resuelto con 3 estrellas (más bonito, mejora 14) y de partida terminada (el más vistoso).
- Canción: suena entera en la pantalla de presentación y para al empezar a jugar o al pasar la aplicación a segundo plano. Criterio: con `ama.dedication` (la versión personal) suena una sola vez por arranque; sin él, en bucle (decidido el 20-12-2026). Una vez por arranque: suena la primera vez que puede sonar y cuenta como sonada desde que empieza. Volver al menú, girar el móvil, pasar a segundo plano o activar otra vez Sonido no la repiten. La carpeta del contenido personal no decide nada: siempre hay una, aunque sea la de ejemplo. La aporta el autor (la de su padre). Desde la 3.3, la canción definitiva es `cancion.wav` del contenido personal (33); sin ella suena la provisional.
- Animaciones: al arrancar, al empezar cada reto, al resolver un reto y al terminar la partida. La pieza se desliza hasta su destino al tocar, al deshacer y con la pista; al arrastrar no, porque ya sigue al dedo.
- Dos opciones de ajustes (25): **Sonido** (todos los sonidos y la canción) y **Animaciones** (todas, también el deslizamiento). Las dos están **activadas** por defecto. Con una desactivada no queda nada de lo suyo: las animaciones cambian al instante.

### 10.10 Sonidos del tiempo (mejora 10)
**Sonidos del tiempo** (decidido el 20-11-2026). Solo existen con el tiempo máximo activado (mejora 2) y con Sonido activado (mejora 9):
- Aviso nervioso en los últimos 15 s del reto: un tic-tac que se acelera hasta el final.
- Sonido de fallo cuando el tiempo se agota y la partida se pierde.
- El tic-tac empieza cuando queda una cuarta parte del tiempo del reto, con un mínimo de 15 s (decidido el 23-11-2026, defecto D5 de la fase 8b), y va de un tic por segundo al empezar a cuatro por segundo al final, cada vez más seguidos hasta llegar a cero. Suena con el reloj en marcha (aplicación visible, reto en juego). El color rojo del tiempo sigue entrando en los últimos 15 s. **Hecho** en la versión 1.5; el inicio proporcional, en la fase 8b.

### 10.11 Medallas (mejora 11)
**Medallas** (decidido el 20-11-2026, versión 1.6). Cada medalla se gana una sola vez.
- **Por partida perfecta** (cambiado el 24-11-2026): una medalla por nivel, «Fácil», «Normal», «Difícil» y «Experto». Se gana al terminar una partida de ese nivel con el mínimo de jugadas en todos los retos y 0 pistas. Ya no hay «Sin pistas» ni «Casi perfecta». El metal es fijo y es el del nivel (tabla más abajo).
- **Ayudas permitidas** (decidido el 24-11-2026). «Mostrar cuántas jugadas faltan» (mejora 19), «Mostrar el mínimo» (1) y «Marcar piezas» (15) son opciones del jugador y no cuentan como pista. No cambian las estrellas ni las medallas.
- **Acumuladas:** partidas terminadas 1 («Primera partida», con metal según su nivel, ver abajo), 10 y 50; retos de oro (3 estrellas) 1, 10, 50 y 100; estrellas 50, 100 y 250. No hay medalla propia por reto: las estrellas (14) ya son eso.
- **Reto del día** (16): «Reto del día completado» y rachas de 3 y 7 días. Racha = días seguidos con un reto del día ganado **el mismo día de su fecha**. La fecha del reto sale de la semilla; el día en que se terminó sale de la fecha local del dispositivo al terminar. Jugar otra vez un reto viejo, o un desafío hecho con él, no suma. El registro de estadísticas lleva un campo opcional `dailyOnDay`; un registro sin él (anterior a la versión 2.1) cuenta por la semilla.
- **Solo cuentan las partidas de un paquete de nivel:** los retos y el tiempo del paquete de Fácil, Normal, Difícil o Experto (§5), o un reto del día **con la configuración diaria** (7 retos Difícil y sin tiempo; una semilla con forma de fecha y otra configuración no cuenta). Una partida con «Personalizado» activado no da medallas ni cuenta en ellas, aunque deje los retos y el tiempo de su nivel (decidido el 1-12-2026, versión 3.2.6; antes contaba si no cambiaba nada). Se guarda en el campo `custom` (§8); una partida guardada sin él cuenta por sus retos y su tiempo. El registro de estadísticas lleva un campo opcional `levelPack`; un registro sin él (anterior a la versión 2.1.2) cuenta. Lleva también un campo opcional `level` (el nivel de la partida, que sale de sus retos); un registro sin él cuenta como Fácil para el metal.
- **Partidas repetidas** (decidido el 24-11-2026). No dan medallas ni cuentan en ellas: una partida hecha con una semilla que ya está en las estadísticas («Jugar otra vez», también desde el visor) y un desafío recibido (`challengeFrom`). También se repite una partida que se perdió por tiempo: el jugador ya conoce los retos (confirmado el 22-12-2026). El registro de estadísticas lleva un campo opcional `repeated`; un registro sin él cuenta. Siguen contando en los totales de Estadísticas (21).
- **Peones** (decidido el 24-11-2026): no cambian la medalla. Una partida con peones cuenta igual que una sin ellos. Desde la 3.0 solo añaden el distintivo «Peón» (abajo).
- **Tableros grandes** (decidido el 29-11-2026, mejora 29): las medallas y sus totales cuentan en 3x3 y en 4x4, y con 6 piezas. En 4x4, los retos y el tiempo de un paquete de nivel son los de su nivel (el tiempo, con el 25 % de más de la mejora 2). El registro de estadísticas lleva tres campos opcionales: el tamaño del tablero, el número de piezas y si la partida tenía algún peón. Un registro sin ellos es de 3x3, 5 piezas y sin peón.
- Se calculan a partir de las estadísticas (21), sin fichero nuevo. Borrar una partida no quita medallas. Una partida perdida por tiempo no da medallas ni cuenta en ellas.
- **Sin medallas retroactivas:** solo cuentan las partidas terminadas desde la versión 1.6. El registro de estadísticas lleva un campo opcional `forMedals`, verdadero en esos registros.
- Pantalla «Medallas», con botón en Mis partidas junto a Estadísticas: las ganadas en color con ✓ y las que faltan apagadas en gris con –, con su condición. El resumen final avisa de las medallas nuevas de esa partida.
- **Dibujo de cada medalla** (decidido el 21-11-2026). La forma depende del grupo: «Por partida perfecta» es una medalla redonda con cinta, «Acumuladas» es un escudo y las rachas del reto del día son un sol (la insignia, más abajo). Dentro lleva un emblema: las cuatro medallas por nivel una corona (las distingue el metal y el título), partidas un tablero de 3x3, retos de oro una estrella, estrellas tres estrellas, la insignia un calendario y las rachas una llama.
- **Metal.** La pantalla escribe el nombre del metal, no solo el color. Las medallas tienen un metal fijo, salvo «Primera partida»:
    - **Según el nivel** (decidido el 23-11-2026). El metal de «Primera partida» depende del nivel de la primera partida que cuenta para medallas. Las cuatro de «Por partida perfecta» tienen un metal fijo (24-11-2026): Fácil bronce, Normal plata, Difícil oro, Experto platino.

        | Nivel | Metal |
        |---|---|
        | Fácil | Bronce |
        | Normal | Plata |
        | Difícil | Oro |
        | Experto | Diamante |

    - **Metal fijo:**

        | Metal | Medallas |
        |---|---|
        | Bronce | Por partida perfecta: Fácil |
        | Plata | Por partida perfecta: Normal, 10 partidas, 50 estrellas, racha de 3 días |
        | Oro | Por partida perfecta: Difícil, 50 partidas, 1 reto de oro, 10 retos de oro, 100 estrellas, racha de 7 días |
        | Platino | Por partida perfecta: Experto, 50 retos de oro, 250 estrellas |
        | Diamante | 100 retos de oro |

- **Insignia** (decidido el 21-11-2026). «Reto del día completado» no es de metal: es una insignia especial, una escarapela roja con dos cintas y el calendario en el centro. La pantalla escribe «Insignia».
- **Hecho** en la versión 1.6 (`Medals.kt`, `MedalsScreen.kt`).
- **Distintivos «4x4» y «Peón»** (decidido el 29-11-2026, versión 3.0, mejora 29). Dicen «también lo has logrado así». No son la «Insignia» del reto del día.
    - Solo los llevan las 4 medallas «Por partida perfecta». Un distintivo de una medalla sale de una partida que gana esa medalla (de su nivel, con el mínimo en todos los retos, sin pistas y que cuenta para medallas). «4x4» sale de una partida en tablero 4x4, con o sin agujeros. «Peón» sale de una partida con algún peón; no basta con la opción activada.
    - No hay distintivos retroactivos: los registros anteriores a la 3.0 no dicen si había un peón.
    - Son independientes: una medalla puede llevar ninguno, uno o los dos.
    - Pueden aparecer después de ganar la medalla. Una medalla sin ganar no lleva distintivo.
    - Las medallas del reto del día nunca llevan distintivo. El reto del día es 3x3 sin peones.
    - No cambian qué medalla se gana.
    - El distintivo lleva texto, no solo dibujo o color, con un marco plano.
    - Si una partida añade un distintivo a una medalla ya ganada, el resumen final lo avisa, como con las medallas nuevas. El aviso dice «¡Distintivo nuevo!» (o «¡Distintivos nuevos!») y muestra la medalla con los distintivos nuevos.
    - Una medalla nueva muestra sus distintivos en el aviso «¡Medalla nueva!». No se repite en el aviso de distintivos.
    - La tarjeta de la medalla dibuja los distintivos y el resumen tiene el aviso (`MedalsScreen.kt`, `SummaryScreen.kt`).

### 10.12 Número reservado (mejora 12)
Unida a la mejora 9. El número se conserva para no cambiar las referencias.

### 10.13 Modo claro (mejora 13)
Botón para cambiar entre modo oscuro y modo claro. La primera versión era siempre oscura (azul marino con dorado, decidido el 20-11-2026). **Hecho** en la versión 1.1: opción «Modo claro» en los ajustes, desactivada por defecto. Paleta `Dia` (fondo crema, tarjetas blancas, texto azul marino); los tableros y las piezas no cambian. Todo texto tiene un contraste de 4,5:1 o más en los dos modos.

### 10.14 Estrellas por reto (mejora 14)
**Estrellas por reto** (decidido el 20-11-2026). Al resolver un reto se dan de 1 a 3 estrellas según las jugadas del contador:
- 3 estrellas: el mínimo de jugadas.
- 2 estrellas: hasta el mínimo + 2.
- 1 estrella: más de mínimo + 2.
- Si se usó alguna pista en el reto, como máximo 2 estrellas.

Las estrellas se calculan a partir de los eventos y no se guardan (§8). Se muestran al resolver el reto y en el resumen final. Encajan con la mejora 11 (medallas).

**Hecho** en la versión 1.1 (`stars` en `core`): las estrellas salen en el aviso «¡Reto completado!» y en una columna del resumen, con la suma («14 estrellas de 21»). El aviso «¡Partida terminada!» no las lleva, porque el título necesita toda la línea; el resumen las muestra todas.

### 10.15 Marcar las piezas en su sitio (mejora 15)
**Marcar las piezas que ya están en su sitio** (decidido el 20-11-2026). Una pieza del tablero de Juego está en su sitio si en esa casilla el Reto tiene una pieza del mismo tipo. Dos torres (o dos alfiles/caballos) son intercambiables, como en §4. Esas piezas llevan una marca, por ejemplo un borde verde. Es una opción del jugador, porque da información. **Desactivada por defecto** (decidido el 20-11-2026): resolver sin esa ayuda es el reto del juego. **Hecho** en la versión 1.1: borde verde (`BoardColors.Placed`) en el tablero de Juego mientras se juega el reto (`Board.placedSquares`).

### 10.16 Reto del día (mejora 16)
**Reto del día** (decidido el 20-11-2026). La semilla se calcula a partir de la fecha. Todos los jugadores tienen la misma partida ese día y pueden comparar el resultado. No necesita red ni perfiles (mejora 5).
- Semilla: `año × 10000 + mes × 100 + día`, con la fecha local del dispositivo. El 20-11-2026 es la semilla `20261120`.
- Siempre es un tablero 3x3 con 5 piezas y sin agujeros (mejora 29), con 7 retos del nivel **Difícil** (mejora 28), sin peones y sin tiempo máximo (decidido el 20-11-2026; hasta la versión 1.6 era el nivel Fácil). No usa el nivel, los peones, el número de retos ni el tiempo de los ajustes, para que todos jueguen exactamente lo mismo. Cambia los retos del día respecto a la versión 1.6: los dos dispositivos necesitan la versión 2.0.
- Una partida normal nunca usa una semilla con forma de fecha: si el sorteo da una, se sortea otra. Así el reto del día se reconoce por su semilla.
- «Reto del día» sigue con la partida de hoy si ya está en Mis partidas **y es propia**: la jugó la misma persona (el mismo nombre de «Tu nombre», o ambas sin nombre). Una partida de hoy recibida de otra persona no se abre: empieza una propia.
- Entra en el menú (26) con el botón «Reto del día». **Hecho** en la versión 1.3 (`DailyChallenge` en `core`; el resumen del reto del día lleva la fecha).

### 10.17 Compartir el resultado (mejora 17)
**Compartir el resultado como texto**, por WhatsApp o email (decidido el 20-11-2026). Encaja con la mejora 16. Botón «Compartir resultado» en el resumen final de cualquier partida terminada. Formato:

```
AMA · Reto del día 20-11-2026 · Maica
41 jugadas (mínimo 36) · 0 pistas
★★★ ★★☆ ★★★ ★☆☆ ★★★ ★★☆ ★★★
17 de 21 estrellas
```

- La primera línea de una partida normal es «AMA · Partida de 7 retos» (con su número de retos). En 4x4 es «AMA · Partida 4x4 de 7 retos» (mejora 29).
- El nombre del jugador sale al final de la primera línea. Es una opción de ajustes (25), «Tu nombre», de 10 caracteres como máximo y vacía por defecto. Sin nombre, la línea no lleva « · nombre».
- Las estrellas van como texto Unicode, porque las dibuja la aplicación que recibe el mensaje.
- Android abre el menú Compartir. Escritorio copia el texto al portapapeles y avisa «Copiado. Pégalo en WhatsApp o en el correo». **Hecho** en la versión 1.3 (`ShareText.kt`).

### 10.18 Reiniciar el reto (mejora 18)
**Reiniciar el reto** (decidido el 20-11-2026). Devuelve el tablero de Juego al inicio del reto en curso.
- Reiniciar es un evento propio del historial, como deshacer. No borra las jugadas anteriores. Se guarda como `!` (§9).
- Contador de jugadas: las jugadas del jugador aplicadas desde el inicio del reto se restan, como si se hubieran deshecho una a una. Las jugadas de pista no cambian el contador. Tras reiniciar, el contador del reto vale las pistas usadas en él, también las que se deshicieron (sin pistas, 0). Así pedir una pista y reiniciar sigue costando 1, como con deshacer (§6). Las miradas (`?`, mejora 30) también se quedan: cada una sigue costando 1. Una pista suave (`~`, mejora 31) no suma al contador, ni antes ni después de reiniciar, pero sí al contador de pistas.
- El contador de pistas no baja, igual que con deshacer (§6).
- Las estrellas (14) no cambian: salen del contador y de las pistas.
- El reloj no se para ni se reinicia.
- Con el reto resuelto o la partida terminada no se puede reiniciar (§6).
- Sin jugadas aplicadas, el botón no hace nada. El guardado no admite ningún reinicio sin jugada que reiniciar (§8).
- **Pide confirmación** (decidido el 20-11-2026): «¿Reiniciar el reto?», con «Reiniciar» y «Seguir jugando». Reiniciar no se puede deshacer: tras reiniciar, Deshacer no tiene ninguna jugada. **Hecho** en la versión 1.3 (`GameSession.restart`, `RestartDialog`): botón «Reiniciar» en la fila pequeña (vertical) y en el panel (apaisado).

### 10.19 Jugadas que faltan (mejora 19)
**Jugadas que faltan.** Mostrar el mínimo de jugadas desde el Juego actual hasta el Reto. El BFS ya lo calcula (§5). Da información, así que es una opción del jugador, **desactivada por defecto** (decidido el 20-11-2026). Se muestra como línea «Faltan: N» en la tarjeta de Movimientos, como el mínimo (1).

### 10.20 Accesibilidad (mejora 20)
**Accesibilidad** (decidido el 20-11-2026). **Sin** opción de tamaño de texto ni de tablero: el autor ve bien los de hoy en el PC y en el móvil. Dos opciones de ajustes (25):
- **Vibración** al mover, solo en Android (en escritorio la fila no sale). **Activada** por defecto, porque no da información del juego. Vibra 30 ms con cada cambio del tablero (jugada, pista, deshacer, rehacer y reiniciar) y no con la casilla ilegal ni con los tics del tiempo.
- **Alto contraste**, **desactivado** por defecto. Es una tercera paleta (`AltoContraste`: fondo negro, texto blanco, acentos amarillos) con un contraste de 7:1 o más en todo texto. Mientras está activado manda sobre «Modo claro». Los tableros y las piezas mantienen sus colores, pero se dibujan planos: sin degradados, brillos ni sombras (decidido el 29-11-2026, diseño «Azul y oro pulido», `docs/DISENO.md` §8).
- **Hecho** en la versión 1.5.

### 10.21 Estadísticas (mejora 21)
**Estadísticas** (decidido el 20-11-2026; **hecho** en la versión 1.4, `Statistics.kt` y `StatsScreen.kt`). Pantalla que se abre desde Mis partidas. Muestra las partidas terminadas, los retos resueltos en el mínimo, las estrellas y las 3 mejores partidas.
- **Mejores partidas:** solo entran las partidas que cuentan para las medallas por su paquete (mejora 11, `levelPack`). Los demás totales cuentan todas las partidas ganadas.
- **Retos en el mínimo:** los retos con 3 estrellas (el mínimo de jugadas y ninguna pista, mejora 14).
- **Una lista por tamaño** (decidido el 29-11-2026, mejora 29): las 3 mejores de 3x3 y las 3 mejores de 4x4, cada lista con su tamaño en el título. Un tamaño sin partidas no muestra su lista. Una línea de una partida con 6 piezas dice «6 piezas», y una con algún peón dice «Peón».
- **Mejor total** (cambiado el 24-11-2026): primero el nivel más difícil (Experto, Difícil, Normal, Fácil; sin nivel cuenta como Fácil) y, dentro del nivel, el que tiene menos jugadas de más, es decir, el total menos la suma de los mínimos («3 jugadas de más»), porque cada partida tiene un mínimo distinto. Empate: menos pistas y, después, la más antigua. Cada mejor partida muestra el nivel («Experto», «Difícil», «Normal» o «Fácil»; sin nivel, Fácil), la fecha, el total, el mínimo y las jugadas de más (cambiado el 24-11-2026).
- Las estadísticas van en un fichero aparte (`estadisticas.json`), con un registro por partida terminada, y se actualizan al terminar cada partida. Borrar una partida de Mis partidas no las cambia. Terminar dos veces la misma partida no cuenta dos veces; «Jugar otra vez» crea otra partida y cuenta en los totales, pero no en las medallas ni en las mejores partidas (mejora 11).

### 10.22 Rehacer (mejora 22)
**Rehacer.** Vuelve a aplicar la jugada deshecha. Prioridad baja. Regla en §6. **Hecho** en la versión 1.5: botón «Rehacer» entre «Deshacer» y «Pista». **Iconos** (21-11-2026): en la pantalla de juego «Deshacer» y «Rehacer» son iconos dibujados en código (flecha que gira a la izquierda y la misma a la derecha), porque el texto se cortaba en un móvil de 360 dp. Un icono apagado se ve gris, como un botón de texto apagado. El lector de pantalla dice «Deshacer» y «Rehacer». «Pista» y «Siguiente» siguen con texto y ocupan el doble de ancho que un icono, en el sitio de «Pista». En apaisado, los dos iconos van en una fila y «Pista» o «Siguiente» debajo.

### 10.23 Dedicatoria (mejora 23)
**Dedicatoria** en la pantalla de inicio. **Hecho** en la versión 1.1 (`MenuScreen.kt`). Desde la 2.1.9 el texto sale de `ama.dedication` en `local.properties`, que Git no guarda: el código público no lleva nombres. Sin ese valor, o vacío, el menú no muestra la línea de la dedicatoria. Siete toques en ella abren el Rincón secreto (33).

### 10.24 Guardado automático (mejora 24)
**Guardado automático** tras cada jugada. En Android el sistema puede cerrar la aplicación sin aviso, y la regla "al salir se ofrece guardar" no llegaba a aplicarse. Fuera del alcance inicial (decidido el 20-11-2026). **Hecho** en la versión 1.4: se quitan la pregunta «¿Guardar la partida antes de salir?» y el aviso de reemplazar. Reglas en §8.

### 10.25 Pantalla de ajustes (mejora 25)
**Pantalla de ajustes** (propuesta del 20-11-2026). Un solo sitio para las opciones del jugador:
- Mínimo del reto (1), marca de piezas en su sitio (15), jugadas que faltan (19), modo claro u oscuro (13), tamaño de texto y tablero, vibración y alto contraste (20), sonido (9), tiempo máximo y número de retos (2). **Hecho** en la versión 1.5: número de retos, tiempo máximo con su multiplicador, vibración y alto contraste.
- Las opciones se guardan en un fichero aparte de las partidas. Así, cargar una partida no cambia las opciones, y una partida enviada a otra persona no trae las del emisor.
- Los ajustes dan el valor de las partidas nuevas. Lo que es una regla de la partida (el tiempo máximo y su multiplicador, §10 mejora 2) se copia al guardado al empezar, y desde entonces manda el guardado.
- **Tu nombre** (17), texto vacío por defecto. Sale en el resultado que se comparte. **Hecho** en la versión 1.3. La etiqueta es solo «Tu nombre»; sin nombre, el campo dice «Escriba su nombre o nick» (21-11-2026).
  - **Regla del nombre** (decidida el 23-11-2026, defecto D6 de la fase 8b). Solo letras y números, de 10 caracteres como máximo. Las letras son A-Z (con mayúsculas y minúsculas), las vocales con tilde (á é í ó ú) y la ñ y la ü, en mayúscula y minúscula. No hay espacios ni símbolos. El campo rechaza cualquier otro carácter al escribir, y bajo el campo un texto dice «Solo letras y números, hasta 10». El primer carácter se pone en mayúscula si es una letra (un número no tiene mayúscula); los demás se dejan como se escriben. Las letras con tilde, ñ y ü que llegan descompuestas (la letra y la tilde por separado) se juntan en una sola. Una letra nueva que haría el nombre más largo que 10 no se admite, y no borra la última letra. El mismo trato recibe el nombre que viene dentro de una partida (`player`, `challengeFrom`) y el que ya estaba guardado con la regla antigua (20 caracteres): al leerlo se quitan los caracteres no válidos, se corta a 10 y se pone el primer carácter en mayúscula; si no queda nada, no hay nombre. La partida sigue abriéndose. **Límite conocido:** el nombre no identifica a la persona. Dos nombres que empiezan igual (`MariaGarcia1` y `MariaGarcia2`) quedan iguales al cortar a 10, y «Reto del día» o «Comparar» pueden tratarlos como la misma persona. Se acepta, porque el nombre solo sirve para mostrar y para comparar en un mismo móvil.
- **Registro de errores** (decidido el 24-11-2026, fase 8c). Sirve para dar soporte a distancia: si algo falla, el jugador envía el registro al autor.
  - **Dónde:** un fichero de texto `ama.log` en una carpeta `registro` dentro de los datos de la app (Android: archivos privados; escritorio: la carpeta de datos). Al llegar al tamaño máximo, pasa a `ama.1.log` y empieza otro: como mucho dos ficheros. Tamaño máximo por fichero: 100, 200 (por defecto), 500 o 1000 KB.
  - **Formato:** un registro por línea, con los campos siempre en el mismo orden y sin nombres de campo: fecha y hora (ISO 8601 con milisegundos y zona), nivel, evento y datos del evento. Los datos opcionales van como `clave=valor`. La traza de un error va en líneas que empiezan por tabulador.
  - **Niveles:** ERROR (por defecto: fallos de guardado y de lectura, ficheros que no se abren, una excepción no controlada, el arranque), INFO (además: medalla ganada, desafío enviado y desafío recibido) y DEBUG (además: partida ganada o perdida, con su semilla, nivel, retos, jugadas, mínimo, pistas y tiempo).
  - **Qué no lleva:** el nombre del jugador ni el de quien desafía, el texto de las partidas, las jugadas, los nombres de ficheros ni las rutas. De una excepción solo guarda la clase y la traza, nunca su mensaje.
  - **El registro no añade permisos:** ni de Android ni de red. Se escribe en las carpetas que la app ya usa y no sale del dispositivo salvo con «Enviar registro», que usa el menú Compartir (Android) o el diálogo de guardar (escritorio) de «Enviar partida».
  - **Pantalla avanzada:** un doble toque (doble clic) en el título «Ajustes» la abre. No tiene botón en el menú, porque es para el autor y no para los padres. Tiene: nivel del registro, tamaño del registro, ver las últimas 100 líneas, enviar el registro, borrar el registro (con confirmación), datos técnicos (versión de la app, sistema, dispositivo y carpeta de datos), «Abrir todo» (32) y restablecer los ajustes (con confirmación; conserva el nombre y no toca partidas, estadísticas ni registro).
  - **Enviar registro** (movido aquí el 29-11-2026; antes estaba al final de Ajustes): botón de la pantalla avanzada, con una línea que dice «Para pedir ayuda si algo falla. No lleva su nombre ni sus partidas.» El autor explica el doble toque cuando pide el registro.
- **Pestañas** (decidido el 29-11-2026, fase 8d). Había demasiadas opciones en una sola lista y costaba encontrar una. Ahora hay tres pestañas grandes, con icono y palabra, y solo se ven las opciones de la elegida. Ajustes se abre siempre en «Partida». Al volver de la pantalla avanzada o al girar el móvil se conserva la pestaña.
  - Cada fila tiene un icono, un título corto y una línea de ayuda. Los iconos se dibujan en código (como los de la mejora 22), sin emojis. Las filas, en este orden:

    | Pestaña | Título | Ayuda |
    |---|---|---|
    | Partida | Tablero | Tamaño del tablero. |
    | Partida (con 3x3) | Piezas | Cuántas piezas. |
    | Partida (con 4x4) | Agujeros | Casillas que no se usan. |
    | Partida | Dificultad | Para partidas nuevas. |
    | Partida | Personalizado | Elegir retos y tiempo. Sin medallas. (En 4x4: «Elegir el tiempo. Sin medallas.») |
    | Partida (con Personalizado y 3x3) | Retos | Cuántos por partida. |
    | Partida (con Personalizado) | Tiempo | Límite en cada reto. |
    | Partida (con Tiempo) | Ritmo | 60 s + 30 s por jugada. Relajado: doble. Difícil: mitad. |
    | Partida | Peones | Salen en partidas nuevas. |
    | Partida | A ciegas | El Reto se tapa a los 5 s. |
    | Partida | Tu nombre | Solo letras y números, hasta 10 (bajo el campo) |
    | Ayudas | En su sitio | Marca las piezas colocadas. |
    | Ayudas | Mínimo | Jugadas mínimas del reto. |
    | Ayudas | Faltan | Jugadas para resolver. |
    | Ayudas | Pista suave | Primero señala la pieza. |
    | Ayudas | Explicación | Sale en la próxima partida. |
    | Aspecto | Sonido | Efectos y canción. |
    | Aspecto | Animaciones | Piezas y celebraciones. |
    | Aspecto (solo si el dispositivo vibra) | Vibración | Vibra al mover. |
    | Aspecto | Modo claro | Fondo claro. |
    | Aspecto | Alto contraste | Manda sobre el modo claro. |
- Sonido y Animaciones (9) se añaden en la versión 1.2, activadas por defecto. El resto de opciones que dan información empiezan desactivadas.
- Cada opción nueva se añade a esta pantalla. La pantalla vacía no se construye antes de tener una opción.
- **Hecho** en la versión 1.1 (`SettingsScreen.kt`, `Settings` en `core`): una fila grande por opción, que se toca entera, y cada cambio se guarda en el momento. Ficheros: `ajustes.json` junto a `partida.json` (Android: archivos privados; escritorio: la misma carpeta que la partida).

### 10.26 Menú principal (mejora 26)
**Menú principal** (propuesta del 20-11-2026). La pantalla de inicio con: Continuar (si hay partida guardada), Nueva partida y Ajustes. Con la mejora 3 añade Mis partidas (versión 1.4: Continuar, Reto del día, Nueva partida, Mis partidas y Ajustes; «Abrir partida» y «Estadísticas» pasan a Mis partidas), y con la 16 añade Reto del día (**hecho** en la versión 1.3, entre Continuar y Nueva partida), y con la 27 añade «Ayuda», bajo «Ajustes» y del mismo tamaño (versión 3.4). Con la 32 añade «Viaje», entre «Mis partidas» y «Ajustes». Lleva la dedicatoria (23). **En parte hecho** en la versión 1.1 (`MenuScreen.kt`): imagen, dedicatoria y los botones Continuar (si hay partida guardada), Nueva partida y Abrir partida (§8). En apaisado, la imagen va a la izquierda y los botones a la derecha. El botón Ajustes llegó con la pantalla de ajustes (25). **Hecho** en la versión 1.1.

### 10.27 Ayuda y acerca de (mejora 27)
**Ayuda y acerca de** (propuesta del 20-11-2026; contenido decidido el 1-12-2026, versión 3.4). Lo que más preguntan quienes prueban el juego es cómo se come una pieza: las piezas no se comen. También cuestan el peón y los agujeros.
- **Cómo se abre.** Botón «Ayuda» en el menú (26), bajo «Ajustes» y del mismo tamaño. No hay acceso desde la pantalla de juego. «Volver» y Atrás vuelven al menú.
- La pantalla se desplaza, en vertical y en apaisado. Cada sección tiene un título que el lector de pantalla anuncia como encabezado. Las secciones, en este orden:
  1. **Las piezas no se comen** (destacada, con un marco). «Todas las piezas son del mismo equipo. No se puede mover a una casilla ocupada. Una pieza tampoco salta por encima de otra, salvo el caballo.» Ejemplo: torre en `a1` y alfil en `b1` (3x3): la torre solo puede ir a `a2` y `a3`.
  2. **El objetivo.** «Hay dos tableros. El Reto es el modelo y no se toca. El Juego es su tablero. Deje el Juego igual que el Reto, con los menos movimientos posibles. Dos piezas iguales valen igual: da lo mismo cuál de las dos torres va a cada casilla.»
  3. **Cómo se mueve cada pieza.** Un mini tablero 3x3 por pieza, con la pieza y las casillas a las que puede ir marcadas, y una frase:
     - Rey en `b2`: «El rey se mueve una casilla en cualquier dirección.» Marca las 8 casillas.
     - Dama en `a1`: «La dama se mueve en línea recta o en diagonal, tantas casillas como quiera.» Marca `a2`, `a3`, `b1`, `c1`, `b2` y `c3`.
     - Torre en `a1`: «La torre se mueve en línea recta, tantas casillas como quiera.» Marca `a2`, `a3`, `b1` y `c1`.
     - Alfil en `b2`: «El alfil se mueve en diagonal, tantas casillas como quiera.» Marca `a1`, `c1`, `a3` y `c3`.
     - Caballo en `a1`: «El caballo salta en forma de L: dos casillas en una dirección y una de lado. Salta por encima de las piezas. En el centro del tablero 3x3 no se puede mover.» Marca `b3` y `c2`.
     - Peón en `b2`: «El peón se mueve una casilla hacia arriba o hacia abajo. Solo sale con la opción «Peones».» Marca `b1` y `b3`.
  4. **Tableros 4x4 y agujeros.** «En 4x4 puede haber agujeros: casillas que no existen. Ninguna pieza se para en un agujero. La dama, la torre y el alfil no lo cruzan. El caballo salta por encima.» Dos mini tableros 4x4 con un agujero en `b2`: torre en `b4` (marca `a4`, `c4`, `d4` y `b3`; no llega a `b1`) y caballo en `b1` (marca `a3`, `c3` y `d2`).
  5. **Ayudas en la partida** (§6, §7 y mejoras 14, 30 y 31).
     - «Pista: el juego hace por usted una jugada de la mejor solución. Cuenta como una jugada.»
     - «Pista suave (opción de Ajustes): primero señala la pieza. Pulse otra vez y la mueve.»
     - «Mirar (solo en una partida a ciegas): enseña el Reto 3 segundos. Suma 1 jugada.»
     - «Deshacer: vuelve atrás la última jugada y la resta. Una pista deshecha sigue contando.»
     - «Estrellas de cada reto: 3 con el mínimo de jugadas, 2 con hasta 2 de más y 1 con más. Con alguna pista, 2 como máximo.»
  6. Botón **«Ver los primeros pasos otra vez»**. Vuelve a activar la explicación de primeros pasos (8), como la fila «Explicación» de Ajustes. Debajo, mientras está activada, dice «Saldrán en la próxima partida».
  7. **Acerca de.** «AMA · Ajedrez Maestro y Aprendiz», «Versión» con el valor de `ama.version`, la dedicatoria (23) si existe y «Letras: Nunito y Playfair Display, con licencia SIL Open Font License 1.1.» (`docs/licencias/`). No hay más créditos.
- **Los mini tableros salen de las reglas** (`HelpExamples` en `core`), no se dibujan a mano: las casillas marcadas son las jugadas legales de la pieza. Se dibujan con el tema de tablero del jugador (32) y no se pueden tocar. El lector de pantalla lee cada uno como una frase, por ejemplo «Torre en a1. Puede ir a a2, a3, b1 y c1.».
- El modo demo (8) queda para después de la prueba con los padres (fase 10), si hace falta.

### 10.28 Dificultad (mejora 28)
**Dificultad** (decidido el 20-11-2026). Opción de ajustes (25) para las partidas nuevas, porque el juego era demasiado fácil para los padres. Cada nivel es un paquete:

| Nivel | Mínimos | Retos | Tiempo máximo |
|---|---|---|---|
| Fácil (por defecto, el de siempre) | tabla de §5 | 7 | no |
| Normal | §5 | 7 | relajado |
| Difícil | §5 | 10 | normal |
| Experto | §5 | 10 | difícil |

- **Tiempo de los niveles** (cambiado el 29-11-2026, tras las pruebas de la 3.x): hasta entonces Normal no tenía tiempo, Difícil era relajado y Experto normal. La fórmula del tiempo (mejora 2) no cambia. En 4x4 se añade el 25 %. Una partida guardada conserva el tiempo con el que empezó.

- **Botones del nivel** (21-11-2026): en Ajustes los cuatro niveles son botones de color, de verde (Fácil) a rojo (Experto), con 1 a 4 barras como icono, porque los nombres se cortaban en 360 dp. El nivel elegido lleva un borde claro y la línea de debajo dice su nombre, los retos y el tiempo: «Difícil: 10 retos · tiempo normal». El lector de pantalla dice el nombre de cada nivel.
- **Personalizado:** un interruptor deja elegir a mano el número de retos y el tiempo máximo (mejora 2), con los mínimos del nivel elegido. Tope de retos: Fácil 20, Normal 15, Difícil 12, Experto 10, porque con más retos el sorteo falla casi siempre.
- En Difícil y Experto no salen los conjuntos de piezas QRRBB y KRRBB (en las letras de §9, `DTTAA` y `RTTAA`): con dos torres y dos alfiles ningún tablero está a más de 7–10 jugadas y casi todos los intentos se descartan.
- En 4x4 el nivel fija también el número de retos (mejora 29). «Personalizado» solo deja elegir el tiempo máximo.
- La partida guardada no lleva el nivel: se deduce de sus rangos. El nivel es una regla de la partida y no cambia al abrirla otra persona.
- Un fichero de ajustes de la versión 1.6 con otro número de retos o con tiempo máximo pasa a Personalizado en nivel Fácil.
- Con peones el sorteo falla algo más; se mide antes de dar el nivel por bueno.

### 10.29 Tableros grandes (mejora 29)
**Tableros grandes** (decidido el 29-11-2026, versión 3.0).

<img src="manual/img/tablero-4x4.png" alt="Partida en un tablero de 4x4 con un agujero, un peón y tiempo máximo" height="420">

- **Tamaños:** 3x3 (por defecto) y 4x4, siempre cuadrados (§1). Son una opción de ajustes (25), «Tablero». Solo afecta a las partidas nuevas. El 4x4, las 6 piezas y los agujeros se ganan en el Viaje (32).
- **Piezas:** 5 en los dos tableros. En 3x3 se puede elegir 6, con la opción de ajustes «Piezas» (5 o 6; 5 por defecto). Mismos máximos por tipo (§2). La opción «Peones» sigue en los dos tableros. Con 4x4 la fila «Piezas» no sale y las partidas tienen 5.
- **Retos en 4x4:** los fija el nivel: 7 en Fácil y Normal, 10 en Difícil y Experto. Con «Personalizado» solo se elige el tiempo máximo. Una partida «Personalizado» no cuenta para medallas (mejora 11).
- **Conjuntos en 4x4:** Difícil y Experto excluyen además `RDTCC`, `RDTAC` y `RDTTC` (§2). Alcanzan casi el doble de tableros que los demás y crear la partida tardaba de 2,6 a 3,6 s (medido antes de programar: [ARQUITECTURA.md](ARQUITECTURA.md), sección 10).
- **Límite:** crear una partida debe tardar menos de 2 s en el móvil.
- **Agujeros** (§3): de 0 a 2, solo en 4x4. Son una opción de ajustes, «Agujeros» (0 por defecto). Los sortea la semilla, una vez por partida, entre las 16 casillas (§5).
- **Primer Juego, rangos y orden del sorteo:** §4 y §5.
- **Tiempo máximo:** un 25 % más en 4x4 (mejora 2). **Medallas y distintivos:** mejora 11. **Mejores partidas:** mejora 21. **Guardado:** §8.
- **Reto del día** (16): no cambia. Sigue en 3x3, con 5 piezas y sin agujeros, sea cual sea la opción.
- **Jugar otra vez** y los desafíos usan el tablero, los agujeros y las piezas de la partida original, no los ajustes.
- Mis partidas, el visor, la comparación y el texto compartido dicen «4x4» en una partida de ese tamaño.
- **Espera al crear una partida.** Si «Nueva partida» tarda más de 0,3 s, el menú muestra un reloj de arena, sin texto. Si tarda menos, no muestra nada.
- Mientras se crea la partida, los botones del menú están apagados.
- Girar el teléfono mientras se crea la partida no la cancela: la creación empieza otra vez y la partida se abre (§8).
- El reloj está en una tarjeta en el centro de la pantalla, por encima del menú. Así se ve también en apaisado y el menú no se mueve.
- Es un dibujo fijo, sin animación. Es igual con «Animaciones» activadas o desactivadas.
- El lector de pantalla dice «Creando la partida».
- Abrir o continuar una partida y «Reto del día» no muestran el reloj.
- El reloj de arena sustituye al texto «Creando la partida…» que proponían las notas del rediseño (decidido el 29-11-2026).
- **Hecho** (`Hourglass.kt`, `MenuScreen.kt`). Visto en capturas de escritorio. Falta probarlo en el móvil.

### 10.30 Reto a ciegas (mejora 30)
**Reto a ciegas** (decidido el 29-11-2026, versión 3.1).
- Opción de ajustes (25), «A ciegas», **desactivada** por defecto. Se gana en el Viaje (32). Es una regla de la partida: se copia al guardado al empezar (campo `blind`, §8). «Jugar otra vez» y los desafíos la conservan. El reto del día nunca es a ciegas.
- Al empezar cada reto, el Reto se ve **5 s** y después se tapa. El tablero tapado se ve vacío (con sus agujeros) y lleva el botón **«Mirar»**.
- «Mirar» enseña el Reto **3 s** y **suma 1 jugada** (evento `?`). Mientras el Reto se ve, el botón no está.
- Al final de cada vista (los 5 s y los 3 s), las piezas del Reto **se apagan una tras otra**, en orden de lectura: la fila de arriba primero, de izquierda a derecha. Cada pieza se apaga en 0,4 s. El apagado empieza 1,2 s antes de tapar el Reto y acaba justo al taparlo. Por eso las primeras piezas se ven un poco menos. Con «Animaciones» desactivadas (9), el Reto se tapa de golpe (decidido el 30-11-2026).
- Una mirada no se puede deshacer ni rehacer, y reiniciar el reto no la quita del contador, como una pista. No es una pista: no cambia el contador de pistas.
- Los 5 s gratis se repiten si el jugador vuelve a un reto sin ningún evento (al abrir la partida, al girar el móvil o al volver a la aplicación). Con algún evento, el Reto aparece tapado. Por eso girar el móvil durante «Mirar» corta la mirada, y la jugada pagada no se devuelve (decidido el 29-11-2026).
- Con el reto resuelto, la partida terminada o perdida, el Reto se ve siempre.
- Los segundos no se guardan. El reloj del tiempo máximo corre igual.
- Las ayudas (15, 1, 19) siguen funcionando. Medallas y estadísticas cuentan igual.
- El visor de jugadas dice «Mirar» en ese paso. En una partida a ciegas sin terminar, el visor **no enseña el Reto del reto en curso**: si no, se podría mirar gratis. El Reto lleva el mismo velo que en la partida, sin «Mirar», y el texto «Reto tapado», que también dice el lector de pantalla (decidido el 29-11-2026). Los retos ya resueltos y las partidas terminadas o perdidas se ven enteros. Mis partidas dice «A ciegas».

### 10.31 Pista suave (mejora 31)
**Pista suave** (decidido el 29-11-2026, versión 3.1).
- Opción de ajustes (25), «Pista suave», **desactivada** por defecto. Cambia lo que hace el botón «Pista»; no es una regla de la partida.
- Con la opción, «Pista» **señala** la pieza que la pista movería (§6) y no mueve nada. Con la pieza ya señalada, «Pista» hace la jugada como una pista normal. Así el jugador nunca se queda atascado.
- Con la pieza señalada, el botón «Pista» dice **«Mover»** y lleva un marco naranja, como la pieza. Así el jugador sabe que puede pulsar otra vez. Cuando el tablero cambia, vuelve a decir «Pista» (decidido el 29-11-2026).
- La pista suave **suma 1 al contador de pistas** y 0 a las jugadas (evento `~`). Por eso el reto tiene 2 estrellas como máximo (14) y la partida no es perfecta (11).
- La señal dura hasta que el tablero cambia. Se conserva al cerrar y abrir la partida: sale del historial. Si el jugador desactiva «Pista suave» con una señal en pantalla, la señal se ve igual y el botón dice «Mover» con su marco naranja, hasta que el tablero cambie (decidido el 1-12-2026).
- No se puede deshacer ni rehacer, y no anula un rehacer pendiente, porque no cambia el tablero.
- El visor de jugadas dice «Pista suave» y señala la pieza.

### 10.32 Viaje con premios (mejora 32)
**Viaje con premios** (decidido el 29-11-2026, versión 3.2; desbloqueos en la 3.2.2; temas nuevos en la 3.2.3).

<img src="manual/img/viaje.png" alt="Pantalla Viaje con las estrellas, los temas de tablero y los premios que faltan" height="420">

- Pantalla «Viaje», con botón en el menú (26). Enseña las estrellas conseguidas y una sola escalera con todos los premios.
- **Estrellas del viaje:** la suma de las estrellas (14) de las partidas que cuentan para las medallas (11): ganadas, de un paquete de nivel o reto del día, y no repetidas. Se calculan desde las estadísticas (21), como las medallas. No hay fichero nuevo, y borrar una partida no las quita.
- **Premios** (decidido el 29-11-2026). Son temas de tablero y variantes del juego:

  | Estrellas | Premio | Tipo |
  |---|---|---|
  | 0 | Tema «Azul» y tablero 3x3 con 5 piezas | Desde el inicio |
  | 15 | Tema «Madera» | Tema |
  | 30 | 6 piezas (29) | Variante |
  | 50 | Tablero 4x4 (29) | Variante |
  | 75 | Agujeros (29) | Variante |
  | 100 | Tema «Mármol» | Tema |
  | 130 | Peones (7) | Variante |
  | 170 | A ciegas (30) | Variante |
  | 220 | Tema «Acero y bronce» | Tema |
  | 280 | Tema «Nácar y ébano» | Tema |

  Los números se revisan al probarlo con partidas reales. Sustituyen a las etapas de la versión 3.2, que no bloqueaban nada.
  «Acero y bronce» sustituye a «Azulejo», y «Nácar y ébano» es nuevo (decidido el 30-11-2026). «Acero y bronce» tiene casillas claras de acero cepillado y oscuras de bronce. «Nácar y ébano» tiene casillas claras de nácar con un brillo irisado y oscuras de ébano con veta.
- **Variante cerrada.** No se puede elegir en Ajustes. Su opción se ve apagada y dice «Faltan N estrellas». El lector de pantalla dice que está bloqueada y cuántas estrellas faltan. Si los ajustes piden una variante cerrada, la partida nueva usa el valor por defecto, como con un tema no ganado. Los ajustes guardados también toman ese valor por defecto al abrir la aplicación y al desactivar «Abrir todo». Lo mismo vale para el tema de tablero: un tema no ganado vuelve a «Azul» en los ajustes guardados. Así una variante o un tema nunca se activa sola al ganar su premio (decidido el 30-11-2026, versión 3.2.5; los temas, el 1-12-2026, versión 3.2.6). Si no se pueden leer las estadísticas al abrir la aplicación, los ajustes guardados no se tocan hasta que se puedan leer (1-12-2026, versión 3.2.6).
- **Nunca se bloquean:** las ayudas (1, 15, 19, 31), el aspecto, el sonido y la accesibilidad (9, 13, 20), la dificultad y «Personalizado» (28), y el reto del día (16).
- **Partidas que ya existen.** Continuar, abrir una partida, «Jugar otra vez» y los desafíos usan la configuración de la partida, también con variantes cerradas.
- **«Abrir todo»** (para el autor). Es una opción de la pantalla avanzada (25), **desactivada** por defecto. Abre todas las variantes y todos los temas. No cambia las estrellas, ni las medallas, ni los avisos. «Restablecer ajustes» la desactiva. Al desactivarla, las variantes y el tema que siguen cerrados vuelven a su valor por defecto en los ajustes guardados.
- **Premios de color:** los temas de tablero cambian los colores y el dibujo de las casillas. El marco, las piezas y las marcas no cambian. Excepción (decidido el 29-11-2026): en los temas distintos de Azul, la marca de piezas en su sitio (15) lleva además una línea oscura por dentro, porque el verde se ve mal sobre el mármol verde o la madera clara.
- El tema se elige en la pantalla «Viaje» y se guarda en los ajustes (25). «Restablecer ajustes» vuelve a «Azul». Un tema no ganado no se puede elegir; si los ajustes lo piden, se usa «Azul», y los ajustes guardados también pasan a «Azul».
- **Tema cerrado** (decidido el 30-11-2026). En «Viaje», un tema no ganado es una sorpresa: su fila dice solo «Nuevo tema» y «Se gana con N estrellas». No enseña el nombre del tema ni la muestra del tablero. Se ve apagada, como una variante cerrada. El lector de pantalla lee los mismos dos textos. Con «Abrir todo» se ven todos los temas con su nombre.
- Con «Alto contraste» (20) el tablero es siempre el «Azul» plano.
- **Aviso de premio nuevo** (decidido el 29-11-2026). Si las estrellas de una partida ganan uno o más premios, el resumen final lo avisa. El aviso dice «¡Premio nuevo!» (o «¡Premios nuevos!»). De un tema muestra una muestra del tablero y su nombre, y dice «Se elige en «Viaje».». De una variante muestra su nombre y dice «Se activa en «Ajustes».». Ningún premio se elige ni se activa solo. El resumen de esa partida repite el aviso al abrirse otra vez, como el de las medallas. Con «Alto contraste», la muestra es el «Azul» plano.

### 10.33 Rincón secreto y carta (mejora 33)
**Rincón secreto y carta** (decidido el 21-11-2026; reglas del 1-12-2026, versión 3.3).
- **Cómo se abre.** 7 toques seguidos en la dedicatoria del menú (23) abren la pantalla «Rincón secreto». Entre dos toques pasan como mucho 2 s. Si pasan más, la cuenta empieza otra vez desde ese toque.
- Sin dedicatoria, los toques van a la imagen del menú.
- El contador vive en memoria: no se guarda. Salir del menú o girar el móvil lo pone a cero.
- **Halo** (decidido el 20-12-2026). Sin tocar, no se ve nada. Cada toque enciende más un halo dorado detrás de la dedicatoria (o de la imagen), que además crece un poco. El halo está completo en el toque 6; el 7 abre el Rincón. Si pasan más de 2 s sin tocar, el halo se apaga. Se ve todo el año. Sin Animaciones (9), cambia sin transición.
- No hay sonido ni vibración. El lector de pantalla no presenta la dedicatoria como un botón.
- **Rincón secreto.** Título «Rincón secreto» y dos botones grandes: «Carta» y «Puzle» (34). «Volver» y Atrás vuelven al menú. Desde la carta y el puzle, «Volver» y Atrás vuelven al Rincón.
- **Carta.** Un texto del autor con fotos, que se desplaza. La pantalla tiene el título «Carta». Una línea en blanco separa dos párrafos.
- **Textos con dedicatoria** (decidido el 20-12-2026). Si `ama.dedication` (23) tiene un valor, el botón «Carta» dice «Mensaje» y la pantalla de la carta no tiene título. El botón «Vídeo» (37) y el título de su pantalla dicen «Mi pequeño homenaje». En el resto de este documento, «Carta» y «Vídeo» nombran esos botones. Además, los botones del Rincón son de estilo rococó. El de «Mensaje» es un sobre lacrado, con un caballo en el sello y sin texto (el lector de pantalla dice «Mensaje»). «Puzle» y «Mi pequeño homenaje» son de terciopelo, con doble marco dorado, volutas y letra con adornos. «Volver» no cambia. Con alto contraste son los botones normales.
- Un párrafo que solo dice `[foto: nombre.jpg]` pone esa foto en ese sitio. Si la carta tiene alguno, solo salen las fotos nombradas así. Un nombre que no es una foto no se ve.
- Sin ninguno, salen todas las fotos, en orden alfabético, repartidas por igual entre los párrafos: la foto número *j* (de 1 a *F*) va detrás del párrafo número *j* × *P* ÷ (*F* + 1), redondeado hacia abajo y como mínimo 1 (*P* párrafos y *F* fotos). Con 6 párrafos y 2 fotos, detrás del 2 y del 4.
- **Contenido personal.** La carta, las fotos, las fechas (35) y la canción (9) no están en el repositorio. Están en la carpeta `personal/`, que Git ignora. Sin ella, la aplicación lleva un contenido de ejemplo, sin nombres reales (`personal-ejemplo/`). El formato está en `personal-ejemplo/LEEME.md`.
- **Errores.** Si la carta no se puede leer o está vacía, la pantalla dice «La carta no se puede abrir». Una foto que no se puede leer no se ve. El registro de errores (25) solo apunta el código del fallo, nunca un nombre de fichero ni un texto de la carta.
- El Rincón no cuenta para nada: ni estadísticas (21), ni medallas (11), ni Viaje (32).

### 10.34 Puzle deslizante (mejora 34)
**Puzle deslizante** (decidido el 21-11-2026; reglas del 1-12-2026, versión 3.3).
- Una foto cortada en 3x3: 8 fichas y un hueco abajo a la derecha. Se usa el cuadrado del centro de la foto.
- **Foto.** Sirven todas las fotos del contenido personal (33). El jugador elige una entre sus miniaturas. Con una sola foto, el puzle se abre directamente. Sin fotos, el Rincón dice «No hay fotos para el puzle».
- **Mover.** Tocar una ficha junto al hueco (arriba, abajo, a la izquierda o a la derecha) la pasa al hueco. Tocar otra ficha no hace nada.
- **Desorden.** Se parte de la solución y se hacen 60 movimientos al azar con una semilla (`SeededRandom`). Un movimiento nunca deshace el anterior. Si después el puzle está resuelto, se sigue moviendo hasta que no lo esté. Así siempre tiene solución y nunca empieza resuelto. La misma semilla da el mismo desorden. Cada desorden usa una semilla nueva.
- **Pista.** El botón «Pista» hace la jugada que deja el puzle más cerca de la solución. La distancia sale de un BFS sobre los 181.440 estados que se pueden alcanzar. Si hay varias, mueve la ficha de la casilla con el índice más bajo (en orden de lectura: la fila de arriba primero, de izquierda a derecha). Cuenta como un movimiento.
- **Desordenar.** El botón «Desordenar» hace un desorden nuevo y pone el contador a 0.
- La pantalla enseña el contador «Movimientos: N» y la foto entera en pequeño, como modelo. Si la foto no se puede leer, cada ficha lleva su número y la pantalla dice «La foto no se puede abrir».
- **Resuelto.** El puzle dice «¡Puzle resuelto!», la ficha que falta ocupa el hueco y la foto se ve entera. Cae confeti (con Animaciones, 9) y suena el sonido de partida terminada (con Sonido). Las fichas ya no se mueven y «Pista» queda apagado. «Desordenar» empieza otro.
- Girar el móvil conserva el puzle y el contador. Salir del puzle lo olvida: no se guarda. No cuenta para estadísticas, medallas ni Viaje.

### 10.35 Sorpresa en fechas (mejora 35)
**Sorpresa en fechas** (decidido el 21-11-2026; reglas del 1-12-2026, versión 3.3).
- Las fechas están en el fichero `fechas.txt` del contenido personal (33). Una línea por fecha: día y mes (`dd-mm`), un espacio y el texto de la felicitación. Por ejemplo: `25-12 ¡Feliz Navidad!`.
- Las líneas vacías y las que empiezan por `#` no cuentan. El día y el mes pueden tener una o dos cifras (`5-1`). Una línea mal escrita (una fecha que no existe, o sin texto) se ignora. El 29-02 vale: solo sale en los años bisiestos.
- Si la fecha de hoy (la fecha local del aparato, como en el reto del día, 16) está en el fichero, el menú muestra el texto encima de la dedicatoria. Si la fecha está en varias líneas, muestra todos sus textos, uno debajo de otro, en el orden del fichero.
- Al abrir la aplicación, cae confeti sobre el menú una vez (2 s). Girar el móvil o volver al menú el mismo día no lo repite. Si el día cambia con la aplicación abierta, el texto y el confeti son los del día nuevo: salen la primera vez que el jugador vuelve al menú o a la aplicación ese día (decidido el 22-12-2026). Con Animaciones desactivadas (9), solo se ve el texto.
- Si el fichero no se puede leer, no hay sorpresa y el menú sigue igual.
- El reto con forma de corazón queda fuera (decidido el 1-12-2026).

### 10.36 Piezas rivales (mejora 36)
**Piezas rivales** (idea del 1-12-2026, sin versión). 1 o 2 piezas de otro color que sí se pueden capturar y dan más puntos. **Abierta:** cambia §3 (hoy no hay capturas), el generador (§5), el BFS y la puntuación (§7). Se estudia después de la entrega a los padres.

### 10.37 Vídeo en el Rincón secreto (mejora 37)
**Vídeo en el Rincón secreto** (decidido el 20-12-2026; versión 3.5).
- **Botón.** El Rincón secreto (33) tiene un tercer botón grande, «Vídeo», junto a «Carta» y «Puzle». Con dedicatoria cambian los textos (33). Sin el fichero `personal/video.mp4`, el botón no sale.
- **Reproducción.** El vídeo se reproduce dentro de la aplicación, sin programas ni dependencias nuevas. La música del menú para mientras suena el vídeo. «Volver» y Atrás vuelven al Rincón. Al tocar el vídeo salen los controles (pausa y barra de tiempo).
- **Contenido.** El vídeo es `personal/video.mp4` (H.264 y AAC; recomendado 720p). Dura 1 minuto. `preparePersonal` lo copia junto al resto del contenido personal (33).
- **Escritorio.** De momento, el botón no sale en escritorio.
- **Errores.** Si el vídeo no se puede abrir, la pantalla dice «El vídeo no se puede abrir». El registro de errores (25) solo apunta el código del fallo, nunca un nombre de fichero.
- El vídeo no cuenta para nada: ni estadísticas (21), ni medallas (11), ni Viaje (32).

### 10.38 Imagen personal (mejora 38)
**Imagen personal como icono y pantalla principal** (decidido el 20-12-2026; versión 3.5).
- **Fichero.** La imagen es `personal/imagen.png`, que Git ignora. Sin ella, la aplicación usa la imagen y el icono de siempre.
- **Pantalla principal.** La imagen sustituye a la del menú principal, la que sale en la pantalla de presentación (`presentation.png`).
- **Icono de Android.** La compilación genera el icono adaptativo desde la misma imagen, en cada densidad (108 dp de capa, con la imagen al 90 % y sin deformar: una imagen que no es cuadrada se centra). El fondo sigue siendo el azul marino de `ama_navy`.
- **Escritorio.** Fuera de esta versión. El icono de escritorio no cambia.
- **Sin nombres en Git.** La imagen tiene los nombres de la familia. Nunca entra en Git, ni en `personal-ejemplo/`, ni en los recursos de `commonMain`.
- **Errores.** Si la imagen no se puede leer, la compilación falla con un aviso sin nombre de fichero.

### 10.39 Escritorio y versión visible (mejora 39)
**Escritorio y versión visible** (decidido el 21-12-2026; versión 3.5.1).
- **Título de la ventana.** «AMA: Ajedrez Maestro y Aprendiz — » y la versión (en desarrollo, «desarrollo»). Si `ama.title.names` existe en `local.properties` (git-ignorado), el título es «AMA: Ajedrez » seguido de esos nombres, y la versión. Los nombres nunca se escriben en el repositorio.
- **Instalador de escritorio.** Se llama «AMA» (el paquete de Linux, «ama»). La identidad interna `app.zor.ama` y el `upgradeUuid` no cambian.
- **Versión en el menú.** Una línea pequeña al final del menú: «Versión X.Y.Z». Sale en Android y en escritorio.
- **Ventana.** Tamaño inicial de 1100 x 800 dp como mucho (el 90 % de la pantalla si es menor), centrada. Tiene un tamaño mínimo para que el menú no se corte.
- **Tecla Esc (escritorio).** Hace lo mismo que el botón Atrás de Android. Con una pregunta abierta, cierra solo la pregunta. En el menú no hace nada y nunca cierra la aplicación.
- **Teclas de desplazamiento (escritorio).** Flechas arriba y abajo, Re Pág, Av Pág, Inicio y Fin desplazan las pantallas con barra. Cada pantalla que se desplaza muestra una barra visible a la derecha. En las pantallas de lectura (Ayuda, Estadísticas, Medallas, Carta, resumen y comparación), las flechas desplazan primero el texto. En Android no hay barra.
- **Flechas y selección (escritorio).** Las flechas mueven el foco entre botones; Intro y Espacio pulsan. En el tablero, las flechas mueven un cursor de casilla; Intro o Espacio hacen lo mismo que tocar esa casilla (`GameState.onTap`). El botón o la casilla con el foco tiene un anillo dorado. El anillo solo se ve después de usar una flecha o el tabulador, y se quita con un clic. En el borde del tablero, una flecha sin nada en esa dirección no mueve el cursor.

### Orden de implementación
Las versiones que agrupan estas mejoras están en `CHANGELOG.md`.
El número de cada mejora es su identificador y no cambia. Esta tabla da el orden de trabajo. Criterios: primero lo visual y sencillo, después las dependencias y el aporte al juego. La 6 está hecha y la 12 está unida a la 9. Las mejoras 25 a 27 son las pantallas de menú, ajustes y ayuda.

| Orden | Mejora | Motivo |
|---|---|---|
| 1 | 26. Menú principal | Visual. Es la puerta de entrada de todo lo demás. Continuar, Nueva partida y Abrir partida ya están (fase 7). |
| 2 | 23. Dedicatoria | Visual y trivial. Va en el menú. |
| 3 | 25. Pantalla de ajustes | Visual. Las demás opciones cuelgan de ella. Se construye junto a la primera opción (15). |
| 4 | 15. Piezas en su sitio | Visual y sencilla. Primera opción de la pantalla de ajustes. Desactivada por defecto. |
| 5 | 1. Mínimo del reto | Sencilla: el reto ya lleva su mínimo (`Challenge.minMoves`). |
| 6 | 14. Estrellas | Visual. Se calcula con el contador y el mínimo. |
| 7 | 13. Modo claro y oscuro | Visual. `Theme.kt` ya tiene los colores. Segunda opción de ajustes y base del alto contraste (20). |
| 8 | 9. Sonido y animaciones | Visual. Usa las estrellas para el sonido del mínimo. El sonido necesita código por plataforma. |
| 9 | 19. Jugadas que faltan | Sencilla: un BFS desde el Juego actual. Opción de ajustes. |
| 10 | 16. Reto del día | Sencilla: semilla a partir de la fecha. Da mucho valor a dos jugadores sin red. Entra en el menú. |
| 11 | 17. Compartir resultado | Completa la 16. Reutiliza el menú Compartir de §8. Incluye las estrellas. |
| 12 | 18. Reiniciar el reto | Regla del contador decidida. |
| 13 | 24. Guardado automático | Base de la 3, la 21 y la 4. |
| 14 | 3. Varias partidas | Necesita el guardado automático. Añade Mis partidas al menú. |
| 15 | 21. Estadísticas | Necesita varias partidas guardadas. |
| 16 | 4. Ver y repetir partidas | Necesita varias partidas guardadas. |
| 17 | 2. Tiempo y número de retos | Opciones de ajustes. La fórmula del tiempo está decidida. |
| 18 | 10. Aviso de tiempo | Necesita la 2 y la 9. |
| 19 | 20. Accesibilidad | Opciones de ajustes. Reutiliza los temas de la 13. |
| 20 | 22. Rehacer | Poco aporte. |
| 21 | 11. Medallas | Necesita las estrellas (14) y las estadísticas (21). |
| 22 | 27. Ayuda y acerca de | Aporta poco. Sencilla: reutiliza el texto de las reglas. Con ella el menú gana el botón Ayuda. |
| 23 | 8. Tutorial | Mucho aporte, pero enseña la interfaz. Se hace cuando la interfaz ya no cambia mucho. |
| 24 | 7. Peones | Cambia el `core`: generador, guardado y dibujo. Es independiente, pero grande. |
| 25 | 5. Multijugador | La más grande. Necesita la 3, la 16, la 17 y la 21. Se hace como «desafío» sin perfiles (versión 2.1). |
| — | 28. Dificultad | Pedida por el autor tras jugar la 1.6. Versión 2.0, con los peones. |
| — | 33, 34 y 35. Sorpresas | Versión 3.3. El regalo personal: carta, puzle con fotos y fechas. El contenido personal queda fuera del repositorio. |
| — | 36. Piezas rivales | Idea sin versión. Se estudia después de la entrega a los padres. |
| — | 37. Vídeo en el Rincón | Versión 3.5. Botón en el Rincón secreto (33). Sin `personal/video.mp4` no sale. |
| — | 38. Imagen personal | Versión 3.5. `personal/imagen.png` sustituye a la imagen del menú y genera el icono de Android. |

## 11. Pendiente de confirmar
- Valores de la tabla de dificultad: se ajustan con muestras reales.
- Tamaño de las casillas y las piezas para personas mayores: probar con ellos.
