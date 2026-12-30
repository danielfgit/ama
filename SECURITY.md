# Security policy

## Supported versions

Only the [latest release](https://github.com/danielfgit/ama/releases/latest) gets fixes.

## How to report a vulnerability

Do not open a public issue or pull request.

Use the [private report form on GitHub](https://github.com/danielfgit/ama/security/advisories/new). Only you and the author can see the report.

Include this information:

- the AMA version;
- the system: Android, Windows, Linux or macOS;
- the steps to reproduce the problem;
- the damage that it can cause.

Do not include personal data, keys or passwords.

## What to expect

AMA is a personal, non-commercial project. There is no guaranteed response time.

- The answer comes in the same private report.
- If the author confirms the problem, a new version fixes it and an advisory describes it. The advisory can name you, if you want.
- If the author rejects the report, you get the reason.

## Scope

This policy covers the application, its published installers and the workflows of this repository.

Report a problem in a third-party library to the project of that library.

## What is enabled on GitHub, and why

Status on 31 December 2026. The settings are in Settings → Advanced Security.

### Libraries

| Measure | What it does | Why |
|---|---|---|
| Dependency graph and [`dependency-submission.yml`](.github/workflows/dependency-submission.yml) | The workflow runs Gradle and sends the full library list to GitHub | GitHub does not run Gradle. Without the list, it misses indirect dependencies and their alerts |
| Dependabot alerts | Reports libraries with known vulnerabilities | The application and its build use many third-party libraries |
| Malware alerts | Reports malicious libraries | A malicious library can run during the build |
| Dependabot security updates | Tries to open a pull request that fixes the alert | It shows the available fix. The pull request goes to `main`, but the upgrade happens in `develop` |
| Dependabot version updates ([`dependabot.yml`](.github/dependabot.yml)) | Proposes new versions in `develop` | Small and frequent upgrades break less than one large upgrade |

The workflow only sends the list. Dependabot compares the list with the known vulnerabilities.

"Automatic dependency submission" is disabled, because it does the same work as the workflow.

### Code and repository

| Measure | What it does | Why |
|---|---|---|
| CodeQL (default setup) | Finds problems in the Kotlin code, the Python code and the workflows | Some workflows can write to GitHub, and one signs the demo APK |
| Secret scanning | Reports keys that are in the repository | The repository is public: everybody can see a key in it |
| Private vulnerability reporting | Lets you report a problem in private | The problem stays private until the fix, and you do not need an email address |

### In the workflows

| Measure | Why |
|---|---|
| `ci.yml` runs the tests on pull requests | You see that an upgrade breaks the code before the merge |
| Latest JDK 25 in each run | The desktop installer contains the JDK, with its fixes |
| Actions pinned by SHA | A changed tag in another repository does not change the code that runs |

These documents are in Spanish: [docs/WORKFLOWS.md](docs/WORKFLOWS.md) describes each workflow, and [docs/TECNOLOGIA.md](docs/TECNOLOGIA.md#actualizaciones-de-seguridad) says what to do after an alert.
