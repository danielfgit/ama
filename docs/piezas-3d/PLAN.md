# Plan: prueba de piezas 3D renderizadas (rama `propuesta-3D`)

## Contexto
Las piezas actuales son vectores «plano premium» (`PieceIcons.kt`, opción A del 29-11-2026).
El autor quiere comparar con piezas 3D renderizadas (marfil y granate lacado) antes de decidir.
Es una prueba de diseño: el juego no cambia. `docs/PLAN.md` (fase 6, «sin imágenes») y `docs/DISENO.md` no cambian hasta que el autor elija.

## Orden de trabajo (pedido por el autor)
1. Copio este plan a `docs/piezas-3d/PLAN.md` al salir del modo plan.
2. Creo el worktree `.claude/worktrees/propuesta-3D` con la rama `propuesta-3D`.
3. **Piloto: una sola pieza, el peón** (la más fácil: solo perfil girado, sin booleanas ni modelo externo).
   - Peón marfil y peón granate, render 512 × 512, contorno opcional, WebP y contraste.
   - Una hoja pequeña: el peón en casilla clara y oscura, modos Noche y Día, junto al peón de `alt-A-plano`.
   - **Me paro y te enseño el resultado.** Sigo con las otras cinco piezas solo si das el visto bueno al aspecto (luz, materiales, escala).
4. Después: pasos 1–5 completos para las seis piezas.

## Herramientas (estado actual)
- Hay: `python3` 3.12 con Pillow 10.2 (PNG, WebP con transparencia, FreeType). Gradle y Compose Desktop (`ImageComposeScene`), como en `PieceStyleShots.kt`.
- No hay: `blender`, `numpy`, ImageMagick, `cwebp`.
- Decisión: **el autor instala Blender** (por ejemplo `sudo snap install blender --classic`). Blender trae su propio Python con numpy, así que no hace falta nada más.
- Paso 0: espero su aviso y compruebo `blender --version` y `blender -b --python-expr "import numpy"`.

## Aislamiento
- Rama nueva `propuesta-3D` desde `version-3.0-tableros` (HEAD 3ab4b82), en el worktree `.claude/worktrees/propuesta-3D` (como en METODOLOGIA-DISENO §2.9).
- Copio `local.properties` (ignorado por git) al worktree para que Gradle encuentre el SDK.
- Scripts en `docs/piezas-3d/herramientas/`; renders sin retocar en `docs/piezas-3d/render/`.
- Entregables en `docs/piezas-3d/` (movidos desde `docs/piezas-3d/` a petición del autor).
- No toco el móvil ni el emulador. No hago commit.

## Paso 1. Modelos (Blender sin interfaz, `docs/piezas-3d/herramientas/piezas.py`)
- Rey, dama, torre, alfil y peón: perfil Staunton sencillo girado (*lathe*, `bmesh.ops.spin`), con bisel y suavizado.
  - Base común: mismo diámetro y misma altura en todas las piezas; todas apoyadas en z = 0.
  - Detalles con booleanas: almenas de la torre, corte del alfil, puntas y bolas de la dama, cruz del rey (cajas biseladas).
  - Proporciones gruesas, sin molduras finas: deben leerse a 60 dp.
- Caballo: modelo «Chess Set» de Poly Haven (autor Riley Queen, licencia **CC0**), glTF 1k. Uso solo la malla del caballo, sin sus texturas, con nuestra base y nuestro material, a la misma escala.
  - Plan B si la malla no encaja: caballo propio, extruido de la silueta `KNIGHT` de `PieceIcons.kt` con bisel (sin licencia de terceros).
  - Licencia en `docs/licencias/CC0-PolyHaven-chess-set.md` del worktree (fuente, autor, URL, licencia). Sin commit.

## Paso 2. Render (Cycles en CPU)
- 512 × 512 px, PNG RGBA, fondo transparente (`film_transparent`). Cámara ortográfica a 12° de elevación, la misma para todas.
- Misma escala: el rey ocupa ~90 % del alto; la base de todas cae en la misma fila de píxeles (lo compruebo por script).
- Luz: principal de área arriba a la izquierda y delante; relleno débil a la derecha; luz de contorno detrás a la derecha (separa el granate del azul).
- Sombra: plano «shadow catcher» con sombra suave abajo a la derecha, dentro del alfa (sirve en cualquier casilla).
- Materiales (Principled BSDF, gestión de color «Standard» para respetar los tokens):
  - Marfil: color entre `Ivory` e `IvoryLit`, subsurface suave, rugosidad media.
  - Granate lacado: color `Garnet`, capa de laca (*coat*) con brillo, reflejo arriba a la izquierda.
  - Sin oro en las piezas (el oro es del marco).
