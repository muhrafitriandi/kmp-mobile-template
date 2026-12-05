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
| 1 | Build logic & version catalog | ✅ approved 2026-12-01 |
| 2 | App modules: `:composeApp` + `:androidApp` + iOS | ✅ approved 2026-12-01 |
| 3 | Core foundation: common, presentation, navigation | ✅ approved 2026-12-01 |
| 4 | Core data & platform foundation | ✅ approved 2026-12-01 |
| 5 | DI & app wiring | ✅ approved 2026-12-02 |
| 6 | Testing infrastructure | ✅ approved 2026-12-02 |
| 7 | Quality gates | ✅ approved 2026-12-02 |
| 8 | Design system | ✅ |
| 9 | Reference feature: `articles` | ✅ approved 2026-12-03 |
| 10 | CI/CD | ✅ approved 2026-12-03 |
| 11 | Documentation tooling & template hand-off | 🔄 |

---

## Phase 0: Documentation & skills preparation ✅ (approved 2026-12-01)

Goal: a consistent, non-overlapping set of skills and docs that describe the target architecture. **No code.**

- [x] Review every skill in `.claude/skills`
  - [x] Remove the 19 Android-only `android-*` skills (11 duplicated a `kmp-*` skill) and `kmp-migration-analyzer`
- [x] Make `kmp-project-conventions` the single source of truth for the stack (frontmatter, foundation-only, KMP-only stack)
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

## Phase 1: Build logic & version catalog ✅ (approved 2026-12-01)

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

## Phase 2: App modules: `:composeApp` + `:androidApp` + iOS ✅ (approved 2026-12-01)

Goal: the target app-module layout from ADR 0001, built with convention plugins.

- [x] Rename `:shared` → `:composeApp` (package `com.yandey.kmplate`, iOS framework `ComposeApp`)
- [x] Keep `cmp.application` (+ `android.device.test`) on the renamed module and point `:androidApp` at `projects.composeApp` (plugins already applied in Phase 1)
- [x] Point `iosApp` (Xcode build phase, imports) at the `ComposeApp` framework; app name `KMPlate` and bundle id `com.yandey.kmplate` in `Config.xcconfig`
- [x] Delete the wizard sample (`Greeting`, `Platform`, sample drawable, `1 + 2` placeholder tests); `App()` is a placeholder screen until Phase 3
- [x] Fix the `:androidApp` lint warnings from the wizard resources (`mipmap-anydpi`, `drawable`, monochrome icon)
- [x] Update the run/test commands in `README.md` and `CLAUDE.md`

**Verify:** `./gradlew :androidApp:assembleDebug`, `./gradlew :composeApp:allTests`, and the iOS app builds and launches in Xcode.

---

## Phase 3: Core foundation: common, presentation, navigation ✅ (approved 2026-12-01)

Goal: the non-visual building blocks every later phase uses (`kmp-module-structure`). The design system waits for its own spec (Phase 8, owner decision 2026-12-01).

- [x] `core:common`: `Result` + helpers, `Error`, `DataError` (`Remote`/`Network`/`Api`/`Local`), validation rules, `AppDispatchers` (`Clock` is the standard `kotlin.time.Clock`; its Koin binding comes in Phase 5)
- [x] `core:presentation`: `MviViewModel`, `ObserveEffects`, `UiText`, `FormField`, `DataError.toMessage()`, shared strings, `DeviceConfiguration`
- [x] `core:navigation`: `NavRoute`, every route (one sealed group per feature in `route/`), `Navigator`, `NavigationHost`
- [x] `:composeApp`: root `App()` with `MaterialTheme` + `NavDisplay`, `BackStackNavigator`, unknown-route fallback and a placeholder start screen (`AppTheme` replaces `MaterialTheme` in Phase 8)
- [x] Confirm the Navigation 3 KMP API and update `kmp-navigation` if it differs
- [x] `cmp.library` derives each module's Compose resources package from its path (`com.yandey.kmplate.<module>.generated.resources`)
- [x] Revision (owner review 2026-12-01): navigation mechanics (`NavigationHost`, `BackStackNavigator`, unknown-route screen, key registration) live in `core:navigation`; `:composeApp` only decides the start key and the installers. Each `EntryInstaller` registers its own route keys.
- [x] Revision 2 (owner review 2026-12-01, after re-studying AdvancedMultiModularArchitecture): routes implement `NavRoute` and all live in `core:navigation`; features expose `<feature>Entries(navigator)` called from `App()` (no `EntryInstaller`); routes without an entry are refused instead of showing an unknown-route screen

