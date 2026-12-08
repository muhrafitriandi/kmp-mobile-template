# Roadmap

The long-term improvement plan for KMPlate, the KMP mobile template (Android + iOS). Foundation v1 (Phases 0–11) is built. This roadmap takes it to a production-ready, developer-friendly foundation: each phase builds on the ones before it, so nothing gets reworked. **Scope: foundation only.** Product capabilities (analytics or crash vendors, payments, maps, remote config, …) stay out of scope, and each one gets added later through an ADR.

## How to use this file

- Work on **one phase at a time**. A phase starts only after the previous one is approved.
- Tick a task (`- [x]`) only when it is done **and** verified. Add the date when a phase is approved.
- Each phase ends with a **Verify** list. All of it must pass before asking for approval.
- Every phase also updates the skills it touches (`node scripts/check-skills.mjs`) and keeps `./gradlew check` green.
- Every new library needs an ADR (`docs/adr/`) and a version-catalog entry, even when it is debug-only or Android-only.
- **Tickets, branches and PRs.** Every task has a ticket ID `KMP-<phase><nn>` (`KMP-1201` is Phase 12, task 1). It gets its own branch `KMP-<id>-<short-name>` and its own pull request. A branch starts from `main`, or from the branch it depends on; then its PR targets that branch and says so, and the PRs merge in that order. A phase ends with a `KMP-<phase>xx` close-out PR that ticks this file.
- Rules and conventions live in the skills (`.claude/skills/README.md`) and in [ARCHITECTURE.md](ARCHITECTURE.md). This file only tracks the plan and progress.

**Status legend:** ✅ done · 🔄 in progress / awaiting approval · ⏳ not started

