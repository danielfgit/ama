# AMA — Plan de variantes (propuesta)

Propuesta para usar AMA como base de otros puzles con la misma mecánica y otras reglas.
Reglas del juego en `GUIA.md`, tecnología en `TECNOLOGIA.md`, plan general en `PLAN.md`.

## 0. Estado y notas para las sesiones de refinado
**Estado (21-11-2026).**
- **Propuesta. No decidida. Sin código.** No forma parte de la entrega a los padres (fase 8).
- Rama `plan-variantes`, creada desde `main` en `e2c1fb4` (versión 2.1.6). Solo cambia `docs/PLAN-VARIANTES.md`.
- Cambia reglas y módulos. El autor decide cada fase antes de empezar (`AGENTS.md`).
- El refinado se hará en varias sesiones. Este apartado es el punto de entrada de cada sesión.

**Ya está decidido en esta propuesta** (se puede revisar, pero es la base):
1. Un plugin es una **especificación JSON**, no código. Motivos: Android no carga JAR, un intérprete hace lento el BFS, y un JSON es seguro y fácil de generar con una IA (4.1).
2. La variante clásica es **una variante más** (`clasico.json`). Con ella, cada semilla da **la misma partida que hoy**. Esta es la condición más importante del plan.
3. El **test de partidas fijas (V1) va antes de cualquier cambio de código**. Sin él, no se toca `Board`, `GameGenerator` ni `GeneratorConfig`.
4. Las herramientas para la IA van en orden: **CLI primero, MCP después**, como capa fina sobre la CLI (5.3).
5. Alcance: un jugador, sin capturas, sin turnos. Objetivos distintos de «copiar el Reto» quedan para V10.

**Decisiones abiertas más importantes** (detalle en el apartado 8 y en las preguntas de cada fase, 6b):
- Antes o después de la entrega a los padres. En la app de los padres o en un proyecto aparte.
- Primera variante real: piezas nuevas en 3x3, tablero 4x4 u otro objetivo.
- Guardado: especificación completa o solo `id` + `version` + hash (V5).
- `Board` con referencia a `Rules` o con `Rules` como parámetro; `Int` o `Long` (medir antes, V2/V3).

**Datos del código a tener en cuenta** (medidos el 21-11-2026):
- 3x3 con 5 piezas: unos 15 000 tableros; profundidad máxima medida 13 (`GUIA.md` §5). 4x4: unos 500 000. Hay que medir en el móvil.
- El código del tablero usa 27 de 32 bits del `Int`. 4x4 necesita `Long`. 5x5 no cabe.
- Las reglas clásicas están en `Board.raysFor`, `GameGenerator` (caballo en `b2`), `GeneratorConfig`, `Difficulty.excludedSets` y `PieceType` (tabla 3.2).
- `PieceType` aparece unas 45 veces en `core/src/main` y `shared`; `Square.SIZE`, `Square.ALL` y `Square.CELLS`, 14 veces.

**Cómo seguir en la próxima sesión.**
1. Releer este apartado y el 8.
2. Responder las decisiones abiertas que el autor ya tenga claras y anotarlas aquí, con fecha.
3. Refinar una fase cada vez, empezando por V0 y V1: responder sus preguntas en 6b y bajar sus tareas a pasos concretos.
4. Cuando una fase quede cerrada, marcarla aquí como «refinada» y pasarla a `PLAN.md` y `SEGUIMIENTO.md` solo si el autor decide hacerla.

**Registro de refinado.**
| Fecha | Sesión | Qué se decidió |
|---|---|---|
| 21-11-2026 | 1 | Propuesta inicial: análisis, diseño, fases V0–V10 y preguntas por fase. |

## 1. Objetivo y alcance
El objetivo es un sistema de **variantes**. Cada variante es un puzle con sus propias reglas. Todas usan la mecánica actual.

- **Entra:**
  - Puzles de un jugador y deterministas.
  - Piezas que se mueven sin capturar.
  - Tablero rectangular pequeño (3x3, 4x4, 3x4…).
  - La mecánica actual: Reto, pista, deshacer, rehacer, reiniciar, estrellas, tiempo máximo, desafío, visor y «Mis partidas».
- **Entra después:** objetivos distintos de «dejar el Juego igual que el Reto» (apartado 4.4).
- **No entra:** capturas con rival, turnos o azar durante la partida. La pista necesitaría minimax en lugar de BFS. Sería otro proyecto.

