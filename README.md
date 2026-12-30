# AMA — Ajedrez Maestro y Aprendiz

Juego de puzles de ajedrez en un tablero de 3x3 o de 4x4, para Android, Windows y Linux.
Hecho con Kotlin Multiplatform y Compose Multiplatform. Versión actual: **3.5.2**.

AMA nació como un regalo del autor para sus padres, que juegan al ajedrez. Por eso la letra es grande, los botones son claros y no hay anuncios ni conexión a internet.
Es también un proyecto de aprendizaje: Kotlin, Compose, desarrollo móvil y trabajo con un agente de IA (Claude Code).

**[Descargar](#descargar)** · **[Manual de usuario](https://danielfgit.github.io/ama/)** · **[Diagramas de arquitectura](https://danielfgit.github.io/ama/arquitectura/)**

<p align="center">
  <img src="docs/img/capturas/partida-3x3.jpg" alt="Partida en un tablero de 3x3: arriba el Reto, abajo el Juego, con una torre elegida, sus casillas posibles y las piezas en su sitio marcadas en verde" height="460">
  <img src="docs/manual/img/tablero-4x4.png" alt="Partida en un tablero de 4x4 con un agujero, un peón y tiempo máximo" height="460">
  <img src="docs/manual/img/viaje.png" alt="Pantalla Viaje con las estrellas, los temas de tablero y los premios que faltan" height="460">
</p>
<p align="center">
  Partida en 3x3, partida en 4x4 y pantalla «Viaje». Hay más pantallas en el <a href="https://danielfgit.github.io/ama/">manual de usuario</a>.
</p>

## Cómo se juega
Hay dos tableros: el **Reto**, que solo se mira, y el **Juego**, donde se mueven las piezas con las reglas del ajedrez, sin capturas.
Hay que dejar el Juego igual que el Reto con el menor número de movimientos. Siete retos encadenados forman una partida.
Cada reto tiene solución: el generador lo comprueba con una búsqueda en anchura (BFS).
Las reglas completas están en [docs/GUIA.md](docs/GUIA.md).

## Funciones principales
- Tableros 3x3 y 4x4 (con agujeros opcionales), 5 o 6 piezas y peones opcionales.
- Cuatro niveles de dificultad, tiempo máximo opcional y número de retos configurable.
- Pista, pista suave, deshacer, rehacer y «jugadas que faltan». Reto a ciegas.
- Medallas, estrellas y un Viaje con premios que desbloquea temas de tablero.
- Reto del día y desafío entre dos personas, por WhatsApp o correo, sin servidor.
- Varias partidas guardadas, estadísticas y visor para repetir una partida.
- Modo claro y oscuro, alto contraste, sonido y animaciones opcionales.
- Un rincón secreto con una carta, un puzle y felicitaciones en fechas. Su contenido personal no está en el repositorio.

## Descargar
La [vista previa](https://github.com/danielfgit/ama/releases/tag/preview) tiene los instaladores de demostración, sin datos personales, y el manual de usuario.

| Sistema | Fichero | Qué saber |
|---|---|---|
| Android 8.0 o posterior | `ama-demo-<versión>.apk` | Firmado con una clave de demostración. Se instala como «AMA demo». Android pide permiso para instalar aplicaciones de fuera de la tienda |
| Windows | `AMA-<versión>.msi` | Sin firma: SmartScreen muestra un aviso |
| Linux (Debian o Ubuntu, 64 bits) | `ama_<versión>_amd64.deb` | |
| macOS (Apple Silicon) | `AMA-<versión>.dmg` | El autor no lo ha probado |

La [Release 3.5.2](https://github.com/danielfgit/ama/releases/tag/v3.5.2) corresponde a la etiqueta `v3.5.2`. Su APK no está firmado y Android no lo instala: para el móvil, usa la vista previa.

AMA es una aplicación local y no tiene un servidor que desplegar. Publicar es generar los instaladores con [GitHub Actions](docs/WORKFLOWS.md). El manual y los diagramas están en GitHub Pages.

## Stack tecnológico
| Para qué | Tecnología | Motivo |
|---|---|---|
| Lenguaje | Kotlin (Kotlin Multiplatform) | Un solo código para todas las plataformas. El autor venía de Java e IntelliJ, sabía algo de Kotlin y quería profundizar |
| Interfaz | Compose Multiplatform y Material 3 | La misma interfaz en Android y en el escritorio, con dedo o con ratón |
| Guardado | Ficheros JSON con `kotlinx.serialization` | Sin base de datos ni servidor |
| Compilación | Gradle Wrapper y un catálogo de versiones | La misma compilación en local y en GitHub |
| Tests | `kotlin.test` sobre JUnit | |
| Automatización | GitHub Actions, Dependabot y CodeQL | Tests, instaladores y avisos de seguridad |
| Manual y diagramas | AsciiDoc y LikeC4 | Texto versionado junto al código |

Las versiones y los motivos en detalle están en [docs/TECNOLOGIA.md](docs/TECNOLOGIA.md).

## Instalación y ejecución
Requisitos:
- JDK 25 (Temurin) para ejecutar Gradle. Se indica con `org.gradle.java.home` en `~/.gradle/gradle.properties`, o con `JAVA_HOME`.
- El SDK de Android, referenciado en `local.properties` (`sdk.dir=…`), para compilar la parte Android.
- Siempre se usa el Gradle Wrapper (`./gradlew`).

| Quiero… | Comando |
|---|---|
| Ejecutar el juego en el escritorio | `./gradlew :desktopApp:run` |
| Pasar los tests | `./gradlew test` |
| Pasar los tests de tiempo | `./gradlew :core:performanceTest` |
| Compilar el APK de depuración | `./gradlew :androidApp:assembleDebug` |
| Compilar el APK de demostración (sin firmar) | `./gradlew :androidApp:assembleDemo` |
| Generar el manual de usuario (HTML y PDF) | `./gradlew manual` |
| Generar los diagramas de arquitectura (necesita Node.js) | `./gradlew diagramas` |
| Crear un instalador de escritorio | `./gradlew packageDeb`, `packageMsi` o `packageDmg` (cada uno en su sistema) |

No hay servicios externos, variables de entorno ni claves. Sin la carpeta `personal/`, la compilación usa el contenido de ejemplo de `personal-ejemplo/`.
Los detalles de versiones y de compilación están en [docs/TECNOLOGIA.md](docs/TECNOLOGIA.md).

## Estructura
```
core/          Kotlin puro: tablero, movimientos, solver BFS, generador con semilla, notación y guardado JSON
shared/        Interfaz Compose Multiplatform y estado de la aplicación
androidApp/    Aplicación Android (cáscara de shared)
desktopApp/    Aplicación de escritorio (cáscara de shared) e instaladores
build-logic/   Plugin de Gradle que fija el bytecode en 17 para todos los módulos JVM
tools/         Verificación independiente del solver (Python) y generador de fotos de ejemplo
docs/          Documentación
.github/       Workflows de GitHub Actions
```

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/diagramas/img/oscuro/modulos.png">
    <img src="docs/diagramas/img/claro/modulos.png" alt="Módulos de AMA: androidApp y desktopApp abren la interfaz de shared. shared usa las reglas de core, y lee y guarda los ficheros locales" width="520">
  </picture>
</p>
<p align="center">
  Los módulos de AMA. El <a href="https://danielfgit.github.io/ama/arquitectura/">diagrama interactivo</a> llega hasta cada clase y muestra los flujos principales.
</p>

Ideas clave de diseño:
- `core` no depende de la interfaz ni de la plataforma.
- La partida es **determinista** a partir de una semilla. Por eso el reto del día y el desafío funcionan sin red.
- El tablero es un `Long` (16 casillas de 3 bits). El BFS cabe en la memoria de un móvil.
- Las piezas son vectores dibujados en código, no símbolos Unicode ni imágenes.

## Tests y CI
- Cada regla de `docs/GUIA.md` tiene un test en `core` que la cita.
- Un segundo solver independiente, escrito en Python sin ver el código de `core`, coincide en 600 casos (`tools/solver-check/`).
- GitHub Actions repite los tests en Linux, genera instaladores de demostración y publica el manual de usuario y los diagramas. Ver [docs/WORKFLOWS.md](docs/WORKFLOWS.md).

## Trabajo con IA
El proyecto se construyó dirigiendo a un agente de IA. El autor decide y revisa.
- [AGENTS.md](AGENTS.md) (y `CLAUDE.md`) recogen las reglas para cualquier agente.
- [.claude/skills/compose-ui](.claude/skills/compose-ui/SKILL.md) es una skill de Claude Code para la interfaz Compose.
- [docs/METODOLOGIA.md](docs/METODOLOGIA.md) contiene las normas de método: planes, ramas, pruebas y revisiones de código.
- [docs/COMO-SE-HIZO.md](docs/COMO-SE-HIZO.md) cuenta la historia del proyecto, con sus errores y lecciones.

## Documentación
- [Manual de usuario](https://danielfgit.github.io/ama/) en la web, también en [PDF](https://danielfgit.github.io/ama/ama-manual.pdf). La fuente es [manual.adoc](docs/manual/manual.adoc) y `./gradlew manual` lo genera en HTML y PDF.
- [Reglas del juego](docs/GUIA.md)
- [Resumen de seguridad](docs/AUDITORIA.md): permisos, red, datos y publicación en una tabla
- [Tecnología y versiones](docs/TECNOLOGIA.md)
- [Arquitectura](docs/ARQUITECTURA.md) y sus [diagramas interactivos](https://danielfgit.github.io/ama/arquitectura/). La fuente es [ama.c4](docs/diagramas/ama.c4).
- [Diseño visual](docs/DISENO.md)
- [Plan de construcción](docs/PLAN.md) y [historial de versiones](CHANGELOG.md)
- [Workflows de GitHub Actions](docs/WORKFLOWS.md)
- [Glosario](docs/GLOSARIO.md)
- [Guía de aprendizaje de Kotlin y Android](docs/APRENDER_KOTLIN.md)

## Dedicatoria y contenido personal
El menú puede mostrar una dedicatoria. Se escribe en `local.properties`, que Git no guarda:

```properties
ama.dedication=Para ...
```

Sin ese valor, el menú no muestra la dedicatoria.
La carta, las fotos, las fechas y la canción del rincón secreto viven en la carpeta `personal/`, que Git ignora. El formato está en [personal-ejemplo/LEEME.md](personal-ejemplo/LEEME.md).

## Roadmap
Son propuestas. Ninguna forma parte de la versión actual y no tienen fecha.

- **Variantes:** usar AMA como base de otros puzles con la misma mecánica y otras reglas. Cada variante se define en un fichero JSON. Está sin decidir y sin código. Ver el [plan de variantes](https://github.com/danielfgit/ama/blob/plan-variantes/docs/PLAN-VARIANTES.md).
- **Versión web:** primero se acuerda la funcionalidad (partidas, login y seguridad) en la [issue #2](https://github.com/danielfgit/ama/issues/2). El [plan técnico](https://github.com/danielfgit/ama/blob/plan-version-web/docs/PLAN-WEB.md) es un borrador.
- **Piezas 3D:** un estilo opcional de piezas renderizadas. Hay un piloto con el peón y un [estudio de viabilidad](https://github.com/danielfgit/ama/blob/propuesta-3D/docs/piezas-3d/VIABILIDAD.md). Faltan las otras cinco piezas: se puede colaborar en la [issue #1](https://github.com/danielfgit/ama/issues/1).

## Créditos
- Letras: Nunito y Playfair Display, con licencia SIL Open Font License 1.1 (`docs/licencias/`).
- La imagen de presentación la creó el autor con una herramienta de IA generativa. La canción provisional del menú se genera con un script.

## Licencia
GNU Affero General Public License v3.0 o posterior (`AGPL-3.0-or-later`). El texto completo está en [LICENSE](LICENSE).