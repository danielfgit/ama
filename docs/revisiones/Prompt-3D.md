❯ 1. Azul y oro pulido (Recomendado)
     Sigue la imagen tmp/ama_tablero.png y el arte del menú: marco de oro con brillo, casillas con relieve, fondo con luz y viñeta. Es lo que ya conocen tus padres, pero de calidad de estudio.
  2. Madera de club
     Tablero de madera cálida (nogal y arce), piezas de boj y ébano, fondo de tapete verde o cuero. Clásico y acogedor; cambia la identidad actual.
  3. Mármol y bronce
     Casillas de mármol claro y oscuro, marco de bronce, tono de museo. Muy elegante, algo más frío.
  4. Type something.


1. Vector con volumen (Recomendado)
     Sigo dibujando en código, pero con degradados, brillo, sombra propia y sombra en el suelo. Nítidas a cualquier tamaño, cambian de color y valen para 4x4. Mantiene la decisión de la fase 6 (sin imágenes).
  2. Imágenes 3D renderizadas
     PNG/WebP con aspecto 3D, como el arte del menú. El salto mayor, pero hay que generar 12 imágenes coherentes (6 piezas x 2 colores) y cambia la decisión de la fase 6.
-------------------------------------

 Eres un diseñador visual trabajando en AMA, un juego de ajedrez 3x3 en Kotlin + Compose Multiplatform, regalo para personas mayores. Responde en español.

  OBJETIVO: el autor no está contento con el efecto 3D actual de las piezas (degradado diagonal + brillo horizontal tipo "torneado" + sombra elíptica en el suelo). Propón entre 4 y 6 ALTERNATIVAS de estilo de pieza y entrégalas como PNG para que las compare.

  DÓNDE TRABAJAR (obligatorio):
  - Trabaja SOLO dentro de /home/dvtest/ama/.claude/worktrees/diseno-oro/tmp/alt/ (una copia del proyecto, proyecto Gradle independiente). No toques nada fuera de esa carpeta, salvo escribir los PNG en /home/dvtest/ama/.claude/worktrees/diseno-oro/tmp/diseno/alternativas/.
  - No ejecutes git. No uses /tmp. No interactúes con ningún móvil ni con adb. No modifiques el proyecto principal: otro agente está editando /home/dvtest/ama/.claude/worktrees/diseno-oro/shared en paralelo.
  - Usa siempre ./gradlew dentro de tmp/alt.

  CÓMO:
  - Lee primero tmp/alt/docs/DISENO.md (dirección artística "Azul y oro pulido", tokens, contraste), tmp/alt/shared/src/commonMain/kotlin/app/zor/ama/PieceIcons.kt (siluetas en una rejilla 45x45, PieceShading, cómo se construye el ImageVector), DesignTokens.kt y BoardView.kt (funciones públicas goldFrame y polishedSquares(n, isSelected), BoardColors).
  - Crea un fichero de test nuevo en tmp/alt/desktopApp/src/test/kotlin/app/zor/ama/PieceStyleShots.kt, siguiendo el patrón de DesignShots.writeSketch4x4 (ImageComposeScene, Density(3f), AmaTheme, encodeToData PNG; dale un Thread.sleep(300) y render extra para que carguen las fuentes). Puedes también editar PieceIcons.kt DENTRO de tmp/alt si te hace falta (por ejemplo hacer públicas las siluetas o añadir variantes); es una copia desechable.
  - Lánzalo con: cd tmp/alt && AMA_DESIGN=alt ./gradlew :desktopApp:test --tests 'app.zor.ama.PieceStyleShots' --rerun -q
  - Ideas de alternativas (elige y mejora; al menos una debe ser sobria y casi plana):
    A) Plano premium: relleno liso, sin degradado, solo una sombra suave proyectada (desplazada abajo-derecha, difusa).
    B) Relieve sutil: degradado vertical muy suave (sin banda de brillo) y un filo interior claro arriba (bisel), sin sombra en el suelo.
    C) Ribete de oro: relleno liso con contorno dorado fino (oro del marco), como pieza de colección.
    D) Ficha/medallón: cada pieza dentro de una ficha redonda con borde de oro, como una moneda.
    E) Esmalte: color liso con un único reflejo curvo blanco en la parte alta (tipo cerámica vidriada).
    F) Silueta de alto contraste elegante: sin contorno, con sombra interior.
  - Para CADA alternativa genera UN PNG (por ejemplo alt-A-plano.png), de unos 2160x1300 px, con cuatro tableros 3x3 pulidos (usa goldFrame + polishedSquares, marco activo): modo oscuro (fondo AmaPalettes.Noche.background) con piezas marfil y con piezas granate, y modo claro (fondo AmaPalettes.Dia.background) con piezas marfil y con piezas granate. Pon las 6 piezas (rey, dama, torre, alfil, caballo, peón) repartidas en casillas claras y oscuras, y una casilla elegida (dorada). Añade un título con el nombre de la alternativa (texto con la tipografía de AmaTheme).
  - Genera además alt-0-actual.png con el estilo actual (PieceShading de BoardColors.shadingOf) en el mismo formato, para comparar.
  - Respeta el contraste: cada pieza debe verse en cada casilla (relleno o contorno con 3:1 o más; ver PaletteTest).
  - Mira tú mismo los PNG generados (con la herramienta Read) y corrige lo que se vea mal antes de terminar.

  ENTREGA: un informe corto en español con, por cada alternativa: nombre, ruta absoluta del PNG, qué la hace distinta, ventajas e inconvenientes para personas mayores, y cómo se implementaría en PieceIcons.kt (qué cambiaría, en pocas líneas). Termina con tu recomendación.