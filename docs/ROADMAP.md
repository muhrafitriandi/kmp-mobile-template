# Roadmap

Step-by-step plan for building the KMP mobile template foundation (Android + iOS). **Scope: foundation only.** Product capabilities (analytics vendors, payments, maps, BLE, …) are out of scope and each one gets added later through an ADR.

## How to use this file

- Work on **one phase at a time**. A phase starts only after the previous one is approved.
- Tick a task (`- [x]`) when it's done **and** verified. Add the date when a phase is approved.
- Each phase ends with a **Verify** list. All of it must pass before asking for approval.
- Rules and conventions live in the skills (`.claude/skills/README.md`) and in [ARCHITECTURE.md](ARCHITECTURE.md). This file only tracks progress.

**Status legend:** ✅ done · 🔄 in progress / awaiting approval · ⏳ not started

| # | Phase | Status |
| --- | --- | --- |
| 0 | Documentation & skills preparation | ✅ approved 2026-12-01 |
| 1 | Build logic & version catalog | 🔄 awaiting approval |
| 2 | App modules: `:composeApp` + `:androidApp` + iOS | ⏳ |
| 3 | Core UI foundation | ⏳ |
| 4 | Core data & platform foundation | ⏳ |
| 5 | DI & app wiring | ⏳ |
| 6 | Testing infrastructure | ⏳ |
| 7 | Quality gates | ⏳ |
| 8 | Reference feature: `articles` | ⏳ |
| 9 | CI/CD | ⏳ |
| 10 | Documentation tooling & template hand-off | ⏳ |

---

## Phase 0: Documentation & skills preparation ✅ (approved 2026-12-01)

Goal: a consistent, non-overlapping set of skills and docs that describe the target architecture. **No code.**

- [x] Review every skill in `.claude/skills`
  - [x] Remove the 19 Android-only `android-*` skills (11 duplicated a `kmp-*` skill) and `kmp-migration-analyzer`
- [x] Make `kmp-mobile-app-template` the single source of truth for the stack (frontmatter, foundation-only, KMP-only stack)
- [x] Add `kmp-clean-architecture` (owns the layer rules)
- [x] Add `kmp-build-logic` (convention plugins + version catalog, merges the old version-catalog skill)
- [x] Rewrite `kmp-module-structure` around `:androidApp` + `:composeApp` and the template's core modules
- [x] Align `kmp-di-koin` (annotations), `kmp-navigation` (Navigation 3), `kmp-presentation-mvi` (Contract/Entry/Screen), `kmp-error-handling` (`Outcome`, later replaced by `Result` in ADR 0003), `kmp-data-layer`
- [x] Align testing, Compose and Kotlin skills (Kotest assertions, `AppDispatchers`, no dangling references)
- [x] Write `.claude/skills/README.md` (skills index)
- [x] Write `docs/ARCHITECTURE.md`, `docs/ROADMAP.md`, ADR 0001 and ADR 0002
- [x] Add `CLAUDE.md` and update `README.md`
- [x] Restore the owner's naming: `Result` (`Success`/`Failure`) + `Error`, `…Impl` implementations, no technology-named classes, data sources as the error boundary (ADR 0003)
- [x] Study `AdvancedMultiModularArchitecture` and adopt its patterns in KMP form (ADR 0004, `docs/research/`)
- [x] Add `kmp-network` (envelope, headers, `safeApiCall`, connectivity, pinning) and `kmp-form-validation`
- [x] **Approval**: reviewed and approved by the project owner

---

## Phase 1: Build logic & version catalog 🔄

Goal: every module can be configured by applying a single convention plugin (`kmp-build-logic`).