| # | Phase | Depends on | Status |
| --- | --- | --- | --- |
| 0–11 | [Foundation v1](#foundation-v1-phases-011) | | ✅ |
| 12 | [Close-out & release safety](#phase-12-close-out--release-safety) | 0–11 | ✅ 2026-12-05 (owner steps open) |
| 13 | [CI parity & iOS verification](#phase-13-ci-parity--ios-verification) | 12 | ✅ 2026-12-08 |
| 14 | [Interaction safety: spam clicks, duplicate and concurrent requests](#phase-14-interaction-safety-spam-clicks-duplicate-and-concurrent-requests) | 13 | ✅ 2026-12-05 |
| 15 | [Shared helpers & previews](#phase-15-shared-helpers--previews) | 14 | ✅ 2026-12-05 (owner steps open) |
| 16 | [Network developer tooling & DI decision](#phase-16-network-developer-tooling--di-decision) | 14 | ✅ 2026-12-05 (owner steps open) |
| 17 | [App shell & platform integration](#phase-17-app-shell--platform-integration) | 14, 16 | ✅ 2026-12-05 (owner steps open) |
| 18 | [Feature scaffolding & second reference feature `settings`](#phase-18-feature-scaffolding--second-reference-feature-settings) | 15, 17 | ✅ 2026-12-05 (owner steps open) |
| 19 | [Localization & accessibility](#phase-19-localization--accessibility) | 15, 18 | ✅ 2026-12-08 (owner steps open) |
| 20 | [Session & auth foundation](#phase-20-session--auth-foundation) | 14, 17, 18 | ⏳ |
| 21 | [Performance & build health](#phase-21-performance--build-health) | 16, 17 | ✅ 2026-12-08 (owner steps open) |
| 22 | [Testing depth](#phase-22-testing-depth) | 13, 15 | ✅ 2026-12-08 (owner steps open) |
| 23 | [Release engineering](#phase-23-release-engineering) | 12, 13, 21 | ✅ 2026-12-08 (owner steps open) |

Phase numbers continue after v1, so older references ("Phase 8", "Phase 9") stay valid.

---

## Foundation v1 (Phases 0–11)

The detailed v1 log is in git history (`docs/ROADMAP.md` before this rewrite).

| # | Phase | Result | Status |
| --- | --- | --- | --- |
| 0 | Documentation & skills | Consistent `kmp-*` skills, ARCHITECTURE, ADR 0001–0004 | ✅ 2026-12-01 |
| 1 | Build logic & version catalog | Convention plugins, `buildkonfig.flavor` environments, ktlint + Detekt | ✅ 2026-12-01 |
| 2 | App modules | `:androidApp` + `:composeApp` + `iosApp` | ✅ 2026-12-01 |
| 3 | Core foundation | `core:common`, `core:presentation`, `core:navigation` (Navigation 3) | ✅ 2026-12-01 |
| 4 | Core data & platform | `core:network`, `database`, `datastore`, `security`, `observability` | ✅ 2026-12-01 |
| 5 | DI & app wiring | Koin annotations + compiler plugin, graph checked at build time | ✅ 2026-12-02 |
| 6 | Testing infrastructure | `core:testing`, host / device / simulator source sets | ✅ 2026-12-02 |
| 7 | Quality gates | Konsist, dependency-rule check, Kover floor, Lefthook | ✅ 2026-12-02 |
| 8 | Design system | `core:designsystem` from the spec, 59 components, parity tests | ✅ |
| 9 | Reference feature `articles` | Offline-first list + detail on the Spaceflight News API | ✅ 2026-12-03 |
| 10 | CI/CD | `ci` job, release-please, Renovate config | ✅ 2026-12-03 |
| 11 | Documentation tooling & hand-off | Dokka, module graph, `NEW_PROJECT.md` + rename script | ✅ 2026-12-05 |

### Carried-over open items

These came out of v1 and are closed by the phase named:

- [ ] iOS simulator runs: in-memory Room and `MockEngine` helpers, `AppUiTest`, design-system UI tests, `articles` tests (Phase 13)
- [ ] iOS environments: `Debug-/Release-<Env>` configurations and the `KMPlate Dev|QA|Prod` schemes built and run in Xcode (Phase 13)
- [ ] Renamed iOS app from `scripts/rename-template.sh` builds (Phase 13)
- [ ] Android: launch through the `.run/` configurations on a device (owner step, Phase 12)
- [ ] Renovate GitHub App installed and its Dependency Dashboard visible (owner step, Phase 12)
- [ ] `lefthook install` run once and the hooks seen working (owner step, Phase 12)

---

## Phase 12: Close-out & release safety ✅

Goal: fix the real defects found in the audit before anything builds on them, and close Phase 11.

Why first: these are cheap fixes. The release build has never run, and every later phase relies on a correct baseline.

- [x] **Release build actually works** (KMP-1201): `./gradlew :androidApp:assembleRelease -Pbuildkonfig.flavor=prod` runs R8 with no missing-class warnings, and `mapping.txt` shows every class reached by reflection kept by its library's own rules (kotlinx.serialization serializers, Room's `AppDatabase_Impl`; Koin and Ktor use no reflection here). No custom rule was needed; `proguard-rules.pro` now says so. The on-device smoke test is an owner step below
- [x] **Backup rules** (KMP-1202): `dataExtractionRules` (API 31+) and `fullBackupContent` exclude the `SecureStore` prefs and `app.db*`; DataStore settings are still backed up. Android Lint validates both files
- [x] **Delete `AppAndroidPreview`** in `MainActivity` (KMP-1203)
- [x] **iOS launch screen:** every target configuration (`Debug-/Release-Dev|QA|Prod`) sets `INFOPLIST_KEY_UILaunchScreen_Generation = YES`, so iOS gets a `UILaunchScreen` entry and runs full screen. No change needed; Phase 17 gives it the app's colors
- [x] **Busy flags survive cancellation** (KMP-1205): the resets run in `finally`, with a test that cancels both calls
- [x] **Build speed** (KMP-1206): `org.gradle.parallel=true` in the root `gradle.properties`. `./gradlew check --rerun-tasks --no-build-cache` on 4 cores: with the configuration cache no difference (84–109 s serial, 84–128 s parallel: a cache hit already runs tasks in parallel); without it 159/165 s → 94/105 s
- [x] **Docs drift** (KMP-1207): ARCHITECTURE.md marks the settings DataStore as planned (Phase 18)
- [ ] Owner steps: install Lefthook (`lefthook install`) and the Renovate GitHub App; launch the `.run/` configurations on a device; install the prod release APK and smoke-test the articles flow (list, detail, offline); `adb shell bmgr backupnow` + restore shows the secure prefs and `app.db` excluded
- [x] Phase 11 approved

**Verify:** a signed or unsigned prod release APK runs the articles flow on a device, `adb backup`/`bmgr` excludes the secure prefs, `./gradlew check` passes, and the parallel build time is recorded. Done here: `./gradlew check` on every branch, the prod release build and its mapping, the build times. The two device checks need a device (this was built in a container without KVM) and are listed in the owner steps.

---

## Phase 13: CI parity & iOS verification ✅

Goal: every rule is enforced on every PR, and iOS is verified by a machine, not "pending, needs macOS".

Why here: every later phase touches shared code. Without iOS in CI, each one would leave another "iOS pending" item. The rules are also only enforced by a local `check` that Lefthook doesn't run yet.

- [x] Linux `ci` job also runs the cheap JVM gates (KMP-1301: the job runs the whole `./gradlew check`): `ktlintCheck`, Android Lint, `:architecture-test:test` (Konsist), `:coverage:koverVerify`, `checkModuleGraph`. Measure the extra minutes. If the job gets too slow, split it into parallel jobs instead of dropping gates
- [x] macOS job (KMP-1302 / KMP-1303 / KMP-1304: `ios.yml`, nightly + by hand + PRs labelled `ios`; tests on a booted simulator with Keychain entitlements): `iosSimulatorArm64Test` for every module, plus `xcodebuild build` for the `KMPlate Dev` scheme. Trigger is an **owner decision** because macOS runners cost about 10× Linux minutes: proposed nightly + `workflow_dispatch` + PRs labelled `ios`
- [x] Kotlin/Native caches (`~/.konan`) cached in the macOS job
- [x] Close every carried-over "needs macOS" item above (tests, Xcode configurations, renamed iOS app: the nightly `renamed ios app` job)
- [x] Update `kmp-project-conventions` [Testing requirements](../.claude/skills/kmp-project-conventions/SKILL.md#5-testing-requirements) and README [CI](../README.md#ci) to the new split

**Verify:** a deliberate ktlint, Konsist and iOS-only test failure each fail CI, and a green run shows iOS tests and the Xcode build.
Done here:
- **iOS-only failures fail CI:** the iOS runs on #54 failed on `SecureStoreTest` (Keychain) and `PullToRefreshUiTest`, which pass on the JVM.
- **The green run:** run 48030494752 (KMP-1304) shows the simulator tests of every module and the `KMPlate Dev` Xcode build. The nightly `renamed ios app` job passed (run 47811424122).
- **ktlint and Konsist:** they fail `./gradlew check`. Two Konsist rules were broken on purpose on 2026-12-08, and both failed. The `ci` job runs `check`.

Owner step:
- [ ] Break a ktlint rule on a throwaway PR and watch the `ci` job fail

---

## Phase 14: Interaction safety: spam clicks, duplicate and concurrent requests ✅

Goal: rapid taps, double submits and concurrent callers are safe by default, in the base classes, not by each feature remembering a flag.

Why here: every feature after this copies the pattern, so the base has to be right first. The audit found:
- `MviViewModel` has no in-flight guard. `ArticleListViewModel` guards with ad-hoc state flags.
- `BackStackNavigator` drops the same route twice, but two *different* rows tapped quickly push two screens.
- No single-flight helper exists.
- `TokenProvider` asks for single-flight refresh, and nothing proves it.

Approach: guard **where the work is**, in three layers, not with a global click debounce in every component (see [Decisions](#decisions-and-not-adopted)).

- [x] **ViewModel** (KMP-1401): two `MviViewModel` helpers, keyed per action, each with a unit test. `isRunning(key)` lets one action skip while another runs
  - `launchSingle(key) { … }`: ignores the call while a job with that key is running. The default for submit, refresh, load more and retry
  - `launchLatest(key) { … }`: cancels the previous job. For search and filter input
  - Busy flags stay in `UiState` only to *show* progress, not to guard
- [x] **Navigation** (KMP-1402, 300 ms default window): `BackStackNavigator` ignores a second `goTo` within a short window after a push, using an injected monotonic `TimeSource` so tests can control it. This covers two different rows tapped at once. `goBack` is not throttled
- [x] **Data** (KMP-1403, used by the articles refresh in KMP-1405): `SingleFlight<K, V>` in `core:common` (Mutex + map of `Deferred`), so concurrent callers of the same key share one call; failures and cancellation are not cached. Used for the articles refresh so two screens refreshing at once make one request. Tests cover concurrency, failure and cancellation
- [x] **Submissions** (KMP-1401): rule in `kmp-presentation-mvi`: the submit button is `enabled = !state.isSubmitting`, *and* the event goes through `launchSingle`. The UI flag alone is too late for two taps within one frame
- [x] **Token refresh** (KMP-1404): Ktor's `Auth` plugin already shares one refresh between concurrent 401s; `TokenRefreshTest` proves it (5 requests → 1 refresh, all retried; a refused refresh fails all after 1 refresh) and the `TokenProvider` KDoc says so. Original task: an integration test on `TestServer`: N concurrent requests get 401 → `TokenProvider.refresh()` runs once and every request retries with the new token. If Ktor's `Auth` plugin already guarantees this, the `TokenProvider` KDoc says so; otherwise the implementation contract requires `SingleFlight`
- [x] Migrate `articles` to the helpers (KMP-1405: `launchSingle` for refresh and load more, `canLoadMore` → `hasMore`); Konsist `viewModels_guardWithLaunchSingle_neverWithABusyFlag`. Konsist rule if a pattern is mechanically checkable (e.g. no `if (state.value.is…) return` guards)
- [x] Skills: `kmp-presentation-mvi`, `kmp-navigation`, `kmp-data-layer`, `kotlin-coroutines` (plus `kmp-network`, `kmp-compose-architecture`, `kmp-ui-testing`)

**Verify:** ViewModel tests fire `Refresh` / `LoadMore` / `ArticleClicked` twice in one dispatcher tick and see one use-case call or one effect. A UI test double-taps two rows and sees one detail screen. The 401 test passes on JVM + iOS.
Done here: the ViewModel and navigator tests and the 401 test pass on the JVM (`./gradlew check`). `AppUiTest` taps two rows in one frame (`mainClock.autoAdvance = false`) and expects one detail screen; it and the 401 test run on iOS through the `ios` workflow (Phase 13) once both are merged, and on a device with `connectedAndroidDeviceTest`.

---

## Phase 15: Shared helpers & previews ✅

Goal: remove the boilerplate that every screen and component repeats, and let developers see screens at every font scale, screen size and theme.

Why here: it uses Phase 14's helpers, and it settles the shapes before Phase 18 generates a second feature from them.

Previews: `PreviewWrapper`, `PreviewLightDark`, `PreviewFontScale` and `PreviewScreenSizes` are all in common code in Compose Multiplatform 1.12.2 (checked in the iOS klib).
- [x] An `AppPreviewWrapper` (`@PreviewWrapper`) in `core:designsystem` (KMP-1501: 103 previews in 61 files migrated; Konsist `previews_useAppPreviewWrapper_neverAnInlineTheme`), so previews drop the 110 inline `AppTheme(dynamicColor = false) { … }` wrappers. Check first that Android Studio renders it for `commonMain` previews; fall back to a `PreviewTheme { }` composable if it doesn't
- [x] Screens (KMP-1501): `@PreviewScreenSizes`, `@PreviewFontScale` and `@PreviewLightDark` on the content state of each screen (`articles` list + detail); other states keep one plain `@Preview`
- [x] Components (KMP-1501): `@PreviewLightDark` + `@PreviewFontScale` on one representative preview per component, not on every variant (that would be hundreds of renders)
- [x] Rule in `kmp-compose-components` / `kmp-compose-architecture` (KMP-1501): which preview set goes where

Helpers, added only with a real caller:
- [x] Cache policy (KMP-1502): `isFresh(refreshedAt, ttl, clock)` in `core:common`, taken out of `ArticleRepositoryImpl` with its clock-skew rule (a future `refreshedAt` counts as stale). Every offline-first repository needs it
- [x] `Result` gaps in `core:common` that real code needs (`getOrElse`, `errorOrNull`), with tests (KMP-1503: `getOrElse` for `loadNextPage`; `errorOrNull` has no caller, so it isn't added)
- [x] **No** extra `orEmpty()`-style extensions (KMP-1504, with Konsist `dataMappers_neverRepeatDtoDefaults`): the stdlib already covers `String?`/`List?`/`Map?`, and the data layer's rule is defaults in DTOs plus `explicitNulls = false`. Write that rule into `kmp-data-layer` so features don't add `?: ""` chains in mappers

**Verify:** every screen preview renders at each font scale, size and theme in Android Studio, `DesignSystemSpecParityTest` still passes, and the articles repository uses the shared cache policy.
Done here: `./gradlew check` (including `DesignSystemSpecParityTest`) and the articles repository on `isFresh`. Owner steps:
- [ ] Open a few component previews and `ArticleListContentPreview` in Android Studio and check that `AppPreviewWrapper` themes them in every light/dark, font-scale and screen-size variant. If Studio doesn't apply `@PreviewWrapper` to `commonMain` previews, fall back to a `PreviewTheme { }` composable (the roadmap's plan B)
- [ ] The `ios` workflow compiles `@PreviewWrapper` in `commonMain` for iOS (nightly, or label #21 `ios` once the workflow is on `main`)

---

## Phase 16: Network developer tooling & DI decision ✅

Goal: developers can inspect every API call, and the DI approach for networking is decided on evidence.

Why here: networking is stable after Phase 14. ADR 0006 also covers the Android-only libraries Phases 17 and 21 need.

- [x] **ADR 0005: Koin annotations stay, including for Ktor** (KMP-1601: compile time with vs. without the plugin is within noise, 8.1–9.9 s for 8 modules). The case for the DSL doesn't hold here:
  - Koin runs through the Koin **Compiler Plugin** (a Kotlin compiler plugin, no KSP or kapt; KSP is used by Room only), so there is no annotation-processing pass to save.
  - `HttpClient` is already one `@Single` provider around `createHttpClient`, and Ktor's own config DSL lives inside that factory.
  - The DSL would lose the build-time graph check (`KOIN-D001`) and mix two DI styles.
  - Ktor's type-safe routing is a server feature and doesn't apply to the client.

  Record compile times with and without the plugin as evidence, and the condition that would reopen the decision
- [x] **ADR 0006: Android-only libraries in the Android shell** (KMP-1602). Debug tooling and platform integration (Chucker, `core-splashscreen`, `profileinstaller` / baseline profiles) may live in `:androidApp` only, never in `commonMain`, each listed in the ADR
- [x] **Chucker** (KMP-1603; `debugImplementation` only, because `library-no-op` still ships stub classes; the hook is `List<okhttp3.Interceptor>` in the Android `httpClientEngine`, and `:androidApp` adds `NetworkInspectionModule` with `module<T>()`). Original plan, Android, debug builds: `debugImplementation` of Chucker and `releaseImplementation` of its `library-no-op`, added to the OkHttp engine through a hook in `core:network` `androidMain`. KMP library modules have no build types, so the interceptor comes from `:androidApp`. Spike first: how `:androidApp` hands it over without breaking Koin compile safety (the `@KoinApplication` lives in `:composeApp`). The HTTP log redaction stays as it is
- [x] **iOS inspection** (KMP-1604): iOS has no Chucker. The documented path is a proxy (Proxyman / Charles) plus the existing Kermit network logs at debug level. A KMP inspector library is only considered through an ADR, if one is actively maintained
- [x] **Proxy on Android** (KMP-1604): `network_security_config` in `androidApp/src/debug` with `<debug-overrides>` trusting user CAs, so Proxyman/Charles work on debug builds and release stays strict
- [x] **Certificate pins from the environment** (KMP-1605: `none` = off, because the build rejects blank values; otherwise at least two pins, checked at startup): wire `<ENV>_CORE_NETWORK_CERT_PINS_STRING` in `NetworkConfig.fromBuildKonfig()` (today only the KDoc describes it), off when empty, with a test
- [x] Skills: `kmp-network`, `kmp-di-koin`, `kmp-build-logic`; README section "Inspecting network traffic"

**Verify:** a debug build shows the articles calls in Chucker's notification. The release APK has no Chucker classes (`apkanalyzer`). A prod build with a wrong pin fails the request with a typed error.
Done here: the release APK's dex has 0 Chucker classes (the debug APK has 294); `OkHttpEngineTest` proves a bound interceptor sees every request; `NetworkConfigTest` covers the pin format; the merged release manifest has no network security config. Owner steps:
- [ ] Install a debug build: the articles calls appear in Chucker's notification, and in Proxyman/Charles with its CA installed
- [ ] A prod build with a wrong pin fails the articles request (`DataError.Network.UNKNOWN` from `SSLPeerUnverifiedException`)
- [ ] Add `<ENV>_CORE_NETWORK_CERT_PINS_STRING=none` to every local `env.properties` (and, optionally, the repository Variables)

---

## Phase 17: App shell & platform integration ✅

Goal: the app behaves like a production app at its edges: crashes are reported, startup is branded, links open screens, process death is survived.

Why here: it needs ADR 0006 (splash) and the stable navigator from Phase 14.

- [x] **Uncaught exceptions → `CrashReporter`** (KMP-1701: `UncaughtExceptionReporter.install()` in `initKoin`, installed once): Android default `Thread.UncaughtExceptionHandler` (chaining the previous one), iOS `setUnhandledExceptionHook`; a vendor still comes later through an ADR
- [x] **Breadcrumbs** (KMP-1702: `NavigationHost(onRouteShown)`, `NavRoute.breadcrumb()`): navigation changes and refused routes logged to `CrashReporter.log`
- [x] **StrictMode** (KMP-1703: `enableDebugChecks()`, a no-op in release) in Android debug builds (disk/network on main thread, leaked closeables)
- [x] **Splash** (KMP-1704; `SplashColorsParityTest` keeps the colors equal to the design system): `core-splashscreen` on Android (`installSplashScreen`), and the iOS launch screen with the app's colors
- [x] **Deep links** (KMP-1705; `DeepLinkInbox` buffers a link that starts the app, `replaceStack` never empties the stack):
  - `DeepLinkParser` in `core:navigation` turns a URL into a `NavRoute` list; each feature registers its own parser, and unknown links fall back to the start route
  - Android: an intent-filter, handled both on cold start and through `onNewIntent`
  - iOS: a URL scheme handled through `onOpenURL`
  - Example: `kmplate://articles/{id}`. Universal / App Links wait for a real domain (owner decision)
- [x] **Process death** (KMP-1706: `ProcessDeathUiTest` with `StateRestorationTester` and a fresh `ViewModelStoreOwner`): a device test under "don't keep activities" restores the back stack and the detail screen. `SavedStateHandle` holds only what isn't in the route
- [x] Skills: `kmp-navigation` (deep links), `kmp-presentation-mvi` (process death)

**Verify:** a forced crash is logged through `CrashReporter` on both platforms, `adb shell am start -d kmplate://articles/1` and `xcrun simctl openurl` open the detail, and the process-death test passes.
Done here: `./gradlew check` on every branch; host tests for the hook (`UncaughtExceptionReporterTest`), breadcrumbs (`BreadcrumbTest`), deep-link parsing (`DeepLinkTest`, `ArticlesDeepLinksTest`, `replaceStack`) and the splash colors; the device/simulator tests (`NavigationHostUiTest`, `ProcessDeathUiTest`) compile for both platforms. Owner steps:
- [ ] Force a crash on both platforms: the `CrashReporter` log shows the exception after the `Screen:` breadcrumbs
- [ ] `adb shell am start -W -a android.intent.action.VIEW -d "kmplate://articles/1"` (cold and warm) and `xcrun simctl openurl booted "kmplate://articles/1"` open the detail with the list under it
- [ ] `./gradlew connectedAndroidDeviceTest` on an emulator, and "Don't keep activities" by hand: the detail comes back
- [ ] Both splash screens show the app's background color, light and dark

---

## Phase 18: Feature scaffolding & second reference feature `settings` ✅

Goal: a new feature starts from a generator, not from copying `articles` by hand. A second real feature proves the conventions and helpers hold beyond one example.

Why here: the helpers from Phases 14–15 and the shell from Phase 17 are stable. Generating code earlier would bake in shapes that were about to change.

- [x] `scripts/new-feature.sh <name>` (KMP-1801; reads the base package from the code, fails loudly on a missing anchor) generates:
  - the four modules with their build files and the `settings.gradle.kts` includes
  - one `@Module @ComponentScan @Configuration` class per module
  - the route group in `core:navigation` and its `RouteSerializers` line
  - `<name>Entries`, an empty Contract / ViewModel / Entry / Screen, and test stubs
  - the coverage entry, and the regenerated module graph

  The generated tree passes `./gradlew check` untouched
- [x] `feature:settings` (KMP-1802; `AppInfo` with an `ENVIRONMENT` field generated for every BuildKonfig, `App()` waits for the stored theme), generated with the script:
  - theme mode and dynamic color in a typed DataStore store (first real use of `core:datastore`, with its Koin module)
  - `AppTheme` in `:composeApp` reads it through a use case
  - shows the app version and environment
- [x] Cross-feature navigation (KMP-1803, with an `AppUiTest` E2E): a settings action in the articles top bar, through `core:navigation` routes only
- [x] Review the Phase 14–15 helpers against two features (KMP-1804: all kept; `launchLatest` now used by settings; table in `ARCHITECTURE.md`): keep, adjust or remove each one (rule of three for anything new)
- [x] Update `docs/NEW_PROJECT.md` (KMP-1805; the steps to delete `settings` were followed on a scratch copy) (generate the first feature, then delete `articles` and/or `settings`), `kmp-module-structure` and the `kmp-project-conventions` checklist

**Verify:** `new-feature.sh demo` followed by `./gradlew check` passes (the module is removed afterwards). The theme choice survives an app restart on both platforms.
Done here: `new-feature.sh demo` + `./gradlew check` passed and `demo` was removed; `settings` itself came from the script; host tests for the store mapping, repository, use cases and both ViewModels; `AppSettingsStoreIntegrationTest`, `SettingsHomeUiTest` and the `AppUiTest` cases compile for iOS. Base: KMP-1800 (#41) merges the open Phase 12–17 branches. Owner steps:
- [ ] On both platforms: choose Dark, kill the app, start it: dark from the first frame
- [ ] `./gradlew connectedAndroidDeviceTest` (store integration test, settings UI test, `AppUiTest`)

---

## Phase 19: Localization & accessibility ✅

Goal: the template proves a second language, locale-aware formatting and accessibility rules, instead of just claiming them.

Why here: settings (Phase 18) gives the language choice a home, and the font-scale previews (Phase 15) exist.

- [x] A second locale (KMP-1901; `values-in` is a copy because Android can report Indonesian as `in`; `LocalizationTest` checks every key in both) (`values-id`, Indonesian) for `core:presentation`, `core:designsystem` and both features, and `CFBundleLocalizations` in iOS `Info.plist`, so iOS offers the language
- [x] Locale-aware date and number formatting (KMP-1902: `LocaleFormat` in `core:designsystem`, `LocaleFormatTest` passes on the JVM and the iOS simulator) behind an `expect`/`actual` formatter (kotlinx-datetime has no localized month names). Removes the `shortcut:` comments in `ArticleUiMapper` (English months) and `RatingBar` (decimal separator)
- [x] RTL (KMP-1903: `@PreviewRtl`, `RatingBar` mirrored, nine auto-mirrored icons guarded by `DirectionalIconsTest`): `@Preview(locale = "ar")` on the screens and directional components; mirror `RatingBar` (its `shortcut:` comment)
- [x] `Accept-Language` follows the app's locale (`AcceptLanguageHeaderProvider`; KMP-1904: `AppLanguages` sends a supported language only)
- [ ] Optional, owner decision: per-app language from settings (Android 13 `localeConfig`, iOS per-app language in Settings)
- [x] Accessibility (KMP-1905 / KMP-1906: emulator workflow `android-device.yml`; `enablePlatformAccessibilityChecks()` in every UI test, enforced by `CodingRulesTest`; touch targets fixed in five components; ADR 0007):
  - audit touch targets (48 dp minimum) and content descriptions in both features
  - turn on `enableAccessibilityChecks()` in the Android device UI tests
  - check the screens at `@PreviewFontScale` 2.0 (owner step below: previews need Android Studio)
- [x] Skills: `kmp-compose-components` (strings, RTL, a11y), `kmp-presentation-mvi` (formatting)

**Verify:** both apps switch to Indonesian with the device language, the dates are localized, the RTL previews render mirrored, and the device UI tests pass with accessibility checks on.
Done here:
- **Device UI tests with accessibility checks on:** Android device run 48037170234 (KMP-1906) is green on a Pixel 7 Pro emulator.
- **Dates localized:** `LocaleFormatTest` expects "Dec 3, 2026" and "3 Des 2026" and passes on Android and iOS.
- **Every string in both languages:** `LocalizationTest` (Konsist) checks the keys of every `values` folder and the iOS `CFBundleLocalizations`.

The per-app language stays an owner decision. Owner steps:
- [ ] Set the device language to Indonesian on Android and iOS: both apps show Indonesian (on Android also check a device that reports `in`)
- [ ] Open the RTL and `@PreviewFontScale` previews in Android Studio: mirrored layouts, nothing clipped at 2.0
- [ ] Accept or reject [ADR 0007](adr/0007-android-test-libraries-in-test-code.md) (an Android-only test library in test code)
- [ ] Choose how often `android-device.yml` runs (now nightly, by hand and on PRs labelled `android-device`)

---

## Phase 20: Session & auth foundation ⏳

Goal: the plumbing every app with accounts needs: a session, token refresh, expiry handling and a clean logout. No vendor and no product UI.

**Owner decision gate:** start only if the template should ship auth plumbing; otherwise this phase moves to "not adopted". Decide too whether a reference sign-in screen against a fake backend (MockEngine in `dev`) is wanted.

Why here: it needs single-flight (Phase 14), navigation events (Phase 17) and stores (Phase 18).

- [ ] `SessionStore` on `SecureStore` (access and refresh tokens, expiry), and a real `TokenProvider` replacing `SignedOutTokenProvider`; refresh is single-flight; `BaseResponse.token` feeds it
- [ ] Session expiry: a refresh failure or a 401 after refresh emits a session-expired event; the app calls `replaceAll` to the sign-in route
- [ ] Logout cleanup: a `UserDataCleaner` multibinding (database, DataStore, `SecureStore`, in-memory caches), so a new store can't forget to clear itself; `CrashReporter.setUserId` set and cleared
- [ ] Contract tests for the session flow on JVM + iOS; `kmp-network`, `kmp-data-layer` and `kmp-error-handling` skills updated

**Verify:** concurrent requests with an expired token refresh once. A refused refresh lands on sign-in with all user data cleared, on both platforms.

---

## Phase 21: Performance & build health ✅

Goal: measured startup, rendering and build times, optimized only where the numbers show a problem.

Why here: it measures the finished shell (Phases 16–17), so nothing gets optimized twice.

- [x] Compose compiler reports (KMP-2101: all 228 restartable composables are skippable; the unstable classes are ViewModels, the Activity and the navigator, which are never parameters, so no stability config) and metrics behind an opt-in flag (`-Pcompose.reports=true`) in the convention plugin. Add a stability config file only if the reports show unstable classes that cause real recomposition
- [x] Baseline profiles (KMP-2106: median cold start 1340 ms with the profile vs 1444 ms without on the CI emulator, −7 %, so the profile stays) (ADR 0006): a `:baselineprofile` module with Macrobenchmark journeys (startup, scrolling the article list) and `profileinstaller` in `:androidApp`. Measure startup before and after
- [x] Kotlin/Native (KMP-2104 / KMP-2105, `docs/BUILD_TIMES.md`: `cacheKind=none` changed iOS test time by 2 %, noise, so nothing tuned): measure `linkDebugFrameworkIosSimulatorArm64` and Xcode build time; tune `kotlin.native.cacheKind` and incremental native compilation only if it pays off
- [x] Release APK/AAB size (KMP-2103: `scripts/app-size.mjs`, 6860 KiB and 20 723 method references, warning above +5 %) and method count reported in CI, so regressions are visible
- [x] Build-time baseline (KMP-2104: `docs/BUILD_TIMES.md`) (clean, incremental, configuration-cache hit) recorded in `docs/`, re-measured after big dependency upgrades
- [x] Skills: `kmp-build-logic`, `kmp-compose-architecture`

**Verify:** the baseline profile is in the release AAB, startup improves measurably (or the profile is dropped with the numbers), and the metrics flag works on any module.

Done here:
- **The baseline profile is in the release AAB:** `bundleRelease` contains `BUNDLE-METADATA/com.android.tools.build.profiles/baseline.prof` (10.8 KB) and `baseline.profm`.
- **Startup improves measurably:** `baseline-profile.yml` run 48047210883 (API 34 emulator), `timeToInitialDisplayMs` median 1339.5 ms with the profile, 1443.9 ms without.
- **The metrics flag works on any module:** `-Pcompose.reports=true` writes reports for every Compose module (`cmp.library`, `cmp.feature`, `cmp.application`, `android.application.compose`); verified on `:androidApp` and every Compose module (KMP-2101).
- Also: build-logic's ktlint, Detekt and tests now run in `./gradlew check` (KMP-2102).

Owner steps:
- [ ] Run `StartupBenchmarks` on a real low-end device (the emulator numbers are noisy) and keep the profile if it still helps
- [ ] Re-label a PR `baseline-profile` after big UI or dependency changes, so the profile follows the code

---

## Phase 22: Testing depth ✅

Goal: visual regressions and platform contracts are caught automatically.

Why here: CI runs iOS (Phase 13), and the previews are stable (Phase 15), so screenshots won't churn.

- [x] Spike (KMP-2203: not adopted, see "Decisions and not adopted"; no tasks on the KMP library plugin, `commonMain` previews are private): Google's Compose Preview Screenshot Testing (layoutlib on the host JVM, no Robolectric) on the Phase 15 previews. Adopt it only if it works with the AGP KMP library plugin and `commonMain` previews (ADR). Otherwise record why it was rejected
- [x] Contract tests (KMP-2201: `PlatformEngineContractIntegrationTest`, `ConnectivityObserverContractTest`, `PlatformInfoContractIntegrationTest`, `DynamicColorSchemeUiTest`, `UncaughtExceptionHookTest`; the existing `JsonDataStoreIntegrationTest` and `LocaleFormatTest` cover the file system and the formatter; table in `kmp-integration-testing`) for every `expect`/`actual` pair that has behavior (`systemFileSystem`, `ConnectivityObserver`, platform error mapping, date formatter), run on Android device and iOS simulator
- [x] Flaky-test policy (KMP-2202: `org.gradle.test-retry` on CI only, `scripts/flaky-tests.mjs` report, `CodingRulesTest` requires an issue on every `@Ignore`; ADR 0008): quarantine tag, retry only in CI with a report, an issue for every quarantined test
- [x] Mokkery stays (`kmp-unit-testing`, `kmp-project-conventions`: not in the catalog until a real use) "only for types you don't own", added with its first real use
- [x] Skills: `kmp-ui-testing`, `kmp-integration-testing`, `kmp-unit-testing`

**Verify:** a deliberate one-pixel change fails the screenshot check (if adopted), and the contract tests run on both platforms in CI.

Done here:
- **Screenshot check:** not adopted, so there is no check to fail. In the spike, inside `:androidApp`, a 1 dp padding change did fail `validateDebugScreenshotTest`.
- **Contract tests on both platforms in CI:** Android device run 48047243350 (KMP-2201) is green on the emulator. iOS simulator run 48047243370 (KMP-2201) is green.
- Also: the fix of the iOS `currentLanguageTag` fallback (`en_US` → `en-US`) came out of the contract tests.

Owner steps:
- [ ] Accept or reject [ADR 0008](adr/0008-flaky-tests-retry-on-ci-and-quarantine.md) (one retry on CI)
- [ ] Revisit Compose Preview Screenshot Testing when it supports the KMP library plugin

---

## Phase 23: Release engineering ✅

Goal: a tagged release produces signed, store-ready Android and iOS builds from CI, repeatably.

Why last: it needs the R8 rules (Phase 12), CI on macOS (Phase 13) and baseline profiles (Phase 21).

- [x] Release workflow on a release-please tag (KMP-2301: `release-android.yml`, called from `release-please.yml` because a tag pushed with the workflow token starts no workflow; `AppVersion.code`):
  - signed AAB (keystore from secrets, the existing `ReleaseSigning` env vars)
  - `versionCode` derived from the release version
  - R8 mapping file archived with the release
- [x] iOS (KMP-2302: `release-ios.yml`, `CFBundleVersion` = the Android `versionCode`): `xcodebuild archive` + export with signing from secrets (certificate, profile), artifact attached to the release
- [ ] Optional, owner decision: store upload (Play internal track, TestFlight), through an ADR choosing the tool
- [x] `docs/RELEASE.md` checklist (KMP-2303): environments, versioning, signing secrets, rollback
- [x] `NEW_PROJECT.md` updated (KMP-2303) with the secrets a new app must set

**Verify:** a tag produces a signed AAB and an iOS archive in the GitHub release; the AAB installs through `bundletool` and runs.

Done here:
- **The AAB installs through bundletool and runs:** `release-dry-run` run 48049482744 (KMP-2301). The AAB is built and signed with a throwaway key, passes `jarsigner -verify`, is installed with `bundletool install-apks` on an API 34 emulator and starts with no crash.
- **iOS archive:** `release-dry-run` run 48049842767 (KMP-2302). `** ARCHIVE SUCCEEDED **`, and `Info.plist` has version 1.0.0, build 1000000 and the plain bundle id (unsigned, since the repository has no Apple secrets).
- **A tag puts the files on the GitHub release:** this is wired (`release-please.yml` → both release workflows with `secrets: inherit`), but it can't run until the owner adds the signing secrets. The first real release is the owner step below.

Owner steps:
- [ ] Add the Android and iOS signing secrets ([RELEASE.md](RELEASE.md#signing-secrets)) and the `PROD_*` Variables
- [ ] Merge the next release PR and check that the release has the AAB, the mapping, the IPA and the dSYMs
- [ ] Decide on store upload (Play internal track, TestFlight): an ADR choosing the tool, or keep it manual

---

## Decisions and not adopted

Considered during the roadmap review and rejected for now, each with the reason. Revisit any of them through an ADR.

| Option | Decision | Reason |
| --- | --- | --- |
| Koin DSL for Ktor / networking | Not adopted (ADR 0005, Phase 16) | No KSP pass to save (Koin uses a compiler plugin); the DSL loses the build-time graph check and splits the DI style |
| Global click debounce in every design-system component | Not adopted | It hides double-execution bugs instead of fixing them, delays legitimate fast taps and still misses programmatic triggers. Guards live in the ViewModel, navigator and data layer (Phase 14) |
| More `orEmpty()`-style extensions | Not adopted | The stdlib has them; DTO defaults + `explicitNulls = false` already keep nulls out of mappers |
| Ktor `HttpCache` | Not adopted | Room is the cache (offline-first); two caches would disagree |
| AndroidX Paging 3 | Not adopted yet | The own offline-first pager is small and tested; revisit at the third paginated feature |
| kotlinx.collections.immutable | Not adopted | Strong skipping makes `List` in `UiState` fine; re-check if the Phase 21 metrics show otherwise |
| Roborazzi / Paparazzi | Not adopted | Roborazzi needs Robolectric (the rules forbid it); Phase 22 evaluates a layoutlib-based alternative |
| Compose Preview Screenshot Testing (`com.android.compose.screenshot`) | Not adopted (Phase 22 spike, KMP-2203, 2026-12-08, `0.0.1-alpha16`) | Applied to a module on `com.android.kotlin.multiplatform.library` (`core:designsystem`), it registers no `update`/`validate` tasks at all. It works only in `:androidApp`: there it rendered `PillButton`, and `validateDebugScreenshotTest` failed on a 1 dp padding change. But the `commonMain` previews are `private` in their modules, so each one would be copied into `androidApp/src/screenshotTest`, and `:androidApp` would depend on the cores directly. Still alpha. **Revisit** when the plugin supports the KMP library plugin and `commonMain` previews |
| Orbit, MVIKotlin | Not adopted | `MviViewModel` is about 40 lines and covers the contract |
| Ktorfit | Not adopted | Adds KSP code generation for little gain over plain Ktor calls in data sources |
| SQLDelight | Not adopted | Room 3 is KMP and already in place, with migrations and tests |
| Decompose, Voyager | Not adopted | Navigation 3 (JetBrains KMP) is in place |
| LeakCanary | Optional | Could be added to ADR 0006 if a leak hunt needs it; not part of the baseline |
| Remote config, feature flags, analytics and crash vendors | Out of scope | Product capabilities; the `Analytics` and `CrashReporter` interfaces are the extension points |
