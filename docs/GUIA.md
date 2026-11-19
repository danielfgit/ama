# AMA — Ajedrez Maestro y Aprendiz · Reglas del juego

Juego de puzles de ajedrez en tablero 3x3.
Este documento es la fuente de verdad de las **reglas**. De aquí salen los tests del `core` y, al final, las instrucciones para el usuario.

## Índice
- **Reglas básicas:** §1 Tablero · §2 Piezas · §3 Movimientos · §4 Retos · §5 Generación de retos · §6 Interacción · §7 Puntuación · §8 Guardar y salir · §9 Notación
- **Mejoras:** §10 Mejoras (después de la v1)
- **Pendiente:** §11 Pendiente de confirmar

## 1. Tablero
- 3x3. Columnas a–c, filas 1–3. `a1` abajo a la izquierda.
- Dos tableros en pantalla: **Reto** (fijo, solo se mira) y **Juego** (interactivo).

## 2. Piezas
- Piezas posibles: Rey (R), Dama (D), Torre (T), Alfil (A), Caballo (C). **Sin peones en la v1.** El peón (P) llega con la mejora 7 (§10).
- Máximo por tipo: 1 rey, 1 dama, 2 torres, 2 alfiles, 2 caballos.
- Cada partida usa **5 piezas elegidas al azar** y **las mismas durante los 7 retos**.
- Todas las piezas son del mismo color. El color se elige al azar por partida (solo estético) y más adelante será configurable por jugador.

## 3. Movimientos
- Movimiento oficial de cada pieza (rey 1 casilla, dama/torre/alfil deslizan, caballo salta en L).
- Las piezas deslizantes no pueden saltar sobre otras. El caballo sí.
- **No hay capturas**: no se puede mover a una casilla ocupada.
- No existen jaque, turnos ni "rey en peligro".
- El jugador mueve una pieza cada vez. Cada movimiento suma 1.

## 4. Retos
- Un reto es una disposición de las 5 piezas en el tablero.
- Objetivo: dejar el tablero de Juego igual que el de Reto. Dos torres (o dos alfiles/caballos) son intercambiables.
- El jugador intenta hacerlo con el menor número de movimientos.
- Al conseguirlo: se anuncia, se felicita, se suman sus movimientos al total y se enseña cuántos eran el mínimo.
- **La partida solo avanza al resolver el reto.** No se puede saltar ni abandonar. Si el jugador se atasca, puede pedir una pista (ver apartado 6).
- **Encadenado:** el Juego del reto siguiente empieza donde terminó el anterior, que es igual al Reto resuelto. El nuevo Reto es otra disposición de las mismas piezas y no repite ningún Reto anterior de la partida ni el primer Juego. Así la partida nunca vuelve a la posición con la que empezó.
- **Primer Juego:** en el reto 1 no hay un reto anterior. El Juego empieza con las 5 piezas en 5 casillas al azar. Un caballo en `b2` (el centro) no tiene ningún movimiento y no podría moverse en toda la partida. Por eso el primer Juego nunca lo coloca ahí: si el sorteo lo hace, se descarta y se sortea otro.
- La partida son **7 retos** (configurable en una mejora).

## 5. Generación de retos
- **Mínimo de jugadas:** el menor número de movimientos para dejar el Juego igual que el Reto. Es la **dificultad** del reto: un reto de 6 jugadas es más difícil que uno de 3. No hay otra medida de dificultad.
- Cada reto se comprueba con un BFS: tiene solución y se conoce el mínimo de jugadas.
- **Cómo se calcula el mínimo:** el BFS ordena por niveles los tableros alcanzables desde el Juego. El nivel 0 es el Juego. El nivel 1 son los tableros a 1 movimiento, el nivel 2 los tableros nuevos a 2 movimientos, y así sucesivamente. El nivel de un tablero es su mínimo de jugadas.
- **Cómo se elige el Reto:** el Reto es siempre un tablero alcanzable desde el Juego, así que siempre tiene solución. Se elige en dos pasos:
  1. Se sortea el mínimo de jugadas entre los valores del rango posible que tienen al menos un tablero libre (un tablero que no se ha usado antes en la partida). Cada uno de esos valores sale con la misma probabilidad. Si ningún valor tiene tablero libre, se descarta el intento y se vuelve a sortear con la misma semilla.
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

  Los valores de la tabla se ajustarán tras generar muestras reales. Con 5 piezas en 9 casillas el espacio es pequeño, así que el BFS es instantáneo.
