# Piezas 3D renderizadas — estado para continuar

Fecha: 29-11-2026. Carpeta movida de `notas/diseno/piezas-3d/` y `tmp/piezas-3d/` a `docs/piezas-3d/` el mismo día. Estado: **en pausa tras el piloto del peón**. El autor no está seguro de que el 3D quede mejor que «plano premium» (opción A).
Actualización (28-12-2026): estudio con la versión 3.5.2 en [VIABILIDAD.md](VIABILIDAD.md). El resto del arte está abierto a contribuciones en el [issue #1](https://github.com/danielfgit/ama/issues/1).
El juego no ha cambiado. `docs/PLAN.md` (fase 6, «tablero sin imágenes») y `docs/DISENO.md` siguen igual.

## Dónde está cada cosa
| Ruta | Qué es |
|---|---|
| `PLAN.md` | El plan completo aprobado (pasos 1–5, hojas, informe). |
| `marfil-peon.png`, `granate-peon.png` | Peón definitivo (192 muestras), 512 × 512, con contorno. |
| `sin-contorno/` | El mismo render sin contorno. |
| `webp/` | WebP de prueba: con y sin contorno, 512 y 256 px, sin pérdida y calidad 90. |
| `medidas.json` | Contraste y tamaños medidos por `post.py`. |
| `hoja-piloto-peon.png` | Peón 3D junto al peón plano, en el tablero pulido, modos Noche y Día. |
| `herramientas/` | Scripts: `piezas.py` (Blender), `post.py` (contorno, WebP y medidas), `preview.py` (vista rápida). |
| `render/` | Renders sin retocar de Blender (`mask-*.png` es la silueta sin suelo) y vistas rápidas `prev-*.png`. |

- Worktree: `.claude/worktrees/propuesta-3D`, rama `propuesta-3D` (desde 3ab4b82, `version-3.0-tableros`). **Sin commits.**
- Todo está en git, en la rama `propuesta-3D`: esta carpeta `docs/piezas-3d/` y `desktopApp/src/test/kotlin/app/zor/ama/Piece3dShots.kt`.
- Si el worktree ya no existe: `git worktree add .claude/worktrees/propuesta-3D propuesta-3D` y copiar `local.properties`.

## Herramientas
- Blender 5.3.0 instalado por el autor (snap, `/snap/bin/blender`). Trae Python con numpy 2.3.
- `python3` del sistema con Pillow 10.2 (WebP con transparencia). Sin numpy ni ImageMagick.

## Cómo repetir el piloto (desde la raíz del worktree)
```
blender -b --factory-startup --python docs/piezas-3d/herramientas/piezas.py -- docs/piezas-3d/render peon 192
python3 -I docs/piezas-3d/herramientas/post.py docs/piezas-3d/render docs/piezas-3d peon 4
AMA_DESIGN=1 ./gradlew :desktopApp:test --tests '*Piece3dShots*' --rerun
```
- `piezas.py`: perfil girado (`bmesh.ops.spin`), base común `FOOT`, cámara ortográfica a 12°, `ORTHO = 3.75`, base delante en el 92 % del alto. Luz principal arriba a la izquierda (única que hace sombra), relleno y luz de contorno sin sombra. Suelo «shadow catcher». Gestión de color «Standard». Las energías se cambian con las variables `KEY`, `FILL` y `RIM`.
- Materiales: marfil `#EFE0BA` con subsurface 0,25 y laca 0,25; granate `#9E1B32` con laca 1,0 (rugosidad 0,04).
- `post.py`: el contorno se dibuja alrededor de `mask-*.png` (render sin suelo): `IvoryInk` en marfil, `IvoryLit` en granate, como la opción A. El último argumento es el grosor en px (4).
- `Piece3dShots.kt` usa `BasicText` y `AmaFonts`: los tests de `desktopApp` no ven material3.
- Unos 40 s por imagen a 192 muestras (CPU de 8 núcleos). Para probar, 64 muestras.

## Resultados del piloto
- Contraste: **el contorno es obligatorio.**
  - Sin contorno, el marfil sobre casilla clara da de 1,0 a 1,2, y el granate sobre casilla azul de 1,75 a 2,6.
  - Con contorno, todas las casillas pasan de 3:1: el marfil da de 7,6 a 11,6 y el granate de 3,8 a 13,9.
- Color medio del granate renderizado: `#A34D5A` (más claro que `Garnet` por los brillos).
- Peso de un peón: 7–8 KB en WebP de 256 px con pérdida, y 44–55 KB en WebP de 512 px sin pérdida. Para doce piezas, entre 100 y 600 KB (estimación).
- **Problema principal: la escala.** Con la misma escala que el rey, el peón ocupa el 59 % del alto de la imagen. El peón plano ocupa el 80 %. En el tablero se ve mucho más pequeño: es un riesgo de lectura para personas mayores.

## Decisiones pendientes del autor
1. ¿Seguir con el 3D o quedarse con «plano premium»? (duda principal)
2. Luz y materiales: ¿gustan?
3. Escala: la misma para todas (realista, peón pequeño) o cada pieza agrandada hasta llenar la casilla (más legible).
4. Grosor del contorno (ahora 4 px a 512).

## Siguientes pasos si se sigue
1. Perfiles de rey, dama, torre y alfil en `piezas.py`. Las almenas, el corte del alfil, las puntas de la dama y la cruz se hacen con booleanas.
2. Caballo: «Chess Set» de Poly Haven (Riley Queen, CC0, glTF 1k; `https://polyhaven.com/a/chess_set`). Se usa solo su malla, con nuestra base y nuestro material. Licencia en `docs/licencias/`. Plan B: caballo extruido de la silueta `KNIGHT` de `PieceIcons.kt`.
3. Hojas: `hoja-3d.png`, `hoja-3d-4x4.png`, `hoja-3d-vs-plano.png` y `hoja-3d-arrastre.png` (ver `PLAN.md`, paso 4).
4. `INFORME.md`: contraste, peso en el APK, coste de dibujo en el Cubot, integración y recomendación.
   - Ideas para la integración: `composeResources/drawable/*.webp` con caché de `ImageBitmap` por tipo y color.
   - Dibujar con `FilterQuality.Medium` o guardar las imágenes a 256 px.
   - El giro de `Celebration.FINISHED` se ve plano con una imagen.
   - El Alto contraste sigue con `PieceIcons`.
5. Si el autor elige el 3D: cambiar primero `docs/PLAN.md`, `docs/DISENO.md` y `docs/TECNOLOGIA.md` (dicen «sin imágenes»), y después el código.