## 2. Términos
Pasan a `GLOSARIO.md` cuando se decida la propuesta.

| Término | Definición |
|---|---|
| **Variante** | Un juego definido por unas reglas: tablero, piezas, movimientos, objetivo y dificultad. El AMA de hoy es la variante «Clásico». |
| **Especificación de variante** | Fichero JSON que describe una variante. Es el «plugin». |
| **Reglas compiladas** (`Rules`) | Objeto del `core` que sale de una especificación, con los rayos ya calculados. |

## 3. Análisis del código actual

### 3.1 Qué ya es genérico
Estas partes no conocen los movimientos de las piezas. Solo usan `Board.successors()`, `Board.legalMoves()` y la igualdad de tableros.
- `Solver.kt`: el BFS. La pista es la primera jugada de `Solver.solve`. Sirve para cualquier puzle determinista de un jugador.
- `GameSession.kt` y `SavedGame.kt`: historial, deshacer, rehacer, reiniciar, pista y estados de la partida.
- Estrellas, `Medals.kt`, `Statistics.kt`, `TimeLimit.kt`, `Comparison.kt`, `Replay.kt` y `SeededRandom.kt`.
- El algoritmo de `GameGenerator.attempt` (niveles BFS, rangos, tableros no usados).
- En `shared`, `BoardView.kt` ya usa `Square.SIZE` y no el número 3.

### 3.2 Dónde están las reglas clásicas
| Fichero | Acoplamiento |
|---|---|
| `core/.../Board.kt` | Movimientos en `raysFor` (`when (type)`). «Sin capturas» en `forEachMove`. Código en un `Int`: 3 bits × 9 casillas. `MAX_PIECES = 5`. |
| `core/.../Square.kt` | `SIZE = 3` es una constante. Valida `a1–c3`. |
| `core/.../PieceType.kt` | Enum cerrado con letra y máximo por partida. El ordinal entra en el código del tablero. |
| `core/.../GameGenerator.kt` | Regla del caballo en `b2`. `VERSION = 1`, única para todo el juego. |
| `core/.../GeneratorConfig.kt` | `MAX_LEVEL = 15`, medido en 3x3. Fórmula de rangos. `V1_PIECE_TYPES` y `WITH_PAWNS`. |
| `core/.../Difficulty.kt` | `excludedSets` con tipos clásicos. |
| `core/.../SaveFormat.kt` | No hay campo de variante. Los tableros se guardan como texto con letras clásicas. |
| `shared/.../PieceIcons.kt` | Mapa fijo de tipo a dibujo. |
| `shared/.../BoardView.kt` | Tablero cuadrado (`SIZE` × `SIZE`). |

### 3.3 Coste por tipo de variante
| Variante | Coste |
|---|---|
| Piezas o movimientos nuevos en 3x3 | Bajo. Es lo que se hizo con el peón (mejora 7). |
| Tablero 4x4 | Medio. Código en `Long` y medir el BFS en el móvil. |
| Tablero 5x5 o mayor | Alto. No cabe en `Long` y el BFS completo es lento en el móvil. |
| Otro objetivo | Alto. Cambia la pantalla del Reto, el guardado y la comparación. |
| Capturas, turnos o rival | Muy alto. Fuera de alcance (apartado 1). |

## 4. Diseño

### 4.1 Por qué un plugin es un JSON y no código
- Android no carga ficheros JAR. Cargar DEX en tiempo de ejecución es frágil y peligroso.
- Un intérprete (Lua, JavaScript) dentro del BFS es lento. El BFS llama a `successors()` cientos de miles de veces.
- Un JSON no ejecuta nada. Es seguro recibirlo por WhatsApp, como una partida.
- Una IA genera JSON válido con facilidad. Un validador lo comprueba.
- El `core` convierte el JSON en tablas de rayos, como hace hoy `RAYS`. La velocidad es la misma.

### 4.2 Interfaz `Rules` (`core`)
Boceto:
```kotlin
interface Rules {
    val id: String
    val version: Int                          // la "versión del generador" de la variante
    val geometry: BoardGeometry               // columnas, filas y casillas anuladas
    val pieceTypes: List<PieceType>           // orden fijo: la semilla depende de él
    val piecesPerGame: Int
    fun rays(type: PieceType, from: Int): Array<IntArray>
    fun isValidStart(board: Board): Boolean   // hoy: ningún caballo en b2
    fun ranges(level: Difficulty, count: Int): List<IntRange>
    val goal: Goal                            // al principio, solo MatchTarget
}
```
- `ClassicRules` contiene el código de hoy, movido sin cambios.
- `Board` recibe la tabla de rayos de `Rules`. Deja de usar el `RAYS` global.

