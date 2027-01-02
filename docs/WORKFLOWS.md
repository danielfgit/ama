# AMA — Workflows de GitHub Actions

Este documento describe los ocho workflows de `.github/workflows/`. Dice qué hace cada uno, para qué sirve y cuándo se ejecuta.
Los términos de GitHub Actions (artifact, runner, workflow, pre-release) están en el [glosario](GLOSARIO.md).

Reglas comunes a todos:
- No usan `personal/`. Compilan con `personal-ejemplo/` y sin dedicatoria.
- No usan secrets ni claves de firma, con una excepción: el job `apk` de `installers.yml` firma el APK de demostración (sección 2). La clave de los padres nunca está en GitHub.
- Solo usan acciones de `actions/*` y `gradle/*`, fijadas por SHA, con la versión en un comentario. La Release usa `gh`.
- Leen `ama.version` de `gradle.properties`. Nunca escriben una versión.
- Sirven solo para tests, instaladores de demostración, el manual de usuario, los diagramas y las alertas de seguridad. Primero se compila y se prueba en local.
- Permisos de solo lectura. Solo tienen más los jobs que publican, `contents: write` (vista previa y Release) o `pages: write` e `id-token: write` (GitHub Pages), y `dependency-submission.yml`, `contents: write`.
- No se ejecutan en ramas de trabajo ni en cada commit. En un pull request solo se ejecutan `ci.yml` y CodeQL (sección 10).
- Usan el último JDK 25 (`java-version: '25'` y `check-latest: true`). Dos ejecuciones del mismo código pueden usar JDK distintos.
- El APK y el instalador de los padres se compilan en local. Nunca en GitHub.

## Versiones y etiquetas

- La versión de la aplicación es `ama.version`, en `gradle.properties`. El formato es MAJOR.MINOR.PATCH, con cada número de 0 a 99.
- La leen Android y los instaladores de escritorio.
- Las versiones anteriores a la 3.5.2 son hitos de organización, no releases: nadie las instaló.
- La 3.5.2 es la primera release. Los padres la recibieron el 24-12-2026.
- Desde esa entrega hay que proteger las instalaciones y las partidas guardadas.
- `ama.version` nunca baja: un móvil puede rechazar un número menor.
- Una etiqueta `vX.Y.Z` marca una release y lanza `release.yml`. Solo se crea si el autor la pide, y nunca se mueve.
- La excepción es la etiqueta `preview`: la mueve la vista previa (sección 3).

## Resumen

| Workflow | Para qué | Cuándo se ejecuta | Qué produce |
|---|---|---|---|
| `ci.yml` | Comprobar que el código pasa los tests | Push o pull request a `develop` o `main` que cambia código; a mano | Nada (solo un verde o un rojo) |
| `installers.yml` | Generar los instaladores de demostración | Push a `main` que cambia `gradle.properties`; a mano; lo llaman `preview.yml` y `release.yml` | Artifacts: `.deb`, `.msi`, `.dmg`, `.apk` firmado con la clave de demostración |
| `preview.yml` | Dar los instaladores y el manual a alguien sin cuenta de GitHub | Solo a mano | Pre-release pública `preview` |
| `release.yml` | Preparar la Release de una versión | Al subir una etiqueta `vX.Y.Z` | Release **en borrador** |
| `manual.yml` | Generar el manual de usuario y comprobarlo | Push a `develop` que cambia el manual; a mano; lo llaman `preview.yml`, `release.yml` y `pages.yml` | Artifact: el manual en PDF y HTML |
| `diagrams.yml` | Generar los diagramas de arquitectura y comprobarlos | Push a `develop` que cambia los diagramas; a mano; lo llama `pages.yml` | Artifact: los diagramas en un HTML |
| `pages.yml` | Publicar el manual y los diagramas en la web | Push a `main` que cambia el manual o los diagramas; a mano | Las páginas <https://danielfgit.github.io/ama/> y <https://danielfgit.github.io/ama/arquitectura/> |
| `dependency-submission.yml` | Decir a GitHub qué librerías usa el proyecto | Push a `main` que cambia la compilación; a mano | La lista de dependencias, para las alertas |
| CodeQL (sin fichero) | Buscar fallos de seguridad en el código | Push o pull request a `main`; cada semana | Alertas en «Security and quality» |

