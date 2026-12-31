# Cómo se hizo AMA

Este documento cuenta la historia de AMA: de una idea en una hoja a un juego para tres plataformas.
Las fechas y las cifras salen de `git log` y de los documentos de `docs/`.

## Índice
1. [La idea y el regalo](#1-la-idea-y-el-regalo)
2. [Cronología](#2-cronología)
3. [Las fases y las versiones](#3-las-fases-y-las-versiones)
4. [El trabajo con agentes](#4-el-trabajo-con-agentes)
5. [Decisiones importantes y sus motivos](#5-decisiones-importantes-y-sus-motivos)
6. [Errores y lo que se aprendió](#6-errores-y-lo-que-se-aprendió)
7. [Cifras](#7-cifras)
8. [Lo que viene](#8-lo-que-viene)

---

## 1. La idea y el regalo

A los padres del autor les gusta mucho el ajedrez. Los dos juegan en un móvil Android.
El autor quiso hacerles un juego propio: sencillo, con letra grande, sin anuncios y sin internet.

<img src="manual/img/menu.png" alt="Menú principal de AMA con la imagen del tablero y los botones" height="420">

*El menú de la versión 3.5.2, sin contenido personal.*

**La idea cabía en una hoja.** Dos tableros de 3x3 con 5 piezas. Uno es el reto y no se toca. En el otro se mueven las piezas, con las reglas del ajedrez.
El jugador debe copiar el reto con el menor número de movimientos. Siete retos encadenados forman una partida.
La misma hoja ya pedía mejoras: deshacer, tiempo, varias partidas, el mínimo de jugadas, resolver paso a paso y jugar entre varias personas.
Casi todas están hoy en el juego.

**El nombre.** AMA significa «Ajedrez Maestro y Aprendiz». La versión que recibieron los padres lleva un subtítulo y una dedicatoria personales.
Esos textos no están en el repositorio: se escriben en `local.properties`, que Git no guarda.

**Cuatro objetivos:**
- Un regalo para los padres.
- Aprender Kotlin y Compose Multiplatform. El autor venía de Java, TypeScript y Spring, y sabía algo de Kotlin.
- Aprender desarrollo móvil: Android SDK, emulador, `adb`, APK y pruebas en móviles reales.
- Aprender a dirigir un agente de IA (Claude Code): modelos, modo plan, subagentes, tareas programadas y límites de uso.

**Restricciones.** Sin fines comerciales. Sin servidores propios: desde el 20-12-2026, GitHub Actions repite los tests y genera instaladores de demostración. Desde el 28-12-2026 publica también el manual y los diagramas en GitHub Pages. Un presupuesto de IA muy limitado (plan Pro).
Esta última restricción explica muchas decisiones de método de la sección 4.

**Las pruebas.** La hermana, el cuñado y las hijas del autor probaron el juego antes de la entrega.
Las hijas aportaron además las fotos y otro material para el Rincón secreto.

**La entrega.** El 24-12-2026, el padre del autor fue el primero en recibir el juego. No le prestó mucha atención hasta saber que era un regalo del autor, y lo miró rápido.
La madre lo probó al día siguiente. Una pista le descubrió pronto el Rincón secreto, y se rio del padre, que también lo encontró.
El padre se emocionó con el vídeo, y la madre con la carta. Desde entonces juegan todos los días.
Casi todo lo que han pedido ya estaba en el juego, bloqueado hasta ganar medallas.

---

## 2. Cronología

Todas las fechas son de 2026.

| Fecha | Qué pasó |
|---|---|
| 14-11 | Conversación sobre el juego y la tecnología. Primeros documentos: reglas (`GUIA.md`), tecnología y plan |
| 15-11 | Proyecto base y fases 2 a 5b en un día: reglas, solver, generador y guardado. Los tests pasan de 47 s a 1,5 s |
| 17 y 18-11 | Revisión de código gigante antes de la pantalla de juego (empezó el 15-11). Agotó el límite de uso y se reanudó por partes |
| 19-11 | Fase 5c: los hallazgos de la revisión, en sesiones cortas. Primeras piezas dibujadas y primera pantalla de juego |
| 20-11 | Fase 7 (partida completa) y las versiones 1.1 a 2.1. El día de más commits |
| 21-11 | Tres revisiones de la 2.1 y sus correcciones. Arreglo de márgenes en un móvil estrecho |
| 23 y 24-11 | Textos cortados (fase 9a), revisión de seguridad y registro de errores (fase 8) |
| 26-11 | Licencia AGPL y dedicatoria fuera del código. El repositorio se hace público |
| 29-11 | Estudio de riesgos del 4x4, diseño «Azul y oro pulido», ajustes con pestañas y versiones 3.0, 3.1 y 3.2 |
| 30-11 | Versiones 3.2.2 a 3.2.5: desbloqueos, temas de lujo, primeros pasos y correcciones |
| 1-12 | Revisión de `develop` contra `main` y versión 3.2.6 con sus correcciones |
| 2-12 | Versiones 3.3 (sorpresas) y 3.4 (ayuda) |
| 20-12 | GitHub Actions: tests, instaladores de demostración, vista previa y Release en borrador. Versión 3.5.0 con el vídeo personal. El repositorio vuelve a ser privado |
| 21-12 | Fase 9c: escritorio y versión visible (3.5.1). Pruebas del autor en Linux y en el móvil |
| 22-12 | Revisión de código de la 3.5.1 y versión 3.5.2 |
| 24-12 | **Entrega a los padres:** APK firmado de la 3.5.2 |
| 26-12 | Documentación reescrita para publicar el proyecto |
| 28-12 | El repositorio vuelve a ser público. Manual de usuario, diagramas de arquitectura, guía para colaborar y Release 3.5.2 |
| 29-12 | APK de demostración firmado en GitHub Actions, vista previa pública y roadmap |
| 30-12 | Seguridad de dependencias: política de avisos, Dependabot y CodeQL. Se actualizan Gradle y AGP |

---

## 3. Las fases y las versiones

El [plan](PLAN.md) tiene dos partes: fases hasta la primera entrega y versiones con mejoras.
**Una versión no es una entrega.** Es un hito de organización. La primera entrega fue la 3.5.2 (ver la sección 6.6).

### Fases

| Fase | Contenido | Estado |
|---|---|---|
| 1 | Proyecto base desde la plantilla de JetBrains | Hecha |
| 2 | Reglas de las piezas en `core` | Hecha |
| 3 | Solver BFS: mínimo de jugadas y solución paso a paso | Hecha |
| 4 | Generador de partidas con semilla | Hecha |
| 5 | Guardado JSON y notación | Hecha |
| 5b | Velocidad de los tests y JUnit 5 | Hecha |
| 5c | Preparación de la pantalla de juego (51 hallazgos) | Hecha |
| 6 | Pantalla de juego: piezas, tableros, tocar y arrastrar | Hecha |
| 7 | Partida completa: reloj, guardar, enviar y abrir | Hecha |
| 8 | Revisión de seguridad y registro de errores | Hecha |
| 9 | Mejoras estéticas: textos cortados, ajustes con pestañas y escritorio | Hecha |
| 10 | Entrega a los padres (3.5.2, solo APK) | Hecha |
| 12 | Instrucciones para el usuario | Hecha |

Las fases 5b y 5c no estaban en el plan. Salieron de problemas reales: tests lentos y una revisión con muchos hallazgos.
Las fases 8 y 9 salieron de las pruebas en móviles reales y de la preparación de la entrega. El 20-12-2026 se renumeraron: las ramas conservan los nombres antiguos (8b, 8c, 8d).

### Versiones
Las versiones, con su fecha y su contenido, están en el [CHANGELOG](../CHANGELOG.md). En resumen:

| Versiones | Contenido |
|---|---|
| 1.1 a 1.6 | Menú, sonido, reto del día, varias partidas, tiempo, accesibilidad y medallas |
| 2.0 y 2.1 | Dificultad, peones y desafío entre dos personas |
| 3.0 a 3.2 | Tableros 4x4, reto a ciegas, pista suave y viaje con premios |
| 3.3 y 3.4 | Sorpresas, ayuda y «Acerca de» |
| 3.5 | Vídeo personal, escritorio y correcciones de la entrega |

Las mejoras tienen un número fijo en `GUIA.md` §10. El orden de trabajo siguió un criterio simple: primero lo visual y sencillo, después las dependencias y el aporte al juego.
Esta es la tabla con la que se trabajó, con el motivo de cada puesto. Se escribió antes de hacer las mejoras.

| Orden | Mejora | Motivo |
|---|---|---|
| 1 | 26. Menú principal | Visual. Es la puerta de entrada de todo lo demás. Continuar, Nueva partida y Abrir partida ya están (fase 7). |
| 2 | 23. Dedicatoria | Visual y trivial. Va en el menú. |
| 3 | 25. Pantalla de ajustes | Visual. Las demás opciones cuelgan de ella. Se construye junto a la primera opción (15). |
| 4 | 15. Piezas en su sitio | Visual y sencilla. Primera opción de la pantalla de ajustes. Desactivada por defecto. |
| 5 | 1. Mínimo del reto | Sencilla: el reto ya lleva su mínimo (`Challenge.minMoves`). |
| 6 | 14. Estrellas | Visual. Se calcula con el contador y el mínimo. |
| 7 | 13. Modo claro y oscuro | Visual. `Theme.kt` ya tiene los colores. Segunda opción de ajustes y base del alto contraste (20). |
| 8 | 9. Sonido y animaciones | Visual. Usa las estrellas para el sonido del mínimo. El sonido necesita código por plataforma. |
| 9 | 19. Jugadas que faltan | Sencilla: un BFS desde el Juego actual. Opción de ajustes. |
| 10 | 16. Reto del día | Sencilla: semilla a partir de la fecha. Da mucho valor a dos jugadores sin red. Entra en el menú. |
| 11 | 17. Compartir resultado | Completa la 16. Reutiliza el menú Compartir de §8. Incluye las estrellas. |
| 12 | 18. Reiniciar el reto | Regla del contador decidida. |
| 13 | 24. Guardado automático | Base de la 3, la 21 y la 4. |
| 14 | 3. Varias partidas | Necesita el guardado automático. Añade Mis partidas al menú. |
| 15 | 21. Estadísticas | Necesita varias partidas guardadas. |
| 16 | 4. Ver y repetir partidas | Necesita varias partidas guardadas. |
| 17 | 2. Tiempo y número de retos | Opciones de ajustes. La fórmula del tiempo está decidida. |
| 18 | 10. Aviso de tiempo | Necesita la 2 y la 9. |
| 19 | 20. Accesibilidad | Opciones de ajustes. Reutiliza los temas de la 13. |
| 20 | 22. Rehacer | Poco aporte. |
| 21 | 11. Medallas | Necesita las estrellas (14) y las estadísticas (21). |
| 22 | 27. Ayuda y acerca de | Aporta poco. Sencilla: reutiliza el texto de las reglas. Con ella el menú gana el botón Ayuda. |
| 23 | 8. Tutorial | Mucho aporte, pero enseña la interfaz. Se hace cuando la interfaz ya no cambia mucho. |
| 24 | 7. Peones | Cambia el `core`: generador, guardado y dibujo. Es independiente, pero grande. |
| 25 | 5. Multijugador | La más grande. Necesita la 3, la 16, la 17 y la 21. Se hace como «desafío» sin perfiles. |
| — | 28. Dificultad | Pedida por el autor tras jugar la 1.6. Versión 2.0, con los peones. |
| — | 33, 34 y 35. Sorpresas | Versión 3.3. El regalo personal: carta, puzle con fotos y fechas. El contenido personal queda fuera del repositorio. |
| — | 36. Piezas rivales | Idea sin versión. Se estudia después de la entrega a los padres. |
| — | 37. Vídeo en el Rincón | Versión 3.5. Botón en el Rincón secreto (33). Sin `personal/video.mp4` no sale. |
| — | 38. Imagen personal | Versión 3.5. `personal/imagen.png` sustituye a la imagen del menú y genera el icono de Android. |

---

## 4. El trabajo con agentes

AMA se construyó con Claude Code. El autor decidía y revisaba; el agente escribía la mayor parte del código y de los documentos.
Las normas de trabajo están en [METODOLOGIA.md](METODOLOGIA.md). Aquí se cuenta cómo se trabajó y de dónde salieron esas normas.

### Primero el diálogo, después los documentos
El proyecto no empezó con código. Empezó con una conversación sobre el juego, las plataformas y la experiencia del autor.
De ahí salieron `GUIA.md` (las reglas), `TECNOLOGIA.md` y `PLAN.md`.
- **Tecnología.** Claude recomendó opciones y el autor eligió Kotlin. Las versiones se fijaron después.
- **Reglas.** Con `/plan`, Claude leyó las reglas informales del autor y preguntó lo que no estaba claro. Las preguntas iban en bloque y con una propuesta por defecto.
- **Proyecto base (15-11).** El autor generó la plantilla con el asistente de Kotlin Multiplatform de JetBrains e instaló el SDK con el `android` CLI. Claude lanzó el emulador y sacó capturas.

**La regla más importante:** las reglas del juego mandan sobre el código. Un cambio de reglas se escribe primero en la guía y después en el código.

### El ciclo de cada paso
1. Sesión limpia para cada fase o tarea.
2. Modo plan: el agente lee los documentos, propone un plan y pregunta las dudas con opciones.
3. El autor aprueba o corrige el plan.
4. Un commit por paso, con los tests en verde.
5. Prueba en el emulador o en el móvil cuando hay interfaz.
6. Un fichero de seguimiento, fuera de Git, guarda la salida real de los tests y las divergencias con el plan.
7. Revisión de código al cerrar, y merge con `--no-ff`.

Aparecieron tres variantes:
- Sesiones de aprendizaje, cortas y sin tocar código: qué es Compose, qué es la semilla, qué es `expect/actual`.
- Un plan único para varias versiones. La 1.3 a la 1.5 se hicieron seguidas en una sesión.
- Sesiones cortas por hallazgo de revisión, con un commit cada una.

### Reglas para cualquier agente
`AGENTS.md` reúne las reglas en inglés, para que sirvan a cualquier agente. `CLAUDE.md` solo apunta a él. Algunas nacieron de un error:
- Ningún fichero fuera del repositorio. Los temporales van en `tmp/`.
- Nunca `jvmToolchain(25)`: Android no puede cargar ese bytecode.
- `safeDrawingPadding()`, nunca `safeContentPadding()` (ver la sección 6.3).
- Nunca datos que localicen a una persona (apellidos, correos, teléfonos, direcciones). Los nombres de pila sí pueden aparecer.
- Hablar con el autor en español claro: frases cortas, voz activa, un término por concepto.

**El origen de la regla de idioma (15-11-2026).** El autor había oído que un inglés técnico controlado mejora las respuestas del modelo. Esa norma es ASD-STE100.
No existe una norma equivalente en español, así que se copiaron sus reglas de estilo como instrucción. El agente las sigue de forma razonable, no certificada.

**Un dato sobre esa regla.** En una prueba del 20-11-2026, la misma pregunta dio una respuesta un 29 % más corta con la regla.
Fue una sola medida, así que es una pista y no una prueba.

### El contexto de cada sesión
El agente no recuerda las sesiones anteriores: lee lo que se le manda leer. Hasta diciembre, `AGENTS.md` obligaba a leer 8 documentos, unas 36.600 palabras, también para un bug pequeño.
Se cambió en cuatro pasos, terminados el 31-12-2026:
- **Lectura por tarea.** Una lista dice qué leer para un bug, una función nueva o una revisión. El agente busca la sección y lee solo esa.
- **Seguimiento archivado.** El fichero de seguimiento, fuera de Git, conserva lo abierto. Las fases cerradas van a un archivo.
- **Reglas sin historial.** `GUIA.md` dice cómo es el juego hoy. Las versiones y sus fechas están en el [CHANGELOG](../CHANGELOG.md).
- **Arquitectura más corta.** `ARQUITECTURA.md` dice qué hace cada clase. El detalle está en los comentarios del código.

| Lectura, en tokens | Antes | Después |
|---|---|---|
| Documentos obligatorios y `AGENTS.md` | 65.000 | 3.000, más lo que pida la tarea |
| Sesión de un bug, con código | unos 72.000 | 13.000 |
| Fichero de seguimiento | 31.000 | 3.600 |
| `GUIA.md` entera | 27.700 | 25.400 |
| `ARQUITECTURA.md` entera | 20.600 | 17.300 |
| Filas de 11 clases principales de `ARQUITECTURA.md` | 2.600 | 960 |

Son estimaciones, a 3,5 caracteres por token. No se han medido en sesiones reales.

Casi todo el ahorro viene de los dos primeros pasos. Los otros dos dieron otra ganancia: al contrastar los documentos con el código aparecieron errores.
Por ejemplo, `ARQUITECTURA.md` decía que el nombre del jugador admite 20 caracteres, y el límite es 10. Un agente que confía en un dato falso escribe código incorrecto.

**Lo aprendido:** no se trata de dar más contexto al agente, sino el adecuado y sin errores.

### Modelos y presupuesto
Hasta el 20-11-2026, la sesión principal usó cuatro modelos según la tarea:

| Modelo | Turnos | Parte | Uso típico |
|---|---|---|---|
| Sonnet 5.5 | 2706 | 59 % | Implementación general y documentos |
| Opus 5.5 | 1210 | 26 % | Planes, diseño de pantalla y análisis de reglas |
| Haiku 5.5 | 654 | 14 % | Commits, git y pruebas en el emulador |
| Fable 5.2 | 16 (más subagentes) | menos del 1 % | Revisiones profundas |

El `Co-Authored-By` de cada commit lleva el modelo activo al hacer el commit, no el que escribió el código.

Con el plan Pro hay un límite por sesión de 5 horas y otro semanal, que Claude y Claude Code comparten. Ese límite marcó el ritmo. El trabajo pesado se programó para justo después de cada reinicio del límite.
Muchas revisiones y tareas largas corrieron de noche, como tareas programadas, con los resultados escritos a disco.

### Sesiones cortas o largas
AMA llevó más de 100 sesiones de Claude Code. Al autor le costó aprender que rendían más muchas sesiones cortas que una larga.
Con los modelos más recientes, su impresión ha cambiado: ahora una sesión larga le resulta más productiva. No lo ha medido.

### Subagentes
Se usaron poco y con un fin claro. El caso más útil fue el **verificador independiente** de la fase 3.
Un subagente escribió un solver en Python sin ver el código del juego. Solo leyó las reglas.
Usó otro método y coincidió con el BFS en los 600 pares de tableros de la prueba.
También se usaron para analizar las mejoras de `GUIA.md` §10 y como buscadores de las revisiones `max`.

### Skills y memoria
- La skill propia `compose-ui` recoge las reglas de interfaz. Se usaron también las incluidas `code-review`, `run` y `claude-api`.
- `adaptive` y `android-cli` (de Google) se instalaron, pero no se invocaron como skill. No se copian al repositorio.
- La memoria del agente guarda decisiones y estado entre sesiones, fuera de Git.

### Scripts de apoyo
El agente escribió scripts cortos para medir y comprobar. Vivían en `tmp/`, fuera de Git, y muchos se borraron al terminar su tarea.
Estos son algunos ejemplos:

| Script | Para qué sirvió |
|---|---|
| `tap_text.py` | Buscar un texto en el árbol de accesibilidad del móvil y tocarlo con `adb`. Así el toque no depende de coordenadas fijas |
| `wp-tour.sh` y `cb-tour.sh` | Recorrer las pantallas en dos móviles con varios tamaños de letra y guardar una captura de cada una. Ayudaron a revisar los textos cortados (sección 6.3) |
| `medir.py` y `serie.py` | Medir el color de las piezas granates en capturas y fotogramas del móvil. Sirvió para comprobar el fundido de «Mirar» en la 3.2.6 |
| `release.sh` | Compilar una sonda de `core` en release y medir tiempos en el móvil, sin instalar la aplicación |
| `Drive.java` y `run2.sh` | Abrir la versión de escritorio en una pantalla virtual (Xephyr), enviarle teclas y guardar capturas. Usaban una carpeta personal aparte, para no tocar las partidas reales |
| `sum.py` | Sumar los tests, fallos y errores de los informes XML de JUnit |
| `check_apk.py` | Listar los ficheros de contenido personal que lleva un APK |
| `render.py` | Dibujar propuestas de temas de tablero para compararlas |
| `manual-img.py` | Recortar y reducir las capturas del móvil para el manual |

El verificador independiente de la fase 3 sí se conserva en el repositorio, en `tools/solver-check/`.

### Comparar herramientas antes de elegir
El 28-12-2026 el autor necesitaba diagramas para explicar la arquitectura. Solo conocía Mermaid y quería algo más actual.
No eligió por la descripción de cada herramienta, sino por su resultado con el mismo encargo:

1. **Pedir opciones.** El agente buscó herramientas y propuso candidatas, con sus ventajas y sus límites.
2. **Un encargo real y pequeño.** Las mismas dos vistas en LikeC4, D2, Mermaid y Archify: los módulos con sus componentes, y qué pasa al mover una pieza. Los datos salieron del código.
3. **Sin compromiso.** Todo se hizo en `tmp/`, sin instalar programas en el sistema y sin commits.
4. **Verlas juntas.** Una galería mostraba las ocho figuras. El agente dijo lo mejor y lo peor de cada herramienta, también los fallos de sus propias figuras.
5. **Mirar la fuente.** El autor pidió los ficheros de origen antes de decidir. El aspecto se ve un día; la fuente se mantiene siempre.
6. **Decidir.** El agente recomendó D2 para la memoria y Archify para la defensa. El autor eligió LikeC4 (motivos en la sección 5).

**Lo aprendido:** un prototipo pequeño con datos reales decide mejor que una lista de características. La recomendación del agente ayuda, pero decide el autor.

### Ramas y worktrees
- Una rama por fase, versión, revisión o experimento de diseño.
- De la 1.3 a la 2.1, las ramas se apilaron: cada versión salía de la anterior y esperaba a su revisión. Costó: un arreglo en la 1.3 debía pasar a las siguientes.
- `develop` reúne el trabajo en curso desde el 29-11-2026.
- Los merges son visibles (`--no-ff`). Dos veces hubo que rehacer uno que salió como avance rápido.
- Nada llega a `main` sin revisar. La fase 7 se mergeó, la revisión encontró 10 defectos y el merge se deshizo.
- Las tareas aisladas usan un worktree, como el de este documento.

---

## 5. Decisiones importantes y sus motivos

| Decisión | Motivo |
|---|---|
| Kotlin Multiplatform y Compose Multiplatform | Un solo código para Android, Windows y Linux. Kotlin es el paso natural desde Java |
| `core` en Kotlin puro, sin interfaz | Las reglas se prueban sin pantalla. Así cada regla de la guía tiene un test que la cita |
| Piezas vectoriales dibujadas en código | Los símbolos Unicode cambian entre sistemas y en Android pueden salir como emoji |
| Generador propio con semilla (`SeededRandom`, SplitMix64) | El algoritmo de `kotlin.random.Random` puede cambiar entre versiones de Kotlin. Con él, la misma semilla daría otra partida |
| La partida es determinista a partir de la semilla | El reto del día y el desafío funcionan sin red: basta con la misma semilla |
| El guardado lleva el primer tablero y todos los retos | La semilla sola no basta si el generador cambia. En una prueba, 81 de 200 semillas cambiaban su primer reto |
| Gradle con JDK 25 y bytecode 17 | Android no carga bytecode más nuevo. El plugin `ama.jvm17` lo fija en todos los módulos |
| «Versión» no es «entrega» | Evita proteger guardados y etiquetar hitos que nadie ha instalado |
| Sin servidores: el registro de errores se queda en el dispositivo | El jugador lo envía a mano si quiere ayuda. No hace falta ningún servicio externo ni permiso |
| Tipo de fichero propio (`.ama`) | Con `.json`, WhatsApp abría AMA para cualquier JSON (ver la sección 6.5) |
| Sin datos personales en el repositorio | Un portafolio presentable y la intimidad de la familia. La dedicatoria y el contenido personal viven fuera de Git |
| 4x4 con un límite de 2 s por partida en el móvil | Una persona mayor no debe esperar. Por eso hay conjuntos de piezas excluidos en los niveles altos |
| Ajustes con pestañas | La lista había crecido tanto que costaba encontrar una opción |
| Diagramas con LikeC4, y no con D2, Archify o Mermaid | Todo está en un solo fichero, más simple que los demás y casi igual de bonito. Los menús de la web para cambiar de diagrama y exportar son prácticos. El autor prefiere C4 a UML |

---

## 6. Errores y lo que se aprendió

### 6.1 Las revisiones de código

**La revisión gigante (15 a 18-11).** Antes de la pantalla de juego, el autor pidió la revisión más profunda (`max`).
Lanzó muchos agentes en paralelo y en menos de media hora agotó el límite de uso de 5 horas. Varios agentes fallaron con errores 429.
El autor reanudó cada agente por separado, en días distintos y tras cada reinicio del límite. Los dos últimos se programaron para las 2:55 de la madrugada.
El resultado fue una lista única de **51 hallazgos**. La fase 5c los resolvió con **21 commits**.
Faltó la verificación final de `max`: cada hallazgo se verificó al resolverlo.

**Lo aprendido:**
- Pocos agentes a la vez, uno o dos.
- Cada agente escribe su informe a disco en cuanto termina.
- El trabajo pesado empieza justo después del reinicio del límite.
- Una revisión pequeña y a tiempo es más barata que una grande al final.

**Un experimento (20-11).** La misma zona del código se revisó con dos niveles de esfuerzo:

| | `high` | `xhigh` |
|---|---|---|
| Hallazgos | 5 | 12 |
| Importantes | 1 | 2 |
| Coste estimado | 1,03 $ | 2,75 $ |
| Coste por hallazgo | 0,21 $ | 0,23 $ |

El coste por hallazgo fue casi igual. `xhigh` encontró fallos que cruzan varios ficheros. El autor prefirió `high` por tener menos ruido.

**Las revisiones de la versión 3.** Tras la 3.0, la 3.1 y la 3.2 hubo revisiones de `medium` y `xhigh`.
El 1-12-2026, una revisión `max` comparó `develop` con `main`: 7 buscadores, 7 verificadores y un barrido final.
Encontró 7 fallos importantes. La versión 3.2.6 los corrigió.
Esta vez sí hubo verificación de cada hallazgo, el paso que faltó en la primera revisión `max`.
La revisión de la 3.5.1 dio lugar a la 3.5.2, la versión entregada.

**Un nivel mal escrito.** Escribir `hight` no da error: la revisión reutiliza el último nivel escrito.

### 6.2 El rendimiento del BFS

El solver recorre todos los tableros alcanzables por niveles (búsqueda en anchura). En 3x3 es rápido. En 4x4 no lo es.

**Tests lentos (fase 5b).** Con 96 tests, la suite tardaba 47 s. Casi todo era el generador (38,9 s).
Dos cambios lo bajaron a unos 1,5 s:
- El BFS para en el nivel que necesita el reto.
- El tablero se guarda en un `Int` compacto, con 3 bits por casilla.

Las partidas de las semillas 1 a 60 salieron idénticas tras el cambio. El rendimiento mejoró sin cambiar ninguna partida.

**El móvil real (19-11).** En el móvil de pruebas, la llamada más lenta tardó unos 150 ms.
Bastaba para no poner pantalla de espera, pero congelaba la pantalla unos 9 fotogramas. Por eso los cálculos corren fuera del hilo de la interfaz.

**El 4x4 (29-11).** El estudio de riesgos ([ARQUITECTURA.md](ARQUITECTURA.md), sección 10) midió antes de programar:
- **Memoria:** con las estructuras de entonces, el caso más grande ocupaba unos 216 MB de los 256 MB por app. Con una estructura compacta, unos 102 MB.
- **Tiempo:** con 6 piezas en 4x4, un solo BFS completo tardaba 3,47 s en el móvil (debug). Las 6 piezas quedaron solo para 3x3.
- **Tres conjuntos de piezas** alcanzan casi el doble de tableros. Crear su partida tardaba de 2,6 a 3,6 s. Se excluyeron en Difícil y Experto.
- **Debug frente a release:** en debug, una partida Experto llegó a 2,5 s. En release, la peor tardó 1,65 s. El límite se mide en release, que es lo que se entrega.

La búsqueda desde los dos extremos bajó la mediana de la pista de 987 µs a 341 µs.
Un umbral fijo decidió el resto: todo cálculo de más de 50 ms sale del hilo de la interfaz.

### 6.3 Los textos cortados

Al instalar la 2.1 en un segundo móvil, los botones de dificultad salían cortados: «Nor», «Dific», «Expe».
En el emulador y en el primer móvil se veían bien.

**La causa**, medida con `adb`: ese móvil declara márgenes de gestos de 45 dp a cada lado, incluso con tres botones de navegación.
`safeContentPadding()` los sumaba, y la app solo veía 270 dp de ancho de 360.
El arreglo fue `safeDrawingPadding()`, y la regla pasó a `AGENTS.md`.

Después se revisaron todos los textos con la letra del sistema al 100 %, 130 % y 200 %. Algunos cambios:
- Los niveles pasaron a botones de color con un icono de barras y el nombre debajo.
- Los botones reducen el texto para caber.
- La fila superior tiene una altura fija, para que el tablero no encoja cuando crecen las tarjetas.

**Lo aprendido:** el emulador no basta. Cada móvil real encontró algo distinto.

### 6.4 El determinismo

Una partida depende solo de su semilla. Proteger esa regla exigió cuidado en sitios inesperados:
- **El generador aleatorio.** `SeededRandom` (SplitMix64) sustituye a `kotlin.random.Random`, cuyo algoritmo podría cambiar.
- **El orden de los movimientos.** Invertir el orden del rey cambiaba 34 de 60 partidas, y ningún test fallaba. Ahora un test fija ese orden.
- **Una pieza nueva.** Añadir el peón al sorteo habría cambiado todas las semillas. La configuración del generador lista los tipos de pieza, y el peón solo entra con su opción.
- **Un caballo congelado.** En 3x3, un caballo en el centro no tiene movimientos. Pasaba en un 14 % de las partidas, aproximadamente. El generador descarta ese tablero.
- **Grupos congelados.** Con agujeros, dos piezas podían bloquearse entre sí toda la partida (semillas 135 y 14507). La 3.2.6 los descarta.
- **El test dorado.** La partida de la semilla 1 no puede cambiar sin querer. Un test de compatibilidad protege además las partidas sin agujeros.

### 6.5 Los ficheros que llegan de fuera

- **WhatsApp y `.json`.** AMA aceptaba el tipo `application/json`. Al tocar cualquier JSON en WhatsApp, Android abría AMA sin preguntar.
  El arreglo: un fichero `.ama` con un tipo propio, `application/vnd.zor.ama+json`.
- **Ficheros recibidos.** La revisión de seguridad encontró un fallo. Con sus propios permisos, la app leía cualquier fichero que otra app le pasara.
  Ahora solo acepta direcciones `content://` que no sean de la propia app.
- **El nombre del jugador.** Solo letras y números, hasta 10. La misma regla limpia el nombre que llega dentro de una partida.

### 6.6 «Versión» no era «entrega»

El plan numeraba las versiones como si fueran entregas. El agente las trató así y recomendó etiquetarlas y empaquetarlas.
El autor lo aclaró el 20-11-2026: son hitos de organización. La primera entrega fue la de los padres (fase 10), con la 3.5.2.
**Lo aprendido:** definir los términos al empezar un plan. Y el agente debe preguntar cuando una palabra implique usuarios reales.

### 6.7 Probar en un móvil con `adb`

El agente aprendió a probar en el móvil con `adb`: toques, capturas, grabaciones y el árbol de accesibilidad.
Algunas lecciones:
- Un doble toque necesita dos toques lanzados casi a la vez.
- Antes de cambiar los ajustes del móvil, el agente copia los datos de la app. Al terminar, los restaura.
- Una grabación a 30 fotogramas por segundo midió el fundido del Reto a ciegas.

### 6.8 Lecciones de método

**Aciertos**
- Diálogo primero y documentos como fuente de verdad.
- Modo plan con preguntas y opciones antes de tocar código.
- Verificación fuerte: tests que citan la regla, test dorado, verificador independiente, emulador y móvil real.
- Contexto limpio por tarea y revisiones en sesión aparte.
- Commits pequeños y trazables. Deshacer un merge cuando hace falta.
- Una guía de estilo explícita para las respuestas.
- Cuestionar las recomendaciones del agente en lugar de aceptarlas o rechazarlas sin más.

**Mejorable**
- **La revisión como cuello de botella.** Con ramas apiladas, 57 commits esperaron revisión. Es mejor una revisión pequeña al cerrar cada hito.
- **Probar con usuarios reales antes.** La prueba con los padres llegó al final.
- **Reglas solo consultivas.** «Nada fuera del espacio de trabajo» vive en `AGENTS.md`, pero los agentes dejaron salidas en `/tmp`. Lo obligatorio debe ir en permisos o hooks.
- **Historial con caducidad.** Claude Code borra las sesiones antiguas (`cleanupPeriodDays`). Lo importante debe quedar en el repositorio.

### 6.9 El proyecto como curso

AMA también fue un curso de Kotlin, de móvil y de agentes. Las herramientas fueron `APRENDER_KOTLIN.md`, `GLOSARIO.md` y las sesiones de preguntas sin tocar código.
El agente explicó cada hallazgo de revisión antes de que el autor decidiera.

---

## 7. Cifras

Datos del 31-12-2026, sobre la rama `develop`. El código Kotlin no cambia desde el 26-12-2026, salvo comentarios.

| Dato | Valor | Fuente |
|---|---|---|
| Primer commit | 14-11-2026 | `git log` |
| Entrega a los padres | 24-12-2026 | `CHANGELOG.md` |
| Commits en `develop` | 400 (63 merges) en 23 días de trabajo | `git log` |
| Tests en `core` y en `shared` | 545 en `core` (más 9 de tiempo en `:core:performanceTest`), 463 en `shared` y 11 en `desktopApp`, 0 fallos | `./gradlew test` |
| Suite de `core` al empezar la fase 5b | 96 tests en 47 s | historial de la fase 5b |
| Líneas de Kotlin sin tests | unas 15 900 | `git ls-files` y `wc -l` |
| Líneas de Kotlin de tests | unas 13 900 | `git ls-files` y `wc -l` |
| Líneas de `core` (sin tests) | unas 3 200 | `git ls-files` y `wc -l` |
| Mejoras numeradas en `GUIA.md` | 39 | `GUIA.md` §10 |
| Hallazgos de la revisión previa a la fase 6 | 51 | sección 6.1 |
| Fallos importantes de la revisión del 1-12-2026 | 7, corregidos en la 3.2.6 | sección 6.1 |
| Tableros alcanzables en 3x3 con 5 piezas (por conjunto) | de 3 780 a 15 120 | `ARQUITECTURA.md` |
| Tableros alcanzables en 4x4 con 5 piezas (por conjunto) | de 131 040 a 524 160 | `ARQUITECTURA.md` |
| Partida 4x4 más lenta en el móvil (release) | 1,65 s, límite 2 s | sección 6.2 |
| Versión de la aplicación | 3.5.2 | `gradle.properties` |
| Duración estimada del proyecto | 62 h - 65 h, incluidas las pruebas y los despliegues en varios entornos | Medidas del autor y estimación a partir del historial de `git` |

Las líneas cuentan todo, también comentarios y líneas vacías.

**Consumo total de tokens.** AMA costó unos 4.000 millones de tokens. Así se reparten por modelo:

| Modelo | Tokens (millones) | Parte | Salida (millones) |
|---|---|---|---|
| Sonnet 5.5 | 1.900 | 48 % | 17 |
| Opus 5.5 | 1.520 | 39 % | 14 |
| Haiku 5.5 | 420 | 11 % | 2 |
| Fable 5.2 | 100 | 3 % | 4 |
| Total | 3.950 | 100 % | 37 |

### El coste: suscripción frente a API

Con los precios de la API, los tokens de AMA habrían costado unos 4.000 $.
Ese coste es inviable para un proyecto así, tanto para un producto como para aprender.

Con una suscripción, el coste es aceptable. La suscripción costó 36 € y AMA usó la mitad, aproximadamente.
Por apenas 20 €, es un método de aprendizaje bastante bueno.

Además, buena parte de esos tokens se podría haber evitado:
- Al principio, el autor no sabía cómo funcionaba la caché.
- Algunas tareas se repitieron para comparar consumo, tiempo y calidad entre modelos y técnicas. Por ejemplo, la revisión de código se hizo con Fable, Opus y Sonnet.

**Lo aprendido:** es muy importante llevar la cuenta del consumo y analizar las estadísticas.
Así la manera de trabajar se adapta siempre a las novedades del *harness* (Claude Code) y del modelo en uso.

---

## 8. Lo que viene

- Las observaciones de los padres decidirán los siguientes cambios del juego.
- Hay tres propuestas sin fecha: variantes del puzle, versión web y piezas 3D. Ver el [roadmap](../README.md#roadmap).
- La versión web y las piezas 3D tienen una issue en GitHub. [CONTRIBUTING.md](../CONTRIBUTING.md) explica cómo colaborar.