### 4.3 Tablero generalizado
- `Board` pasa de `Int` a `Long`.
- Bits por casilla = ⌈log2(tipos + 1)⌉. Límite: casillas × bits ≤ 64.
  - 3x3 con 6 tipos: 9 × 3 = 27 bits.
  - 4x4 con 6 tipos: 16 × 3 = 48 bits.
  - 5x5 con 6 tipos: 25 × 3 = 75 bits. No cabe.
- El índice de casilla sigue siendo `row * cols + col`. El orden de `successors()` no cambia, así que el BFS y las partidas no cambian.
- `hashCode` cambia (de `Int` a `Long.hashCode`). No afecta a las partidas: los `HashSet` solo se usan para saber si un tablero ya salió, y los niveles del BFS son listas en orden de descubrimiento. El test de partidas fijas (4.10) lo comprueba.
- `Square` deja de validar contra `SIZE = 3`. Valida la geometría de la variante.
- Notación: columnas `a–z`, filas `1–9`. Así una casilla sigue teniendo 2 caracteres y `Move.parse` no cambia.

### 4.4 Tipos de pieza
- `PieceType` pasa de enum a clase, con `letter`, `name`, `maxPerGame`, `moves` e `icon`.
- Las piezas clásicas siguen como constantes (`PieceType.KING`…). Así casi todo el código compila igual.
- El índice del tipo en `Rules.pieceTypes` sustituye al ordinal. En el clásico el orden es el del enum actual: R, D, T, A, C, P.

### 4.5 Objetivo (`Goal`)
- Primera fase: solo `MatchTarget`, el objetivo de hoy.
- Después, un catálogo cerrado. Ejemplos: `PieceOnSquare` («lleva el rey a c3»), `RowFilled` («ocupa la fila 3»).
- `Solver.solve(start, isGoal)` acepta una condición en lugar de un tablero.
- La pantalla del Reto cambia: dibuja la condición, no un tablero.
- Cada objetivo nuevo necesita sus reglas en `GUIA.md` antes del código.

### 4.6 Generador
- `GameGenerator` usa `rules.isValidStart`, `rules.pieceTypes` y `rules.ranges`.
- `isValidStart` declarativo: «ninguna pieza en una casilla sin rayos». En el clásico solo afecta al caballo en `b2`, así que el resultado es el mismo.
- `MAX_LEVEL` pasa a ser un dato de la variante. Se mide con la herramienta de análisis (apartado 5).

### 4.7 Especificación JSON
Ejemplo de una variante nueva:
```json
{
  "kind": "ama-variant",
  "id": "saltamontes",
  "version": 1,
  "name": "Saltamontes",
  "rulesText": "Texto en español para el jugador.",
  "board": { "cols": 3, "rows": 3, "holes": [] },
  "piecesPerGame": 5,
  "pieces": [
    { "letter": "T", "name": "Torre", "max": 2, "icon": "rook",
      "moves": [ { "kind": "slide", "dirs": "orthogonal" } ] },
    { "letter": "S", "name": "Saltamontes", "max": 2, "icon": { "svgPath": "M…Z" },
      "moves": [ { "kind": "jump", "steps": [[2,0],[0,2],[-2,0],[0,-2]] } ] }
  ],
  "goal": { "kind": "match-target" },
  "start": { "rejectImmobile": true },
  "difficulty": { "formula": "classic", "maxLevel": 15 }
}
```

