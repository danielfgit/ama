# How to contribute to AMA

Thank you for your interest. AMA is a small personal project: a present from the author to their parents.
Contributions are welcome, but the author decides what goes into the game.

The game, its documents and the README are in Spanish.

## Before you start
- Find an issue with the label [`help wanted`](https://github.com/danielfgit/ama/issues?q=is%3Aissue+is%3Aopen+label%3A%22help+wanted%22). Everybody can do these tasks.
- Write a comment in the issue to say that you want to do it. Then nobody repeats your work.
- If your idea has no issue, open one and wait for the answer before you write code. You can correct a small error directly.
- If you find a bug, give the version, the system and the steps to repeat it. Do not include personal data in screenshots.
- If the problem is a security vulnerability, do not open an issue. Follow [SECURITY.md](SECURITY.md).

## What is not accepted
- Advertisements, analytics, internet connection or new Android permissions.
- Changes to the game rules, the pinned versions or the module structure without an approved issue.
- New dependencies without an agreement. The project uses no dependency injection and no database.

## Set up the environment
You need JDK 25 and the Android SDK. The [README](README.md#instalación-y-ejecución) explains the configuration and the commands.
Always use `./gradlew`. You do not need the `personal/` folder: the build uses the example content.

## Make the change
1. Fork the repository and create a branch from `develop`. If the issue names another branch, use that branch.
2. Read the rule for your change in [docs/GUIA.md](docs/GUIA.md). **The guide wins over the code.**
3. If a rule changes, change the document first and then the code.
4. In `core`, write the test first. Each rule has a test that cites it. `core` is pure Kotlin, with no user interface and no platform code.
5. If the user interface changes, follow [docs/DISENO.md](docs/DISENO.md). The contrast and the sizes are mandatory: the players are elderly.
6. If you create, move or delete a class, also change [docs/diagramas/ama.c4](docs/diagramas/ama.c4). If you cannot run `./gradlew diagramas`, say it in the pull request.
7. Run `./gradlew test`. All tests must pass.

[docs/ARQUITECTURA.md](docs/ARQUITECTURA.md) describes the structure of the code.

## Open the pull request
- The target is `develop`, never `main`. If the issue names another branch, use that branch.
- One pull request contains one change. Link the issue.
- Explain what changes and how you tested it. Copy the result of `./gradlew test`.
- The `ci` workflow runs the tests again when your pull request changes code. The author may need to approve the run.
- If the user interface changes, add screenshots from before and after, in light and dark mode.
- Also say what you could not test, for example on a real phone.
- Do not change `ama.version` and do not create tags. The author publishes the versions.

## Language
- Documents in `docs/`, the README and game texts: Spanish.
- `SECURITY.md`, this file, code, identifiers and commit messages: English.
- Issues and pull requests: Spanish or English.

## Personal data and keys
The repository is public. Do not upload full names, email addresses, phone numbers, postal addresses, photos of people, keys or passwords.
Never upload `personal/`, `local.properties` or signing files.

## Use of AI
You can use AI tools. [AGENTS.md](AGENTS.md) contains the rules for the agents.
You are responsible for the result: review the code, understand it and test it before you send it.

## License
The project uses the [AGPL-3.0-or-later](LICENSE) license. When you send a contribution, you agree to publish it under the same license.
Images, sounds, fonts and models from other people need a compatible license, for example CC0 or OFL. Add the license text and the source in `docs/licencias/`.