- 128–256 muestras con OpenImageDenoise. Doce ficheros: `marfil-rey.png`… `granate-peon.png`.

## Paso 3. Retoque y medidas (Pillow, `docs/piezas-3d/herramientas/post.py` y `contraste.py`)
- Contorno fino opcional sobre el alfa (como la opción A: `IvoryInk` en marfil, `IvoryLit` en granate). Hago las dos variantes; entrego la que cumpla 3:1 y enseño la otra en la hoja.
- WebP de cada pieza: sin pérdida y con pérdida (calidad 90), a 512 y a 256 px. Mido los tamaños.
- Contraste WCAG de cada pieza sobre los seis tonos de `PaletteTest.everyPieceShowsOnEverySquare` (`BoardColors.LightSquare`, `DarkSquare`, `IvoryLit`, `IvoryEdge`, `SquareDarkLit`, `SquareDarkEdge`):
  - con el color medio de los píxeles opacos (regla de DISENO §4);
  - con el anillo del contorno;
  - el porcentaje de píxeles por debajo de 3:1 (las sombras del 3D).

## Paso 4. Hojas comparativas (Kotlin, `desktopApp/src/test/kotlin/app/zor/ama/Piece3dShots.kt` en el worktree)
- Copia de la estructura de `notas/diseno/herramientas/PieceStyleShots.kt`: `ImageComposeScene` 2160 × 1300, densidad 3, `goldFrame` y `polishedSquares` de `BoardView.kt`, `PIECE_SIZE_FRACTION`, `BOARD_ELEVATION`.
- Las PNG se cargan con `org.jetbrains.skia.Image.makeFromEncoded(...).toComposeImageBitmap()` y `BitmapPainter` con filtrado medio.
- Solo corre con `AMA_DESIGN`: `AMA_DESIGN=1 ./gradlew :desktopApp:test --tests '*Piece3dShots*'`. `./gradlew test` la salta.
- Hojas:
  1. `hoja-3d.png`: modo oscuro y claro, marfil y granate, casilla elegida dorada, piezas ampliadas (formato de `alternativas/`).
  2. `hoja-3d-4x4.png`: tablero 4x4 (`polishedSquares(4)`).
  3. `hoja-3d-vs-plano.png`: los mismos tableros con «3D renderizado» y con `alt-A-plano` (`PieceIcons.piece` con `BoardColors.shadingOf`).
  4. `hoja-3d-arrastre.png`: pieza levantada a `DRAG_SCALE` con la sombra de levantar (`LIFT_SHADOW_ALPHA`), y el tablero de Alto contraste, que sigue plano y vectorial.
- Miro cada hoja antes de enseñarla y corrijo lo evidente.

## Paso 5. Informe (`docs/piezas-3d/INFORME.md`, en español, corto)
- Tabla de contraste por pieza y casilla (3:1 o más).
- Peso en el APK: suma de los WebP elegidos (512 frente a 256 px; con y sin pérdida). El empaquetado no recomprime WebP.
- Coste de dibujo frente a los vectores: decodificación al arrancar, memoria (512² × 4 B = 1 MiB por imagen; 12 MiB, o 3 MiB a 256 px), dibujo de un mapa de bits frente a la rasterización de `rememberVectorPainter`. Pensado para el Cubot. Tiempo de decodificación medido en escritorio como referencia.
- Integración: `composeResources/drawable/*.webp`, `painterResource(Res.drawable...)` o caché propia de `ImageBitmap` por tipo y color; giro de `Celebration.FINISHED` (`rotationY`) con una imagen plana; Alto contraste sigue con `PieceIcons`; cambios necesarios en `PLAN.md`, `DISENO.md`, `TECNOLOGIA.md` y `PaletteTest`.
- Arrastre y pieza levantada (con la hoja 4).
- Recomendación razonada.
- Scripts en `docs/piezas-3d/herramientas/`.

## Ficheros
- Nuevos en la rama `propuesta-3D`: `desktopApp/src/test/kotlin/app/zor/ama/Piece3dShots.kt`, `docs/licencias/CC0-PolyHaven-chess-set.md` (cuando exista el caballo).
- Nuevos en `docs/piezas-3d/`: 12 PNG, `webp/`, 4 hojas, `INFORME.md`, `herramientas/`.
- Sin cambios: código del juego, `docs/PLAN.md`, `docs/DISENO.md`, `notas/diseno/README.md` (te diré si quieres añadir la fila).

## Verificación
- Miro las 12 PNG y las 4 hojas con el visor de imágenes.
- Un script comprueba: 512 × 512, RGBA, esquinas transparentes, misma fila de base en las doce.
- `contraste.py` da la tabla del informe; marco cada caso por debajo de 3:1.
- La hoja compila y corre en el worktree con `AMA_DESIGN=1`; informo de la salida real de Gradle.