**Verify:** both apps show the placeholder screen through `NavDisplay`, `@Preview`s render in Android Studio, and the unit tests of `core:common`, `core:presentation` and `:composeApp` pass on JVM + iOS.

---

## Phase 4: Core data & platform foundation ✅ (approved 2026-12-01)

Goal: storage, networking and platform services, each behind a `commonMain` API.

- [x] `core:network`: `createHttpClient` (timeouts, safe retries, logging per environment), `BaseResponse` envelope, `safeApiCall`/`safeRawApiCall` (+ Android/iOS actuals), `CommonHeaders` + header providers, `NetworkConfig` from BuildKonfig
- [x] `core:network`: `ConnectivityObserver` (Android + iOS); certificate pinning hooks (off by default, `NetworkConfig.certificatePins`), `TokenProvider` interface
- [x] `core:database`: builders for both platforms (bundled driver, IO dispatcher), schema export. `AppDatabase` moved to Phase 9: Room 3 needs at least one entity (owner decision 2026-12-01)
- [x] `core:database`: `safeDbCall`
- [x] `core:datastore`: typed DataStore factory, `JsonDataStoreSerializer`, `safeDataStoreCall`
- [x] `core:security`: `SecureStore` (Android Keystore AES-GCM / iOS Keychain), one contract test run on both platforms
- [x] `core:observability`: Kermit setup, `CrashReporter` + `Analytics` interfaces with logging-only implementations

**Verify:** `safeApiCall` tests (success, error envelope, non-envelope error, platform exceptions) pass on JVM + iOS, DataStore works on a real file system, and a `SecureStore` round-trip works on both platforms (device + simulator).

---

## Phase 5: DI & app wiring ✅ (approved 2026-12-02)

Goal: a build-time-checked Koin graph (`kmp-di-koin`).

- [x] One `@Module @ComponentScan @Configuration` class in every core module that binds something (`common`, `observability`, `network`, `security`); `database`, `datastore`, `presentation` and `navigation` get theirs with their first binding (owner decision 2026-12-01)
- [x] `@KoinApplication` + `initKoin` in `:composeApp`, `SignedOutTokenProvider` until an auth feature exists
- [x] Start Koin in `Application.onCreate` (Android) and `iOSApp.init` (iOS)
- [x] Confirm the Koin compiler plugin API and update `kmp-di-koin` if it differs
- [x] Log severity per environment (`<ENV>_CORE_OBSERVABILITY_MIN_LOG_SEVERITY_STRING`), `KoinGraphTest` on device

**Verify:** removing a binding fails the `:composeApp` build (`KOIN-D001`), `KoinGraphTest` passes on a device, and both apps start with Koin running.

---

## Phase 6: Testing infrastructure ✅ (approved 2026-12-02)

Goal: tests are cheap to write in every layer (`kmp-unit-testing`, `kmp-integration-testing`, `kmp-ui-testing`).

- [x] `core:testing`: `TestAppDispatchers`, `TestClock` (fixed/advanceable), Turbine + coroutines-test via `core:testing`; Kotest assertions in every module's `commonTest` (`kmp.library`)
- [x] Android host + device tests and iOS simulator tests enabled by convention plugins, with the `*UiTest`/`*IntegrationTest` host filter (`compose.ui.test` opt-in plugin for UI tests, applied by `cmp.feature` and `:composeApp`)
- [ ] In-memory Room test builder (`expect`/`actual`) and a `MockEngine` helper (`TestServer`/`testHttpClient` moved from `core:network` tests) — green on the Android emulator; iOS simulator run pending (needs macOS)
- [ ] A sample UI test with `runComposeUiTest` running on device + simulator (`AppUiTest`) — green on the Android emulator; iOS simulator run pending (needs macOS)
- [x] Existing tests migrated from `kotlin.test` assertions to Kotest assertions (owner rule: code follows the skills); `room` runs KSP on test compilations

