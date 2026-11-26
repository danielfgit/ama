# AGENTS.md

Guidance for AI coding agents working in this repository.

## Project
AMA ("Ajedrez Maestro y Aprendiz") is a solo chess-puzzle game on a 3x3 board, a gift for the author's parents (elderly, casual users). Targets: Android 15 phone, Windows, Linux. Not commercial, not distributed.

## Source of truth
Read these before changing anything. They are written in Spanish.
- `docs/GUIA.md`: game rules. **The rules document wins over the code.** Change the document first, then the code.
- `docs/TECNOLOGIA.md`: stack, pinned versions, JDK/bytecode policy, module layout.
- `docs/PLAN.md`: phased build plan and versions. Work one phase or one version step at a time.
- `docs/ARQUITECTURA.md`: modules, packages and classes. `docs/SEGUIMIENTO.md`: status of each phase and version. `docs/GLOSARIO.md`: project terms. `docs/METODOLOGIA.md`: how we work with agents.
- `notas/`: the author's personal notes. They are informal and not part of the deliverable. Do not treat them as specification. Edit them only when the user asks; if other changes make them wrong, tell the user.

## Stack (see docs/TECNOLOGIA.md for details and status)
- Kotlin 2.4.21, Compose Multiplatform 1.12.2, Gradle via Gradle Wrapper (always `./gradlew`, never a system Gradle). Gradle 9.9.1 and AGP 9.5.1 (verified building; above the range Kotlin 2.4.21 documents as tested).
- Gradle runs on JDK 25 (Temurin, `/opt/java/jdk-25`, a symlink to `/opt/java/adoptium/jdk-25.0.4.1+1`). The user sets `org.gradle.java.home` in `~/.gradle/gradle.properties`, never in the repo. That file already exists. If it is missing, run Gradle with `JAVA_HOME` set for that command only.
- `kotlinx-serialization-json` 1.13.0 is the JSON library for the save format in `core`.
- The Android SDK is at `~/Android/Sdk`, referenced from the git-ignored `local.properties`.
- All JVM modules get `jvmTarget = 17` from the convention plugin `ama.jvm17` (`build-logic/`). The same plugin passes `-Xjdk-release=17`, so a JDK 18+ API does not compile. Do not set `jvmTarget` in a module. **Never use `jvmToolchain(25)`**: Android cannot load that bytecode.
- Android: `minSdk` 26, `targetSdk` 35, `compileSdk` 37. Handle edge-to-edge insets with `safeDrawingPadding()`, never `safeContentPadding()`: the latter adds the gesture margins, and some phones (WP56) declare 45 dp on each side even with three-button navigation.
- Tests run on JUnit 5.14.4 (`junit-bom`, `useJUnitPlatform()`) in `core` and in `shared` `jvmTest`. `./gradlew test` runs the `core` tests and the `shared` `jvmTest` and `testAndroidHostTest` tasks. The time-limit tests (`PerformanceTest`, tag `performance`) are not in it: run `./gradlew :core:performanceTest`. Device tests (`connectedAndroidDeviceTest`) need a phone or emulator and are not in `./gradlew test`. Write tests with `kotlin.test`. Android device tests stay on JUnit 4 (`AndroidJUnitRunner`).
- The menu dedication is `ama.dedication` in the git-ignored `local.properties` (`shared/build.gradle.kts` generates `DEDICATION`). Never write a real name in the repo.
- The app version is `ama.version` in `gradle.properties` (MAJOR.MINOR.PATCH, each 0-99). Android and the desktop installers read it. Never write a version in a module.
- Versions in `docs/PLAN.md` (1.1, 2.0, 2.1…) are organisation milestones, not releases. Nobody has installed an intermediate version, and no user has saved games from one. We use the word "release" only when the app goes to the parents (phase 8) and we must protect installations and saved games. Until then: no git tags for milestones, and never lower `ama.version` (a phone may refuse a lower number).
- No CI, no servers. Everything is built locally.
- `compileSdk` is 37 because the template's AndroidX/Compose libraries require it; it does not affect Android 15 compatibility.
- If an upgrade breaks the build, go back to the last working versions and see plan B in `docs/TECNOLOGIA.md`.

