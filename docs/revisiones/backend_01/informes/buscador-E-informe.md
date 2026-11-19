# Informe final: Buscador E (envoltorios, adaptadores y pares inversos)

Texto íntegro del último mensaje del agente, extraído de su transcripción.
Transcripción completa: `../../../../tmp/informes/buscador-E-transcripcion.jsonl` (una línea JSON por evento). No está en git (`tmp/` se ignora).
El informe está en inglés, tal como lo escribió el agente. Fecha de la revisión: 17-11-2026.

---

# Angle E report: wrapper, adapter and inverse-pair correctness

I stayed read-only: no repo files written, no Gradle, no Kotlin run.

**Basis tags**
- **R** = I read the code or docs.
- **M** = in-memory Python check. This is a port of Board, Solver and GameGenerator that reproduces the seed-1 golden game, plus a transcription of `restore`'s control flow.
- **I** = inferred.

**Repo state.** The code is unchanged since 7b1c26a (core, shared, desktopApp, androidApp, gradle, AGENTS.md). Three docs-only commits arrived while I worked: 38db8c0, c9fc789 and d754fe3. I re-checked every line number below after them. Before computing my frozen-knight numbers I had not seen `../REVISION-PREVIA-FASE-6.md`. I later saw one row of it by grep (line 99, the frozen-knight row), and its numbers match mine.

## Findings

### F1. `SaveFormat.restore` error handling
- **Location:** `core/.../SaveFormat.kt:85` (also 80-91)
- **Summary:** `restore` lets `IllegalStateException` escape, can run for a long time, and does its cheap checks only after generating the game.
- **Failure scenario:**
  - A save with `"ranges":["20-20"]` decodes and passes `GeneratorConfig`, which only checks that the list is non-empty, first >= 1, ranges are non-empty and maxima do not go down.
  - `restore` then runs 1000 failed attempts and throws `IllegalStateException`, not `SaveException`. Phase-7 load code that catches only `SaveException` would crash.
  - A range like `"1-2147483647"` makes `allowed.filter` (`GameGenerator.kt:60`) walk about 2.1e9 integers per challenge.
- **Evidence:**
  - `val game = GameGenerator.generate(saved.seed, config)` sits outside the try at 80-84.
  - `GameGenerator.kt:41` throws `IllegalStateException("No game found ...")`.
  - `GeneratorConfig.kt:6-9` has no upper bound and no satisfiability check.
- **Other points:**
  - Lines 86-91 (challenge number, sizes, negative times) do not need the generated game, because `game.challenges.size` equals `saved.ranges.size`. They could run before generation.
  - There is only one `SaveException` type with English free text, so the UI cannot choose between "newer version" and "damaged file" without parsing messages (I).
- **Basis:**
  - R for the control flow.
  - M: the restore transcription returns `ESCAPES (not a SaveException)` for `[20-20]` on seed 42. An earlier cached-port run gave "No game found" for 40 of 40 seeds with that range. The deepest BFS level seen was 15.
  - I for timings: about 2 s on the PC (1000 BFS runs at roughly 2 ms each), more on a phone. Not measured.
- **Confidence:** high that it escapes. Medium on practical impact, since it needs a foreign or edited save or a future config.

### F2. Frozen knight
- **Location:** `core/.../GameGenerator.kt:45-51` (first board). Related: `Board.kt:120-130` (knight rays).
- **Summary:** The random first Juego can put a knight on b2, where it never moves, and it stays there in all 7 challenges. This is not mentioned in GUIA.
- **Mechanism (R):**
  - All 8 knight steps from b2 fall off the board. b2 is also not the destination of any knight step, so a knight is on b2 for the whole game or never gets there.
  - The first Juego is a plain shuffle with no check. Every target is reachable from it, so the knight is on b2 in all 14 boards.
  - With b2 occupied, a corner bishop has no move either (its only ray starts at b2).