La variante clásica, `variants/clasico.json`:
```json
{
  "kind": "ama-variant",
  "id": "clasico",
  "version": 1,
  "name": "Clásico",
  "rulesText": "Las reglas de GUIA.md.",
  "board": { "cols": 3, "rows": 3, "holes": [] },
  "piecesPerGame": 5,
  "pieces": [
    { "letter": "R", "name": "Rey", "max": 1, "icon": "king",
      "moves": [ { "kind": "jump", "dirs": "all" } ] },
    { "letter": "D", "name": "Dama", "max": 1, "icon": "queen",
      "moves": [ { "kind": "slide", "dirs": "all" } ] },
    { "letter": "T", "name": "Torre", "max": 2, "icon": "rook",
      "moves": [ { "kind": "slide", "dirs": "orthogonal" } ] },
    { "letter": "A", "name": "Alfil", "max": 2, "icon": "bishop",
      "moves": [ { "kind": "slide", "dirs": "diagonal" } ] },
    { "letter": "C", "name": "Caballo", "max": 2, "icon": "knight",
      "moves": [ { "kind": "jump", "steps": [[1,2],[2,1],[-1,2],[-2,1],[1,-2],[2,-1],[-1,-2],[-2,-1]] } ] },
    { "letter": "P", "name": "Peón", "max": 2, "icon": "pawn", "optional": "peones",
      "moves": [ { "kind": "jump", "dirs": "vertical" } ] }
  ],
  "options": [ { "id": "peones", "name": "Peones", "default": false } ],
  "goal": { "kind": "match-target" },
  "start": { "rejectImmobile": true },
  "difficulty": {
    "formula": "classic",
    "maxLevel": 15,
    "excludedSets": { "levels": ["HARD", "EXPERT"], "sets": ["DTTAA", "RTTAA"] }
  }
}
```
- El orden de `pieces` y el orden de las direcciones fijan el orden de los rayos. En el clásico deben ser los de `Board.raysFor`.
- `moves.kind`: `jump` (un destino por paso) o `slide` (desliza hasta una pieza o el borde).
- `dirs`: `orthogonal`, `diagonal`, `all`, `vertical` o una lista de vectores en `steps`.
- `optional`: la pieza solo entra en el sorteo con esa opción activada (hoy, «Peones»).
- `icon`: un nombre del catálogo (`king`, `queen`, `rook`, `bishop`, `knight`, `pawn`) o `svgPath` (datos de ruta SVG, leídos con `PathParser` de Compose). Sin icono válido, se dibuja la letra en un círculo.
- `difficulty`: `formula` (la de `GUIA.md` §5) o `ranges` explícitos por nivel.

**Validación** (en el `core`, mensajes en español):
- Letras únicas, de una sola mayúscula. `max` ≥ 1.
- La suma de los máximos llena `piecesPerGame`.
- Tablero de 2x2 como mínimo. Casillas × bits ≤ 64.
- `piecesPerGame` menor que el número de casillas libres.
- Vectores dentro del tablero. Al menos un movimiento por pieza.
- Rangos válidos, con las mismas reglas que `GeneratorConfig`.
- Texto de 1 MB como máximo (regla actual de «Abrir un fichero», `GUIA.md` §8).

### 4.8 Guardado
- Campo nuevo `variant` con **la especificación completa**. Pesa pocos KB.
- Con la especificación dentro, una partida se juega aunque quien la recibe no tenga la variante. Es la misma idea que guardar los Retos (`GUIA.md` §8).
- Sin el campo, la partida es clásica, con `formatVersion` 1. No cambia nada.
- Con el campo, `formatVersion` 2. Una versión antigua dice «versión desconocida» y no juega reglas que no entiende. `GUIA.md` §8 ya lo exige: una regla nueva obliga a subir la versión del formato.
- `generatorVersion` se lee junto a `variant.id` y `variant.version`.

### 4.9 Interfaz
- Pantalla «Variantes» desde el menú. Lista de variantes, con «Clásico» primero. Cada una enseña su nombre y su texto de reglas.
- Abrir un fichero con `"kind": "ama-variant"` instala la variante en la carpeta de la aplicación (`variantes/`). Es el mismo flujo que una partida recibida.
- `BoardView`: tablero de `cols` × `rows`. Las casillas anuladas van en otro color.
- `PieceIcons`: catálogo actual más `svgPath`.
- Tarjeta de «Mis partidas»: el nombre de la variante, si no es la clásica.
- Medallas y reto del día: solo la variante clásica, como hoy «Personalizado». Estadísticas separadas por variante.

### 4.10 Seguridad y compatibilidad
- Una especificación no ejecuta código. Es segura al recibirla por WhatsApp.
- El validador rechaza variantes con un espacio de estados demasiado grande para el móvil. El límite se mide en la fase V9.
- **Test de partidas fijas.** Antes de cualquier cambio, se guardan en los recursos de test las partidas de muchas semillas: cada nivel, con y sin peones, y el reto del día. Después de cada fase, las mismas semillas deben dar las mismas partidas.

## 5. Herramientas para generar variantes con IA