**Verify:** `allTests` (host + iOS) and `connectedAndroidDeviceTest` all pass.

---

## Phase 7: Quality gates ✅ (approved 2026-12-02)

Goal: the rules from the skills are enforced by the build, not only in review.

- [x] Detekt custom rules, if the skills need any: **none needed**. Those rules (dispatchers, clock, `GlobalScope`, `runCatching`, naming, layer imports) are Konsist tests; `detekt.yml` adds JVM `src/test` to the test excludes
- [x] Konsist architecture tests in `:architecture-test` (`konsist` plugin): packages mirror modules, coding rules, `…Impl`/ViewModel/use-case naming, layer imports, `internal` DTOs, plus a guard that the scope isn't empty
- [x] A Gradle dependency-rule check that applies the `kmp-module-structure` matrix: `checkModuleDependencies` per module (`DependencyRules` + `DependencyRulesTest`)
- [x] Kover coverage + the `kmp-kover-setup` skill: one 70% line floor on the merged report in `:coverage`, per-module reports for monitoring, documented device-only exclusions (owner decision 2026-12-02); header-provider tests added
- [ ] Lefthook pre-commit hooks (format, lint) + Conventional Commits check: `lefthook.yml` (pre-commit format + Detekt, commit-msg, pre-push `check`) and `config/git/check-commit-msg.sh` (14 cases verified); hooks not run yet because Lefthook isn't installed on the dev machine
- [x] `./gradlew check` aggregates all of the above

**Verify:** each gate fails on a deliberate violation, and `./gradlew check` passes on a clean tree.

### Environment developer experience (owner request 2026-12-02, before Phase 8)

Keep the single `buildkonfig.flavor` switch (ADR 0004 addendum), make running each environment easy on both platforms (`kmp-build-logic` [Environments](../.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod)).

- [x] Unknown or wrongly cased environment fails with the allowed keys and where to set them
- [x] Android: `runDebug` (install + launch) and shared `.run/` configurations `androidApp DEV|QA|PROD`; per-environment package, app name and BuildKonfig values verified from the built APKs
- [ ] Android: launch through the `.run/` configurations on a device (the emulator was offline to adb during the session)
- [x] iOS: `{Dev,QA,Prod}.xcconfig` generated from `AppEnvironment` and drift-checked in `check`
- [ ] iOS: `Debug-/Release-<Env>` configurations, `KMPlate Dev|QA|Prod` schemes, environment passed to Gradle; built and run in Xcode (needs macOS)

---

## Phase 8: Design system ✅

Goal: `core:designsystem` built from a design system spec the owner wrote and approved first (owner decision 2026-12-01).

- [x] Design system spec written at the owner's request (2026-12-02): `docs/design-system/`, an interactive playground. It covers Material 3 Expressive tokens (seed color → light/dark roles with Kotlin export, type, shape, elevation, spacing, state layers, motion) and 29 components. Each component has every parameter as a control, a live preview, the Kotlin call, its interaction states and an API table. Component names describe look or function (`PillButton`, `BoxButton`, …); `scripts/spec.js` is the API contract. Also published as a private page.
- [x] Round 2 (owner request 2026-12-02):
  - configurable typography playground (fonts, scale, line height, tracking, weights, emphasized offset, per-role overrides; live on every component; `Type.kt` export)
  - extended success/warning/info colors (`AppTheme.extendedColors`)
  - 14 custom components beyond the M3 catalog (`Shimmer`, `ShimmerTemplate`, `CornerBadge`, `Avatar`, `AvatarGroup`, `StatusTag`, `InlineBanner`, `EmptyState`, `SectionHeader`, `QuantityStepper`, `RatingBar`, `StepIndicator`, `CodeInput`, `SearchField`)
