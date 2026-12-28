---
name: compose-ui
description: Build shared Compose Multiplatform UI for AMA (Android and desktop) - adaptive layouts for phone, landscape and window sizes. Use this whenever you add or change a composable, or work on tablet, desktop or landscape layout. Adapted from the Meshtastic-Android compose-ui skill; the Meshtastic-only parts were removed.
---

# Skill: Compose Multiplatform (CMP) UI

## Description
Guidelines for building shared UI and adaptive layouts in AMA. UI lives in the `shared` module (`commonMain`). Platform code goes in `androidMain` or `jvmMain`, as `AGENTS.md` says.

## 1. Adaptive layouts
- Choose the layout from the window size, not from the platform. The same composable must work on a phone in portrait, a phone in landscape and a desktop window.
- Keep state that must survive a rotation or a window resize in `rememberSaveable`. Booleans and Strings save without a custom `Saver`.
- Keep UI state in `AppState` or in the screen's composable, as `ARQUITECTURA.md` describes. Do not put game rules in composables.

## 2. Previews
- CMP 1.11+ supports `@Preview` in `commonMain` through `compose-multiplatform-ui-tooling-preview`. Place the preview next to its composable.
- Import `androidx.compose.ui.tooling.preview.Preview`. The JetBrains-prefixed import is deprecated.

## 3. Rules from AGENTS.md
- Edge-to-edge insets: use `safeDrawingPadding()`, never `safeContentPadding()`.
- Game texts and in-game texts are in Spanish, in `docs/` and in the UI. Code and identifiers are in English.
- The error log never stores a name, a game text, a path or an exception message.

## Origin
- Adapted from the `compose-ui` skill of Meshtastic-Android (GPL-3.0). The Meshtastic-only parts were removed and the AMA rules were added.
- AMA is AGPL-3.0-or-later. GPL-3.0 section 13 allows combining GPL-3.0 and AGPL-3.0 code.
