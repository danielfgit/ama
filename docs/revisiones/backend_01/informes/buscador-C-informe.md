# Informe final: Buscador C (rastreo entre archivos)

Texto íntegro del último mensaje del agente, extraído de su transcripción.
Transcripción completa: `../../../../tmp/informes/buscador-C-transcripcion.jsonl` (una línea JSON por evento). No está en git (`tmp/` se ignora).
El informe está en inglés, tal como lo escribió el agente. Fecha de la revisión: 17-11-2026.

---

```json
[
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/SaveFormat.kt",
    "line": 85,
    "summary": "restore() passes the file's own ranges to GameGenerator.generate. That call can throw IllegalStateException instead of SaveException, or run for seconds, because GeneratorConfig has no upper bound or feasibility check.",
    "failure_scenario": "A valid save with \"ranges\":[\"50-60\" x7] decodes fine, and GeneratorConfig accepts it. generate() then runs 1000 attempts, each a full-depth Solver.levels BFS over a state space of about 15 levels. Candidates stay empty, and IllegalStateException('No game found for seed ... after 1000 attempts') escapes. A Phase 7 loader that only catches SaveException crashes. With \"1-2147483647\", `allowed.filter { it < levels.size }` iterates about 2^31 Ints per challenge and freezes the calling thread (the Android main thread in Phase 7) for many seconds. Every other bad-file path in decode/restore is converted to SaveException, so this is the one gap. It needs an edited or foreign save file to trigger.",
    "evidence": "SaveFormat.kt:85 `val game = GameGenerator.generate(saved.seed, config)`. Only the GeneratorConfig(...) call at lines 80-84 is wrapped in try/catch. GameGenerator.kt:41 `throw IllegalStateException(\"No game found for seed $seed after $MAX_ATTEMPTS attempts\")`. GameGenerator.kt:57 `val allowed = maxOf(table.first, previousMin)..table.last` and :60 `val candidates = allowed.filter { it < levels.size }`. GeneratorConfig.kt:7 `require(ranges.all { it.first >= 1 && !it.isEmpty() })`.",
    "confidence": "medium"
  },
  {
    "file": "core/build.gradle.kts",
    "line": 4,
    "summary": "`core` is a plain kotlin(\"jvm\") module, but Phase 6 plans for the commonMain Compose UI of the KMP module `shared` to depend on it. Common code cannot see a JVM-only module.",
    "failure_scenario": "Phase 6 adds implementation(project(\":core\")) to shared's commonMain.dependencies, where App() lives. Gradle may still resolve it: the KGP 2.4.21 KotlinMetadataCompatibility rule I read accepts java-api usages for kotlin-metadata consumers. Common code then likely gets 'Unresolved reference: Board/Game/Solver' in metadata or IDE analysis. The fallback of declaring it in jvmMain/androidMain forces expect/actual wrappers around the whole core API, which defeats one UI for three targets. Core uses only common-stdlib and kotlinx APIs, so making it kotlin(\"multiplatform\") with jvm() is cheap. AGENTS.md forbids changing the module structure without asking the user, so the decision belongs before Phase 6.",
    "evidence": "core/build.gradle.kts:4 `alias(libs.plugins.kotlinJvm)`. shared/build.gradle.kts:36 `commonMain.dependencies {`. docs/ARQUITECTURA.md:18 'Hoy `shared` aún no depende de `core`. Esa dependencia se añade en la fase 6.' docs/TECNOLOGIA.md:107 'Decidido: módulo JVM puro'.",
    "confidence": "low (consequence not run; confirm with a spike: add the dependency to commonMain, reference app.zor.ama.core.Board in App.kt, run ./gradlew :shared:compileKotlinJvm :shared:compileCommonMainKotlinMetadata)"
  },
  {
    "file": "AGENTS.md",
    "line": 39,
    "summary": "The documented way to run all tests (`./gradlew test`) never runs any `shared` test. The KMP module has jvmTest, AGP's testAndroid and allTests/check, but no `test` task. The Android host test has not run in any logged build.",
    "failure_scenario": "In Phase 6 an agent adds state/UI-logic tests under shared/src/commonTest or jvmTest, runs `./gradlew test` as instructed, and reports the output. Only :core:test executes (desktopApp and androidApp test tasks are NO-SOURCE), the build is green, and the shared tests never ran. That breaks the rule 'never claim something works without running it'. shared/src/androidHostTest/.../SharedLogicAndroidHostTest.kt (JUnit 4, withHostTest) has never been executed either, so its configuration is unverified.",
    "evidence": "AGENTS.md:39 'then run `./gradlew test` and report the real output'. docs/TECNOLOGIA.md:101 '`./gradlew test`'. shared/build.gradle.kts:63 `tasks.withType<Test>().matching { it.name == \"jvmTest\" }`. Task lines in tmp/*.log show only `:core:test` and `:shared:jvmTest` were ever requested; none ran test, check, allTests or testAndroid. AGP 9.5.1 KmpAndroidGlobalTaskNamesImpl names the host-test aggregate appendCapitalized(\"test\",\"android\"), i.e. testAndroid.",
    "confidence": "medium (derived from plugin bytecode and logs; Gradle not run here; confirm with `./gradlew test --dry-run | grep shared`)"
  },
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/SaveFormat.kt",
    "line": 99,
    "summary": "The save stores seed and ranges but no generator version. formatVersion covers only the JSON layout, and restore validates only the current challenge's start board, so a changed generator can silently resume with a different Reto.",
    "failure_scenario": "The game of a seed depends on pieceSets() order, PieceType order, Board ray/successor order, SeededRandom usage and attempt() logic. The first board is drawn before any BFS, so it does not depend on successor order. A save inside challenge 1 (history [[...]], board = start1) therefore restores cleanly after a generator change. In an in-memory port of the generator (the port that reproduced the golden seed-1 game), swapping the order of two direction pairs left the first board identical in 197 of 200 seeds but changed Reto 1's target in 81 of 200. restore compares only `reached != expected` with expected = saved.board for the current challenge, so the player resumes with another target. Mejora 7 (shared seeds, comparing times) would silently compare different games. For later challenges the player gets the confusing 'moves ... do not lead to ...'. docs/SEGUIMIENTO.md:149 already asked for 'guardar la configuración del generador o una versión', and only the ranges were done.",
    "evidence": "SaveFormat.kt:99 `val expected = if (index < current - 1) challenge.target else saved.board`. SaveFormat.kt:100 `if (reached != expected) throw SaveException(...)`. SaveFormat.kt:18 `const val VERSION = 1`. docs/SEGUIMIENTO.md:149.",
    "confidence": "medium (mechanism and numbers from the in-memory port; it matters only when generator code changes later)"
  },
  {
    "file": "shared/build.gradle.kts",
    "line": 11,
    "summary": "The jvm() target of `shared` and the whole `desktopApp` module never set jvmTarget, so they compile to the Gradle JDK's bytecode (major 69 = Java 25). This contradicts 'All modules compile with an explicit jvmTarget = 17'.",
    "failure_scenario": "The compiled outputs show shared/build/classes/kotlin/jvm/main/app/zor/ama/AppKt.class and desktopApp/build/classes/kotlin/main/app/zor/ama/MainKt.class at major 69. core and shared's android classes are major 61. The desktop and common-jvm bytecode level now follows whichever JDK runs Gradle (65 under JDK 21, 69 under JDK 25), so the lowest-common-level policy is not enforced on the desktop side. Nothing breaks today. It does mean the packaged desktop code is not what the docs say, and the same sources compile differently per machine.",
    "evidence": "shared/build.gradle.kts:11 `jvm()`. The only jvmTarget in that file is at :17, inside `android { compilerOptions {`. desktopApp/build.gradle.kts has no kotlin {} block. AGENTS.md:19 'All modules compile with an explicit `jvmTarget = 17`.' docs/TECNOLOGIA.md:73 repeats it. Class major versions read with od/javap: 69, 69, 61, 61.",
    "confidence": "high"
  },
  {
    "file": "docs/GUIA.md",
    "line": 75,
    "summary": "The rules document still says a save contains the total, but SaveFormat deliberately omits it (derived SavedGame.totalMoves). The code diverged without changing GUIA first, against 'The rules document wins over the code. Change the document first'.",
    "failure_scenario": "Someone building Phase 7 from GUIA adds a stored total that can disagree with the history, which is exactly what the derived design avoids. Or they treat the shipped format as non-compliant. SEGUIMIENTO records the divergence instead of fixing the rules document. GUIA section 8 also says nothing about the parts of the file that exist: the stored ranges, formatVersion, and the '~' marker for undone moves.",
    "evidence": "docs/GUIA.md:75 '- Una partida guardada contiene: semilla, reto actual, tablero de juego, movimientos por reto, tiempos y total.' core/.../SavedGame.kt:24 `val totalMoves: Int get() = movesPerChallenge.sum()`. docs/SEGUIMIENTO.md:171 'Diverge de la letra de `GUIA.md` apartado 8'. The uncommitted working-tree edit to GUIA.md only adds improvements 10-14 and does not touch this line.",
    "confidence": "high"
  },
  {
    "file": "docs/ARQUITECTURA.md",
    "line": 4,
    "summary": "Architecture and technology docs still describe the project as of phase 4 and cite code or states that no longer exist.",
    "failure_scenario": "ARQUITECTURA.md:4 says 'Estado: fase 4 hecha. Solo existe `core` con reglas, solver y generador', yet SaveFormat, Notation and the compact Board exist. :24 says 'Después: generador, notación, guardado'. :46 says 'se decidirán cuando lleguen'. :220 says 'unos 0,4 s por partida' (about 10 ms after phase 5b). :239-240 lists 'Fase 5: guardado JSON y notación' as missing. APRENDER_KOTLIN.md:18, :42 and :56 cite `Board.slides`, `jumps(from, KING_STEPS)` and `pieces - from + (to to type)`, which grep does not find in core. TECNOLOGIA.md:77 and :81 say the Android SDK is pending and install android-36, while platforms;android-37.0 is installed and compileSdk is 37. TECNOLOGIA.md:152-154 'Pendiente de decidir' lists items already decided. TECNOLOGIA.md:149 and SEGUIMIENTO.md:202 say Android tests have none, but shared/src/androidHostTest/.../SharedLogicAndroidHostTest.kt has one. A reader or agent starting Phase 6 gets a wrong picture of the project.",
    "evidence": "Quoted lines above. `grep -rnE 'slides|jumps\\(|KING_STEPS|pieces - from' core/src` finds only test names containing the word 'slides'.",
    "confidence": "high"
  },
  {
    "file": "core/build.gradle.kts",
    "line": 10,
    "summary": "Modules compile against the JDK 25 API surface with only jvmTarget = 17 and no -Xjdk-release=17. JDK 21+ APIs compile fine but crash on Android below API 35 (minSdk is 26).",
    "failure_scenario": "Phase 6/7 code calls mutableList.removeFirst(), removeLast(), getFirst() or reversed() on a List type. With JDK 25 on the compile classpath, Kotlin binds these to the JDK 21 SequencedCollection members (invokeinterface java/util/List.removeFirst) instead of Kotlin's own, and the app throws NoSuchMethodError on Android 8-14 (and on any JDK 17 runtime). All JVM tests on this machine still pass. `Solver.kt:27` already uses the idiom. It is safe today only because `queue` is a kotlin.collections.ArrayDeque (javap shows kotlin/collections/ArrayDeque.removeFirst). Nothing guards the next occurrence. AGENTS.md guards the class-file version only, not the API level. No present instance: I listed every JDK method referenced by core's bytecode and found only Java 8-era APIs.",
    "evidence": "core/build.gradle.kts:10 `jvmTarget = JvmTarget.JVM_17`. grep for 'jdk-release' or 'Xjdk' over *.kts, *.properties and *.toml finds nothing. Solver.kt:27 `val current = queue.removeFirst()`.",
    "confidence": "low"
  }
]
```