### 5.1 CLI
Módulo `tools/variant-cli` (JVM, solo escritorio). Usa el `core`.

| Comando | Salida |
|---|---|
| `validate <fichero>` | Errores, con la ruta JSON y el mensaje. |
| `analyze <fichero> [--samples N]` | Tableros alcanzables, distribución de niveles del BFS, profundidad máxima, % de semillas que generan partida en cada nivel de dificultad, tiempo medio por partida y rangos propuestos. |
| `generate <fichero> --seed S --level L` | Partida en notación: primer Juego, Retos y mínimos. |
| `solve <fichero> "<inicio>" "<objetivo>"` | Solución mínima. |
| `render <fichero> "<tablero>"` | Tablero dibujado en texto. |

La salida es texto. Con `--json` es JSON, para una IA.

### 5.2 Servidor MCP
Módulo `tools/variant-mcp` (JVM). Transporte stdio. SDK MCP de Kotlin; la versión se fija en `TECNOLOGIA.md`. Es una capa fina sobre las funciones de la CLI.

| Herramienta MCP | Entrada | Salida |
|---|---|---|
| `get_variant_schema` | — | Esquema JSON, `clasico.json` y un resumen de las reglas comunes. |
| `validate_variant` | especificación | Lista de errores. |
| `analyze_variant` | especificación, muestras | Las métricas de `analyze`. |
| `generate_game` | especificación, semilla, nivel | Partida en notación. |
| `render_board` | especificación, tablero | Dibujo en texto. |
| `solve` | especificación, inicio, objetivo | Jugadas. |
| `save_variant` | especificación | Escribe `variants/<id>.json` en el repositorio. |

- Recursos MCP: `docs/GUIA.md`, este documento y las variantes de `variants/`.
- Prompt MCP «diseñar variante»: los pasos de 5.4.
- Arranque: `./gradlew :tools:variant-mcp:installDist` y registrar el script generado con `claude mcp add`.
- No usar `./gradlew run` como servidor: Gradle escribe en la salida estándar y rompe stdio.

### 5.3 Alternativa sin MCP
Un skill de Claude Code en `.claude/skills/ama-variante/` que llama a la CLI. Solo sirve en Claude Code.
**Recomendación:** CLI primero. El MCP después, cuando se quiera usar desde Claude Desktop u otros clientes.

### 5.4 Flujo con la IA (ejemplo «Saltamontes»)
1. El autor describe la idea: «Una pieza que salta dos casillas en línea recta».
2. La IA lee `get_variant_schema` y escribe la especificación.
3. La IA llama a `validate_variant` hasta que no hay errores.
4. La IA llama a `analyze_variant` y ajusta los rangos. Objetivo: ≥ 99 % de las semillas generan partida y los niveles se distinguen.
5. La IA llama a `generate_game` y `render_board`, y revisa 3 partidas.
6. La IA llama a `save_variant`. El autor la prueba en escritorio y la envía al móvil.

## 6. Fases
Cada fase en su rama, con su «Listo cuando», como en `PLAN.md`.

| Fase | Contenido | Listo cuando |
|---|---|---|
| V0 | Reglas de variantes en `GUIA.md` (§11). Términos en `GLOSARIO.md`. | El autor aprueba el texto. |
| V1 | Test de partidas fijas (4.10). | El test pasa con el código actual. |
| V2 | `Rules` y `ClassicRules`, sin cambio de comportamiento. | `./gradlew test` y el test de partidas fijas pasan. |
| V3 | `Board` en `Long`, `BoardGeometry`, `PieceType` como clase. | Igual que V2, y `./gradlew :core:performanceTest` no empeora. |
| V4 | `VariantSpec`, validador y `clasico.json`. | `clasico.json` da las mismas partidas que `ClassicRules`. |
| V5 | Guardado con `variant` (`formatVersion` 2). | `SaveTest`: las partidas antiguas cargan igual; una variante se guarda y se carga. |
| V6 | CLI de análisis. | `analyze clasico.json` reproduce los datos de `GUIA.md` §5 (máximo 13 jugadas). |
| V7 | Servidor MCP. | Claude Code crea una variante de prueba de principio a fin. |
| V8 | Interfaz: pantalla «Variantes», iconos, tablero rectangular, importar. | Se juega una variante en escritorio y en el móvil. |
| V9 | Primera variante real (por ejemplo, 4x4). | `CoreTimingTest` en el móvil dentro del límite. |
| V10 | Objetivos nuevos (opcional). | Reglas en `GUIA.md` y tests que las citan. |