- Toda la partida es **determinista a partir de una semilla** (piezas, color, primer Juego y los 7 retos). Los movimientos del jugador no influyen, porque el Juego siempre acaba igual que el Reto. Con la semilla se resuelven el multijugador y el envío de partidas.

## 6. Interacción
- Tocar una pieza resalta sus casillas legales. Tocar un destino la mueve. También se puede arrastrar.
- Casillas ilegales: no pasa nada y se muestra un aviso breve.
- **Deshacer** (v1): restaura la posición anterior. Queda constancia en el historial: deshacer es un evento propio, no borra ni marca la jugada anterior. Si la jugada deshecha es del jugador, **resta** 1 al contador. Si la jugada deshecha vino de una pista, el contador **no cambia** (pedir la pista y deshacerla cuesta 1).
- **Con el reto resuelto** (esperando "Siguiente") o la partida terminada no se puede jugar, deshacer ni pedir pista. Solo queda pulsar "Siguiente", si hay más retos.
- **Pista** (v1): el juego hace la siguiente jugada de una solución con el mínimo de jugadas desde el Juego actual (el BFS ya la calcula). Esa jugada suma 1 al contador, como una jugada normal. Si el jugador pide pistas seguidas, el reto se resuelve paso a paso.
- **Contador de pistas** (v1): el juego cuenta aparte las pistas usadas y lo muestra. Deshacer una jugada de pista no lo cambia. Así, un reto resuelto con pistas se distingue de uno resuelto sin ayuda.
- **Contador e historial:** el contador de jugadas ya no coincide con el número de jugadas que siguen aplicadas. Cada jugada del historial indica si vino de una pista, y el contador y el de pistas se calculan a partir del historial, así que nunca lo contradicen.
- **Modo debug:** la interfaz puede mostrar, para cada reto, el número de reto (1 a 7), su rango posible (por ejemplo 3–5, según el reto anterior) y el mínimo de jugadas que salió. Más adelante se decidirá si se usa como pista para el jugador.

## 7. Puntuación
- Total = suma de movimientos de los 7 retos (menos es mejor). Se guarda también el mínimo posible de cada reto.
- Se registra el tiempo por reto aunque no haya límite.

## 8. Guardar y salir
- Guardar y cargar partida. Al salir se ofrece guardar.
- Una partida guardada contiene:
  - la **semilla** y la **versión del generador** con que se creó,
  - los **rangos** de mínimo de jugadas de cada reto (su número es el número de retos),
  - el **color** de las piezas,
  - el **primer Juego** y el **objetivo y el mínimo de cada Reto**, escritos como texto (por ejemplo `Ta1 Ca2 Ab2 Db3 Rc1`),
  - el reto actual (de 1 al número de retos) y el tablero de Juego,
  - los eventos de cada reto (jugadas, jugadas de pista y deshacer) y el tiempo de cada reto.
- El total de movimientos y los contadores no se guardan: se calculan a partir de los eventos, para que nunca los contradigan.
- **El guardado comprueba sus propias reglas** al crearse y al leerse: reto actual entre 1 y el número de retos; eventos y tiempos con tantos elementos como el reto actual (un reto nuevo añade su lista vacía solo al pulsar "Siguiente"); tiempos sin negativos; todos los tableros con las mismas piezas; cada mínimo dentro de su rango; ningún deshacer sin jugada que deshacer. Al leerlo se repite el historial: cada jugada, también la que luego se deshace, es legal en su momento, y no hay ninguna jugada con el tablero ya en el objetivo del reto. Un fichero que no las cumple es un error de guardado, y la aplicación nunca escribe uno.
- **Estado de la partida.** No se guarda: se deduce del tablero.
  - *En juego:* el tablero de Juego no es el objetivo del reto actual.
  - *Reto resuelto, esperando "Siguiente":* el tablero es el objetivo y quedan retos. El reto actual no cambia hasta pulsar "Siguiente".
  - *Terminada:* el tablero es el objetivo del último reto. El reto actual sigue siendo el último (nunca existe el reto 8).