- **Frequency (M, seeds 1..6000):**
  - The first attempt has a permanently occupied square in 891 seeds (14.85%).
  - Accepted games with a frozen piece: 839 (14.0%).
  - Frozen squares per accepted game: 0 in 5161, 1 in 466, 2 in 356, 3 in 17.
  - By type in first attempts: knight only 463, knight+bishop 356, knight+2 bishops 64, 2 bishops+2 knights 6, 2 bishops+knight+rook 2.
  - Here "frozen" means a square occupied in every reachable board. It is nearly always an immobile piece.
  - By set: sets with two knights have it in about 20-27% of games, sets with one knight in about 9-15%, and the 4 sets without a knight never.
- **Effects (M):**
  - Mean reachable boards from the first Juego: 510 in frozen games against 3007 otherwise.
  - All 198 failed generator attempts in 20,000 seeds began with a knight on b2, so the retries exist only because of this.
  - Sets with two bishops and a knight retry most: TTAAC 16/284 games, DAACC 11/281, TAACC 11/263, RAACC 8/259, DTAAC 7/295, RDAAC 7/289, RTAAC 4/251.
  - The drawn range loses a value in 15.1% of frozen games at challenge 7 (4.4% otherwise), 8.6% at challenge 6 (1.0%) and 3.7% at challenge 5 (0.1%).
- **Test fixture (M):** `SaveFormatTest.kt:11` uses seed 42. Its first Juego is `Tb1 Cb2 Cb3 Dc2 Ac3`, with 210 reachable boards. b2 and c3 are occupied in every one of them.
- **Docs (R):**
  - GUIA §4 says only "5 piezas en 5 casillas al azar".
  - Only `ARQUITECTURA.md:212` and `SolverTest.kt:78-79` mention that a knight on b2 does not move.
- **UX (I):** GUIA §6 says tapping a piece shows its legal squares, so for the parents a frozen knight in 14% of games may look like a bug.
- **Fix options (I), not applied:**
  - (a) Document it in GUIA.
  - (b) Reject a first board with an always-occupied square right after the shuffle (`GameGenerator.kt:51`). That consumes extra random numbers only for rejected boards, so about 85% of seeds keep their game, including seed 1, whose first board has none (M). About 15% change.
  - (c) Restrict where knights are placed.
- **Decision:** This changes games per seed and touches rules, so the author decides. It is best done before saves or shared seeds exist; see F6.
- **Confidence:** high on the facts. Whether to change it is a design decision.

### F3. `jvmTarget`
- **Location:** `shared/build.gradle.kts:11`; `../../../../desktopApp/build.gradle.kts` (whole file, no `kotlin {}` block)
- **Summary:** The `jvm()` target of `shared` and the `desktopApp` module have no explicit `jvmTarget`, so they compile to Java 25 bytecode. AGENTS.md says every module has an explicit `jvmTarget = 17`.
- **Evidence (R):**
  - `shared/build.gradle.kts:16-18` sets `jvmTarget = JVM_17` only inside `android { compilerOptions {} }`.
  - `core` and `androidApp` set it explicitly at lines 8-12.
  - `AGENTS.md:19`, `TECNOLOGIA.md:40` (table row `jvmTarget | 17`) and `TECNOLOGIA.md:73` all state the policy.
- **Evidence (M, class-file bytes 6-7 on disk):**
  - Major 61 (Java 17): core `Board.class`, shared android `AppKt.class`, androidApp `MainActivity.class`.
  - Major 69 (Java 25): shared jvm `AppKt.class` and desktopApp `MainKt.class`.
- **Failure scenario (I):**
  - The bytecode follows whichever JDK runs Gradle: JDK 21 gives 65, JDK 25 gives 69.
  - Classes built with JDK 25 throw `UnsupportedClassVersionError` on an older runtime, for example an IDE run configuration on JDK 21 (the JDK `TECNOLOGIA.md:46` says the desktop run was checked with).
  - `gradlew run` and jpackage use the Gradle JDK, so they work. Android is unaffected.