`preview.yml` y `release.yml` no construyen nada por su cuenta: llaman a `installers.yml` y a `manual.yml`, y publican lo que sale.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="diagramas/img/oscuro/ci.png">
    <img src="diagramas/img/claro/ci.png" alt="Qué lanza cada workflow y qué produce. Los datos están en la tabla anterior" width="900">
  </picture>
</p>

Diagrama interactivo: [integración continua y publicación](https://danielfgit.github.io/ama/arquitectura/#/view/ci/). No dibuja CodeQL, ni que todos los workflows con fichero, menos `release.yml`, se lanzan también a mano.

## 1. `ci.yml` — Tests

**Qué hace.** Ejecuta `./gradlew test` en Linux (`ubuntu-24.04`, JDK 25). Son los tests de `core` y de `shared`, incluidos los de Android que corren en la JVM. Dura unos 3 o 4 minutos.

**Para qué.** Es una máquina limpia que repite lo que el autor ya probó en local. Detecta fallos que dependen de tu equipo.

**Cuándo se ejecuta.**
1. En un push a `develop` o a `main`, **solo si cambia código**: `core/`, `shared/`, `desktopApp/`, `androidApp/`, `build-logic/`, `gradle/`, `personal-ejemplo/`, los `*.kts`, `gradlew`, `gradle.properties` o `.github/`. Un push que solo cambia documentos no ejecuta nada.
2. A mano, con «Run workflow», en la rama que elijas. Solo aparece cuando el fichero está en `main`.
3. En un pull request a `develop` o a `main` que cambia esos mismos ficheros. Así las subidas de Dependabot llegan probadas.

**Detalles.**
- Un push nuevo en la misma rama cancela la ejecución anterior (`concurrency`).
- Si falla, sube el informe de tests como artifact durante 7 días.
- No ejecuta `:core:performanceTest` ni los tests de dispositivo.

## 2. `installers.yml` — Instaladores de demostración

**Qué hace.** Tiene dos tipos de job:
- `installer`: una matriz con Linux (`.deb`), Windows (`.msi`) y macOS (`.dmg`, solo Apple Silicon). En cada sistema pasa los tests de `shared` y `desktopApp`, construye el instalador, lo comprueba y lo sube como artifact.
- `apk`: pasa los tests Android de `shared`, construye el APK de demostración, lo firma con la clave de demostración y lo sube.

**Para qué.** Tener instaladores de los tres sistemas sin depender de las máquinas del autor. Es la única forma de generar el de macOS. Son **demostraciones**: sin datos personales y sin dedicatoria.

**Cuándo se ejecuta.**
1. Push a `main` que cambia `gradle.properties` (la versión cambió: hay un entregable nuevo).
2. A mano, con «Run workflow». Solo aparece cuando el fichero está en `main`. Guarda los artifacts 30 días.
3. Cuando lo llaman `preview.yml` o `release.yml`. Guardan los artifacts 1 día.
4. Un push en otro caso (por ejemplo, un push de código a `develop`) **no** lo ejecuta.

**Qué comprueba.**
- `.deb`: la versión del paquete y el lanzador.
- `.msi`: la versión en el nombre y un tamaño mínimo de 30 MB.
- `.dmg`: lo monta, lee la versión del `Info.plist` y mira la firma (`jpackage` ya firma «ad hoc»).
- `.apk`: el paquete `app.zor.ama.demo`, la etiqueta «AMA demo» y que Gradle no lo ha firmado. Después lo firma y verifica la firma con `apksigner`.

**Qué produce.** Artifacts `ama-demo-<versión>-<sistema>-<arquitectura>` y `ama-demo-<versión>-android`. Por defecto caducan a los 7 días. Duran unos 5 minutos.

**Detalles.**
- El APK se instala tal cual, como «AMA demo». Su clave es distinta de la de los padres.
- **Clave de demostración:** está en el *environment* `demo-signing` de GitHub, en dos secrets: `DEMO_KEYSTORE_BASE64` (el fichero `ama-demo.jks` en base64) y `DEMO_KEYSTORE_PASSWORD`. El alias es `demo`. Solo el paso de firma los recibe.
- **Ramas:** `demo-signing` solo admite `main` y las etiquetas `v*`. Desde otra rama, GitHub rechaza el job `apk` entero.
- Sin los secrets, el paso de firma falla. Así nunca se publica un APK sin firmar.
- `preview.yml` y `release.yml` llaman a este workflow con `secrets: inherit`. Sin esa línea, los secrets pueden llegar vacíos.
- Si cambia la clave, el móvil rechaza la actualización: hay que desinstalar «AMA demo» y se pierden sus partidas.
- El MSI está probado en un Windows real. El DMG se genera, pero nadie lo ha probado con un Mac.

## 3. `preview.yml` — Vista previa pública

**Qué hace.** Llama a `installers.yml` y a `manual.yml`, junta los ficheros, crea `SHA256SUMS.txt` y publica una **pre-release** con la etiqueta `preview`. Cada ejecución borra la anterior y la crea otra vez en el commit actual, así que solo hay una. Antes de publicar comprueba que no existe `personal/`.

**Para qué.** Un artifact exige cuenta de GitHub. La pre-release es pública: sirve para que una persona sin cuenta, por ejemplo quien valide el Mac, descargue los instaladores.

**Cuándo se ejecuta.** Solo a mano, con «Run workflow». Solo aparece cuando el fichero está en `main`.

**Qué produce.** La pre-release «Demostración de AMA (vista previa)», con el `.msi`, el `.dmg`, el `.deb`, el `.apk`, el manual (PDF y HTML) y `SHA256SUMS.txt`. El texto avisa: sin datos personales, solo para pruebas, y qué instaladores no están firmados.

**Detalles.**
- No es una versión del proyecto. La etiqueta `preview` se mueve.
- Los ficheros son públicos mientras exista la pre-release. Se borra desde la web de GitHub (la Release y luego la etiqueta).
- El APK de la pre-release está firmado con la clave de demostración: cualquiera puede instalarlo.

## 4. `release.yml` — Release de una versión

**Qué hace.** Tiene cuatro jobs:
1. `check`: comprueba que la etiqueta, sin la `v`, es igual a `ama.version` de `gradle.properties`. Si no, falla en segundos y no construye nada.
2. `build`: llama a `installers.yml`.
3. `manual`: llama a `manual.yml`.
4. `draft`: descarga los artifacts, comprueba que no existe `personal/`, crea `SHA256SUMS.txt` y crea una **Release en borrador** con notas generadas.

**Para qué.** Dejar una página de versión con los instaladores de demostración, el manual y sus sumas, lista para que el autor la revise.

**Cuándo se ejecuta.** Al subir una etiqueta que cumpla `vX.Y.Z`, por ejemplo `v3.5.2`. Se sube con `git push origin v3.5.2`: un push de rama no sube las etiquetas.

**Qué produce.** Una Release **en borrador**. No es pública hasta que el autor pulsa «Publish» en GitHub.

**Qué implica.**
- Deja una etiqueta pública en el repositorio.
- Desde la entrega a los padres, `ama.version` no se baja y hay que proteger instalaciones y partidas guardadas («Versiones y etiquetas»).
- No incluye el APK ni el instalador de los padres, que se compilan en local.
- Publicarla no avisa a nadie ni instala nada.


## 5. `manual.yml` — Manual de usuario

**Qué hace.** Ejecuta `./gradlew manual` en Linux y sube el PDF y el HTML como un artifact. La fuente y el estilo están en `docs/manual/` (`TECNOLOGIA.md`, «Manual de usuario»).

**Para qué.** Avisa si un cambio rompe el manual. También da los ficheros a los workflows que publican.

**Cuándo se ejecuta.**
1. En un push a `develop` que cambia `docs/manual/`, las letras de la aplicación, `build.gradle.kts`, `gradle/`, `gradle.properties` (la versión sale en el manual) o el propio workflow.
2. A mano, con «Run workflow». Solo aparece cuando el fichero está en `main`. Guarda el artifact 30 días.
3. Cuando lo llaman `preview.yml`, `release.yml` o `pages.yml`. Guardan el artifact 1 día.
4. Un push a `main` no lo ejecuta directamente: lo ejecuta `pages.yml`, que lo llama.

**Qué comprueba.**
- No falta ninguna imagen: la tarea de Gradle falla con cualquier aviso de Asciidoctor.
- La versión del HTML es `ama.version`.
- El HTML no carga nada de internet y lleva las letras dentro.
- El PDF es un PDF y lleva las imágenes (tamaño mínimo de 1 MB).

**Qué produce.** Un artifact `ama-manual-<versión>` con `ama-manual-<versión>.pdf` y `ama-manual-<versión>.html`. Por defecto caduca a los 7 días.

**Detalles.**
- Está aparte de `ci.yml`: corregir una frase del manual no lanza los tests.
- No instala el SDK de Android. Las tareas del manual no lo necesitan.
- No comprueba el texto ni las capturas. Si cambia una pantalla, el autor revisa el manual.

## 6. `pages.yml` — Manual y diagramas en la web

**Qué hace.** Llama a `manual.yml` y a `diagrams.yml`, y publica el resultado en GitHub Pages. El manual es la portada (`index.html`) y el PDF está en `ama-manual.pdf`. Los diagramas están en `arquitectura/`.

**Para qué.** Tener enlaces fijos para leer el manual y ver los diagramas sin descargar nada y sin cuenta de GitHub.

**Cuándo se ejecuta.**
1. En un push a `main` que cambia los mismos ficheros que en `manual.yml` o en `diagrams.yml`.
2. A mano, con «Run workflow». En otra rama genera los ficheros, pero no publica nada.

**Qué produce.** Dos páginas públicas. Cada ejecución sustituye a la anterior.
- <https://danielfgit.github.io/ama/>: todo el manual, también el anexo del Rincón secreto.
- <https://danielfgit.github.io/ama/arquitectura/>: los diagramas.

**Detalles.**
- **Antes de la primera ejecución** hay que activar Pages: en la web, Settings → Pages → Source → «GitHub Actions». Sin ese paso, el job `publish` falla. Los demás workflows no dependen de él.
- Es un workflow aparte porque `preview.yml` y `release.yml` también llaman a `manual.yml`. Un workflow llamado no puede pedir más permisos que el que lo llama.
- El manual y los diagramas en la web son los de `main`. Pueden ser más nuevos que la aplicación instalada.
- Si falla uno de los dos, no se publica ninguno. La web sigue con la versión anterior.
- Para retirar la página: Settings → Pages → «Unpublish site».

## 7. `diagrams.yml` — Diagramas de arquitectura

**Qué hace.** Ejecuta `./gradlew diagramas` en Linux y sube la web de diagramas como un artifact. La fuente está en `docs/diagramas/` (`TECNOLOGIA.md`, «Diagramas»).

**Para qué.** Avisa si un cambio rompe los diagramas. También da el fichero a `pages.yml`.

**Cuándo se ejecuta.**
1. En un push a `develop` que cambia `docs/diagramas/` (menos las imágenes), las letras de la aplicación, `build.gradle.kts`, `gradle/` o el propio workflow.
2. A mano, con «Run workflow». Solo aparece cuando el fichero está en `main`. Guarda el artifact 30 días.
3. Cuando lo llama `pages.yml`. Guarda el artifact 1 día.

**Qué comprueba.**
- La fuente no tiene errores ni avisos de LikeC4.
- Existe cada fichero del repositorio que enlaza un diagrama.
- El HTML no carga nada de internet y lleva las letras dentro.

**Qué produce.** Un artifact `ama-diagramas` con `ama-diagramas.html`. Por defecto caduca a los 7 días.

**Detalles.**
- Usa Node.js, además del JDK. `npm` instala las versiones exactas de `package-lock.json`.
- **Un cambio de código no lo ejecuta.** Si se mueve una clase, el enlace roto aparece en la siguiente ejecución. Se comprueba antes en local, con `./gradlew diagramas`.
- No comprueba que las imágenes de los documentos estén al día.

## 8. `dependency-submission.yml` — Dependencias para las alertas

**Qué hace.** Ejecuta Gradle, obtiene la lista completa de librerías y la envía a GitHub con `gradle/actions/dependency-submission`.

**Para qué.** GitHub no ejecuta Gradle: leyendo los ficheros no ve las dependencias indirectas. Sin esta lista, las alertas de Dependabot quedan incompletas.

**Cuándo se ejecuta.**
1. En un push a `main` que cambia `build-logic/`, `gradle/`, algún `*.kts`, `gradle.properties` o el propio workflow.
2. A mano, con «Run workflow».

**Detalles.**
- La lista incluye las herramientas de compilación y de test. Un aviso no siempre afecta a la aplicación.
- Envía nombres y versiones de librerías. No envía código.
- Pide `contents: write`, porque la API de GitHub lo exige. El job ejecuta la compilación con ese permiso.

## 9. `dependabot.yml`

No es un workflow. Propone subidas de versión como pull requests a `develop`:

| Qué | Cada cuánto |
|---|---|
| Acciones de GitHub (y su SHA) | Semana |
| Librerías, plugins y wrapper de Gradle | Mes |
| LikeC4 (`docs/diagramas/`) | Mes |

- Gradle y npm no proponen versiones con menos de 7 días.
- Kotlin y Compose van en un mismo pull request.
- GitHub lee este fichero en `main`. Un cambio en `develop` no tiene efecto hasta que llega a `main`.
- Los pull requests **de seguridad** van siempre a `main`, la rama por defecto. Se usan como aviso: la subida se hace en `develop`.
- Las alertas y los pull requests de seguridad se activan en la web: Settings → Advanced Security.

## 10. CodeQL — Análisis del código

No tiene fichero en `.github/workflows/`: GitHub lo genera. Se activa en la web, en Settings → Advanced Security → CodeQL analysis → «Default setup».

**Qué hace.** Analiza los workflows, el código Kotlin y los scripts Python. Para Kotlin compila el proyecto (`autobuild`).

**Para qué.** Avisa de fallos de seguridad en el código propio. Dependabot solo mira las librerías.

**Cuándo se ejecuta.** En un push o un pull request a `main` (o a otra rama protegida) y una vez por semana. Un push a `develop` no lo ejecuta.

**Qué produce.** Alertas en «Security and quality» → Code scanning. La lista de ficheros analizados está en «Tools».

**Detalles.**
- No sigue las reglas comunes de este documento: GitHub elige sus acciones y permisos.
- La primera ejecución analizó 167 de 241 ficheros Kotlin.
- El límite de versión de Kotlin está en `TECNOLOGIA.md`, «Actualizaciones de seguridad».

## Cómo lanzar uno a mano

| Quiero… | Hago… |
|---|---|
| Los tests en una máquina limpia | Pestaña Actions → `ci` → Run workflow (solo si está en `main`) |
| Instaladores de demostración | Pestaña Actions → `installers` → Run workflow (solo si está en `main`) |
| Una vista previa pública | Pestaña Actions → `preview` → Run workflow (solo si está en `main`) |
| El manual de usuario en PDF y HTML | Pestaña Actions → `manual` → Run workflow (solo si está en `main`) |
| La web de diagramas en un fichero | Pestaña Actions → `diagrams` → Run workflow (solo si está en `main`) |
| Publicar otra vez el manual y los diagramas en la web | Pestaña Actions → `pages` → Run workflow, en `main` |
| Enviar las dependencias a GitHub | Pestaña Actions → `dependency-submission` → Run workflow, en `main` |
| Una Release en borrador | `git tag v3.5.2` sobre `main` y `git push origin v3.5.2` |
| Borrar la vista previa | En la web: Releases → Delete, y luego Tags → Delete tag |

## Estado (31-12-2026)

- `ci.yml`: probado en `develop` y en pull requests de Dependabot. Detectó la subida de Kotlin y Compose que no compila.
- `installers.yml`: probado en Linux, Windows, macOS y Android. El APK está probado en el móvil.
- `preview.yml`: probado, con descarga sin sesión y sumas correctas.
- `release.yml`: probado con una etiqueta que no es la versión (falla en `check`) y con `v3.5.2`, en verde. El autor publicó la Release «AMA 3.5.2» el 28-12-2026.
- `manual.yml`: probado en `develop`, en verde. El artifact lleva el PDF y el HTML.
- `pages.yml`: probado en `main`, en verde, con el manual y los diagramas. El manual publicado es igual al generado en local. En el PDF solo cambian las fechas de creación.
- `diagrams.yml`: probado en `develop` y desde `pages.yml`, en verde. La web publicada tiene las 27 vistas y no carga nada de fuera.
- El manual en `preview.yml`: probado. La vista previa del 29-12-2026 lo lleva.
- El manual y el APK firmado en `release.yml`: **sin ejecutar todavía en GitHub.** Se comprueban en la próxima Release.
- `dependency-submission.yml`: probado en `main`, en verde. Las alertas aparecen en GitHub.
- Último JDK 25: probado con `installers.yml` el 30-12-2026, en verde. Windows usó el JDK 25.0.5.1. El autor probó el MSI en Windows y el APK en el móvil.
- CodeQL: primera ejecución en `main`, en verde y sin alertas.
