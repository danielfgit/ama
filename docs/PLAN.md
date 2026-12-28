# AMA — Plan de construcción

Hoja de ruta del proyecto. Las reglas están en [GUIA.md](GUIA.md), la tecnología en [TECNOLOGIA.md](TECNOLOGIA.md) y las versiones tal como ocurrieron en [CHANGELOG.md](../CHANGELOG.md).
Cada fase termina con algo que se puede probar.

## Fases

| Fase | Contenido | Estado |
|---|---|---|
| 1 | Proyecto base: proyecto Gradle Kotlin Multiplatform, «hola mundo» en Linux y en el móvil | Hecha |
| 2 | Reglas en `core`: tablero, piezas, movimientos legales y bloqueo | Hecha |
| 3 | Solver BFS: mínimo de jugadas y solución paso a paso | Hecha |
| 4 | Generador de partidas con semilla | Hecha |
| 5 | Guardado JSON y notación | Hecha |
| 5b | Rendimiento de los tests y JUnit 5 (de 47 s a 1,5 s) | Hecha |
| 5c | Preparación de la fase 6: resolver la revisión previa (51 hallazgos) | Hecha |
| 6 | Pantalla de juego: piezas vectoriales, tocar y arrastrar, deshacer y pista | Hecha |
| 7 | Partida completa: reloj, guardar, enviar y abrir partidas | Hecha |
| 8 | Seguridad y registro de errores (antes 8c) | Hecha |
| 9 | Mejoras estéticas: 9a textos cortados en móviles grandes (antes 8b), 9b ajustes con pestañas (antes 8d), 9c escritorio y versión visible | Hecha |
| 10 | Entrega a los padres (antes 8) | Hecha: versión 3.5.2, APK, 24-12-2026 |
| 12 | Instrucciones para el usuario, con capturas y letra grande | En revisión: manual escrito el 28-12-2026, falta la lectura del autor |

La fase 11 es un plan personal del autor y no forma parte del repositorio.
Las fases 5b y 5c no estaban en el plan inicial. Salieron de problemas reales: tests lentos y una revisión con muchos hallazgos.
El 20-12-2026 se renumeraron las fases. Las ramas y los commits antiguos conservan los nombres viejos (véase el [CHANGELOG](../CHANGELOG.md)).

## Reglas de trabajo
- Se trabaja una fase o un paso de versión cada vez. Un commit por paso.
- Cada versión empieza con un **paso 0: documentos y decisiones**. Primero cambian `GUIA.md` y este plan, después el código.
- Los tests van primero en `core`. `./gradlew test` debe pasar antes de cada commit.
- Las versiones (1.1, 2.0, 2.1…) fueron hitos de organización. La primera release fue la 3.5.2.

## Fase 8 — Seguridad y registro de errores
- Revisión de todo lo que entra desde fuera: el nombre del jugador y los ficheros de partida que se abren.
- Registro de errores para dar soporte a distancia, sin servidores y sin permisos nuevos. Las reglas están en `GUIA.md` §10.25: nunca guarda nombres, textos de partida, rutas ni mensajes de excepción.
- La partida enviada es un fichero `.ama` (JSON) con tipo propio, para que WhatsApp no abra AMA con cualquier `.json`.
- La app acepta solo direcciones `content://` que no sean suyas.

## Fase 9 — Mejoras estéticas
- **9a.** Ningún texto se corta en móviles grandes, con la letra normal y la grande.
- **9b.** Los ajustes se agrupan en tres pestañas con icono: «Partida», «Ayudas» y «Aspecto».
- **9c.** Escritorio: título con la versión, tecla Esc, barra y teclas de desplazamiento, flechas y marco de foco (`GUIA.md` §10, mejora 39).

## Fase 10 — Entrega a los padres
- APK firmado en local con una clave propia. Nunca se sube a GitHub.
- La versión entregada es la **3.5.2**. El instalador de Windows no se entregó.
- **Listo cuando:** los dos padres pueden instalar y jugar sin ayuda.

## Fase 12 — Instrucciones para el usuario
- Escribirlas a partir de `GUIA.md`, con capturas y en un lenguaje sencillo y letra grande.
- La fuente es [manual/manual.adoc](manual/manual.adoc). `./gradlew manual` genera el HTML y el PDF (ver [TECNOLOGIA.md](TECNOLOGIA.md), «Manual de usuario»).

## Versiones y mejoras
Las mejoras tienen un número fijo en `GUIA.md` §10, con su estado. Se agruparon en versiones por dependencia y por impacto visual:

| Grupo | Contenido |
|---|---|
| 1.x | Menú y ajustes, sonido, reto del día, varias partidas, tiempo y accesibilidad, medallas |
| 2.x | Dificultad y peones, desafío entre dos personas, registro de errores |
| 3.0 a 3.2 | Tableros 4x4, reto a ciegas, pista suave y viaje con premios |
| 3.3 y 3.4 | Sorpresas, ayuda y «Acerca de» |
| 3.5 | Vídeo personal, escritorio y correcciones de la entrega |

Cada versión, con su fecha, está en el [CHANGELOG](../CHANGELOG.md).
