# CLAUDE.md

A Kotlin Multiplatform (Android + iOS) **template project**. The goal is a reusable, scalable, maintainable foundation for future apps.

## Read first

- `docs/ROADMAP.md`: the current phase and task checklist
- `docs/ARCHITECTURE.md`: target architecture overview
- `.claude/skills/README.md`: which skill owns which topic
- `.claude/skills/kmp-mobile-app-template`: approved stack and golden rules (wins every conflict)

## Workflow rules

- Work on **one roadmap phase at a time**. When a phase is done, report and **wait for explicit approval** before starting the next one.
- Tick roadmap checkboxes only for work that is done and verified.
- **Never commit or push** unless the user asks for it.
- When you finish, list every file you created, modified or deleted, and why.
- Every library must support KMP (Android + iOS) and be in the approved stack. Anything else needs an ADR (`docs/adr/`).
- If code contradicts a skill, fix the code or propose an ADR. Don't quietly diverge.

## Current state

The app modules exist (`:androidApp` + `:composeApp` + `iosApp`) on the convention plugins from `build-logic`. The core modules `common`, `presentation`, `navigation`, `observability`, `network`, `database`, `datastore` and `security` exist, wired with Koin (started in `KmplateApplication` and `iOSApp.init`). `core:testing` (test-only) holds `TestAppDispatchers`, `TestClock`, `TestServer`/`testHttpClient`, `inMemoryDatabaseBuilder` and `fileDatabaseBuilder`; tests use Kotest assertions. `core:designsystem` is built from the approved spec in `docs/design-system/` (open `index.html`; `scripts/spec.js` is the component API contract, names describe look or function, no `App` prefix; theme from Seed `#6750A4`). It has `AppTheme`, tokens, `AppIcons`, `MoneyFormat` and all 59 components; `DesignSystemSpecParityTest` / `TokensParityTest` fail when code and spec differ. `:composeApp` runs on `AppTheme`. Regenerate `Color.kt` / `Type.kt` with the spec's Kotlin export, never by hand. The reference feature `articles` (`feature/articles/{domain,data,presentation,testing}`, Phase 9) reads the public Spaceflight News API offline-first into `AppDatabase` (Room, v1→v2 auto-migration) and is the start route; copy it for new features. `:documentation` aggregates the Dokka API docs (`./gradlew :documentation:dokkaGenerate`) and generates the module graph in `docs/ARCHITECTURE.md` (`./gradlew generateModuleGraph`; `check` fails when it's stale). A new app starts from `docs/NEW_PROJECT.md` (`scripts/rename-template.sh`).

- Android: `./gradlew :androidApp:assembleDebug`
- Tests: `./gradlew allTests` (host + iOS on macOS), device/emulator: `./gradlew connectedAndroidDeviceTest`
- Quality gate: `./gradlew check` (ktlint, Detekt, Android Lint, host tests, module dependency check, Konsist in `:architecture-test`, merged Kover floor in `:coverage`, module graph in `:documentation`), auto-format: `./gradlew ktlintFormat`
- CI: `.github/workflows/ci.yml` (one job `ci`: unit tests, Detekt, debug build; env keys from GitHub repo Variables or Secrets, so a new env key also needs one), release-please (`release-please-config.json`), Renovate (`renovate.json`)
- Coverage report: `./gradlew :coverage:koverHtmlReport`; git hooks: `lefthook install` once per clone
- Environment: `-Pbuildkonfig.flavor=dev|qa|prod` (default `dev` in `gradle.properties`), the one switch for every module and both apps. Run: `./gradlew :androidApp:runDebug -Pbuildkonfig.flavor=qa`, the `.run/` configs, or the Xcode schemes `KMPlate Dev|QA|Prod`. After changing `AppEnvironment` or the app id/name: `./gradlew generateIosEnvironmentConfigs` (see `kmp-build-logic` [Environments](.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod))