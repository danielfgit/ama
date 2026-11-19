# Informe final: Buscador de eficiencia

Texto íntegro del último mensaje del agente, extraído de su transcripción.
Transcripción completa: `../../../../tmp/informes/buscador-eficiencia-transcripcion.jsonl` (una línea JSON por evento). No está en git (`tmp/` se ignora).
El informe está en inglés, tal como lo escribió el agente. Fecha de la revisión: 18-11-2026.

---

# Efficiency angle: final report

I changed no files, ran no Gradle and no Kotlin. Basis tags:
- **[read]**: checked by reading code, files, logs or class-file bytes.
- **[mem]**: checked with the in-memory Python port. It reproduces the seed-1 golden game exactly.
- **[inferred]**: reasoning only, not run.

All timings are derived from PerformanceTest's own numbers: 12,930 states in 9-13 ms, so about 0.7-1.0 µs per board. I measured nothing on a phone.

**Correction to my earlier JSON:** the `allowed.filter` finding cited line 58. The right line is 60.

## Findings (ranked)

**1. `core/src/main/kotlin/app/zor/ama/core/SaveFormat.kt:85` (medium)**
- **Summary:** `restore()` runs the whole seeded generator on untrusted save fields before its cheap checks. `GeneratorConfig` has no size limit.
- **Scenario:**
  - A save with 10,000 ranges of `1-9` passes `GeneratorConfig`.
  - One failed attempt expands 6.2 to 26.7 million boards [mem]. That is about 5-25 s on the PC [inferred], and `generate()` allows 1000 attempts.
  - A normal invalid save (currentChallenge 9, wrong history length, negative time) still pays one generation first: mean 6.7k boards, about 10 ms on the PC [mem].
  - Lines 86-91 need only `config.ranges.size`, not the game.
- **Fix:** run lines 86-91 before `generate()`. Limit the range count (for example 20) and `last` (15 is the deepest level of any 5-piece set).
- **Evidence:** `val game = GameGenerator.generate(saved.seed, config)`; `GeneratorConfig.kt:7: require(ranges.all { it.first >= 1 && !it.isEmpty() })`.
- **Basis:** call order [read]; board counts [mem]; seconds [inferred].

**2. `core/.../GameGenerator.kt:37` (medium)**
- **Summary:** `generate()` retries 1000 times with a full BFS per attempt, even when the failure is certain. Then it throws `IllegalStateException`, which `restore()` does not convert to `SaveException`.
- **Scenario:**
  - Ranges `[30-30]` (any `first` above 15) fail at challenge 1 on every attempt.
  - 1000 attempts expand 2.47M boards (set DTACC) to 4.95M (RDTCC) [mem]. That is about 2-5 s on the PC [inferred].
  - `[14-14]` on RDTCC fails the same way, because its deepest level is 13. On DTACC it needs 210 attempts.
  - The deepest level over all 22 piece sets is 15, computed exactly [mem].
  - The default table is fine: 20,000 seeds gave 19,808 first-try games, 186 with 2 attempts, 6 with 3.
- **Fix:** reject unreachable ranges in `GeneratorConfig`, or stop when no start can reach `allowed.first`. Wrap the failure in `SaveException` inside `restore`.
- **Evidence:** `repeat(MAX_ATTEMPTS) {`; `throw IllegalStateException("No game found for seed $seed after $MAX_ATTEMPTS attempts")`.
- **Basis:** [read] + [mem].

