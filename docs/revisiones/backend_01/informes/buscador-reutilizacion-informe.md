# Informe final: Buscador de reutilización

Texto íntegro del último mensaje del agente, extraído de su transcripción.
Transcripción completa: `../../../../tmp/informes/buscador-reutilizacion-transcripcion.jsonl` (una línea JSON por evento). No está en git (`tmp/` se ignora).
El informe está en inglés, tal como lo escribió el agente. Fecha de la revisión: 18-11-2026.

---

Task: finish the REUSE (cleanup) finder angle and report all findings, what was verified, and what is clean. HEAD moved from `7b1c26a` to `edde310` while I was paused. Only `../../../../docs` and `.gitignore` changed, so every source and build line below is unchanged. `../REVISION-PREVIA-FASE-6.md` lists this angle as "Nada", so `already_recorded` points to its sections. I created, edited and deleted nothing, and I ran no Gradle and made no commits.

```json
[
  {
    "file": "shared/build.gradle.kts",
    "line": 11,
    "summary": "The jvmTarget 17 rule is copied into each module's build file instead of set once, and the shared jvm() target and desktopApp never got a copy, so they compile to the bytecode of the JDK that runs Gradle.",
    "failure_scenario": "Class files are major 69 (Java 25) in shared/jvm and desktopApp but 61 in core, androidApp and shared/android. Running the desktop app or :shared:jvmTest on a JRE older than 25 throws UnsupportedClassVersionError (TECNOLOGIA.md:46 says run was checked with JDK 21). PLAN-PREVIA Block 5 adds two more per-module copies (five in total), and the next module added in phase 6 or later can drift the same way. One rule at the root would cover every module: subprojects { tasks.withType<KotlinCompile>().configureEach { compilerOptions.jvmTarget.set(JvmTarget.JVM_17) } }.",
    "evidence": "shared/build.gradle.kts:11 `jvm()` has no compilerOptions; :17 `jvmTarget = JvmTarget.JVM_17` sits inside `android { }`. desktopApp/build.gradle.kts has no jvmTarget. core/build.gradle.kts:10 and androidApp/build.gradle.kts:10 set it. Class-file bytes 6-7 in build/: core Board.class=61, shared/android AppKt.class=61, shared/jvm AppKt.class=69, desktopApp MainKt.class=69. AGENTS.md:19 'All modules compile with an explicit `jvmTarget = 17`'.",
    "confidence": "high",
    "basis": "Drift: verified by reading and by an in-memory read of the class-file bytes (od). Root-rule fix: inferred; Gradle not run, and not tested against AGP built-in Kotlin.",
    "already_recorded": "Yes: REVISION-PREVIA sections 3 (row 1), 4, 6.1, 7.1 and PLAN-PREVIA Block 5. New here: one root rule instead of five copies."
  },
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/SaveFormat.kt",
    "line": 95,
    "summary": "The rule 'an undone move does not count' and the fold that applies a list of moves to a board are written separately in restore, in SavedGame.movesPerChallenge and in two tests; there is no Board.move(Move) or replay helper.",
    "failure_scenario": "PLAN-PREVIA Block 3 turns undo into its own history event and Block 4 adds GameSession (play, undo, hint, to SavedGame), so each place needs the same rule. If one is updated and another is not, totalMoves disagrees with the board that restore accepts, and a saved game reloads with another score or is rejected. The tests copy the fold again, so they can stay green by testing their own copy. Before Block 3, add Board.move(Move), Board.play(List<Move>) and one function that returns the counted moves of a history. Use them in restore, movesPerChallenge, GameSession and the tests.",
    "evidence": "SaveFormat.kt:95 `entries.filter { !it.undone }.fold(challenge.start) { board, entry -> board.move(entry.move.from, entry.move.to) }`; SavedGame.kt:21 `history.map { moves -> moves.count { !it.undone } }`; SolverTest.kt:17 `moves.fold(start) { current, move -> current.move(move.from, move.to) }`; SaveFormatTest.kt:22 `for (move in current) board = board.move(move.from, move.to)`. A grep finds exactly these three unwrap sites.",
    "confidence": "high",
    "basis": "Verified by reading and grep. The effect on Blocks 3 and 4 is inferred from PLAN-PREVIA-FASE-6.md.",
    "already_recorded": "Partly: REVISION-PREVIA section 2 row 3 (same fold three times, tests only). New: the production duplicate of the undone rule and the link to Blocks 3 and 4."
  },
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/GameGenerator.kt",
    "line": 25,
    "summary": "drawPieces re-implements the first draw of generate instead of being called by it, so the test that every piece set is reachable checks the copy, not the generator.",
    "failure_scenario": "If generate changes its draw (order, an extra draw, another sets list), drawPieces(seed) silently stops matching generate(seed).pieces and 'GUIA 5 the seed picks every piece set over many seeds' stays green. PLAN-PREVIA Block 2 removes both drawPieces and forcedPieces. That would remove the only cheap ways the tests reach every one of the 22 sets (generate with forced sets at GameGeneratorTest.kt:87, and a 2000-seed scan with drawPieces at :95). A full game costs about 10 ms, so scanning seeds with generate would be slow. Extract `drawPieces(random: SeededRandom)`, call it from generate, and let tests call it with SeededRandom(seed), instead of deleting it.",
    "evidence": "GameGenerator.kt:25 `internal fun drawPieces(seed: Long): List<PieceType> = pieceSets().let { it[SeededRandom(seed).nextInt(it.size)] }` vs :32-34 `val random = SeededRandom(seed)` / `val sets = pieceSets()` / `val drawn = sets[random.nextInt(sets.size)]`. Only call: GameGeneratorTest.kt:95. No test asserts drawPieces(s) == generate(s).pieces.",
    "confidence": "high",
    "basis": "Verified by reading and grep. The lost-coverage warning is inferred from the Block 2 text.",
    "already_recorded": "Duplicate itself: REVISION-PREVIA section 2 row 1 and PLAN Block 2. New: the coverage warning and the extraction shape."
  },
  {
    "file": "AGENTS.md",
    "line": 30,
    "summary": "AGENTS.md tells agents to put desktop code in `desktopMain`, but the shared module has `jvmMain` and no `desktopMain` source set.",
    "failure_scenario": "In phase 7 an agent that follows AGENTS.md creates shared/src/desktopMain with the desktop actual for file dialogs. No target is called desktop, so the folder is ignored and the jvm target fails with 'expected declaration has no actual'. APRENDER_KOTLIN.md:95 already says jvmMain, so the two documents disagree.",
    "evidence": "AGENTS.md:30 'goes in `androidMain`/`desktopMain` via `expect/actual`'. Source sets tracked under shared/src: androidHostTest androidMain commonMain commonTest jvmMain jvmTest. docs/APRENDER_KOTLIN.md:95 '| `jvmMain` | Código solo para escritorio (JVM). |'.",
    "confidence": "high",
    "basis": "Mismatch: verified by reading and git ls-files. The exact compiler outcome is inferred.",
    "already_recorded": "Yes: REVISION-PREVIA section 3 row 3 and PLAN Block 1."
  },
  {
    "file": "docs/TECNOLOGIA.md",
    "line": 25,
    "summary": "Versions pinned in gradle/libs.versions.toml and the wrapper are restated in AGENTS.md, TECNOLOGIA.md (two tables plus prose) and SEGUIMIENTO.md, and the copies already disagree.",
    "failure_scenario": "A version bump needs edits in up to four documents: TECNOLOGIA.md repeats Kotlin 2.4.21 on 9 lines and Gradle 9.9.1 on 7. Drift has already happened. Line 25 says AGP '9.5.x' (pinned 9.5.1). Line 153 still lists the AGP version as undecided. Line 77 says the Android SDK is pending, but it is installed and sdk.dir is set. Line 81 installs platforms;android-36 while compileSdk is 37. Line 134 says to use legalMoves in the BFS because it 'no copian', but legalMoves builds a new LinkedHashSet and line 135 says to use successors() instead. A reader who follows line 81 installs the wrong platform. Lines 61 and 154 (MSI and a real phone still unverified) are still true; I do not count them as stale.",
    "evidence": "TECNOLOGIA.md:25 `| Android Gradle Plugin (AGP) | **9.5.x** |`; :153 `- Versión exacta de AGP 9.5.x (la última parche...)`; :77 `**Android SDK (pendiente en Linux, hoy no hay `ANDROID_HOME` ni `adb`).**`; :81 `sdkmanager \"platforms;android-36\"`; libs.versions.toml:2 `agp = \"9.5.1\"`, :3 `android-compileSdk = \"37\"`; Board.kt:30 `val result = LinkedHashSet<Square>()`.",
    "confidence": "high",
    "basis": "Verified by reading and grep counts.",
    "already_recorded": "Yes: REVISION-PREVIA section 2 row 7, section 3 row 5 and PLAN Block 1 ('una sola tabla de versiones'). New: the line counts, and that lines 61 and 154 are not stale."
  },
  {
    "file": "docs/ARQUITECTURA.md",
    "line": 4,
    "summary": "ARQUITECTURA.md restates status, dependencies, timings and the test list from other sources, and six places are out of date.",
    "failure_scenario": "The document shows phase 4 as the last one (line 4) and phase 5 as still to do (lines 24, 46, 240). It says core has no dependencies (237) although core uses kotlinx-serialization. It says 0.4 s per game (220) while its own table at line 151 gives about 52 ms for 5 games. Its test list (225-228) omits NotationTest and SaveFormatTest. The next agent works from the wrong dependency policy and the wrong state.",
    "evidence": "ARQUITECTURA.md:4 `Estado: fase 4 hecha.`; :24 `Después: generador, notación, guardado.`; :46 `Generador, notación y guardado (fases 4 y 5) se decidirán cuando lleguen.`; :220 `unos 0,4 s por partida`; :237 `**Sin dependencias en `core`.**`; :240 `- Fase 5: guardado JSON y notación.`; core/build.gradle.kts:15 `implementation(libs.kotlinx.serializationJson)`.",
    "confidence": "high",
    "basis": "Verified by reading and grep.",
    "already_recorded": "Yes: REVISION-PREVIA section 1 (lines 4, 46, 220, 239-241) and section 3 row 6. New: line 24 and the test list at 225-228."
  },
  {
    "file": "core/src/test/kotlin/app/zor/ama/core/SolverTest.kt",
    "line": 19,
    "summary": "SolverTest.moves is a second, weaker parser of long notation although Move.parse exists, and SolverTest repeats the Move.toString assertion already in NotationTest.",
    "failure_scenario": "`val (from, to) = it.split('-')` ignores extra parts, so a typo such as \"a1-b3-c2\" in an expected list silently becomes a1-b3, while Move.parse rejects it. If the notation changes, the solver tests keep their own format and stop exercising the production parser. The test at SolverTest.kt:96-99 asserts the same \"a1-c2\" string as NotationTest.kt:12. Fix: `text.map(Move::parse)` and delete the duplicate test.",
    "evidence": "SolverTest.kt:19-20 `text.map { val (from, to) = it.split('-'); Move(sq(from), sq(to)) }` vs Move.kt:10 `require(text.length == 5 && text[2] == '-')`; SolverTest.kt:98 `assertEquals(\"a1-c2\", Move(sq(\"a1\"), sq(\"c2\")).toString())` vs NotationTest.kt:12 `assertEquals(\"a1-c2\", move.toString())`.",
    "confidence": "high",
    "basis": "Verified by reading. The ignored-extra-part behaviour was shown by an in-memory Python emulation of split and Kotlin destructuring semantics; Kotlin was not executed, so that part is inferred.",
    "already_recorded": "Partly: REVISION-PREVIA section 2 row 3 ('Un ayudante repite Move.parse'). New: malformed input is accepted, and the duplicate toString test."
  },
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/SaveFormat.kt",
    "line": 49,
    "summary": "decode parses the text twice (parseToJsonElement, then decodeFromString), and the IllegalArgumentException-to-SaveException translation is written as three separate try/catch blocks.",
    "failure_scenario": "Any input fix (BOM stripping, a size limit, trimming) must be added before both parses, or the two paths treat the same text differently. PLAN-PREVIA Block 3 wants restore to turn every error into SaveException; a fourth hand-written try/catch repeats the pattern. Decode the already parsed tree with json.decodeFromJsonElement(Dto.serializer(), element), and wrap the translations in one helper such as `inline fun <T> saveError(prefix: String, block: () -> T): T`. CPU cost is negligible (a save is under 2 KB); this is about one place to fix.",
    "evidence": "SaveFormat.kt:49 `val version = json.parseToJsonElement(text).jsonObject[\"formatVersion\"]?.jsonPrimitive?.intOrNull`; :53 `val dto = json.decodeFromString(Dto.serializer(), text)`; try blocks at :47 (catches :68 and :70), :80 (catch :82), :94 (catch :96).",
    "confidence": "high",
    "basis": "Verified by reading and grep. The Json.decodeFromJsonElement API is known to exist but was not compiled here.",
    "already_recorded": "Yes: REVISION-PREVIA section 2 row 2 (double parse) and section 6.1 (restore errors). New: decodeFromJsonElement and the single helper."
  },
  {
    "file": "shared/src/commonTest/kotlin/app/zor/ama/SharedCommonTest.kt",
    "line": 10,
    "summary": "Three identical template tests `assertEquals(3, 1 + 2)` sit in three source sets, shared/build.gradle.kts repeats dependencies, and five catalog libraries are used by no build file.",
    "failure_scenario": "The tests check nothing but are reported as 'shared: 2 tests, 0 fallos' (SEGUIMIENTO.md:201). TECNOLOGIA.md:149 says the Android test sets 'Hoy no tienen tests' and SEGUIMIENTO.md:202 says 'No hay tests ahí', but shared/src/androidHostTest/.../SharedLogicAndroidHostTest.kt exists. uiToolingPreview is declared in androidMain (:33) and commonMain (:42), and uiTooling twice for Android (:34, :59). In the catalog, junit, androidx-testExt-junit, androidx-espresso-core, androidx-core-ktx and androidx-appcompat are unused; SEGUIMIENTO.md:202 documents only the first three.",
    "evidence": "SharedCommonTest.kt:10, SharedLogicDesktopTest.kt:10 and SharedLogicAndroidHostTest.kt:10 all `assertEquals(3, 1 + 2)`. shared/build.gradle.kts:33 `implementation(libs.compose.uiToolingPreview)`, :34 `implementation(libs.compose.uiTooling)`, :42 `implementation(libs.compose.uiToolingPreview)`, :59 `androidRuntimeClasspath(libs.compose.uiTooling)`.",
    "confidence": "high",
    "basis": "Tests and repeated dependencies: verified by reading. Unused aliases: verified by an in-memory regex scan of the catalog against every tracked *.kts, plus a grep for plain `libs.junit`.",
    "already_recorded": "Partly: REVISION-PREVIA section 2 row 6 (leftovers, three `1 + 2` tests) and section 3 (Android tests claim). New: the exact unused aliases and the repeated dependency lines."
  },
  {
    "file": "docs/APRENDER_KOTLIN.md",
    "line": 18,
    "summary": "The guide promises 'código real del repositorio' but quotes code of the old map-based Board that no longer exists, and two exercises are already done or contradict an existing test.",
    "failure_scenario": "The author searches for Board.slides, jumps(from, KING_STEPS), `pieces[from] ?: return emptySet()` or `pieces - from + (to to type)` and finds nothing. Current names are slideRays, jumpRays and raysFor. Exercise 3 is already BoardTest.kt:223 'GUIA 9 parse and toString round trip'. Exercise 2 ('acepte minúsculas (ta1)') conflicts with BoardTest.kt:138 'GUIA 9 parse explains lowercase piece letter', which requires rejecting a lowercase piece letter.",
    "evidence": "APRENDER_KOTLIN.md:18 'En `Board.slides` hay un `var current`'; :42 `PieceType.KING -> jumps(from, KING_STEPS)`; :50 `pieces[from] ?: return emptySet()`; :52 `while (current != null && ...)`; :56 `pieces - from + (to to type)`; :134 'Cambia `Board.parse` para que acepte minúsculas'; :135 'Añade `Board.toString` al test de `parse`'.",
    "confidence": "high",
    "basis": "Verified by reading and grep.",
    "already_recorded": "Stale snippets: yes, REVISION-PREVIA section 3 row 8 and PLAN Block 1. New: line 52 and exercises 2 and 3."
  },
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/Board.kt",
    "line": 108,
    "summary": "The square-to-index mapping is written in six places, and SQUARES = Square.ALL.toList() works only because Square.ALL iterates row by row; the Set<Square> type hides that contract, which also decides the seed's shuffle.",
    "failure_scenario": "Someone reorders Square.ALL (for example column by column, to match Board.toString's order). index(square) still uses row * 3 + col, but SQUARES[i] now returns another square, so legalMoves, occupied and successorsWithMoves return wrong squares. GameGenerator.attempt then shuffles a different list, so every seed gives another game. Existing tests would catch it (KingMovesTest and the seed-1 golden test), so this is latent maintenance cost, not a bug today. Put the mapping in Square (an index property and Square.at(i)), or build SQUARES as List(CELLS) { Square(it % SIZE, it / SIZE) }. Square.kt:9 formats file and rank, and Notation.kt:16-17 derive them again.",
    "evidence": "Board.kt:108 `private val SQUARES: List<Square> = Square.ALL.toList()` with the comment at :107 'Square.ALL is built row by row, so the list index is row * 3 + col'; :129 `from % Square.SIZE`; :135-136 `from % Square.SIZE` / `from / Square.SIZE`; :138 `ray += row * Square.SIZE + col`; :146 and :148 `row * Square.SIZE + col`. Square.kt:14 `val ALL: Set<Square>`; GameGenerator.kt:45 `Square.ALL.toMutableList()`; Square.kt:9 `\"${'a' + col}${row + 1}\"`; Notation.kt:16-17 `\"${'a' + from.col}\"`, `\"${from.row + 1}\"`.",
    "confidence": "medium",
    "basis": "Duplication: verified by reading and grep. Impact: inferred.",
    "already_recorded": "No."
  },
  {
    "file": "desktopApp/build.gradle.kts",
    "line": 25,
    "summary": "The app version is declared separately for Android (versionCode 1, versionName \"1.0\") and for the MSI (packageVersion \"1.0.0\"), and the identifier app.zor.ama is repeated in four more places.",
    "failure_scenario": "In phase 8 the author ships an update and bumps only one of the version declarations. The APK and MSI then carry different versions. Windows Installer may not replace an install with the same ProductVersion (inferred, not tested). Define one appVersion in gradle.properties or the catalog and derive the three values. Confidence on impact is low; the duplication is real.",
    "evidence": "desktopApp/build.gradle.kts:25 `packageVersion = \"1.0.0\"`; androidApp/build.gradle.kts:30-31 `versionCode = 1` / `versionName = \"1.0\"`; app.zor.ama at androidApp/build.gradle.kts:23,27 and desktopApp/build.gradle.kts:20,24.",
    "confidence": "low",
    "basis": "Duplication: verified by reading. Consequence: inferred.",
    "already_recorded": "No (D only notes that packageVersion 1.0.0 is valid for MSI)."
  },
  {
    "file": "core/src/test/kotlin/app/zor/ama/core/BoardTest.kt",
    "line": 140,
    "summary": "Seven assertions hand-roll `assertTrue(\"x\" in e.message!!, e.message)` where kotlin.test.assertContains would give a built-in failure message, the statistics test re-implements groupingBy{}.eachCount() with Java Map.merge, and the same board literals are repeated.",
    "failure_scenario": "A failing message check reports only a boolean plus the message, and `!!` turns a missing message into an NPE instead of a test failure. The statistics test uses JVM-only merge and toSortedMap, while line 17 of the same file already uses groupingBy { it }.eachCount() (AGENTS.md prefers the Kotlin stdlib in core). 'Ta1 Ca2 Ab2 Db3 Rc1' appears 8 times in 5 files and 'Ta1 Tb1 Ac3 Aa3 Rb2' 4 times in 3 files, although SolverTest.kt:12-13 already names the first as exampleTarget. No behaviour change; maintenance only.",
    "evidence": "BoardTest.kt:140 `assertTrue(\"uppercase\" in e.message!!, e.message)`, also :146, :152, :153, :159; SaveFormatTest.kt:81 and :88; GameGeneratorTest.kt:17 `game.pieces.groupingBy { it }.eachCount()` vs :109 `perChallenge[c.number - 1].merge(c.minMoves, 1, Int::plus)`.",
    "confidence": "medium",
    "basis": "Verified by reading and grep counts. That assertContains(CharSequence, CharSequence) exists in kotlin-test 2.4.21 is inferred from API knowledge, not checked against the jar.",
    "already_recorded": "Partly: Map.merge in REVISION-PREVIA section 3 row 9 and section 5 row 122. New: assertContains and the repeated literals."
  },
  {
    "file": "tools/solver-check/README.md",
    "line": 17,
    "summary": "The Kotlin half of the independent solver check exists only as a manual recipe (write a temporary test, run it, delete it), so every re-check rebuilds the glue by hand.",
    "failure_scenario": "After changes to Board or Solver, repeating the 600-case comparison means rewriting the test and the output format from the README. D and E redid the check with their own in-memory Python ports instead. The comparison is not part of ./gradlew test, so nothing but hand-written positions guards the move rules (D 7.2 suggests a permanent exhaustive test).",
    "evidence": "README.md:17 '3. Crear un test temporal en `core/src/test/kotlin/app/zor/ama/core/` que:'; :21 'Después, borrarlo.'; brute_solver.py:8 `import sys` is never used.",
    "confidence": "low",
    "basis": "Verified by reading. The cost is inferred.",
    "already_recorded": "Partly: REVISION-PREVIA section 7.2 row 5 (permanent exhaustive test) and section 5 row 124 (brute_solver.py exit code, unused import)."
  }
]
```

**Verified vs inferred**
- **In-memory checks run:**
  - Class-file major versions read with `od` from the existing `../../../../build` output.
  - The direction tables in `Board.kt` compared with `brute_solver.py`, using regex and `exec` of four assignment lines.
  - Catalog aliases scanned against every tracked `*.kts`.
  - An emulation of Kotlin destructuring on `split('-')`.
- **Not run:** no Kotlin and no Gradle.
- **Inferred, not tested:**
  - The root-level `jvmTarget` rule works with AGP built-in Kotlin.
  - The `desktopMain` compiler error message.
  - `assertContains` exists for `CharSequence`.
  - Windows Installer behaviour for a repeated version.
- **Not reviewed:** ``, added after my first pass.

**Checked and found clean (reuse angle)**
- **Direction tables.**
  - `Board.kt` and `brute_solver.py` have the same rook, bishop and knight tables, in the same order.
  - The king's eight directions are the same set in a different order, which does not matter.
  - The duplication is intentional, because `brute_solver.py` was written independently (checked in memory).
- **BFS loops.** `Solver.solve` and `Solver.levels` are two loops but are cross-tested. `SolverTest` checks that levels agree with `solve`, `PerformanceTest` runs the real `levels`, and `../../../../tools/solver-check` compares them independently.
- **Move generation.** `legalMoves`, `successors` and `successorsWithMoves` all share `forEachMove` and `forEachSuccessor`, so move logic is written once.
- **Parsing.** `Move.parse` calls `Square.parse`. `Board.parse` calls `Square.parse` and `PieceType.fromLetter`.
- **Whitespace in `Board.parse`.**
  - The custom `isWhitespace` loop cannot be replaced by `Regex("\\s+")`. Java `\s` does not match a no-break space, and BoardTest.kt:131 relies on that case (inferred from JDK semantics).
- **`SeededRandom` and the hand-written Fisher-Yates shuffle.** These are intentional, per AGENTS.md. The stdlib `shuffle` needs `kotlin.random.Random`.
- **`Solver.kt` `ArrayDeque`.** It has no imports, so `removeFirst` is the Kotlin `ArrayDeque` member.
- **`maxOf(table.first, previous)..table.last` in `GameGeneratorTest`.** It is a deliberate oracle copy of GUIA §5. The tests use `GeneratorConfig.DEFAULT` instead of copying the table.
- **`SaveFormat` ranges.** The `"2-3"` encode and decode pair is symmetric. `Board.toString`/`parse` and `Move.toString`/`parse` each have a single definition.
- **Test helpers.** Tests build boards through `TestSupport.kt`. The only direct `Square.parse` calls are in `SquareTest`, which tests it.
- **Build files.**
  - SDK levels in `androidApp` and `shared` come only from the catalog.
  - `kotlin-test`, `kotlin-test-junit5` and the serialization plugin all use `version.ref = "kotlin"`.
  - One `junit-bom` pins JUnit.
  - No version literal is duplicated across `*.kts`.
- **`Board.of` and `pieceCounts()`.** Both count pieces by type, but `Board.of` runs before a `Board` exists and is off the BFS path. I left this alone.
- **`Move.toAlgebraic` legality check.** It repeats the one-line check in `Board.move`, but there are only two uses, so a helper is not worth it.
- **Performance figures.** The timings quoted in ARQUITECTURA.md, INFORME-TESTS.md and the `PerformanceTest` comment agree.