## 6b. Detalle de cada fase
Cada fase tiene: objetivo, tareas, tests y preguntas para refinar. Las preguntas se responden antes de empezar la fase.

### V0 — Reglas y términos
**Objetivo.** Las reglas de las variantes están en `GUIA.md` antes del código (la guía manda sobre el código).

**Tareas.**
1. `GUIA.md` §11 «Variantes»: qué es una variante, qué reglas son comunes a todas y cuáles define cada una.
   - Comunes: un jugador, sin capturas, sin turnos, Reto alcanzable verificado por BFS, pista determinista, deshacer, rehacer, reiniciar, estrellas, tiempo máximo, semilla.
   - Propias: tablero, piezas, movimientos, número de piezas, inicio válido, rangos de dificultad, objetivo.
2. `GUIA.md` §8: campo `variant` y `formatVersion` 2 (apartado 4.8).
3. `GLOSARIO.md`: variante, especificación de variante, reglas compiladas, rayo, casilla anulada.
4. `ARQUITECTURA.md`: sección nueva con `Rules`, `BoardGeometry`, `VariantSpec` y los módulos `tools/`.

**Tests.** Ninguno. Es documentación.

**Preguntas para refinar.**
- ¿El número de piezas por partida es fijo en cada variante o también se sortea?
- ¿Una variante puede tener piezas de dos colores (solo estético) o casillas de colores con reglas?
- ¿Las casillas anuladas (`holes`) entran en la primera versión?

### V1 — Test de partidas fijas
**Objetivo.** Una red de seguridad: detectar cualquier cambio en las partidas de una semilla.

**Tareas.**
1. Una herramienta de test que genera partidas y las escribe como texto: semilla, piezas, color, primer Juego, Retos y mínimos. Una línea por partida.
2. Conjunto de semillas: 200 por nivel (Fácil, Normal, Difícil, Experto), con y sin peones, más 60 días de reto del día. Unas 1 700 partidas.
3. Fichero `core/src/test/resources/golden/partidas-v1.txt`, generado una vez con el código actual y guardado en git.
4. `GoldenGamesTest`: genera las mismas partidas y compara línea a línea. Si falla, enseña la primera semilla distinta.
5. Si tarda más de unos segundos, va con la etiqueta `performance` y no en `./gradlew test`.

**Tests.** `GoldenGamesTest` pasa con el código actual.

**Preguntas para refinar.**
- ¿Cuántas semillas? Más semillas dan más seguridad y más tiempo de test.
- ¿Se incluyen también historiales de jugadas (pista, deshacer) para fijar la pista determinista?

### V2 — Interfaz `Rules` y `ClassicRules`
**Objetivo.** Separar las reglas del resto del `core`, sin cambiar ningún comportamiento.

**Tareas.**
1. `Rules.kt`: la interfaz del apartado 4.2.
2. `ClassicRules.kt`: mueve aquí `raysFor`, las direcciones, la regla del caballo en `b2`, `rangesFor` y los conjuntos de piezas.
3. `Board`: la tabla de rayos sale de `Rules`. En esta fase `Board` usa siempre `ClassicRules`, así que no cambia su API pública.
4. `GameGenerator`: usa `rules.isValidStart` en lugar del test del caballo.
5. `GeneratorConfig`: `pieceSets` usa `rules.pieceTypes`.
6. `ARQUITECTURA.md` §4 y §6 al día.

**Tests.** `./gradlew test` y `GoldenGamesTest` sin cambios. `ExhaustiveMovesTest` sigue pasando.

**Preguntas para refinar.**
- ¿`Board` guarda una referencia a `Rules`, o `Rules` es un parámetro de `successors()`? La referencia es más cómoda; el parámetro deja el tablero más pequeño.
- ¿`isValidStart` declarativo («pieza sin rayos») ya en esta fase, o en V4?

### V3 — Tablero generalizado
**Objetivo.** Tableros de otro tamaño y tipos de pieza definidos por datos.

