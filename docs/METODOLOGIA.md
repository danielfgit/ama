# AMA — Metodología de trabajo con agentes

Este documento contiene las normas de método: cómo se planifica, se ejecuta, se prueba y se revisa un trabajo.
Las obligaciones de todas las sesiones están en [AGENTS.md](../AGENTS.md) y no se repiten aquí.
La historia del proyecto y el origen de estas normas están en [COMO-SE-HIZO.md](COMO-SE-HIZO.md).

## 1. Ciclo de una sesión
1. **Contexto limpio.** Sesión nueva o `/clear` al empezar cada tarea.
2. **Lectura.** Solo lo que pide la tarea, según la lista de `AGENTS.md`.
3. **Plan.** Para una fase, una versión o una función nueva, el agente explora y escribe el plan en modo plan. No toca ficheros.
4. **Dudas.** Las preguntas van en bloque, con opciones y una recomendación.
5. **Aprobación.** El autor aprueba o corrige el plan. Sin aprobación no hay cambios.
6. **Ejecución.** Un commit por paso.
7. **Verificación.** `./gradlew test` en verde antes de cada commit. Emulador o móvil si cambia la interfaz.
8. **Seguimiento.** Al cerrar un paso de una fase o versión, `notas/SEGUIMIENTO.md` recoge la salida real de los tests y las diferencias con el plan.
9. **Cierre.** Revisión de código y merge.

Una sesión de preguntas no toca código.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="diagramas/img/oscuro/trabajo-ia.png">
    <img src="diagramas/img/claro/trabajo-ia.png" alt="Los pasos de una sesión, en orden: el autor da una tarea, el agente lee, explora, pregunta y propone un plan, el autor lo aprueba, el agente escribe, prueba y hace un commit, y el autor prueba y pide el cierre" width="900">
  </picture>
</p>

## 2. Planes
- Cada versión empieza con un **paso 0: documentos y decisiones**. Primero cambia `GUIA.md` y después el código.
- Un plan define sus términos al empezar. Por ejemplo, «versión» no significa «release» ([glosario](GLOSARIO.md)).
- El agente pregunta cuando una palabra puede implicar usuarios reales.

## 3. Ramas y commits
- Una rama por unidad de trabajo: fase, versión, revisión o experimento de diseño.
- `main` contiene lo terminado y revisado. `develop` reúne el trabajo en curso.
- Las ramas apiladas se evitan: un arreglo en la primera debe pasar a todas las siguientes.
- Si la revisión encuentra defectos después de un merge, el merge se puede deshacer. Se corrige en la rama y se vuelve a unir.
- El mensaje del commit dice qué paso del plan o qué hallazgo resuelve.

## 4. Pruebas
- **Tests primero en `core`.** Cada regla de `GUIA.md` tiene un test que la cita.
- **Test dorado.** La partida de la semilla 1 no puede cambiar sin querer.
- **Interfaz.** `PaletteTest` comprueba el contraste WCAG de cada paleta. `DesignShots` (en `desktopApp`) dibuja las pantallas en PNG, sin ejecutar la aplicación.
- **Móvil real.** El emulador no basta: cada móvil real encontró algo distinto. Antes de cambiar los ajustes del móvil, se copian los datos de la app. Al terminar, se restauran.
- **Verificación independiente.** Un algoritmo crítico se comprueba con otro, escrito sin ver el código (`tools/solver-check/`).

## 5. Revisiones de código
- La revisión va en una sesión limpia, distinta de la que escribió el código.
- Una revisión pequeña al cerrar cada hito, no una grande al final.
- Nivel `high` por defecto. `xhigh` si el cambio cruza varios ficheros. `max` solo si el autor lo pide.
- Uno o dos subagentes a la vez. Cada uno escribe su resultado a disco al terminar.
- Si hay un punto concreto que revisar, se indica al empezar.
- Se comprueba el nivel en la respuesta. Un nivel mal escrito no da error: la revisión usa el último nivel válido.
- Cada hallazgo se verifica antes de corregirlo. Un commit por hallazgo.

## 6. Medir antes de programar
Si un cambio puede afectar a la memoria o al tiempo, primero se mide con una sonda de un solo uso, en el PC y en un móvil real.
La decisión y las medidas van a [ARQUITECTURA.md](ARQUITECTURA.md). Las del tablero 4x4 están en su sección 10.

## 7. Modelos y límites de uso

| Tipo de modelo | Uso |
|---|---|
| Haiku | Commits, git y pruebas en el emulador |
| Sonnet | Implementación general y documentos |
| Opus | Planes, diseño de pantalla y análisis de reglas |
| Fable | Revisiones profundas |

- Pocos subagentes, cada uno con un fin claro.
- El trabajo pesado empieza justo después del reinicio del límite de uso.
- Los resultados largos se escriben a disco. Un agente parado se reanuda; no se empieza de nuevo.
- No se cambia de modelo a mitad de una sesión larga: se pierde la caché de prompts.

## 8. Qué va en cada documento
Cada dato vive en un solo sitio. Los demás documentos lo enlazan.

| Documento | Contenido |
|---|---|
| `AGENTS.md` | Obligaciones de todas las sesiones y qué leer en cada tarea. `CLAUDE.md` solo lo incluye. |
| `docs/GUIA.md` | Reglas del juego. **Manda sobre el código.** Sin fechas de decisión ni «hecho en la versión X»: eso va en `CHANGELOG.md`. |
| `docs/ARQUITECTURA.md` | Módulos, paquetes, clases y decisiones técnicas medidas. |
| `docs/TECNOLOGIA.md` | Stack, versiones fijadas, JDK y bytecode. |
| `docs/WORKFLOWS.md` | Los workflows de GitHub Actions. |
| `docs/DISENO.md` | Diseño visual. |
| `docs/PLAN.md` | Hoja de ruta: fases y versiones. |
| `CHANGELOG.md` | Las versiones tal como ocurrieron. |
| `docs/METODOLOGIA.md` | Normas de método. |
| `docs/COMO-SE-HIZO.md` | Historia, cifras, errores y lecciones. |
| `docs/GLOSARIO.md` | Términos del proyecto. |
| `docs/diagramas/ama.c4` | Diagramas de arquitectura, flujos y proceso. Si cambia la estructura, cambia también. |
| `docs/manual/manual.adoc` | Manual de usuario, sin datos personales. Sale de `GUIA.md`. |
| `docs/APRENDER_KOTLIN.md` | Kotlin y Android explicados con el propio código. |
| `.claude/skills/` | Skills del proyecto. Hoy, `compose-ui`. |
| `notas/` | Notas personales del autor y seguimiento de las fases. Fuera de Git. |