**3. `shared/build.gradle.kts:11` and `../../../../desktopApp/build.gradle.kts` (high)**
- **Summary:** The `jvm()` target of `shared` and all of `desktopApp` set no `jvmTarget`. This breaks the rule "All modules compile with an explicit `jvmTarget = 17`". It is a conventions item found while checking build settings, not an efficiency item.
- **Scenario:**
  - Class files read from existing build output: `desktopApp/.../MainKt.class` has major version 69. `shared/build/classes/kotlin/jvm/main/.../AppKt.class` has 69.
  - `shared`'s android classes have 61. `core`'s `Board.class` has 61.
  - The shell has `JAVA_HOME=/java/jdk-21`, so the same call would give 65 [inferred].
  - Daemon logs show the project's 3 GB daemons ran on `/java/jdk-21.0.6` (daemon-93964, project dir) and on JDK 25 (daemon-21935). `../../../../tmp/run.log` line 1 says "JVM has changed".
  - `~/.gradle/gradle.properties` does not exist. `../../../../local.properties` line 2 holds `org.gradle.java.home=...jdk-25...`.
  - Gradle does not read that file as a properties source [inferred; I could not run Gradle]. So a plain `./gradlew` uses the shell JDK.
- **Fix:** add an explicit `jvmTarget` in both places, as `core` and `androidApp` already do. Or change the docs.
- **Basis:** class versions, logs and files [read]; "local.properties is inert" [inferred].

**4. `core/.../GameGenerator.kt:60` (medium)**
- **Summary:** `allowed.filter { it < levels.size }` walks every Int of the range, though at most 16 values can match.
- **Scenario:** a save range `1-2147483647` is valid for `GeneratorConfig`. This line then iterates about 2.1 billion times per challenge, for 7 challenges. That is seconds each [inferred].
- **Fix:** use `allowed.first..minOf(allowed.last, levels.lastIndex)`. Keep `allowed` for `Challenge.allowedRange`.
- **Evidence:** `val candidates = allowed.filter { it < levels.size }`.
- **Basis:** [read] + [inferred].

**5. `core/.../GameGenerator.kt:27` (low)**
- **Summary:** `generate()`, `restore()` and `Solver.solve()` are blocking calls. Phases 6-7 will call them from UI code, and only PC timings exist.
- **Scenario:**
  - Seeds 1..3000 [mem]: mean 6.7k boards expanded per game (p99 15.7k, max 17.0k). Mean 54.5k successor `Board` objects allocated (max 159k).
  - PerformanceTest gives about 10 ms per game on the PC. A cold phone call is probably several times slower, so tens to a few hundred ms [inferred]. `SEGUIMIENTO` and `ARQUITECTURA` say the phone time is not measured.
  - That drops frames if called in `onClick` or `remember` on the main thread.
  - A hint via `solve` expands a mean of 3,956 edges, up to 44,850, in 2,100 generated challenges [mem].
- **Fix:** run `generate`, `restore` and `solve` on `Dispatchers.Default` (coroutines are already planned). Generate once per game and keep the `Game`. Measure on the phone.
- **Basis:** counts [mem]; phone cost [inferred]. Not a bug today.

**6. `core/.../Solver.kt:54` and `:28` (low)**
- **Summary:** `levels()` allocates a `Board` per edge. `solve()` also allocates a `Move` and a `Pair` per edge. Most edges lead to boards already seen.
- **Scenario:**
  - `levels`: 54.5k successors allocated per game, about 6.7k new. That is 88% discarded, about 0.9 MB of garbage per game [mem].
  - `solve`: 3,956 edges for 780 discovered boards, so 80% discarded. About 0.2 MB per solve, about 3 MB in the worst case seen [mem; bytes inferred].
  - Fast on the PC, but it is the main allocation cost on a phone.
- **Fix:** add an internal inline `forEachSuccessor` that yields the `Int` code. Run the seen-check before creating `Board`, `Move` or `Pair`.
- **Evidence:** `for (board in current) for (successor in board.successors()) if (seen.add(successor)) next += successor`.
- **Basis:** [read] + [mem].