**Tareas.**
1. `BoardGeometry` (columnas, filas, casillas anuladas) con el índice `row * cols + col`.
2. `Square`: sin `SIZE` global. Validación contra la geometría. 14 usos de `Square.SIZE`, `Square.ALL` y `Square.CELLS` en `core` y `shared` pasan a la geometría.
3. `Board`: código en `Long`; bits por casilla calculados.
4. `PieceType`: de enum a clase. Constantes clásicas `PieceType.KING`… en el objeto compañero. El índice del tipo en `rules.pieceTypes` sustituye al ordinal.
   - Usos de `PieceType` a revisar: `Board.kt` (18), `GeneratorConfig.kt` (9), `Difficulty.kt` (3), `GameGenerator.kt` (3), `PieceIcons.kt` (9) y los tests.
   - `Difficulty.excludedSets` pasa a la variante.
5. `Notation.kt` y `Board.parse`: letras de la variante, columnas `a–z`, filas `1–9`.
6. `BoardView.kt`: `cols` × `rows`; la celda sale del lado menor.

**Tests.**
- `./gradlew test` y `GoldenGamesTest` sin cambios.
- Tests nuevos: un tablero 4x4 y uno 3x4 con movimientos conocidos; límite de 64 bits.
- `./gradlew :core:performanceTest` no empeora más de un 10 %.

**Preguntas para refinar.**
- ¿Límite de tablero: 4x4 o también 3x5, 4x5…?
- ¿`Long` siempre, o `Int` para tableros pequeños por velocidad? Medir antes de decidir.

### V4 — Especificación JSON y validador
**Objetivo.** Una variante se describe en JSON y el `core` la convierte en `Rules`.

**Tareas.**
1. `VariantSpec.kt`: clases `@Serializable` del apartado 4.7, con kotlinx-serialization (ya en `core`).
2. `VariantValidator.kt`: las reglas de validación de 4.7, con la ruta JSON del error y mensaje en español.
3. `SpecRules`: implementa `Rules` desde una especificación. Calcula los rayos una vez.
4. `variants/clasico.json` en los recursos del `core`.
5. Esquema JSON (`variant.schema.json`) para la IA y para editores.

**Tests.**
- `clasico.json` da las mismas partidas que `ClassicRules` (`GoldenGamesTest` con las dos).
- Un test por regla de validación, con un JSON malo y su mensaje.
- Ida y vuelta: especificación → JSON → especificación.

**Preguntas para refinar.**
- ¿Se elimina `ClassicRules` cuando `clasico.json` es equivalente, o se mantienen los dos?
- ¿Los textos de la especificación pueden tener varios idiomas?
- ¿Formato del icono: solo `svgPath`, o también un SVG completo?

### V5 — Guardado de variantes
**Objetivo.** Guardar, cargar y compartir partidas de cualquier variante.

**Tareas.**
1. `SaveFormat.Dto`: campo opcional `variant` (la especificación completa).
2. `formatVersion` 2 solo cuando hay `variant`. Sin él, el fichero es idéntico al de hoy.
3. `SavedGame`: guarda las `Rules` y valida los tableros con ellas.
4. `Comparison.kt`: solo compara partidas de la misma variante (mismo `id`, misma `version`).
5. `Statistics.kt`: campo opcional `variant` en el registro; sin él, clásica.

**Tests.**
- `SaveFormatTest`: guardados de la versión 2.1 cargan igual.
- Una partida de variante se guarda y se carga; con `formatVersion` 2.
- Un lector de `formatVersion` 1 rechaza un fichero de versión 2 con «versión desconocida».

**Preguntas para refinar.**
- ¿Guardar la especificación completa o solo `id` + `version` + un resumen (hash)?
- ¿Qué pasa si llega una partida de una variante con el mismo `id` y otra especificación?

### V6 — CLI de análisis
**Objetivo.** Medir una variante sin la interfaz: espacio de estados, profundidades, rangos.

**Tareas.**
1. Módulo `tools/variant-cli` (Kotlin JVM, plugin `application`, convención `ama.jvm17`). Depende de `core`.
2. Comandos del apartado 5.1. Salida en texto y `--json`.
3. `analyze`:
   - Sortea N primeros Juegos con una semilla fija.
   - BFS completo desde cada uno: número de tableros alcanzables y profundidad máxima.
   - Para cada nivel de dificultad, genera M partidas: % que generan, intentos medios, tiempo medio.
   - Propone rangos: percentiles de la profundidad máxima.
4. `ARQUITECTURA.md` y `TECNOLOGIA.md`: módulo nuevo.

**Tests.** `analyze clasico.json` da una profundidad máxima de 13 (dato de `GUIA.md` §5). Tests de cada comando con `clasico.json`.

