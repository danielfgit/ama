# AMA — Plan de la versión web

Estado: propuesta, versión 1 (9-12-2026, rama `plan-version-web`, desde `develop`). Nada está implementado. No se ha tocado código.
Depende de [PLAN-GITHUB-ACTIONS.md](PLAN-GITHUB-ACTIONS.md) (rama `plan-github-actions`) solo en el paso 6.

## Índice
1. [Objetivo y premisas](#1-objetivo-y-premisas)
2. [Qué es la versión web](#2-qué-es-la-versión-web)
3. [Paso 0 — Decisiones y restricciones](#3-paso-0--decisiones-y-restricciones)
4. [Diseño](#4-diseño)
5. [Paso 1 — `core` multiplataforma](#5-paso-1--core-multiplataforma)
6. [Paso 2 — Destino web en `shared` y módulo `webApp`](#6-paso-2--destino-web-en-shared-y-módulo-webapp)
7. [Paso 3 — Piezas de plataforma](#7-paso-3--piezas-de-plataforma)
8. [Paso 4 — Ajustes propios de la web](#8-paso-4--ajustes-propios-de-la-web)
9. [Paso 5 — Prueba en local](#9-paso-5--prueba-en-local)
10. [Paso 6 — GitHub Actions y GitHub Pages](#10-paso-6--github-actions-y-github-pages)
11. [Riesgos y cosas sin comprobar](#11-riesgos-y-cosas-sin-comprobar)
12. [Documentos que cambian](#12-documentos-que-cambian)

---

## 1. Objetivo y premisas
**Objetivo.** Jugar a AMA en un navegador, sin instalar nada, desde `https://danielfgit.github.io/ama/`.

**Premisas (dichas por el autor el 9-12-2026)**
- **Local primero.** Los pasos 1 a 5 se hacen y se prueban en local, como hasta ahora.
- **Actions y Pages después.** El paso 6 empieza cuando el plan de CI está fusionado en `develop`. Sigue sus reglas: actions fijadas por SHA, permisos mínimos y ejecuciones solo cuando aportan algo.
- **Sin servidor.** La web son ficheros estáticos. Todo se ejecuta en el navegador.
- **Versión pública de demostración.** La web nunca lleva `personal/` ni la dedicatoria (§4.4).
- Un paso por rama, un commit por paso, fusión con `git merge --no-ff` (`AGENTS.md`).

## 2. Qué es la versión web
- Compose Multiplatform tiene un destino web: **Kotlin/Wasm** (`wasmJs`). Dibuja la misma interfaz de `shared` en un `<canvas>`.
- El resultado de la compilación es una carpeta con `index.html`, ficheros `.js`, ficheros `.wasm` y los recursos. GitHub Pages publica esa carpeta tal cual.
- **Navegadores:** Kotlin/Wasm necesita WasmGC. Funciona en Chrome y Edge 119 o superior, Firefox 120 o superior y Safari 18.2 o superior (**sin comprobar** con Compose 1.12.2). Un navegador antiguo no arranca AMA.
- **Alternativa para navegadores antiguos:** Compose también compila a JavaScript (`js`). Es más lento y añade otro destino. Queda fuera de este plan (§11).

## 3. Paso 0 — Decisiones y restricciones

### 3.1 Decisiones del autor
| # | Decisión | Recomendación |
|---|---|---|
| W1 | Para quién es la web | Demostración pública. Los padres siguen con el APK y el MSI. |
| W2 | Cambiar `core` de módulo JVM a módulo multiplataforma (JVM y Wasm) | Sí. Es necesario. Es un cambio de estructura de módulos: necesita permiso (`AGENTS.md`). |
| W3 | Módulo nuevo `webApp` para el arranque web | Sí, como `androidApp` y `desktopApp`. `shared` solo añade el destino `wasmJs`. |
| W4 | Dónde se guardan las partidas en el navegador | `localStorage` (§7.1). |
| W5 | Compilación pública forzada | Sí: propiedad de Gradle `ama.publicBuild` (§4.4). |
| W6 | Cuándo se publica la web | Igual que los instaladores del plan de CI: a mano (`workflow_dispatch`) y en una fusión en `main` que cambia `gradle.properties` (§10.1). |
| W7 | Sonido y música en la web | Sí, con la regla del navegador: el sonido empieza después del primer toque (§7.4). |
| W8 | Vibración en la web | No. `NoHaptics`, como en escritorio. Menos código y sin diferencias entre navegadores. |

### 3.2 Restricciones del repositorio que cambian
| # | Restricción actual | Dónde está | Propuesta |
|---|---|---|---|
| RW1 | Destinos: Android, Windows, Linux | `AGENTS.md` (Project), `TECNOLOGIA.md` (Decisión) | Añadir «Web (browser, Kotlin/Wasm): public demo, no personal content». |
| RW2 | `core` es un módulo JVM con `kotlinJvm` | `AGENTS.md` (Architecture rules), `TECNOLOGIA.md` (Estructura de módulos), `ARQUITECTURA.md` | `core` pasa a Kotlin Multiplatform (`jvm` y `wasmJs`). La regla «usa la biblioteca estándar de Kotlin» ya lo prepara. |
| RW3 | `ama.jvm17` para todos los módulos JVM | `build-logic/` | Sin cambio: solo actúa sobre las compilaciones JVM. Comprobar que no falla en una compilación Wasm. |
| RW4 | Comportamiento por plataforma en las reglas (enviar partida, compartir, vibración, carpeta del registro, ficheros de ajustes) | `GUIA.md` §8 y §10 (mejoras 17, 20, 24, 25) | **`GUIA.md` primero:** añadir qué hace la web en cada caso (§7). |
| RW5 | «Not distributed» | `AGENTS.md` | Ya lo cambia el plan de CI (R2). La web se añade a esa frase. |
| RW6 | Contenido personal y dedicatoria | `AGENTS.md`, `shared/build.gradle.kts` | Mantener. Añadir `ama.publicBuild` (§4.4). |
| RW7 | Tests con JUnit 5 en `core` | `AGENTS.md` | Los tests de `core` siguen en JVM (`jvmTest`). Se añaden tests de determinismo en Wasm (§5). `./gradlew test` debe seguir corriendo todo lo de hoy. |
| RW8 | Versiones fijadas | `gradle/libs.versions.toml` | No se cambian. Si una librería no tiene artefacto Wasm, se pregunta (§11). |

**Listo cuando:** el autor decide W1 a W8 y `GUIA.md` describe el comportamiento web (RW4).

## 4. Diseño

### 4.1 Módulos
| Módulo | Hoy | Con la web |
|---|---|---|
| `core` | Kotlin JVM | Kotlin Multiplatform: `jvm` y `wasmJs`. El código pasa de `src/main` a `src/commonMain`. |
| `shared` | `jvm` y `android` | Añade `wasmJs` y `wasmJsMain`. |
| `webApp` | — | Nuevo. `main()` con `ComposeViewport`, `index.html` y el icono. |
| `androidApp`, `desktopApp` | — | Sin cambio. |

### 4.2 Piezas de plataforma
| Pieza (`commonMain`) | Web (`wasmJsMain`) |
|---|---|
| `GameLibrary` | `LocalStorageGameLibrary`: una clave por partida, con su fecha de cambio (`LibraryEntry.modifiedMillis`). |
| `TextStore` | `LocalStorageTextStore`: `ajustes.json`, `estadisticas.json` y `partida.json`. |
| `AppLog` | `LineAppLog` sobre `localStorage`, con un tamaño máximo más pequeño (§7.1). |
| `GameFiles.send` y `sendLog` | Descarga de un fichero (`ama-partida.ama`, `ama.log`). |
| `GameFiles.open` | Selector de ficheros del navegador (`<input type="file">`). El texto llega a `AppEvents.received`. |
| `GameFiles.shareText` | Portapapeles, como en escritorio (`COPIED`). |
| `SoundPlayer` | Web Audio (§7.4). |
| `Haptics` | `NoHaptics` (W8). |
| `PersonalFiles` | `ResourcePersonalFiles`, sin cambio. Lee `personal-ejemplo/` (§4.4). |
| `DeviceInfo` | Versión de la app, navegador y sistema (del `userAgent`). `dataDir`: «navegador (localStorage)». |
| `PlatformBackHandler` | El botón Atrás del navegador, con el historial (§8). |
| `today`, `nowMillis`, `formatDateTime`, `isoTime` | `Date` de JavaScript. |
| `errorClassName`, `stackFrames` | Lo que dé Kotlin/Wasm. Puede ser poco (§11). |
| `installCrashLogging` | `window.onerror` y `unhandledrejection`. |

### 4.3 Claves de `localStorage`
- Todas las claves empiezan por `ama/`: `ama/ajustes.json`, `ama/partidas/<id>`, `ama/registro/ama.log`.
- **Motivo:** todos los sitios de `danielfgit.github.io` comparten el mismo almacenamiento del navegador. Otro proyecto publicado en Pages podría usar las mismas claves.
- Un identificador no válido (`isValidGameId`) nunca llega a una clave, igual que hoy con los ficheros.

### 4.4 Contenido personal: compilación pública
- Hoy `shared/build.gradle.kts` usa `personal/` si existe y la dedicatoria de `local.properties`.
- En el PC del autor, `personal/` existe. Una compilación web local llevaría la carta y las fotos.
- **Propuesta:** la propiedad `ama.publicBuild=true` fuerza `personal-ejemplo/` y una dedicatoria vacía, aunque existan `personal/` y `ama.dedication`.
- La tarea web de publicación exige `ama.publicBuild=true`. Sin ella, falla.
- Un test de la compilación comprueba que el resultado web solo contiene los ficheros de `personal-ejemplo/`.
- Actions no tiene `personal/`, pero la propiedad protege también una compilación local que alguien suba a mano.

## 5. Paso 1 — `core` multiplataforma
Rama `web/1-core` desde `develop`.

1. `core/build.gradle.kts`: `kotlinMultiplatform` con `jvm()` y `wasmJs { browser(); nodejs() }`.
2. Mover `src/main/kotlin` a `src/commonMain/kotlin` y `src/test/kotlin` a `src/jvmTest/kotlin`. Sin cambios de código, si compila.
3. Mantener `./gradlew test` y `./gradlew :core:performanceTest` con el mismo comportamiento: JUnit 5, etiqueta `performance` excluida.
4. **Test de determinismo en Wasm (test primero).** En `commonTest`, comprobar valores fijos: para varias semillas, `SeededRandom` da los mismos números, y `GameGenerator` da los mismos retos que hoy en JVM. Corre en `jvmTest` y en `wasmJsNodeTest` (nombre **sin comprobar**).
   - **Motivo:** `AGENTS.md` exige que la misma semilla dé la misma partida. `HashSet` y `HashMap` de Kotlin en Wasm no son los de Java. Si el generador recorre uno de ellos, el orden puede cambiar (`Board.kt` y `BoardShape.kt` usan `HashSet`; **sin comprobar** si influye en el generador).
   - Un reto del día enviado desde el móvil debe ser el mismo reto en la web.
5. Comprobar en Wasm el JSON de `SaveFormat`: una partida guardada en el móvil se abre en la web, y al revés.

**Listo cuando:** `./gradlew test` pasa como hoy, los tests de determinismo pasan en JVM y en Wasm, y Android y escritorio compilan y arrancan.

## 6. Paso 2 — Destino web en `shared` y módulo `webApp`
Rama `web/2-arranque`, apilada sobre `web/1-core`.

1. `shared`: añadir `wasmJs { browser() }`. Implementar los `expect` de `Platform.kt` en `wasmJsMain`, con la versión mínima.
2. `webApp`: `main()` llama a `App()` con las implementaciones en memoria que ya existen (`MemoryGameLibrary`, `MemoryTextStore`, `NoGameFiles`, `SilentSoundPlayer`).
3. `ama.publicBuild` (§4.4) en `shared/build.gradle.kts`, con su test.
4. Arrancar en local: `./gradlew :webApp:wasmJsBrowserDevelopmentRun` (nombre **sin comprobar**). Abre AMA en el navegador.
5. Comprobar que cada librería de `commonMain` tiene artefacto Wasm: `material3` 1.12.0-alpha03, `lifecycle` 2.11.0, `components-resources` y `ui-tooling-preview` (**sin comprobar**).

**Listo cuando:** AMA arranca en Chrome y Firefox, se juega una partida completa y la partida se pierde al recargar (todavía no se guarda nada).

## 7. Paso 3 — Piezas de plataforma
Rama `web/3-plataforma`. Un commit por grupo. Test primero cuando la lógica no depende del navegador (por ejemplo, el formato de las claves).

### 7.1 Guardado
- `LocalStorageTextStore`, `LocalStorageGameLibrary` y el registro (§4.2 y §4.3).
- `localStorage` es síncrono. Encaja con las interfaces de hoy, que también lo son. IndexedDB es asíncrono y obligaría a cambiarlas.
- Límite: unos 5 MB por sitio (**sin comprobar** en cada navegador). Medir el tamaño de una partida de 10 retos y calcular cuántas caben.
- El registro tiene como máximo 2 × 200 KB. En la web se limita a 2 × 100 KB.
- Si `localStorage` está lleno o desactivado (modo privado), AMA lo dice y sigue en memoria. No se rompe.

### 7.2 Enviar y abrir partidas
- Enviar: descarga `ama-partida.ama`. El jugador la manda por WhatsApp o correo.
- Abrir: el botón «Abrir un fichero» abre el selector del navegador.
- Sin «Abrir con» desde otras apps: un navegador no recibe ficheros de otras apps.

### 7.3 Compartir el resultado
- Portapapeles, con el aviso de escritorio: «Copiado. Pégalo en WhatsApp o en el correo».
- La Web Share API (menú Compartir del móvil) queda fuera. Se puede añadir después.

### 7.4 Sonido
- Web Audio reproduce los WAV de `SoundBank` y la música del menú.
- **Regla del navegador:** no suena nada antes del primer toque o clic. La música del menú empieza después del primer toque.
- Si el navegador no da audio, AMA sigue en silencio, igual que hoy sin dispositivo de audio.

### 7.5 Fecha, hora y errores
- `Date` de JavaScript da la fecha local para el reto del día.
- `window.onerror` registra `crash`. Nunca guarda el mensaje del error (`GUIA.md` §10.25).

**Listo cuando:** las partidas, los ajustes y las estadísticas sobreviven a una recarga; enviar y abrir funcionan con un fichero del móvil; el sonido funciona después del primer toque.

## 8. Paso 4 — Ajustes propios de la web
Rama `web/4-ajustes`.
1. **Botón Salir:** una pestaña no se puede cerrar desde la página. En la web el botón no sale.
2. **Botón Atrás del navegador:** dentro de una partida, pregunta antes de salir (`GUIA.md` §8), como en Android.
3. **Pantalla de carga:** `index.html` muestra «Cargando AMA…» mientras se descargan los ficheros. La primera carga puede pasar de 10 MB (**sin comprobar**; medir).
4. **Fuentes:** en la web los recursos se cargan de forma asíncrona. Evitar que el primer fotograma salga con otra fuente.
5. **Navegador no compatible:** `index.html` detecta que no hay WasmGC y muestra un texto claro: «Este navegador es antiguo. Actualízalo o usa Chrome.»
6. **Rendimiento:** en Wasm, `Dispatchers.Default` usa el único hilo de la página. El BFS de «Faltan» y de la pista suave (`BackgroundSearch.kt`) y el generador bloquean la pantalla mientras corren. En el móvil de pruebas el BFS de 4x4 tarda unos 66 ms. Medir en un móvil con navegador. Si se nota, la solución es un Web Worker: es complejo y va aparte.
7. **Datos técnicos** (pantalla avanzada): mostrar navegador, sistema y «navegador (localStorage)» como carpeta de datos.
8. **Accesibilidad:** Compose web tiene un soporte limitado de lectores de pantalla (**sin comprobar** en 1.12.2). El trabajo de TalkBack de la 3.x puede no llegar a la web. Se documenta, no se arregla en este plan.

## 9. Paso 5 — Prueba en local
- Compilación de producción: `./gradlew :webApp:wasmJsBrowserDistribution -Pama.publicBuild=true` (nombre **sin comprobar**).
- Servir la carpeta con un servidor estático local y una ruta `/ama/`, como en Pages. Así se prueba la ruta base.
- **Navegadores:** Chrome y Firefox en Linux, Chrome en el móvil Android, Edge en el PC Windows. Safari en iPhone o Mac solo si hay quien lo pruebe.
- **Lista de prueba:** arrancar, jugar una partida, recargar y continuar, cambiar ajustes, reto del día igual que en el móvil, enviar y abrir una partida entre el móvil y la web, sonido, apaisado y vertical en el móvil, modo privado.
- Comprobar que la carpeta de salida no contiene nada de `personal/` ni la dedicatoria.

**Listo cuando:** la lista pasa en Chrome y Firefox de escritorio y en Chrome de Android, y `SEGUIMIENTO.md` lo registra.

## 10. Paso 6 — GitHub Actions y GitHub Pages
Empieza cuando el plan de CI está fusionado en `develop` (por lo menos su paso 1). Rama `ci/web`, con la misma forma de prueba que el plan de CI (§4.5 de ese plan).

### 10.1 Workflow `web.yml`
- **Disparo:** `workflow_dispatch` y `push` a `main` que cambia `gradle.properties` (W6). Mismo filtro de rutas con lista permitida que el plan de CI.
- **Job `build`** (`ubuntu-24.04`, `permissions: contents: read`):
  1. Preparación igual que en el plan de CI (checkout sin credenciales, JDK 25, `setup-gradle`).
  2. Tests de `core` en Wasm (determinismo, §5).
  3. `wasmJsBrowserDistribution` con `-Pama.publicBuild=true`.
  4. Comprobación de humo: existe `index.html`, existen los `.wasm`, y no hay ficheros que no estén en `personal-ejemplo/`.
  5. `actions/upload-pages-artifact`.
- **Job `deploy`** (necesita `build`): `actions/deploy-pages`, con `permissions: pages: write` e `id-token: write` solo en ese job, y el entorno `github-pages`.
- Actions fijadas por SHA. Las dos actions de Pages son de `actions/*`: entran en la lista de permitidas del plan de CI (§0.4).
- Sin secrets.

### 10.2 Lo que hace el autor en GitHub (a mano)
- Ajustes → Pages → Source: «GitHub Actions».
- Revisar la primera publicación en `https://danielfgit.github.io/ama/`.

### 10.3 Actualizaciones y caché
- Pages envía los ficheros con una caché corta (unos 10 minutos, **sin comprobar**). Tras publicar, un jugador puede ver la versión anterior un rato.
- Las partidas guardadas en `localStorage` no se borran al publicar. Un cambio del formato de guardado sigue las reglas de `GUIA.md` §8, igual que en el móvil.

**Listo cuando:** una ejecución manual publica la web, se juega en el móvil desde la dirección pública y la comprobación de humo falla si se fuerza contenido personal.

## 11. Riesgos y cosas sin comprobar
- Nada de este plan se ha ejecutado. Los nombres de tareas de Gradle salen de conocimiento general.
- Kotlin 2.4.21, Compose 1.12.2 y `material3` 1.12.0-alpha03 con `wasmJs`: sin comprobar. Si falta un artefacto, se pregunta antes de cambiar versiones (RW8).
- El estado de madurez del destino web de Compose en 1.12.2 (beta o estable): sin comprobar.
- Determinismo del generador en Wasm (`HashSet`, `HashMap`): el paso 1 lo comprueba con tests.
- Rendimiento del BFS en el hilo único del navegador (§8.6).
- Tamaño de la primera descarga en un móvil con datos.
- Trazas de error en Wasm: pueden no dar nombres de clase útiles para el registro.
- Accesibilidad y teclado en el `<canvas>` (§8.8).
- Safari e iPhone: nadie del proyecto lo prueba hoy.
- Navegadores antiguos: sin WasmGC no arranca. El destino `js` sería el plan B, con su coste.
- Los datos del navegador se pierden si el jugador los borra. «Enviar partida» sirve de copia.
- La web es pública: cualquiera con el enlace juega. Solo lleva `personal-ejemplo/`.

## 12. Documentos que cambian
| Documento | Cambio | Cuándo |
|---|---|---|
| `GUIA.md` | Comportamiento web: enviar, abrir, compartir, vibración, registro, ajustes (RW4) | Paso 0 |
| `AGENTS.md` | Destino web, `core` multiplataforma, `ama.publicBuild`, `webApp` | Paso 0 |
| `TECNOLOGIA.md` | Destinos, estructura de módulos, específico por plataforma, navegadores | Pasos 0 a 3 |
| `ARQUITECTURA.md` | `webApp`, clases de `wasmJsMain` | Pasos 2 y 3 |
| `PLAN.md` | Este plan como versión o bloque nuevo | Paso 0 |
| `GLOSARIO.md` | Kotlin/Wasm, `localStorage`, GitHub Pages | Paso 0 |
| `SEGUIMIENTO.md` | Estado de cada paso | Cada paso |
| `PLAN-GITHUB-ACTIONS.md` | `web.yml` en la lista de workflows | Paso 6 |
