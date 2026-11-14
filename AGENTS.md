# AGENTS.md

Guidance for AI coding agents working in this repository.

## Project
AMA ("Ajedrez Maestro y Aprendiz") is a solo chess-puzzle game on a 3x3 board, a gift for the author's parents (elderly, casual users). Targets: Android 15 phone, Windows, Linux. Not commercial, not distributed.

## Source of truth
Read these before changing anything. They are written in Spanish.
- `docs/GUIA.md`: game rules. **The rules document wins over the code.** Change the document first, then the code.
- `docs/TECNOLOGIA.md`: stack, pinned versions, JDK/bytecode policy, module layout.
- `docs/PLAN.md`: phased build plan. Work one phase at a time.
- `notas/`: the author's personal notes. Do not edit, and do not treat as specification.

## Stack (see docs/TECNOLOGIA.md for details and status)
- Kotlin 2.4.21, Compose Multiplatform 1.12.2, Gradle via Gradle Wrapper (always `./gradlew`, never a system Gradle). Currently Gradle 9.5.1 and AGP 9.1.1 (the generated template, verified building). Target: Gradle 9.9.1 and AGP 9.5.x, upgraded one at a time with a build after each.
- Gradle runs on JDK 25 (Temurin, `/opt/java/adoptium/jdk-25.0.4.1+1`). The user sets `org.gradle.java.home` in `~/.gradle/gradle.properties`, never in the repo. Until then, run Gradle with `JAVA_HOME` set for that command only.
- The Android SDK is at `~/Android/Sdk`, referenced from the git-ignored `local.properties`.
- All modules compile with an explicit `jvmTarget = 17`. **Never use `jvmToolchain(25)`**: Android cannot load that bytecode.
- Android: `minSdk` 26, `targetSdk` 35, `compileSdk` 37. Handle edge-to-edge insets.
- No CI, no servers. Everything is built locally.
- `compileSdk` is 37 because the template's AndroidX/Compose libraries require it; it does not affect Android 15 compatibility.
- If an upgrade breaks the build, go back to the last working versions and see plan B in `docs/TECNOLOGIA.md`.

## Architecture rules
- `core` is pure Kotlin with no UI or platform dependencies: board model, legal moves, BFS solver, seeded game generator, notation, JSON save format.
- UI lives in the Compose module. Platform-specific code (file dialogs, share intent) goes in `androidMain`/`desktopMain` via `expect/actual`.
- The whole game is deterministic from a seed (pieces, colour, the 7 challenges). Player moves must never influence generation.
- Keep it small: no dependency injection, no database, no Spring.

## Game rules, short version
3x3 board; 5 pieces (K, Q, R, B, N; no pawns in v1); no captures; same pieces for all 7 chained challenges; the game only advances when a challenge is solved; every generated challenge must be solvable (verified by BFS) with minimum moves in a per-challenge range. Full detail in `docs/GUIA.md`.

## Working conventions
- Every rule in `docs/GUIA.md` should have a test in `core` that cites it.
- Write tests first for `core` logic, then run `./gradlew test` and report the real output.
- Report failures honestly, and never claim something works without running it.
- One commit per finished phase. Do not commit or push unless asked.
- Never put signing keys, passwords or machine-specific paths in the repo (`*.jks`, `*.keystore`, `keystore.properties` and `local.properties` are git-ignored).
- Do not change game rules, pinned versions or the module structure without asking the user.

## Workspace boundaries
- **Do not create, modify or delete any file outside this workspace** (the repository root). That applies to Claude Code and to any other harness or agent. In particular, do not work in `/tmp` or in any other folder outside the workspace.
- Scratch and intermediate files go in `tmp/` at the repository root (git-ignored). Do not use a harness-provided scratchpad outside the workspace.
- Inside the workspace you are authorized to create, edit and delete whatever the task needs, without asking first. Exceptions: `notas/` (see above) and `.git/` internals.
- Files the user manages by hand are not the agent's to touch: `~/.gradle/gradle.properties`, the JDK installations and the Android SDK. Tell the user what to change instead. Caches that Gradle itself writes (for example `~/.gradle/caches`) are produced by the tool, not by the agent.

## Language
- Talk to the user in Spanish.
- User-facing documents (`docs/`, in-game text, user instructions) are in Spanish.
- Code, identifiers, commit messages and this file are in English.