## Architecture rules
- `core` is pure Kotlin with no UI or platform dependencies: board model, legal moves, BFS solver, seeded game generator, notation, JSON save format.
- In `core`, use the Kotlin standard library instead of Java classes whenever there is an alternative (for example `kotlin.random.Random` instead of `java.util.Random`), so the code could move to Kotlin Multiplatform with very few changes.
- Exception: seeded randomness in `core` uses `SeededRandom` (SplitMix64, `core/.../SeededRandom.kt`), not `kotlin.random.Random`. The algorithm of `kotlin.random.Random(seed)` may change between Kotlin versions, and then the same seed would give another game. Do not replace `SeededRandom` with it.
- UI lives in the `shared` module (Compose). Platform-specific code (file dialogs, share intent) goes in `androidMain`/`jvmMain`. Stateless functions use `expect/actual` (`PlatformBackHandler`). An object that needs the Activity or the window is an interface in `commonMain` with one implementation per platform, passed to `App` (`GameFiles`, `TextStore`, `AppLog`). The error log never gets a name, a game text, a path or the message of an exception (`docs/GUIA.md` §10.25) and adds no permission.
- The whole game is deterministic from a seed (pieces, colour, the 7 challenges). Player moves must never influence generation.
- Keep it small: no dependency injection, no database, no Spring.

## Game rules, short version
3x3 board; no captures; the game only advances when a challenge is solved; every generated challenge must be solvable (verified by BFS). The pieces, the number of challenges, the difficulty levels and the ranges are in `docs/GUIA.md`: read them there, do not copy them here.

## Working conventions
- Every rule in `docs/GUIA.md` should have a test in `core` that cites it.
- Write tests first for `core` logic, then run `./gradlew test` and report the real output.
- Report failures honestly, and never claim something works without running it.
- One commit per finished phase or version step. Do not commit or push unless asked.
- Merge a branch into `main` with `git merge --no-ff`, so the history shows the branch returning. Do not fast-forward or rebase into `main`. Merge stacked branches in order, oldest first.
- When a version is closed, check that this file is still true. Keep stable rules and links here; keep rules of the game and status in `docs/`.
- Never put signing keys or passwords in the repo (`*.jks`, `*.keystore`, `keystore.properties` and `local.properties` are git-ignored). Machine paths that already appear in documents (for example in this file, `TECNOLOGIA.md` and `PLAN-PREVIA-FASE-6.md`) stay as they are, by the author's decision. This rule limits where the agent writes files: never outside the repository. Scratch files go in `tmp/`.
- Do not change game rules, pinned versions or the module structure without asking the user.

## Workspace boundaries
- **Do not create, modify or delete any file outside this workspace** (the repository root). That applies to Claude Code and to any other harness or agent. In particular, do not work in `/tmp` or in any other folder outside the workspace.
- Scratch and intermediate files go in `tmp/` at the repository root (git-ignored). Do not use a harness-provided scratchpad outside the workspace.
- Inside the workspace you are authorized to create, edit and delete whatever the task needs, without asking first. Exceptions: `notas/` (edit only when the user asks, see above) and `.git/` internals.
- Files the user manages by hand are not the agent's to touch: `~/.gradle/gradle.properties`, the JDK installations and the Android SDK. Tell the user what to change instead. Caches that Gradle itself writes (for example `~/.gradle/caches`) are produced by the tool, not by the agent.

## Language
- Talk to the user in Spanish. Answer in clear, technical Spanish: short sentences (maximum 20 words), active voice, one term for each concept, no ambiguity, no idioms and no unnecessary synonyms.
- When the user asks for English, answer in English following ASD-STE100 (Simplified Technical English): approved simple vocabulary, one meaning per word, short sentences (maximum 20 words), active voice, and no ambiguous words or idioms.
- User-facing documents (`docs/`, in-game text, user instructions) are in Spanish.
- Code, identifiers, commit messages and this file are in English.