- **Related latent risk (I):**
  - There is no `-Xjdk-release`, so `core` compiles against the JDK 25 class library while minSdk is 26.
  - Today's code is safe: grep finds no `java.util` imports and no `reversed()`, and `Solver` calls `removeFirst` on Kotlin's `ArrayDeque`. Nothing enforces this.
- **Fix:** Set an explicit 17 for `shared`'s jvm target and for `desktopApp`. I did not run it.
- **Confidence:** high.

### F4. Generator retry path is untested
- **Location:** `core/src/test/.../GameGeneratorTest.kt:116`; code at `GameGenerator.kt:37-41` and `:44-76`
- **Summary:** No seed used by any test ever retries. The 1000-attempt exhaustion is also untested.
- **Mechanism (R):**
  - A failed attempt returns null at line 63. The next attempt reuses the same `SeededRandom`.
  - `used`, `previousMin` and `current` are local to `attempt`, so only the RNG carries over.
  - The piece set and colour are drawn once, before the loop (lines 34-36). `forcedPieces` still consumes its draw (line 35).
- **Statistics (M, 20,000 seeds):**
  - Attempts per seed: 19,808 took one, 186 took two, 6 took three. Total failed attempts: 198.
  - Challenge at which attempts failed: {1:11, 2:11, 3:22, 4:30, 5:29, 6:48, 7:47}.
  - First seeds needing a second attempt: 69, 76, 154, 220, 258, 278, 352, 431, 633, 658, 683, 723. Seed 2372 needs three.
- **Concrete retry seeds (port predictions, not Kotlin output):**
  - Seed 69 (RAACC, WHITE): the failed first board `Aa1 Ca2 Cb2 Rb3 Ac3` dies at challenge 5. The accepted first board is `Ra1 Ca2 Aa3 Ac1 Cc2`, with minimums [3,4,5,5,6,8,8].
  - Seed 76 (DAACC, WHITE): the failed first board `Ca1 Aa3 Db1 Cb2 Ac1` dies at challenge 6. The accepted first board is `Ca1 Ab1 Ab3 Dc1 Cc3`, with minimums [2,4,4,6,6,6,6].
  - The port reproduces the seed-1 golden game, but seed 1 does not exercise a retry. Confirm in Kotlin before pinning.
- **Coverage (M):**
  - Every seed the tests use takes one attempt: `GAMES` 1..60, the same-seed test (1, 99, -5, Long.MAX_VALUE), forced sets 1000..1021, PerformanceTest (1000 and 1..5) and SaveFormatTest (42).
  - A regression in the retry loop would change about 1 seed in 100. The same-seed test would still pass, because both calls would be equally wrong.
- **Exhaustion:** It needs an unsatisfiable config (see F1). `DEFAULT` needed at most 3 attempts in 20,000 seeds.
- **Docs:** `ARQUITECTURA.md:219` mentions retries but not their cause (F2).
- **Confidence:** high.

### F5. `SavedGame` enforces none of its documented invariants
- **Location:** `core/.../SavedGame.kt:12-19`; `SaveFormat.kt:33`
- **Summary:** Nothing checks that history and times have `currentChallenge` elements, that `currentChallenge` is in 1..7, or that the ranges are valid. The constraints are checked only in `restore` (lines 86-91). A finished game has no documented representation.
- **Failure scenario:**
  - A UI that saves after challenge 7 with `currentChallenge = 8`, or that advances without appending the empty history and time entries, gets valid-looking text from `encode`.
  - `restore` then rejects it, so that save can never be reopened (M model: "Challenge 8 is outside the game (1 to 7)" and "History and times must have 3 elements, found 2 and 2").
  - The only hint that a finished game is `currentChallenge = 7` with `board == last target` is `minOf(solved + 1, ...)` in `SaveFormatTest.progress()` (line 28).
- **Other points:**
  - The lists are stored without copying (I).
  - `Game` does not carry its `GeneratorConfig`, so the UI must keep `ranges` separately (I).
- **Confidence:** medium.

