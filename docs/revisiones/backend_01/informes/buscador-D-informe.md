# Informe final: Buscador D (trampas del lenguaje, JVM y Android)

Texto íntegro del último mensaje del agente, extraído de su transcripción.
Transcripción completa: `../../../../tmp/informes/buscador-D-transcripcion.jsonl` (una línea JSON por evento). No está en git (`tmp/` se ignora).
El informe está en inglés, tal como lo escribió el agente. Fecha de la revisión: 18-11-2026.

---

## Final report: language, JVM and Android pitfalls

I stayed read-only and ran no Gradle. All checks were file reads, bytecode inspection of existing build outputs, and in-memory Python run from stdin.

Scope notes:
- HEAD is now `858545c`; my baseline was `7b1c26a`. Since then only `../../../../docs` and `.gitignore` changed, so every code line number below is unchanged. I re-checked the doc line numbers at HEAD.
- I did not open the finder reports in `` or `../REVISION-PREVIA-FASE-6.md`, so this list stays independent. One grep hit from `docs/PLAN-PREVIA-FASE-6.md:71` appears in finding 10.
- One of my earlier commands included `mktemp -d`. The permission system blocked it before it ran, and I re-ran without it. I created, edited and deleted nothing.
- The kotlinx-serialization jar I inspected earlier is no longer in `~/.gradle/caches`. Its lexer results were observed earlier in this session, but I could not repeat them.

This report supersedes my earlier JSON array. Items 1 to 8 below carry the same content with more detail.

### Findings

**1. jvmTarget not explicit for shared `jvm()` and `desktopApp` (reported by others; added detail)**
- File: `shared/build.gradle.kts:11`. `desktopApp/build.gradle.kts` has the same gap and sets no target at all.
- Summary: Both compile to the Java level of the JDK that runs Gradle (class major 69, Java 25) instead of 17.
- Scenario:
  - `jvmTarget = JVM_17` exists only inside the `android {}` block (line 17). The bytecode level changes with the shell.
  - A plain `./gradlew` on the system JDK 21 should give major 65. `JAVA_HOME` set to JDK 25 gives 69.
  - Running or debugging the desktop classes on an older JDK throws `UnsupportedClassVersionError`.
  - `~/.gradle/gradle.properties` does not exist. `../../../../local.properties` holds an `org.gradle.java.home` key that Gradle does not read, so the AGENTS.md setup is not in effect.
- Evidence:
  - `../../../../shared/build/libs/shared-jvm.jar` and `desktopApp/build/libs/desktopApp.jar` have class major 69.
  - `../../../../core/build/libs/core.jar` and the shared Android classes have major 61.
  - AGENTS.md says "All modules compile with an explicit `jvmTarget = 17`", and `docs/TECNOLOGIA.md:73` says the same.
- Confidence: high.
- Basis: Verified by bytecode (`od` on jar entries), by reading the build files, and by `git log -p`, which shows the only `jvmTarget` ever added to shared is the Android one. Inferred: the major 65 outcome, and that Gradle ignores `../../../../local.properties` for this key.

**2. `SaveFormat.restore` lets `IllegalStateException` escape (reported by others; added detail)**
- File: `core/src/main/kotlin/app/zor/ama/core/SaveFormat.kt:85`
- Summary: `GameGenerator.generate` is called with no guard, so ranges that `GeneratorConfig` accepts but the generator cannot satisfy end in `IllegalStateException` instead of `SaveException`.
- Scenario:
  - Ranges `["50-60"]` x 7 pass validation: non-empty, first >= 1, maxima not decreasing.
  - Every attempt returns null, because the BFS has at most 13 levels. That means 1000 BFS runs, then the exception at `GameGenerator.kt:41`.
  - In memory this was 1000 runs and 4,951,800 visited states. By the speed measured in `../../../../tmp/perf-new.txt`, that is about 3.8 s on the dev PC. A phone would be slower, and the main thread would hit an ANR.
  - A range like `1-2000000000` makes `allowed.filter` at `GameGenerator.kt:60` walk about 2e9 integers per challenge.
  - No test covers invalid ranges.
- Evidence: `val game = GameGenerator.generate(saved.seed, config)` sits outside any `try`.
- Confidence: medium (it needs a crafted or corrupt save).
- Basis: The code path was read. The unsatisfiable run was done in memory with my Python port, which matches the saved Kotlin output exactly on 60 of 60 games. Inferred: the phone timing, the `IntRange` blow-up (not run), and a caller that catches only `SaveException`.

