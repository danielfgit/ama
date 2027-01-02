# Glosario de términos

Términos técnicos del proyecto AMA. Las reglas del juego están en `GUIA.md`; si algo no coincide, manda `GUIA.md`.
Los términos van en orden alfabético.

## Artifact

**Definición.** Fichero que un workflow de GitHub Actions guarda para descargarlo, como un instalador. Caduca. Para descargarlo hace falta una cuenta de GitHub.

## GitHub Pages

**Definición.** Servicio de GitHub que publica páginas web de un repositorio. En este proyecto publica el manual de usuario y los diagramas. Las páginas son públicas.

## LikeC4

**Definición.** Herramienta que dibuja diagramas de arquitectura a partir de un fichero de texto. Usa el modelo C4, que describe un sistema por niveles: contexto, aplicaciones, componentes y clases.
En este proyecto, el fichero es `docs/diagramas/ama.c4`. Ver `TECNOLOGIA.md`, «Diagramas».

## Pre-release

**Definición.** Página pública de descarga de GitHub marcada como provisional. En este proyecto sirve para la demostración (etiqueta móvil `preview`). No es la release de los padres.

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

## Runner

**Definición.** Máquina limpia de GitHub que ejecuta un job de un workflow. Cada runner tiene un sistema: Linux, Windows o macOS.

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

## Versión (hito) y release

**Definición.** En este proyecto, una **versión** (1.1, 2.0, 2.1…) es un hito de organización: agrupa mejoras de `GUIA.md` §10 en una rama. No es una **release**.

**Release.** La entrega de la aplicación a los padres. A partir de ahí hay instalaciones y partidas guardadas que proteger. La primera release fue la 3.5.2, entregada a los padres el 24-12-2026.

**Por qué importa.** Mientras no haya release, una versión intermedia no tiene usuarios: no hace falta revisarla por separado, etiquetarla ni mantener compatibilidad con ella. Sí hay que no bajar `ama.version`, porque un móvil con una versión instalada puede rechazar un número menor.

**Dónde está.** `CHANGELOG.md` y `WORKFLOWS.md`, «Versiones y etiquetas».

## Workflow

**Definición.** Fichero YAML en `.github/workflows/` que dice cuándo se ejecuta GitHub Actions y qué hace.
