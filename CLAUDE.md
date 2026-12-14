# CLAUDE.md

A Kotlin Multiplatform (Android + iOS) app with a shared Compose Multiplatform UI, built to stay reusable, scalable and maintainable.

<!-- template-only -->
**This repository is the KMP Mobile Template itself.** Work through `docs/ROADMAP.md` **one cycle at a time**: the owner approves a cycle's phase list once, then its phases run in order, one at a time, without waiting between them. When a cycle is done, propose the next one and **wait for explicit approval** before starting any of its tasks. Tick roadmap checkboxes only for work that is done and verified. A new app starts from `docs/NEW_PROJECT.md` (`scripts/rename-template.sh`, which removes this block and the template-only files). `scaffold.yml` (every PR) and the nightly `scaffolded ios app` job in `ios.yml` keep that path working: `scripts/ci-scaffold.sh` renames a copy, removes the samples and runs the generators, then `check` / the iOS tests and build run on it.
<!-- /template-only -->

## Read first

- `docs/ARCHITECTURE.md`: architecture overview and the generated module graph
- `.claude/skills/README.md`: which skill owns which topic
- `.claude/skills/kmp-project-conventions`: approved stack and golden rules (wins every conflict)

## Workflow rules

- **Never commit or push** unless the user asks for it.
- When you finish, list every file you created, modified or deleted, and why.
- Every library must support KMP (Android + iOS) and be in the approved stack. Anything else needs an ADR (`docs/adr/`).
- If code contradicts a skill, fix the code or propose an ADR. Don't quietly diverge.
- After changing a skill: `node scripts/check-skills.mjs`.

## Current state

The app modules exist (`:androidApp` + `:composeApp` + `iosApp`) on the convention plugins from `build-logic`. The core modules `common`, `presentation`, `navigation`, `observability`, `network`, `database`, `datastore` and `security` are wired with Koin (started in `KmplateApplication` and `iOSApp.init`). `core:testing` (test-only) holds `TestAppDispatchers`, `TestClock`, `TestServer`/`testHttpClient`, `inMemoryDatabaseBuilder`, `fileDatabaseBuilder`, `FakeKeyValueStore`, the ViewModel harness (`runViewModelTest`, `viewModel.test { states; effects }`) and a two-screen fake feature (`FakeRoute`, `fakeEntries`, `fakeDeepLinks`) that the shell's tests (`AppShellUiTest`, `NavigationHostUiTest`, `ProcessDeathUiTest`) run on instead of a sample; tests use Kotest assertions. Shared data pieces live in core: `OfflineFirstPager` (`core:common/paging`), `KeyValueStore` and its factory (`core:datastore`), `AppDirectories` and `AppInfo` (`core:common`), and one error-boundary contract (`kmp-error-handling`). Shared presentation pieces live in `core:presentation`: `LoadState` and its mappers (ADR 0011), `StatefulContent`, `PagedLazyColumn`, the `MviViewModel` helpers (`collectIntoState`, `launchSingle(busy = …)`, `saveInHandle`), `UiText.Plural`, and one app-level `UserMessageController` shown by `UserMessageHost` in `App` (screens have no snackbar host). `core:designsystem` is built from the spec in `docs/design-system/` (open `index.html`; `scripts/spec.js` is the component API contract, names describe look or function, no `App` prefix; theme from Seed `#6750A4`). It has `AppTheme`, tokens, `AppIcons`, `MoneyFormat` and 59 components; `DesignSystemSpecParityTest` / `TokensParityTest` fail when code and spec differ. Regenerate `Color.kt` / `Type.kt` with the spec's Kotlin export, never by hand. The reference feature `articles` (`feature/articles/{domain,data,presentation,testing}`) reads the public Spaceflight News API offline-first into `AppDatabase` and is the start route; build new features from its shape. Its overflow menu opens `settings` and the form validation sample `registration` (ADR 0012: `RegistrationRules`, a `FormSchema` with an async username check, submit with focus), the shape for any form. `scripts/remove-samples.sh` (offered by `rename-template.sh`) removes the three samples and leaves an empty shell on `ShellRoute.Home` with a placeholder Room table; shared files mark sample code with `// sample:<name>`, `// sample:start <names>` … `// sample:end`, `// shell:<name> <code>` and `// sample:file <name>`, so keep those markers when editing them. `:documentation` aggregates the Dokka API docs (`./gradlew :documentation:dokkaGenerate`) and generates the module graph in `docs/ARCHITECTURE.md` (`./gradlew generateModuleGraph`; `check` fails when it's stale).

- Android: `./gradlew :androidApp:assembleDebug`
- Tests: `./gradlew allTests` (host + iOS on macOS), device/emulator: `./gradlew connectedAndroidDeviceTest`
- Quality gate: `./gradlew check` (ktlint, Detekt (KDoc required on public API in the shipped core modules, no redundant `public`, ADR 0018), Android Lint, host tests, module dependency check, Konsist in `:architecture-test`, Kover line floors per layer of the merged report in `:coverage`, module graph in `:documentation`), auto-format: `./gradlew ktlintFormat`
- CI: `.github/workflows/ci.yml` (one job `ci`: unit tests, Detekt, debug build; env keys from GitHub repo Variables or Secrets, so a new env key also needs one), `ios.yml` and `android-device.yml` (simulator / emulator tests: nightly, by hand, PR labels `ios` / `android-device`), `verification-metadata.yml` (regenerates `gradle/verification-metadata.xml` on Renovate PRs or the `verification-metadata` label; by hand: `scripts/update-verification-metadata.sh`, ADR 0020), release-please (`release-please-config.json`), Renovate (`renovate.json`)
- Coverage report: `./gradlew :coverage:koverHtmlReport`; git hooks: `lefthook install` once per clone
- Environment: `-Pbuildkonfig.flavor=dev|qa|prod` (default `dev` in `gradle.properties`), the one switch for every module and both apps. Run: `./gradlew :androidApp:runDebug -Pbuildkonfig.flavor=qa`, the `.run/` configs, or the Xcode schemes `KMPlate Dev|QA|Prod`. After changing `AppEnvironment` or the app id/name: `./gradlew generateIosEnvironmentConfigs` (see `kmp-build-logic` [Environments](.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod))