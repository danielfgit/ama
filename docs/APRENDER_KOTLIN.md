# AMA — Guía de aprendizaje: Kotlin y Android

Notas para aprender con este proyecto. Cada punto enseña un concepto con código real del repositorio.
Orden de lectura: Kotlin en `core` (sección 1), Gradle (sección 2), Compose y Android (secciones 3 y 4).

## 1. Kotlin en `core`

### `data class`
`Square` es una `data class`. Kotlin genera solo `equals`, `hashCode`, `toString` y `copy` a partir de las propiedades del constructor.
```kotlin
data class Square(val col: Int, val row: Int)
```
`Square(0, 0) == Square(0, 0)` es `true`. En Java habría que escribirlo a mano.
Aquí se redefine `toString` para que imprima `a1`.

### `val` y `var`
- `val`: no se puede reasignar. Es lo habitual.
- `var`: se puede reasignar. Se usa poco. En `Board.slideRays` hay dos: `var col` y `var row`, que avanzan casilla a casilla.

### `init` y `require`
```kotlin
init { require(col in 0 until SIZE && row in 0 until SIZE) { "..." } }
```
- `init` se ejecuta al crear el objeto.
- `require(condición) { mensaje }` lanza `IllegalArgumentException` si la condición es falsa.
- `0 until 3` es el rango `0, 1, 2`. `col in rango` comprueba pertenencia.
- Así es imposible tener un `Square` fuera del tablero.

### `companion object`
Es el equivalente de los miembros `static` de Java. `Square.parse("a1")` y `Square.ALL` viven ahí.
`const val SIZE = 3` es una constante en tiempo de compilación.

### `enum class` con propiedades
```kotlin
enum class PieceType(val letter: Char, val maxPerGame: Int) { KING('R', 1), ... }
```
Cada valor del enum lleva datos propios. `PieceType.entries` devuelve la lista de valores.

### `when` como expresión
```kotlin
return when (type) {  // en Board.raysFor
    PieceType.KING -> jumpRays(from, ALL_DIRECTIONS)
    ...
}
```
`when` devuelve un valor. Con un `enum`, el compilador obliga a cubrir todos los casos. Si se añade el peón, el código no compila hasta tratarlo. Eso es una ventaja.

### Nulabilidad
`PieceType?` significa "un `PieceType` o `null`". El compilador no deja usarlo sin comprobar. `Board.pieceAt` devuelve `null` si la casilla está vacía.
- `entries.firstOrNull { ... } ?: throw ...` (en `PieceType.fromLetter`): el operador `?:` (Elvis) da un valor alternativo si el resultado es `null`. Aquí la alternativa es lanzar un error.
- `pieceAtIndex(i)?.let { ... }`: `?.` ejecuta el bloque solo si el valor no es `null`.
- `mapNotNull { ... }`: transforma y descarta los `null`. `Board.jumpRays` lo usa con `indexOrNull`.
- `while (step != null)` (en `Solver.path`): tras la comprobación, Kotlin sabe que `step` no es `null` y deja usar `step.second` (smart cast).

### Colecciones inmutables
- `Map<Square, PieceType>` y `Set<Square>` son de solo lectura. Quien los recibe no puede cambiarlos.
- `Board.occupied` devuelve una copia del mapa, así que cambiar la copia no cambia el tablero.
- `buildMap { put(...) }` construye un mapa con un bloque (en `Board.pieceCounts`).
- `to` crea un `Pair`: `1 to 0` es `Pair(1, 0)`. Las direcciones del tablero son listas de pares: `listOf(1 to 0, -1 to 0, ...)`.
- `Pair` se desestructura: `directions.map { (dc, dr) -> ... }`.

### Inmutabilidad
`Board.move` no cambia el tablero. Devuelve otro con un nuevo `Long` compacto. Ventajas: se puede guardar el estado anterior (deshacer), el BFS guarda todos los tableros vistos y no hay efectos ocultos.

### Constructor privado y funciones de fábrica
```kotlin
class Board private constructor(private val code: Int)
companion object { fun parse(text: String): Board; fun of(pieces: Map<Square, PieceType>): Board }
```
Nadie crea un `Board` con `Board(...)`. Se usa `parse` o `of`. Así se controla cómo nacen los objetos.

### Backticks en nombres de test
```kotlin
@Test fun `GUIA 3 knight jumps over pieces`() { ... }
```
Kotlin permite nombres con espacios entre acentos graves. Sirven para tests legibles.

