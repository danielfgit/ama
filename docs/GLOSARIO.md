# Glosario de términos

Términos técnicos del proyecto AMA. Las reglas del juego están en `GUIA.md`; si algo no coincide, manda `GUIA.md`.
Los términos van en orden alfabético.

## Rango

**Definición.** Intervalo de números enteros, como `3..5`, que fija cuántas jugadas puede tener como mínimo un reto.
En el código es un `IntRange`. En el guardado se escribe como texto, por ejemplo `"3-5"`.

Hay que distinguir dos clases de rango:

| Término | Qué es | Ejemplo |
|---|---|---|
| **Rango de la tabla** | El rango configurado para un reto. Viene de `GeneratorConfig.ranges`. | Reto 3: `3..5` |
| **Rango posible** | El rango de la tabla sin los valores menores que el mínimo del reto anterior. | Si el reto 2 salió con 4, el reto 3 queda en `4..5` |

**Para qué se usa**
- **Dificultad creciente.** Los rangos de la tabla suben a lo largo de la partida: `2–3`, `2–4`, `3–5`, `4–6`, `4–7`, `5–8`, `6–9`.
- **Sorteo del mínimo.** El generador sortea un valor del rango posible. Cada valor sale con la misma probabilidad (GUIA §5).
- **El mínimo nunca baja.** Los rangos se solapan y el máximo de cada uno sube, así que el rango posible nunca queda vacío.
- **Número de retos.** Es el número de rangos de la configuración: 7 rangos son 7 retos. Como máximo hay 20 (`MAX_RANGES`), y ningún rango empieza por encima del nivel 15 (`MAX_LEVEL`).
- **Guardado.** La partida guardada lleva los rangos, porque con otros rangos la misma semilla daría otra partida.

**Reglas que comprueba `GeneratorConfig`:** hay al menos un rango, cada rango empieza en 1 o más y no está vacío, y el máximo no baja de un rango al siguiente.

**Dónde está.** `GUIA.md` §5, `core/.../GeneratorConfig.kt`, `core/.../GameGenerator.kt` y `core/.../SaveFormat.kt`.

## Semilla

**Definición.** Número entero que inicia el generador de números aleatorios. La misma semilla produce siempre la misma partida.
El generador es `SeededRandom` (algoritmo SplitMix64), propio del proyecto.

**Qué determina.** Todo lo que se sortea al crear la partida:
- las 5 piezas (el conjunto de tipos),
- el color,
- el primer Juego (las piezas en sus casillas),
- los 7 Retos, con su mínimo de jugadas.

**Qué no determina.** Los movimientos del jugador. No influyen en la generación, porque el Juego siempre acaba igual que el Reto.

**Para qué se usa**
- **Reproducir una partida.** Con la semilla y los rangos se regenera la partida entera.
- **Guardar y reanudar.** El guardado lleva la semilla, el reto actual, el historial de jugadas y los tiempos. Al cargar no se regenera la partida: el guardado lleva los Retos y se comprueba que las jugadas llevan al tablero guardado (`GUIA.md` §8).
- **Multijugador y envío de partidas** (mejoras de `GUIA.md` §10). Dos jugadores con la misma semilla juegan la misma partida y comparan tiempos y movimientos.
- **Tests.** Una semilla fija da una partida conocida. El test de la semilla 1 protege que el generador no cambie.

**Cuidado.** La semilla solo reproduce la partida mientras el generador no cambie. Cualquier cambio en cómo se sortea (por ejemplo añadir un tipo de pieza) cambia la partida de cada semilla. Por eso el guardado lleva la versión del generador (`generatorVersion`) y los Retos como texto.
Por la misma razón no se usa `kotlin.random.Random`: su algoritmo puede cambiar entre versiones de Kotlin (`AGENTS.md`).

**Dónde está.** `GUIA.md` §5, `core/.../SeededRandom.kt` y `core/.../GameGenerator.kt`.