**7. `core/.../Board.kt:92` (low)**
- **Summary:** `hashCode()` returns the raw packed code, which spreads poorly in `HashSet` and `HashMap` buckets.
- **Scenario:**
  - I applied OpenJDK's index rule `(h ^ h>>>16) & (n-1)` to all boards [mem].
  - For the 15,120-board set RDTAC, 23% of buckets are used, the longest chain is 12 and a hit takes 1.98 probes.
  - With a multiplicative mix (`code * 0x9E3779B1`): 37% used, longest chain 6, 1.23 probes.
  - RDTAA: longest chain 14 vs 4. DTACC: 9 vs 7.
  - I estimate 5-15% less BFS time [inferred]. ART's `HashMap` matches OpenJDK [inferred].
  - Hash order is not used anywhere, so seeds and the golden game do not change. Only the literals in the test `hashCode is stable between JVM runs` change.
- **Evidence:** `override fun hashCode(): Int = code`.
- **Basis:** [read] + [mem].

**8. `docs/ARQUITECTURA.md:220` (high)**
- **Summary:** The generator section says "unos 0,4 s por partida". Phase 5b made that about 40 times too high.
- **Scenario:**
  - Section 4 of the same file says 52 ms for 5 games. PerformanceTest and `../../../INFORME-TESTS.md` agree, at about 10 ms per game.
  - Other stale lines in the same file:
    - Line 4: "Estado: fase 4 hecha. Solo existe `core` con reglas, solver y generador".
    - Line 24: generator, notation and save format listed as "Después".
    - Line 46: "se decidirán cuando lleguen".
    - Line 240: "Fase 5: guardado JSON y notación" listed as still missing.
- **Evidence:** `- Rendimiento: unos 0,4 s por partida en el PC de desarrollo.`
- **Basis:** [read].

**9. `core/src/test/.../SaveFormatTest.kt:11` (low)**
- **Summary:** `private val game = GameGenerator.generate(seed)` is an instance property, so JUnit 5 regenerates the game for every test method.
- **Scenario:**
  - 9 generations of seed 42 instead of 1. No `@TestInstance` annotation exists in `../../../../core/src/test`.
  - The saving is at most about 40 ms, because the whole class took 0.046 s in the last XML.
  - `GameGeneratorTest` already documents this pitfall and uses a companion `by lazy`.
- **Basis:** [read].

**10. `core/.../GameGenerator.kt:12` and `:25` (low)**
- **Summary:** `pieceSets()` rebuilds its 22-element result on every call.
- **Scenario:**
  - Each call makes 151 recursive calls [mem], about 300 small list allocations [inferred].
  - The test `the seed picks every piece set over many seeds` calls `drawPieces` 2,000 times. That is 302,000 recursive calls and about 600,000 allocations. A few ms to tens of ms.
  - In production it runs once per game, which is negligible.
- **Fix:** cache the list in a `val`.
- **Basis:** counts [mem]; cost [inferred].

**11. `core/.../SaveFormat.kt:49` and `:53` (low)**
- **Summary:** `decode` parses the JSON text twice: `parseToJsonElement`, then `decodeFromString`.
- **Scenario:**
  - Saves are under 2 KB (the test asserts less than 2048 characters), so the cost is about 0.1-0.3 ms [inferred].
  - Use `json.decodeFromJsonElement(Dto.serializer(), element)` on the element you already parsed.
- **Basis:** [read] + [inferred].

**12. `core/src/test/.../PerformanceTest.kt:42` and `:52` (low)**
- **Summary:** Wall-clock assertions run in the default `test` task. The second test has no assertion except timing.
- **Scenario:**
  - Limits are 150 ms (measured 9-13 ms) and 500 ms (measured 52 ms). A heavily loaded machine could fail them without any code change.
  - The author documents this as accepted.
  - The deterministic `EXPECTED_STATES` assertion in the first test is good.
  - Option: tag the timing assertions and run them in a separate task.
- **Basis:** [read].

**13. `core/.../GameGenerator.kt:61` (low)**
- **Summary:** `associateWith { d -> levels[d].filter { it !in used } }` filters every allowed level, but only the chosen level is used.
- **Scenario:**
  - Over 600 games [mem]: 6,124 elements walked per game, 2,250 needed, against 6,537 BFS expansions.
  - Each filter step is one lookup, so the waste is a few percent of the generation time [inferred].
  - First find which levels have any unused board (`any { it !in used }`). Then filter only the chosen level. The random sequence stays the same.
