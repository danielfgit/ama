# AGENTS.md

Guidance for AI coding agents working in this repository.

## Project
AMA ("Ajedrez Maestro y Aprendiz") is a solo chess-puzzle game on a 3x3 or 4x4 board, a gift for the author's parents (elderly, casual users). Targets: Android 15 phone, Windows, Linux. macOS is best effort: built only in CI, never tested by the author. Not commercial; demo installers are public.

## Source of truth
The documents in `docs/` are in Spanish. `docs/GUIA.md` holds the game rules, and **it wins over the code**. That does not mean that you read it in full.

### What to read for each task
Read only what the task needs:
- **Bug:** the code, its test, and the rule that they cite in `docs/GUIA.md`. If the code breaks the rule, correct the code. If the rule is wrong or missing, treat the task as a rule change.
- **Feature or rule change:** the improvement in `docs/GUIA.md`, the sections that it cites, and the rows of `docs/ARQUITECTURA.md` for the classes that you touch. Change the document first, then the code.
- **Code review:** the diff, the rules that it cites, and section 5 of `docs/METODOLOGIA.md`.
- **User interface:** also the `compose-ui` skill (`.claude/skills/compose-ui/SKILL.md`) and the sections of `docs/DISENO.md` that apply. It fixes contrast, sizes, colours and movement.
- **Build or dependencies:** `docs/TECNOLOGIA.md`.
- **CI, installers or release:** `docs/WORKFLOWS.md`.
- **New phase or version:** `docs/PLAN.md`, `docs/METODOLOGIA.md` and the last versions in `CHANGELOG.md`. Work one phase or one version step at a time.

### How to read
- Find the section first, then read only that section. The code cites rules as "GUIA.md section N" or "improvement N", and test names as "GUIA N". Improvement N is the heading `### 10.N` of `docs/GUIA.md`: `grep -n '^### 10.25 ' docs/GUIA.md`.
- Read more when a rule cites another rule, when two sources disagree, or when you are not sure. Do not guess a rule.
- Read `docs/GUIA.md` in full only to review a complete version or to write the user instructions.
- `docs/GLOSARIO.md` defines the project terms. Look up a term when you need it.
- `notas/`: the author's personal notes. They are informal and not part of the deliverable. Do not treat them as specification. Edit them only when the user asks; if other changes make them wrong, tell the user. Exception: `notas/SEGUIMIENTO.md` holds the status of each phase and version; update it when a step closes.

## Stack
- Kotlin, Compose Multiplatform and Gradle. The versions are in `gradle/libs.versions.toml` and the Gradle Wrapper, and `docs/TECNOLOGIA.md` explains them. Do not repeat a version in another document.
- Always use `./gradlew`, never a system Gradle.
- Gradle runs on JDK 25 (`/opt/java/jdk-25`). The user sets `org.gradle.java.home` in `~/.gradle/gradle.properties`, never in the repo. That file already exists. If it is missing, run Gradle with `JAVA_HOME` set for that command only.
- The Android SDK is at `~/Android/Sdk`, referenced from the git-ignored `local.properties`.
- All JVM modules get `jvmTarget = 17` from the convention plugin `ama.jvm17` (`build-logic/`). The same plugin passes `-Xjdk-release=17`, so a JDK 18+ API does not compile. Do not set `jvmTarget` in a module. **Never use `jvmToolchain(25)`**: Android cannot load that bytecode.
- Handle edge-to-edge insets with `safeDrawingPadding()`, never `safeContentPadding()`: the latter adds the gesture margins, and some phones (WP56) declare 45 dp on each side even with three-button navigation.
- If an upgrade breaks the build, go back to the last working versions and see plan B in `docs/TECNOLOGIA.md`.

### Tests
- `./gradlew test` runs the `core` tests and the `shared` `jvmTest` and `testAndroidHostTest` tasks.
- The time-limit tests (`PerformanceTest`, tag `performance`) are not in it: run `./gradlew :core:performanceTest`. Device tests (`connectedAndroidDeviceTest`) need a phone or emulator and are not in it either.
- Write tests with `kotlin.test`. They run on JUnit 5. Android device tests stay on JUnit 4 (`AndroidJUnitRunner`).