- [x] Remove the leftover, untracked `app/`, `core/` and `build-logic/` directories from the earlier attempt (they only contain build output), and clear the stale `AD app/*` entries from the git index
- [x] Create the `build-logic` included build (`settings.gradle.kts`, `convention/build.gradle.kts`)
- [x] Normalize `gradle/libs.versions.toml` to the catalog rules (kebab-case, `project-*` keys, `*-gradle-plugin` artifacts)
- [x] Look up and add the current stable versions for the foundation stack (Gradle wrapper → 9.9.3, because AGP 9.5 needs ≥ 9.6)
- [x] Implement the plugins `kmp.library`, `cmp.library`, `cmp.feature`, `cmp.application`, `android.application`, `android.application.compose`, `room`, `koin`, `buildkonfig`
- [x] Environments: `buildkonfig.flavor` (dev/qa/prod) read by `buildkonfig` and `android.application`; local git-ignored `env.properties` (no example file); keys scoped per module (`<ENV>_<MODULE>_<NAME>_<TYPE>` + global `<MODULE>_<NAME>_<TYPE>`), mandatory type suffix, every misconfiguration fails the build (unit-tested resolver)
- [x] `settings.gradle.kts`: `FAIL_ON_PROJECT_REPOS` and the `google()` content filter
- [x] Enable type-safe project accessors and configuration cache
- [x] No hardcoded values in build logic: typed models and constants in `convention/model` (owner decision 2026-12-01)
- [x] Code style moved forward from Phase 7 (owner decision 2026-12-01): `.editorconfig`, `ktlint` + `detekt` convention plugins run by `check`, existing code fixed without a baseline
- [x] Revision after owner review (2026-12-01): base plugins hold only what every module needs; `serialization` and `android.device.test` became opt-in plugins; Compose libraries via the `compose-ui` bundle; `.editorconfig` switched to `intellij_idea` style with no `=`-wrapping, no forced chain wrapping and no final newline
- [x] Second revision (2026-12-01): the wizard modules use the convention plugins (`:androidApp` → `android.application.compose`, `:shared` → `cmp.application` + `android.device.test`), so no module build file has its own Android config or lint plugins
- [x] Update `kmp-build-logic` and its reference file wherever the real code differs

**Verify:** `./gradlew help` and `./gradlew :shared:assemble` still work, the configuration cache is reused on a second run, and `./gradlew check` passes. Every plugin was also built once in throwaway probe modules, removed afterwards.

---

## Phase 2: App modules: `:composeApp` + `:androidApp` + iOS ⏳

Goal: the target app-module layout from ADR 0001, built with convention plugins.

- [ ] Rename `:shared` → `:composeApp` (package `com.yandey.kmplate`, iOS framework `ComposeApp`)
- [ ] Keep `cmp.application` (+ `android.device.test`) on the renamed module and point `:androidApp` at `projects.composeApp` (plugins already applied in Phase 1)
- [ ] Point `iosApp` (Xcode build phase, imports) at the `ComposeApp` framework
- [ ] Move the sample `Greeting`/`Platform` code or delete it. Keep the existing tests passing or replace them.
- [ ] Update the run/test commands in `README.md`

**Verify:** `./gradlew :androidApp:assembleDebug`, `./gradlew :composeApp:allTests`, and the iOS app builds and launches in Xcode.

---

## Phase 3: Core UI foundation ⏳

Goal: shared UI building blocks (`kmp-module-structure`).

- [ ] `core:common`: `Result` + helpers, `Error`, `DataError` (`Remote`/`Network`/`Api`/`Local`), validation rules, `AppDispatchers`, `Clock` binding
- [ ] `core:designsystem`: `AppTheme` (`ThemeMode`, dynamic color on Android 12+), tokens (color, type, spacing, shape), first wrapped components, `AppLoadingOverlay`, icon object
- [ ] `core:presentation`: `MviViewModel`, `ObserveEffects`, `UiText`, `FormField`, `DataError.toMessage()`, shared strings, `DeviceConfiguration`
- [ ] `core:navigation`: `Navigator`, `EntryInstaller`, `routeSavedStateConfiguration`
- [ ] `:composeApp`: root `App()` with `AppTheme` + `NavDisplay` and a placeholder start screen
- [ ] Confirm the Navigation 3 KMP API and update `kmp-navigation` if it differs

**Verify:** both apps show the placeholder screen through `NavDisplay`, `@Preview`s render in Android Studio, and the `core:common` unit tests pass on JVM + iOS.

---

## Phase 4: Core data & platform foundation ⏳

Goal: storage, networking and platform services, each behind a `commonMain` API.

