# AMA — Ajedrez Maestro y Aprendiz

Juego de puzles de ajedrez en un tablero de 3x3 o de 4x4, para Android, Windows y Linux. Hecho con Kotlin Multiplatform y Compose Multiplatform.

## Documentación
- [Reglas del juego](docs/GUIA.md)
- [Tecnología y versiones](docs/TECNOLOGIA.md)
- [Plan de construcción](docs/PLAN.md)
- [Workflows de GitHub Actions](docs/WORKFLOWS.md): qué hace cada uno, para qué y cuándo se ejecuta
- [Plan de GitHub Actions](docs/PLAN-GITHUB-ACTIONS.md)
- [Arquitectura](docs/ARQUITECTURA.md)
- [Seguimiento del plan](docs/SEGUIMIENTO.md)
- [Glosario](docs/GLOSARIO.md)
- [Guía de aprendizaje de Kotlin y Android](docs/APRENDER_KOTLIN.md)
- [Metodología de trabajo](docs/METODOLOGIA.md)

## Estructura
- `docs/`: documentación del proyecto.
- `.github/workflows/`: `ci.yml`, `installers.yml`, `preview.yml` y `release.yml` (ver [WORKFLOWS.md](docs/WORKFLOWS.md)).
- `tools/solver-check/`: verificación independiente del solver (no forma parte del juego).
- `tools/board-probe/`: sonda de los tableros 4x4 para el estudio de la versión 3 (no forma parte del juego).
- `docs/revisiones/`: informes de las revisiones de código.
- `notas/`: notas personales del autor. No se publican (`.gitignore`); algunos documentos las citan.

## Origen
AMA nació como un regalo del autor para sus padres, que juegan al ajedrez. Por eso la letra es grande, los botones son claros y no hay anuncios ni conexión a internet.

## Dedicatoria
El menú puede mostrar una dedicatoria. Se escribe en `local.properties`, que Git no guarda:

```properties
ama.dedication=Para ...
```

Sin ese valor, el menú no muestra la dedicatoria.

## Licencia
GNU Affero General Public License v3.0 o posterior (`AGPL-3.0-or-later`). El texto completo está en [LICENSE](LICENSE).
