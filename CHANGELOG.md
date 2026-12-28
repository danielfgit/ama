# Historial de versiones

Este documento cuenta las versiones de AMA como ocurrieron. Las fechas y los números salen de `gradle.properties` y del historial de Git.

**Una versión no es una release.** Hasta la 3.5.1 cada número fue un hito de organización: nadie instaló esas versiones y nadie tenía partidas guardadas con ellas.
**La primera release fue la 3.5.2**, entregada a los padres el 24-12-2026, solo como APK (sin instalador para Windows).
La 1.0.0 fijó el sistema de versiones el 19-11-2026, antes de la pantalla de juego. No hubo una «versión 1.0» entregada.

## Cómo leer los nombres de fase
El 20-12-2026 se renumeraron las fases. Las ramas y los mensajes de commit conservan los nombres antiguos.

| Nombre antiguo | Nombre actual |
|---|---|
| 8b, textos cortados en móviles grandes | 9a |
| 8c, seguridad y registro de errores | 8 |
| 8d, ajustes con pestañas | 9b |
| 8, entrega a los padres | 10 |
| 9, instrucciones para el usuario | 12 |

## Versiones

| Versión | Fecha | Qué trae |
|---|---|---|
| 1.0.0 a 1.0.3 | 19 y 20-11-2026 | `ama.version` pasa a ser la única versión de la app. Correcciones de la barra de estado. |
| 1.1.0 | 20-11-2026 | Menú, dedicatoria, ajustes, mínimo de jugadas, estrellas y modo claro |
| 1.2.0 | 20-11-2026 | Sonido, animaciones y jugadas que faltan |
| 1.3.0 | 20-11-2026 | Reto del día, compartir el resultado y reiniciar el reto |
| 1.4.0 | 20-11-2026 | Guardado automático, varias partidas, estadísticas y visor |
| 1.5.0 | 20-11-2026 | Tiempo, número de retos, accesibilidad y rehacer |
| 1.6.0 | 20-11-2026 | Medallas y mejor y peor reto |
| 2.0.0 | 20-11-2026 | Cuatro niveles de dificultad y peones |
| 2.1.0 | 20-11-2026 | Desafío entre dos personas |
| 2.1.1 a 2.1.6 | 21-11-2026 | Correcciones de tres revisiones de código. `AppState` sale de `App`. |
| 2.1.7 | 24-11-2026 | Registro de errores |
| 2.1.8 | 24-11-2026 | Partidas como ficheros `.ama` con tipo propio; comprobación del origen de los ficheros recibidos |
| 2.1.9 | 26-11-2026 | Dedicatoria configurable desde `local.properties`. Licencia AGPL-3.0. |
| (sin número) | 29-11-2026 | Diseño «Azul y oro pulido» y ajustes con pestañas, unidos en `main` sin cambiar la versión |
| 2.2.0 | 29-11-2026 | Cambio menor, ya en `develop` |
| 3.0.0 | 29-11-2026 | Tableros 4x4, 6 piezas en 3x3 y agujeros |
| 3.1.0 | 29-11-2026 | Reto a ciegas y pista suave |
| 3.2.0 | 29-11-2026 | Viaje con premios |
| 3.2.1 | 29-11-2026 | Correcciones de las revisiones de la 3.0 a la 3.2 |
| 3.2.2 a 3.2.4 | 30-11-2026 | Desbloqueos, temas de lujo y primeros pasos |
| 3.2.5 | 30-11-2026 | Correcciones de la revisión del 30-11 |
| 3.2.6 | 1-12-2026 | Correcciones de la revisión de `develop` contra `main` |
| 3.3.0 | 2-12-2026 | Sorpresas: carta, puzle deslizante y felicitaciones en fechas |
| 3.4.0 | 2-12-2026 | Ayuda y «Acerca de» |
| (sin número) | 20-12-2026 | GitHub Actions: tests, instaladores de demostración, vista previa y Release en borrador |
| 3.5.0 | 20-12-2026 | Vídeo personal en el Rincón secreto |
| 3.5.1 | 21-12-2026 | Escritorio: título con la versión, tecla Esc, barra y teclas de desplazamiento, flechas y marco de foco |
| 3.5.2 | 22-12-2026 | Correcciones de la revisión de código de la 3.5.1. **Versión entregada a los padres.** |
| (sin número) | 28-12-2026 | Manual de usuario (fase 12) en AsciiDoc, con salida HTML y PDF. GitHub Actions lo genera, lo comprueba y lo publica. La aplicación no cambia. |

## Notas
- Muchas versiones del 20 y 21-11-2026 se hicieron en dos días. Cada una tiene su rama (`version-X.Y-…`) y se unió a `main` con `--no-ff`.
- De la 1.3 a la 2.1 las ramas se apilaron: cada una salió de la anterior y esperó su revisión.
- Las reglas de cada mejora están en [GUIA.md](docs/GUIA.md), sección 10.
- El número de versión es siempre `ama.version` en `gradle.properties`.

## Commit de cada versión
Cada fila apunta al commit que puso ese número en `gradle.properties`. La versión entregada (3.5.2) está en el tag `v3.5.2`, sobre el merge del 24-12-2026.

| Versión | Commit | Fecha |
|---|---|---|
| 1.0.0 | `fc199e5` | 2026-11-19 |
| 1.0.1 | `f0150c6` | 2026-11-19 |
| 1.0.2 | `2074423` | 2026-11-20 |
| 1.0.3 | `2962c5e` | 2026-11-20 |
| 1.1.0 | `da77025` | 2026-11-20 |
| 1.2.0 | `84ae698` | 2026-11-20 |
| 1.3.0 | `a7f67d9` | 2026-11-20 |
| 1.4.0 | `be1a279` | 2026-11-20 |
| 1.5.0 | `a514239` | 2026-11-20 |
| 1.6.0 | `b9756b2` | 2026-11-20 |
| 2.0.0 | `4d9a1d0` | 2026-11-20 |
| 2.1.0 | `24ea282` | 2026-11-20 |
| 2.1.1 | `517ad5b` | 2026-11-21 |
| 2.1.2 | `74248d0` | 2026-11-21 |
| 2.1.3 | `ae76bb3` | 2026-11-21 |
| 2.1.4 | `8e5a9f6` | 2026-11-21 |
| 2.1.5 | `5e65e69` | 2026-11-21 |
| 2.1.6 | `a4ee3ac` | 2026-11-21 |
| 2.1.7 | `6298842` | 2026-11-24 |
| 2.1.8 | `d21b1f0` | 2026-11-24 |
| 2.1.9 | `adf3676` | 2026-11-26 |
| 2.2.0 | `57458b7` | 2026-11-29 |
| 3.0.0 | `e410b45` | 2026-11-29 |
| 3.1.0 | `e8db716` | 2026-11-29 |
| 3.2.0 | `9091f65` | 2026-11-29 |
| 3.2.1 | `446140c` | 2026-11-29 |
| 3.2.2 | `2027594` | 2026-11-30 |
| 3.2.3 | `6db811b` | 2026-11-30 |
| 3.2.4 | `16a3431` | 2026-11-30 |
| 3.2.5 | `9ea5025` | 2026-11-30 |
| 3.2.6 | `7d92282` | 2026-12-01 |
| 3.3.0 | `0c41df0` | 2026-12-02 |
| 3.4.0 | `8b81dbc` | 2026-12-02 |
| 3.5.0 | `73695db` | 2026-12-20 |
| 3.5.1 | `e422c72` | 2026-12-21 |
| 3.5.2 | `c00e3be` | 2026-12-22 |
