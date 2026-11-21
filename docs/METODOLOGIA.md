# AMA — Metodología de trabajo con Claude Code

Última actualización: 20-11-2026. Documento vivo: la sección [Bitácora](#14-bitácora) crece con el proyecto.

Este documento explica cómo se construye AMA con un agente de IA (Claude Code).
Describe lo que se ha hecho de verdad, no lo que se planeó.
Las fuentes son el historial de sesiones, el historial de git, `notas/`, `tmp/` y `docs/` (ver [Fuentes](#16-fuentes)).
Al final hay un análisis con aciertos, puntos mejorables y formas de optimizar el trabajo.

## Lo más relevante

1. **"Versión" no era "release".** El plan numeraba las versiones como si fueran entregas, y tanto el agente como los documentos las trataron así. Eran hitos de organización: nadie ha instalado una versión intermedia. Muchas recomendaciones de este documento se escribieron con la lectura equivocada; las afectadas llevan una nota. Ahora el plan, `AGENTS.md` y el glosario lo dicen. Ver 12.2 y la Bitácora.
2. **`/insights`.** El informe de Claude Code sobre cómo trabajas ofrece una mirada externa y barata a tu forma de trabajar: fricciones y sugerencias. Gasta tokens del plan, así que solo en hitos, y hay que copiarlo a `notas/` porque se borra con el historial. Ver la sección 13.

## Índice
1. [Motivación y restricciones](#1-motivación-y-restricciones)
2. [Cómo empezó: primero el diálogo, después los documentos](#2-cómo-empezó-primero-el-diálogo-después-los-documentos)
3. [Documentos y su papel](#3-documentos-y-su-papel)
4. [El plan: fases y versiones](#4-el-plan-fases-y-versiones)
5. [Ciclo de una sesión de trabajo](#5-ciclo-de-una-sesión-de-trabajo)
6. [Ramas y commits](#6-ramas-y-commits)
7. [Pruebas](#7-pruebas)
8. [Modelos y esfuerzo](#8-modelos-y-esfuerzo)
9. [Revisiones de código](#9-revisiones-de-código)
10. [Presupuesto, límites de uso y sesiones](#10-presupuesto-límites-de-uso-y-sesiones)
11. [Aprendizaje](#11-aprendizaje)
12. [Análisis: aciertos, mejorables y cómo optimizar](#12-análisis-aciertos-mejorables-y-cómo-optimizar)
13. [Cómo seguir registrando la metodología](#13-cómo-seguir-registrando-la-metodología)
14. [Bitácora](#14-bitácora)
15. [Anexo A: prompts para la revisión intensa](#15-anexo-a-prompts-para-la-revisión-intensa)
16. [Fuentes](#16-fuentes)

---

## 1. Motivación y restricciones

**Motivación**
- **Un regalo.** AMA es un juego para los padres del autor. Les gusta mucho el ajedrez. La madre usa sobre todo el móvil y el padre usa Windows.
- **Aprender Kotlin y Compose Multiplatform.** El autor tiene mucha experiencia en Java, TypeScript, Spring e IntelliJ. Kotlin es el paso natural. Compose Multiplatform da una sola interfaz para Android, Windows y Linux.
- **Aprender desarrollo móvil.** Android SDK, emulador, `adb`, APK, márgenes edge-to-edge y pruebas en móviles reales.
- **Aprender a manejar un arnés de agentes.** Claude Code: modelos y esfuerzo, modo plan, subagentes, tipos de sesión, tareas programadas y límites de uso.

**Restricciones**
- Sin fines comerciales y sin distribución pública.
- Sin CI y sin servidores. Todo se compila y se prueba en local.
- Linux para desarrollar; un PC Windows y móviles Android para probar.
- **Presupuesto de IA muy limitado: plan Pro.** Esta restricción explica muchas decisiones de método: modelo según la tarea, pocos agentes, sesiones cortas, trabajo pesado programado tras el reinicio del límite y resultados escritos a disco.

---

## 2. Cómo empezó: primero el diálogo, después los documentos

El 14-11-2026 el proyecto empezó con una conversación, no con código.

1. **Diálogo de intenciones.** El autor contó el juego y sus condiciones: para quién es, qué plataformas, sin CI, guardar y enviar partidas por WhatsApp, uso con ratón o dedo, su experiencia previa.
2. **Tecnología.** Claude recomendó opciones y el autor eligió Kotlin. Las versiones se fijaron después (Kotlin 2.4.21, Gradle 9.9.1, JDK 25 para Gradle y bytecode 17 para Android).
3. **Reglas.** Con `/plan`, Claude leyó `notas/AMA.txt` (las reglas informales del autor) y preguntó lo que no estaba claro. Las preguntas fueron en bloque y con propuesta por defecto. El resultado es `docs/GUIA.md`.
4. **Primer borrador del plan.** El autor pidió tecnología y plan en documentos separados: `docs/TECNOLOGIA.md` y `docs/PLAN.md`.
5. **Consejos de uso.** Claude escribió `notas/CONSEJOS_CLAUDE.md`: modelo y esfuerzo por fase, cuándo usar subagentes y flujo de cada fase.
6. **Estructura y reglas para agentes.**
   - `git init` y una estructura clara: `docs/` para lo formal y `notas/` para lo personal.
   - `CLAUDE.md` solo apunta a `AGENTS.md`, que está en inglés. Así sirve también para otros agentes.
   - Regla del espacio de trabajo: ningún fichero fuera del repositorio. Los ficheros temporales van en `tmp/` (ignorado por git).
7. **Proyecto base (15-11).** El autor generó la plantilla en el asistente de Kotlin Multiplatform de JetBrains, guiado por Claude. Instaló el SDK con el `android` CLI. Claude lanzó el emulador y sacó capturas.

---

## 3. Documentos y su papel

| Documento | Papel |
|---|---|
| `docs/GUIA.md` | Reglas del juego. **Manda sobre el código.** Un cambio de reglas empieza aquí y después pasa al código. |
| `docs/TECNOLOGIA.md` | Stack, versiones fijadas, política de JDK y bytecode, módulos. |
| `docs/PLAN.md` | Fases y versiones, con "Listo cuando" en cada una. |
| `docs/SEGUIMIENTO.md` | Estado de cada fase y versión, con la salida real de los tests. Cada fase tiene un hueco "Comentarios, decisiones y divergencias". |
| `docs/ARQUITECTURA.md` | Módulos, paquetes, clases y decisiones técnicas. |
| `docs/GLOSARIO.md` | Términos del proyecto (rango, semilla…). |
| `docs/APRENDER_KOTLIN.md` | Guía de aprendizaje de Kotlin y Android con el propio código. |
| `docs/METODOLOGIA.md` | Este documento. |
| `AGENTS.md` (y `CLAUDE.md`) | Instrucciones para cualquier agente: fuentes de verdad, stack, arquitectura, convenciones, límites del espacio de trabajo e idioma. |
| `notas/` | Notas personales del autor. No son especificación. Está en `.gitignore` desde el 18-11; los ficheros anteriores y los añadidos con `git add -f` (por ejemplo, las revisiones) siguen en git. |
| `tmp/` | Planes de versión, informes de revisión, capturas, registros. Ignorado por git. |

**Reglas de idioma.** Documentos y conversación en español claro y técnico: frases de 20 palabras como máximo, voz activa, un término por concepto. Código, identificadores, commits y `AGENTS.md` en inglés. Si el autor pide inglés, se usa ASD-STE100.

**Origen de la regla de idioma (15-11-2026).** El autor había oído que pedir al modelo un inglés técnico estándar, el de la aeronáutica, mejora las respuestas. Esa norma es **ASD-STE100** (Simplified Technical English): vocabulario aprobado, un significado por palabra, frases de unas 20 palabras como máximo, voz activa y sin coloquialismos. Se preguntó si existe algo igual en español.
- **No existe una norma con el mismo alcance.** Hay enfoques cercanos: el lenguaje claro (plain language), la lectura fácil (UNE 153101 EX, de AENOR) y la norma de instrucciones de uso UNE-EN 82079-1. Ninguno es un vocabulario controlado. Las referencias no se han verificado en la fuente oficial.
- **Solución adoptada:** copiar las reglas de estilo de STE como instrucción en español: "Responde en español claro y técnico, con frases cortas (máximo 20 palabras), voz activa, un único término para cada concepto y sin ambigüedades, modismos ni sinónimos innecesarios". Y, si el autor pide inglés, ASD-STE100.
- **Dos reglas separadas** en `AGENTS.md` (commit `8cd8be6`): decir "responde en español usando ASD-STE100" sería ambiguo, porque no queda claro si la norma se aplica al español o al inglés.
- **Matiz:** el agente sigue las reglas de forma razonable, no certificada: no tiene el léxico aprobado completo. Es una guía de estilo, no una norma que se pueda auditar.
- **Valoración del autor:** ha sido muy útil. **Medido el 20-11-2026 (una sola prueba, un prompt mediano con un modelo bueno; el prompt fue una pregunta de opinión sobre la estructura del código: "hay ficheros que cambian en casi cada versión (`App.kt`, `GameScreen.kt`, `GameState.kt`, `SummaryScreen.kt`); en mi experiencia es síntoma de pocas clases con mucha responsabilidad; échale un vistazo superficial y dime si voy bien encaminado"):** la respuesta con la regla ocupó 2183 caracteres en 27 líneas, frente a 3075 caracteres en 31 líneas sin ella: 892 caracteres menos (−29 %) y 4 líneas menos (−13 %). El autor anotó la prueba como "UNE-EN 82079-1"; se supone que mide la regla de estilo y que la respuesta corta es la que la aplica. El coste estimado bajó de 0,1684 $ a 0,1203 $ (−29 %) y la salida de Sonnet de 2,2k a 1,4k tokens, pero esa comparación está mezclada: la primera sesión tuvo 6 peticiones frente a 3, un turno de Haiku y un fallo de caché. La longitud es la medida limpia. Antes de generalizar, repetir el mismo prompt 3 veces con la regla y 3 sin ella: una sola respuesta puede variar de longitud por azar. Un complemento natural es el glosario del proyecto (`docs/GLOSARIO.md`), que fija un término por concepto.

---

## 4. El plan: fases y versiones

**Fases hasta la 1.0**

| Fase | Contenido | Fecha | Estado |
|---|---|---|---|
| 1 | Proyecto base | 15-11 | Parcial (falta el MSI en Windows) |
| 2 | Reglas en `core` | 15-11 | Hecha |
| 3 | Solver BFS | 15-11 | Hecha |
| 4 | Generador con semilla | 15-11 | Hecha |
| 5 | Guardado y notación | 15-11 | Hecha |
| 5b | Velocidad de los tests y JUnit 5 | 15-11 | Hecha |
| 5c | Preparación de la fase 6 (resolver la revisión gigante) | 17 a 20-11 | Hecha |
| 6 | Pantalla de juego | 19 y 20-11 | Hecha |
| 7 | Partida completa (reloj, guardar, enviar, abrir) | 20-11 | Hecha en código |
| 8 | Empaquetado y prueba con los padres | — | Sin empezar |
| 9 | Instrucciones para el usuario | — | Sin empezar |

Las fases 5b y 5c no estaban en el plan inicial. Salieron de problemas reales: tests lentos (47 s) y la revisión previa a la fase 6.

**Versiones después de la 1.0.** El autor pidió revisar la lista de mejoras de `GUIA.md` §10 y ordenarla. El criterio fue la dependencia entre mejoras y el aporte al juego, empezando por las de impacto visual. El resultado son versiones 1.1 a 2.2 en `PLAN.md`.

| Versión | Contenido | Rama |
|---|---|---|
| 1.1 | Menú, ajustes, mínimo, estrellas, modo claro | en `main` |
| 1.2 | Sonido y animaciones | en `main` |
| 1.3 | Reto del día, compartir, reiniciar | `version-1.3-reto-del-dia` |
| 1.4 | Varias partidas, estadísticas, visor | `version-1.4-varias-partidas` |
| 1.5 | Tiempo, número de retos, accesibilidad, rehacer | `version-1.5-tiempo-accesibilidad` |
| 1.6 | Medallas, mejor y peor reto | `version-1.6-medallas-resaltado` |
| 2.0 | Niveles de dificultad y peones | `version-2.0-peones-dificultad` |
| 2.1 | Desafío entre dos personas | `version-2.1-desafio` |
| 2.2 | Ayuda y tutorial | pendiente |

**Estas versiones son hitos de organización, no releases.** La release será la entrega a los padres (fase 8), hoy prevista como 1.0. Hasta entonces nadie usa las versiones intermedias.

Cada versión empieza con un **paso 0: documentos y decisiones**. Primero se cambian GUIA y PLAN, después el código.

---

## 5. Ciclo de una sesión de trabajo

1. **Contexto limpio.** `/clear` o sesión nueva al empezar cada fase o tarea. Ni `/clear` ni salir y entrar borran la conversación anterior: queda guardada como sesión aparte. `/rename` le pone un nombre y `/resume` la recupera, para revisitarla y ver qué se podía haber pedido mejor.
2. **Arranque.** "Lee `docs/GUIA.md`, `docs/TECNOLOGIA.md` y `docs/PLAN.md`. Haz el plan para la fase N. Pregunta lo que necesites."
3. **Modo plan.** Claude explora y escribe el plan sin tocar ficheros. Las dudas llegan como preguntas con opciones y una recomendación.
4. **Aprobación.** El autor revisa el plan y lo aprueba o lo corrige.
5. **Ejecución.** Para planes aprobados, el autor pasa a modo auto. Un commit por paso.
6. **Verificación.** `./gradlew test` en verde antes de cada commit. Emulador o móvil cuando hay interfaz.
7. **Seguimiento.** `SEGUIMIENTO.md` recoge la salida real de los tests, las capturas y las divergencias con el plan.
8. **Revisión y merge.** Revisión de código al cerrar (ver sección 9) y merge a `main`.

**Variantes que han aparecido**
- **Sesiones de aprendizaje.** Sesiones cortas y separadas para preguntar: qué es Compose, qué es la semilla, qué es `expect/actual`, qué es el BFS.
- **Planes de varias versiones.** Para 1.3 a 1.5, el autor aprobó un plan único y Claude implementó las tres versiones seguidas en una sola sesión.
- **Sesiones de "dopamina".** Cuando hacía falta ver algo funcionando, el autor pedía un cambio visible e instalarlo en el móvil.
- **Sesiones cortas por hallazgo.** En la fase 5c, cada sesión resolvía uno o pocos hallazgos de la revisión, con un commit cada uno.

---

## 6. Ramas y commits

**Ramas**
- `main` contiene lo terminado.
- Una rama por cada unidad de trabajo:
  - por fase (`fase-3-solver`);
  - por revisión (`code-review-core`);
  - por experimento de diseño (`board-queen-piece`, `game-screen-design`);
  - por versión (`version-1.4-varias-partidas`).
- Un worktree para una tarea aislada (icono y pantalla de presentación).
- **Ramas apiladas.** De la 1.3 a la 2.1, cada versión sale del último commit de la anterior y no se mergea a `main`. El autor lo pidió así "por si hay algún bug": cada versión queda aislada y se puede revisar por separado.
  - **Motivos:** no había un móvil físico para probar, y el autor quería seguir avanzando sin parar. Además, dejaba tareas programadas que no podría revisar, y no quería llevar a `main` código sin revisar. Las ramas esperan a una prueba o un PR por separado.
  - **Regla implícita:** nada llega a `main` sin revisión. Es una puerta de calidad deliberada.
  - **Coste:** un arreglo en la 1.3 debe pasar a la 1.4, la 1.5 y las siguientes (rebase o merge en cadena).

**Merges**
- Al principio el historial era lineal. Desde la fase 2 los merges son visibles (`--no-ff`). El autor quiere "que se vea la rama volver".
- Dos veces hubo que rehacer un merge porque salió como avance rápido o en el orden equivocado (19-11 y 20-11).
- **Deshacer un merge es parte del método.** La fase 7 se mergeó y la revisión encontró 10 defectos. El merge se deshizo, los defectos se corrigieron en la rama y se volvió a mergear.

**Commits**
- Un commit por paso del plan o por hallazgo de revisión.
- Mensajes en inglés con la referencia: `(version 1.5, step 4)`, `Resolve finding 30: …`.
- El agente solo hace commit cuando el autor lo pide. No hay remoto ni push.
- `ama.version` en `gradle.properties` sube al cerrar cada versión.

---

## 7. Pruebas

**Automáticas en `core`**
- Tests primero. Cada regla de `GUIA.md` tiene un test que la cita.
- Test dorado: la partida de la semilla 1 no puede cambiar sin querer.
- Sondas y medidas para decidir con datos (por ejemplo, la profundidad de cada nivel).
- **Verificación independiente (fase 3).** Un subagente escribió un solver en Python (`tools/solver-check/`) sin ver el código del BFS. Solo leyó `GUIA.md`. Usó otro método (relajación de distancias) y coincidió con el BFS en 600 pares aleatorios.
- **Rendimiento.** Línea base en esta máquina. Los tests con límite de tiempo van aparte en `./gradlew :core:performanceTest`.
- **Fase 5b.** Migración de JUnit 4 a JUnit 5 y un `Board` compacto. La suma de tiempos de los tests bajó de 47 s a 1,5 s.

**Automáticas en `shared`**
- `./gradlew test` ejecuta `core`, `shared` `jvmTest` y `testAndroidHostTest`. Al cerrar la 1.6: 326 tests en `core`, 198 en `shared`, 0 fallos.
- `PaletteTest` comprueba el contraste WCAG de cada paleta.

**Capturas de diseño.** `DesignShots` (en `desktopApp`) dibuja las pantallas en PNG. Así el autor revisa el diseño en modo claro, oscuro y alto contraste sin ejecutar la app.

**Emulador.** Claude compila el APK, lo instala con `adb`, navega por la app y saca capturas (`tmp/emu-*.png`). El emulador es Android 15 (API 35).

**Móviles reales**
- `CoreTimingTest` midió generar, restaurar y resolver en un móvil real.
- El APK llega por `adb` o por WhatsApp.
- Probado en un móvil prestado y en el móvil de los padres.

**PC.** Linux a mano con `./gradlew :desktopApp:run`. Windows (MSI) sigue pendiente.

**Usuarios reales.** La prueba con los padres está en la fase 8, todavía sin empezar.

**Regla.** Informar la salida real y nunca afirmar que algo funciona sin ejecutarlo.

---

## 8. Modelos y esfuerzo

**Consejo inicial** (`notas/CONSEJOS_CLAUDE.md`): Sonnet con esfuerzo medio para casi todo; Opus con esfuerzo alto para el solver y el generador; Haiku para tareas mecánicas; subagentes solo para verificación, revisión y exploración.

**Uso real** (turnos de la sesión principal en el historial):

| Modelo | Turnos | Parte | Uso típico |
|---|---|---|---|
| Sonnet 5.5 | 2706 | 59 % | Implementación general, documentos, la sesión de las versiones 1.3 a 1.5 |
| Opus 5.5 | 1210 | 26 % | Planes, diseño de pantalla, análisis de reglas, fases 3, 4 y 7 |
| Haiku 5.5 | 654 | 14 % | Commits, git, actualizar documentos, pruebas en el emulador |
| Fable 5.2 | 16 (más subagentes) | < 1 % | Segunda revisión de la fase 2 y la revisión `max` |

**Subagentes usados**
- Verificador independiente del solver (fase 3).
- Análisis de las mejoras de GUIA §10 frente a las decisiones ya tomadas.
- Buscadores de la revisión `max`.
- Un subagente con Sonnet para un bloque de tests mientras la sesión principal seguía con otro bloque.

**Configuración actual.** Modelo por defecto `opus`. Esfuerzo: Sonnet medio, Opus `xhigh`. Ver el análisis en la sección 12.

**Dos problemas conocidos de esta operativa**
- **La firma de los commits muestra Haiku.** El `Co-Authored-By` lleva el modelo activo al hacer el commit, y el autor cambia a Haiku para commitear. El código lo escribió Sonnet. Arreglo: una regla en `AGENTS.md` con una firma fija, o un ajuste de atribución en `settings.json`. El historial de sesiones guarda el modelo real de cada turno.
- **Del plan con Opus a la ejecución con Sonnet.** Cambiar de modelo tras aprobar el plan cuesta llamadas de Opus mientras se cambia, y cada modelo tiene su propia caché: la primera petición tras el cambio relee todo el contexto sin caché. Opciones, de menos a más cambio: el alias `opusplan` de `/model` (Opus en modo plan, Sonnet al ejecutar); ejecutar el plan guardado en `tmp/` en una sesión nueva con Sonnet (poco contexto que releer); o cambiar de modelo antes de aprobar el plan, no después. `alt+p` no funciona con el diálogo de aprobación abierto, así que el cambio debe hacerse antes de que aparezca. Cada modelo tiene su propia caché; cambiar el esfuerzo con el valor de nivel superior también la invalida, salvo con el esfuerzo por mensaje.

---

## 9. Revisiones de código

### 9.1 Fases 2 a 5: una revisión al cerrar
- **Fase 2.** Dos revisiones seguidas: primero con Sonnet y después con Fable. Cada una encontró 4 problemas graves y 4 leves. Todos se corrigieron, un commit por corrección.
- **Fases 3, 4 y 5.** `/code-review` al cerrar la fase. En la fase 3, además, el verificador independiente.

### 9.2 La revisión gigante previa a la fase 6 (15 a 18-11)
Antes de la fase 6, la que más importaba al autor, se quiso "una buena base".

1. **Lanzamiento.** `/code-review max` con Fable, profunda e incluyendo la documentación. Además, un agente aparte para analizar las mejoras de GUIA §10.
2. **El choque con el límite.** La revisión `max` lanzó muchos buscadores en paralelo. En menos de media hora se agotó el límite de 5 horas. Varios agentes fallaron con errores 429. El autor pausó todo.
3. **Reanudar uno a uno.** Tras el reinicio, y de nuevo dos días después, el autor continuó cada buscador por separado con `SendMessage`. Empezó por los que ya habían informado algo. Cada informe se copió a un fichero en cuanto terminó.
4. **Programar tras el reinicio.** Para los dos últimos buscadores, el autor programó la reanudación a las 2:55, justo después del reinicio del límite. Las instrucciones decían: no reintentar en bucle si vuelve el error 429; avisar y parar.
5. **Ordenar el resultado.** Para no perderse, el autor pidió dos documentos en el proyecto:
   - `REVISION-PREVIA-FASE-6.md`: lo que encontró cada agente.
   - `PLAN-PREVIA-FASE-6.md`: el plan de trabajo en bloques.
   Después llegaron la columna "Gravedad" (distinta de "Confianza") y una lista única sin duplicados: **51 hallazgos** ordenados por gravedad (`LISTA-UNICA-HALLAZGOS.md`). Todo está en `docs/revisiones/backend_01/`.
6. **Lo que faltó.** La fase final de verificación de `/code-review max` nunca se ejecutó. Los hallazgos se verificaron uno a uno al resolverlos.
7. **Resolver.** Fase 5c: sesiones cortas, un hallazgo o un bloque por sesión, **21 commits** "Resolve/Close finding N". Algunos hallazgos se cerraron midiendo que el cambio no compensaba.

### 9.3 El protocolo nuevo (19 y 20-11)
La lección cambió la forma de pedir revisiones. El autor añade instrucciones al comando:
- Nivel `high`, no `max`.
- Pocos subagentes: uno o dos a la vez, para que terminen los que puedan antes del límite.
- Cada subagente escribe su resultado en `tmp/` al terminar. Al final, un informe consolidado.
- Un punto concreto a revisar, cuando lo hay.
- Programado tras el reinicio del límite (fase 7: "a la 1:55").

Resultados:
- **Rama `code-review-core` (19-11).** 3 hallazgos importantes y 4 menores (`tmp/code-review-high-2026-11-19.md`). Se corrigieron y se mergeó.
- **Fase 7 (20-11).** La revisión se hizo en el mismo contexto, sin subagentes (`tmp/code-review-high.md`). Encontró 10 defectos y propuso cómo quitar la dependencia de Skia en `shared`. Siguió el ciclo: deshacer el merge, plan de corrección, un commit por paso, emulador y merge.

**Detalles aprendidos**
- Un error al escribir el nivel (`/code-review hight`) no da error: la revisión reutiliza el último nivel escrito (entonces `low`). Hay que mirar la línea del nivel en la respuesta.
- La tarea programada no lanzó `/code-review` por sí sola. El autor tuvo que lanzarla a mano.

**Parámetros de `/code-review`** (según la descripción oficial de la herramienta)

| Parámetro | Para qué sirve | En AMA |
| --- | --- | --- |
| Nivel (`low` a `max`, `ultra`), siempre el primero | Esfuerzo y número de agentes. Sin nivel, reutiliza el último escrito. | `high`. `max` y `ultra` solo si los pides tú: son los más caros. `ultra` (antes `/ultrareview`) es una revisión multiagente en la nube sobre la rama actual, que solo puede lanzar el autor. No necesita remoto. El diálogo de confirmación (20-11-2026) dice: "3 free left", "~5-15 min, $5-$25 USD", "Runs in a cloud session". Es decir: las 3 primeras ejecuciones son gratuitas; después cuesta entre 5 y 25 dólares por ejecución. No muestra el alcance exacto más allá de "tu rama"; la base de comparación no está indicada.|
| `<pr#>`, `<rama>` o `<ruta>` | Qué revisar. Sin nada, el diff actual. | Rama o ruta. No `<pr#>`: AMA no tiene remoto. |
| `--comment` | Publica los hallazgos como comentarios en un PR. | No sirve sin PR. |
| `--fix` | Aplica los arreglos al árbol de trabajo tras revisar. | No en la revisión intensa: se salta la verificación y mezcla hallazgos. Solo después, para un hallazgo pequeño ya verificado, revisando el diff antes del commit. |
| `--max-findings <n>` o `all` | Limita el número de hallazgos. | `all` en la revisión intensa. La elección persiste hasta `--max-findings default`. |

Se desconoce contra qué base compara una rama como destino. Por eso el prompt del Anexo A indica el diff `<base>..<rama>`.

### 9.4 Siguiente paso: la revisión intensa de las versiones 1.1 a 2.1
Desde la fase 7 no se ha revisado el código: **57 commits** (40 de ellos fuera de `main`). La revisión está prevista antes de mergear las ramas apiladas. El objetivo del autor: una revisión intensa, con número de agentes controlado y los informes escritos a disco.

**Protocolo propuesto**
1. **Tramos pequeños.** Una revisión por tramo, con su propio diff:

   | Tramo | Diff | Contenido |
   |---|---|---|
   | 1 | `77012b1..main` | 1.0.3, 1.1 y 1.2 (ya en `main`) |
   | 2 | `main..version-1.3-reto-del-dia` | 1.3 |
   | 3 | `version-1.3-reto-del-dia..version-1.4-varias-partidas` | 1.4 |
   | 4 | `version-1.4-varias-partidas..version-1.5-tiempo-accesibilidad` | 1.5 |
   | 5 | `version-1.5-tiempo-accesibilidad..version-1.6-medallas-resaltado` | 1.6 |
   | 6 | `version-1.6-medallas-resaltado..version-2.0-peones-dificultad` | 2.0 |
   | 7 | `version-2.0-peones-dificultad..version-2.1-desafio` | 2.1 |

   Si un tramo es grande, se parte en `core`, `shared` y build.
2. **Una sesión por tramo.** `/rename` y `/clear` entre tramos. Una sesión larga reenvía todo su contexto en cada petición y gasta más.
3. **Agentes controlados.** Como máximo 2 a la vez. Mejor aún: revisión en el mismo contexto, como en la fase 7.
4. **Informes a disco al terminar cada agente**, en una carpeta que git guarda: `docs/revisiones/versiones_1.1-2.1/` (con `git add -f`, como `backend_01`). `tmp/` no basta: está ignorado y se puede borrar.
5. **Un fichero de estado** (`ESTADO.md`) con los tramos hechos y pendientes. Si un corte para el trabajo, la siguiente sesión sabe por dónde seguir.
6. **Sin formato fijo.** `/code-review` ya produce confianza y gravedad. La sesión de verificación unifica los informes.
7. **Verificación al final.** Una sesión aparte comprueba cada hallazgo contra el código antes de la lista única. La revisión `max` nunca tuvo este paso.
8. **Antes de lanzar:** `/usage` para ver el margen, revisar la línea del nivel y empezar justo después de un reinicio.
9. **Si llega el límite:** Claude Code espera en la sesión abierta y continúa solo tras el reinicio (ver sección 10). No hace falta programar nada; hay que dejar la sesión abierta.
10. **Después:** lista única por gravedad, plan de corrección por rama, un commit por hallazgo, tests, emulador y merge en orden con `--no-ff`.

Los prompts listos para pegar están en el [Anexo A](#15-anexo-a-prompts-para-la-revisión-intensa).

**Para que esta revisión quede registrada**
- Terminar primero este documento. Lanzar la revisión en una sesión nueva, después del siguiente reinicio, para no competir por la misma ventana de 5 horas.
- Dar nombre a cada sesión (`/rename revision-tramo-3`) para encontrarla en el historial.
- Subir `cleanupPeriodDays` antes de empezar (ver sección 12), para que el historial no se borre.
- Al terminar, añadir una entrada en la [Bitácora](#14-bitácora): tramos, agentes, cortes por límite, hallazgos, tiempo y lecciones.


### 9.5 Alternativa B: revisar el estado final por áreas (para comparar)

La opción A (9.4) revisa cada rama por su diff. El autor propuso otra, y se anota sin sustituir a la A: cuando se haga la revisión habrá datos para comparar. La decisión es elegir una, o probar las dos en un tramo pequeño. No hay una fórmula correcta.

**Por qué puede ser mejor**
- Un diff solo enseña líneas nuevas: un fallo de la 1.3 no vuelve a salir en la revisión de la 1.4. El problema es otro: **ruido** (fallos de una versión arreglados en otra) y **fallos entre versiones** que no están en ningún diff, como la compatibilidad del formato de guardado, que cambió en cuatro versiones (`Restart`, `Redo`, `player` y `challengeFrom`, peón).
- Un arreglo en una rama debe pasar a las siguientes. Con una sola rama de arreglos desde la 2.1, se corrige una vez.
- Desde la fase 7 hay unas 5 200 líneas de código (sin tests). `App.kt` cambia en 20 commits, `GameScreen.kt` en 18 y `GameState.kt` en 12: la opción A los leería varias veces en estados intermedios que nunca se publicaron.

**Cómo sería**
1. Alcance: los ficheros cambiados desde `77012b1`, en el estado de la 2.1.
2. Áreas: en `core`, guardado y formato, sesión, generador y dificultad, estadísticas y medallas, desafío y comparación; en `shared`, estado de la partida, pantallas de juego y resumen, ajustes y biblioteca, y plataforma.
3. Una pasada transversal aparte: compatibilidad del formato de guardado entre versiones.
4. Arreglos en una rama nueva desde la 2.1; después, merge de la pila en orden.

**Lo que se pierde:** saber qué versión introdujo cada fallo (se recupera con `git blame`) y el aislamiento por versión, que no se ha usado.

**Por verificar:** si `/code-review` con una ruta revisa el fichero entero o solo sus cambios. Si solo mira cambios, pedirlo en el prompt: "revisa el estado actual de estos ficheros".

**Qué se sabe del alcance por defecto** (de los informes de las revisiones anteriores): sin argumentos, `/code-review` revisa un diff, no todo el código. En una rama con commits propios, `git diff main...HEAD` (56 commits y 63 ficheros en `code-review-core`); en `main` con un merge reciente, `git diff HEAD~1`. Es una deducción de tres casos, no una regla documentada. Cada informe declara su alcance en la primera línea: comprobarlo siempre. Para el estado actual de unos ficheros hay que pedirlo en el prompt, o pedir al inicio: "dime qué base y qué ficheros vas a revisar".

**Qué anotar para comparar A y B** (en la Bitácora, al terminar):
- hallazgos por gravedad, y cuántos eran ruido (obsoletos o duplicados);
- fallos entre versiones encontrados;
- uso del plan (`/usage`), cortes por límite y tiempo total;
- trabajo para corregir: ramas tocadas y propagaciones.


**Nivel recomendado para la alternativa B: `high`, por área.** Es una recomendación para contrastar, no una regla.
- **Tamaño:** unas 5 200 líneas de código sin tests desde `77012b1`; unas 3 650 en `shared/commonMain` y unas 920 en `core/src/main`. Los tests (unas 4 300 líneas) quedan fuera del alcance, salvo que una pasada pregunte si una regla tiene test.
- **`low` no sirve:** en `code-review-core` solo leyó las primeras 400 líneas de 63 ficheros, y cada área tiene más.
- **`max` no encaja:** es el nivel que agotó el límite de 5 horas, y en plan Pro es el de más riesgo.
- **`high` es el probado:** dio hallazgos útiles en `code-review-core` y en la fase 7 sin agotar el límite.
- **`medium` y `xhigh`:** sin datos, no se recomiendan.
- **Experimento:** revisar un área pequeña y con riesgo (por ejemplo, guardado y formato de `core`) con `high` y repetirla con `xhigh`. Comparar hallazgos nuevos, hallazgos dudosos, tiempo y uso del plan (`/usage`). Anotar el resultado en la Bitácora.
- **Cuidados:** una sesión por área, con `/rename` y `/clear` entre ellas, y comprobar al empezar si una ruta revisa el fichero entero o solo sus cambios.
- **Ajustar sobre la marcha:** si `high` encuentra poco o deja dudas, subir o bajar el nivel en la siguiente área y anotarlo.


### 9.6 Plan acordado y primer experimento (20-11-2026)

**Plan decidido por el autor**
1. **Experimento de nivel:** la misma área con Sonnet en `high` y en `xhigh`.
2. **`core`** entero en una sesión (unas 935 líneas cambiadas).
3. **`shared`** entero en otra (unas 3 500 líneas), sin plataforma ni sonido. Si la cobertura sale incompleta, se parte en dos.
4. **Transversal:** compatibilidad del formato de guardado entre versiones, en sesión nueva, leyendo el informe de `core`.
5. **Plataforma y sonido** al final.

Para cada ejecución se anota: área, nivel, modelo, `/usage` antes y después, agentes lanzados, declaración de cobertura y hallazgos por gravedad (con los dudosos).

**Frase para excluir plataforma y sonido** (dentro del prompt):

```text
Excluye del alcance, y no los incluyas en el informe: los tests; toda la carpeta
shared/src/androidMain y shared/src/jvmMain; los módulos desktopApp y androidApp
(incluido DesignShots.kt); y, dentro de shared/src/commonMain, estos ficheros de
plataforma y sonido: SoundBank.kt, SoundPlayer.kt, MenuMusic.kt, Haptics.kt y Platform.kt.
Puedes leerlos solo si necesitas contexto, pero no los revises. Al final, lista los
ficheros que has revisado y los que no.
```

**Resultados del experimento** (informes en `tmp/seg-review/findings.json` y `tmp/seg-xreview/findings.json`)

| | `high` | `xhigh` |
| --- | --- | --- |
| Hallazgos | 5 | 12 |
| Importantes / menores | 1 / 4 | 2 / 10 |
| Coste estimado de la sesión | 1,03 $ | 2,75 $ (2,7 veces) |
| Salida de Sonnet | 33,5k tokens | 109,0k tokens (3,3 veces) |
| Tiempo de API | 5 min 7 s | 14 min 45 s (2,9 veces) |
| Coste por hallazgo | 0,21 $ | 0,23 $ |
| Líneas añadidas por la sesión | 0 | 195 (sondas y registros) |
| Caché | 83 % | 73 % |

- **Coincidencias:** `xhigh` encontró 4 de los 5 hallazgos de `high` (el reloj en `GameState.kt`, el `timeLimit` desconocido en `SaveFormat.kt`, el reto recibido que no se guarda en `App.kt` y las medallas del reto del día en `Medals.kt`).
- **Solo en `high`:** 1 menor (el coste de revalidar `SavedGame` en cada copia).
- **Solo en `xhigh`:** 8, y entre ellos los dos importantes: `claimPlayer` escribe el nombre del retador en la partida de quien responde sin nombre (`GameSession.kt:138`), y abrir una partida con historial largo es cuadrático (`Replay.kt:61`; midió 4,1 s con 20 001 eventos).
- **Desacuerdo de gravedad:** `high` marca como importante la partida perdida por tiempo sin avisar (`GameState.kt:299`); `xhigh` la marca como menor y la reprodujo con una fuente de tiempo de prueba.
- **Lectura:** el coste por hallazgo es casi igual, y lo que cambia es lo que encuentra. `xhigh` ejecutó código, midió y encontró fallos que cruzan varios ficheros, incluidos los dos que marcó como importantes. **Valoración del autor:** prefiere `high`: tiene menos ruido, encontró casi los mismos hallazgos que `xhigh` y con la gravedad más ajustada. Considera poco probable el hallazgo de rendimiento (`Replay.kt`), que `xhigh` midió con 20 001 eventos. **Matiz:** "casi los mismos" vale para la lista de `high`; `xhigh` encontró además 8 que `high` no, entre ellos `claimPlayer` (`GameSession.kt:138`), que el autor aún no ha valorado.
- **Cautelas:** una ejecución de cada nivel. El área exacta y el prompt no se anotaron aquí. `xhigh` ejecutó pruebas; no se sabe si `high` podía. Los tiempos de reloj no son comparables (hubo esperas). La gravedad la pone el modelo. Los hallazgos no están verificados: siguen sin ser "confirmados".
- **Guardado:** los dos `findings.json` están en `docs/revisiones/versiones_1.1-2.1/` (`seg-high-findings.json` y `seg-xhigh-findings.json`). `notas/` está en `.gitignore`, así que no están en git. **Pendiente:** repetir una ejecución para medir el ruido.

---

## 10. Presupuesto, límites de uso y sesiones

### 10.1 El caso real: plan Pro
- AMA se hace con el plan Pro, sin pago por uso.
- Prácticas que ya funcionan: `/usage`, pausar agentes, reanudar con `SendMessage`, programar tras el reinicio, escribir resultados en ficheros, `/clear` entre tareas y Haiku para lo mecánico.
- Dato del historial: 26 % de los turnos con Opus y revisiones con Fable. Eso acerca el límite antes.
- Las sesiones pueden ser interactivas o en segundo plano (`notas/TiposSesion.txt`). Una sesión en segundo plano sigue sin terminal y queda en "Needs input" si necesita algo.

### 10.2 Cómo funcionan los límites (comprobado el 20-11-2026)
- **Pro y Max** tienen un límite de sesión de 5 horas y un límite semanal. Claude y Claude Code comparten esos límites. Max tiene además un límite semanal aparte para Fable. Anthropic no publica cifras concretas.
- **Margen de cierre.** Si el límite llega a mitad de una respuesta, Claude Code puede terminar el paso actual ("wrapping up"). En Pro, como mucho una vez por semana.
- **Continuar tras el reinicio.** Si el límite para una tarea, Claude Code espera en la sesión abierta y la continúa solo tras el reinicio. Está activo por defecto con suscripción. Para tras tres continuaciones seguidas; entonces se elige con `/rate-limit-options`. La tarea se puede parar en una petición de permiso.
- **Para ampliar en Pro** hay cuatro opciones:
  - activar "usage credits": pago por uso con un límite de gasto mensual (`/usage-credits`);
  - usar créditos de API de la consola;
  - pasar a Max;
  - esperar al reinicio.
- **`/usage`** muestra las barras del plan, qué consume (skills, subagentes, plugins) y recomendaciones. La tecla `f` aplica las que puede.
- **Tareas programadas.** Cada disparo envía todo el contexto de la sesión. Una tarea programada en una sesión larga es cara.

### 10.2b La caché de prompts: saber si está viva
Claude Code relee el historial en cada petición. Con la caché viva, esa lectura es mucho más barata. Una pausa larga, un cambio de modelo o un cambio de herramientas la pierde.

- **Dónde mirar:** `/usage`, línea `Prompt cache (main)` del bloque Session. Requiere Claude Code 2.1.251 o posterior.
- **Qué muestra:** peticiones, porcentaje de entrada servida desde caché, fallos (cuándo y cuántos tokens costaron), y si está `warm` o `cold`. Con `warm` da el TTL y la última actividad; con `cold`, el tiempo de inactividad. La causa probable del último fallo requiere la 2.1.260.
- **Cuánto dura:** el TTL que muestra la línea. El ejemplo oficial es de 1 hora; la regla completa está en la página "Prompt caching" de la documentación de Claude Code, que no se ha revisado aquí.
- **Cada modelo tiene su propia caché.** Cambiar de modelo relee todo sin caché. Cambiar el esfuerzo con el valor de nivel superior también la invalida, salvo con el esfuerzo por mensaje.
- **Línea de estado:** los scripts de la línea de estado pueden leer un objeto `prompt_cache` con los mismos números. Sin probar.
- **Sesión `cold` y contexto grande:**
  - el primer mensaje relee todo sin caché: es un coste único;
  - si vas a cambiar de tema, `/rename` y `/clear` en lugar de continuar;
  - evita `/compact` en una sesión fría y enorme: compactar un contexto grande es una petición grande.

### 10.3 Precios de la API (por millón de tokens, entrada / salida)

| Modelo | Entrada | Salida | Relación con Sonnet |
|---|---|---|---|
| Haiku 5.5 (hasta 100 000 tokens de entrada) | 0,10 $ | 0,50 $ | 1/20 |
| Sonnet 5.5 | 2 $ | 10 $ | 1 |
| Opus 5.5 | 4 $ | 20 $ | 2 veces |
| Fable 5.2 | 8 $ | 40 $ | 4 veces |

La lectura desde la caché de prompts cuesta mucho menos (0,10 $ en Sonnet 5.5, 0,20 $ en Opus 5.5). Claude Code usa la caché solo. Precios de la documentación de Anthropic a 03-11-2026; pueden cambiar.

### 10.4 Cómo trabajar según el plan

| Plan | Cómo trabajar |
|---|---|
| **Pro** (el caso de AMA) | Sonnet por defecto y Haiku para lo mecánico. Opus solo para planes cortos o con `opusplan` (Opus en modo plan, Sonnet al ejecutar). Revisiones `high` o menos, con 1–2 agentes. Nunca `max` ni `ultra`. Trabajo pesado justo después del reinicio. Sesiones cortas con `/clear`. |
| **Max** | Más margen para Opus en planes, diseño y revisiones. Fable con cuidado: tiene su propio límite semanal. Igualmente agentes en serie e informes a disco, porque el límite existe. |
| **API con presupuesto por proyecto** | Cuenta de la consola con un workspace para el proyecto y un límite de gasto del workspace. `/usage` muestra el gasto en dólares de la sesión. Sonnet y Haiku por defecto. Uso típico: un pico concreto (por ejemplo, la revisión intensa) con presupuesto fijo, y la suscripción para el día a día. |
| **Pro + usage credits** | La forma más sencilla de ampliar sin cambiar de cuenta. El límite de gasto es mensual y de la cuenta, no del proyecto. |

---

## 11. Aprendizaje

El proyecto también es un curso. Las herramientas de aprendizaje son:
- `docs/APRENDER_KOTLIN.md`: Kotlin y Android explicados con el código de AMA.
- `docs/GLOSARIO.md`: nació de la confusión sobre "rango" y "semilla".
- Sesiones de preguntas sin tocar código.
- `notas/INSTALACION_ENTORNO.md`: cómo repetir la instalación y lanzar el emulador sin Claude.
- `notas/EVOLUCION_TECNOLOGICA_IOS.md`: opciones para llevar AMA a iOS y macOS.
- Explicaciones de cada hallazgo de revisión antes de decidir.

---

## 12. Análisis: aciertos, mejorables y cómo optimizar

Comparado con la ingeniería del software clásica y con las recomendaciones de Anthropic para Claude Code.

### 12.1 Aciertos
- **Diálogo primero y documentos como fuente de verdad.** GUIA manda sobre el código. Los cambios de reglas empiezan en el documento. Es la recomendación de Anthropic: dar contexto específico antes de pedir código.
- **Explorar, planificar, implementar.** Modo plan con preguntas y opciones antes de tocar código. Evita trabajo rehecho.
- **Verificación fuerte.** Tests que citan la regla, test dorado, verificador independiente en Python, capturas, emulador y móvil real. Anthropic lo llama la palanca de más rendimiento: darle al agente una forma de comprobar su trabajo.
- **Contexto limpio.** `/clear` por fase o tarea; sesiones de aprendizaje separadas.
- **Escritor y revisor separados.** Las revisiones van en contexto limpio, a veces con otro modelo.
- **Ramas por tarea y commits pequeños y trazables.** `step N`, `Resolve finding N`. Deshacer un merge cuando hace falta.
- **Seguimiento honesto.** `SEGUIMIENTO.md` recoge la salida real y las divergencias.
- **Aprender del límite.** De una revisión `max` sin control a un protocolo con pocos agentes, ficheros e inicio tras el reinicio.
- **Modelo según la tarea.** Haiku para lo mecánico, Sonnet para lo general, Opus para diseño.
- **Una guía de estilo explícita para las respuestas.** Pedir español claro (frases cortas, voz activa, un término por concepto) o ASD-STE100 en inglés, y dejarlo en `AGENTS.md`, hace las respuestas más fáciles de leer y menos ambiguas. **Confirmado con una medición:** respuestas un 29 % más cortas en una prueba (sección 3).
- **Cuestionar las recomendaciones del agente.** El autor no da por buena una recomendación ni la rechaza: la contrasta con lo que ya ha visto y divaga un poco. Ejemplo: el prompt de la revisión intensa proponía no revisar documentos, fijar el formato de los informes y decir "no edites código". Las tres cosas se corrigieron, porque las revisiones anteriores habían encontrado muchas divergencias entre documentos y código, el formato ya salía bien solo y `/code-review` no edita. Cautela: cuestionar solo vale si se contrasta con datos (revisiones previas, documentación oficial, el historial). Un asistente puede tender a dar la razón; hay que pedir la evidencia.

### 12.2 Mejorable (con recomendación)

| Problema | Evidencia | Recomendación |
|---|---|---|
| **Puerta de revisión convertida en cuello de botella** | 57 commits sin revisar desde la fase 7; `main` sigue en 1.2. La puerta es deliberada (nada sin revisar a `main`), pero la revisión no avanza al ritmo del código | La revisión intensa (sección 9.4 por ramas, o 9.5 por áreas). Como las versiones son hitos, la 9.5 encaja mejor. Después, una revisión pequeña al cerrar cada hito. Sin móvil físico, el emulador cubre la mayoría de las pruebas; el móvil solo decide la fase 8. |
| **Validación con usuarios tardía** | Fase 8 sin empezar; ya existe la 2.1 | Dar a los padres una versión estable antes de llamarla release. Sus observaciones deciden las siguientes mejoras. |
| **Una regla del plan sin cumplir** | `PLAN.md` decía: "Cada versión se prueba y se empaqueta (APK y MSI) antes de empezar la siguiente". El MSI no se ha hecho | **Resuelto el 20-11-2026:** las versiones son hitos, no releases. La regla ahora dice que se prueban en emulador y móvil, y que el empaquetado va en la fase 8. |
| **Velocidad frente a aprendizaje** | El 20-11: 84 commits, la fase 7 y 8 versiones (1.1 a 2.1) | Si el objetivo es aprender Kotlin: leer un cambio por versión y pedir que Claude lo explique. |
| **Documentos grandes** | GUIA, ARQUITECTURA y SEGUIMIENTO ocupan 46–52 KB cada uno | Cada "Lee GUIA, TECNOLOGIA y PLAN" carga unos 80 KB. Un resumen de estado de una página, leer por secciones y archivar las fases cerradas de SEGUIMIENTO. |
| **Reglas solo consultivas** | "Nada fuera del espacio de trabajo" vive en `AGENTS.md`, pero los agentes dejaron salidas en `/tmp` | Hacerla determinista: `permissions.blockWritesOutsideWorkingDirectories: true` en `.claude/settings.json`. Probarlo antes: puede afectar a ficheros que Claude Code escribe fuera del repositorio, como los planes. Anthropic: lo que debe pasar siempre va en permisos o hooks, no en instrucciones. |
| **Preferencias repetidas** | Los merges se corrigieron dos veces (forma y orden); la preferencia `--no-ff` no está en `AGENTS.md` | Añadirla a las convenciones de `AGENTS.md`. |
| **Artefactos duraderos en carpetas ignoradas** | Planes de versión e informes de revisión en `tmp/`, citados desde SEGUIMIENTO | Moverlos a `notas/` o `docs/` al cerrar cada versión. |
| **Una sola copia del repositorio** | Sin remoto git | Un remoto privado o un `git bundle` en un disco externo. |
| **Historial con fecha de caducidad** | Claude Code borra las sesiones de más de 30 días (`cleanupPeriodDays`) | Subir `cleanupPeriodDays` en `~/.claude/settings.json`. Este documento se escribió con ese historial. |
| **Lo caro es el valor por defecto** | Modelo por defecto `opus` con esfuerzo `xhigh`, en plan Pro | Sonnet por defecto (o `opusplan`) y subir solo cuando haga falta. |
| **Sin etiquetas por versión** | Las versiones solo se ven en los mensajes de commit | **Descartado:** una etiqueta sugiere una release. Se etiquetará la primera release (hoy prevista como 1.0). |
| **"Versión" sin definir en el plan** | El plan hablaba de "versiones después de la 1.0" sin que existiera una 1.0 entregada; el agente las leyó como releases y recomendó revisar, etiquetar y empaquetar cada una | Definir el término al empezar un plan: ¿hito o release? Una línea en `PLAN.md` y `AGENTS.md` lo evita. Al agente le sirve decir "alfa" o "0.x". Falta de comunicación de los dos lados: el plan no lo aclaraba y el agente no preguntó. |
| **Sesiones muy largas** | La sesión de las versiones 1.3 a 1.5 tuvo más de 500 turnos | No es un error en sí: una sesión larga cuesta menos de lo que parece (la lectura de caché es unas 20 veces más barata) y conserva las decisiones. Los límites son que cada petición sigue contando para el plan y que la caché caduca tras una pausa. Regla: sesión larga dentro de una unidad de trabajo, `/clear` al cambiar de tema; decidir con el porcentaje de caché de `/usage`. |

### 12.3 Cómo optimizar el trabajo (por beneficio y coste)
1. **Modelo.** `opusplan` o Sonnet por defecto. Opus o Fable solo para planes difíciles, diseño y revisión.
2. **Arranque barato.** Un `docs/ESTADO.md` de una página (fase o versión actual, rama, siguiente paso). Leer GUIA y PLAN por secciones.
3. **Una sesión por unidad de trabajo.** `/rename`, y `/clear` al cambiar de tema. Dentro de la unidad, una sesión larga es razonable.
4. **Revisión pequeña al cerrar cada versión,** en lugar de una grande al final.
5. **Skills de proyecto para rutinas repetidas.** Se cargan solo cuando se usan. Candidatas: `/cerrar-version` (versión, documentos, emulador, etiqueta, bitácora), `/revision-tramo` y `/bitacora`.
6. **Permisos y hooks para lo obligatorio.** Bloquear escrituras fuera del repositorio; tests antes del commit.
7. **`/usage` cada semana.** Mirar qué consume y aplicar sus recomendaciones con `f`.
8. **Subagentes baratos.** `model: haiku` o Sonnet para leer y buscar.
9. **Probar con los padres pronto.** El mejor ahorro es no construir lo que no van a usar.

---

## 13. Cómo seguir registrando la metodología

1. **Bitácora.** Una entrada fechada en la sección 14 cada vez que pase algo relevante: qué pasó, la lección y si cambia el método.
2. **Al cerrar cada versión,** el paso "Close version" añade 2–3 líneas a la Bitácora.
3. **Skill `/bitacora` (opcional).** Una skill de proyecto que añade la entrada con el formato fijo. Así basta con escribir `/bitacora la revisión del tramo 3 se cortó dos veces por el límite`.
4. **`/insights` en cada hito.** Claude Code analiza las sesiones recientes y genera un informe sobre la forma de trabajar: fricciones y sugerencias. Gasta tokens del plan, así que solo en hitos. Copiar el informe a `notas/`, porque se borra con el historial.
5. **Conservar la evidencia.** Subir `cleanupPeriodDays`; planes e informes fuera de `tmp/`; nombres de sesión con `/rename`.

**Mantener `AGENTS.md` actualizado**
- **No es la memoria de Claude.** `AGENTS.md` (con `CLAUDE.md`, que lo importa) es un fichero del repositorio, en git, que se lee en cada sesión. La memoria son notas que guarda Claude Code por usuario y proyecto, fuera del repositorio. Si dices "recuerda esto", va a la memoria. Para que vaya al repositorio, di "añádelo a `AGENTS.md`".
- **No hay mecanismo automático, y no conviene.** Un agente que reescribe sus propias instrucciones sin control es un riesgo. Es un proceso.
- **Copiar menos y enlazar más.** Lo que se desfasa son las reglas del juego copiadas desde `GUIA.md`. Un `AGENTS.md` con reglas estables y enlaces envejece despacio. La documentación oficial recomienda mantener `CLAUDE.md` por debajo de unas 200 líneas.
- **Un paso al cerrar cada hito:** "¿`AGENTS.md` sigue siendo cierto?".
- **Una corrección repetida se convierte en regla.** Si se corrige dos veces lo mismo, se escribe.
- **Auditoría de vez en cuando:** pedir a Claude que compare `AGENTS.md` con los documentos y el código. La skill `claude-api` tiene un subcomando `prompt-audit` para ficheros como `CLAUDE.md`; está pensado para patrones desfasados de modelos antiguos y contradicciones, y no se ha probado en AMA.

---

## 14. Bitácora

Formato: **fecha — hecho.** Lección.

- **14-11-2026 — Inicio.** Diálogo sobre el juego y la tecnología; GUIA, TECNOLOGIA, PLAN y consejos de modelos. Lección: separar documentos por tema y decidir la tecnología antes de las reglas.
- **15-11-2026 — Fases 1 a 5 y 5b en un día.** Tests primero, revisión al cerrar cada fase, verificador independiente del solver. Lección: la verificación independiente encuentra lo que los tests propios no ven.
- **15-11-2026 — Revisión `max` y choque con el límite.** Muchos buscadores en paralelo con Fable agotaron el límite de 5 horas. Lección: el nivel `max` no encaja en un plan Pro.
- **17 y 18-11-2026 — Reanudar uno a uno y programar.** Buscadores reanudados con `SendMessage`, informes copiados a ficheros, reanudación programada a las 2:55. Lección: escribir a disco en cuanto termina cada agente.
- **18 y 19-11-2026 — Fase 5c.** 51 hallazgos en una lista única; 21 commits "Resolve/Close finding N" en sesiones cortas. Lección: separar gravedad y confianza ayuda a decidir.
- **19 y 20-11-2026 — Protocolo de revisión `high`.** Pocos agentes, resultados en `tmp/`, inicio tras el reinicio. La fase 7 se revisó sin subagentes y se deshizo el merge para corregir. Lección: una revisión pequeña y a tiempo es barata.
- **20-11-2026 — Versiones 1.1 a 2.1.** Planes aprobados de una vez, ramas apiladas, emulador y móvil. Lección: el ritmo es muy alto y la revisión queda atrás.
- **20-11-2026 — Este documento.** Escrito a partir del historial de sesiones, git y notas. Próximo: la revisión intensa de 1.1 a 2.1 por tramos.
- **20-11-2026 — "Versión" es un hito, no una release.** El autor aclaró que las versiones 1.1 a 2.1 organizan el trabajo y que la release será la entrega a los padres. Se actualizaron `PLAN.md`, `AGENTS.md` y el glosario. Lección: definir en el plan qué significa "versión"; el agente debe preguntar cuando una palabra del plan implique usuarios.
- **20-11-2026 — Diálogo de `ultra`.** Muestra 3 ejecuciones gratuitas, 5–15 min y 5–25 USD por ejecución después. Lección: las ejecuciones gratuitas son una reserva; usarlas en el hito final, no en una rama intermedia.
- **20-11-2026 — Primer experimento de nivel: `high` frente a `xhigh`.** 5 hallazgos por 1,03 $ frente a 12 por 2,75 $; el coste por hallazgo es casi igual y `xhigh` encontró los dos importantes, midiendo. Lección: el autor prefiere `high` por menos ruido y gravedad más ajustada, aunque `xhigh` encontró más; repetir para medir el ruido.

---

## 15. Anexo A: prompts para la revisión intensa

**A.1 Revisión de un tramo** (una sesión por tramo; cambiar `<N>`, `<base>` y `<rama>`):

```text
/code-review high
Instrucciones del autor para esta revisión (tramo <N> de 7):
- Alcance: el diff <base>..<rama>. Compara también con los documentos que ese diff
  debería haber actualizado (GUIA, ARQUITECTURA, PLAN) y señala las divergencias.
- Agentes: revisa en este mismo contexto si puedes. Si lanzas subagentes, como máximo 2 a la vez.
- Al terminar cada parte, escribe su informe en docs/revisiones/versiones_1.1-2.1/tramo-<N>-<area>.md
  y actualiza ESTADO.md (tramo, fecha, agentes usados, cortes por límite).
- Responde en español.
```

Notas sobre este prompt:
- **Documentos incluidos.** Las revisiones anteriores encontraron muchas divergencias entre documentos y código. Se acota a los documentos que el diff debería haber tocado, para no gastar presupuesto.
- **Sin formato fijo.** El formato que produce `/code-review` ya incluye confianza y gravedad. La sesión A.2 unifica los informes.
- **Sin "no edites código".** `/code-review` no edita, y en modo plan tampoco se puede.
- **Por verificar:** en modo plan, la sesión principal no puede escribir ficheros. Si el informe no se guarda, sal del modo plan para esa tarea o recoge el informe del chat.

**A.2 Verificación y lista única** (una sesión aparte, al terminar los 7 tramos):

```text
Lee todos los informes de docs/revisiones/versiones_1.1-2.1/.
Verifica cada hallazgo contra el código de su rama, sin editar nada.
Marca cada uno como CONFIRMADO, PLAUSIBLE o DESCARTADO, con la evidencia.
Escribe docs/revisiones/versiones_1.1-2.1/LISTA-UNICA-HALLAZGOS.md sin duplicados,
ordenada por gravedad, con la rama donde se corrige cada hallazgo.
Después propón un plan de corrección por rama, de la 1.1 a la 2.1.
```

**A.3 Registro** (al terminar):

```text
Añade una entrada a la Bitácora de docs/METODOLOGIA.md sobre la revisión intensa:
tramos, agentes, cortes por límite, número de hallazgos por gravedad, tiempo total y lecciones.
```

---

## 16. Fuentes

- Historial de sesiones de Claude Code del proyecto (unas 55 sesiones, 352 mensajes del autor).
- Historial de git: 204 commits del 14 al 20-11-2026 y 12 ramas.
- `docs/`: GUIA, TECNOLOGIA, PLAN, SEGUIMIENTO, ARQUITECTURA.
- `notas/`: AMA.txt, CONSEJOS_CLAUDE.md, TiposSesion.txt, DudasCodeReview.txt, PlanReview_ParaSacarDudas.txt, TerminarCodeReview.tx, `Reviews/backend_01/`.
- `tmp/`: `code-review-high-2026-11-19.md`, `code-review-high.md`, `plan-version-*.md`, capturas.
- Documentación oficial de Anthropic, consultada el 20-11-2026:
  - Claude Code, "Manage costs effectively" (`code.claude.com/docs/en/costs`).
  - Claude Code, "Settings files and precedence" (`code.claude.com/docs/en/settings`).
  - Claude Code, "Interactive mode", sección "Wait for a usage limit to reset".
  - Centro de ayuda, "Using Claude Code with your Pro or Max plan".
  - Precios de la API: tabla de modelos de la documentación de la API (03-11-2026).