**Preguntas para refinar.**
- ¿Qué métricas son importantes para el autor además de estas?
- ¿Un comando `play` para jugar una variante en la terminal?

### V7 — Servidor MCP
**Objetivo.** Una IA crea variantes con las herramientas del `core`.

**Tareas.**
1. Módulo `tools/variant-mcp`. SDK MCP de Kotlin; versión fijada en `TECNOLOGIA.md` tras comprobar que compila con Kotlin 2.4.21 y JDK 17.
2. Herramientas, recursos y prompt del apartado 5.2. Cada herramienta llama a una función compartida con la CLI.
3. `save_variant` solo escribe dentro de `variants/` del repositorio.
4. Instrucciones de registro en `docs/` (`installDist` + `claude mcp add`).

**Tests.**
- Tests de cada herramienta sin transporte (llamada directa).
- Prueba manual: Claude Code crea «Saltamontes» siguiendo 5.4.

**Preguntas para refinar.**
- ¿Solo stdio, o también HTTP para usarlo desde otra máquina?
- ¿El MCP puede lanzar la app de escritorio con la variante para probarla?

### V8 — Interfaz de variantes
**Objetivo.** Elegir, instalar y jugar variantes en la app.

**Tareas.**
1. Pantalla «Variantes» (apartado 4.9) y botón en el menú.
2. Instalar desde fichero: `GameFiles` reconoce `"kind": "ama-variant"`. Carpeta `variantes/` junto a «Mis partidas».
3. `PieceIcons`: catálogo + `svgPath` + letra en círculo.
4. `BoardView`: tablero rectangular y casillas anuladas.
5. Ajustes: las opciones de la variante (hoy «Peones») salen de `options`.
6. «Mis partidas», resumen y visor muestran el nombre de la variante.

**Tests.** `jvmTest` para el reconocimiento del fichero y los iconos. Prueba manual en escritorio y en el móvil.

**Preguntas para refinar.**
- ¿La pantalla «Variantes» está visible para los padres o oculta tras una opción?
- ¿Se puede borrar una variante instalada? ¿Qué pasa con sus partidas guardadas?

### V9 — Primera variante real
**Objetivo.** Probar el sistema de principio a fin con una variante nueva.

**Tareas.**
1. Elegir la variante (decisión 3 del apartado 8).
2. Crearla con el MCP o la CLI. Ajustar rangos con `analyze`.
3. Medir en el móvil con `CoreTimingTest`. Fijar el límite del espacio de estados del validador.

**Tests.** `CoreTimingTest` en el móvil dentro del límite. Partidas fijas de la variante nueva.

### V10 — Objetivos nuevos (opcional)
**Objetivo.** Puzles que no consisten en copiar el Reto.

**Tareas.**
1. Reglas en `GUIA.md` para cada objetivo.
2. `Goal` como clase sellada; `Solver.solve(start, isGoal)`.
3. El generador elige una condición alcanzable en lugar de un tablero.
4. La pantalla del Reto dibuja la condición. `placedSquares` se adapta o se desactiva.

**Preguntas para refinar.**
- ¿Qué objetivos concretos? Cada uno cambia la pantalla del Reto de forma distinta.

## 7. Riesgos
- Si una semilla clásica da otra partida, se rompen los desafíos y «Jugar otra vez». Defensa: el test de partidas fijas (V1).
- 4x4 con 5 piezas: unos 500 000 tableros, frente a unos 15 000 en 3x3. Hay que medir en el móvil.
- Más alcance antes de la entrega a los padres retrasa la fase 8.
- Dependencias nuevas (SDK MCP) y módulos nuevos. Hay que fijarlos en `TECNOLOGIA.md` y `ARQUITECTURA.md`.

## 8. Decisiones pendientes del autor
1. ¿Antes o después de la entrega a los padres?
2. ¿Dentro de la app de los padres o en un proyecto aparte?
3. ¿Qué primera variante real: piezas nuevas en 3x3, tablero 4x4 u otro objetivo?
4. ¿CLI y skill, o directamente MCP?
5. ¿Medallas y estadísticas para las variantes?

## 9. Verificación de cada fase de código
- `./gradlew test` y el test de partidas fijas.
- `./gradlew :core:performanceTest`. `CoreTimingTest` en el móvil para tableros mayores de 3x3.
- `SaveTest` con partidas antiguas.
- MCP: `claude mcp add` y una variante creada de principio a fin.