- **Perdida por tiempo (mejora 2, §10).** Se reserva el campo opcional `outcome` (por ejemplo `"lost-by-time"`). Añadirlo no cambia la versión del formato. La versión 1 lo ignora.
- **Por qué se guardan el primer Juego y los Retos.** La semilla sola solo reproduce la partida mientras el generador no cambie. Con los Retos en el fichero, una partida guardada se puede reanudar aunque el generador cambie en una versión posterior del juego.
- **Compatibilidad.** Una partida guardada con una versión anterior del juego se debe poder cargar siempre, también cuando existan nuevas piezas (como el peón). Un fichero con datos que esta versión no conoce se carga y esos datos se ignoran.
- Formato: fichero de texto (JSON) pequeño, que se puede enviar por WhatsApp o email.
  - Android: menú Compartir.
  - Escritorio: guardar y abrir fichero.

## 9. Notación
- Letras en español: R, D, T, A, C. Columnas a–c, filas 1–3.
- Se guardan las jugadas en notación larga de coordenadas, por ejemplo `a1-c2`. En el historial guardado, una jugada de pista lleva `*` (`a1-c2*`) y deshacer es `<`. Se podrá mostrar también la algebraica estándar (`Dc2`).
- Por ejemplo, el reto del documento original se escribe `Ta1 Ca2 Ab2 Db3 Rc1`.
- Al leer un tablero escrito, cualquier espacio de Unicode separa las piezas. También separan el espacio de ancho cero (U+200B) y las marcas de dirección (U+200E, U+200F), que aparecen al pegar texto desde mensajes. Al leer un guardado, una marca de orden de bytes UTF-8 (U+FEFF) al principio del texto se ignora.

## 10. Mejoras (después de la v1)
1. Mostrar el mínimo de jugadas del reto en curso.
2. Tiempo máximo por reto (2 min) y configuración de tiempo y número de retos (rangos para otro número de retos en §5). Si el tiempo se agota, el jugador **pierde** la partida: la partida termina sin total de movimientos.
3. Guardar y cargar varias partidas.
4. Visualizar partidas guardadas y repetir sus movimientos.
5. Multijugador: perfiles con sus partidas, color configurable, generador de partidas con semilla compartida y comparación de tiempos y movimientos por reto y total.
6. Gráficos bonitos en lugar de símbolos Unicode.
7. Peones como variante. Reglas decididas el 19-11-2026:
   - El peón (P) se mueve **una casilla en vertical, hacia delante o hacia atrás**, a elección del jugador. No se mueve en diagonal ni en horizontal.
   - Sin doble paso y sin promoción.
   - Su movimiento no depende del color de las piezas.
   - Todo movimiento del peón es reversible, como el de las demás piezas: la jugada contraria lo deshace.
   - Máximo 2 peones por partida. Dos peones son intercambiables, como dos torres (§4).
   - La partida sigue teniendo **5 piezas** (§2). El peón solo añade un tipo más al sorteo de piezas.
   - No necesita una regla como la del caballo en `b2`: en vertical siempre tiene una casilla vecina. Solo otra pieza puede bloquearla, y ese bloqueo se puede deshacer.
   - Con la variante activada, las partidas guardadas sin peones se siguen cargando igual (§8).
8. Hacer un tutorial o modo demo.
9. Introducir sonido y animación cuando terminas el reto. Sonido más bonito si lo haces en el mínimo.
10. Sonido nervioso cuando se te acaba el tiempo
11. Sistema de premios/medallas.
12. Animaciones al arrancar, empezar cada reto, terminar cada partida...
13. Botón para cambiar entre modo oscuro y modo claro. La v1 es siempre oscura (azul marino con dorado, decidido el 20-11-2026).

## 11. Pendiente de confirmar
- **Reglas del peón:** **decidido 19-11-2026** (mejora 7 de §10).
- Valores de la tabla de dificultad: se ajustan con muestras reales.
- Pista: **decidido 19-11-2026** (apartado 6). La jugada de pista suma 1; deshacerla no cambia el contador; hay contador de pistas.
- Tamaño de las casillas y las piezas para personas mayores: probar con ellos.