**3. BOM and invisible format characters are not handled (BOM reported by others; added detail)**
- File: `core/src/main/kotlin/app/zor/ama/core/SaveFormat.kt:49`. The same cause applies at `core/src/main/kotlin/app/zor/ama/core/Board.kt:165`.
- Summary: `decode` does not strip a leading U+FEFF. `Board.parse` does not treat U+FEFF, U+200B or U+200E/F as separators.
- Scenario:
  - A save file with a UTF-8 BOM fails at offset 0 with "The save is not valid...".
  - A pasted board containing a zero-width character makes a 4-character token, and the error message prints a token that looks identical to a valid `Ta1`.
- Evidence:
  - The kotlinx 1.13.0 `StringJsonLexer.skipWhitespaces` compares only 32, 10, 13 and 9. No lexer or tree-reader class contains the constant 65279.
  - Kotlin's `Char.isWhitespace` is `Character.isWhitespace || Character.isSpaceChar`, per stdlib bytecode.
  - In Python's `unicodedata`, U+FEFF, U+200B and U+200E are category Cf. U+00A0, U+2007 and U+202F are Zs, so they are already handled.
- Confidence: medium.
- Basis: Verified by bytecode and by the in-memory Unicode categories. Inferred: that the phase 7 file reader keeps the BOM.

**4. Rules document not updated for the save format**
- File: `docs/GUIA.md:75`
- Summary: Section 8 still lists "...tiempos y total". The code stores `formatVersion`, `ranges` and `~` undone moves, and derives the total instead of storing it.
- Scenario: AGENTS.md says the rules document wins and must be changed first. `docs/SEGUIMIENTO.md:171` admits the divergence, but GUIA.md still states the old contract. A phase 7 or multiplayer reader would follow it.
- Confidence: high. Basis: verified by reading at HEAD.

**5. ARQUITECTURA.md and APRENDER_KOTLIN.md are stale**
- File: `docs/ARQUITECTURA.md:4`
- Summary: The document still describes the state after phase 4.
- Details:
  - Line 4 says "fase 4 hecha".
  - Line 24 says "Después: generador, notación, guardado".
  - Line 46 says they "se decidirán cuando lleguen".
  - Line 240 lists phase 5 as still missing.
  - Line 220 says "unos 0,4 s por partida", while the same file's table says 52 ms for 5 games.
  - Section 8 omits `NotationTest` and `SaveFormatTest`.
  - `docs/APRENDER_KOTLIN.md:18,50,56` cite `Board.slides`, `pieces[from] ?: return emptySet()` and `pieces - from + (to to type)`. None of these exist since the Int-based Board.
- Confidence: high. Basis: verified by reading and grep at HEAD.

**6. TECNOLOGIA.md has stale statements**
- File: `docs/TECNOLOGIA.md:77`
- Summary:
  - Line 77 says the Android SDK is missing.
  - Line 81 installs `platforms;android-36`, but `compileSdk` is 37 and `notas/INSTALACION_ENTORNO.md:29` installs 37.
  - Lines 153 and 154 list the AGP patch version and the phase 1 confirmation as undecided, although AGP 9.5.1 is in use and the APK was built.
- Confidence: high. Basis: verified by reading.

**7. Edge-to-edge system-bar style versus a fixed light theme**
- File: `androidApp/src/main/kotlin/app/zor/ama/MainActivity.kt:12`
- Summary: `enableEdgeToEdge()` uses the auto style, which follows the phone's night mode. `App()` always draws the default light `MaterialTheme` (`App.kt:25,29`).
- Scenario: In system dark mode the status-bar icons are light, drawn over a light `primaryContainer` background, so they are hard to read.
- Confidence: low. Basis: reading only. I did not run the emulator. To confirm, run `adb shell cmd uimode night yes` on the API 35 emulator and take a screenshot.

**8. Test quality: print-only test and wall-clock assertions**
- File: `core/src/test/kotlin/app/zor/ama/core/GameGeneratorTest.kt:107`
- Summary: `statistics for the difficulty table (GUIA 11)` only calls `println` and has no assertion, so it cannot fail. Gradle hides its output by default, because there is no `testLogging` setting.
- Related: `core/src/test/kotlin/app/zor/ama/core/PerformanceTest.kt:41-42,52` asserts 150 ms and 500 ms limits in the normal suite. The class comment accepts that this can flake on slow or loaded machines. A build-cache hit also skips the check.
- Confidence: high that it asserts nothing; low that the wall-clock limits flake. Basis: reading.

