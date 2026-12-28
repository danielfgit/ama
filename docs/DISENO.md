# AMA — Diseño visual «Azul y oro pulido»

Estado: **aplicado** (29-11-2026, rama `diseno-oro`). Cubre todas las pantallas.
Este documento fija el aspecto. Las reglas del juego siguen en `GUIA.md`. Si las dos chocan, gana `GUIA.md`.

## 1. Dirección artística
- **Idea:** un tablero de regalo. Madera lacada azul, marfil y oro, bajo una luz cálida.
- **Referencia:** `presentation.png` (menú).
- **Tono:** elegante y cálido. Nada de neón, nada de colores chillones.
- **Prioridad:** primero se lee, después se admira. Un adorno que resta legibilidad se quita.

<img src="manual/img/menu.png" alt="Menú principal de AMA con la imagen del tablero y los botones" height="420">

## 2. Luz
- Una sola luz, **arriba a la izquierda**.
- Brillos: arriba y a la izquierda de cada objeto.
- Sombras: abajo y a la derecha, suaves y cortas.
- Todo lo que se puede tocar tiene relieve. Lo que no se toca es plano o está hundido.

## 3. Paleta
Los nombres son los de `DesignTokens.kt`.

### Oro (marco, bordes, botón principal)
| Token | Color | Uso |
|---|---|---|
| `GoldShadow` | `#7A5A12` | Filo inferior, sombra del metal |
| `GoldBase` | `#B8892B` | Cuerpo del metal en sombra |
| `GoldMid` | `#E0B04A` | Cuerpo del metal |
| `GoldBright` | `#FFD54F` | Brillo principal (el oro actual) |
| `GoldGlint` | `#FFF1B8` | Reflejo, destellos |

### Azul (fondo y casillas oscuras)
| Token | Color | Uso |
|---|---|---|
| `NavyDeep` | `#050A24` | Viñeta, esquinas del fondo |
| `NavyNight` | `#0A1238` | Fondo abajo |
| `NavyRoyal` | `#14246B` | Fondo arriba |
| `SquareDark` | `#1E2E66` | Casilla oscura |
| `SquareDarkLit` | `#2B3F86` | Brillo de la casilla oscura |
| `SquareDarkEdge` | `#172457` | Esquina en sombra de la casilla oscura |

### Marfil (casillas claras, tarjetas, piezas blancas)
| Token | Color | Uso |
|---|---|---|
| `IvoryShade` | `#D9C79A` | Sombra del marfil |
| `Ivory` | `#F3E6C4` | Casilla clara, tarjeta |
| `IvoryLit` | `#FFF8E7` | Brillo, pieza blanca |
| `IvoryEdge` | `#E6D5AA` | Esquina en sombra de la casilla clara |
| `IvoryInk` | `#4A3414` | Contorno de las piezas de marfil con volumen |

### Granate (piezas negras)
| Token | Color | Uso |
|---|---|---|
| `GarnetShade` | `#5E0F1E` | Sombra |
| `Garnet` | `#9E1B32` | Cuerpo (el actual) |
| `GarnetLit` | `#C8344F` | Brillo |

Los colores con significado no cambian: verde = en su sitio y destino, oro = elegido, rojo = tiempo que se acaba.

## 4. Contraste (obligatorio)
- Texto sobre su fondo: **4,5:1** o más (WCAG AA). En Alto contraste: **7:1**.
- Pieza sobre casilla: **3:1** o más, medido con el color medio de la pieza (`Garnet`, `IvoryLit`). El contorno cuenta en las casillas donde el relleno no llega.
- Los degradados no bajan del contraste: se mide con el tono más desfavorable.
- `PaletteTest` comprueba todo lo anterior.

## 5. Formas
- Radios: tablero 10 dp, tarjetas 14 dp, botones de pastilla (mitad del alto).
- Marco del tablero: 8 dp (activo) y 6 dp (Reto). Oro biselado: banda de arriba iluminada, lados en oro medio, banda de abajo en sombra, filo claro por fuera y filo oscuro junto a las casillas. El marco del Reto es un oro más apagado.
- Casillas: luz suave desde arriba a la izquierda en cada casilla; el marco proyecta sombra en el borde de arriba y en el izquierdo.
- Sombra bajo el tablero: 10 dp. Halo del tablero activo: anillos cada vez más tenues (el desenfoque no existe en todas las plataformas).
- Tablero Reto sin resolver: velo azul más ligero (30 %) con viñeta en los bordes.
- Bordes de tarjeta: 2 dp, oro con degradado.
- Botones: alto mínimo 64 dp. Al pulsar bajan 2 dp y pierden la sombra.

## 5 bis. Piezas
- Estilo **«Plano premium»** (opción A, elegida el 29-11-2026 entre siete alternativas): mismas siluetas, color liso, su contorno y una sombra suave proyectada abajo a la derecha (la silueta tres veces, más ancha y más tenue, desplazada 1,6 × 2 unidades de la rejilla de 45).
- Marfil: `IvoryLit` con contorno `IvoryInk`. Granate: `Garnet` con contorno `IvoryLit`.
- Se descartó el primer intento con volumen (degradado, brillo de «torneado» y sombra en el suelo): ensuciaba el marfil y añadía ruido bajo la base.
- Al arrastrar, la pieza crece (como antes) y deja una sombra más ancha y difusa: parece levantada.
- Con Alto contraste, las piezas son planas, como antes.
- Las imágenes se guardan en memoria por tipo y color (`PieceIcons`): no se construyen en cada fotograma.