### Personal data
- The menu dedication is `ama.dedication` in the git-ignored `local.properties` (`shared/build.gradle.kts` generates `DEDICATION`). First names may appear in the repo. Never write data that locates a person: full names with surnames together, emails, phone numbers, postal addresses, school or workplace, ID numbers, or photos of people.
- The personal content of the secret corner (letter, photos, dates, song; `docs/GUIA.md` §10, improvements 33-35) lives in the git-ignored `personal/`. Without it, the build uses `personal-ejemplo/` (in Git, fictional content only). Never commit `personal/`, never copy its content into tracked files, and never log a file name or text of it.

### Versions, releases and CI
- The app version is `ama.version` in `gradle.properties` (MAJOR.MINOR.PATCH, each 0-99). Android and the desktop installers read it. Never write a version in a module or in a workflow.
- Versions before 3.5.2 are organisation milestones, not releases: nobody installed them. Version 3.5.2 went to the parents on 24-12-2026 and is the first release. From now on protect installations and saved games, and never lower `ama.version` (a phone may refuse a lower number).
- A tag `vX.Y.Z` marks a release and triggers `release.yml`. Create tags only when the author asks, and never move one (the exception is the moving `preview` tag of the demo pre-release).
- Build and test locally first. The APK and the installers for the parents are built and signed locally, never in GitHub Actions.
- Workflows have no secrets, no signing keys and no personal content. The only exception is the demo key: the `apk` job of `installers.yml` signs the demo APK with it, from the secrets of the `demo-signing` environment. Never put the parents' key in GitHub. The other workflow rules are in `docs/WORKFLOWS.md`.

## Architecture rules
- `core` is pure Kotlin with no UI or platform dependencies: board model, legal moves, BFS solver, seeded game generator, notation, JSON save format.
- In `core`, use the Kotlin standard library instead of Java classes whenever there is an alternative (for example `kotlin.random.Random` instead of `java.util.Random`), so the code could move to Kotlin Multiplatform with very few changes.
- Exception: seeded randomness in `core` uses `SeededRandom` (SplitMix64, `core/.../SeededRandom.kt`), not `kotlin.random.Random`. The algorithm of `kotlin.random.Random(seed)` may change between Kotlin versions, and then the same seed would give another game. Do not replace `SeededRandom` with it.
- UI lives in the `shared` module (Compose). Platform-specific code (file dialogs, share intent) goes in `androidMain`/`jvmMain`. Stateless functions use `expect/actual` (`PlatformBackHandler`). An object that needs the Activity or the window is an interface in `commonMain` with one implementation per platform, passed to `App` (`GameFiles`, `TextStore`, `AppLog`). The error log never gets a name, a game text, a path or the message of an exception (`docs/GUIA.md` §10.25) and adds no permission.
- The whole game is deterministic from a seed (pieces, colour, the 7 challenges). Player moves must never influence generation.
- Keep it small: no dependency injection, no database, no Spring.

## Game rules, short version
3x3 or 4x4 board; no captures; the game only advances when a challenge is solved; every generated challenge must be solvable (verified by BFS). The pieces, the number of challenges, the difficulty levels and the ranges are in `docs/GUIA.md`: read them there, do not copy them here.

## Working conventions
- Every rule in `docs/GUIA.md` should have a test in `core` that cites it.
- Write tests first for `core` logic, then run `./gradlew test` and report the real output.
- Report failures honestly, and never claim something works without running it.
- When you add, move or delete a class of `core` or `shared`, or change which class uses which, update `docs/diagramas/ama.c4` and run `./gradlew diagramas diagramasImagenes` (`docs/TECNOLOGIA.md`, «Diagramas»).
- One commit per finished phase or version step. Do not commit or push unless asked.
- Merge a branch into `main` with `git merge --no-ff`, so the history shows the branch returning. Do not fast-forward or rebase into `main`. Merge stacked branches in order, oldest first, and push once at the end so CI runs once.
- When a version is closed, check that this file is still true. Keep stable rules and links here; keep rules of the game and status in `docs/`.
- Never put signing keys or passwords in the repo (`*.jks`, `*.keystore`, `keystore.properties` and `local.properties` are git-ignored). Machine paths that already appear in documents (for example in this file and `TECNOLOGIA.md`) stay as they are, by the author's decision. This rule limits where the agent writes files: never outside the repository. Scratch files go in `tmp/`.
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
- Exception: `SECURITY.md` and `CONTRIBUTING.md` are in English (ASD-STE100), because their readers can come from any country.
- Code, identifiers, commit messages and this file are in English.