### F6. No generator version in the save
- **Location:** `core/.../SaveFormat.kt:22-31` (Dto)
- **Summary:** `formatVersion` covers only the file layout. The save has `ranges` but nothing that identifies the generation algorithm.
- **Failure scenario (I):**
  - Fixing F2 or F11 changes the game of every affected seed.
  - An old save for such a seed then fails in `restore` with a misleading "The moves of challenge N do not lead to ...", although the file is fine.
  - Shared seeds (GUIA §10) would silently differ between app versions.
- **Evidence:** `SEGUIMIENTO.md:149` asked for "la configuración del generador o una versión". Only the ranges were implemented.
- **Confidence:** medium-low.

### F7. The save-test fixture is a degenerate game
- **Location:** `core/src/test/.../SaveFormatTest.kt:10-11`
- **Summary:** Seed 42 has two permanently immobile pieces and only 210 reachable boards (M).
- **Failure scenario:** The save, restore and size tests (`< 2048`) never exercise a normal 5-mobile-piece game.
- **Confidence:** high on the facts, low on impact.

### F8. Untested `SaveException` paths
- **Location:** `core/src/test/.../SaveFormatTest.kt:92`
- **Summary (R):**
  - `restore` with invalid ranges (`SaveFormat.kt:83`), a negative time (`:91`) and an illegal move in the history (`:97`) are never exercised.
  - `decode` of a bad board, move or range text (`:58-64`) is never exercised.
  - Only syntax errors and `{}` are covered.
- **Failure scenario:** A refactor that drops the catch at lines 94-98 would let `IllegalArgumentException` escape, and no test would fail.
- **Confidence:** high.

### F9. `restore` is lenient in two places
- **Location:** `core/.../SaveFormat.kt:92-100`
- **Summary (M):**
  - An undone entry that was never legal (`a1-a1`) is accepted.
  - A completed challenge with extra back-and-forth moves after reaching the target is accepted.
- **Failure scenario:** The "repeat saved games" improvement (GUIA §10) would replay garbage. The scenario is hypothetical.
- **Confidence:** low.

### F10. Stale docs
- **Location:** `docs/ARQUITECTURA.md:4`
- **Summary (R):**
  - **`ARQUITECTURA.md`**
    - Line 4: "fase 4 hecha. Solo existe core con reglas, solver y generador".
    - Line 24: "Después: generador, notación, guardado".
    - Line 46: "se decidirán cuando lleguen".
    - Line 220: "unos 0,4 s por partida". The same file says about 52 ms for 5 games.
    - Line 237: "Sin dependencias en core", but `core/build.gradle.kts:15` uses kotlinx-serialization.
    - Lines 239-240: "Lo que falta: Fase 5".
    - The JSON schema, the `~` marker and the version policy are documented nowhere except `SEGUIMIENTO.md`.
  - **`APRENDER_KOTLIN.md`**
    - Line 18: `Board.slides`, which no longer exists.
    - Line 42: the `jumps(from, KING_STEPS)` sample.
    - Line 56: `pieces - from + (to to type)`.
  - **`PLAN.md:33`** lists improvements that `SEGUIMIENTO.md:189` says were not done.
  - **`SEGUIMIENTO.md:17`** shows phase 5b as "En curso", although its "Listo cuando" is met.
  - **`TECNOLOGIA.md:40,73`** are false, per F3.
- **Confidence:** high.

### F11. GUIA §8 versus the save format
- **Location:** `docs/GUIA.md:75`
- **Summary:**
  - GUIA says a save contains "...tiempos y total".
  - The code derives the total (`SavedGame.kt:23`) and adds `ranges`, `formatVersion` and the `~` marker.
  - `SEGUIMIENTO.md:171` admits the divergence.
  - AGENTS.md says the rules document wins and must be changed first.
- **Action:** The user must approve the GUIA edit.
- **Confidence:** high.

### F12. GUIA §5 equal-probability claim versus the generator
- **Location:** `GameGenerator.kt:60-65`; `docs/GUIA.md:39`
- **Summary (M, seeds 1..3000):**
  - The minimum is drawn only among levels that still have a free board.
  - The allowed range lost a value in 161 games at challenge 7 (value 9 missing in 160), 59 at challenge 6, 17 at challenge 5 and 5 at challenge 4.
  - The remaining values are then drawn with higher probability than GUIA §5 ("Cada valor sale con la misma probabilidad") says. The frozen games are over-represented here (F2).