### Funciones de extensión de la biblioteca estándar
`map`, `filter`, `mapNotNull`, `toSet`, `joinToString`, `sortedWith(compareBy(...))`. Se encadenan sin bucles.

## 2. Gradle y el catálogo de versiones
- `settings.gradle.kts`: lista los módulos (`include(":core")`).
- `build.gradle.kts` de cada módulo: plugins y dependencias.
- `gradle/libs.versions.toml`: todas las versiones en un sitio. Se usan como `libs.kotlin.test` o `alias(libs.plugins.kotlinJvm)`.
- `./gradlew :core:test`: ejecuta la tarea `test` del módulo `core`. Los dos puntos separan módulo y tarea.
- `jvmTarget = 17`: versión del bytecode. Gradle corre con JDK 25 pero el bytecode va a 17, porque Android no carga más. Lo fija el plugin `ama.jvm17` de `build-logic/`. Los módulos lo aplican con `id("ama.jvm17")`.
- Un módulo JVM puro (`core`) usa el plugin `kotlinJvm`. Un módulo multiplataforma (`shared`) usa `kotlinMultiplatform`.

## 3. Kotlin Multiplatform en `shared`
Carpetas de `shared/src/`:

| Carpeta | Qué contiene |
|---|---|
| `commonMain` | Código para todas las plataformas. Aquí vive `App()`. |
| `androidMain` | Código solo para Android. |
| `jvmMain` | Código solo para escritorio (JVM). |
| `commonTest`, `jvmTest`, `androidHostTest` | Tests de cada tipo. |

### `expect` / `actual`
Ejemplo real de la plantilla:
```kotlin
// commonMain/Platform.kt
expect fun getPlatform(): Platform
// jvmMain/Platform.jvm.kt
actual fun getPlatform(): Platform = JVMPlatform()
```
`expect` declara "esto existe". Cada plataforma pone su `actual`. Se usará para guardar ficheros y compartir partidas (fase 7).

## 4. Android
- `MainActivity` hereda de `ComponentActivity`. Una `Activity` es una pantalla de Android.
- `onCreate` es el punto de entrada. `setContent { App() }` pone Compose dentro de la actividad.
- `enableEdgeToEdge()`: la app se dibuja bajo las barras del sistema. Android 15 lo exige. Hay que respetar los *insets* para que el tablero no quede tapado.
- `AndroidManifest.xml`: declara la actividad (`.MainActivity`), que es la que se lanza. El punto inicial significa "dentro del paquete de la app".
- `applicationId` (`app.zor.ama`): identifica la app en el móvil. Si cambia, Android la ve como otra app.
- `minSdk` / `targetSdk` / `compileSdk`:
  - `minSdk` 26: versión mínima de Android que puede instalarla.
  - `targetSdk` 35: versión para la que se probó el comportamiento (Android 15).
  - `compileSdk` 37: API contra la que se compila.
- `@Preview` permite ver un composable en Android Studio sin ejecutar la app.

### Filtros de intención: AMA aparece en «Abrir con»
Android no abre una app por su cuenta al recibir un mensaje. Una app aparece como destino cuando declara un `intent-filter` que coincide con lo que el usuario abre o comparte.
```xml
<!-- androidApp/src/main/AndroidManifest.xml -->
<intent-filter>
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />
    <data android:scheme="content" />
    <data android:mimeType="application/vnd.zor.ama+json" />
</intent-filter>
```
- `ACTION_VIEW` es «abrir»; `ACTION_SEND` es «compartir». AMA declara los dos.
- `content` y `application/vnd.zor.ama+json` limitan el filtro a partidas de AMA que otra app entrega como `content://`. WhatsApp usa esta vía al abrir un adjunto.
- Si el usuario elige AMA como predeterminada, Android la abre sin preguntar. Si AMA es la única app que coincide, también la abre sin preguntar, aunque no sea la predeterminada. Con varias apps que coinciden, muestra el selector. Así pasaba con `application/json` (defecto D7): AMA era la única que lo aceptaba.
- La `Uri` del fichero llega en `intent.data` (`VIEW`) o en `EXTRA_STREAM` (`SEND`). Ver `receivedFile` en `MainActivity.kt`.