- [x] Round 3 (owner request 2026-12-02):
  - `CurrencyField` for any currency (16 presets, every format rule overridable, Natural/Cents input, live typing in the preview) on a shared `MoneyFormat` (money as `Long` minor units)
  - 14 more custom components (`PhoneField`, `PasswordStrengthMeter`, `CalendarStrip`, `ColorSwatchPicker`, `ExpandableSection`, `SwipeRevealRow`, `Timeline`, `StatCard`, `UsageBar`, `Countdown`, `CouponTicket`, `ReceiptSummary`, `FileAttachment`, `ChatBubble`)
  - 58 components in total
- [x] Theme: seed or brand color (owner request 2026-12-02):
  - `colorSource` Seed/Brand, optional brand secondary/tertiary
  - Exact / Accessible / Tonal brand fidelity, on-color choice, M3 contrast levels
  - contrast report (light + dark), `Color.kt` export for either mode
  - `PhoneField` gains `supportingText`
  - Follow-up: brand fidelity applies to light **and** dark (Accessible checks the primary as a fill and as text on each scheme's background); light/dark samples side by side; `surface / primary` contrast row
- [x] Spec reviewed and approved by the owner (2026-12-02): build with **Seed `#6750A4`**. Delivered in four batches, each reviewed (8a–8d)
- [x] `kmp-compose-components` points at the spec as the API contract, with the naming rule; `LoadingOverlay` replaces `AppLoadingOverlay` in the skills
- [x] **8a** foundation + Buttons:
  - `core:designsystem` module (`cmp.library` + `compose.ui.test` + new opt-in `spec.parity`)
  - `AppTheme` (`ThemeMode`, dynamic color on Android 12+, `MaterialExpressiveTheme` + expressive motion), `AppTheme.extendedColors`
  - `Color.kt` / `Type.kt` generated by the spec's own exporters; shape, spacing, elevation and state tokens
  - `AppIcons`: 69 Material Symbols Rounded vectors (Apache-2.0) bundled as resources
  - `MoneyFormat` + `Currency` (16 presets, `Long` minor units)
  - `PillButton`, `BoxButton`, `CircleIconButton`, `SquareIconButton`, `SegmentedControl`, `FloatingButton`, with previews per state
- [x] Parity tests (`androidHostTest`):
  - `DesignSystemSpecParityTest`: every implemented component has every spec parameter and callback; enums match entries and order (a renamed parameter / enum entry was shown to fail)
  - `TokensParityTest`: sizes, style colors per toggle state, typography, spacing and corner radii equal `spec.js` / `tokens.css`
- [x] `ButtonsUiTest` green on the Android emulator (7/7, 2026-12-03); iOS simulator run pending (needs macOS). Fixed two component bugs the first run exposed:
  - `SegmentedControl` passed its icon as M3's `activeContent`: selected segments lost the check, and the empty slot kept M3's label-offset animation from settling (Compose never idle). Icons now go to `inactiveContent`, as in the spec
  - `FloatingButton` had no accessible name while expanded (M3 clears the label's semantics). It now always sets `contentDescription ?: text`; the test checks the collapse by width
- [x] **8b** text inputs + selection (17 components, 2026-12-03):
  - `InputField`, `PasswordField`, `CurrencyField` (on `MoneyFormat`), `PhoneField` (`PhoneCountry` + mask), `PasswordStrengthMeter`, `CodeInput`, `SearchField` on a shared `InputFieldCore`
  - `Chip`, `LabeledCheckbox`, `LabeledRadioButton`, `LabeledSwitch`, `ValueSlider`, `RangeValueSlider`, `PopupMenu`, `CalendarStrip` (kotlinx-datetime), `ColorSwatchPicker`, `RatingBar`, with previews per state
  - Spec: `kotlinOnly` parameters for what a control can't express (`valueRange`, `eventDates`, `onCurrencyClick`; owner decision 2026-12-03), shown in the API table and checked by the parity test
  - Parity tests cover all 23 components, slider track heights and phone countries; unit tests for strength scoring, phone mask offsets, week and rating math; `designsystem` strings in `composeResources`
  - `TextInputsUiTest` + `SelectionUiTest` green on the Android emulator; iOS simulator run pending (needs macOS)
  - Test names without spaces (D8 and Kotlin/Native reject them), incl. `MoneyFormatTest`, so the module's device tests build at all
- [x] **8c** containment, navigation, communication (17 components, 2026-12-03):
  - `ContentCard`, `ListRow`, `Separator`, `ConfirmDialog`, `BottomSheet`, `TopBar`, `BottomNavBar` (`NavItem`), `TabBar` (`TabItem`)
  - `MessageBar`, `ProgressBar`, `ProgressRing`, `MorphLoader`, `LoadingOverlay`, `CountBadge`
  - Custom (owner pick 2026-12-03): `InlineBanner`, `EmptyState`, `SectionHeader`, on a shared `StatusTone` color table (reused by `StatusTag` in 8d)
  - Spec: `kotlinOnly` callbacks the playground can't express (TopBar navigation + `scrollBehavior`, MessageBar action/dismiss, banner/empty-state/section-header actions); `Orientation` is Compose's own enum, so its entries follow Compose's order (Vertical, Horizontal)
  - Parity tests cover all 40 components, the StatusTone roles (light + dark) and TopBar title styles; `ComponentColorsDefaultsTest` checks every `<Name>Defaults.colors` argument lands in its own field; unit test for the 999+ badge cap
  - `ContainmentUiTest`, `NavigationUiTest`, `CommunicationUiTest` green on the Android emulator (71 device tests in the module); iOS simulator run pending (needs macOS)
  - Known limit: a non-clickable `ListRow` can't go below M3's fixed 16 dp inset (`shortcut:` comment in `ListRow.kt`)
- [x] **8d** remaining custom components (18, 2026-12-03):
  - Identity and status: `StatusTag` (on `StatusTone`), `Avatar` (presence via `stateDescription`), `AvatarGroup` ("+N", read as one group)
  - Input and flow: `QuantityStepper`, `StepIndicator`, `Timeline` (shared step states), `ExpandableSection`, `SwipeRevealRow` (full swipe runs the first action; every action is also a screen-reader custom action)
  - Data: `StatCard` (sparkline), `UsageBar`, `Countdown` (stateless: the caller ticks `remaining`), `ReceiptSummary` and `StatCard` money on `MoneyFormat`
  - Commerce and messaging: `CouponTicket` (notched ticket shape), `FileAttachment`, `ChatBubble`, `CornerBadge`, `Shimmer` + `ShimmerTemplate` (one shared sweep, `animated = false` for reduced motion)
- Spec (owner decisions 2026-12-03): Shimmer `cornerRadius` is Kotlin `cornerShape`; SwipeRevealRow `progress` is `previewOnly` (a playground-only control the snippet, API table and parity test skip); ReceiptSummary takes `discount` / `serviceFee` / `tax` amounts from the caller (`kotlinOnly`, no percent math); other `kotlinOnly`: Avatar `image`/`icon`/`contentDescription`, StatCard `sparkline`, SwipeRevealRow `content`
  - Parity tests cover all 58 components and fail when the spec gains one without Kotlin; `CustomComponentTokensParityTest` checks Avatar sizes and presence colors (light + dark), StatusTag and QuantityStepper sizes, file type tints and the shared tone tables
  - Unit tests for stepper bounds, step states, stat/delta/file-size/countdown/receipt/usage formatting, sparkline, shimmer band, bubble corners and swipe settling; `CustomInteractionUiTest` + `CustomDisplayUiTest` green on the Android emulator (105 device tests in the module); iOS simulator run pending (needs macOS)
  - Kover: nested lambda classes of component files (`*Kt$*`) are excluded with their file, as composables already were
  - Known limits (`shortcut:` comments): the `ChatBubble` tail is the small corner only; `ReceiptSummary` row labels are fixed ("Discount", no percentage)
- [x] `:composeApp` switches from `MaterialTheme` to `AppTheme` (`App()` and the `HomeScreen` preview); `AppUiTest` green, the Android app renders on the emulator. iOS app run pending (needs macOS)

**Verify:** every component has a preview per state, and both apps render with `AppTheme`.

---

## Phase 9: Reference feature `articles` ✅ (approved 2026-12-03; iOS simulator run still to do on a Mac)

Goal: one feature built end to end exactly as the template prescribes, to copy from later.

- [x] `core:database`: `AppDatabase` with the first entities (moved from Phase 4), opened on device (simulator pending, needs macOS)
- [x] `ArticlesRoute.List` becomes the start route; delete the placeholders `HomeRoute` (`core:navigation`) and `:composeApp/home` (`homeEntries`, `HomeScreen`)
- [x] `feature:articles:{domain,data,presentation,testing}` following the `kmp-project-conventions` checklist
- [x] Offline-first pagination (Room source of truth, `refresh`/`loadNextPage`, Mutex, page-state table)
- [x] List + detail screens with their `ArticlesRoute` group in `core:navigation`
- [x] Every test required by `kmp-project-conventions` [Testing requirements](../.claude/skills/kmp-project-conventions/SKILL.md#5-testing-requirements), plus a DB migration test (Android host + emulator; iOS simulator pending, needs macOS)
- [x] Fix every skill that turns out wrong during the build
- [x] **9a** data side (2026-12-03; owner decisions: public Spaceflight News API v4 as the backend, two batches, a real v1→v2 migration example):
  - `AppDatabase` v2 (`articles`, then `article_page_state` by auto-migration), both schemas exported; `CoreDatabaseModule` + platform bindings; placeholder `TestDatabase` removed
  - `feature:articles:domain` (`Article`, `ArticleFeed`, `ArticlesError`, `ArticleRepository`, 4 use cases), `:data` (remote on `safeRawApiCall`, local on `safeDbCall`, mappers, `ArticleRepositoryImpl` with Mutex and a 15-minute cache lifetime kept in the page-state row), `:testing` (`FakeArticleRepository`, `anArticle()`)
  - Tests: use cases; repository (refresh, append, end of list, fresh/stale/future cache, errors, one-at-a-time); mappers; remote data source on MockEngine; DAO + 1→2 migration on the emulator (`core:testing` gains `testDatabasePath` / `fileDatabaseBuilder`); iOS simulator pending
  - `env.properties` base URLs point at `https://api.spaceflightnewsapi.net/` (local file: other clones and CI set the same)
- [x] **9b** UI side (2026-12-03; owner decision: `PullToRefresh` becomes design-system component 59):
  - `PullToRefresh` in spec, playground and Kotlin (+ parity, UI test); `ArticlesRoute { List, Detail(articleId: Long) }` replaces `HomeRoute`; `:composeApp/home` removed
  - `feature:articles:presentation`: list (pull to refresh, load more near the end, shimmer, empty and full-screen error with retry, offline message) and detail (cache only, not-found state, read on site); Coil images
  - Tests: both ViewModels and the UI mapper on the host; list, detail and `PullToRefresh` UI tests and `AppUiTest` (real graph, fake repository) on the emulator; merged coverage 81.9%
  - Checked by hand on the emulator (dev): list, load more, detail, airplane mode shows the cache and the offline message

**Verify:** the definition of done (`kmp-project-conventions` [Definition of done](../.claude/skills/kmp-project-conventions/SKILL.md#6-definition-of-done-for-a-feature-pr)) passes in full, and the feature works offline after the first load on both platforms.

---

## Phase 10: CI/CD ✅ (approved 2026-12-03; Renovate install and the iOS item still open)

- [x] GitHub Actions: one `ci` job on Linux (host tests, Detekt, debug build); Lint, Konsist, Kover, device and iOS tests run in the local pre-push `check` (owner decision 2026-12-03)
- [x] Gradle cache (`gradle/actions/setup-gradle`, written only from `main`); no Kotlin/Native cache, because CI has no iOS job
- [ ] Renovate for dependency updates: `renovate.json` in place; open until the Renovate GitHub App is installed and its Dependency Dashboard appears (owner step, README [CI](../README.md#ci))
- Verified on GitHub 2026-12-03: `ci` green on `main` and PRs; `main` protected with `ci` required (admins not enforced, so the release PR can be merged); Actions may open PRs; throwaway draft PR #5 with one failing assertion → `ci` failed in `:core:common:testAndroidHostTest`, merge state BLOCKED, then closed and the branch deleted; release-please opened PR #4 `release 1.1.0` (CHANGELOG, `project-version-name` and `MARKETING_VERSION` bumped)
- Status 2026-12-03 (owner decisions: env values from repo Variables, every job on every PR, release-please for version + changelog only): `ci.yml`, `release-please.yml`, `release-please-config.json`, `renovate.json` written; the env-var path checked locally (prod release build with `env.properties` removed). Items stay open until the first GitHub run passes (needs the README [CI](../README.md#ci) setup and a push). Owner 2026-12-03: CI slimmed to one fast `ci` job (unit tests, Detekt, debug build); device, iOS, lint and coverage stay local (pre-push `check`), so the iOS-environments item stays open until run on a Mac.
- [x] release-please for versioning and the changelog
- [ ] iOS environments: Xcode configurations per environment (`Debug-Dev`, `Release-Prod`, …) passing `-Pbuildkonfig.flavor=$APP_ENV` (`kmp-build-logic` [Environments](../.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod)). Moved from Phase 2 (owner decision 2026-12-01), needs Xcode on a Mac.

**Verify:** a PR runs every job and passes, and a failing test or lint blocks the merge.

---

## Phase 11: Documentation tooling & template hand-off 🔄

- [x] Dokka 2 API docs (public API only, `.internal` packages suppressed, source links): Dokka 2.3.0 in `kmp.library`, aggregated by the new `:documentation` module (`./gradlew :documentation:dokkaGenerate`, 12 shipped modules, links to `<repo>/tree/main/<module>/src`; repo URL in the catalog as `project-repository-url`). Dokka compiles `commonMain` metadata, which exposed a real bug: `core:datastore` used Okio's `FileSystem.SYSTEM` in common code (not in Okio's common API), now an `expect`/`actual` `systemFileSystem`
- [x] Module-graph task (Mermaid), kept in sync with `docs/ARCHITECTURE.md`: `checkModuleDependencies` also writes each module's main edges; `generateModuleGraph` renders them between markers in `ARCHITECTURE.md`, `checkModuleGraph` in `check` fails on drift (verified by removing an edge). Pure renderer with `ModuleGraphTest`
- [x] "Start a new project from this template" guide (rename package/app id, strip `articles`): `docs/NEW_PROJECT.md` + `scripts/rename-template.sh` (owner decision: guide + script). Verified on a scratch copy: rename to `com.acme.demo` / "Acme Demo", no `kmplate` left in paths or text, `ktlintFormat` + `:androidApp:assembleDebug check` green. Replacing `articles` is a checklist (it needs your first feature: Room needs an entity, the app a start route), not run end to end. Renamed iOS app pending (needs macOS)
- [x] Final consistency review of skills, docs and code: backticked names in skills/docs checked against the code; fixed the `App…`-prefixed adaptive layouts and their package (`compose-adaptive-layouts`), the stale CI claim in `kmp-project-conventions`, the `kmp-build-logic` plugin map and reference layout (Dokka, `documentation`, `spec.parity`, `dependency/`, `ios/`), the `kmp-module-structure` module map, README layout/test commands and CLAUDE.md. Still untracked: `docs/adr/0001–0004` and `docs/research/` (linked from docs; the owner commits them)

**Verify:** a fresh clone followed by the guide produces a renamed, building app on both platforms.