- **Action:** Either GUIA needs a caveat, or the code should change.
- **Confidence:** medium.

### F13. UTF-8 BOM
- **Location:** `core/.../SaveFormat.kt:49`
- **Summary (I):**
  - `decode` of text with a leading BOM (U+FEFF) probably fails in `Json.parseToJsonElement`.
  - This is plausible for a file re-saved by an old Windows Notepad.
  - It is not run.
- **Confidence:** low.

### F14. Unreachable `else` branch in `toAlgebraic`
- **Location:** `core/.../Notation.kt:18`
- **Summary (M):** The "both squares" branch, which the KDoc mentions, is never used. At most 2 identical pieces exist, so there is at most 1 rival. Dead code, and untestable.
- **Confidence:** high, low severity.

## Round trips and invariants checked

| Pair | Scope | Holds? | Basis |
|---|---|---|---|
| `Board.toString` then `Board.parse` | 193,402 boards (every maxima-legal set of 0..5 pieces) | Yes, 0 mismatches | M, plus tests (R) |
| `Board.successors` against GUIA §3 rules | 193,401 boards, independent geometry, no duplicate successors | Yes, 0 mismatches | M (ray table transcribed) |
| `Move.toString` then `Move.parse` | 81 of 81 pairs, including `from == to` | Yes | M, plus `NotationTest` (R) |
| `~` plus move text (undone marker) | 162 cases | Yes | M |
| `IntRange` to `"first-last"` and back | non-negative bounds, empty `5..3`, `Int.MAX_VALUE` | Yes | M |
| `IntRange` to `"first-last"` and back | any negative bound | No (`-3..5` gives 3 parts, `Int.MIN_VALUE` gives 4) | M |
| `SavedGame` to JSON to `SavedGame` | tested cases (seed 42, undone move, full game) | Yes | R; extreme `Long` seed and times untested, inferred to hold (I) |
| `decode` then `restore` on UI states | see list below | mostly yes | M |
| Move then reverse move (undo) | all 1,465,824 legal moves | Yes, 0 failures | M |
| `solve` against `levels` | 2,385 start/target pairs; replays legal | Yes, 0 mismatches | M |
| `levels(maxDepth)` against `levels().take(maxDepth+1)` | 6 depths on 60 starts | Yes | M |
| `toAlgebraic` | 139,860 five-piece boards, 1,050,000 moves | Yes, 0 ambiguous strings | M |
| Seed to `Game` | second call identical, including retry seeds 69 and 76 | Yes | M |
| `drawPieces` against the first draw in `generate` | same draw by construction | Yes | R |

For `decode` then `restore`, the cases below are on seed 42.
- **Accepted (correct):**
  - fresh game
  - mid-challenge
  - challenge solved but not yet advanced
  - advanced with the empty entry appended
  - finished as `current = 7`
  - undo of every move
  - undo then replay the same move
  - an undone junk move in the middle
- **Rejected (correct):**
  - the empty entry forgotten after advancing (a representation gap, F5)
  - finished as `current = 8`, also a representation gap
  - a negative time
- **Accepted (lenient):** the F9 cases.
- **Escapes:** `[20-20]`, per F1.

Board's map-like API (`occupied`, `pieceAt`, `isEmpty`, `pieceCounts`, `equals`, `hashCode`) is consistent by reading, since everything goes through `cell()` and `pieceAtIndex()`. I did not run it.

## Caveats
- I never ran Kotlin, so the port and the restore model are transcriptions.
- The behaviour of kotlinx.serialization (`Long` extremes, BOM) is inferred.
- Timings are inferred, not measured.
- The `jvmTarget` fix is not tested.
- I started one slow Python check and killed it myself. The restore and retry results above come from a leaner rerun.
