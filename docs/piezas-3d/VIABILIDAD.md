# Piezas 3D — estudio de viabilidad

Fecha: 28-12-2026. Base: rama `propuesta-3D` con `develop` (versión 3.5.2) unido. Amplía el piloto del peón ([CONTINUAR.md](CONTINUAR.md)).

## Conclusión
**Es viable, como estilo opcional.** Las piezas «plano premium» deben seguir siendo el estilo por defecto.
No hay ningún obstáculo técnico. Faltan cinco piezas, corregir el granate y una decisión del autor sobre las reglas.

## Qué se ha comprobado
- La unión de `develop` no da conflictos. `./gradlew test` pasa con la rama unida, y `Piece3dShots` dibuja la hoja.
- **Escala: resuelto.** El peón 3D, agrandado a la altura del plano (80 % de la imagen), se lee igual de bien o mejor: `hoja-piloto-peon-escala.png`. La hoja es una simulación: amplía la imagen del piloto ×1,36. La versión final necesita un render nuevo, porque la ampliación corta la sombra por la derecha.
- **Contraste: falla en dos temas.** El piloto solo midió el tema «Azul». Ahora hay cinco temas (`GUIA.md` §10, mejora 32).

Contraste mínimo de cada pieza (el mejor entre relleno y contorno, en el tono más desfavorable). El límite es 3:1 (`DISENO.md` §4):

| Tema | Marfil, clara | Marfil, oscura | Granate, clara | Granate, oscura |
|---|---|---|---|---|
| Azul | 8,07 | 7,65 | 3,84 | 9,19 |
| Madera | 5,18 | 3,47 | **2,46** | 4,17 |
| Mármol | 7,53 | 3,31 | 3,58 | 3,35 |
| Acero y bronce | 6,05 | 3,21 | **2,88** | 3,86 |
| Nácar y ébano | 8,18 | 8,38 | 3,89 | 10,07 |

El granate plano sí cumple en esas dos casillas (3,49 y 4,08). La causa son los brillos: el color medio del render es `#A34D5A`, más claro que `Garnet` (`#9E1B32`).
Soluciones posibles: menos brillo en la laca, un color base más oscuro o un segundo contorno oscuro. Se mide con `herramientas/contraste.py`.

## Coste (estimación a partir del peón)
- **Tamaño del APK:** entre 0,2 MB (WebP de 512 px, calidad 90) y 0,7 MB (512 px sin pérdida) para las doce imágenes. El APK pesa 73 MB: menos del 1 %.
- **Memoria:** 1 MiB por imagen de 512 px. Una partida usa un solo color, así que son 6 MiB como máximo.
- **Resolución:** en un móvil de 1080 px de ancho, una pieza en 3x3 ocupa unos 320 px. Con 256 px se vería borrosa: se usan 512 px.
- **Sin medir:** el dibujo y el arrastre en el móvil más lento (`DISENO.md` §9). Hay que medirlo antes de unir el cambio.

## Integración en el código
- `BoardView.kt` pide la imagen de la pieza en tres sitios: la casilla, el deslizamiento y el arrastre. Los tres deben usar una función común que elija entre vector e imagen.
- Las animaciones (salto, giro y desaparición del reto a ciegas) actúan sobre la capa: sirven igual para una imagen.
- Al arrastrar habría dos sombras: la del render y la de pieza levantada. Hay que quitar una.
- Con Alto contraste siguen los vectores. El botón del menú y los iconos de Ajustes también.
- `PaletteTest` debe comprobar el contraste de las imágenes en todos los temas.
- La mejora 32 dice que las piezas no cambian con los temas. Un estilo de piezas es un ajuste nuevo: primero cambia `GUIA.md` y después `DISENO.md` §5 bis, `ARQUITECTURA.md`, `PLAN.md` (fase 6) y el `README.md`.

## Riesgos
| Riesgo | Respuesta |
|---|---|
| El caballo es la pieza más difícil | Malla CC0 de Poly Haven («Chess Set», Riley Queen; el modelo sigue disponible). Plan B: la silueta `KNIGHT` con bisel. |
| Seis piezas de estilo desigual | Misma base, luz, cámara y materiales en `piezas.py`. Hoja con las seis antes de integrar. |
| Las imágenes no cambian de color por código | Un color nuevo exige otro render. Los scripts lo repiten en unos 40 s por imagen. |
| Peor lectura para personas mayores | Estilo opcional y prueba en un móvil real. |

## Fases propuestas
1. **Arte.** Rey, dama, torre, alfil y caballo; granate corregido; altura propia para cada pieza. Hojas en 3x3 y 4x4, con los cinco temas.
2. **Decisión del autor** con las hojas delante. Sin su aprobación no hay fase 3.
3. **Integración** como estilo opcional: primero los documentos, después el código y los tests.