- **Basis:** [read] + [mem].

**14. `shared/build.gradle.kts:34` (low)**
- **Summary:** `androidMain` has `implementation(libs.compose.uiTooling)`. Lines 58-60 already add it with `androidRuntimeClasspath`, and `androidApp` has `debugImplementation`.
- **Scenario:**
  - It reaches the release runtime classpath, and release has `isMinifyEnabled = false`. So ui-tooling probably ships in the release APK. I guess under 1 MB.
  - I could not build release to confirm.
- **Basis:** files [read]; effect [inferred].

**15. `gradle.properties:3,6` (low)**
- **Summary:** `org.gradle.parallel` is not set. Gradle and Kotlin daemon heaps are 3 GB each.
- **Scenario:**
  - Module tasks run one after another [inferred].
  - `free -m` during my check showed 15,780 MB total and 4,319 MB available. The notes say the emulator uses 2 GB. A build plus emulator can come close to the limit [inferred].
  - Treat this as advice, not a defect.
- **Basis:** settings and memory [read]; risk [inferred].

## Checked and found clean

- **BFS hot path:**
  - No map copies. `occupied` is used only by `toString()` (`Board.kt:95`) [read, grep].
  - `forEachMove` and `forEachSuccessor` are private inline functions, so no closure objects [read].
  - The `RAYS` table is built once, about 10 KB [size inferred].
- **`Solver.levels` depth cut:** the loop breaks before it expands the last level (`Solver.kt:52`). The repo test compares it with the full search [read].
- **`Solver.solve`:** it stops at the first hit. The `Pair` in `parent` is created once per discovered board (780 on average [mem]). Negligible.
- **Retries under the default table:** the 198 failed attempts in 20,000 seeds all had a knight on b2. Each costs about 5 ms [mem; ms inferred].
- **`SeededRandom.nextInt`:** constant work per call. Rejection probability is about `bound / 2^63` [read].
- **`Board.move`, `legalMoves`, `toAlgebraic`:**
  - One small set per call. They are used per tap, per replayed move, or per displayed move [read, grep].
  - `toAlgebraic` calls `legalMoves` at most for the same-type rivals (one or two squares).
  - Negligible.
- **`Board.toString`, `Board.of`, `Board.parse`, `Move.parse`, `Square.parse`:** only on save, per attempt or per decode, not in loops [read].
- **`SavedGame.movesPerChallenge` and `totalMoves`:** O(history) per access, and histories are short [read].
- **Test suite:**
  - Test time totals about 1.3 s (sum of the XML times of the last run) [read].
  - The `GameGeneratorTest` fixture sits in a companion `by lazy`. Its lambda captures nothing, and 60 games are tens of KB [size inferred].
  - Seed 1-5 duplicates cost about 10 ms each.
  - The test worker uses the default 512 MB heap, which is enough [read in daemon log].
- **Gradle caches:**
  - Configuration cache and build cache are on (`gradle.properties:7-8`).
  - Saved logs show config-cache misses only after `libs.versions.toml` / `../../../../shared/build.gradle.kts` edits and one JVM change. No `FROM-CACHE` line appears [read].
- **Template code** in `shared`, `androidApp` and `desktopApp`: no startup work beyond the sample greeting [read].
- **`../../../../tools/solver-check` (Python):** offline, outside the build. About 20 s per README [read].
- **JDK 21 API risk:** no `java.*` imports in `core`. `Solver.kt:27` uses Kotlin's own `ArrayDeque` (no import), so `removeFirst()` is a member function and has no Android problem [read, grep].

## Not checked

- Real phone timings and cold-start cost.
- R8 and release APK size.
- Windows MSI.
- Anything that needs a Gradle run. This includes whether Gradle ignores `org.gradle.java.home` in `../../../../local.properties`, and whether ui-tooling ships in release.