**`launchMode="singleTask"` y `onNewIntent`.** Sin `singleTask`, cada «Abrir con» crearía otra copia de la actividad. Con `singleTask`, si AMA ya está abierta, Android llama a `onNewIntent(intent)` en la actividad existente. Ahí hay que llamar a `setIntent(intent)` y tratar el nuevo fichero. `onCreate` solo recibe el intent de la primera apertura.

**Probado:** el emulador no concede permiso sobre la `Uri` de otra app, así que «Abrir con» desde WhatsApp se prueba en un móvil real (el WP56, ver `docs/SEGUIMIENTO.md`).

### Extensión propia: por qué se filtra por tipo MIME
La partida se envía como `ama-partida.ama`. El contenido sigue siendo JSON.
- Un filtro de intención compara el tipo MIME y el URI. Nunca compara el nombre que ve el usuario.
- WhatsApp entrega URI como `content://com.whatsapp.provider.media/item/<id>`. El URI no lleva el nombre del fichero. Un `pathPattern=".*\.ama"` no coincide nunca.
- Por eso el filtro usa el tipo MIME. AMA recibe el tipo que WhatsApp guardó al enviar el fichero.
- `FileProvider.getType()` deduce el tipo de la extensión con `MimeTypeMap`. Android no conoce `.ama`, así que devuelve `application/octet-stream`. WhatsApp puede leer ese tipo y no el del intent.
- AMA declara su tipo propio (`application/vnd.zor.ama+json`, constante `GAME_MIME`) en dos sitios: en el intent `SEND` y en `GameFileProvider.getType()`.
- `FLAG_GRANT_READ_URI_PERMISSION` da una lectura temporal del fichero. No hace falta ningún permiso en el manifiesto.
- Comprobación: `adb logcat -s ActivityTaskManager` muestra el intent con `typ=`, y `adb shell cmd package query-activities --brief -a android.intent.action.VIEW -t <tipo> -d content://x/y` dice qué apps coinciden.
- Límite: si otra app entrega el `.ama` como `application/octet-stream`, AMA no sale como destino. Con WhatsApp no pasa (probado).

**Comprobar el origen del fichero (S1).** Una actividad exportada recibe URI de cualquier app. `isReadableSource` acepta solo `content://` de otra aplicación. Rechaza `file://` y la autoridad propia (`<applicationId>.files`). Sin esa comprobación, otra app podría mandar la ruta de un fichero privado de AMA y AMA lo leería con sus propios permisos.

## 5. Compose (la interfaz)
- Una pantalla es una función con `@Composable`. Describe **qué** se ve, no **cómo** cambiarlo.
- Cuando cambia el estado, Compose vuelve a ejecutar la función y actualiza la pantalla.
- El estado va en variables `remember { mutableStateOf(...) }`.
- Idea para la fase 6: la lógica de la partida vive en `GameSession` (`core`, bloque 4 del plan previo). Cada toque llama a `GameSession` y Compose redibuja con su estado. No hay reglas de juego en las funciones `@Composable`.
- En escritorio, `application { Window(...) { App() } }` abre la ventana (`desktopApp/main.kt`).

## 6. Tests
- `kotlin-test` da `@Test`, `assertEquals`, `assertFailsWith`, `assertNull`.
- JUnit es el motor que los ejecuta. Los informes quedan en `core/build/reports/tests/test/index.html`.
- Método usado: escribir el test primero, ver que falla y escribir el código mínimo que lo hace pasar.

## 7. Ejercicios
1. Añade un test `GUIA 3 king in a1 with all neighbours occupied has no moves`. Escríbelo antes de ejecutarlo y comprueba el resultado.
2. Añade un test: una dama sola en `b2` puede ir a las otras 8 casillas. Escríbelo antes de ejecutarlo.
3. Busca en `BoardTest` el test de ida y vuelta de `parse` y `toString`. Cambia el tablero de ejemplo y comprueba que sigue pasando.
4. En `Board.kt`, quita una rama del `when`. Lee el error del compilador.
5. Ejecuta `./gradlew :core:test` y abre el informe HTML de tests.

## 8. Enlaces
- [Kotlin: tour de Kotlin](https://kotlinlang.org/docs/kotlin-tour-welcome.html)
- [Compose Multiplatform](https://kotlinlang.org/docs/multiplatform/compose-multiplatform-getting-started.html)
- [Gradle: catálogo de versiones](https://docs.gradle.org/current/userguide/version_catalogs.html)
- [Android: fundamentos de apps](https://developer.android.com/guide/components/fundamentals)