**9. ui-tooling on the release runtime classpath (new)**
- File: `shared/build.gradle.kts:34`
- Summary: `implementation(libs.compose.uiTooling)` in `androidMain` applies to every variant of the app. The same artifact is also added by `androidRuntimeClasspath` (line 59) and by `debugImplementation` (`androidApp/build.gradle.kts:19`).
- Scenario: A release APK would ship the debug tooling and its `PreviewActivity`, which I believe is exported. This costs size and adds an extra component.
- Confidence: low. Basis: reading. Inferred: the release packaging and the manifest, because no release build was made and the AAR is no longer in the cache.

**10. Machine-specific paths in tracked docs versus the AGENTS.md rule (new)**
- File: `AGENTS.md:17`
- Summary: The rule says "Never put signing keys, passwords or machine-specific paths in the repo". Yet the repo contains:
  - `/opt/java/adoptium/jdk-25.0.4.1+1` in `AGENTS.md:17`, `docs/TECNOLOGIA.md:75-76` and `docs/PLAN-PREVIA-FASE-6.md:71`.
  - `~/Android/Sdk` in `AGENTS.md:18`.
- Confidence: low (the rule is arguably about build config only). Basis: `git grep`.

**11. `../../..` is git-ignored but tracked and cited (new)**
- File: `.gitignore`
- Summary: Commit `858545c` ignores `../../..`, but four files in it stay tracked. Deliverable text still cites them:
  - `core/.../Board.kt:9`
  - `docs/ARQUITECTURA.md:154`
  - `docs/SEGUIMIENTO.md:187,196`
  - `README.md:14`
- Scenario: New notes are not tracked, and a later `git rm --cached` would break those references. AGENTS.md calls `../../..` "not part of the deliverable".
- Confidence: low. Basis: reading and `git ls-files`.

**12. Packaging prerequisite not documented (new)**
- File: `docs/TECNOLOGIA.md:103`
- Summary: It describes `./gradlew packageMsi` on Windows but never mentions the WiX Toolset, which jpackage needs to build an `.msi`.
- Confidence: low. Basis: a case-insensitive grep for "wix" across docs, notas, AGENTS.md and README.md finds nothing (verified). The WiX requirement itself is inferred from jpackage and is not run.

**13. `restore` silently accepts a solved current challenge (new)**
- File: `core/src/main/kotlin/app/zor/ama/core/SaveFormat.kt:99`
- Summary: For `current < 7`, `expected = saved.board` is accepted even when it equals the challenge target. The format has no "solved, waiting for Next" marker.
- Scenario: A save made on the congratulation screen loads fine, and the app must special-case it. GUIA.md section 8 does not say what that state means.
- Confidence: low. Basis: reading.

**14. No `-Xjdk-release` (reported by others; I found no present instance)**
- File: `core/build.gradle.kts:8`
- Summary: The compiler sees the full JDK 25 API with `jvmTarget = 17`. `git grep` over `*.kts`, `*.properties` and `*.toml` finds no `Xjdk-release` or `freeCompilerArgs`.
- Details:
  - `Solver.kt:27` binds to `kotlin/collections/ArrayDeque.removeFirst`, not the JDK 21 member. Confirmed by `javap`.
  - Every `java/*` member referenced by the core main classes is Java 8 level. The only exceptions are `StringConcatFactory` and `LambdaMetafactory`, which D8 desugars.
  - It is a latent risk only. A future `removeFirst()`, `removeLast()` or `reversed()` on a `List` would bind to the JDK 21 member. That would give `NoSuchMethodError` on Android below API 35, and lint does not analyze the pure-JVM `core` module.
- Confidence: low (latent). Basis: verified by bytecode scan and grep. Inferred: the Android behavior.

**15. No exhaustive rules test in `core` (new, suggestion)**
- File: `core/src/test/kotlin/app/zor/ama/core/BoardTest.kt`
- Summary: The ray tables are covered by hand-written positions plus indirect checks (the seed-1 golden and the 12,930-state count). There is no exhaustive differential test against a naive move generator.
- Scenario: My in-memory check of all 139,860 boards took 3.7 s in Python. A permanent Kotlin test would be cheaper and would guard later refactors of the ray table.
- Confidence: low. Basis: reading.