<img src="img/capturas/partida-3x3.jpg" alt="Partida con las piezas granates sobre casillas azules y de marfil" height="420">

*Piezas granates.*

## 5 ter. Fondo, tarjetas, botones y banner
- Fondo de la pantalla de juego (`amaBackground`): degradado de la paleta, una luz suave detrás de los tableros y una viñeta en los bordes. Noche: luz azul y viñeta `NavyDeep`. Día: luz blanca y viñeta de oro muy tenue.
- Tarjetas (`amaCard`): pergamino con la parte alta más clara, borde de oro con degradado y sombra de 3 dp. También el botón redondo «otra vez».
- Botones (`AmaButton`, `AmaIconButton`): degradado del color del botón, filo claro arriba y sombra de 4 dp; al pulsar bajan 2 dp y pierden la sombra. Con texto claro el degradado solo oscurece; con texto oscuro solo aclara. Así nunca baja el contraste.
- Progreso: los segmentos hechos son gemas de oro.
- Banner («¡Reto completado!», «¡Partida terminada!»): cinta con borde de oro y sombra; título en Playfair Display negrita cursiva, dorado en Noche; un brillo lo cruza una vez al aparecer (900 ms, solo con Animaciones).
- Pastilla del tiempo: borde de oro con degradado.
- Con Alto contraste todo esto es plano, como antes (`AmaPalette.polished` = falso).

## 5 quater. Celebraciones
- Reto resuelto: además del salto de las piezas, 16 destellos de oro (estrellas de cuatro puntas) salen del centro del tablero, crecen, giran y se apagan en 1,1 s.
- Partida terminada: además del baile de las piezas, 48 papelitos de confeti (oro, marfil y granate) caen sobre el tablero durante 2 s.
- Las partículas son siempre las mismas (semilla fija). Código en `Celebrations.kt`; los tiempos, `SPARKLE_MILLIS` y `CONFETTI_MILLIS`.
- Solo con Animaciones. También con Alto contraste: es movimiento, no un degradado.

## 5 quinquies. Resto de pantallas (paso 6)
- Menú, Ajustes, Mis partidas, Medallas, Estadísticas, visor, comparación, resumen, diálogos y pantalla avanzada usan `amaBackground` y `amaCard`.
- Títulos de pantalla, título del resumen y de los diálogos, y la dedicatoria del menú: Playfair Display, en oro en Noche (`bannerTitle`).
- Diálogos: la cinta del banner (degradado y borde de oro).
- La imagen del menú lleva marco de oro redondeado y sombra.
- Se quedan planas a propósito: la partida dañada y la medalla que falta (gris), para que se distingan.

<img src="manual/img/ajustes-aspecto.png" alt="Pestaña Aspecto de los ajustes en modo claro" height="420">

*Ajustes en modo claro.*

## 6. Tipografía
- **Títulos y mensajes** («¡Reto completado!», nombre de la pantalla): *Playfair Display* negrita y negrita cursiva (decidido el 29-11-2026). Licencia OFL.
- **Números y textos**: *Nunito* normal, seminegrita y negrita (decidido el 29-11-2026). Redondeada, amable y con el cero sin barra. Licencia OFL.
  - Se probó antes *Atkinson Hyperlegible Next*. Se descartó: su cero lleva barra («Ø») y no tiene variante sin ella.
- Ficheros en `shared/src/commonMain/composeResources/font/`. Licencias en `docs/licencias/`. Código en `Typography.kt`.
- Cubren todas las letras del español. No tienen ★, ☆ ni ✓: el sistema las dibuja con su fuente de reserva.
- Tamaños mínimos: texto 15 sp, valores 22 sp, botones 22 sp. Se respeta el tamaño de letra del sistema.

## 7. Movimiento
- Todo el movimiento nuevo obedece al ajuste **Animaciones**. Con él desactivado no queda nada.
- Tiempos cortos: 150–250 ms para respuestas al toque, 600–1600 ms para celebraciones.
- Nada se mueve en bucle salvo el halo del tablero activo, que es lento (1,6 s) y suave.
- Las celebraciones nunca tapan el tablero más de 2 s.

## 8. Alto contraste
- Las paletas Noche y Día usan este diseño.
- Con Alto contraste, el tablero y las piezas se dibujan planos: mismos colores, sin degradados, brillos ni sombras. Decidido el 29-11-2026; regla en `GUIA.md` §10, mejora 20.

## 9. Rendimiento
- El tablero se dibuja en un solo `drawWithCache`. Los pinceles se crean una vez por tamaño.
- Las imágenes de las piezas se recuerdan por tipo y color.
- Prueba en el móvil más lento (Cubot): el arrastre debe ir fluido.

## 10. Pasos
| Paso | Contenido | Estado |
|---|---|---|
| 0 | Este documento | Hecho |
| 1 | Tokens (`DesignTokens.kt`) y tipografía (`Typography.kt`) | Hecho |
| 2 | Tablero como objeto físico (`BoardView.kt`) | Hecho |
| 3 | Piezas «plano premium» (`PieceIcons.kt`) | Hecho |
| 4 | Panel, botones y fondo (`Theme.kt`, `GameLayout.kt`) | Hecho |
| 5 | Celebraciones (`Celebrations.kt`) | Hecho |
| 6 | Resto de pantallas | Hecho |

Cada paso terminó con capturas antes y después (vertical, apaisado, claro, contraste y piezas granates).