- [ ] `core:network`: `createHttpClient` (timeouts, safe retries, logging per environment), `BaseResponse` envelope, `safeApiCall`/`safeRawApiCall` (+ Android/iOS actuals), `CommonHeaders` + header providers, `NetworkConfig` from BuildKonfig
- [ ] `core:network`: `ConnectivityObserver` (Android + iOS); certificate pinning hooks (off by default)
- [ ] `core:database`: `AppDatabase` (Room 3, bundled driver), schema export, builders for both platforms
- [ ] `core:database`: `safeDbCall`
- [ ] `core:datastore`: typed DataStore factory, `JsonDataStoreSerializer`, `safeDataStoreCall`
- [ ] `core:security`: `SecureStore` (Android Keystore / iOS Keychain)
- [ ] `core:observability`: Kermit setup, `CrashReporter` + `Analytics` interfaces with logging-only implementations

**Verify:** `safeApiCall` tests (success, error envelope, non-envelope error, platform exceptions) pass on JVM + iOS, the empty `AppDatabase` opens on device + simulator, and a `SecureStore` round-trip works on both platforms.

---

## Phase 5: DI & app wiring ⏳

Goal: a build-time-checked Koin graph (`kmp-di-koin`).

- [ ] One `@Module @ComponentScan @Configuration` class in every core module
- [ ] `@KoinApplication` + `initKoin` in `:composeApp`
- [ ] Start Koin in `Application.onCreate` (Android) and `iOSApp.init` (iOS)
- [ ] Entry installers collected from Koin into `NavDisplay`
- [ ] Confirm the Koin compiler plugin API and update `kmp-di-koin` if it differs

**Verify:** removing a binding fails `./gradlew :composeApp:build`, and both apps start with Koin running.

---

## Phase 6: Testing infrastructure ⏳

Goal: tests are cheap to write in every layer (`kmp-unit-testing`, `kmp-integration-testing`, `kmp-ui-testing`).

- [ ] `core:testing`: test `AppDispatchers`, fixed/advanceable `Clock`, Turbine + Kotest assertions wired into `commonTest`
- [ ] Android host + device tests and iOS simulator tests enabled by convention plugins, with the `*UiTest`/`*IntegrationTest` host filter
- [ ] In-memory Room test builder (`expect`/`actual`) and a `MockEngine` helper
- [ ] A sample UI test with `runComposeUiTest` running on device + simulator

**Verify:** `allTests` (host + iOS) and `connectedAndroidDeviceTest` all pass.

---

## Phase 7: Quality gates ⏳

Goal: the rules from the skills are enforced by the build, not only in review.

- [ ] Detekt custom rules, if the skills need any (ktlint and Detekt themselves moved to Phase 1)
- [ ] Konsist architecture tests (layer imports, naming, `internal` DTOs)
- [ ] A Gradle dependency-rule check that applies the `kmp-module-structure` matrix
- [ ] Kover coverage + create the `kmp-kover-setup` skill
- [ ] Lefthook pre-commit hooks (format, lint) + Conventional Commits check
- [ ] `./gradlew check` aggregates all of the above

**Verify:** each gate fails on a deliberate violation, and `./gradlew check` passes on a clean tree.

---

## Phase 8: Reference feature `articles` ⏳

Goal: one feature built end to end exactly as the template prescribes, to copy from later.

- [ ] `feature:articles:{domain,data,presentation,testing}` following the `kmp-mobile-app-template` checklist
- [ ] Offline-first pagination (Room source of truth, `refresh`/`loadNextPage`, Mutex, page-state table)
- [ ] List + detail screens with a cross-feature route key in `core:navigation`
- [ ] Every test required by template §5, plus a DB migration test
- [ ] Fix every skill that turns out wrong during the build

**Verify:** the definition of done (template §6) passes in full, and the feature works offline after the first load on both platforms.

---

## Phase 9: CI/CD ⏳

- [ ] GitHub Actions: `check` + host tests on Linux, iOS simulator tests on macOS, Android device tests on an emulator
- [ ] Gradle and Kotlin/Native caches
- [ ] Renovate for dependency updates
- [ ] release-please for versioning and the changelog

**Verify:** a PR runs every job and passes, and a failing test or lint blocks the merge.

---

## Phase 10: Documentation tooling & template hand-off ⏳

- [ ] Dokka 2 API docs (public API only, `.internal` packages suppressed, source links)
- [ ] Module-graph task (Mermaid), kept in sync with `docs/ARCHITECTURE.md`
- [ ] "Start a new project from this template" guide (rename package/app id, strip `articles`)
- [ ] Final consistency review of skills, docs and code

**Verify:** a fresh clone followed by the guide produces a renamed, building app on both platforms.