### Checked and found clean

- **Move rules.**
  - I ran a differential check in memory. My Python port of the `Board.kt` ray tables was compared with the independent coordinate oracle from `../../../../tools/solver-check/brute_solver.py`.
  - It covered every placement of all 22 piece sets (139,860 boards) and found 0 mismatches in successor sets.
  - The port is tied to the Kotlin binary because it reproduces the saved Kotlin output:
    - All 60 games for seeds 1 to 60 in `../../../../tmp/games-dump.txt`, 0 differences.
    - The level sizes in `../../../../tmp/levels-depth.txt`, plus the 12,930 states in `PerformanceTest`.
    - The successor order that `BoardTest` fixes.
- **Generator retries.**
  - Over seeds 1 to 20,000 in the port, 19,808 games succeeded first time, 186 needed a second attempt and 6 needed a third. The maximum was 3.
  - All 198 failed attempts started with a knight on b2, and only in piece sets containing two bishops.
  - `MAX_ATTEMPTS = 1000` is ample for the default config.
- **SplitMix64.** The signed literals equal 2^64 minus the reference constants (checked by hand). Rejection sampling is unbiased: `limit` is a multiple of `bound` and the value is non-negative. This is also confirmed indirectly by the port matching the Kotlin goldens.
- **Determinism.** Every `HashSet` and `HashMap` in `core` is used for membership or lookup only. Ordered results come from `LinkedHashMap`-backed `associateWith`, `filterValues`, `buildSet` and `buildMap`, so there is no hash-order or ART difference.
- **Kotlin traps.**
  - Companion initialization order is correct.
  - Non-local returns from `repeat` and the private inline functions are fine.
  - `+=` on `ArrayList<List<...>>` is not ambiguous.
  - Char arithmetic and shifts are safe: 27 bits, no sign problem.
  - `uppercaseChar` is locale independent.
  - `require(map.put(...) == null)` at `Board.kt:180` is safe, because `require` always evaluates its condition.
  - `GeneratorConfig` rejects empty ranges, and the allowed range is never empty because the maxima never decrease.
  - The catch order in `SaveFormat` is right, because `SaveException` does not extend `IllegalArgumentException`.
- **Android API surface and D8.** `StringConcatFactory` indy concat already exists in the shared Android class `GreetingUtilKt`. That build went through D8, and SEGUIMIENTO says the app started on an API 35 emulator.
- **16 KB pages.** The debug APK has one native library, `libandroidx.graphics.path.so`. For arm64-v8a and x86_64 the ELF `p_align` is 16384 and the zip data offset mod 16384 is 0 (the 32-bit ABIs were not parsed). `TECNOLOGIA.md:97` says "no native code of its own", which is true, but the APK does contain a third-party native library.
- **Android setup.**
  - `enableEdgeToEdge()` is called before `super.onCreate`.
  - `safeContentPadding()` is applied.
  - The launcher activity has `exported="true"`.
  - Minify is off, so no R8 issue today.
  - The R8 rules inside kotlinx could not be re-checked.
- **Wrapper and git.** `gradlew` is tracked as 100755. `distributionSha256Sum` is present. `.gitattributes` handles the `gradlew` and `.bat` line endings. `../../../../.gitignore` covers keystores and `local.properties`.
- **Tests as recorded.** There are 98 `@Test` annotations, matching the docs. The result XML on disk (from 11-15 17:36, not re-run by me) shows 15 suites with 0 failures or errors. JUnit uses the BOM plus an explicit launcher in `core`. The companion `lazy` fixture is shared across the per-test instances.
- **Compose Desktop.** `mainClass` matches `MainKt`. `packageVersion = "1.0.0"` is a valid MSI format. The Deb package name is valid.
- **Gradle warnings.** The only item in the problems report is a plugin deprecation, `Configuration.setVisible`, already noted at `docs/TECNOLOGIA.md:43`.

### Not verified
- I did not run Gradle, the emulator, or a release build. Findings 7 and 9 therefore rest on reading plus knowledge.
- kotlinx runtime behaviors (quoted numbers, duplicate keys) were not executed.
- The WiX requirement in finding 12 and the Gradle handling of `../../../../local.properties` in finding 1 come from my knowledge, not from a check.
