# Informe final: Buscador A (línea a línea)

Texto íntegro del último mensaje del agente, extraído de su transcripción.
Transcripción completa: `../../../../tmp/informes/buscador-A-transcripcion.jsonl` (una línea JSON por evento). No está en git (`tmp/` se ignora).
El informe está en inglés, tal como lo escribió el agente. Fecha de la revisión: 17-11-2026.

---

```json
[
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/GameGenerator.kt",
    "line": 51,
    "summary": "The first Juego can put a knight on b2, where it can never move, and that also freezes any corner bishop, so 1 to 3 pieces stay immobile through all 7 challenges.",
    "failure_scenario": "Seed 42 is the seed of SaveFormatTest (SaveFormatTest.kt:10). Its first Juego is `Tb1 Cb2 Cb3 Dc2 Ac3`. The knight on b2 and the bishop on c3 never move, because c3's only diagonal passes through b2. All 7 challenges keep `Cb2` and `Ac3`, and the whole game has only 210 reachable boards. A parent who taps the knight only gets the illegal-move notice (GUIA 6) and plays what is really a 3-piece puzzle. Seed 39 is similar (`Aa1 Ra2 Cb2 Tb3 Cc3`: knight b2 and bishop a1 frozen). Port statistics over 3000 accepted games: 412 (13.7%) have at least one immobile piece, 185 (6.2%) have two or more, and 9 have three. All 198 failed generator attempts seen in 20000 seeds also have a knight on b2. GUIA does not say this is intended. Any later fix changes the game of every seed, so the author should decide before saves exist (AGENTS.md: do not change rules without asking). Options: re-draw the first board when a knight lands on b2, or state in GUIA 5 that it is allowed.",
    "evidence": "GameGenerator.kt:51 `var current = Board.of(pieces.indices.associate { squares[it] to pieces[it] })` has no exclusion for a KNIGHT on b2. KnightMovesTest.kt:19 `assertEquals(emptySet(), board(\"Cb2\").legalMoves(sq(\"b2\")))`. tmp/games-dump.txt, seed 42: all 7 lines contain `Cb2` and `Ac3`.",
    "verified_by_reading": "A knight on b2 has no moves (KnightMovesTest.kt:17-19, SolverTest.kt:78-79). There are no captures (GUIA 3). Line 51 has no check. The Kotlin-recorded game for seed 42 (tmp/games-dump.txt) keeps Cb2 and Ac3 in every challenge.",
    "inferred": "The percentages and the 210 reachable boards come from my in-memory Python port of the generator. The port reproduces all 60 recorded games (480 lines, 0 differences), but the 3000-seed counts were not run in Kotlin. That a corner bishop is frozen follows from the ray rules in Board.kt.",
    "confidence": "medium"
  },
  {
    "file": "core/src/test/kotlin/app/zor/ama/core/GameGeneratorTest.kt",
    "line": 116,
    "summary": "No test runs the generator's retry loop or its give-up exception, because the fixture seeds 1..60 all succeed on the first attempt.",
    "failure_scenario": "GameGenerator.kt:37 (`repeat(MAX_ATTEMPTS)`), :63 (`return null` when no level has an unused board) and :41 (the IllegalStateException) are never executed by any test. In the port, seeds 69, 76, 154, 220 and 258 need a second attempt, and about 1% of games do (192 of 20000 seeds). A change to how a retry uses the RNG, for example reseeding, reshuffling or drawing in another order, would silently change the game of those seeds. It would also change every saved game that is regenerated from them. All 98 tests would stay green, because the only golden game is seed 1. Fix: add a golden for a retry seed such as 69, and a test that an impossible config throws.",
    "evidence": "GameGeneratorTest.kt:116 `val GAMES: Map<Long, Game> by lazy { (1L..60L).associateWith { GameGenerator.generate(it) } }`. grep over core/src/test for `attempt|MAX_ATTEMPTS|IllegalStateException` finds nothing. tmp/probe-generator.txt: `attempts per seed (1..60): {1=60}`.",
    "verified_by_reading": "No test references the retry or the exception. The fixture covers only seeds 1..60. The Kotlin probe output says every one of those seeds needs 1 attempt.",
    "inferred": "That seeds 69, 76, 154, 220 and 258 need 2 attempts, and the 1% rate, come from the Python port. The port is faithful on seeds 1..60 but was not run in Kotlin for these seeds.",
    "confidence": "medium"
  },
  {
    "file": "core/src/test/kotlin/app/zor/ama/core/BoardTest.kt",
    "line": 196,
    "summary": "No test pins the king's move order, although that order decides the generated game of every seed whose piece set contains a king (34 of the 60 recorded seeds).",
    "failure_scenario": "Board.kt:121 reads `PieceType.KING -> jumpRays(from, ALL_DIRECTIONS)`. The order test (BoardTest.kt:196-208) covers only a rook, a one-move knight and the queen. KingMovesTest compares unordered sets. The only golden game, seed 1, has set DTACC, which has no king. The SolverTest example contains a king move (b1-c1) but is not sensitive to the order. In the port, reversing the king's directions changes the game of 34 of 60 seeds, and putting diagonals first changes 33. Both changes leave seed 1's golden and the SolverTest example path equal. Reversing the knight's steps does change seed 1, so knights are pinned. The king and queen shared one direction list only since commit 7aeb406. A refactor that gives the king its own list would silently change over half of the games and break regeneration of saved games, with the suite green. TECNOLOGIA.md:137 warns about exactly this risk. Fix: add a golden game for a king set (for example seed 3, RDTAC) or an ordered assertion for a king.",
    "evidence": "Board.kt:112 `ALL_DIRECTIONS = ORTHOGONAL + DIAGONAL`, :121 king and :125 queen both use it. BoardTest.kt:204-207 pins the order only for `Db2`.",
    "verified_by_reading": "The assertions in BoardTest.kt:196-208, KingMovesTest, GameGeneratorTest (golden = seed 1, set DTACC) and SolverTest. 34 of the 60 recorded seeds in tmp/games-dump.txt contain a king.",
    "inferred": "The effect of reordering comes from the Python port (validated on 60 recorded games). I did not edit Board.kt or run Kotlin.",
    "confidence": "medium"
  },
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/GameGenerator.kt",
    "line": 60,
    "summary": "The draw skips levels with no unused board, so GUIA 5's 'cada valor sale con la misma probabilidad' and the exposed allowedRange are not literally true.",
    "failure_scenario": "In the port over seeds 1..2000, 175 of 14000 challenges (1.25%, in 132 games) list values in allowedRange that can never be drawn. For example, seed 57 challenge 7 has allowedRange 7..9 but only 7 is possible. Seed 15 challenge 7 has 7..9 but only 7 and 8. The debug mode of GUIA 6 would show impossible minimums, and the other values get a probability above 1/size. GUIA.md:39 and :48 (range 'nunca queda vacío') say nothing about skipping empty levels or retrying; only ARQUITECTURA.md:218-219 does. AGENTS.md says the rules document wins. Fix: document the rule in GUIA 5, or narrow allowedRange to the drawable values.",
    "evidence": "GameGenerator.kt:60-65 `val candidates = allowed.filter { it < levels.size }.associateWith { d -> levels[d].filter { it !in used } }.filterValues { it.isNotEmpty() }` then `random.nextInt(minimums.size)`. Game.kt:5 documents allowedRange as 'the range the minimum could take'. GUIA.md:39.",
    "verified_by_reading": "The code, the KDoc and the GUIA text.",
    "inferred": "The counts and examples come from the Python port, not from Kotlin.",
    "confidence": "low"
  },
  {
    "file": "core/src/test/kotlin/app/zor/ama/core/BoardTest.kt",
    "line": 70,
    "summary": "Some tests do not check what their GUIA-citing names or comments claim, so those rules could regress unnoticed.",
    "failure_scenario": "BoardTest.kt:70 'GUIA 3 player can move any piece in any order, no turns' only moves the same rook twice (a1-a2, a2-a3), never two different pieces. GameGeneratorTest.kt:107 'statistics for the difficulty table (GUIA 11)' has no assertion, so it cannot fail. It also uses Java-only APIs (`MutableMap.merge`, `toSortedMap`) that AGENTS.md asks core to avoid. BlockingTest.kt:9 says 'Ra2 blocks the column', but a2 holds a knight (`Ca2`). The uniform minimum draw of GUIA 5 has no test either. AGENTS.md requires a core test per GUIA rule, so these give false assurance.",
    "evidence": "BoardTest.kt:72 `val b2 = b.move(sq(\"a1\"), sq(\"a2\")).move(sq(\"a2\"), sq(\"a3\"))`. GameGeneratorTest.kt:109-110 `.merge(c.minMoves, 1, Int::plus)` and `${m.toSortedMap()}`. BlockingTest.kt:9-10 comment 'Ra2' versus `board(\"Ta1 Rb1 Ca2\")`.",
    "verified_by_reading": "All of it, by reading the test files.",
    "inferred": "Nothing.",
    "confidence": "medium"
  },
  {
    "file": "core/build.gradle.kts",
    "line": 4,
    "summary": "core is a plain kotlin(\"jvm\") module, but the plan has the Compose UI in shared (commonMain) use it from phase 6; a KMP common source set normally cannot depend on a JVM-only Gradle project.",
    "failure_scenario": "In phase 6, `commonMain.dependencies { implementation(project(\":core\")) }` (shared/build.gradle.kts:36-45) may fail to resolve for the common metadata compilation (no matching variant of project :core). Alternatively it compiles for jvm and android, but code in commonMain that mentions Board or Game shows unresolved references. Workarounds are to make core a KMP module with a jvm() target, or to put the UI in an intermediate jvm+android source set. The docs plan the dependency (ARQUITECTURA.md:8-18, TECNOLOGIA.md:107-114) but nobody has tested it. Recommendation: spend a few minutes before phase 6 adding the dependency and referencing Board from App.kt.",
    "evidence": "core/build.gradle.kts:4 `alias(libs.plugins.kotlinJvm)`. shared/build.gradle.kts:11-12 `jvm()` and `android {`. App.kt is in commonMain. grep finds no `project(\":core\")` in any build file.",
    "verified_by_reading": "The plugin types, the targets and source sets, and that shared does not depend on core yet.",
    "inferred": "The Gradle/KMP behaviour comes from my knowledge of KMP dependency rules, not from a build. I did not run Gradle (read-only), and I am not sure whether KGP tolerates this when the only targets are JVM and Android.",
    "confidence": "low"
  },
  {
    "file": "tools/solver-check/brute_solver.py",
    "line": 159,
    "summary": "A failing self-check of the independent solver is only printed; the script still writes its results and exits 0, and `sys` is imported but never used.",
    "failure_scenario": "If a movement self-check fails (for example after editing targets()), main() prints `FAIL ...` and goes on to write tmp/verify/brute.txt. The process exits with code 0, so any wrapper or the README procedure (step 5, diff against the BFS output) can accept results from a solver that failed its own checks. README.md:8 advertises '12 autocomprobaciones'. Fix: `sys.exit(1)` when any check fails (the unused import suggests that was the intent).",
    "evidence": "brute_solver.py:8 `import sys` (no `sys.` anywhere in the file). :159-161 `checks = self_checks()` / `for name, ok in checks:` / `print((\"PASS \" if ok else \"FAIL \") + name)` followed by the case loop without any exit.",
    "verified_by_reading": "The whole control flow of main().",
    "inferred": "Nothing.",
    "confidence": "medium"
  },
  {
    "file": "core/src/main/kotlin/app/zor/ama/core/GeneratorConfig.kt",
    "line": 7,
    "summary": "The ranges check reports 'must start at 1 or more' also for an empty range such as 5..4, which names the wrong problem.",
    "failure_scenario": "A save with ranges [\"5-4\"] decodes fine (SaveFormat.decode builds 5..4). restore() then raises SaveException 'The save has invalid challenge ranges: Every range must start at 1 or more: [5..4]', although 5 is at least 1. The developer or user looks for the wrong fault. GameGeneratorTest.kt:100-104 does not test an empty range, so the message and condition are unchecked. Fix: check `it.first >= 1` and `!it.isEmpty()` in two require calls with separate messages.",
    "evidence": "GeneratorConfig.kt:7 `require(ranges.all { it.first >= 1 && !it.isEmpty() }) { \"Every range must start at 1 or more: $ranges\" }`.",
    "verified_by_reading": "The condition, the message and the tests.",
    "inferred": "The end-to-end text for a decoded save follows from reading SaveFormat.decode and restore. I did not run it.",
    "confidence": "high (low severity)"
  },
  {
    "file": "shared/build.gradle.kts",
    "line": 34,
    "summary": "`implementation(libs.compose.uiTooling)` in androidMain puts the debug-only Compose tooling into release builds, although androidApp already uses debugImplementation and shared has androidRuntimeClasspath for previews.",
    "failure_scenario": "The phase 8 release APK would contain ui-tooling (extra size, and its manifest declares an exported PreviewActivity), which an elderly-user app does not need. Dropping line 34 keeps previews working through line 59 (`androidRuntimeClasspath(libs.compose.uiTooling)`) and androidApp/build.gradle.kts:19 (`debugImplementation`).",
    "evidence": "shared/build.gradle.kts:32-35 `androidMain.dependencies { implementation(libs.compose.uiToolingPreview); implementation(libs.compose.uiTooling) }`; :58-60 `dependencies { androidRuntimeClasspath(libs.compose.uiTooling) }`.",
    "verified_by_reading": "The three declarations of the artifact.",
    "inferred": "That a release APK would include it and the PreviewActivity manifest entry comes from AndroidX packaging rules. No release APK has been built, so I could not check it.",
    "confidence": "low"
  }
]
```
