# Roadmap

The long-term improvement plan for KMPlate, the KMP mobile template (Android + iOS). Foundation v1 (Phases 0–11) is built. This roadmap takes it to a production-ready, developer-friendly foundation: each phase builds on the ones before it, so nothing gets reworked. **Scope: foundation only.** Product capabilities (analytics or crash vendors, payments, maps, remote config, …) stay out of scope, and each one gets added later through an ADR.

## How to use this file

- **Approval is per cycle.** The owner approves a cycle's phase list once. Its phases then run one at a time, in order, without a stop between them. Each phase still ends with its close-out PR and Verify evidence. A new cycle waits for the owner's approval before any of its tasks starts.
- Tick a task (`- [x]`) only when it is done **and** verified. Add the date when a phase is approved.
- Each phase ends with a **Verify** list. All of it must pass before asking for approval.
- Every phase also updates the skills it touches (`node scripts/check-skills.mjs`) and keeps `./gradlew check` green.
- Every new library needs an ADR (`docs/adr/`) and a version-catalog entry, even when it is debug-only or Android-only.
- **Tickets, branches and PRs.** Every task has a ticket ID `KMP-<phase><nn>` (`KMP-1201` is Phase 12, task 1). It gets its own branch `KMP-<id>-<short-name>` and its own pull request. A branch starts from `main`, or from the branch it depends on; then its PR targets that branch and says so, and the PRs merge in that order. A phase ends with a `KMP-<phase>xx` close-out PR that ticks this file.
- Rules and conventions live in the skills (`.claude/skills/README.md`) and in [ARCHITECTURE.md](ARCHITECTURE.md). This file only tracks the plan and progress.

**Status legend:** ✅ done · 🔄 in progress / awaiting approval · ⏳ not started · ⛔ skipped (owner decision)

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
| 20 | [Session & auth foundation](#phase-20-session--auth-foundation) | 14, 17, 18 | ⛔ skipped 2026-12-08 (owner decision) |
| 21 | [Performance & build health](#phase-21-performance--build-health) | 16, 17 | ✅ 2026-12-08 (owner steps open) |
| 22 | [Testing depth](#phase-22-testing-depth) | 13, 15 | ✅ 2026-12-08 (owner steps open) |
| 23 | [Release engineering](#phase-23-release-engineering) | 12, 13, 21 | ✅ 2026-12-08 (owner steps open) |

Phase numbers continue after v1, so older references ("Phase 8", "Phase 9") stay valid.

Cycle 3 (Phases 24–35) is done, with owner steps open (merges, ADRs, manual QA): [its plan and status table](#cycle-3-phases-2435-a-foundation-an-engineering-team-builds-on). Cycle 4 (Phases 36–39) is done: [its plan and status table](#cycle-4-phases-3639-code-that-stays-easy-to-change). Cycles 5–7 (Phases 40–47) are done, with owner steps open (merges, ADRs, manual QA): [their plan and status table](#cycles-57-phases-4047-foundations-then-data-and-screens-then-tests). Cycle 8 (Phases 48–53) is done, with owner steps open (merges, ADRs, checks on a phone): [its plan and status table](#cycle-8-phases-4853-first-launch-visible-failures-security). Cycle 9 (Phases 54–58) is in progress: [its plan and status table](#cycle-9-phases-5458-steady-ci-dates-web-pages-leaks-real-settings). Cycle 10 (Phases 60–63) is done, with owner steps open (merges, ADRs, checks on a phone): [its plan and status table](#cycle-10-phases-6063-speed-images-files-language). Cycle 11 (Phases 64–66) is done, with owner steps open (merges, ADRs, checks on a phone): [its plan and status table](#cycle-11-phases-6466-android-versions-removing-data-receiving-files). Cycle 12 (Phases 67–70) is done, with owner steps open (merges, ADRs, checks on a phone): [its plan and status table](#cycle-12-phases-6770-temporary-data-notifications-unlock). Cycle 13 (Phases 71 and 73) is done, with owner steps open (merges, ADR, store details): [its plan and status table](#cycle-13-phases-71-and-73-ready-for-the-stores). Cycle 14 (Phases 78 and 79) is done, with owner steps open (ADR 0050): [its plan and status table](#cycle-14-phases-78-and-79-xcode-26-expired-logins). Cycle 15 (Phase 80) is approved and waits for a stable Koin compiler plugin: [its plan and status table](#cycle-15-phase-80-kotlin-25-and-xcode-27). Cycle 16 (Phase 84) is in progress: [its plan and status table](#cycle-16-phase-84-crash-reports).

---

## Foundation v1 (Phases 0–11)

The detailed v1 log is in git history (`docs/ROADMAP.md` before this rewrite).

| # | Phase | Result | Status |
| --- | --- | --- | --- |
| 0 | Documentation & skills | Consistent `kmp-*` skills, ARCHITECTURE, ADR 0001–0004 | ✅ 2026-12-01 |
| 1 | Build logic & version catalog | Convention plugins, dev/qa/prod environments, ktlint + Detekt | ✅ 2026-12-01 |
| 2 | App modules | `:androidApp` + `:composeApp` + `iosApp` | ✅ 2026-12-01 |
| 3 | Core foundation | `core:common`, `core:presentation`, `core:navigation` (Navigation 3) | ✅ 2026-12-01 |
| 4 | Core data & platform | `core:network`, `database`, `datastore`, `security`, `observability` | ✅ 2026-12-01 |
| 5 | DI & app wiring | Koin annotations + compiler plugin, graph checked at build time | ✅ 2026-12-02 |
| 6 | Testing infrastructure | `core:testing`, host / device / simulator source sets | ✅ 2026-12-02 |
| 7 | Quality gates | Konsist, dependency-rule check, Kover floor, Lefthook | ✅ 2026-12-02 |
| 8 | Design system | `core:designsystem` from the spec, 59 components, parity tests | ✅ |
| 9 | Reference feature `articles` | Offline-first list + detail on the Spaceflight News API | ✅ 2026-12-03 |
| 10 | CI/CD | `ci` job, release-please | ✅ 2026-12-03 |
| 11 | Documentation tooling & hand-off | Dokka, module graph, `NEW_PROJECT.md` + rename script | ✅ 2026-12-05 |

### Carried-over open items

These came out of v1 and are closed by the phase named:

- [ ] iOS simulator runs: in-memory Room and `MockEngine` helpers, `AppUiTest`, design-system UI tests, `articles` tests (Phase 13)
- [ ] iOS environments: `Debug-/Release-<Env>` configurations and the `KMPlate Dev|QA|Prod` schemes built and run in Xcode (Phase 13)
- [ ] Renamed iOS app from `scripts/rename-template.sh` builds (Phase 13)
- ~~Android: launch through the `.run/` configurations on a device (owner step, Phase 12)~~ Superseded: Phase 40 removed the `.run/` configurations; its owner step (run `qaDebug` from Android Studio) replaces this one
- [ ] `lefthook install` run once and the hooks seen working (owner step, Phase 12)

---

## Phase 12: Close-out & release safety ✅

Goal: fix the real defects found in the audit before anything builds on them, and close Phase 11.

Why first: these are cheap fixes. The release build has never run, and every later phase relies on a correct baseline.

- [x] **Release build actually works** (KMP-1201): the prod release build (today `./gradlew :androidApp:assembleProdRelease`) runs R8 with no missing-class warnings, and `mapping.txt` shows every class reached by reflection kept by its library's own rules (kotlinx.serialization serializers, Room's `AppDatabase_Impl`; Koin and Ktor use no reflection here). No custom rule was needed; `proguard-rules.pro` now says so. The on-device smoke test is an owner step below
- [x] **Backup rules** (KMP-1202): `dataExtractionRules` (API 31+) and `fullBackupContent` exclude the `SecureStore` prefs and `app.db*`; DataStore settings are still backed up. Android Lint validates both files
- [x] **Delete `AppAndroidPreview`** in `MainActivity` (KMP-1203)
- [x] **iOS launch screen:** every target configuration (`Debug-/Release-Dev|QA|Prod`) sets `INFOPLIST_KEY_UILaunchScreen_Generation = YES`, so iOS gets a `UILaunchScreen` entry and runs full screen. No change needed; Phase 17 gives it the app's colors
- [x] **Busy flags survive cancellation** (KMP-1205): the resets run in `finally`, with a test that cancels both calls
- [x] **Build speed** (KMP-1206): `org.gradle.parallel=true` in the root `gradle.properties`. `./gradlew check --rerun-tasks --no-build-cache` on 4 cores: with the configuration cache no difference (84–109 s serial, 84–128 s parallel: a cache hit already runs tasks in parallel); without it 159/165 s → 94/105 s
- [x] **Docs drift** (KMP-1207): ARCHITECTURE.md marks the settings DataStore as planned (Phase 18)
- [ ] Owner steps: install Lefthook (`lefthook install`); ~~launch the `.run/` configurations on a device~~ (superseded by Phase 40's owner step); install the prod release APK and smoke-test the articles flow (list, detail, offline); `adb shell bmgr backupnow` + restore shows the secure prefs and `app.db` excluded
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
- [x] **Certificate pins from the environment** (KMP-1605: `none` = off, because the build rejects blank values; otherwise at least two pins, checked at startup): wire `<ENV>_CORE_NETWORK_CERT_PINS_STRING` in `NetworkConfig` (today only the KDoc describes it), off when empty, with a test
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
- [x] `feature:settings` (KMP-1802; `AppInfo` with the environment's name, `App()` waits for the stored theme), generated with the script:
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
- [x] `Accept-Language` follows the app's locale (`AcceptLanguageHeaderProvider`; KMP-1904: `AppLanguage` sends a supported language only)
- [x] Per-app language from settings (approved with Cycle 10, built in Phase 63: KMP-6301)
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

The per-app language came with Phase 63. Owner steps:
- [ ] Set the device language to Indonesian on Android and iOS: both apps show Indonesian (on Android also check a device that reports `in`)
- [ ] Open the RTL and `@PreviewFontScale` previews in Android Studio: mirrored layouts, nothing clipped at 2.0
- [ ] Accept or reject [ADR 0007](adr/0007-android-test-libraries-in-test-code.md) (an Android-only test library in test code)
- [ ] Choose how often `android-device.yml` runs (now nightly, by hand and on PRs labelled `android-device`)

---

## Phase 20: Session & auth foundation ⛔

Skipped by the owner on 2026-12-08. The template is a foundation for any app, not an app with accounts, so it ships neither auth plumbing nor a sample sign-in screen. The extension points stay: `TokenProvider` (bound to `SignedOutTokenProvider`), bearer auth in the `HttpClient`, single-flight token refresh (Phase 14) and `SecureStore`. An app that needs accounts builds its session on them. The original plan is in git history.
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

## Cycle 3 (Phases 24–35): a foundation an engineering team builds on

Proposed 2026-12-08, revised after the owner's reviews of #76 (2026-12-08, 2026-12-09), **approved by the owner on 2026-12-09**. The phases run in order.

**What this cycle is for.** Phases 12–23 made the template safe to ship: CI on both platforms, a release pipeline, interaction safety, localization and accessibility. Cycle 3 is about the code a team writes every day. The aim is that the second, fifth and twentieth feature come out the same shape, are short and need no copy-paste. The rules for every abstraction in it:

- **It earns its place.** It removes repetition that exists today (two features already show it), or it covers something every app built on the template will need (forms, paging, loading/empty/error). "Might be handy one day" is not enough. Initially-unused code is fine **only** when the next app is certain to need it, and then it ships with tests and a skill section, like used code.
- **It is typed and boring.** No reflection, no `Any`-typed registries, no base classes that need generics gymnastics to call. A reader who knows Kotlin understands it without the docs.
- **It is decided once.** Every structural choice gets an ADR first (Phase 25), so later phases implement decisions and don't reopen them.
- **Samples show the patterns, and come out in one step.** Four sample features ship as working references (owner, 2026-12-09):
  - `articles`: offline-first list and detail;
  - `settings`: a typed preference store;
  - `registration`: form validation (Phase 29);
  - `backgroundtasks`: background work (Phase 34).

  Each one uses only the foundation and shows its pattern end to end, with tests. None of them holds logic that the foundation needs, and `scripts/remove-samples.sh` (Phase 30) removes all four so a new app starts from a clean shell.
- **It is enforced.** Each new convention gets a Konsist or Detekt rule in the phase that introduces it, and its skill is updated (`node scripts/check-skills.mjs`).

**Where code goes** (the target layout. Phase 25 writes it into `kmp-module-structure` as a decision table, and the dependency check and Konsist enforce it):

| Kind of code | Home | Must not depend on |
| --- | --- | --- |
| Pure Kotlin building blocks with no platform, I/O or UI: `Result` and its helpers, validation rules and `ValidationError`, coroutine utilities (`SingleFlight`), paging orchestration behind interfaces, cache policy | `core:common`, one package per concern (`result/`, `validation/`, `paging/`, `coroutines/`, …) | anything but the Kotlin stdlib, coroutines, datetime and serialization |
| Platform and I/O plumbing | `core:network` (client, Ktor Resources setup, `safeApiCall`), `core:database`, `core:datastore` (typed stores), `core:security`, `core:observability`, `core:background` (background tasks, Phase 34), `core:platform` (lifecycle, permissions, external intents, Phase 35, only if the owner picks items) | UI modules |
| Visual components: stateless, spec-driven, no screen-state or form types | `core:designsystem` | `core:presentation`, `core:navigation` |
| Screen-state and glue: `MviViewModel` and its helpers, `LoadState`, `UiText`, form state and reducers, default error messages, composables that **bind** state to design-system components (`StatefulContent`, `PagedLazyColumn`, form-field adapters), `UserMessageController` | `core:presentation` | `core:navigation`, any feature |
| Navigation contracts | `core:navigation` | features |
| Test helpers (fakes of core types, dispatchers, `href`, ViewModel and validation harnesses, UI fixtures) | `core:testing` (test source sets only) | features |
| Anything one feature needs | that feature's module, `internal` by default | other features |
| Sample features (`articles`, `settings`, `registration`, `backgroundtasks`) | `feature:<sample>`, under exactly the same rules as any feature | other features, except navigation through `core:navigation` routes. No `core` module or app-shell code may need them: `remove-samples.sh` in CI proves it |

Placement rules:
- Something moves to `core` only when a second feature needs it, or when every app is certain to need it (forms, paging, screen states).
- A `core:common` package that needs a platform API or a dependency outside the list becomes its own module (Phase 25 sets the size and dependency triggers), so `core:common` never becomes a junk drawer.
- Platform differences go behind an interface with a DI binding per platform. `expect`/`actual` is only for small leaf functions.
- When a sample needs something that could be reused (a rule, a state helper, a component), it goes into `core` first, with its own tests, and the sample only uses it. A sample never holds the only copy of a pattern.

**Review checklist: every Cycle 3 PR is checked against it, and the close-out lists any exceptions.**
- **Placement:** follows the table, and nothing generic is left in a feature.
- **Duplication:** no copied logic. A third copy means extracting it.
- **API:** the smallest public surface (documented API in `core`, `internal` in features, no redundant `public`), named and default parameters instead of flag combinations, sealed types for closed sets, no `Any`.
- **Readability:** short functions, names that say what, KDoc on public `core` API saying why.
- **Tests:** at the right level (unit for logic, integration for I/O, UI for screens), with adversarial cases.
- **Enforcement:** the new convention has its Konsist or Detekt rule, its skill section and an updated generator.
- **Consistency:** the same problem is solved the same way as everywhere else, or the old place is migrated in the same phase.

**Order and why.** The owner's priority is maintainability, so the code phases come first. Decide (25). Then build from the network edge up: typed requests (26), domain/data (27), presentation (28), and validation, which needs both (29). Then teach the generator the result (30) and lock it in with gates (31). Supply chain (32) and CI speed (33) don't depend on the code's shape, so they come after it and measure the final code. Background work (34) is a foundation of its own: it builds on the data layer (27), and lands after the generator and gates (30, 31) so it follows every rule from the start. Platform services (35) are optional and owner-gated. Template versioning and the handbook are postponed to a later cycle (owner, 2026-12-09).

| # | Phase | Depends on | Status |
| --- | --- | --- | --- |
| 24 | [Land and stabilize v2](#phase-24-land-and-stabilize-v2) | 12–23 | ✅ 2026-12-09 (owner steps open) |
| 25 | [Architecture review & foundation decisions](#phase-25-architecture-review--foundation-decisions) | 24 | ✅ 2026-12-09 (owner steps open) |
| 26 | [Type-safe networking with Ktor Resources](#phase-26-type-safe-networking-with-ktor-resources) | 25 | ✅ 2026-12-10 (owner steps open) |
| 27 | [Domain & data foundation](#phase-27-domain--data-foundation) | 25, 26 | ✅ done |
| 28 | [Presentation & screen-state foundation](#phase-28-presentation--screen-state-foundation) | 25, 27 | ✅ 2026-12-13 (owner steps open) |
| 29 | [Validation architecture](#phase-29-validation-architecture) | 27, 28 | ✅ 2026-12-13 (owner steps open) |
| 30 | [Scaffolding & sample removal](#phase-30-scaffolding--sample-removal) | 26–29 | ✅ 2026-12-13 (owner steps open) |
| 31 | [Code health gates](#phase-31-code-health-gates) | 26–30 | ✅ 2026-12-13 (owner steps open) |
| 32 | [Supply chain & security baseline](#phase-32-supply-chain--security-baseline) | 23, 24 | ⛔ reverted 2026-12-14 (owner decision, #144) |
| 33 | [CI efficiency](#phase-33-ci-efficiency) | 21, 31 | ✅ 2026-12-15 (owner steps open) |
| 34 | [Background work foundation (WorkManager / BGTaskScheduler)](#phase-34-background-work-foundation-workmanager--bgtaskscheduler) | 27, 30, 31 | ✅ 2026-12-15 (owner steps open) |
| 35 | [Platform services (owner gate per item)](#phase-35-platform-services-owner-gate-per-item) | 27, 28 | ✅ 2026-12-15 (owner steps open) |
| later | [Template lifecycle & engineering handbook](#later-template-lifecycle--engineering-handbook) | 30, 31 | postponed (owner, 2026-12-09 and 2026-12-19) |
---

## Phase 24: Land and stabilize v2 ✅

Goal: everything from Phases 12–23 is on `main`, green on every workflow, and measured again there, before Cycle 3 builds on it.

Why first: the measurements and the code review in Phase 25 must look at `main`, not at a stack of branches.

- [x] One run of each workflow is green on `main`'s code: `ci`, `iOS`, `Android device`, `baseline-profile`, `release-dry-run`. Any failure that only shows on `main` is fixed here. Two merge regressions only showed on `main`:
  - `ci`: an import out of order in `AndroidApplicationConventionPlugin.kt` (KMP-2402, #78)
  - `iOS`: the pull-to-refresh test fix from Phase 13 was undone by the Phase 19 merge (KMP-2406, #82)
  
  Found on the way: adding a second label to a PR cancelled a running `iOS`, `Android device` or `baseline-profile` run (KMP-2405, #81: concurrency moved to the job)
- [x] App-size and build-time baselines (`docs/BUILD_TIMES.md`) re-measured from `main`, and the baseline profile regenerated there (KMP-2404, #80)
- [x] Status table and phase headers match the phase sections. #76 is closed as replaced by #77. Every merged branch is already gone from the remote. Four stale branches are left, and their deletion is an owner step, because Claude's GitHub access here can't delete branches: `KMP-1303-ios-test-fixes` (PR #25 merged), `KMP-1901-indonesian` (a duplicate of #53), `KMP-2105-kn-cache-experiment` and `KMP-2400-roadmap-v3` (#76)
- [x] The Koin compiler plugin warns about Kotlin 2.4.21: no stable plugin release supports it yet (1.2.4 stops at 2.4.20, only 1.3.0-Beta1 has 2.4.21), so the warning is recorded as accepted, with an upgrade trigger ([ADR 0009](adr/0009-koin-compiler-plugin-on-an-unverified-kotlin-patch.md), KMP-2403, #79)

**Verify:** `main` passes each workflow in one run, and the numbers in `docs/BUILD_TIMES.md` and the app-size baseline come from `main`.

Done here (on `main` at e686f28, plus the fix named for each failure):
- **`ci`:** red on `main` (run 48123281803, ktlint). Green with #78 (its own `ci` run). A full local `./gradlew check` on `main` + #78 passes.
- **`iOS`:** red on `main` (run 48242727375, `PullToRefreshUiTest`). Green with #82 (run 48247525120, every simulator test). The `renamed ios app` job passes on `main` itself.
- **`Android device`:** green on `main` (run 48242730064).
- **`baseline-profile`:** green on `main`'s code (run 48244134774 on #80). The profile is regenerated: 29 549 rules. Cold start on the emulator: 1639.1 ms median with the profile, 1647.6 ms without. No measurable gain this time (Phase 21: 1339.5 against 1443.9). Emulator start-up is noisy, so the profile's effect is checked on a real phone (owner step).
- **`release-dry-run`:** `Release Android` run 48244143791 and `Release iOS` run 48244143775 green on `main`'s code (#80).
- **Build times** (local, `main` + #78): full `check` 193 s (was 190 s), no change 3.8 s, incremental 3.2 s / 6.4 s. The clean build without the cache dropped from 56 s to 28 s. Gradle's transform caches survive `clean`, which `BUILD_TIMES.md` now explains. The build itself is no faster.
- **App size** (`ci` app-size job on `main`, run 48123281803): APK 6963.0 KiB, 25 713 dex method references. CI reads this baseline from the latest `main` run.

Owner steps:
- [ ] Merge #78 before #80 (#80 is based on it). #77 goes before this close-out (#83, based on it). #79, #81 and #82 can be merged in any order
- [ ] Delete the four stale branches: `git push origin --delete KMP-1303-ios-test-fixes KMP-1901-indonesian KMP-2105-kn-cache-experiment KMP-2400-roadmap-v3`
- [ ] Check that the first nightly `iOS` and `Android device` runs after the merges are green
- [ ] Measure cold start with and without the profile on a real phone: `./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=Macrobenchmark`. kmp-build-logic keeps the profile "only while it measurably helps". If a real phone shows no gain either, Phase 33 (CI efficiency) decides whether to keep it

---

## Phase 25: Architecture review & foundation decisions ✅

Goal: one written answer per structural question, so Phases 26–31 implement decisions instead of debating them. This phase is mostly ADRs and a review document. Code changes are limited to Konsist rules that pin the decisions.

Why here: building abstractions before deciding their shape is how rework happens.

- [x] **Review** (`docs/reviews/2026-12-foundation-review.md`): every `core` and `feature` module read against the six goals (clean, scalable, reusable, maintainable, readable, best practice). Each finding is listed with its evidence (file, duplication count) and gets a phase number or "won't fix" with a reason (KMP-2501, #84)
- [x] **ADR: use-case contract. Decided by the owner on 2026-12-09: plain classes.** Use cases stay plain `@Factory` classes with `operator fun invoke`, with no `UseCase` / `SuspendUseCase` / `FlowUseCase` base interfaces. The ADR records the trade-offs from the review ([ADR 0010](adr/0010-use-cases-are-plain-classes.md), KMP-2502, #85):
  - interfaces need a family of four to six types, a `Params` class per use case, and lose named and default arguments
  - their cross-cutting hook isn't needed: repositories own dispatchers, the data layer maps errors, and use cases are never mocked
  - the uniform shape is enforced by Konsist instead (Phase 27)
  - a single abstract class for one concern is the fallback if a real cross-cutting need appears
- [x] **ADR: screen-state model** for Phase 28. Options: per-screen flags (today), a generic `LoadState<T>` (`Loading` / `Content` / `Empty` / `Error`), or a hybrid (`LoadState` for the main content, flags for secondary work such as refresh and load-more). Recommendation: the hybrid, because a refresh over cached content is neither "loading" nor "content" ([ADR 0011](adr/0011-screen-state-load-state-plus-flags.md): the hybrid, KMP-2502, #85)
- [x] **ADR: validation architecture** for Phase 29 (the decisions listed in that phase), written before any validation code ([ADR 0012](adr/0012-validation-architecture.md), KMP-2502, #85)
- [x] **ADR: sample features** (owner decision, 2026-12-09: `articles` and `settings` stay, and two samples are added). The ADR fixes ([ADR 0013](adr/0013-sample-features.md), KMP-2502, #85):
  - the rules every sample follows: foundation only, no logic the foundation needs, full tests, and one pattern shown end to end;
  - how the samples are reached: an overflow menu on the articles top bar (Settings, Form validation, Background tasks);
  - what `scripts/remove-samples.sh` removes and what it leaves (an empty-shell start route);
  - which samples the E2E tests and baseline-profile journeys rely on, and how those tests keep their coverage once an app removes the samples
- [x] **ADR: design-system scope.** 59 components include business-specific ones (`ReceiptSummary`, `CouponTicket`, `ChatBubble`, `CalendarStrip`, `StatCard`, `UsageBar`, …). Decide which make up the foundation kit (inputs, buttons, feedback, layout, navigation) and which move to an optional catalog in `docs/design-system` that apps copy when needed. The spec parity tests follow the decision ([ADR 0014](adr/0014-design-system-scope.md), KMP-2502, #85). The 14 business components move to a **compiled** `core:designsystem-catalog` module instead of a copy-in catalog in `docs/design-system`, because uncompiled code breaks unnoticed. This supersedes review finding D-1's "spec's catalog"
- [x] **ADR: module boundaries.** Re-check three trade-offs against a feature being added and removed: feature entities and DAOs in `core:database`, feature routes in `core:navigation`, and no `core:data` / `core:domain`. Keep each one or change it, with the reason ([ADR 0015](adr/0015-module-boundaries.md): the three trade-offs kept, each fenced in, KMP-2502, #85; the `APP_SETTINGS_STORE` qualifier leaves core in Phase 27)
- [x] **ADR: type-safe requests with Ktor Resources** (owner request, carried out in Phase 26). The ADR covers ([ADR 0016](adr/0016-type-safe-requests-with-ktor-resources.md), KMP-2502, #85):
  - adding `ktor-client-resources` (part of Ktor, KMP)
  - where resource classes live and how they're named
  - relative paths under the `defaultRequest` base URL (a base path such as `/api/` is kept), trailing slashes, path versus query parameters, optional parameters
  - several backend hosts (one client per host, as `kmp-network` already says)
  - what Resources doesn't cover: headers and bodies stay on the request builder
- [x] **Placement guide and dependency direction** (KMP-2503, #86):
  - the "Where code goes" table above goes into `kmp-module-structure` and `kmp-project-conventions`, with the placement rules and the review checklist
  - the dependency matrix is tightened to match it: today `core:designsystem` and `core:presentation` may depend on each other either way, and from now on only presentation → designsystem is allowed
  - `core:testing` may use `core:presentation` (needed by the Phase 28–29 harnesses)
  - the size and dependency triggers that split a `core:common` package into its own module are written down
- [x] **ADR: background work** (carried out in Phase 34): the `core:background` module, the task and scheduler API, and where WorkManager may live. [ADR 0006](adr/0006-android-only-libraries-in-the-android-shell.md) keeps Android-only libraries in the app shell, so this ADR either amends 0006 to allow WorkManager in `core:background`'s `androidMain` (recommended: both platform implementations side by side behind one common API, testable in one place) or keeps it in `:androidApp` behind a hook ([ADR 0017](adr/0017-background-work.md): amends ADR 0006, WorkManager in `core:background`'s `androidMain`, KMP-2502, #85)
- [x] **ADR: public API surface.** Kotlin explicit-API mode for `core:*` (every public declaration is intentional and documented), `internal` as the default in features. Konsist rules for both ([ADR 0018](adr/0018-public-api-surface.md), KMP-2502, #85)

**Verify:** every review finding has a phase or a reason, every ADR is accepted or rejected by the owner, and Konsist pins each accepted decision (a deliberate violation fails `check`).

Done here:
- **Review** (#84): 33 findings, each with its evidence and a phase or a reason: 19 go to a phase (25–34), 5 to an ADR, 2 are "won't fix" and 7 "no action", each with its reason.
- **ADRs 0010–0018** (#85): written one commit each, all accepted by the owner on 2026-12-09.
- **Dependency direction** (#86): `core:presentation` → `core:designsystem` only; `core:designsystem` and `core:navigation` use `core:common` only; `core:testing` may use `core:presentation`. `DeviceConfiguration` moved to `core:designsystem` (`layout/`), because the adaptive layouts there would otherwise have needed `core:presentation`. `DependencyRulesTest` covers each pair.
- **Placement guide** (#86): "Where code goes", the placement rules, the `core:common` split triggers (dependency, size: about 600 lines or 10 files, audience) and the review checklist are in `kmp-module-structure`. `kmp-project-conventions` adds golden rule 12 and a definition-of-done line.
- **Konsist pins** for the accepted decisions that describe today's code:
  - `PlacementTest` (#86): `core:common` imports only the stdlib, coroutines, datetime, serialization and Koin annotations, with no platform source sets; `core:designsystem` holds no screen-state or navigation types.
  - `ModuleBoundariesTest` (#87): feature tables in `core.database.<feature>`, used only by that feature's `data`; `core:navigation` imports no feature, one `<Feature>Route` file each (ADR 0015); `androidx.work` / `BackgroundTasks` only in `core:background`'s platform source sets (ADR 0017).
  - A deliberate violation fails each of the 8 rules (3 in `PlacementTest`, 5 in `ModuleBoundariesTest`). `./gradlew check` passes except the `main` ktlint regression that #78 fixes.
  - The other ADRs describe code a later phase writes, and their rules land with it, as each ADR says:

    | ADR | Phase |
    | --- | --- |
    | 0016 | 26 |
    | 0010, plus the qualifier part of 0015 | 27 |
    | 0011 | 28 |
    | 0012 | 29 |
    | 0013, 0014 | 30 |
    | 0018 | 31 |

Review-checklist exceptions: none.

Owner steps:
- [ ] Merge #85 after #79 (it is based on it). Merge #78 before #86, then #87 (based on #86). Merge #84 in any order, and this close-out after #83 (based on it)

---

## Phase 26: Type-safe networking with Ktor Resources ✅

Goal: every HTTP request is built from a typed, `@Serializable` resource class: path, path parameters and query parameters are checked by the compiler. String paths and query-name constants leave the data sources.

Why here: right after the decisions and before Phase 27. Phase 27 rebuilds the remote side of paging, so it should start from typed requests, and no data source gets touched twice. The change is small and contained, which makes it a good first code phase.

- [x] `ktor-client-resources` in the version catalog (`ktor-common` bundle, same `ktor` version) and `install(Resources)` in `createHttpClient`. The `defaultRequest` base URL and the environment config stay as they are (KMP-2601, #89)
- [x] **Convention** (KMP-2601, #89; [ADR 0016](adr/0016-type-safe-requests-with-ktor-resources.md) amended: one file per top-level resource named after it, `remote/resource/Articles.kt`, because ktlint's `filename` rule refuses `<Feature>Resources.kt` for a single class):
  - resources are `internal` in the feature's data module (`remote/resource/<ApiResource>.kt`, one file per top-level resource)
  - one class per endpoint, named after the API resource (`Articles`, `Articles.ById`)
  - nested classes for path hierarchies (`@Resource("{id}") class ById(val parent: Articles, val id: Long)`)
  - query parameters are constructor properties, optional ones with a default or `null`, so they're left out of the URL
  - calls use the typed `client.get(resource)`, `post(resource) { setBody(dto) }` and so on
- [x] **Migrate `articles`** (KMP-2601, #89): `ArticlesEndpoints` is replaced by resources, and `ArticleRemoteDataSourceImpl` calls `client.get(Articles(limit, offset))`. The produced URL is byte-identical to today's (`v4/articles/?limit=20&offset=0`, trailing slash included), proven by a test
- [x] **Testing** (KMP-2601, #89): an `href(resource)` helper in `core:testing` (Ktor's `href` with the client's `ResourcesFormat`), so a test asserts a resource's URL without an `HttpClient`. `TestServer` routes keep matching on the produced path, and each resource has a URL test
- [x] **Konsist** (KMP-2602, #90): no `HttpClient` call with a `String` URL in a data source, no resource class outside a data module, no public resource class. A deliberate violation fails `check`
- [x] `new-feature.sh` emits a resource file instead of an endpoints object. Phase 30 then builds the full generator on it (KMP-2603, #91: opt-in `--remote <path>`, because the script never wrote an endpoints object)
- [x] Skills (KMP-2604, #92): `kmp-network` (the "Endpoints" section and the "a new endpoint" checklist rewritten), `kmp-data-layer` (remote data sources), `kmp-integration-testing` (asserting URLs)

**Verify:** `articles` loads and paginates exactly as before on host tests, an Android device and the iOS simulator. The URL tests pin the old URLs. No string path is left in any data source (Konsist), and `./gradlew check` is green.

Done here:
- **Client** (#89): `install(Resources)` in `createHttpClient`. `ResourcesTest` (`core:network`) pins three things:
  - a resource resolves under the base URL with its own path (`https://api.test.local/api/` + `v1/items/?page=2`);
  - `null` query parameters are left out, and values are encoded;
  - nested path parameters are appended.
- **`articles`** (#89): `ArticlesEndpoints` is gone, and `client.get(Articles(limit = limit, offset = offset))` replaces it. `ArticlesTest` pins `v4/articles/?limit=20&offset=0` byte for byte, and `ArticleRemoteDataSourceImplTest` still checks the full request URL. Host tests, the `Android device` run (48676110570, emulator) and the `iOS` run (48676111113, every simulator test) are green on #89, so the list loads and pages as before. The first `iOS` attempt was cancelled because no macOS runner was free for 15 minutes; the re-run passed.
- **Tests** (#89): `href(resource)` in `core:testing` drops Ktor's leading `/`, so a URL test reads like the `@Resource` path. `testHttpClient` takes a `baseUrl`.
- **Review N-2** (#89): `core:network` may not depend on `core:observability`, so "use `LogTags.NETWORK`" was not possible. The unused duplicate `LogTags.NETWORK` is removed, and `HttpClientDefaults.LOG_TAG` stays the one network tag.
- **Konsist** (#90): `NetworkRequestsTest` has three rules:
  - no string-URL builder from `io.ktor.client.request` in a data module;
  - `@Resource` classes only in a data module's `remote.resource` package;
  - never public.

  A deliberate violation fails each rule. No string path is left in any data source.
- **Generator** (#91): `--remote <path>` writes the resource, its URL test, the serialization plugin and `core:network`. On the way, the generator's output was found failing `check`: the Phase 22 accessibility rule and the Phase 19 locale rule had broken it. Both are fixed, so a generated feature, with or without `--remote`, passes `check` again.
- **Skills** (#92): `kmp-network` "Resources", `kmp-data-layer`, `kmp-integration-testing` "Asserting URLs", `kmp-project-conventions`, `kmp-module-structure`, `kotlin-flows`, `docs/NEW_PROJECT.md`. `check-skills` is OK.

Review-checklist exceptions: none.

Owner steps:
- [ ] Merge #89 → #90 → #91 → #92 → this close-out, in that order (each is based on the one before)

---

## Phase 27: Domain & data foundation ✅

Goal: the code under every feature's domain and data layers is written once, in `core`, and features only add what is specific to them.

Why here: presentation (28) and validation (29) build on these types.

- [x] **Use cases** as decided in Phase 25. With the recommendation: Konsist rules (one public `invoke`, `@Factory`, domain layer, no repository implementation imported), and the skill's "no base interface" section rewritten with the reasons
- [x] **`Result` toolkit, only what callers need:** `zip` / `combine` of several results (a form submit that needs two lookups), `recover` / `recoverCatching`-style mapping of an expected failure, `andThen` for side-effecting steps, and `Flow<Result>` helpers only if Phase 25's review finds the pattern. Each one comes with tests and a usage in live code or the skill. No `Either` library
- [x] **Offline-first paging in `core`:** extract the feature-independent parts of `ArticleRepositoryImpl` (persisted page state with next key and refresh time, refresh and load-more one at a time, single-flight refresh, TTL with the injected `Clock`) into a reusable `OfflineFirstPager<Key, Item>` with a typed page-key strategy (offset, page number, cursor). The orchestration goes in `core:common` (`paging/`) behind two small interfaces (a remote page source and a local page store), so it needs neither Room nor Ktor. Each feature implements the interfaces with its own DAO and resource. Proven by tests with two different fake sources. `articles` uses it. Paging 3 stays not adopted (decision table)
- [x] **Typed stores:** one generic `KeyValueStore<T>` shape on top of `DataStore` + `JsonDataStoreSerializer`, so a new preference store is a data class, a default and one binding. `settings`' appearance store moves onto it, and it has its own integration tests on both platforms
- [x] **Time and identifiers:** Konsist forbids `Clock.System` outside the DI modules (the injected `Clock` is already the convention), and value classes for IDs in domain models (`ArticleId`) if the Phase 25 review shows mixed-up `Long`s
- [x] **Data-layer helpers:** `safeApiCall`, `safeDbCall` and `safeDataStoreCall` share one error-mapping shape. Unify their names and contracts where they differ, without merging their platform-specific catches
- [x] Skills: `kmp-clean-architecture`, `kmp-data-layer`, `kmp-error-handling`

**Verify:** `articles` runs on the shared pieces with no behavior change (its existing tests pass unchanged), the pager tests cover offset and cursor keys, and the new Konsist rules fail on a deliberate violation.

Done here:
- **Use cases** (#94): `UseCaseTest` (Konsist) has five rules for every class in a domain module's `usecase` package:
  - `@Factory`;
  - no supertype (ADR 0010: no base interface);
  - exactly one public function, an `operator fun invoke`, and no public property;
  - no import of an `…Impl` or of a `.data.` package.

  A deliberate violation fails each rule. `kmp-clean-architecture` "No base type" gives the reasons.
- **`Result` toolkit** (#95): `zip`, `recover` and `andThen` in `result/ResultCombining.kt` (`Result.kt` is at Detekt's function limit), with tests and the `kmp-error-handling` section "Combining results". No `Flow<Result>` helpers: observation is `Flow<T>` by rule, and no `Flow<Result>` exists in the code. No `Either` library.
- **Offline-first paging** (#96): `OfflineFirstPager<Key, Item>` in `core:common/paging` sits behind `RemotePageSource` and `LocalPageStore`. The key type is the paging strategy (offset, page number, cursor). It provides:
  - refresh and load-more one at a time;
  - a single-flight refresh;
  - a TTL with the injected `Clock`;
  - the end of the list on an empty page or a repeating key.

  `articles` runs on it through `ArticleRemotePageSource` / `ArticleLocalPageStore`, and **`ArticleRepositoryImplTest` passes unchanged**. `OfflineFirstPagerTest` (11 tests) uses **offset and cursor** fake sources. Removing the loop guard or the lock fails a test. Paging 3 stays not adopted.
- **Typed stores** (#97):
  - `KeyValueStore<T>` and `KeyValueStoreFactory` (`core:datastore`) make a new store a data class, a default and one binding.
  - `settings` binds `KeyValueStore<AppSettingsPreferences>` in common code. Its platform providers and `KoinQualifiers.APP_SETTINGS_STORE` are gone (review S-2, C-1).
  - `AppDirectories` (`core:common`, bound per platform in `:composeApp`) is the one Documents lookup on iOS, which the database uses too (X-5).
  - `FakeKeyValueStore` is in `core:testing`.
  - `KeyValueStoreIntegrationTest` and `SettingsRepositoryIntegrationTest` run on **both** platforms. `settings:data` got `android.device.test`. Evidence: `Android device` run 48984567218 (emulator) and `iOS` run 48984581567 (attempt 2). On iOS every simulator test passed, `core:datastore` and `settings:data` included, except `AppUiTest.app_startsOnTheArticleList_andOpensAnArticle`. That test fails with `UncompletedCoroutinesError` (its 1-minute limit) on both attempts. It is a **pre-existing** flake: the `main` nightly 48598442116 (2026-12-10) failed on the same test before any Phase 27 change, and nothing in #97 reaches it (both repositories and `AppInfo` are fakes there). See owner steps.
- **Time and identifiers** (#98):
  - `Clock.System` was already forbidden outside `CoreCommonModule` (`CodingRulesTest.time_comesFromTheInjectedClock_neverClockSystem`).
  - **Value-class IDs: not adopted.** The Phase 25 review found no mixed-up `Long`s. `kmp-clean-architecture` records when to adopt them.
  - Also review X-4: `AppInfo` moved to `core:common`. Its one binding in `core:observability` is the only place the app version is read, and `DeviceInfo` takes the version from it. A new Konsist rule (`theAppVersion_isReadFromThePlatformOnlyByTheAppInfoBinding`) fails on a deliberate violation.
- **Data-layer helpers** (#99): one written contract for `safeApiCall` / `safeDbCall` / `safeDataStoreCall` (`kmp-error-handling` "The boundary contract", X-6).
  - One `localErrorFor` in `core:common` recognizes SQLite and ENOSPC disk-full messages.
  - `safeDbCall` now catches `SQLiteException` only, so a bug crashes as the skill already said. On Android that type is `android.database.SQLException`, so the full-disk case is still caught.
  - The HTTP platform catch is unchanged. Names already shared the `safe<Source>Call` form.
- **Skills:**
  - `kmp-clean-architecture`, `kmp-data-layer` (pagination, DataStore), `kmp-error-handling` (combining, contract);
  - also `kotlin-coroutines`, `kmp-di-koin`, `kmp-network`, `kmp-module-structure`, `kmp-integration-testing`, `kmp-project-conventions`, `kmp-ui-testing`.

  `check-skills` is OK on every branch, and `./gradlew check` is green on each PR.

Review-checklist exceptions: none.

Owner steps:
- [ ] Merge #94, #95 → #96, #97 → #99, #98, then this close-out. #96 is based on #95 and #99 on #97; the others are based on `main`.
- [ ] #99: run the `android-device` and `ios` labels once #97 is merged (they check `SafeDbCallIntegrationTest` with the real `SQLiteException`)
- [ ] Decide on the iOS `AppUiTest` flake: the first UI test of the `composeApp` simulator binary sometimes passes its 1-minute limit (nightly 48598442116, #97 run 48984581567 twice). Simulator tests have no CI retry (ADR 0008 covers host tests only). It needs a macOS investigation; proposed as a ticket in Phase 31 (code health gates) unless you want it fixed first

---

## Phase 28: Presentation & screen-state foundation ✅

Goal: a new screen is its contract, its mapping and its layout. Loading, empty, error, refresh, messages and busy flags come from `core`.

Why here: validation (29) plugs into this state model, and the generator (30) emits it.

- [x] **Screen-state model** from the Phase 25 ADR (recommended: `LoadState<T>` for the main content plus flags for secondary work), with mappers from `Result` and `DataError` to it (KMP-2801, #101)
- [x] **`MviViewModel` helpers**, each replacing code that is repeated today (KMP-2802, #102):
  - `collectIntoState(flow) { reduce }` instead of `onEach { updateState }.launchIn(viewModelScope)`
  - `launchSingle(key, busy = { copy(isRefreshing = it) }) { }` instead of the `try/finally` busy-flag blocks
  - state restoration through `SavedStateHandle` for declared fields only
- [x] **`StatefulContent` composable** in `core:presentation` (it binds `LoadState` to design-system components, so it doesn't belong in the stateless design system). It renders loading (shimmer), empty, full-screen error with retry, and content from the state model, with design-system components only. Every screen state looks the same in every app (KMP-2803, #103)
- [x] **User messages:** one app-level `UserMessageController` (a queue the app's `SnackbarHost` shows: message, optional action, duration) instead of a `ShowMessage` effect re-implemented per screen. Duplicate messages are collapsed, and a message survives navigation (KMP-2804, #104)
- [x] **Paged list UI:** a `PagedLazyColumn` in `core:presentation` (end-of-list trigger, load-more footer, error-with-retry footer) driven by Phase 27's pager state. The visual parts (footer, retry row) are design-system components (KMP-2803, #103: `ProgressRing`, `InlineBanner`)
- [x] Every new state type (`LoadState`, form state, message) is `@Immutable` or made of stable types, checked with the Phase 21 compose reports (no new unstable parameters) (KMP-2805, #105)
- [x] **`UiText`:** plurals and format arguments (`UiText.Plural`, `UiText.Resource(args)`) checked by `LocalizationTest` (KMP-2801, #101; `UiText.Resource(args)` already existed)
- [x] **ViewModel test harness** in `core:testing`: `viewModel.test { state, effects }` on Turbine, with `TestAppDispatchers` wired in, so a ViewModel test has no setup boilerplate (KMP-2802, #102)
- [x] The `articles` and `settings` screens migrated, so the helpers are proven by live code (KMP-2805, #105)
- [x] Skills: `kmp-presentation-mvi`, `kmp-compose-architecture`, `kmp-compose-components`, `kmp-unit-testing` (KMP-2806, #106, with the ADR 0011 Konsist pins)

**Verify:** the article list and detail ViewModels shrink (lines measured before and after) with every existing test passing, the `StatefulContent` states have previews and UI tests on Android device and iOS simulator, and a message shown during navigation appears on the next screen.

Done here:
- **Screen state** (#101): `LoadState<T>` (`Loading` / `Content` / `Empty` / `Error(UiText)`, `@Immutable`) in `core:presentation/state`, with three mappers: `loadStateOf`, `Result.toLoadState(isEmpty, toMessage)` (`DataError::toMessage` or a feature mapper) and `Flow.asLoadState`. `UiText.Plural` is new. `LocalizationTest` now checks `<plurals>`: every key in every locale, an `other` item, matching placeholders. A deliberate violation of each fails it.
- **ViewModel helpers** (#102):
  - `collectIntoState(flow) { reduce }`;
  - `launchSingle(key, busy = { … })`, which clears the flag also on cancellation;
  - `saveInHandle(handle, key, field, restore)`, one declared field at a time.
  
  In `core:testing`: `runViewModelTest` (Main replaced and reset, `TestAppDispatchers` passed in) and `viewModel.test { states; effects }` on Turbine. `core:testing` now uses `core:presentation`.
- **`StatefulContent` and `PagedLazyColumn`** (#103):
  - drawn only from design-system components (`ShimmerTemplate`, `EmptyState`, `ProgressRing`, `InlineBanner`);
  - previews for every state;
  - `StatefulContentUiTest` and `PagedLazyColumnUiTest`;
  - a load-more error stops further requests until it is retried.
- **User messages** (#104):
  - one `UserMessageController`, bound in `AppModule`, shown by `UserMessageHost` above the navigation host in `App`;
  - equal messages collapse; `post` or `show` (which returns `MessageResult`);
  - `UserMessageHostUiTest` replaces the screen under a posted message, and the message appears on the new one.
- **Migration** (#105): `articles` (list and detail) and `settings` run on the helpers. Their `ShowMessage` effects and per-screen snackbar hosts are gone. Line counts:

  | File | Before | After |
  | --- | ---: | ---: |
  | `ArticleListViewModel` | 79 | 60 |
  | `ArticleDetailViewModel` | 27 | 25 |
  | `SettingsHomeViewModel` | 44 | 42 |
  | `ArticleListScreen` | 206 | 180 |
  | `ArticleListContract` | 35 | 58 |

  The list contract grew: its two reducers (`withFeed`, `refreshing`) moved there from the ViewModel, and it gained `loadMoreError` / `RetryLoadMore`. Every existing ViewModel test still passes, adapted to the new state shape (list 16, detail 4, settings 5), and new tests cover the new states.
  - **Behavior change (by design):** a failed page shows a retry footer instead of a snackbar.
  - **New:** the end of the feed shows a plural count (`articles_list_end`).
- **Stability** (#105): compose compiler reports before and after, for `core:presentation`, both features and `:composeApp`:
  - no unstable parameter, no non-skippable composable;
  - `ArticleListUiState` went from runtime to stable.
- **Konsist** (#106): `ScreenStateTest` pins ADR 0011 in four rules:
  - no snackbar host in feature screens;
  - no effect carrying a `UiText` message;
  - no `launchIn(viewModelScope)` in ViewModels;
  - no `try/finally` in ViewModels.

  A deliberate violation fails each. `AppearanceViewModel` moved to `collectIntoState`.
- **Skills** (#106): `kmp-presentation-mvi` (new "User messages" section, "Loading" rewritten), `kmp-compose-architecture`, `kmp-compose-components`, `kmp-unit-testing`, and the examples in `kmp-navigation`, `kmp-ui-testing`, `kotlin-flows` and `kmp-form-validation`. `check-skills` is OK.
- **CI:**
  - `CI` green on every PR: #101 48995474927, #102 48995974819 (attempt 2, a Maven Central 429), #103 48997589990, #104 49003224950, #105 49003226919, #106 49003232179.
  - `Android device` (emulator): #103 48997590047, #105 48997595533, and 49003226931 at #105's head (attempt 2). Attempt 1 failed on `AppUiTest.twoRowsTappedInOneFrame_openOneDetailScreen`; the `main` nightly 49003577665 (9abbe8e, no Phase 28 code) failed the same way. So it is a pre-existing flake (see owner steps).
  - `iOS` (simulator): #106 49003232211 at the stack's head, every simulator test included. The two runs before it failed on the new `UserMessageHostUiTest`: iOS refused a tap on the message action while the bar was still sliding in. The test now waits for the bar to settle (#104).
- **Not done here:** the generator (`new-feature.sh`) still emits the old screen shape; Phase 30 rebuilds it on these helpers, as planned. `UiText.Plural` has no ViewModel-made text yet: the one live plural is drawn in a composable.

Review-checklist exceptions: none.

Owner steps:
- [ ] Merge #101 → #102 → #103 → #104 → #105 → #106 → this close-out, in that order (each is based on the one before)
- [ ] Decide on the Android `AppUiTest.twoRowsTappedInOneFrame_openOneDetailScreen` flake: "Summary of article 1" exists but is not displayed after the two taps, intermittently (`main` nightly 49003577665, #105 run 49003226931 attempt 1; passed on retry). It fits with the iOS `AppUiTest` flake below; proposed for the same Phase 31 ticket
- [ ] The earlier owner steps still stand: the iOS `AppUiTest` flake (Phase 27), the stale branches, the nightly runs, the baseline profile on a real phone

---

## Phase 29: Validation architecture ✅

Goal: any form (a registration, a profile, an address, a payment amount) is declared, not hand-coded. Fields, their rules, the rules between fields, async checks, when errors show and when submit is enabled come out the same in every feature, with typed errors, shared default messages and full tests.

Why here: it needs `Result` and the use-case contract (27), and the screen-state model and ViewModel helpers (28).

**Design** (the Phase 25 ADR records it in detail, with the alternatives rejected):

| Concern | Decision | Pattern |
| --- | --- | --- |
| A rule | `fun interface Validator<in I, out O, out E : Error> { fun validate(input: I): Result<O, E> }`. A rule **returns the validated, parsed value**: text in, `Int` age out, trimmed username out. What gets submitted is what was validated, never the raw text again ("parse, don't validate") | Strategy |
| Combining rules | `then` (pipe: parse, then check the parsed value; the first failure wins), `and` (same input, the first failure wins), `all` (same input, collect every failure: a password checklist), `optional`, `map`. Combined rules are values that can be reused and tested on their own | Composite, Specification |
| Shared errors | One `sealed interface ValidationError : Error` in `core:common` for the generic rules (`Required`, `TooShort(min)`, `TooLong(max)`, `NotANumber`, `TooSmall(min)`, `TooLarge(max)`, `InvalidFormat`, `MustMatch(otherField)`, `TooYoung(minYears)`, …), each carrying its limit. `core:presentation` has **one default message per error**, in both locales. A form only declares and maps its own business errors (`UsernameTaken`), so "required" is written once, not once per form | Shared vocabulary + an open extension point |
| A form | `FormSchema<K>` built with a small typed DSL: `field(Field.AGE, Rules.required then Rules.int() then Rules.atLeast(18))`, `crossField(Field.CONFIRM, dependsOn = Field.PASSWORD) { form -> … }`. `K` is the screen's field enum. No string keys, no reflection, no `Any` in public API | Builder (DSL) |
| Form state | `FormState<K>` holds `FieldState`s (value, error, touched, dirty, validating) in the screen's `UiState`. **Pure reducer functions** (`state.onChange(field, value, schema)`, `onBlur`, `onSubmitAttempt`) return the next state. They re-validate the changed field and only its dependents. No extra `StateFlow` and no base ViewModel: it is MVI's own reducer, so it is trivially testable | Reducer / state machine |
| Derived state | `isValid`, `canSubmit` (valid, no async check pending, not submitting), `firstInvalidField` and `validatedValues()` (the typed output, available only when valid) are computed from the state, never stored, so they can't go stale | Derived state |
| When errors show | An `ErrorDisplay` policy per form: `AfterSubmit` (the default, today's rule), `AfterBlur`, `Live`. Errors on untouched fields never show before submit | Policy (Strategy) |
| Async checks | The `AsyncValidator` interface is in `core:common` (`validation/`). Its implementation is in the **feature's domain**, wrapping a use case (such as username availability). The orchestration is in `core:presentation` (`form/`), written once: it runs only after the field's sync rules pass, debounced, cancels the previous check (`launchLatest`), and exposes a `Validating` state. A network failure is its own state and never counts as invalid | Decorator over the sync result, with cancellation |
| UI binding | The design-system inputs stay free of form types (value, error text, callbacks). Small adapters in `core:presentation` bind a `FieldState` to them: text, focus to touched, an IME action to the next field, and an accessibility error announcement | Adapter |
| Server errors | `DataError.Api` field errors map onto `FieldState.error` by field key, using the existing skill section | Mapper |

What it deliberately doesn't do:
- no form base class
- no annotation or reflection validation (it doesn't behave the same on Kotlin/Native)
- no string-keyed rule registry
- no validation library (decision table)
- no generic "form engine" that renders UI from the schema: screens keep their own layout

Tasks:
- [x] **Rules (`core:common`, `validation/`):** `Validator`, the combinators, `ValidationError`, and the generic rule library. The four current functions are replaced, keeping their code-point length semantics:
  - presence: `required`
  - text: `length(min, max)`, `matches`, `email` (pragmatic: no RFC parser), `digitsOnly`
  - numbers: parsing `int()` and `decimal()`, then `atLeast`, `atMost`, `between`
  - dates: `before`, `after`, `minAge(years, clock)`
  - choices: `checked`, `oneOf`
  - escape hatch: `rule(error) { predicate }`
  - (KMP-2901, #108; dates also got a parser, `date()`, and choices `sameAs`)
- [x] **Normalizers** as validators that never fail (trim, remove a phone mask, unify decimal separators), chained before the rules with `then` (KMP-2901, #108: `Normalize.trim`, `collapseSpaces`, `lowercase`, `digits`, `number`)
- [x] **Form (`core:presentation`, `form/`):** `FormSchema` DSL, `FieldState`, `FormState`, reducers, derived values, `ErrorDisplay`, and the default `ValidationError` → `UiText` mapping. `FormField` is replaced and its callers migrated (KMP-2902, #109; `FormField` had no live callers, only skill examples, which were rewritten)
- [x] **Cross-field and async:** dependents re-validated on change, `AsyncValidator` with debounce, cancellation and a `Validating` state, and the submit guard (`launchSingle`) so a double tap submits once (cross-field: KMP-2902, #109; async and submit: KMP-2903, #110)
- [x] **Submit flow:** validate all fields, show errors, focus and scroll to `firstInvalidField`, call the use case with `validatedValues()` (the use case validates again with the **same** `Validator` values from the feature's domain, so the rules are never duplicated), then map server field errors back (KMP-2903, #110: `attemptSubmit`; focus: KMP-2904, #111; shown end to end by the sample, #112; every field error, with the API's own text: KMP-2908, #115)
- [x] **Compose adapters** for `InputField`, `PasswordField`, `PhoneField`, `CurrencyField`, `CodeInput` and `LabeledCheckbox`: binding, focus order, IME next/done, `semantics { error(…) }` (KMP-2904, #111: `FormInputField`, `FormPasswordField`, `FormPhoneField`, `FormCurrencyField`, `FormCodeInput`, `FormCheckbox`, `rememberFormFocus`; the five inputs gained `imeAction` / `onImeAction`)
- [x] **Testing kit (`core:testing`):**
  - `assertValid` / `assertInvalid`
  - a table-driven style for rules
  - adversarial inputs from `kmp-unit-testing`: emoji, RTL, whitespace-only, overflowing numbers, leap days
  - reducer tests without coroutines, and Turbine helpers for async checks
  - full branch coverage of the rule library
  - (KMP-2901, #108: `ValidatorAssertions`, `AdversarialInputs`; KMP-2903, #110: `FakeAsyncValidator`; coverage: this close-out, Kover 90 of 90 branches in `validation/`)
- [x] **Sample feature `feature:registration`** (`domain`, `data`, `presentation`, `testing`), one "Create profile" screen reached from the articles overflow menu. It shows:
  - an age above 17, typed as text and submitted as `Int`
  - a username of at least 8 characters, with an async availability check against a local data source (no backend), so the pending state is visible
  - an email, required fields, and password confirmation (cross-field)
  - submit enabled only when everything is valid, and errors that appear on first submit and then live
  - the use case validating again with the same validators, and a saved profile shown as a confirmation. The profile is saved with Phase 27's `KeyValueStore<T>`, and the "taken usernames" list is a local data source. The sample has no backend and no code of its own outside its four modules

  It has unit tests, a UI test and an E2E path, and runs on the host, an Android device and the iOS simulator (KMP-2905, #112; errors show after blur, see Done here)
- [x] Skills: `kmp-form-validation` rewritten around this design, plus `kmp-presentation-mvi`, `kmp-compose-components` and `kmp-unit-testing` (KMP-2902, #109 and KMP-2906, #113; also `kmp-error-handling`, `kmp-project-conventions`)
- [x] **Backend field errors, end to end** (added after the close-out at the owner's request): `DataError.Api` keeps every `details[]` entry that names an input as a `FieldError(field, message)`, the form puts each on its field with the backend's own text, and the sample's stand-in backend refuses what the client can't know (KMP-2908, #115)

**Verify:**
- The `registration` sample passes its tests on host, Android device and iOS simulator, and works by hand on both platforms.
- Submit is disabled until every rule passes.
- An age of 17 and a 7-character username show their default messages only after submit (or blur, per policy), and fixing them re-validates live.
- Changing the password re-validates its confirmation.
- The async check shows its pending state and never runs while a sync rule fails.
- The submitted values are the parsed ones.
- A new generic rule needs one rule, one error and one message, in one place each.

Done here:
- **Rules** (#108): `Validator<in I, out O, out E>` with `then`, `and`, `all`, `optional`, `map`, `mapError`.
  - `Rules`, one file per kind: presence, text, numbers, dates, choices.
  - `Normalize`, `ValidationError` (17 cases, each with its limit), and `AsyncValidator` / `AsyncValidation`.
  - The old `require*` functions are gone.
  - Lengths count code points of the trimmed text. `required()` also rejects invisible-only text. `int()` never wraps around.
  - Tests:
    - `RulesTest` (16), `ValidatorTest` (6), `NormalizeTest` (3), `ValidatorAssertionsTest` (4).
    - Mutation checks: dropping the invisible-character handling failed 2 tests.
- **Form state** (#109):
  - `FormSchema<K>` with `text`, `checkbox` and `crossField`. It freezes on first use.
  - `FormState` / `FieldState` (touched, dirty, async), and the pure reducers `onChange`, `onCheckedChange`, `onBlur`, `onSubmitAttempt` and `withFieldErrors`.
  - Derived `isValid`, `canSubmit`, `firstInvalidField` and `validatedValues()`. `ErrorDisplay` is applied in one place.
  - Default messages for every `ValidationError` (`common_validation_*`, plurals for limits) in en, id and in.
  - Tests: `FormReducersTest` (14), `ValidationMessagesTest` (3). Mutation check: re-validating without dependents failed 1 test.
- **Async and submit** (#110):
  - `runAsyncChecks` runs per field: 400 ms debounce, `collectLatest` cancellation, results for a changed value dropped, `Unavailable` shown as a hint only.
  - `attemptSubmit` returns `Ready(values)` or `Blocked(firstInvalidField)`. `withServerFieldError` mapped one backend field error (replaced by `withServerFieldErrors` in #115).
  - Tests: `AsyncChecksTest` (6, virtual time), `SubmitAttemptTest` (4). Mutation checks: `collect` instead of `collectLatest`, and no debounce, each failed 2 tests.
- **Compose adapters** (#111): the five inputs plus `FormCheckbox`. Each:
  - shows the visible error, else the async state, else the helper;
  - reports blur from focus;
  - announces the error with `semantics { error(…) }`;
  - sets the IME action (Next by default).

  `rememberFormFocus` holds one `FocusRequester` per field. `spec.js` lists the two new input parameters as `kotlinOnly`. Tests: `FormFieldsUiTest` (4, device and iOS), plus 4 previews.
- **Sample** (#112): `feature:registration`.
  - Domain:
    - `RegistrationRules` (username 8–20 characters a–z 0–9 `_` `.`, normalized; email; age text → `Int` 18–120; password with a digit).
    - `UsernameAvailability` over `CheckUsernameAvailabilityUseCase`.
    - `CreateProfileUseCase`, which validates again with the same rules.
  - Data: a `KeyValueStore<ProfilePreferences>` (no password stored), and a local "taken usernames" list with a 600 ms delay.
  - Presentation:
    - `RegistrationForm`: `AfterBlur`, with the confirmation as a cross field.
    - `CreateProfileViewModel`: submit, focus, field errors from the use case, `LoadingOverlay`, and an `EmptyState` confirmation.
  - Reached from the articles top bar's new overflow menu (ADR 0013). Whether the menu is open is in `ArticleListUiState`.
  - Tests:
    - `RegistrationRulesTest` (5, tables plus adversarial inputs), `UsernameAvailabilityTest` (2), `RegistrationUseCasesTest` (6).
    - `ProfileRepositoryImplTest` (4), `CreateProfileViewModelTest` (11), `CreateProfileUiTest` (3, device and iOS).
    - `AppUiTest.theFormSampleAction_opensTheRegistrationForm_andBackReturns`, and the menu in `ArticleListViewModelTest` and `ArticleListUiTest`.
  - `docs/NEW_PROJECT.md` lists the sample and the steps to delete it. `check-skills` skips excerpts that quote a deleted reference feature.
- **Skills** (#109, #113):
  - `kmp-form-validation` quotes the sample as live code. Backend field errors were illustrative until #115 gave the sample a stand-in backend.
  - `kmp-error-handling`, `kmp-unit-testing`, `kmp-compose-components`, `kmp-presentation-mvi`, `kmp-project-conventions` and the docs follow the new API.
- **Backend field errors** (#115, after the close-out):
  - `core:common`: `DataError.Api.field: String?` became `fieldErrors: List<FieldError(field, message)>`. Before, only the first detail's `type` was kept, and its text was lost in the joined `message`.
  - `core:network`: `toApiError` maps every `details[]` entry with a non-blank `type`, in order; blank messages are dropped.
  - `core:presentation`: `withServerFieldErrors(errors, fieldOf)` replaces `withServerFieldError`. It returns the form with each error on its field, shown as the API wrote it (`UiText.Dynamic`; two on one field joined by a newline), `firstField` to focus (form order), and `unmatchedMessage` for errors naming no field of the form. Each error gives way to the rules when its field changes.
  - Sample:
    - `ProfileServiceLocalDataSource` stands in for the create endpoint. Like a real backend, it checks what the client can't: a username taken by now, the reserved word `admin`, a disposable email domain.
    - It answers as `safeApiCall` would hand over the envelope: `VALIDATION_ERROR`, one field error per input.
    - The repository promotes that to `RegistrationError.Rejected(fieldErrors)` (`RegistrationApiCodes`), and `CreateProfileViewModel` maps the API's names with `RegistrationApiFields`.
  - Tests:
    - `SafeApiCallTest` (2 envelopes through `TestServer`: several fields; untyped and blank details).
    - `SubmitAttemptTest` (3), `ProfileRepositoryImplTest` (5), `CreateProfileViewModelTest` (12: several fields, focus, the unmatched message, giving way on change).
    - `CreateProfileUiTest` (4: the API's text on its field, focused).
  - Skills: `kmp-form-validation` (Backend field errors is live code now), `kmp-error-handling`, `kmp-network`, `kmp-integration-testing`; ADR 0004 and 0012 name the new field.
- **Launch crash fixed** (KMP-2909, after merging #115 into `main`): the app closed on launch. The registration sample added a second `KeyValueStore<…>` binding. Koin keys a binding by its class without type arguments, so it silently replaced the settings store, and reading the theme at start-up threw a `ClassCastException`.
  - Phase 27's rule "bind each store by its type, no qualifier" (ADR 0015, `kmp-data-layer`) was wrong; it held only while there was one store.
  - Each store is now `@Named` by its file constant, on the binding and the repository's parameter.
  - Konsist `KoinBindingsTest` fails on an unnamed generic binding or injected store; it failed with one `@Named` removed.
  - `KoinGraphTest` (device) now reads through both repositories. That exposed a second problem: each DataStore had a scope nobody cancelled, so a test that starts the graph again hit "multiple DataStores active for the same file". Each DataStore's scope is now a child of the app scope, and `KoinGraphTest` cancels that scope before `stopKoin()` (`JsonDataStoreIntegrationTest.cancellingTheParentScope_releasesTheFile_soANewStoreCanOpenIt`, which fails without the parent).
  - The tests missed it: `KoinGraphTest` only resolved the repositories, and `AppUiTest` happened to pass. Reading the wrong store fails only on first read, and the winner depends on the order Koin loads modules.
- **Coverage** (this close-out): Kover reports 90 of 90 branches in `core:common` `validation/`.
  - A lone low surrogate is now tested.
  - `int()` and `date()` lost a compiler-generated unreachable branch (`?.let(::ok) ?: …`).
- **Verify**, item by item:
  - Submit stays disabled until every rule passes, including while the username check is pending (`canSubmit`).
  - Errors show after blur (or on submit), then live (`anError_showsOnlyOnceTheFieldIsLeft`).
  - The confirmation follows the password (`theConfirmation_followsThePassword`).
  - The async check is pending and debounced, and never runs while a sync rule fails (`AsyncChecksTest`, `aTakenUsername_isCheckedAfterTheDebounce_andShownOnItsField`).
  - The parsed values are submitted: lowercased username and email, `Int` age (`aValidSubmit_savesTheParsedValues_andShowsTheProfile`).
  - A new generic rule is one `Rules` function, one `ValidationError` case and one message in `ValidationMessages.kt`.
  - "Works by hand on both platforms" is an owner step.
- **Deviations from the design table, each recorded in its PR:**
  - The DSL entries are `text(…)`, `checkbox(…)` and `crossField(…)`, not one `field(…)`: the field kind decides the reducer.
  - `MustMatch` carries no `otherField`. A form gives it a clearer text in its `messages` (the sample: "Passwords don't match").
  - The validating state is `AsyncCheck.Checking`, and cancellation is `collectLatest` per field, not `launchLatest`.
  - The sample uses `ErrorDisplay.AfterBlur`, not "errors on first submit". The roadmap asked both for a submit button that is disabled until valid and for errors that appear on first submit; with a disabled button, users would never learn why. Errors show after blur, every error shows on a submit attempt (the IME Done key on the last field), and then they stay live (#109).
- **CI:**
  - `CI` green on every PR: #108 49012632149, #109 49013761760, #110 49014627623, #111 49015383027, #112 49017747451, #113 49017841582.
  - `Android device` (emulator): #111 49015382999 (attempt 2), #112 49017747453 (attempt 3).
    - Earlier attempts (#111 attempt 1, #112 attempts 1 and 2) failed only on the known `AppUiTest.twoRowsTappedInOneFrame_openOneDetailScreen` flake (Phase 28 owner step); every new test passed in each. The `main` nightlies 48850546977 and 49003577665 fail the same way, so the flake is getting more frequent: see owner steps.
  - `iOS` (simulator): #111 49015392581 (attempt 2; attempt 1 failed only on the known iOS `AppUiTest` flake, `UncompletedCoroutinesError` in `app_startsOnTheArticleList_andOpensAnArticle`), #112 49017747484 (every simulator test, including `CreateProfileUiTest` and the new `AppUiTest` path).
  - #115 (backend field errors): `CI` 49056094928, `iOS` 49056097046, `Android device` 49056091775 (attempt 3; attempts 1 and 2 failed only on the known `twoRowsTappedInOneFrame` flake, and the new `CreateProfileUiTest` case passed in each).
  - #108–#110 had no device labels; their code runs in #111's and #112's device and iOS runs, and its iOS klibs were compiled locally for each PR.

Review-checklist exceptions: none.

Owner steps:
- [ ] Merge #108 → #109 → #110 → #111 → #112 → #113 → this close-out → #115, in that order (each is based on the one before)
- [ ] Try the registration sample by hand on an Android phone and the iOS simulator. Open it from the articles overflow menu (⋮ → Form validation sample). Then:
  - type `astronaut` as the username to see the taken error;
  - type `17` as the age;
  - submit with Done on the last field;
  - then submit `site_admin` with `ada@mailinator.com`: the stand-in backend refuses both, and each field shows the server's own text.
- [ ] The Android `twoRowsTappedInOneFrame` flake now fails more often than it passes on a first attempt (5 of 7 emulator attempts in this phase, and the last two nightlies). Consider moving its fix ahead of Phase 31
- [ ] The earlier owner steps still stand: the iOS `AppUiTest` flake, the stale branches, the nightly runs, the baseline profile on a real phone

---

## Phase 30: Scaffolding & sample removal ✅

Goal: the generator writes features in the Cycle 3 shape, and a new project can drop every sample in one step and still pass `check`.

Why here: the generator must emit the patterns from Phases 26–29, which the samples (`articles`, `settings`, `registration`) now show.

- [x] Carry out the Phase 25 sample-features ADR (ADR 0013: the theme seam, KMP-3001, #118; the shell's tests on a fake feature, KMP-3003, #120; removal, KMP-3004, #121)
- [x] **`scripts/remove-samples.sh`** (also offered by `rename-template.sh`, KMP-3004, #121):
  - removes the sample features' modules, routes, entries, overflow-menu items, deep links, strings and tests (driven by `// sample:` markers in the shared files; leftover markers fail the script)
  - switches the start route to an empty-shell placeholder in `:composeApp` that the first real feature replaces (`ShellRoute.Home` / `ShellHome.kt`; `new-feature.sh` replaces it)
  - keeps E2E navigation, process-death and deep-link coverage through a small fake feature in `core:testing` fixtures (`FakeRoute`, `fakeEntries`, `AppShellUiTest`, KMP-3003, #120)
- [x] **Generators:** `new-feature.sh` emits the Phase 26–29 shape (typed resources, state model, `collectIntoState`, use-case contract, optional form scaffold, fakes and tests), plus `new-screen.sh` (a screen in an existing feature) and `new-core-module.sh` (convention plugin, DI module, dependency-rule entry) (KMP-3005, #122: `new-feature.sh`, `new-screen.sh`, `scripts/lib/scaffold.sh`; KMP-3006, #123: `new-core-module.sh`)
- [x] CI runs, on a renamed copy: remove the samples, generate a feature, a screen with a form and a core module, then `check`. A generator or removal script that drifts from the conventions fails the build (KMP-3007, #124: `scripts/ci-scaffold.sh`, `scaffold.yml` on every PR, `scaffolded ios app` nightly)
- [x] ~~The design-system catalog split from the Phase 25 ADR: the foundation kit stays in `core:designsystem`, and the optional components move to the spec's catalog with copy-in instructions~~ Built, then reversed in the same ticket at the owner's request: every shared component stays in `core:designsystem` (KMP-3002, #119; ADR 0019 supersedes 0014)
- [x] Skills: `kmp-module-structure`, `kmp-project-conventions` (feature checklist, "samples are references, not foundation"), `kmp-navigation` (KMP-3008, #125; generator sections in #122 and #123)

**Verify:**
- The template as shipped runs all four samples (Phase 34 adds the last one) on both platforms.
- A fresh rename, then `remove-samples.sh`, then `new-feature.sh orders --with-form`, passes `check` and the iOS build in CI with no sample code left.

Done here:
- **Theme seam** (#118): `App()` reads the theme from any `AppearanceSource` in `core:presentation`; with none it follows the system. The settings sample binds the one source, so deleting it no longer breaks the shell. It draws from the first frame (the trade-off ADR 0013 accepted).
- **Catalog, built and reversed** (#119): KMP-3002 first moved the 14 business-specific components to a compiled `core:designsystem-catalog` (ADR 0014). Reviewing it, the owner found that two homes for a component would leave every team that adopts the template deciding which one a new component belongs in. The same PR then moved them back (a revert commit), with ADR 0019 superseding 0014, so #119 now adds only the ADR:
  - one module for shared UI, and the existing rule (used by two features: `core:designsystem`; by one: that feature);
  - the kit helpers #119 made public are `internal` again, and `spec.js` has no `"module"` field;
  - unused components cost an app build and test time only; R8 and Kotlin/Native keep them out of the shipped app.
- **Fake feature** (#120): `FakeRoute`, `fakeEntries`, `fakeDeepLinks` and `fakeRouteSerializers` in `core:testing`. `NavigationHostUiTest`, `BreadcrumbTest` and `ProcessDeathUiTest` run on it. `App()` delegates to `AppShell(...)`, which `AppShellUiTest` drives on the real Koin graph: the start route, opening a screen, back from a screen the `Navigator` opened, a cold-start deep link, and a user message.
- **Removal** (#121): `remove-samples.sh [--keep-settings] [--allow-dirty]`, the marker grammar (`// sample:<name>`, `sample:start/end`, `sample:file`, `// shell:<name>`), the empty shell, and a placeholder Room table at version 1.
  - `rename-template.sh --remove-samples|--keep-samples` (it asks in a terminal).
  - Two rename bugs found by `check` on a renamed copy: `DeepLinkTest`'s scheme, and `build-logic` not formatted after the rename.
- **Generators** (#122, #123):
  - `new-feature.sh <name> [--model] [--remote] [--with-form]`: domain (model, error, repository, two use cases), an in-memory repository, fakes and builders, a `LoadState` list screen, and tests at every layer. On the empty shell it becomes the start route and removes the shell.
  - `new-screen.sh <feature> <screen> [--with-form]`: a route and entry; with a form, the rules, the use case that validates again, the repository command (interface, implementation, fake), a `FormSchema` form and its screen, and tests. It checks the feature's pieces before writing anything.
  - `new-core-module.sh <name> --for data|presentation`: the module and its Koin class, `CoreModules` and the `FOR_*` set, a `DependencyRulesTest` case, settings, `:composeApp`, Kover, and a Proposed ADR.
  - **Deviation:** `new-screen.sh` landed in KMP-3005, not KMP-3006, because `new-feature.sh --with-form` builds on it.
- **CI on a scaffolded copy** (#124):
  - `scripts/ci-scaffold.sh` renames to `com.acme.shop` / "Acme Shop" with `--remove-samples`, generates `orders --with-form`, `new-screen.sh orders details` and `new-core-module.sh payments --for data`, formats, then fails if a code line still names a sample or the shell (539 hits on the template, 0 on the copy).
  - `scaffold.yml` (every PR and `main`): that script, then `check :androidApp:assembleDebug`.
  - `ios.yml`'s nightly `scaffolded ios app` replaces `renamed ios app`, which called `rename-template.sh`, a script a renamed app no longer has. It runs the generated `orders` modules' and `:composeApp`'s simulator tests and builds `Acme Shop Dev` in Xcode.
  - The rename removes all three (the job is marked `# template-only`).
- **The iOS first-test hang** (#120 onwards): on the simulator, the first UI test of a test binary sometimes never finishes (`UncompletedCoroutinesError`). This is the iOS `AppUiTest` flake recorded in Phase 27, and the new tests only moved it.
  - `AppShellUiTest` now sorts first in `:composeApp`, so its first test is the one that hangs (49072828043, 49075310071; after the split, `theShell_showsTheStartRoute` in 49084115700).
  - The same happened to the first test of the generated `orders` presentation module and of `core:designsystem-catalog` in `scaffolded ios app` / `ios` (49087406137).
  - A 3-minute limit hung just the same (49087382772), so it is a hang, not a slow first frame, and the limit was reverted.
  - Simulator tests have no CI retry (ADR 0008 covers host tests), so these runs were re-run, as the flaky-test policy allows. The open-and-back test was split into its steps, which each have their own test.
- **Generators on macOS** (found by the first `scaffolded ios app` run, 49081378023): macOS awk refuses a `-v` value that holds a newline, so `new-feature.sh` stopped at its first strings block. The helpers now pass text through `ENVIRON`. The scripts' `\b` word boundaries (a GNU extension) are spelled out, including in the leftover check, which on macOS could have matched nothing and passed. Reproduced and verified here with `original-awk` (the BSD awk): `ci-scaffold.sh` then `check` pass.
- **Verify**, item by item:
  - The samples run on both platforms: `AppUiTest` (articles, the registration form, settings) and every sample's UI tests pass on the emulator and the iOS simulator with the whole chain merged in (#123: `Android device` 49093029717, `iOS` 49093029643). Trying them by hand is an owner step.
  - Rename, `remove-samples.sh`, `new-feature.sh orders --with-form` (plus a screen and a core module): `check` passes in `Scaffold` on every PR, and `scaffolded ios app` passes the simulator tests and the Xcode build (see CI). The leftover check finds no sample code.
- **CI:**
  - `CI`: #118 49071907480, #119 49118514340, #120 49093020624, #121 49093024022, #122 49093028655, #123 49093029729, #124 49093032433, #125 49093035477.
  - `Scaffold`: on a scaffolded copy (rename, removal, `orders --with-form`, a screen, `core:payments`, then `check :androidApp:assembleDebug`): #119 49118514258, #124 49093032429, #125 49093035499 (also 49078989587 and 49079100553 before the macOS fixes).
  - `Android device` (emulator): #118 49071932007, #119 49118514401 (three attempts, each failed only on a known flake: `twoRowsTappedInOneFrame` twice, then AGP packaging; the same code passed in 49110830291 below), #120 49093020634 (attempt 3; attempts 1 and 2 failed only on the `twoRowsTappedInOneFrame` flake), #121 49093023954, #122 49093028619, #123 49093029717. Every failed attempt in this phase failed only on the known `twoRowsTappedInOneFrame` flake, apart from one AGP packaging error (`IncrementalSplitterRunnable`).
  - `iOS` (simulator): #118 49071941647, #119 49118514289, #120 49093020791 (attempt 3; attempts 1 and 2 hung in `AppShellUiTest`'s first test, the hang below), #121 49093023934, #122 49093028755, #123 49093029643. The failed attempts hit only the first-test hang below.
  - #119's IDs above are of its merged head (7844d0c), corrected in the Phase 31 close-out: earlier versions listed the runs of its first head, with the catalog still split out. With the catalog merged back (the same code, verified on a separate branch before it moved into KMP-3002): `CI` 49110830318, `Scaffold` 49110830334, `Android device` 49110830291, `iOS` 49110840090.
  - `scaffolded ios app` (dispatched on `KMP-3008-skills`): 49093052862: `ci-scaffold.sh`, the simulator tests of the generated `orders` modules and `:composeApp`, and the Xcode build of `Acme Shop Dev` passed, and the template's own `ios` job in the same run passed too. Earlier dispatches failed on the macOS awk bug (49081378023) and the first-test hang (49084315068, 49087406137).

Review-checklist exceptions: none.

Owner steps:
- [ ] Merge #118 → #119 → #120 → #121 → #122 → #123 → #124 → #125 → this close-out, in that order (each is based on the one before)
- [ ] Try the template's samples by hand on an Android phone and the iOS simulator
- [ ] Optional: make `scaffold` a required check in branch protection next to `ci`
- [ ] Delete the merged Phase 30 branches
- [ ] The iOS first-test hang now hits any simulator binary's first UI test (`:composeApp`, the design system, a generated feature), about one iOS run in three in this phase. Together with the Android `twoRowsTappedInOneFrame` flake, it is the case for the Phase 31 ticket proposed in Phase 27; consider moving it ahead
- [ ] The earlier owner steps still stand: the nightly runs, the baseline profile on a real phone

---

## Phase 31: Code health gates ✅

Goal: the codebase stays at the Cycle 3 standard without someone watching it.

Why here: the gates check the final shape from Phases 26–30, so they don't churn.

- [x] ~~Explicit-API mode on every `core:*` module (from the Phase 25 ADR),~~ with KDoc on each public declaration. Dokka fails on undocumented public API in `core` (KMP-3101, #128; **owner decision 2026-12-13:** no explicit-API mode, `public` is never written; **deviation:** Detekt fails `check` on missing KDoc and Dokka reports it, see below)
- [x] Konsist: one rule per Cycle 3 convention not yet covered (state model use, no hand-rolled busy flags, form types, `internal` by default in features, no `Any`-typed collections in public API) (KMP-3102, #129)
- [x] Detekt: complexity thresholds reviewed against the code, `ForbiddenComment` for `TODO` without an issue, and a baseline file kept empty (KMP-3103, #130)
- [x] Dead code: unused public declarations in `core` reported in CI, and removed or justified (KMP-3104, #131)
- [x] An optional mutation-testing pass on `core:common` and `core:presentation`, with the surviving mutants triaged (kept only if a test should catch them) (KMP-3106, #133)
- [x] Coverage floor re-evaluated per layer (domain and validation high, UI glue measured but not gated), `kmp-kover-setup` updated (KMP-3105, #132)

**Verify:** a deliberate violation of each new rule fails `check`, Dokka reports no undocumented `core` API, and the coverage floor is met with the new per-layer split.

Done here:
- **Visibility and KDoc** (#128):
  - KDoc on every public declaration of the shipped `core` modules (`ModuleKind.isShippedCore`), required by `config/detekt/detekt-core.yml`.
  - Implementation details became `internal` or `@PublishedApi internal` (the network engines and error mapping).
  - Explicit-API mode was built first, then dropped at the owner's request (ADR 0018, amended): it put `public` on about 800 declarations, a keyword that only restates Kotlin's default, and `core` is never published as a binary. All of them are gone, the generators and the design-system export write none, and a redundant `public` fails `check` (Konsist `CodingRulesTest.visibilityModifiers_onlyNarrow_neverARedundantPublic`; Detekt `RedundantVisibilityModifier` for class members, build-logic too). A modifier is written only to narrow.
  - The generators write a KDoc where core code needs one.
  - **Deviation from the item:** Dokka with `failOnWarning` also fails on package lists it can't download (hosts outside CI's allowlist), so Dokka only *reports* undocumented API (`reportUndocumented` in shipped core). Detekt is what fails `check`. ADR 0018 is amended to say so.
- **Konsist** (#129):
  - `PublicApiTest`: feature `data`/`presentation` declarations are `internal` but the Koin module, `<feature>Entries` and `<feature>DeepLinks`; no public API takes or returns a collection of `Any`.
  - `ScreenStateTest`: a UI state holds its content in a `LoadState` (no `isLoading` / `error` flags), and a field's error lives in a `FormState`, never next to its input.
  - 22 feature presentation declarations became `internal`; `new-feature.sh` and `new-screen.sh` generate them so.
- **Detekt** (#130):
  - Thresholds reviewed against the measured maxima, recorded in `detekt.yml`.
  - `CognitiveComplexMethod` at 15, outside the design-system components.
  - `ForbiddenComment` for `TODO` / `FIXME` / `STOPSHIP`, unless the `TODO` links an issue.
  - `check` fails when a baseline file has an entry.
- **Dead code** (#131):
  - `DeadCodeTest`: a public `core` declaration that no production code uses and no test names fails `check`.
  - Koin-annotated declarations count as used.
  - `core:testing` and `core:designsystem` are out of scope (the catalog is held to its spec by the parity tests); exceptions need a reason (none today).
  - Findings:
    - `FormPhoneField`, `FormCurrencyField` and `FormCodeInput` had no user and no test. They got `FormInputAdaptersUiTest`.
    - `AppDispatchersImpl` became `internal`.
    - The Scaffold run then found `FormPasswordField` unused once the registration sample is removed. It joined the test.
- **Coverage per layer** (#132):
  - `:coverage:verifyLayerCoverage` splits the merged report into layers. Every package must belong to one.
  - Floors were set about five points under the measured value:

    | Layer | Floor | Measured when set |
    | --- | --- | --- |
    | validation | 90% | 97.0% |
    | domain | 95% | 100% |
    | data | 75% | 83.2% |
    | presentation | 85% | 91.8% |
    | core | 85% | 91.4% |
    | UI glue | not gated | 79.9% |

  - The 70% whole-report floor stays as the backstop.
- **Mutation pass** (#133):
  - A throwaway script, with no new dependency; the `kotlin-mutation-testing` skill isn't installed. It changed one operator at a time in the host-tested `commonMain` code and ran both modules' host tests after each.
  - 106 mutants: 78 killed by tests, 1 by a hang, 16 didn't compile, 11 survived.
  - 10 survivors were real gaps (public defaults, inclusive boundaries) and got tests. All 10 are killed now.
  - 1 is equivalent under one thread (the `AsyncChecks` stale-result guard). A comment next to it says why it stays.
- **Verify**, item by item. Each new rule failed `check` on a deliberate violation:
  - an undocumented public function (Detekt) and a redundant `public` on a top-level function and on a class (Konsist and Detekt);
  - a public feature ViewModel, a `List<Any>` parameter, an `isLoading` flag and a field error next to its input (Konsist);
  - a bare `TODO`, a function of cognitive complexity 26 and a baseline entry (Detekt);
  - an unused public function, object and constant (`DeadCodeTest`);
  - a layer floor above the measured value (`verifyLayerCoverage`).

  Dokka reports no undocumented `core` declaration. Every layer meets its floor.
- **CI:**
  - `CI`: #128 49123815244, #129 49125561666, #130 49126012145, #131 49127931290, #132 49131393323, #133 49131419559.
  - `Scaffold`: #128 49123815341, #129 49125561723, #130 49126012229, #131 49127931273 (on the first head, 49126873339 failed on `FormPasswordField`: a real finding of the new rule, fixed in #131), #132 49131393263 (on the first head, 49127934679 failed because `LayerCoverageTest` named a sample feature; renamed), #133 49131419574.
  - `Android device` (emulator): #128 49123815297 (attempt 3), #129 49125562002 (attempt 2), #130 49126013039, #131 49127931300, #132 49131393301 (attempt 2), #133 49131422681 (attempt 2). Every failed attempt failed only on the `twoRowsTappedInOneFrame` flake or AGP packaging.
  - `iOS` (simulator): #128 49123825476, #129 49125572803 (attempt 3), #130 49126023378, #131 49127931220 (attempt 2), #132 49131393269, #133 49131434161. Every failed attempt hung in `AppShellUiTest`'s first test (the Phase 30 first-test hang).

Review-checklist exceptions: none.

Owner steps:
- [ ] Merge #128 → #129 → #130 → #131 → #132 → #133 → this close-out, in that order (each is based on the one before)
- [ ] Confirm the coverage floors per layer (#132). Changing a floor is your call (`kmp-kover-setup`); these sit about five points under today's numbers
- [ ] Delete the merged Phase 31 branches
- [ ] The flaky-test decision from Phase 30 is still open: in this phase the Android `twoRowsTappedInOneFrame` flake and the iOS first-test hang again needed re-runs on most PRs (see CI)
- [ ] The earlier owner steps still stand: the nightly runs, the baseline profile on a real phone

---

## Phase 32: Supply chain & security baseline ⛔

**Reverted 2026-12-14 (owner decision, #144).** The phase was built (#135–#140, close-out #142) and merged, then the owner reverted all of it in one PR: Gradle dependency verification broke the IDE sync on Windows, and the owner judged the phase not necessary. None of its items are in the template. The items below stay as the record of what was planned.

Goal: a dependency or a secret can't get into the app unnoticed, and the app meets the OWASP MASVS-L1 basics.

Why here: it guards the release pipeline (Phase 23). It doesn't depend on Cycle 3's code shape, so it follows the foundation work.

- [ ] Gradle dependency verification (`gradle/verification-metadata.xml`, sha256), updated together with each dependency upgrade, explained in `kmp-build-logic`
- [ ] `actions/dependency-review-action` on PRs (licenses and known vulnerabilities), and every GitHub Action pinned to a commit SHA
- [ ] Secret scanning: gitleaks in Lefthook and in CI, plus GitHub push protection (an owner setting)
- [ ] One ADR for these tools: what each one catches and what it costs
- [ ] MASVS-L1 checklist in `docs/SECURITY.md`, with each item linked to the code or test that covers it: storage (SecureStore, backup rules), network (TLS only, pins), platform (exported components, deep-link validation), code (R8, no logs in release)
- [ ] Cleartext traffic (Android `networkSecurityConfig`, iOS ATS) refused in every environment except where `dev` needs it, with a test

**Verify:** a PR that adds an unverified dependency, a known-vulnerable one or a fake secret fails CI, and every MASVS-L1 row links to its evidence.

---

## Phase 33: CI efficiency ✅

Goal: a PR gets its answer in minutes, and the expensive runs test only what changed.

Why here: after Phases 26–31 the module set is final, so the module mapping is built once. Phase 21 measured the cost: about 41 minutes of iOS tests, because every module links its own test binary.

- [x] Affected-module selection: a script maps changed files to modules through the module graph (`generateModuleGraph` data). The `ios` and `android-device` PR runs test only those modules and their dependents. Nightly runs everything (KMP-3301, #145; KMP-3302, #146)
- [x] Fewer iOS test binaries (aggregate where the module rules allow) or the iOS job sharded across two runners: whichever measures faster (KMP-3303, #148: sharding)
- [x] A Gradle remote build cache is not adopted unless the measurements show the CI cache is the bottleneck (ADR either way) (KMP-3304, #149, ADR 0020: not adopted)
- [x] `docs/BUILD_TIMES.md` updated with before and after times (KMP-3305, #150)

**Verify:** a PR that touches only one feature runs the iOS tests of that feature, its dependents and `composeApp` only, and the median PR wall time drops.

Done here:
- **Affected modules** (#145, #146):
  - `:documentation:affectedModules` maps changed files to the modules that own them, plus every dependent through any configuration. Docs, skills, scripts, `iosApp/` and other workflows select nothing; any other file outside a module selects everything. Each module writes its own dependencies and test tasks, so the aggregator stays project-isolation safe. The rules are a pure object with 10 unit tests.
  - `scripts/affected-modules.sh` feeds it the PR diff. On a PR, `ios.yml` and `android-device.yml` run the test tasks of those modules only and skip the simulator or emulator when there are none; nightly and manual runs test every module; the Xcode build always runs.
  - It is built on the module dependencies Gradle already knows rather than on the Mermaid output of `generateModuleGraph`, which drops test-only edges: a test-only dependent must be retested too.
- **Shards** (#148): on one commit with every module, one runner took 30.4 min (run 49352162355) and two shards 17.6 min (run 49352168931), for 10 % more runner minutes. Fewer binaries would mean moving tests out of their modules, which the module rules don't allow. A Linux job now picks the modules, and `scripts/ios-shards.mjs` splits a selection heavier than about one feature plus the app across two macOS runners.
- **Build cache** (#149): ADR 0020 (Proposed). Restoring the caches is 13–20 s of a `ci` job, and a PR's `check` already reuses `main`'s outputs.
- **Times** (#150): `docs/BUILD_TIMES.md` "CI efficiency".
- **Verify:**
  - Do-not-merge PR #147 changes one file in `feature/settings/presentation`. Its runs tested only `:composeApp` and `:feature:settings:presentation`:
    - iOS: 17.7 min (run 49351834770) and 15.9 min (run 49362274227), against a median of 26.4 min over 66 earlier PR runs. The simulator tests step took 7.3 min, against 22.8 min for every module.
    - Android device: 4.3 min (run 49351833992), against a median of 10.8 min over 60 earlier PR runs.
  - The median is from two runs after the change; the nightly and later PRs will firm it up.
- **CI:**
  - `CI`: #145 49351385869, #146 49351827213, #148 49362246206, #149 49362442386, #150 49375102689.
  - `Scaffold`: #145 49351385784, #146 49351827401, #148 49362246349, #149 49362442346, #150 49375102701.
  - `iOS` on #148 (run 49362248845): the `select` job passed and split every module into two shards.
    - Attempt 1: shard 2 failed on `CreateProfileUiTest` (see the flaky tests below), and shard 1 got no macOS runner.
    - Attempts 2 and 3: both shards got no runner ("The job was not acquired by Runner … capacity constraints", macOS arm64).
    - Attempt 4 (2026-12-15): green. Every module ran on two runners in 17.6 min. Shard 1 took 7.2 min of tests plus the Xcode build; shard 2 took 11.9 min of tests.
  - `iOS` on #147 (one feature): attempt 3 green, 11.7 min with 2.7 min of simulator tests (run 49368647551). A re-run keeps its first commit, so this still ran the pre-shard workflow.

Review-checklist exceptions: none.

Flaky iOS UI tests seen in this phase: three different text-input tests failed once each with `UncompletedCoroutinesError`:
- `OrdersCreateUiTest`, scaffolded app, nightly 2026-12-13;
- `FormFieldsUiTest`, run 49352162355;
- `CreateProfileUiTest`, #148.

Each passed on other runs. The simulator tests already run one at a time; K/N links for other modules still run beside them. Under ADR 0008 they need an issue before any quarantine.

Owner steps:
- [ ] Decide on the flaky iOS text-input UI tests above: open an issue (ADR 0008), or a follow-up to investigate
- [ ] Set ADR 0020 to Accepted if you agree (#149)
- [ ] Merge #145 → #146 → #148 → #149 → #150 → this close-out, in that order (each is based on the one before); close #147 (verification only) and delete `phase-33-verify-do-not-merge` and `phase-33-ios-shard-experiment-do-not-merge`
- [ ] The baseline profile item (Phase 21) left "keep it or not" to this phase: there is still no real-phone measurement, so it stays until there is one

---

## Phase 34: Background work foundation (WorkManager / BGTaskScheduler) ✅

Goal: a feature can declare background work (periodic refresh, deferred upload, cleanup) once in shared code. It runs through WorkManager on Android and `BGTaskScheduler` on iOS, with the same API, payload types, retry rules, logging and tests on both. Background work is "eventually, maybe": a successful `enqueue` means accepted, not done, and every task runs at least once, possibly more.

Why here: tasks call repositories, so this phase comes after the data foundation (27). It comes after the generator and gates (30, 31) so it lands under the full set of rules, and it extends the generator itself.

**Design:** [docs/plans/background-work-foundation.md](plans/background-work-foundation.md) (design agreed by the owner, 2026-12-09). In short:
- **Module:** `core:background`, one module: the common API and runner, WorkManager in `androidMain` (ADR 0006 amended), BGTaskScheduler in `iosMain`. Feature data modules and `:composeApp` may depend on it. Domain and presentation may not.
- **API:**
  - a typed `TaskDefinition<P>` (a `TaskType` + a `@Serializable` payload + budget, retry and timeout);
  - one thin `BackgroundTaskHandler<P>` per definition (`@Factory`, list injection), which maps a `Result` to `Success`/`Retry`/`Failure`;
  - `BackgroundScheduler` (`enqueue`, `cancel`, `cancelAll`, `observe`), returning `EmptyResult<ScheduleError>`;
  - periodic tasks declared as bindings and (re)scheduled at every launch;
  - unique work by default (`Keep`/`Replace`), typed constraints and a support matrix per platform.
- **Execution:** one shared `TaskRunner` (decode, timeout, max attempts, `CancellationException` rethrown, unexpected exceptions reported) behind one generic `CoroutineWorker` (custom `WorkerFactory`) and the iOS launch handlers.
- **iOS:** two fixed windows (`.background.refresh` / `.background.processing`) and our own persisted queue plus a pure window planner, registered in Kotlin from `iOSApp.init` via `initKoin`. The limits are written down plainly (no guarantee, about 30 s refresh budget, nothing after a force-quit).
- **Not in v1:** expedited work, foreground services, chains, progress, `BGContinuedProcessingTask` (iOS 26).

Tasks (tickets KMP-3401 to 3406, see the plan §11):
- [x] ADR (design, ADR 0006 amendment, `work-testing` under ADR 0007) and catalog entries (`androidx.work` 2.12.0) (KMP-3401, #152; the design ADR is [0017](adr/0017-background-work.md), accepted in Phase 25)
- [x] Common API, `TaskRunner`, registry, `toTaskOutcome`, `LogTags.BACKGROUND`, `ModuleKind`, Konsist rules, `FakeBackgroundScheduler`, `commonTest` suite (KMP-3402, #153; [ADR 0021](adr/0021-core-background-dependencies.md), proposed: `core:background` may use `core:observability` and `core:datastore`)
- [x] Android: on-demand WorkManager init, `WorkerFactory`, `TaskWorker`, mappings, `observe`, host and device contract tests (`TestDriver`) (KMP-3403, #154)
- [x] iOS: window planner, pending store, registration, submission and expiration, `Info.plist` keys, simulator tests (KMP-3404, #155)
- [x] Start-up wiring (`BackgroundWork.start()` from `initKoin`), Koin graph test (KMP-3405, #156). **Manual QA on both platforms is an owner step** (below): a real OS launch can't be forced from CI
- [x] **Real use in `articles`:** a periodic "refresh articles" task (network required) in `feature:articles:data`. It joins a pull-to-refresh through the repository's `SingleFlight` (KMP-3406, #157)
- [x] **Sample feature `feature:backgroundtasks`** (KMP-3407, #158; two deviations, below), one "Background tasks" screen reached from the articles overflow menu, with its own demo tasks and a run log in Room. It shows:
  - one-time work, and unique work (`Keep` vs `Replace`)
  - a network constraint and an initial delay
  - retry with backoff (a task that fails twice, then succeeds) and a permanent failure
  - cancel, live status, and a periodic task switched on and off
  - the platform's "eventually, maybe" behavior, explained on the screen (iOS runs nothing while the app is in the foreground)
- [x] Generator (`new-feature.sh --with-background-task`), the `kmp-background-work` skill and updates to related skills and docs (KMP-3408, #159)
- [ ] **Added on the owner's request (2026-12-19):** every sample task shows what happens after a tap, as a timeline under its row, and a Timer task saves each second it counts, so the screen shows a running task as it runs, and after a pause or a stop how far it got (KMP-3411, #168)

**Verify:**
- `check` and `allTests` pass, with the Kover floor kept. The device and simulator contract tests pass.
- The `articles` refresh and the `backgroundtasks` sample's tasks run when forced: `adb shell cmd jobscheduler run -f <package> <job-id>` on Android, and the LLDB `_simulateLaunchForTaskWithIdentifier` command on an iOS device.
- A task that returns `Retry` is retried with backoff and stops at `maxAttempts`. A cancelled task stops its coroutine.

Done here:
- **Module and API** (#152, #153):
  - `core:background`: `TaskDefinition<P>` (a validated `TaskType`, a payload serializer, `TaskBudget`, `RetryPolicy`, a timeout), `BackgroundTaskHandler<P>`, `TaskOutcome` and `toTaskOutcome()`, `BackgroundScheduler` (`enqueue`, `cancel`, `cancelAll`, `observe`) and `PeriodicTask`.
  - `TaskRunner`: decode, timeout, max attempts, `CancellationException` rethrown, exceptions reported to `CrashReporter`, every run logged under `LogTags.BACKGROUND` without its payload.
  - Payloads are capped at `MAX_PAYLOAD_BYTES`, and golden JSON keeps stored payloads decodable.
  - `FakeBackgroundScheduler` in `core:testing` runs queued tasks through the real runner.
  - Konsist `BackgroundWorkTest`: handlers are internal `@Factory`s in a feature data module's `background` package, `TaskDefinition`s live in a `*Tasks` file, payloads are `@Serializable`, and `androidx.work` / `platform.BackgroundTasks` stay in `core:background`.
  - `checkModuleDependencies`: `feature:*:data` and `:composeApp` may depend on `core:background`. Its own dependencies on `core:observability` and `core:datastore` are the subject of ADR 0021 (proposed).
- **Android** (#154):
  - WorkManager is initialized on demand: the `androidx.startup` initializer is removed.
  - One generic `TaskWorker` is built by a custom `WorkerFactory`. Requests, constraints, backoff and status are pure mapping functions with host tests.
  - Nine device tests on `work-testing`'s `TestDriver`: the handler runs with its payload, constraints, Keep vs Replace, retry with the next attempt, failure is final, cancel, `cancelAll` leaves other work alone, periodic, and a too-large payload is refused.
- **iOS** (#155):
  - Two fixed windows (`.background.refresh`, `.background.processing`) in `Info.plist`, registered in Kotlin from `initKoin`.
  - A persisted queue (`TaskQueue`, a `core:datastore` JSON store) holds one-time and periodic tasks, unique keys, attempts and outcomes. Its planner (`claim`, `complete`, `nextRequest`) is common code with host tests.
  - Each window completes exactly once. Expiration cancels the run and puts the task back with the same attempt.
  - #159 adds that only windows listed in `Info.plist` are registered: iOS throws on any other, so an app that removes the keys doesn't crash.
- **Start-up** (#156):
  - `initKoin()` starts `BackgroundWork` after the graph and the crash hook. Every declared `PeriodicTask` is scheduled at each launch. A periodic task without a handler is reported and skipped.
  - App UI tests start `startKoinGraph()`, which leaves background work out.
  - `KoinGraphTest` checks that `BackgroundWork` resolves and that every periodic task has a handler.
- **`articles`** (#157): `ArticleTasks.Refresh`, Connected, about every 6 hours. `ArticleRefreshHandler` calls `refreshIfStale()`, so a background run and a pull-to-refresh share one request.
- **Sample** (#158): `feature:backgroundtasks` with the `task_run_log` table (schema v3, auto-migration 2→3, with a migration test). Its screen covers every task kind and has a platform note. It is removed by `remove-samples.sh`.
  - **Deviation:** "a periodic task switched on and off" became "Run now" + "Cancel". Periodic tasks are declared and scheduled at every launch, so a cancel lasts until the next launch. A persisted on/off switch would undo that design.
  - **Deviation:** the planned device E2E test with `TestDriver` for "Flaky task" is not written. `TaskWorkerFactory` is internal to `core:background`, so a feature module can't build a worker. The same path is covered by `BackgroundTasksRepositoryImplTest` (`FakeBackgroundScheduler` with the real runner, retried to success) and by `core:background`'s device test `aRetryRunsAgainWithTheNextAttempt`.
  - The WorkManager tag is `<app>.background`, not the plan's bare app name, so `cancelAll` can never match a tag of another library.
- **Generator and docs** (#159):
  - `new-feature.sh --with-background-task` adds a periodic sync with its handler and test. `ci-scaffold.sh` uses it, so `scaffold.yml` checks the output.
  - The `kmp-background-work` skill and updates to five skills.
  - `CLAUDE.md`, `README.md`, `ARCHITECTURE.md` and `NEW_PROJECT.md` (when to keep or remove the `Info.plist` keys).
- **Flake fix** (KMP-3410, #160): `AppUiTest.twoRowsTappedInOneFrame_openOneDetailScreen` failed twice at the #157 head, so ADR 0008 called for an investigation.
  - "Summary of article 1 exists but is not displayed" was a second detail screen pushed on top of the first.
  - Taps reach `goTo` through each screen's effects one after the other. On a slow emulator, drawing the first screen took longer than the 300 ms push window, so the queued second tap passed both guards. A real user on a slow phone could hit it too.
  - `onPushShown()` now restarts the window, with a new navigator test for a slow frame.
- **Timer** (KMP-3411, #168, on the owner's request): the sample's "Long task" became a Timer.
  - `TimerDemoHandler` counts to 60, one second at a time, and saves each second to a one-row `timer_run` table (schema v4, auto-migration 3→4, with a migration test). Each write names its run id, so a late write from a replaced attempt changes nothing.
  - The screen shows the count and a progress bar under the task, with the attempt, the start time and the last counted second. It also says when the system paused the app mid-count (clock time the count didn't advance), and when the process ended before the count did.
  - No new `core:background` API: progress lives in the feature's own table, the same on both platforms, and it survives the process. `kmp-background-work` now names this as the way to show how far a task got.
- **A timeline per task** (KMP-3411, #168, on the owner's request: "I want to be able to see what actually happens when I click each button").
  - The run log (`task_run_log`, one row per finished attempt, in one list under the tasks) became an event log: `task_event`, one row per thing that happened, shown under its own task with the design system's `Timeline`, oldest first.
  - The repository writes what was asked and what the platform said: scheduled (when it can start, and "once online" for When online), kept or replaced (unique work tapped again while one waits), refused (with the reason), cancel tapped.
  - The handlers write what each attempt did: started, succeeded, asked for a retry (with when the next attempt can start, from the task's `RetryPolicy`), failed or gave up on the last attempt, stopped while running. The daily cleanup also says how many week-old events it removed.
  - Still one schema bump: v4 drops `task_run_log` (`@DeleteTable`, its rows were demo runs) and adds `task_event` and `timer_run`. The migration test checks the articles survive.
- **Verify:**
  - `check` passes on each PR. `allTests` runs on CI (host there, the iOS simulator in the `ios` workflow), and the Kover floors are kept: presentation 92.3%, data 85.6%, core 89.6% at #158.
  - Retry with backoff and `maxAttempts`: `TaskRunnerTest.aRetry_staysARetry_untilTheLastAttempt_thenIsAFailure`, the device test `aRetryRunsAgainWithTheNextAttempt` and `TaskQueueSchedulerTest.aRetryWaitsForItsBackoffWithTheNextAttempt`.
  - A cancelled task stops its coroutine: `TaskRunnerTest.cancellation_reachesTheHandler_andIsRethrown_notTurnedIntoAnOutcome`, the device test `cancelStopsThePendingTask` and `anExpiredWindowPutsTheRunningTaskBackWithTheSameAttempt`.
  - Running the `articles` refresh and the sample's tasks when forced on a real OS (`adb shell cmd jobscheduler run -f`, LLDB `_simulateLaunchForTaskWithIdentifier` on an iPhone) is an owner step. Its checklist is in `kmp-background-work` [Manual QA](../.claude/skills/kmp-background-work/SKILL.md#manual-qa-release-checklist).
- **CI:**
  - `CI`: #152 49441202921, #153 49447935999, #154 49447937718, #155 49447940484, #156 49447985940, #157 49448718032, #158 49452277934, #159 49454081210, #160 49459728714.
  - `Scaffold`: #152 49441202795, #153 49447936074, #154 49447937600, #155 49447940564, #156 49447985894, #157 49448718069, #158 49452277947, #159 49454081194, #160 49459728611.
  - `Android device` (emulator): #154 49447937629 (attempt 2), #156 49447987467, #160 49459729518 (first attempt, `twoRowsTappedInOneFrame` included). Attempt 1 at #154 failed only on `twoRowsTappedInOneFrame` and an offline emulator (`ConnectivityObserverContractTest`). #157 (49448719022, attempts 1 and 2) and #158 (49452279070) failed only on `twoRowsTappedInOneFrame`. Failing twice at one head led to the investigation and fix in #160 (below); #157 and #158 are verified through #160, which contains them. An earlier #154 head (49445576022) found two real test mistakes, fixed in the PR.
  - `iOS` (simulator): #153 49447936056 (an earlier head, 49443602201, found a `ConcurrentModificationException` in `FakeBackgroundScheduler` on Kotlin/Native, fixed in the PR), #155 49447940537, #156 49447987630, #157 49448719244 (attempt 3; attempt 1 hung in `AppShellUiTest`'s first test, attempt 2 was cancelled by the runner before any test ran), #158 49452278206, #159 49454082180, #160 49459728978.

Owner steps:
- [ ] Merge #152 → #153 → #154 → #155 → #156 → #157 → #158 → #159 → #160 → this close-out, in that order (each is based on the one before)
- [ ] Accept or reject [ADR 0021](adr/0021-core-background-dependencies.md) (`core:background` → `core:observability`, `core:datastore`)
- [ ] Manual QA on a real Android device and an iPhone: the `articles` refresh and each `backgroundtasks` task, forced as in `kmp-background-work` [Manual QA](../.claude/skills/kmp-background-work/SKILL.md#manual-qa-release-checklist), and the sample screen shows the right status and log
- [ ] Delete the merged Phase 34 branches
- [ ] Confirm the `twoRowsTappedInOneFrame` fix (#160) holds on the next nightlies. The iOS first-test hang (`AppShellUiTest`) is still open and needed re-runs in this phase too (see CI)

---

## Phase 35: Platform services (owner gate per item) ✅

Goal: vendor-free plumbing that most apps need, behind small interfaces in `core`, each with Android and iOS implementations and contract tests. Where each part goes:
- the interfaces and platform bindings in one new `core:platform` module (created only if at least one item is picked);
- reusable visuals (the permission rationale dialog) in `core:designsystem`;
- Compose glue (`rememberPermissionRequester`, collecting lifecycle) in `core:presentation`.

 **The owner picks the items.** An item not picked moves to "Decisions and not adopted".

**Picks (2026-12-15):** the owner left the choice to the implementation: "clean, reusable, maintainable, scalable, testable". Each item is adopted only where the app has a real user for it ([ADR 0022](adr/0022-core-platform.md), proposed):
- **External intents:** adopted as `ExternalActions` in `core:platform`, with open URL, share text and open app settings. Email goes through `openUrl("mailto:…")`. The in-app browser waits for a feature (it needs a new library).
- **App lifecycle:** adopted in its Compose form (`LifecycleStartEffect` → a `UiEvent`), used by the articles list to refresh stale data on return to the foreground. There is no `AppLifecycleObserver` `Flow`: nothing outside the UI needs one.
- **Runtime permissions** and **in-app review / update prompts:** not adopted, see "Decisions and not adopted".

Tickets:
- KMP-3501: `core:platform`, `ExternalActions` on both platforms, contract tests, `FakeExternalActions`, ADR 0022.
- KMP-3502: `articles` detail: share, and open the link through `ExternalActions`.
- KMP-3503: `backgroundtasks`: "Settings" on the iOS not-permitted message.
- KMP-3504: `articles` list: refresh stale data on return to the foreground.
- KMP-3505: skills and docs.
- KMP-3506: close-out.

Why last: it is optional, and it builds on the data (27) and presentation (28) foundations. Background work is not on this list: it has its own phase (34).

- [x] **App lifecycle:** `AppLifecycleObserver` (foreground/background as a `Flow`), used for example to refresh stale data on resume (adopted in its Compose form, without the `Flow`: KMP-3504, #165)
- [ ] **Runtime permissions:** one `PermissionController` (status, request, open settings) for camera, notifications and location, and a reusable rationale dialog in the design system (not adopted, see "Decisions and not adopted")
- [x] **External intents:** open a URL (in-app browser or external), share text or a file, compose an email, open app settings (open URL, share text, email via `mailto:`, open settings: KMP-3501..3503, #162–#164; the in-app browser and file sharing wait for a feature)
- [ ] **In-app review and app update prompts:** interfaces only. The store SDKs come through an ADR when an app needs them (not adopted, see "Decisions and not adopted")

**Verify:** each picked item's contract tests pass on an Android device and the iOS simulator.

Done here:
- **`core:platform`** (KMP-3501, #162), made with `new-core-module.sh platform --for presentation`:
  - `ExternalActions` (`openUrl`, `shareText`, `openAppSettings`), each returning `EmptyResult<ExternalActionError>` (`UnsupportedUrl`, `NoHandler`).
  - `ExternalUrls.validate` allows only `https`, `http`, `mailto` and `tel`, so a link from the backend can't open an app-internal or `javascript:` scheme.
  - Android: intents with `FLAG_ACTIVITY_NEW_TASK` from the application context. A missing handler or a `SecurityException` becomes `NoHandler`.
  - iOS: `UIApplication.openURL`, and `UIActivityViewController` from the top view controller with an iPad popover anchor.
  - `FakeExternalActions` in `core:testing` records each call and takes a `nextResult`. The app UI tests bind it at the device boundary.
  - [ADR 0022](adr/0022-core-platform.md) (proposed) records the picks.
- **Real use:**
  - `articles` detail (#163): "Read on site" and a new Share action go through `ExternalActions` from the ViewModel, so the effect `OpenUrl` and `LocalUriHandler` are gone. A failure becomes an app message.
  - `backgroundtasks` (#164): when iOS refuses a task (not permitted), the message has a "Settings" action that opens the app's settings. Other errors stay plain messages.
  - `articles` list (#165): `LifecycleStartEffect` sends `ScreenStarted`, and the ViewModel answers with an if-stale refresh. Coming back after hours shows fresh articles, and a fresh list costs no request.
- **Docs** (#166): `CLAUDE.md`, `README.md`, `ARCHITECTURE.md`, `NEW_PROJECT.md`, `kmp-compose-architecture` (lifecycle example now points at live code), `kmp-module-structure`. #163 already updated `kmp-compose-architecture` (Platform actions), `kmp-presentation-mvi` and `kmp-navigation`.
- **Verify:**
  - `check` passes on each PR, and the iOS compiles pass locally.
  - The contract tests pass on the emulator (`ExternalActionsTest`, which checks the intents with an `ActivityMonitor`) and on the iOS simulator (`ExternalActionsSimulatorTest`).
  - Kover: `ExternalActionsImpl` and `ExternalIntents` are device-only classes (`DEVICE_ONLY_CLASSES`), like the other platform implementations. The URL rules are covered on the host by `ExternalUrlsTest`.
- **CI:**
  - `CI`: #162 49485374204, #163 49485884314, #164 49486144449, #165 49486613349, #166 49486727594.
  - `Scaffold`: #162 49485374271, #163 49485883927, #164 49486144463, #165 49486613326, #166 49486727595.
  - `Android device` (emulator): #162 49485375887, #163 49485886156, #165 49486639342 (attempt 2; attempt 1 failed before any test ran, in AGP's `packageAndroidDeviceTest` for `feature:articles:presentation`, which packages cleanly locally on the same code).
  - `iOS` (simulator): #162 49485375458, #163 49485884279, #165 49486640075.
  - #164 and #166 carry no device or simulator labels: #164 is covered by ViewModel tests, and #166 changes docs only.

Owner steps:
- [ ] Merge #162 → #163 → #164 → #165 → #166 → this close-out, in that order (each is based on the one before, and #162 on the Phase 34 close-out #161)
- [ ] Accept or reject [ADR 0022](adr/0022-core-platform.md) (`core:platform` and the picks)
- [ ] Manual QA on a real Android device and an iPhone: open an article on its site, share it (the share sheet shows the title and link; on iPad it opens from the top bar), "Settings" on the iOS not-permitted message opens the app's settings, and the article list refreshes after the app has been in the background longer than the staleness window
- [ ] Delete the merged Phase 35 branches

---

## Cycle 4 (Phases 36–39): code that stays easy to change

Proposed 2026-12-19 after a code audit, with two items added by the owner the same day, **approved by the owner on 2026-12-19**. The phases run in order.

**What this cycle is for.** The owner postponed the handbook cycle again (2026-12-19) "to continue improving the codebase … clean, scalable, reusable, maintainable, and readable code". Cycle 4 fixes what the audit and the owner found: CI results that can't be trusted, UI that flickers on launch, code a feature repeats, and database changes that take too many steps. Cycle 3's rules and review checklist still apply to every PR.

**Order and why.** CI comes first, so the tests the later phases add give results that can be trusted (an iOS UI test that times out at random hides a real failure). The UI fixes come next: users see them. Then the code each feature writes (38), and the database workflow (39).

| # | Phase | Depends on | Status |
| --- | --- | --- | --- |
| 36 | [CI you can trust](#phase-36-ci-you-can-trust) | 33 | ✅ 2026-12-19 (owner steps open) |
| 37 | [No flicker, and a visible switch](#phase-37-no-flicker-and-a-visible-switch) | 36 | ✅ 2026-12-19 (owner steps open) |
| 38 | [Less code per feature](#phase-38-less-code-per-feature) | 36 | ✅ 2026-12-19 (owner steps open) |
| 39 | [Database changes in fewer steps](#phase-39-database-changes-in-fewer-steps) | 36 | ✅ 2026-12-19 (owner steps open) |

## Phase 36: CI you can trust ✅

Goal: a red CI run means a real failure, and a green one means the code was checked. No retries added to hide a failure (ADR 0008).

- [x] KMP-3601: this cycle in the roadmap (#169)
- [x] KMP-3602 (#170): the iOS UI test that fails with `UncompletedCoroutinesError` ("did not run to completion" after 1 min). It was seen four times, each time in the first test of its class (`AppShellUiTest`, `OrdersCreateUiTest`, `BackgroundTasksHomeUiTest`, `CreateProfileUiTest`). The first step measures where the minute goes (per-test timings printed in every run); the fix follows the cause.
- [x] KMP-3603 (#171, a 6 GB Gradle heap for the device test build): the Android device test that fails before any test runs, in AGP's `packageAndroidDeviceTest` (`IncrementalSplitterRunnable`, no cause printed). Print the cause, then fix it.
- [x] KMP-3604 (#172): GitHub Actions still on the deprecated Node 20 runtime (`checkout`, `setup-java`, `upload-artifact`, `setup-gradle`, `cache` at v4) move to releases on Node 24.
- [x] KMP-3606 (no PR needed): the device nightlies failed 2026-12-15 to 12-18 on `twoRowsTappedInOneFrame` before its fix (#160) merged; confirm on the nightlies since.
- [x] KMP-3607 (#177): after KMP-3602 the first UI test of a binary still stalled once on its own machine (`ButtonsUiTest.pillButton_click_callsOnClick`, 135 s with no compile beside it; main 50454135475 and #174 50456171595, both shard 2). A failed iOS shard prints the simulator's errors and faults of the test window, so the next stall names its cause; the fix follows it.
- [x] KMP-36xx: close-out (written in KMP-4001, after the owner confirmed on 2026-12-19 that the phase is complete)

**Verify:** the iOS and device workflows pass on every PR of the phase without a manual re-run caused by these failures, and two nightlies of each pass. The timings show the cause of KMP-3602 before and after its fix.

Result (2026-12-19, closed at the owner's word; all its PRs merged: #169, #170, #171, #172, #177):
- **Fixed:** the device test build's memory failure (#171), the Node 24 actions (#172), per-test timings and the simulator's errors and faults in every failed iOS shard (#170, #177).
- **KMP-3606:** the device nightly passed on 2026-12-19 (50466449683, dbda419), the first after #160; the four failures before it (12-15 to 12-18) ran without the fix.
- **Not met, carried open:** the first UI test of an iOS test binary still stalls now and then: nightly 50462354290 (2026-12-19) and #181's run 50487777367 (`FormFieldsUiTest`). The logs #177 added are the evidence for its cause; the fix is under "Later" (CI leftovers), at the owner's decision to postpone it.

Owner steps:
- [ ] Delete the Phase 36 branches (`KMP-3601`…`KMP-3607`)

## Phase 37: No flicker, and a visible switch ✅

Added by the owner (2026-12-19). Goal: the app shows no state it isn't in: no empty list before the cached one, no light theme before the chosen dark one, and the `LabeledSwitch` stays visible. Each fix goes where every feature gets it, not into one screen.

- [x] The article list shows "empty" for a moment before the cached articles. Cause: the list's refresh check and its first database read start together, and when the check ends first the screen turns "loading" into "empty" (`refreshing(false)` in `ArticleListContract.kt`). Fix: "not read yet" is a state of its own. A list stays loading until its local source has answered once, through one shared, tested rule in `core:presentation` that the articles list and the generator use. A separate `isPreLoaded` flag would be a second source of truth next to `LoadState` (ADR 0011). A test reproduces the ordering. (KMP-3701, #173: `Observation.awaitFirstValue` lets the refresh wait for the first local read, and `withLocalRows` / `withRefresh` in `LoadStateMappers` keep a list loading until its rows have answered; the articles list and `new-feature.sh` use them, and a ViewModel test ends the refresh before the first read.)
- [x] The app launches in the light theme before the chosen dark one. Cause: until the stored choice is read, the appearance is the fresh-install default (`SettingsAppearanceSource`), and the Android window theme is always light. Fix: `AppearanceSource` says when the choice is known. Android keeps its splash screen until then (`core-splashscreen`, in the stack), with a time limit, and iOS draws the first frame with the choice. The window theme follows day/night. (KMP-3702, #174, reworked with the owner: one rule for every store instead of a "known" flag per value, [ADR 0023](adr/0023-preload-what-the-first-frame-shows.md), proposed. A store the first frame reads is bound as a `@Named` `Preload` (`KeyValueStore<*>.preload(name)`, `awaitFirstRead()`); `LaunchGate` in `:composeApp` runs every preload side by side and opens after all have read once or after `LIMIT` (1 s), logging the late ones. The Android splash stays until the gate opens, and `AppShell` creates no ViewModel before it, so a ViewModel's first state is the stored value. The settings file is the first preload; Konsist checks that every `Preload` binding is named.)
- [x] The same kind of bug elsewhere: the settings screen starts from defaults before it reads the store (its switch can jump), and the system bar icons may follow the system instead of the app's theme (checked first). (The settings screen reads the preloaded file, so it starts from the stored values: #174. The system bar icons did follow the system: KMP-3703, #175, `SystemBarsFollowTheme(themeMode)` sets them from the app's theme, with `enableEdgeToEdge` on Android and the host view controller's style on iOS, and `ThemeMode.isDark(systemDark)` in the design system.)
- [x] `LabeledSwitch` turns invisible when the theme changes with wallpaper colors on (Android 12+). The code review (`LabeledSwitch`, `AppTheme`, the dynamic scheme, Material 3's `Switch`) found no cause yet. First a device test on the API 34 emulator that changes the theme with dynamic color and checks the switch is drawn; the fix follows the cause, in the design system, without a workaround. If the cause is in Material 3, the smallest fix that keeps the design-system architecture, with the upstream report. (KMP-3704, #176. Cause: in the design system, not Material 3. `LabeledSwitch` passed its `Color.Unspecified` slots to `SwitchDefaults.colors(...)`, whose parameters default to token values, so an unspecified slot became the color and drew nothing. Fix: `SwitchDefaults.colors().copy(...)`, which keeps the theme's color for an unspecified slot. `LabeledSwitchUiTest` (shared, runs on the emulator and the simulator) counts the track and thumb pixels, checked and unchecked, with and without dynamic color, across light, dark and system; it failed before the fix, with no track or thumb pixels. No upstream report: Material 3 works as documented.)
- [x] Skills and docs; close-out (each PR updated its skills: `kmp-presentation-mvi`, `kmp-unit-testing`, `kotlin-flows` and the generator for #173; `kmp-data-layer` "Preloaded stores", `kmp-di-koin`, `kmp-ui-testing` and `theme.md` for #174; `kmp-compose-architecture` for #175; `kmp-compose-components` "Material 3 First" for #176. `CLAUDE.md` names `Preload` and `LaunchGate` in this close-out.)

**Verify:** tests reproduce each bug before its fix and pass after it, on the host and on the device or simulator where the bug is platform-specific. Manual QA on Android 12+ with wallpaper colors, and on iOS.

Result (2026-12-19):
- **Tests:**
  - #173: the articles ViewModel test that ends the refresh before the first local read; the `LoadStateMappers` tests.
  - #174: `LaunchGateTest` (opens after every preload, opens at the limit, opens with no preload), two `KeyValueStoreIntegrationTest` cases (the first read gives the stored value; a missing or corrupt file ends it with the default), `KoinGraphTest` (the gate resolves, the settings file is a preload) and the Konsist rule for named preloads. The shell UI tests (`AppShellUiTest`, `AppUiTest`) run behind the real gate.
  - #175: `ThemeModeTest` on the host, `SystemBarsFollowThemeTest` on the simulator.
  - #176: `LabeledSwitchUiTest`, red before the fix (`Android device` 50457640660 on 96b6347: no track or thumb pixels when checked) and green after it.
- **CI (last run of each PR):**
  - `CI`: #173 50455210546, #174 50474270289, #175 50474604144, #176 50459274531.
  - `Scaffold`: #173 50455210590, #174 50474270269, #175 50474604153, #176 50459274547.
  - `Android device` (emulator): #173 50455210743, #174 50474270204, #175 50474604154, #176 50459274543.
  - `iOS` (simulator): #173 50455210809, #174 50474270220, #175 50474604162, #176 50459274588.

Owner steps:
- [ ] Accept or reject [ADR 0023](adr/0023-preload-what-the-first-frame-shows.md) (preload what the first frame shows)
- [ ] Manual QA on an Android 12+ device with wallpaper colors on: with dark chosen, a cold start shows no light frame; the settings switches don't jump; the status bar icons follow the app's theme, not the system's; the settings switch stays visible while the theme changes between light, dark and system. On an iPhone: the same cold start and status bar checks.
- [ ] Delete the merged Phase 37 branches

## Phase 38: Less code per feature ✅

Goal: a feature writes only what is its own.

- [ ] ~~An ADR on use cases that only pass a call to the repository (14 of 15 today): a ViewModel may use the repository interface when there is no logic, enforced by Konsist, and the generator follows it~~ Built, then dropped at the owner's request (**owner decision 2026-12-19:** use cases stay a layer of their own, even when they only pass a call on, as [ADR 0010](adr/0010-use-cases-are-plain-classes.md) says). KMP-3801, #179, was closed unmerged and its ADR 0024 never landed; #182, which was stacked on it, reverts it (5078d59), so `main` keeps all 16 use cases.
- [x] One shared "Back" content description instead of one per feature (articles, backgroundtasks, registration, settings, the generator) (KMP-3802, #181: `cd_back` in `core:designsystem`, exposed as `TopBarDefaults.backContentDescription`; the four feature strings are gone, and `new-screen.sh` uses the shared one. The articles "not found" button keeps its own visible label, `articles_detail_not_found_back`.)
- [x] `values-in` generated from `values-id` (6 modules keep two identical copies today) (KMP-3803, #180: `cmp.library` serves `commonMain` Compose resources from a synced copy, `syncComposeResourcesWithLegacyLocales`, that adds `values-in` from `values-id`, `iw` from `he` and `ji` from `yi` (`ComposeResourcesConfig.LEGACY_LOCALE_CODES`). The six copies are gone, and the scaffold scripts write none. `LocalizationTest` fails on a hand-written legacy folder, and the device test `LegacyLocaleResourcesTest` reads Indonesian under `in`.)
- [x] `UserMessageController.post(UiText)` for the 6 call sites that wrap a text in a `UserMessage` (KMP-3804, #182: the six call sites and both generators use `post(text)`; a `UserMessage` is built only for an action or another duration. Konsist `ScreenStateTest.aPlainMessage_isPostedAsItsText` fails on `post(UserMessage(text))`.)
- [x] `LocaleFormat.time`: times in the user's 12- or 24-hour format (KMP-3805, #183: `LocaleFormat.time(time, hourCycle)` uses the locale's medium time pattern with the hour cycle the user chose; `deviceHourCycle()` reads Android's 24-hour setting and the iOS `j` template. The background tasks timeline and timer keep `LocalTime` in their UI models and format it where it is drawn.)
- [x] Skills and docs; close-out (each PR updated its skills: `kmp-compose-components` for #181 and #180, `kmp-build-logic` for #180, `kmp-presentation-mvi` and `kmp-form-validation` for #182, `kmp-presentation-mvi` for #183. `CLAUDE.md` names `LocaleFormat` in this close-out. A full `check` on the four branches merged together passed before they were merged.)

Result (2026-12-19):
- **Tests:**
  - #181: the screens' UI tests find the back button by `TopBarDefaults.backContentDescription`.
  - #180: `LocalizationTest.legacyLocaleCodes_areLeftToTheBuild` (Konsist) and `LegacyLocaleResourcesTest` on the emulator (`in` gives "Tutup", English gives "Dismiss"). The debug APK holds `values-in/strings.commonMain.cvr`, the same size as `values-id`.
  - #182: `UserMessageControllerTest.aText_isPostedAsAPlainMessage` and the Konsist rule.
  - #183: `LocaleFormatTest` (en-US and id-ID in both cycles, midnight, noon, end of day), `HourCycleTest` (hour letters, day period added or dropped, quoted text kept) and the background tasks UI tests, which build the expected text with the device's hour cycle.
- **CI (last run of each PR):**
  - `CI`: #180 50492877622, #181 50487777202, #182 50490276865, #183 50489074087.
  - `Scaffold`: #180 50492877630, #181 50487777196 (attempt 2; attempt 1 failed on a Maven Central 429 before any test ran), #182 50490276863, #183 50489074122.
  - `Android device` (emulator): #180 50492877587, #181 50487777344 (attempt 2; attempt 1 failed resolving `kotlin-test` before any test ran), #183 50489074366. #182 had no label: it changes no platform code.
  - `iOS` (simulator): #180 50492877609, #183 50489074304, #182 none (no label). #181 50487777367 **failed** on shard 2: `FormFieldsUiTest.leavingAField_showsItsError_andAnnouncesIt_butNotOnAFieldNeverVisited` (`core:presentation`, a module #181 doesn't change) timed out with `UncompletedCoroutinesError`. It was merged before a re-run. The same code passed in #183's run 50489074304, which includes #181's commit and runs `core:presentation`. This is the second time the iOS stall from Phase 36 has shown up (nightly 50462354290 was the first), so it stays an open Phase 36 item.
- **`main` after the merges** (8cc50ea): `CI` 50493746414 and `Scaffold` 50493746403 pass.

Owner steps:
- [ ] Delete the Phase 38 branches (`KMP-3801`…`KMP-3805`, and this close-out once merged)

## Phase 39: Database changes in fewer steps ✅

Goal: adding a table or a column is one generator run and a test, not a checklist.

- [x] `scripts/new-table.sh`: entity, DAO, the `AppDatabase` entries with the version bump, the DI binding and the tests (KMP-3901, #187: `new-table.sh <feature> <Model> [--table <name>]` writes the entity, the DAO, the `AppDatabase` entries, a `@Single` provider in `CoreDatabaseModule` and `<Model>DaoIntegrationTest`. On the empty shell the first table takes `PlaceholderEntity`'s place at version 1; every later table bumps the version with an auto-migration, logs it in the KDoc and gets `<Model>MigrationIntegrationTest`, and the script stops when the previous version's schema isn't committed. Next to the samples it prints that `remove-samples.sh` would reset the lists. `ci-scaffold.sh` runs both cases. `lib/scaffold.sh` gained `add_to_class_body`, which gives a class a body when ktlint removed the empty one. Room `@Entity` classes joined the coverage exclusions next to Koin `@Module`: a new table's entity has no host caller yet, and pulled the scaffold's data layer to 73.7%, under its 75% floor.)
- [x] Migration tests read the old schema's SQL from the exported JSON, instead of a copy in the test (KMP-3902, #186: the `room` plugin writes the committed `schemas/<database>/<version>.json` as `exportedSchemas` into a generated `commonTest` directory (`generateExportedSchemas`, `ExportedSchemas` in build-logic `room/`, unit-tested), and `createExportedSchema<AppDatabase>(version = n)` builds that version on the emulator and the simulator. The hand-copied `SchemaV1..V3` constants and `ExportedSchemaTest` are gone. Android Lint's tasks depend on the generator explicitly, because Lint reads the sources as plain paths.)
- [x] The `kmp-data-layer` excerpt of `AppDatabase` quotes only lines that rarely change, so a new table doesn't break `check-skills` (KMP-3903, #185: the live excerpt quotes the `@Database` / class shape with `// …` for the lists, and an illustrative block shows them. With a table added by hand, the new excerpt passes and the old one failed.)
- [x] Skills and docs; close-out (each PR updated its skills: `kmp-data-layer` for #185, #186 and #187; `kmp-integration-testing` and `kmp-build-logic` for #186; `kmp-module-structure` and `kmp-kover-setup` for #187, which also updated `NEW_PROJECT.md`, `ARCHITECTURE.md` and `CLAUDE.md`.)

Result (2026-12-19):
- **The goal, honestly:** a table is one generator run. A column is still a hand edit (the entity field, a version bump with `AutoMigration`), but its migration test no longer copies SQL: it builds the old version with `createExportedSchema` (`kmp-integration-testing` "Migration tests"). No generator for columns was planned in this phase.
- **Tests:**
  - #186: `ExportedSchemasTest` (build-logic: statement order, placeholders, views, setup, Kotlin escaping, an empty map); `AppDatabaseMigrationIntegrationTest` 1 → 2, 2 → 3, 3 → 4 on the new helper, green on the emulator and the simulator. The generated v1 SQL is the same string as the removed `SchemaV1`.
  - #187: the scaffolded app's `OrderDaoIntegrationTest`, `OrderLineDaoIntegrationTest` and `OrderLineMigrationIntegrationTest` (1 → 2) compile and pass `check` (`Scaffold`); a local run next to the samples (4 → 5) passed `:core:database:check`.
- **CI (last run of each PR):**
  - `CI`: #185 50497367028, #186 50497436264, #187 50499069462.
  - `Scaffold`: #185 50497366896, #186 50497436367, #187 50499069465.
  - `Android device` (emulator): #186 50497436615, #187 50499069677. #185 is docs only.
  - `iOS` (simulator): #186 50497437442, #187 50499070104.
  - `main` after the merges (5b97a81): `CI` 50505545950 and `Scaffold` 50505545939 pass.

Owner steps:
- [x] KMP-3905 (2026-12-24, found in review): `new-table.sh` adds the migration also when `autoMigrations` (or `entities`) spans several lines; before, it raised the version and skipped the migration without a word, and the app would crash on update. It now stops when an edit changes nothing, and `ci-scaffold.sh` covers the case
- [ ] Delete the Phase 39 branches (`KMP-3901`…`KMP-3903`, and this close-out once merged)

---

## Cycles 5–7 (Phases 40–47): foundations, then data and screens, then tests

**All three cycles approved by the owner on 2026-12-19.** The plan was proposed after a code review and the owner's eleven items (below), and revised twice in discussion: one Room database stays the default (a database per feature was dropped as overengineering), and a preference store is preloaded only when the first frame shows it. The phases run in order, one at a time.

**What these cycles are for.** The owner asked for improvements to the code itself, "not just additional documentation, processes, or infrastructure without clear benefits to the actual implementation". Cycle 5 fixes the foundations every feature sits on: how the app gets its environment, how dependencies are wired and how data is stored. Cycle 6 adds the data and screen patterns real apps need, built on those foundations. Cycle 7 hardens the code of every earlier phase with tests that find bugs nobody wrote a case for.

**Order and why.**
- **40 first:** running QA from Android Studio fails today, and the environment config is read by every module.
- **41 before 42:** a preference store with its own type only helps once Koin finds dependencies by type.
- **42 before 43:** both change the data layer; the smaller change lands first.
- **44 before 45 and 46:** the new screens are built with the new skeletons and system-bar handling.
- **47 last:** it tests the code from every phase before it.

**Rules for every ticket:** its own branch and PR (stacked on the one it needs), the full local gate, the scaffold check when the generators or samples change, the skills, generators, `remove-samples.sh` and `// sample:` markers updated in the same PR (`node scripts/check-skills.mjs`), and an ADR for every new library or architecture decision.

**Kept as decided:** use cases stay a layer of their own (ADR 0010); Koin annotations and the build-time graph check stay (ADR 0005), only the string identifiers go; Phase 32's tooling, sign-in, feature flags and the remote build cache aren't proposed again.

**The owner's items, by phase:**

| Item | Phase |
| --- | --- |
| 1. Switching environments and running from Android Studio | 40 |
| 2. Entities and DAOs all declared in `AppDatabase` | 43 |
| 3. More than one Room database | 43 |
| 4. Many DataStore preference groups | 42 |
| 5. One repository injected with many stores | 42 |
| 6. String identifiers in Koin (`@Named`, `@ComponentScan("…")`) | 41, and KMP-4204 in 42 |
| 7. Navigation bar colors that differ between screens and themes | 44 |
| 8. A shimmer that follows the real layout, with configurable animation, timing and colors | 44 |
| Data that works in more situations | 45 |
| Navigation and screens | 46 |
| Tests that find more bugs | 47 |

| Cycle | # | Phase | Depends on | Status |
| --- | --- | --- | --- | --- |
| 5 | 40 | [Run any environment from Android Studio](#phase-40-run-any-environment-from-android-studio-) | 39 | ✅ 2026-12-19 (owner steps open) |
| 5 | 41 | [Type-safe dependency injection](#phase-41-type-safe-dependency-injection-) | 40 | ✅ 2026-12-20 |
| 5 | 42 | [Preferences that scale](#phase-42-preferences-that-scale) | 41 | ✅ 2026-12-20 (owner steps open) |
| 5 | 43 | [One database by default, more when needed](#phase-43-one-database-by-default-more-when-needed-) | 42 | ✅ 2026-12-20 (owner steps open) |
| 6 | 44 | [The design system for real layouts](#phase-44-the-design-system-for-real-layouts-) | 43 | ✅ 2026-12-20 (owner steps open) |
| 6 | 45 | [Data that works in more situations](#phase-45-data-that-works-in-more-situations-) | 43, 44 | ✅ 2026-12-20 (owner steps open) |
| 6 | 46 | [Navigation and screens](#phase-46-navigation-and-screens-) | 44 | ✅ 2026-12-21 (owner steps open) |
| 7 | 47 | [Tests that find more bugs](#phase-47-tests-that-find-more-bugs-) | 45, 46 | ✅ 2026-12-21 (owner steps open) |

## Cycle 5 (Phases 40–43): foundations

## Phase 40: Run any environment from Android Studio ✅

Goal: pick the environment in Build Variants, run it on the device chosen in the toolbar, and get the same environment in the app and in all its shared code.

Found (owner's item 1, with the owner's screenshot of 2026-12-19):
- The `.run/` configurations (`androidApp DEV|QA|PROD`) are Gradle task configurations (`:androidApp:runDebug` with the environment as a Gradle property), so Android Studio's device picker reports "Not applicable".
- `installDebug` installs on every connected device; `runDebug` then starts the app with `adb` and no device chosen, and fails with `adb: more than one device/emulator` when two are connected.
- The environment is a Gradle property, not a build variant: QA builds as `androidApp-debug.apk`, and a build Android Studio starts its own way compiles the shared modules for `dev`.

- [x] KMP-4001: Cycles 5–7 in the roadmap, Phase 36 closed, the postponed items under "Later"
- [x] KMP-4002: an ADR amending ADR 0004 (environment configuration), and a typed `EnvironmentConfig` in `core:common` that the platform hands to the shared code once, at start-up. `NetworkConfig` and the observability settings are built from it, so each module still sees only its own values (#190: ADR 0024 (Proposed). A module that applies `convention.environment` gets a generated `<Scope>Environment` with one typed property per key (`CoreNetworkEnvironment.baseUrl`), read from the `EnvironmentConfig`; the key strings exist only in generated code. `NetworkConfig.from(CoreNetworkEnvironment(environment))` and the logger's severity are built in the DI providers, and `AppInfo.environment` is `EnvironmentConfig.name`. The scaffold's data layer fell to 74.7% because of the new accessor class, so `NetworkConfigTest` tests it instead of excluding it from coverage; `ci-scaffold.sh` formats build-logic with `--no-build-cache`, which a cached `ktlintFormat` had skipped. The iOS workflow on #192 found a bug here, fixed in 2f36820 and merged up the stack: Xcode exports `DOCUMENTATION_FOLDER_PATH`, which matched the `:documentation` module's scope, so generating the values failed inside the Xcode build (run 50533107028). Now only a key with a type suffix names a scope.)
- [x] KMP-4003: `dev`, `qa` and `prod` become product flavors of `:androidApp` (own app ID suffix and name, values from `env.properties` per flavor; CI keeps reading GitHub Variables and Secrets). The iOS schemes `KMPlate Dev|QA|Prod` feed the same config from their xcconfigs. The `.run/` Gradle configurations and `runDebug` are removed (#191: one flavor per `AppEnvironment` (`dev` default); each variant generates its `buildEnvironment`, resolved only when that variant is built, so `qaDebug` needs only `QA_` keys. `initKoin(environment)` declares the `EnvironmentConfig`, and its readers take it as `@Provided`. iOS calls `initKoin()` in `iosMain` with the values of the scheme's environment, and the app tests use the generated `testEnvironment`, so no Android build carries the values of the property. `:androidApp` runs host tests on `dev` only. The baseline profile is generated from the dev APK and merged into `src/main`, and every flavor's release gets it. CI builds `assembleDevDebug`/`assembleDevRelease`; the release workflow builds `bundle<Flavor>Release`. The QA APK reports `com.yandey.kmplate.qa`, "KMPlate QA", and the generated values have `name = "qa"`.)
- [x] KMP-4004: the compile-time environment constants leave `core:network` and `core:observability` (and the version catalog). CI, `rename-template.sh`, `ci-scaffold.sh`, `generateIosEnvironmentConfigs`, the `kmp-build-logic` skill and CLAUDE.md follow (#192: the convention plugin, the four catalog entries, the root alias and the Kover exclusion are gone. The property that picks the environment of an iOS build and of the app tests is now `app.environment` (Xcode build phase and regenerated xcconfigs), and `ENVIRONMENT` is no longer a reserved key name. CI, `rename-template.sh` and `ci-scaffold.sh` changed in #191 (`assembleDevDebug`), so nothing else was needed here.)
- [x] KMP-40xx: close-out
- [x] KMP-4005: after the merge, the owner asked for one terminology throughout (2026-12-20). Removes every reference to the old compile-time environment constants and `.run/`, in the code, the skills and the docs, the ADRs and this roadmap included (the history now names them neutrally) (`AffectedModules`, skill triggers, a porting row), marks the two open Phase 12 owner steps about `.run/` as superseded, notes the amendment in ADR 0004's status, fixes three skill references to code that no longer exists (`AppSettingsStoreIntegrationTest`, `FullScreenMessage`, `ArticleDetailRoute`), and removes the 12 rules for the deleted generated classes from the committed baseline profile (rules for missing classes are ignored, so nothing changes at runtime; the owner skipped the long `baseline-profile` run, and a full regeneration stays Phase 40's owner step) (#194: CI 50571077616, Scaffold 50571077594)
- [x] KMP-4006: release variants run from Android Studio (the owner's `qaRelease` showed "The apk for your currently selected variant cannot be signed", 2026-12-20). Without the four `ANDROID_KEY*` variables a release build was unsigned, and Android Studio installs only signed APKs. Now it is signed with the debug key, as debug builds are; setting only some of the four fails the build and names the missing ones (`ReleaseSigning.key`, `ReleaseSigningTest`). The upload key can also come from the same four names in `env.properties`, as build-only keys that are never validated as app values or generated into the app (`BuildOnlyKeysTest`; a local `qaRelease` built this way was signed with the test upload key, and its password was in no generated file and no dex). The release workflow still signs with the upload key and fails without its secrets. After the owner asked to verify the signing rules against the code: `release-android.yml` gives the passwords to the build step only (they were in `$GITHUB_ENV`, visible to every later step and action), fails when the AAB carries the debug key, and removes the keystore at the end; `.gitignore` also covers `*.p12` and `*.pfx` (#195: CI 50574705069, Scaffold 50574705113; #196: CI 50580423945, Scaffold 50580423919. The changed `release-android.yml` passes `actionlint`; it runs only on a release or the `release-dry-run` label, so it hasn't run yet)
- [x] KMP-4007: `prodRelease` refuses the debug key (the owner's choice after the signing audit, 2026-12-20). `AppEnvironment.releaseNeedsUploadKey` marks prod; without the upload key, `verifyProdReleaseUploadKey` fails the packaging of its APK and AAB with the variables to set, while a sync, `check` and `devRelease`/`qaRelease` (debug-key fallback) keep working. Checked locally: `assembleProdRelease` and `bundleProdRelease` fail without the key and are signed by the upload key with it; `assembleQaRelease`, lint and compile of `prodRelease` pass without it (#197: CI 50581873809, Scaffold 50581873887)

**Verify:** `qaDebug` runs from Android Studio's Run button on the chosen device while two devices are connected, and shows the QA name and endpoints. All three iOS schemes build and run. `check`, the scaffold check and the iOS and device workflows pass.

Result (2026-12-19):
- **Verified here:**
  - `check`, the scaffold check and the device and iOS workflows pass on the whole stack (below).
  - `qaDebug` builds as its own app (`aapt2 dump badging`: `com.yandey.kmplate.qa`, "KMPlate QA") with the QA values.
  - The `Android device` workflow runs `KoinGraphTest` on the emulator with the new start-up.
  - The `iOS` workflow builds the Xcode app (`KMPlate Dev`) with the renamed property and the new `InitKoin_iosKt.doInitKoin()`, and runs the simulator tests on `testEnvironment`. Its `scaffolded ios app` job runs only nightly, so the scaffolded iOS app is checked by the next nightly.
- **Not verified here (needs the owner's devices and Mac):** Android Studio's Run button with two devices connected, and running all three schemes in Xcode. Owner steps below.
- **CI (last run of each PR):**
  - `CI`: #190 50535585265, #191 50535587633, #192 50535591370.
  - `Scaffold`: #190 50535585223, #191 50535587653, #192 50535591378.
  - `Android device` (emulator, every module: build-logic changed): #192 50535591379.
  - `iOS` (simulator tests and the Xcode app build): #192 50535591394. The run before the fix, 50533107028, failed in `ios (1)` as described under KMP-4002.

Owner steps:
- [ ] Accept ADR 0024 (set its status to Accepted)
- [ ] In Android Studio, pick `qaDebug` in Build Variants, connect two devices, choose one in the toolbar and press Run: "KMPlate QA" starts on that device with the QA endpoints
- [ ] Run `KMPlate Dev`, `KMPlate QA` and `KMPlate Prod` in Xcode once
- [x] Label a PR `baseline-profile` once (or run the workflow by hand) to regenerate the profile at its new path, `androidApp/src/main/generated/baselineProfiles` (done on CI's emulator, KMP-6307)
- [ ] Run `qaRelease` from Android Studio with your upload key in `env.properties` (or as environment variables): it installs, signed by your key. Without the key, `prodRelease` must fail with the message that names the four variables
- [ ] Label a PR `release-dry-run` once, to run the changed `release-android.yml` (KMP-4006)
- [ ] Delete the Phase 40 branches (`KMP-4001`…`KMP-4007`, `KMP-4006-signing-audit`, and this close-out once merged)

## Phase 41: Type-safe dependency injection ✅

Goal: no string identifiers in the DI setup, without leaving Koin annotations.

Found (owner's item 6): the app's coroutine scope is injected with `@Named(KoinQualifiers.APP_SCOPE)` in nine places, and all 21 Koin module classes name their package as a string in `@ComponentScan("…")`. A typo in either isn't caught where it's written.

- [x] KMP-4101: a typed `ApplicationScope` replaces `@Named(APP_SCOPE)` (`KeyValueStoreFactory`, the connectivity observers, `BackgroundWorkImpl`, `LaunchGate` and its provider) (#198: `class ApplicationScope(scope: CoroutineScope) : CoroutineScope by scope` in `core:common`, bound by `CoreCommonModule.applicationScope`; seven injection points take it by type, tests wrap their scope, and `KoinQualifiers`, which held only `APP_SCOPE`, is gone. `kmp-di-koin` now says a second binding of a type gets a type of its own; `@Named` stays for generic types and `Preload`s until Phase 42)
- [x] KMP-4102: Koin module classes stay, one per Gradle module in its `di` package with its package named in `@ComponentScan` (owner's decision after review, ADR 0025); what the compiler can't check is checked by Konsist and by the running graph (#199).
  - Two designs were tried first and reverted on the owner's request: moving the 21 module classes to each module's root package, then one `AppModule` over the root package with public binding functions in `di` packages. The second showed what the compile-time check can't see: plugin 1.2.4 skips an `internal` top-level function of another module and drops its `binds` (X-Client-Id and X-Device-Info left `List<HeaderProvider>`), with a green build.
  - Kept from that work: every member of a list is a class of its own, because Koin keys a binding by type app-wide, so two functions returning `PeriodicTask` are one key (`articles.refresh` was replaced, the CI leftover below). The header providers are `@Single` classes, `PeriodicTask` is an interface and each task a class (`ArticlesRefreshTask`, `DemoCleanupTask`).
  - Bindings of generic types are classes: `AppSettingsStore`, `AppSettingsPreload`, `ProfileStore`, `TaskQueueStore` (and `IosTaskQueueScheduler`). `KeyValueStoreFactory` and `Preload` are interfaces, and no `@Named` is left in main code.
  - The Koin compiler plugin is 1.2.4, checked by the runtime graph test.
  - Guarded by Konsist `KoinBindingsTest` (a module class sits in a `di` package and scans its module's package; `:composeApp` scans only its own packages, all of them that bind something; every module that binds something has a module class; no provider function returns a generic type, a list member or another's type; stores are classes; what each provider function provides is resolved in the graph test) and by `KoinGraphContractTest`, which `KoinGraphTest` runs on the device and the simulator. The generators write the module classes and the graph-test lines.
- [x] KMP-41xx: close-out

**Verify:** `KoinQualifiers.APP_SCOPE` is gone, and `KoinGraphTest`, `check` and the scaffold check pass. (Re-scoped by the owner in KMP-4102: the `@ComponentScan` package strings stay, checked by Konsist instead of the compiler. The rule that keeps string qualifiers out lands in KMP-4204, once the preference stores stop using them.)

Result (2026-12-20):
- **Verified here:**
  - Each module class sits in its `di` package and scans its module's package (Konsist `KoinBindingsTest`, each rule failed on a planted violation), no `@Named` is left in main code, and `APP_SCOPE` / `KoinQualifiers` appear only in this roadmap's history and old reviews.
  - `check :androidApp:assembleDevDebug` and the scaffold check pass locally and in CI. The Koin compiler plugin checks the whole graph at build time.
  - `KoinGraphTest` and the UI tests run on the emulator (`Android device`), and the simulator tests and the Xcode app build pass (`iOS`), on both PRs.
- **CI (last run of each PR):**
  - #198 (a921bbd): CI 50586749349, Scaffold 50586749338, Android device 50586749350, iOS 50586749374.
  - #199 (77b9471): CI 50611311017, Scaffold 50611311016, Android device 50611311047 (iOS cancelled by the next run).
  - #198 after #199 merged into it (eb781ac, the same code): CI 50613520640, Scaffold 50613520499, iOS 50613520470, Android device 50613520542 (attempt 2: attempt 1 stopped in Gradle setup on Maven Central's `429 Too Many Requests`, before any test).

Owner steps:
- [ ] Delete the Phase 41 branches (`KMP-4101`, `KMP-4102`, and this close-out once merged)
- [x] Regenerate the baseline profiles on a device (`./gradlew :androidApp:generateBaselineProfile`): KMP-4102 updated them by hand for the changed Koin bindings (done on CI's emulator, KMP-6307)

## Phase 42: Preferences that scale

Goal: each preference group has its own type, a store can't be read before its file is loaded, and preloading stays opt-in.

Found (owner's items 4 and 5):
- Every store is a `KeyValueStore<T>`. Koin can't tell two of them apart (generic types look the same at runtime), so each store and its preload need `@Named(file)`.
- A store's `data` is a `StateFlow` that holds the **default value until the file is read**. That is safe only for a preloaded store. `ProfileRepositoryImpl` reads `store.data.value` from a store that isn't preloaded, so registration can compare against "no saved profile" (a bug).
- One repository with many preference groups would take one parameter per group. The rule instead: a repository owns one concern and takes only the stores of that concern; 20 groups are 20 small stores, used by the repositories that own them.

Landed early, in KMP-4102: each store and preload is a class of its own (`AppSettingsStore`, `AppSettingsPreload`, `ProfileStore`, `TaskQueueStore`), `Preload` and `KeyValueStoreFactory` are interfaces, `LaunchGate` collects every `Preload` by type, no `@Named` is left in main code, and Konsist forbids a generic binding function and a `KeyValueStore<…>` constructor parameter. KMP-4201 and KMP-4202 keep the rest (`data: Flow<T>`, `current()`, the preloaded store type, the profile bug); KMP-4204 keeps the general `@Named` rule.

- [x] KMP-4201: the store API in `core:datastore` and `core:common`. `KeyValueStore<T>` exposes `data: Flow<T>` (its first value comes from the file, never a placeholder), `suspend fun current()` and `update`. `PreferenceStore<T>` is the usual case; `PreloadedPreferenceStore<T>` adds `value: StateFlow<T>` and implements `Preload`, for what the first frame shows. `Preload` becomes an interface and `LaunchGate` collects every preload as a list, without names. `FakeKeyValueStore` and the existing callers follow (#202:
  - Names: the usual store keeps the name `KeyValueStore<T>` (no separate `PreferenceStore`), and the preloaded one is `PreloadedKeyValueStore<T> : KeyValueStore<T>, Preload`. One name per kind, and the factory says which: `create` or `createPreloaded`.
  - `data` of a store that isn't preloaded reads the file on first collect; `current()` waits for that read. A preloaded store reads at once in the app scope, `value` holds the file's value once its preload is done, and `data` waits for that read too.
  - `AppSettingsStore` is the preload itself, `@Single(binds = [Preload::class])`, and `AppSettingsPreload` is gone. Koin binds a class only to the interfaces it names, so without `binds` `LaunchGate` missed it (found in the bytecode; Konsist `aPreloadedStore_isBoundAsAPreload` now guards it).
  - The profile bug is fixed: `ProfileRepositoryImpl` reads `current()`, and `ProfileRepositoryIntegrationTest` failed on the base, "but was Success", before the fix)
- [x] KMP-4202: the repository review across the codebase: `settings` gets `AppSettingsStore` (preloaded, for the theme), `registration` gets `ProfileStore` (not preloaded; the bug fixed with `current()`), the background task queue store gets its own class, and every other synchronous `data.value` read is checked (#203:
  - The store classes landed in KMP-4102 and the bug fix in KMP-4201. `TaskQueueScheduler` only observes `data` and calls `update`, and no other store read in main code is synchronous.
  - `KoinGraphContractTest.twoUnnamedPreloads_bothReachTheLaunchGate` loads two `Preload` classes without a qualifier into the real graph and checks that `LaunchGate` awaits both, next to the settings store's own preload. It runs on the emulator and the simulator.
  - A standalone annotated graph in `composeApp`'s tests doesn't work: the compiler plugin then checks every other test's `get<…>()` against that graph)
- [x] KMP-4203: `scripts/new-store.sh <feature> <Name> [--preload]` writes the store, its serializer, its binding and a test (#204:
  - It writes `<Name>Preferences` with `<Name>Serializer` and `<Name>Files`, the `<Name>Store` class (`@Single(binds = [Preload::class])` with `--preload`), a host `<Name>StoreTest` and a `<Name>StoreIntegrationTest` on a real file.
  - It adds the data module's missing plugins and dependencies, and stops when another store uses the same file.
  - The host test exists because Kover counts host tests only: without it the scaffolded data layer fell under its floor (72.7% against 75%).
  - The scaffold check generates one store of each kind)
- [x] KMP-4204: a Konsist rule forbids string qualifiers (`@Named("…")`); the `kmp-data-layer` and `kmp-di-koin` skills follow (#205: `KoinBindingsTest.noBinding_isNamedByAString` fails on `@Named` or `named(…)` in app sources, comments aside. Mutation-tested: a `@Named("profile")` on `ProfileStore` fails it)
- [x] KMP-42xx: close-out

**Verify:** no `@Named` is left in main code. The profile bug has a test that fails before the fix. The first frame still waits only for preloaded stores, and a test shows two unnamed `Preload` bindings both reach `LaunchGate`'s list. `check`, the scaffold check and the device and iOS workflows pass.

Result (2026-12-20):
- **Verified here:**
  - No `@Named` or `named(…)` is left in main code, and Konsist `noBinding_isNamedByAString` keeps it that way.
  - `ProfileRepositoryIntegrationTest`, run on the host as a copy, fails on the base commit (eb781ac: "but was Success") and passes with the fix.
  - The first frame waits only for preloaded stores: `AppSettingsStore` is the only `Preload` in main code (a search, and Konsist `aPreloadedStore_isBoundAsAPreload`). `ProfileStore` and `TaskQueueStore` come from `create`, so they read their file on first use and are never in `LaunchGate`'s list.
  - `twoUnnamedPreloads_bothReachTheLaunchGate` passes on the emulator (#203, Android device) and on the simulator (#203, iOS).
  - `check :androidApp:assembleDevDebug` and the scaffold check pass locally on every PR. The scaffold check now also generates a plain and a preloaded store.
- **CI (last run of each PR):**
  - #202 (2e223a3): CI 50618377551, Scaffold 50618377613, Android device 50618377980, iOS 50618377856.
  - #203 (1b2653a): CI 50620465758, Scaffold 50620465752, Android device 50620466376, iOS 50620466078.
  - #204 (7c1661f): CI 50621592287, Scaffold 50621592359 (attempt 2; attempt 1 hit a Maven Central 429 while Gradle resolved ktlint, after both generators had run).
  - #205 (d32aeb1): CI 50622145276, Scaffold 50622145344.

Owner steps:
- [ ] Delete the Phase 42 branches (`KMP-4201` to `KMP-4204`, and this close-out once merged). Merge the stack in order (#202, #203, #204, #205), retargeting each PR to `main` once the one below it merges.
- [x] Regenerate the baseline profiles on a device (`./gradlew :androidApp:generateBaselineProfile`). This is Phase 41's open step: the profile still lists store classes from before Phase 41 (`AppSettingsStoreImpl`), and one run covers both phases. (done on CI's emulator, KMP-6307)

## Phase 43: One database by default, more when needed ✅

Goal: one `AppDatabase` stays the default; a project with a real reason for a second database gets one from a factory call and a generator, with migrations and tests that already work.

Found (owner's items 2 and 3):
- Room needs every entity listed in its `@Database` and every DAO exposed on the database class. Splitting the database doesn't remove that list; it spreads it over more files.
- One database is the common practice (Google's Now in Android keeps one in `core:database`, entities grouped by feature package, as here). Each extra database costs its own file, connections and migrations, and loses joins, foreign keys and transactions across the data. A database per feature was proposed and dropped as overengineering.
- Today the code can only open `AppDatabase`, and the tooling assumes there is one.

- [x] KMP-4301: an ADR: one `AppDatabase` by default, and when another is justified (data with a different lifecycle, such as wiped on logout or one per account; a large cache that's safe to throw away; data with different security needs, such as encryption) (#207: ADR 0026, Proposed. Not reasons: the size of the entity list, or which team or feature owns the tables. Encryption needs a library ADR of its own. `kmp-data-layer` links it)
- [x] KMP-4302: a generic `DatabaseFactory.create<T>("file.db")` in `core:database` (file location, bundled driver, dispatchers, on both platforms) replaces the code tied to `AppDatabase`. `AppDatabase` is opened through it; its entities and DAOs stay where they are (#208: an `expect class` with a `@Single` actual per platform, Android `Context.getDatabasePath`, iOS Documents. `create` is inline and reified, because Room finds a database's `@ConstructedBy` constructor that way. `buildAppDatabase` became the generic `buildDatabase(dispatchers)`, and `AppDatabase` is bound in common code, `factory.create(DatabaseFiles.APP_DATABASE)`, still `app.db`. The per-platform builder and binding files are gone)
- [x] KMP-4303: the tooling works per database: schema export, `createExportedSchema<T>()`, `new-table.sh <feature> <Model> [--database <Name>]` and Kover. The scaffold check adds a second database with a table and a migration. The `kmp-data-layer` and `kmp-integration-testing` skills follow (#209)
  - `new-table.sh … --database <Name>Database`: if that database doesn't exist, the first table creates it at version 1, and `--reason` is required. The script writes the `@Database` class with the reason in its KDoc, its file in `DatabaseFiles` and its `@Single` binding in `CoreDatabaseModule`. Later tables migrate it like `AppDatabase`.
  - Schema export (`schemas/<FQN>/`), `createExportedSchema<T>()` (keyed by class name) and Kover (`*_Impl` excluded) already worked per database. The scaffold run shows all three working with the second database.
  - The scaffold check adds `CacheDatabase` with `OrderSnapshot` (v1), then `OrderSnapshotNote` (v2, auto-migration and migration test). The nightly `scaffolded ios app` job now also runs `:core:database:iosSimulatorArm64Test`.
- [x] KMP-43xx: close-out

**Verify:** the scaffold check builds and tests an app with two databases (DAO and migration tests on both). The template's own database and its migration tests pass unchanged.

Result (2026-12-20):
- **Verified here:**
  - The scaffold check (`ci-scaffold.sh` + `check`, locally and in CI) builds an app with `AppDatabase` and `CacheDatabase`, each with two tables and exported schemas `1.json` and `2.json`. Its DAO and migration tests compile for the device and the simulator, and pass on the simulator: `:core:database:iosSimulatorArm64Test` in the scaffolded iOS job. The Android side compiles; no CI job runs a scaffolded app on the emulator.
  - The template's own database and its migration tests pass unchanged: `AppDatabase` keeps its entities, DAOs, version and file `app.db`. `core:database` ran on the emulator (#208 `Android device`) and the simulator (#208 `iOS`, and the full run by hand on #209).
  - `new-table.sh` refuses a bad class name, a `--reason` for a database that exists, and a new database without a reason (checked by hand).
- **CI (last run of each PR):**
  - #207 (c0fa6dd): CI 50627165054, Scaffold 50627165023.
  - #208 (486fa79): CI 50629100086, Scaffold 50629100105, Android device 50629108983, iOS 50629108986 (attempt 2: attempt 1 failed only in the known iOS first-test hang, `AppShellUiTest.theShell_showsTheStartRoute`, `UncompletedCoroutinesError`).
  - #209 (e706763): CI 50629800753, Scaffold 50629800804, iOS by hand on the branch 50629744945 (every module and the scaffolded app; attempt 2: in attempt 1 the scaffolded job failed only on the known text-input flake, `OrdersCreateUiTest.typing_sendsTheText`, `UncompletedCoroutinesError`; its `core:database` tests had passed).

Owner steps:
- [ ] Delete the Phase 43 branches (`KMP-4301`, `KMP-4302`, `KMP-4303`, and this close-out once merged)
- [x] Regenerate the baseline profiles on a device (`./gradlew :androidApp:generateBaselineProfile`): they still name `buildAppDatabase`, now `DatabaseFactory` (done on CI's emulator, KMP-6307)
- [ ] Accept ADR 0026 (it is Proposed)

## Cycle 6 (Phases 44–46): data and screens

## Phase 44: The design system for real layouts ✅

Goal: system bars that look the same on every screen and theme, and loading skeletons that match the real layout, configurable without animation or drawing code.

Found (owner's items 7 and 8):
- The Android navigation bar uses fixed scrims (90% white in light, 50% near-black in dark, `SystemBarsFollowTheme.android.kt`), not theme colors, and screens differ in what they draw behind it.
- `ShimmerTemplate` offers four fixed layouts (`ListRow`, `Card`, `Profile`, `Article`); the articles list uses `ListRow`, which doesn't match an article row. Colors are a base and a highlight only.

- [x] KMP-4401: consistent system bars: a transparent navigation bar, and bottom insets handled one way in the design system's scaffold (Android, and behind the iPhone's home indicator); every screen uses it (#211: `ScreenScaffold` in `core:designsystem/layout`. The content gets the bottom safe-drawing inset as `contentPadding` (a list puts it inside its scroll), the keyboard is `imePadding` in the scaffold, and the floating button sits above the home indicator. On Android both bars are transparent in either theme (`SystemBarStyle.light`/`dark`, which also turns off the 3-button contrast scrim). Every screen and both generators use it, and Konsist `screens_useScreenScaffold_neverMaterialScaffold` keeps it that way)
- [x] KMP-4402: the Shimmer API in `core:designsystem` (and the spec, with its parity tests): `ShimmerEffect` presets `Sweep(colors, duration, delay, easing, direction, angle)` (a rainbow is a list of colors), `Pulse` and `None` (reduced motion); a custom effect only supplies a brush; `rememberShimmer(effect)` runs one shared animation; `Modifier.shimmer(…)` turns any element into a placeholder; the theme sets the default (#212: `AppTheme(shimmerEffect = …)`, read as `AppTheme.shimmerEffect`. A still effect runs no animation. A placeholder is hidden from screen readers. In the spec, `effect` is a slot param with the sweep params grouped under `ShimmerEffect.Sweep`)
- [x] KMP-4403: skeletons from the real rows: the article row and the other sample lists get a placeholder mode, so the skeleton is the real layout; `StatefulContent`'s loading slot uses it; the fixed `ShimmerTemplate` layouts are removed; `new-screen.sh`, `new-feature.sh` and the skills follow (#213)
  - `ListRow(shimmer = …)` keeps its layout and draws each line of its texts as a shimmer line. `Skeleton { shimmer -> … }` stacks the real rows on one shimmer and announces "Loading" once.
  - `StatefulContent`'s default loading is `ListRow` placeholders. The articles list draws `ArticleRow` placeholders, and `new-feature.sh` generates a `<Model>Row(row, shimmer)` with its skeleton.
  - The articles list is the only sample list that loads: settings, registration and background tasks show local data with no `LoadState`, and article detail keeps `loading = {}`.
  - `ShimmerTemplate` and `ShimmerLayout` are gone from the code and the spec (58 components).
- [x] KMP-44xx: close-out

**Verify:** screenshots of every sample screen in light and dark, in gesture and 3-button navigation, and on an iPhone, show the same bar treatment. The articles skeleton lines up with a loaded row. `DesignSystemSpecParityTest` and the UI tests pass.

Result (2026-12-20):
- **Verified here:**
  - `DesignSystemSpecParityTest` and `TokensParityTest` pass on every PR (in `check`).
  - The UI tests pass on the emulator and the simulator (`Android device` and `iOS` on each PR). They include:
    - `ScreenScaffoldUiTest`: content below the top bar, the last row reachable, the floating button shown;
    - `CustomDisplayUiTest`: placeholders hidden from screen readers, and "Loading" announced once per skeleton;
    - `ArticleListUiTest.theFirstLoad_showsPlaceholders`.
  - The scaffold check (`ci-scaffold.sh` + `check`) passes with the generated features on `ScreenScaffold` and their own row skeletons.
  - The articles skeleton is drawn by the loaded row's own composable (`ArticleRow` with a sample article), so it shares that row's layout by construction.
- **Not verified here:**
  - The screenshots in light and dark, in gesture and 3-button navigation, and on an iPhone: there is no emulator in this environment (no KVM), and the CI device tests don't take screenshots. They are an owner step below.
- **CI (last run of each PR):**
  - #211 (c77dab5): CI 50642269467, Scaffold 50642269445, Android device 50642270974, iOS 50642271099.
  - #212 (5ae9949): CI 50643693693, Scaffold 50643693694, Android device 50643704107, iOS 50643704366.
  - #213 (4249f64): CI 50645840019, Scaffold 50645840117, Android device 50645840714, iOS 50645841349.

Owner steps:
- [ ] Take the screenshots: every sample screen in light and dark, in gesture and 3-button navigation on Android, and on an iPhone with a home indicator. Check that the bars look the same everywhere and the last list row clears the navigation bar. Check the articles skeleton (first launch, or pull to refresh with an empty cache) against a loaded row
- [ ] Delete the Phase 44 branches (`KMP-4401`, `KMP-4402`, `KMP-4403`, and this close-out once merged)

## Phase 45: Data that works in more situations ✅

Goal: reusable data patterns for one item, search and offline writes, each used by a sample.

Found:
- `ArticleRepositoryImpl.observeArticle(id)` only reads Room, so a deep link to an article past the first page shows "not found" and the server is never asked.
- No screen turns typed text into results; debouncing exists only inside form checks (`AsyncChecks`).
- Nothing saves to a server (registration's "server" is the local `ProfileServiceLocalDataSource`), and a save made offline is lost.

- [x] KMP-4501: load one item when it isn't cached: a helper next to `OfflineFirstPager` shows the cached item and asks the server when it's missing or stale. The article detail uses it, so every deep link works
- [x] KMP-4502: search: a query helper in `core:presentation` waits until typing pauses, cancels the previous search and keeps the previous results while new ones load. The articles list gets a search bar with paged results from the API's `search` parameter and a skeleton from Phase 44
- [x] KMP-4503: saves that survive being offline: an ADR (it revisits "Outbox" in "Decisions and not adopted", and decides between `core:background` and a new `core:sync`); a queue of pending writes as a table in `AppDatabase`, sent by `core:background` when the network is back, with retries and one request key per write so a retry never saves twice. Registration's save uses it
- [x] KMP-4504 (2026-12-24, asked for in review): one `Pager` for online and offline-first lists (ADR 0033). `Pager.offlineFirst` or `Pager.online` is chosen in the repository; `bindPager` and `PagingState` in `core:presentation` hold the refresh, load-more and error rules that each ViewModel wrote by hand. Articles use it, and `OfflineFirstPager` is gone
- [x] KMP-4505 (2026-12-24, asked for in review): an online list next to the stored one, "Online paging sample" in the articles menu: `Pager.online` in the repository, one `bindPager` line in the ViewModel, the same `ArticleFeed`, and list and article side by side on wide windows
- [x] KMP-4506 (2026-12-24, asked for in review): the sample `publishers`, an offline-first list without paging: the whole list is one `OfflineFirstItem`, stored in Room in one transaction and refreshed when it is a day old. `remove-samples.sh` removes it like the others
- [x] KMP-45xx: close-out

**Verify:** a deep link to an article that isn't cached opens it; search shows results while typing on both platforms; a registration saved in airplane mode is sent once the network is back, once. Unit, integration, device and simulator tests pass.

Result (2026-12-20):
- **Verified here:**
  - A deep link to an article that isn't cached opens it:
    - `ArticleDetailViewModelTest` covers an empty cache that the server fills, and a stale item that is refreshed;
    - `ArticleRepositoryImplTest` and `OfflineFirstItemTest` (`core:common/cache`) cover the repository and the shared helper;
    - `ArticleDetailUiTest` covers the screen on the emulator and the simulator.
  - Search shows results while typing:
    - `PagedSearchTest` (11 tests) covers the debounce, a cancelled previous search, the previous results kept while new ones load, paging, retry and clearing the query;
    - `ArticleListViewModelTest` and `ArticleListUiTest` cover the articles search bar; the UI test runs on the emulator and the simulator;
    - the request sends the API's `search` parameter (`ArticlesTest`).
  - A registration saved offline is sent once the network is back, once:
    - `ProfileRepositoryImplTest` covers the whole path: a save made offline is kept as Pending, queued with the request key of the first try, and the `Connected` send task is scheduled;
    - when the task runs online, the profile is sent once and marked Sent; a second run sends nothing; a request whose answer was lost isn't saved twice (same request key); a refusal marks it Rejected;
    - `OutboxTest` covers the queue's order and its transient and permanent failures;
    - `RoomPendingWriteStoreIntegrationTest` (a duplicate request key is ignored) and `AppDatabaseMigrationIntegrationTest` (v5 to v6) run on the emulator and the simulator;
    - `CreateProfileViewModelTest` follows a Pending profile until it is Sent.
  - `KoinGraphContractTest` resolves `PendingWriteDao` and `PendingWriteStore` on the device and the simulator.
  - The scaffold check (`ci-scaffold.sh` + `check`) passes on each ticket. The `pending_writes` table stays in the shell.
- **Not verified here:**
  - Typing in the search bar on a real Android device and an iPhone, and a registration saved in airplane mode on a real device. There is no emulator in this environment (no KVM), and the stand-in backend is the local `ProfileServiceLocalDataSource`. These are owner steps below.
- **CI (last run of each PR):**
  - #215 (4b52653): CI 50655590329, Scaffold 50655590352, Android device 50655590957, iOS 50655591160.
  - #216 (b852632): CI 50658307988, Scaffold 50658307950, Android device 50658308067, iOS 50658308220.
  - #217 (7e8aeac): CI 50660729581, Scaffold 50660729615, Android device 50660730022, iOS 50660729555.

Owner steps:
- [ ] Open a deep link to an article past the first page with an empty cache (fresh install), on Android (`adb shell am start -d <link>`) and on the iOS simulator (`xcrun simctl openurl booted <link>`), and check that it opens
- [ ] Type in the articles search bar on Android and on an iPhone. Check that results appear after a short pause, that the previous results stay while new ones load, and that scrolling loads more
- [ ] Turn on airplane mode and save a registration: it shows "Saved on this device". Turn airplane mode off: it changes to the sent state. Then reopen registration and check that the profile shows as sent, sent once
- [ ] Delete the Phase 45 branches (`KMP-4501-load-one-item`, `KMP-4502-search`, `KMP-4503-offline-writes`, and this close-out once merged)

## Phase 46: Navigation and screens ✅

Goal: close the gaps in the navigation and screen patterns.

Found: `Navigator` has only `goTo`, `goBack` and `replaceAll`, so a screen can't hand a value back; leaving an edited form loses it silently (`FormState` tracks `dirty` per field, nothing stops Back); no feature uses `DeviceConfiguration`, so tablets show a stretched phone layout.

- [x] KMP-4601: screen results: a typed result sent back to the previous screen that survives process death, with a picker sample that fills a form field
- [x] KMP-4602: an unsaved-changes guard: the form knows it has been edited, and Back asks before throwing the edits away (a design-system dialog). `--with-form` generates it
- [x] KMP-4603: a tablet layout: articles shows list and detail side by side on wide screens, keeps the selection when the layout changes and handles Back across both panes; the reference for `compose-adaptive-layouts`
- [x] KMP-4604 (2026-12-24, found in review): search results could crash the list. With offset paging, an article published while the user scrolls pushes the last result to the next page, and `LazyColumn` fails on two rows with one key. `PagedSearch` now takes an `itemKey` and lists each result once
- [x] KMP-46xx: close-out

**Verify:** UI tests for each pattern pass on the emulator and the simulator, including a result that survives process death and the two-pane layout on a tablet-size window.

Result (2026-12-21):
- **Verified here:**
  - **Screen results** (`Navigator.goBack(key, result)`, `ObserveResults`, `ResultKey`):
    - `ScreenResultsTest` (host): the value is delivered once; the same value twice is delivered twice; a result reaches only the reader of its key; it is dropped at the root, by `replaceAll` and by a deep link; the `Saver` round trip.
    - `NavigationHostUiTest`: a result reaches the screen under it. It runs on the emulator and the simulator.
    - `ProcessDeathUiTest` (emulator): a result sent and not read yet survives save and restore (`aResultSentBack_andNotReadYet_survivesProcessDeath`).
    - The picker sample: registration's optional country field. `CountryPickerUiTest` covers the picker. `AppUiTest.thePickedCountry_comesBackToTheForm_andFillsItsField` covers the real app on the emulator and the simulator. Rule, use case, repository and ViewModel tests keep the country.
  - **Unsaved changes** (`FormState.edited`, `UnsavedChangesGuard` on `navigationevent`, the design system's `ConfirmDialog`):
    - `FormReducersTest`: a form is edited once a field changes, and not by only leaving a field.
    - `UnsavedChangesGuardUiTest`: system back, sent through the window's navigation-event dispatcher as the platform does, is caught only while the form is edited, and the dialog decides.
    - `CreateProfileViewModelTest` and `CreateProfileUiTest`: Back on an edited form asks; Keep editing stays; Discard leaves; a saved profile leaves without asking.
    - `new-screen.sh --with-form` generates the guard with a ViewModel test and a UI test. The scaffold check generates `orders --with-form` and passes `check`.
  - **Two panes** (`ListDetail` entry metadata, `NavigationHost(twoPanes = …)`, `Navigator.goToInPlace`):
    - `ListDetailSceneStrategyTest` (host): which entries make which scene, and the same scene key when the detail is opened, switched or closed.
    - `BackStackNavigatorTest`: `goToInPlace`.
    - `NavigationHostUiTest`: side by side; the selection kept from wide to narrow and back; system back closes the detail pane first.
    - `AppUiTest.onATablet_…` on a 1280×800 window (`WindowOfSize` from `core:testing`), on the emulator and the simulator: list and placeholder; list and article; another article takes its place; turned to portrait, the article alone; turned back, both; Back closes the article.
  - The local gate (`check`, the debug build, the iOS and device test compiles) and the scaffold check pass on each ticket.
- **Not verified here:**
  - The country picker, the discard dialog with Android's back button and the iOS edge swipe, and the two-pane layout on a real tablet or iPad turned between portrait and landscape. There is no emulator in this environment (no KVM); the UI tests fake the window size. These are owner steps below.
- **Found and fixed along the way:** the first iOS run of #219 failed because the simulator tapped "Country" within 300 ms of the form appearing, and the navigator's double-tap guard (on the real clock) ignored the push. Tests that open a screen and then at once open the next one now call `waitPastTheDoubleTapGuard()` (`core:testing`; kmp-ui-testing).
- **CI (last run of each PR):**
  - #219 (4e706af): CI 50703949984, Scaffold 50703949891, Android device 50703949818, iOS 50703949893.
  - #220 (fa8a0b8): CI 50703955674, Scaffold 50703955774, Android device 50703955824, iOS 50703955699.
  - #221 (c377f00): CI 50707037640, Scaffold 50707037643, Android device 50707037804, iOS 50707037631.

Owner steps:
- [ ] On Android and on an iPhone, open the form validation sample, tap Country, pick one and check that it fills the field. On Android, also turn on "Don't keep activities", leave the app on the picker, pick after coming back and check that the choice still arrives
- [ ] Type in the registration form, then press Android's back button and swipe back on iOS. "Discard changes?" appears; Keep editing stays and Discard leaves. With nothing typed, Back leaves at once
- [ ] On an Android tablet (or a resizable emulator) and an iPad in landscape, check that articles shows the list beside "Select an article", then the list beside the tapped article. Turn to portrait: the article alone, and Back returns to the list. Turn back to landscape with an article open: both panes again
- [ ] Delete the Phase 46 branches (`KMP-4601-screen-results`, `KMP-4602-unsaved-changes`, `KMP-4603-list-detail`, and this close-out once merged)

## Cycle 7 (Phase 47): tests that find more bugs

## Phase 47: Tests that find more bugs ✅

Goal: catch the cases nobody wrote a test for, and keep known mistakes out.

- [x] KMP-4701: property-based tests, with an ADR for `kotest-property` (from Kotest, already used): `MoneyFormat`, `LocaleFormat`, the validation rules, the search query helper and the offline queue's retry order, with random input, round trips and limits. Bugs they find are fixed in the same phase
- [x] KMP-4702: Konsist rules for bugs: a ViewModel never exposes mutable state; nothing outside DI calls `Clock.System`; no `!!` in main code (one is left, in `MoneyFormat`); a Room database is built only through `DatabaseFactory`. Existing code is fixed where a rule finds something
- [x] KMP-47xx: close-out

**Verify:** the property tests run in `check` on the host; each new rule fails on a deliberately broken example and passes on `main`.

Result (2026-12-21):
- **Verified here:**
  - **Property tests** (`kotest-property`, ADR 0028; `kmp.library` adds it to every module's `commonTest`). Five `*PropertyTest`s run in `./gradlew check` on the host, 1,000 inputs each:
    - `MoneyFormatPropertyTest`: a formatted amount typed back in is the same amount, for any currency and setting, in natural and cents modes;
    - `LocaleFormatPropertyTest`: times, dates and decimals in 20 locales;
    - `RulesPropertyTest`: `int`, `Normalize.number`, `length`, `digitsOnly`, `date`, `minAge`, and no rule throws;
    - `OutboxPropertyTest`: the retry order, and every write is sent or refused exactly once;
    - `PagedSearchPropertyTest`: only the last query's results land, its pages in order.
    
    The iOS test compiles pass. `PagedSearchPropertyTest` fails within 3 inputs when `PagedSearch` stops cancelling the previous search.
  - **Konsist rules:**
    - `BugRulesTest.viewModels_neverExposeMutableState`, `noNotNullAssertions_inShippedCode` and `roomDatabases_areBuiltOnlyByTheDatabaseFactory` are new;
    - `CodingRulesTest.time_comesFromTheInjectedClock_neverClockSystem` now also refuses `System.currentTimeMillis`, `java.time`'s `now()` and `NSDate()`.
    
    They pass on the code. Each failed on a deliberately broken file put into `feature/articles/presentation` for one run. The ViewModel rule flagged exactly the three exposed holders and not the read-only views; its first version missed a fully qualified `MutableStateFlow(0)`, and its pattern was fixed.
  - The local gate (`check`, the debug build, the iOS test compiles and, after the fix below, every module's device-test APK) and the scaffold check pass on each ticket.
- **Found and fixed:**
  - **A real bug:** `MoneyConfig.of` let the grouping separator equal the decimal separator, so `R$ 1,463,64` was typed back as `146`. `of` now drops a grouping separator equal to the decimal one, in Kotlin and in the spec's `moneyConfig`. `MoneyFormatTest` pins the shrunk input.
  - **A real bug, iOS only:** a 12-hour time in `ja-JP` showed midnight as `0:00:00`, because ICU picked the Japanese 0–11 hour (`K`), while Android showed `12:00:00`. `LocaleFormatPropertyTest` found it on the simulator (#224's iOS run 50844606640). The iOS pattern now goes through `withHourCycle` as Android's does, and `LocaleFormatTest` pins it.
  - **The last `!!`** (`MoneyFormat.parseNatural`) is now a local `val` that the compiler smart-casts.
  - **`kotest-property`'s engine brought `kotlinx-coroutines-debug`.** Its JNA jars broke every device-test APK (#223's first Android device run, 50840374052). `kmp.library` excludes it: it is a desktop JVM agent.
  - **Two property failures were my generators, not bugs:** a time pattern with two hour fields, and `NaN` outside the decimal contract. The generators now describe the real input.
- **Not verified here:**
  - The property tests on the iOS simulator and the Android emulator, other than through CI (no macOS or KVM here).
  - "Passes on `main`": the rules pass on this stack's code, which is `main` plus these PRs. They need no change to code already on `main` except the `!!` fixed in KMP-4702.
- **CI (last run of each PR):** 
  - #223 (82169a0): CI 50853033734 (passed on its one re-run; the first attempt failed while resolving build-logic from the plugin portal, before any build), Scaffold 50853033900, Android device 50853033770, iOS 50853033729.
  - #224 (047304c): CI 50853035304, Scaffold 50853035339, Android device 50853035546, iOS 50853035626.

Owner steps:
- [ ] Decide on ADR 0028 (`kotest-property`), Status Proposed
- [ ] Delete the Phase 47 branches (`KMP-4701-property-tests`, `KMP-4702-konsist-bug-rules`, and this close-out once merged)

---

## Cycle 8 (Phases 48–53): first launch, visible failures, security

**Approved by the owner on 2026-12-23**, after an audit of `main`, the owner's own list and a design discussion. The phases run in order, one at a time.

**Order and why.**
- **48 first:** users see it on every fresh install.
- **49 before the security phases:** the integrity checks and the encrypted stores need a place to report to.
- **50 before 52:** a detected risk opens the bottom sheet.
- **53 last:** it hardens the release build of everything before it.

**Rules for every ticket:** as in Cycles 5–7 (own branch and PR, full local gate, scaffold check, skills and generators in the same PR, an ADR for every new library or architecture decision).

| Cycle | # | Phase | Depends on | Status |
| --- | --- | --- | --- | --- |
| 8 | 48 | [First launch without flicker](#phase-48-first-launch-without-flicker-) | 47 | ✅ 2026-12-23 (owner steps open) |
| 8 | 49 | [Failures you can see in production](#phase-49-failures-you-can-see-in-production-) | 48 | ✅ 2026-12-23 (owner steps open) |
| 8 | 50 | [A configurable bottom sheet](#phase-50-a-configurable-bottom-sheet-) | 48 | ✅ 2026-12-23 (owner steps open) |
| 8 | 51 | [Encrypted storage](#phase-51-encrypted-storage-) | 49 | ✅ 2026-12-23 (owner steps open) |
| 8 | 52 | [Device and app integrity](#phase-52-device-and-app-integrity-) | 49, 50 | ✅ 2026-12-23 (owner steps open) |
| 8 | 53 | [Code obfuscation](#phase-53-code-obfuscation-) | 52 | ✅ 2026-12-23 (owner steps open) |

## Phase 48: First launch without flicker ✅

Goal: a fresh install goes from the skeleton to the content, and a skeleton that is shown moves.

- [x] KMP-4801: on a fresh install the empty state flashes between the skeleton and the first articles. Cause: a write returns before Room tells its running observers, so the refresh ended while the state still held the cache from before the download. The article detail had the same gap as a blank screen. Fix in `core:presentation`: `Observation.awaitLatest()` observes the source again before the refresh ends; the list, the detail and `new-feature.sh` use it
- [x] KMP-4802: on the second launch the shimmer shows but doesn't move. Measured first (run 51391690467, API 34 emulator, debug build): the skeleton was drawn at animation position 0.0, in three of four later launches as its only frame, and stayed for about 2 s while the main thread composed the list. The cached rows were there 75–140 ms after the main thread was free in those three, so reading them isn't what takes the time and a preload wouldn't help. Fix: a skeleton is for a download. `MviViewModel.launchRefresh` starts a refresh once the cache has answered and ends it once the state holds what it stored; the list draws its skeleton only while refreshing, as the detail did
- [x] KMP-48xx: close-out
- [x] KMP-4803 (2026-12-24, found by the owner): the list area was blank between the splash and the list, and on a fresh install the shimmer stood still just before the articles. Measured on an API 34 emulator, one fresh install and three later launches per build:
  - **Cause:** the splash left when the preferences were read, but the first list of an app start takes the main thread a while to build: about 1.2 s in the debug build and 0.4 to 0.8 s in the release build (run 51545253313). On a fresh install the articles were then built in one go, and the shimmer runs on the same thread, so it stopped for 0.6 s.
  - **Fix 1:** the splash stays until the first screen has something to draw (`StatefulContent` holds it while it has nothing to show, at most 2 s, ADR 0023). iOS gets the same through a cover in the background color.
  - **Fix 2:** `StatefulContent` builds the content under the moving skeleton over ten frames (`SkeletonHandover`).
  - **After** (run 51550372695): in all six later launches the first frame already has the articles, and on a fresh install it has the skeleton. While the articles arrive, the longest frame in the debug build is 124 ms, no longer than the skeleton's other frames.
  - **Cost:** the splash is up for the time that used to be blank, and on a fresh install the articles come a few frames later than they could.
  - Not measured: a real phone and iOS
- [x] KMP-4804 (2026-12-24, found by the owner): the pull-to-refresh indicator flashed on every visit to the list. Cause: the screen asks for a refresh when it starts, and `isRefreshing` was set for a moment even when the list was fresh and nothing was downloaded; the indicator followed that flag. Now it follows `isPullRefreshing`, which only the user's pull sets. The list, `new-feature.sh` and the skill have it

**Verify:** tests reproduce each bug before its fix and pass after it; the measurement for KMP-4802 is recorded here.

Result (2026-12-23):
- **Verified here:**
  - **The empty flash:** `ArticleListViewModelTest.theFirstDownload_goesFromLoadingToTheArticles_neverThroughEmpty` and `ArticleDetailViewModelTest.anArticleThatIsNotCached_isShownWhenItsRefreshEnds_withNoBlankScreenBetween` failed before the fix and pass after it. `ArticleDaoIntegrationTest` pins what the fix relies on: a new observer starts with the write that just returned.
  - **The still shimmer:** measured on an API 34 emulator (debug build), one fresh install and four later launches each time:

    | | Fresh install | Later launches |
    | --- | --- | --- |
    | Before (run 51391690467) | the shimmer moves | the skeleton is drawn at animation position 0.0; in three of four that is its only frame |
    | After (run 51394324137) | the shimmer moves until the 20 articles arrive | no skeleton frame in any of the four |

  - Both rules are in `launchRefresh` / `awaitLatest` in `core:presentation`; the list, the detail and generated features use them.
  - The local gate passes on both tickets, and the scaffold check on KMP-4802.
- **Known trade-off (gone since KMP-4803):** between the splash and the cached list, the top bar and search field show over an empty list area while the list is composed. On the emulator's debug build that was about one to two seconds. A release build on a phone was not measured.
- **Not verified here:** a real phone, and the second launch on iOS (no macOS here). These are owner steps below.
- **CI (last run of each PR):**
  - #226 (971edf2): CI 51391502793, Scaffold 51391502811, Android device 51391502821, iOS 51391507292.
  - #227 (9acddcc): CI 51395696382, Scaffold 51395696366, Android device 51395696325, iOS 51395696582.

Owner steps:
- [ ] On an Android phone and an iPhone, install fresh (or clear the app's data) and open the app: the splash turns into a moving shimmer, and that into the articles, with no blank list or empty state between. Kill it and open it again: the splash turns into the articles. Open an article and go back: no pull-to-refresh indicator (KMP-4803, KMP-4804)
- [ ] Delete the Phase 48 branches (`KMP-4801-first-launch-empty-flash`, `KMP-4802-no-frozen-skeleton`, `KMP-4802-measure`, and this close-out once merged)

## Phase 49: Failures you can see in production ✅

Goal: a bug or lost data reaches the crash reporter instead of ending as a generic message.

- [x] KMP-4901: the `CrashReporter` interface moves to `core:common` (its implementation stays in `core:observability`), with an ADR on what is reported (an unreadable response, an unexpected exception, a corrupt file, a lost encryption key) and what isn't (offline, timeouts, 4xx). No personal data
- [x] KMP-4902: reporting where the infrastructure is built (network, database, DataStore, `SecureStore`), so features change nothing; a Konsist rule allows a generic `catch` only there
- [x] KMP-49xx: close-out

**Verify:** each reported failure reaches a fake `CrashReporter` exactly once, and an expected one doesn't; the rule fails on a deliberately broken example.

Result (2026-12-23):
- **How it works:** an error boundary hands what it didn't expect to `UnexpectedFailures` (`core:common/report`), which `initKoin` connects to the `CrashReporter`. Features change nothing. What counts as expected is in [ADR 0029](adr/0029-reporting-unexpected-failures.md).
- **Verified here:**
  - Host tests for the network, database and DataStore boundaries: an unreadable response, an unknown exception, a constraint failure and a corrupt file are reported once; a 404, a 500, a lost connection and a full disk are not. `InitKoinTest` checks the connection on the real graph.
  - The Konsist rule `anyException_isCaughtOnlyAtTheErrorBoundaries` fails on a deliberately broken file in `feature/articles/data` and passes on the code.
  - The local gate passes on both tickets, and the scaffold check on KMP-4902.
- **Verified on CI's emulator:** `SecureStoreTest` with a lost Keystore key.
- **Verified on the iOS simulator (CI):** `SecureStoreTest` and the other modules of shard 1 on #230. Shard 2 (the UI and feature modules) never got a macOS runner ("not acquired by Runner … capacity constraints"); the nightly iOS run on `main` covers it after the merge.
- **CI (last run of each PR):**
  - #229 (a204680): CI 51408425941, Scaffold 51408425958, Android device 51408426051; iOS 51408426059 got no runner.
  - #230 (784d125): CI 51408433894, Scaffold 51408433861, Android device 51408434179; iOS 51408433897 passed shard 1 and got no runner for shard 2.
  - Both CI runs failed once on a rate limit of Maven Central (HTTP 429) and passed on their one re-run.

Owner steps:
- [ ] Accept or change ADR 0029 (what is reported and what isn't)
- [ ] Check the iOS jobs of the first nightly run after the merge
- [ ] Delete the Phase 49 branches (`KMP-4901-crash-reporter-in-common`, `KMP-4902-report-unexpected-failures`, and this close-out once merged)

## Phase 50: A configurable bottom sheet ✅

Goal: one sheet for messages and decisions, with content from the app or from the API.

- [x] KMP-5001: `MessageSheet` in `core:designsystem`, spec first: image, title, description, extra content, primary and secondary buttons (label, style, enabled, loading; stacked or side by side), dismissible or not. Built on `BottomSheet`
- [x] KMP-5002: `SheetController` and one `SheetHost` in the shell: a ViewModel calls `show(message)` and gets primary, secondary or dismissed. One sheet at a time, in order
- [x] KMP-5003: an optional `display` block in the error envelope, mapped to a sheet. Missing fields fall back to the app's text; only retry, dismiss, open URL (through `ExternalActions`) and deep link (through the parsers) are allowed. "Which error UI when" in the skills, and a live use in a sample
- [x] KMP-50xx: close-out

**Verify:** UI tests for each combination, controller tests (queue, results, not dismissible), mapper tests for missing fields, unknown actions and bad URLs.

Result (2026-12-23):
- **How to use it:** `sheets.show(SheetMessage(…))` in a ViewModel suspends until the user answers. `errors.show(error)` (`ErrorPresenter`) opens the API's own sheet when the error brings one, and a short message otherwise. "Which error UI when" is in the `kmp-error-handling` skill.
- **Verified here:** the host tests for the queue, the mapping of the `display` block (missing texts, unknown actions, bad URLs), the presenter and the registration ViewModel; the full local gate on the stack and the scaffold check on KMP-5003.
- **Found while building Phase 52:** an equal sheet shown again right after its answer, such as a retry that fails at once, stayed closed. User messages had the same gap. Fixed in KMP-5002, with a host test and a device test.
- **Live use:** the registration sample, not the articles: their public API has no error envelope. Type a username that contains "paused" and submit.
- **Verified on CI:** the sheet's UI tests on the Android emulator and the iOS simulator (`MessageSheetUiTest`, `SheetHostUiTest` and `AppShellUiTest` on #243).
- **CI (last run of each PR):**
  - #232 (053a3e2): CI 51413748774, Scaffold 51413748895, Android device 51413750480, iOS 51413750810.
  - #233 (0aaa362): CI 51413757718, Scaffold 51413757848, Android device 51413759846, iOS 51413760375.
  - #234 (4205858): CI 51413767485, Scaffold 51413767482, Android device 51413767655, iOS 51413769869.
  - Each iOS run here lost one or both shards to a missing macOS runner; #243 ran both on code that contains these PRs.

Owner steps:
- [ ] Open the registration sample on a phone, type a username with "paused" and submit: the sheet shows, "Try again" and "Read more" work
- [ ] Send the shape of your backend's error sheet if it differs from `display` (only `ErrorDisplayResponse` changes)
- [ ] Delete the Phase 50 branches (`KMP-5001-message-sheet`, `KMP-5002-sheet-controller`, `KMP-5003-api-error-sheet`, and this close-out once merged)

## Phase 51: Encrypted storage ✅

Goal: an app can keep sensitive data on the device unreadable without its key.

- [x] KMP-5101: ADR for the encryption library and the key management (one key source; Android keeps `KeystoreCipher`), with a tried-out answer on SQLCipher for Room on iOS. "Not adopted" or "only sensitive columns" are valid outcomes
- [x] KMP-5102: encrypted DataStore as a serializer wrapper any store can use; existing files are migrated
- [x] KMP-5103: encrypted Room as an opt-in, as far as the ADR allows; an existing database is migrated
- [x] KMP-5104 (2026-12-24, asked for in review): `EncryptedValue` in `core:database` encrypts everything private in a row as one value, so encryption is set up once per table instead of once per column. The articles stay unencrypted: news is public, and features are copied from them (owner's choice)
- [x] KMP-51xx: close-out

**Verify:** the files can't be read without the key; migration tests from the unencrypted files.

Result (2026-12-23):
- **How to use it:** a file is encrypted with `create("name", encrypted = true)`, a column with `EncryptedColumn`. The profile store of the registration sample and the payload of `pending_writes` use them.
- **ADR 0030:** `cryptography-kotlin`, and encrypted columns instead of a whole encrypted database. SQLCipher has no Kotlin/Native artifact, and the one ready-made driver is two months old with one maintainer. The three options were compared from their documentation and published artifacts, not built.
- **Verified here:** the full local gate on KMP-5103. The host tests use real AES-GCM: a changed byte, another context and another key are refused; plain files and rows from before are still read; a lost key gives an empty store, and a dropped and reported pending write. `BackupRulesTest` keeps the key file out of Android backups.
- **Verified on CI:** on the iOS simulator, real CryptoKit encryption (`DataCipherImplTest`, with the key in memory) and the Keychain store that holds the key (`SecureStoreTest`), both on #243; on the Android emulator, the Keystore store. The two together, on a phone, are only covered by using the app.
- **CI (last run of each PR):**
  - #236 (642e810): CI 51421013177, Scaffold 51421013567, Android device 51421013539; iOS 51421015059 got no runner.
  - #237 (59efd9b): CI 51428933928, Scaffold 51428934214, Android device 51428934128 (second try; Maven Central refused the first with HTTP 429); iOS 51428934314 got no runner.
  - #238 (30600f6): CI 51428942300, Scaffold 51428942272, Android device 51428942259; iOS 51428942278 got no runner.

Owner steps:
- [ ] Decide ADR 0030 (a new library, `cryptography-kotlin`)
- [ ] Choose the data of your app that needs encryption: `encrypted = true` or `EncryptedColumn`
- [ ] Delete the Phase 51 branches (`KMP-5101-data-cipher`, `KMP-5102-encrypted-datastore`, `KMP-5103-encrypted-columns`, and this close-out once merged)

## Phase 52: Device and app integrity ✅

Goal: the app knows when it runs on a risky device, and tells the user.

- [x] KMP-5201: ADR and `IntegrityCheck`s in `core:security`, one small class each (developer options, USB debugging, debugger, emulator, root or jailbreak, hooking tools, repackaging), and one pure `IntegrityPolicy`: ignore, report, warn or block per signal and environment (`dev` off)
- [x] KMP-5202: harmful apps (a list in `<queries>`, never `QUERY_ALL_PACKAGES`) and protection from overlays. Accessibility services are only reported, never a reason for a sheet: screen readers are accessibility services
- [x] KMP-5203: a sheet opens by itself when developer mode or a harmful app is found: after the splash and on return to the app, once per session for a warning. The default is a warning; block is one setting
- [x] KMP-5204: other hardening: a `sensitive` route blocks screenshots (Android) and covers the app switcher (iOS), cleartext HTTP is off, a MASVS checklist, an ADR on Play Integrity and App Attest (both need a server)
- [x] KMP-52xx: close-out
- [x] KMP-5205 (2026-12-24, found by the owner): an auto clicker from the Play Store opened no sheet. The list of harmful apps has only root and app-changing tools, and the checks are off in `dev`. Apps that can tap in other apps are now found by what they can do (`ScreenControlAppsCheck`), on Android 12 and later
- [x] KMP-5206 (2026-12-24, found by the owner): a screen recording showed `CreateProfileScreen` for a moment when it was left. The protection followed the top of the back stack, but the screen is still drawn while it fades out. It now lasts as long as the screen is drawn, plus two frames

**Verify:** policy tests for every signal, environment and action; shell tests with a fake; a manual check on a device. Known limits: iOS has no public way to read developer mode, and a check inside the app can be bypassed.

Result (2026-12-23):
- **The sheet:** `IntegrityGate` in the shell checks after the splash and on each return to the app. Developer options or a harmful app open a sheet by themselves, once per app start; its button opens the settings page that fixes it. A signal set to `Block` keeps its sheet open until it is gone. What each signal does is one line in `IntegrityPolicyImpl`. Everything is a warning at most by default, and the checks are off in `dev`.
- **Signals:** Android has developer options, USB debugging, debugger, emulator, root, hooking tools, another signing certificate, harmful apps and an accessibility service from outside the system (only counted). iOS has debugger, simulator, jailbreak and hooking tools.
- **Other hardening:** `SensitiveRoute`, other apps' windows hidden, no cleartext HTTP, the MASVS list in [SECURITY.md](SECURITY.md).
- **Verified here:** the full local gate and the scaffold check on KMP-5302, which holds all of this: the policy per signal, the gate with a fake device (once per start, blocking until gone, back from settings), the harmful-app list against the manifest, and the compilation of the iOS and device tests.
- **Verified on CI:** on the emulator and the simulator, the sheet that opens by itself for developer options (`AppShellUiTest`, with a fake device) and the real checks, which find only what a test run is (emulator or simulator, USB debugging). The protected window on the emulator (`ProtectScreenUiTest`) and the app switcher cover on the simulator (`ScreenCoverTest`).
- **Not verified here:** every check on a real phone, a refused screenshot, and the sheet for a harmful app; an emulator has none to find. These are owner steps below.
- **Known limits:** iOS has no public way to read Developer Mode and can't refuse a screenshot. A check inside the app can be bypassed; only a server can be sure (ADR 0032).
- **CI (last run of each PR):**
  - #240 (43e5319): CI 51428953275, Scaffold 51428953373, Android device 51428953235; iOS 51428953274: shard 2 had only the known hang of the first UI test (`FormFieldsUiTest`), shard 1 got no runner.
  - #241 (ca3e545): CI 51428958073, Scaffold 51428958093, Android device 51428958072; iOS 51428958013 got no runner.
  - #242 (9f34824): CI 51434080499, Scaffold 51434080579 (second try, HTTP 429 on the first), Android device 51434080470; iOS 51434080525 got no runner.
  - #243 (3ce40e5): CI 51434571362, Scaffold 51434571121, Android device 51434571055; iOS 51434571147: shard 2 passed; in shard 1 every test passed except the first UI test, which hung (`ArticleDetailUiTest`), and the re-run got no runner.
  - The hang is the open item of Phase 36, not from this phase. It failed two iOS runs in one evening.

Owner steps:
- [ ] Add `<ENV>_CORE_SECURITY_INTEGRITY_CHECKS_BOOLEAN` and `<ENV>_CORE_SECURITY_SIGNING_CERT_STRING` for `DEV`, `QA` and `PROD` to your `env.properties` (README, "CI"). CI has defaults
- [ ] Before the first store release: set `PROD_CORE_SECURITY_SIGNING_CERT_STRING` as a repository Variable, with the app signing certificate from the Play Console, not the upload key's
- [ ] On an Android phone with developer options on and `DEV_CORE_SECURITY_INTEGRITY_CHECKS_BOOLEAN=true`: the sheet opens by itself, its button opens the developer options, and it doesn't come back until the app starts again
- [ ] On the profile form of the registration sample: a screenshot is refused (Android) and the app switcher shows no content (both)
- [ ] With an auto clicker from the Play Store installed (Android 12 or later) and `DEV_CORE_SECURITY_INTEGRITY_CHECKS_BOOLEAN=true`: a sheet names the app, and its button opens the list of installed apps (KMP-5205)
- [ ] Decide ADR 0031 and ADR 0032, and which signals should block in your app
- [ ] Delete the Phase 52 branches (`KMP-5201-device-integrity`, `KMP-5202-harmful-apps`, `KMP-5203-integrity-sheet`, `KMP-5204-sensitive-screens`, and this close-out once merged)

## Phase 53: Code obfuscation ✅

Goal: the release build gives away as little as possible, and its crashes stay readable.

- [x] KMP-5301: Android: R8 rules live with the module that needs them, classes are repackaged, debug logs are removed, and a check fails when an app class name is still readable in the release build
- [x] KMP-5302: mapping files and dSYMs are kept per release; iOS release builds are stripped (Kotlin/Native has no obfuscator)
- [x] KMP-53xx: close-out

**Verify:** the check fails without the rules; the release build starts and shows the articles.

Result (2026-12-23):
- **Android:** renamed classes share one unnamed package, and verbose and debug log calls are removed. Of the app's own classes, 16 keep their name; each has its reason in `androidApp/readable-classes.txt`. A module's own rules live in its `consumer-rules.pro` (live: `core/navigation`).
- **The check:** `check<Variant>ReadableClasses` runs with every release APK and AAB, so it costs the pull requests nothing.
- **iOS:** the release job fails when the binary isn't stripped or no dSYM matches it. `docs/RELEASE.md` shows how to read a crash on both platforms.
- **Verified here:** the check failed on the 16 classes while the list was empty, and passed with it. `assembleDevRelease` of the template and of a renamed app without the samples. The second one found a gap: a second Room database would have failed that app's first release, so the list now names Room databases by pattern. The full local gate and the scaffold check on KMP-5302.
- **Verified on CI, in the release dry runs of #246:** the minified, obfuscated app installs from its bundle and starts on an emulator. The iOS archive builds, its binary has no Kotlin function names left and a dSYM matches it. The first version of that iOS check passed when it couldn't read the binary; it now fails, and the run below is with the fix.
- **Not verified here:** the articles in a minified build; the dry run only starts the app. This is an owner step below.
- **Known limits:** Kotlin/Native has no obfuscator, so class names stay in the iOS binary as text. On Android the text of a debug log can stay in the APK although the call is gone.
- **CI (last run of each PR):**
  - #245 (9b0d9ff): CI 51435537791, Scaffold 51435537753, Android device 51435537838.
  - #246 (6811863): CI 51447702776, Scaffold 51447702783; dry runs: Release Android 51447734068, Release iOS 51447734271.

Owner steps:
- [ ] Install a `qaRelease` or `prodRelease` build on a phone: the articles load, a detail opens, and the settings survive a restart
- [ ] Delete the Phase 53 branches (`KMP-5301-obfuscation`, `KMP-5302-readable-crashes`, and this close-out once merged)


---

## Cycle 9 (Phases 54–58): steady CI, dates, web pages, leaks, real settings

**Approved by the owner on 2026-12-24.** The phases run in order, one at a time.

**Order and why.**
- **54 first:** the other phases are checked on iOS and on CI, and both fail now for reasons outside the change.
- **55 before 56:** a small change to shared code before a new module.
- **57 after 56:** the leak checks also cover the web view, which holds a platform view.
- **58 last:** it checks every screen and component the phases before it leave behind.

**Rules for every ticket:** as in Cycles 5–8 (own branch and PR, full local gate, scaffold check, skills and generators in the same PR, an ADR for every new library or architecture decision).

| Cycle | # | Phase | Depends on | Status |
| --- | --- | --- | --- | --- |
| 9 | 54 | [CI that fails only for real reasons](#phase-54-ci-that-fails-only-for-real-reasons) | 53 | ✅ except KMP-5404 |
| 9 | 55 | [Dates in and out](#phase-55-dates-in-and-out-) | 54 | ✅ |
| 9 | 56 | [Web pages in the app](#phase-56-web-pages-in-the-app-) | 55 | ✅ |
| 9 | 57 | [Memory leaks](#phase-57-memory-leaks-) | 56 | ✅ |
| 9 | 58 | [The UI with users' real settings](#phase-58-the-ui-with-users-real-settings-) | 57 | ✅ |
| 9 | 59 | [Owner review before Cycle 9 is merged](#phase-59-owner-review-before-cycle-9-is-merged-) | 58 | ✅ |

## Phase 54: CI that fails only for real reasons

Goal: a red build means that the change is wrong.

- [ ] KMP-5404: the iOS simulator dies before the first test (twice on 2026-12-25), and the run only says "device is not booted". A run whose simulator died now says so, with macOS's crash reports and the simulator service's log; the fix follows the cause, with no retries (ADR 0008)
- [x] KMP-5401: Maven Central refuses downloads (HTTP 429). A pull request that changes a build file still starts from `main`'s cache, one job per operating system saves it, and Gradle waits about a minute for a refusal to pass
- [x] KMP-5402: the first UI test on the iOS simulator stalls for one to three minutes. Find the cause; the fix follows it, with no retries (ADR 0008)
- [x] KMP-5403: on CI, libraries come from Google's mirror of Maven Central: the cache can't help with a library `main` doesn't have yet (added 2026-12-25, owner decision)
- [x] KMP-54xx: close-out

**Verify:** a pull request that changes a build file restores a cache; the iOS tests pass on `main` with the first UI test well under its limit.

Result (2026-12-26):
- **Refused downloads (KMP-5401, KMP-5403):** Maven Central refused downloads (HTTP 429) in runs 51734611711, 51738828595 and 51739246980. A pull request that changes a build file now starts from the cache of `main` (saved by CI 51707598535, restored in #270), and on CI libraries come from Google's mirror (first runs: CI 51741365637, Scaffold 51741365665).
- **First UI test (KMP-5402):** the simulator fought the compiler for the machine, so the first UI test stalled, sometimes past its 60 s limit (runs 51657859533 and 51681494021). The tests now start after the build, once the machine is calm. In the nightly on `main` they started 159 s and 151 s after the simulator's boot, and the slowest UI test took 5.1 s.
- **Verified:** the nightly iOS run on `main` passed, all four jobs: 51923062191. The three before it failed.
- **Not met (KMP-5404, stays open):** nobody knows yet why the simulator died twice on 2026-12-25. It hasn't happened again in the 42 test jobs that got a Mac since. If it does, the run says so and shows macOS's crash reports; the fix follows from those.
- **It happened again on 2026-12-27 (KMP-5404):** in [run 52088708095](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52088708095), first attempt, `SimLaunchHost`, a program of Apple's simulator, crashed (`EXC_BAD_ACCESS`) as the tests were about to start. 30 seconds later the simulator service started again and shut the simulator down. Why Apple's program crashes is still unknown.
- **And on 2027-01-01 (KMP-5404):** [run 53167782151](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/53167782151). `SimLaunchHost` crashed again and the simulator service started again 11 seconds later, while the Mac was heavily overloaded (load up to 528). The load may be the reason; that isn't proven.
- **Not in our hands:** GitHub sometimes has no free Mac for 15 minutes and cancels the job ("not acquired by Runner"). That says nothing about the change; run the job again.

Owner steps:
- [ ] Delete the Phase 54 branches once merged (`KMP-5401-gradle-cache`, `KMP-5402-ios-first-ui-test`, `KMP-5403-maven-mirror`, `KMP-5404-simulator-crash-report`, and this close-out)

## Phase 55: Dates in and out ✅

Goal: an app shows a date in any form and reads it from any backend format, with no date code in the features.

- [x] KMP-5501: showing dates: a style (the default), a skeleton or an exact pattern, as types and not strings; date and time, relative and range; the app's own formats as named constants
- [x] KMP-5502: reading dates: several input formats tried in order, a typed error instead of a silent 1970, a serializer for DTO fields
- [x] KMP-5503: dates in validation messages in the user's locale, and `Rules.length` counts what users see as one character
- [x] KMP-55xx: close-out

**Verify:** tests in 20 locales on both platforms; the design system spec and the code match.

Result (2026-12-25):
- **Showing dates:** `LocaleFormat` takes a `DateDisplay`: a style, a skeleton or an exact pattern, for dates, date and time, relative times and ranges. The medium style became the default, not the skeleton as planned: a mapper's test on the JVM can't format a skeleton (ADR 0034).
- **Reading dates:** a `DateInput` tries a backend's formats in order. A text that fits none is a typed error, never 1970, and DTO fields have a serializer for it.
- **Validation:** limits in messages are written in the user's locale, and `Rules.length` counts what users see as one character.
- **Verified:** the property and contract tests cover 20 locales, and passed on an emulator and the iOS simulator. The spec and the code match (`DesignSystemSpecParityTest`). The full local check and the scaffold check passed for each ticket.
- **Known limits:** the two platforms can differ in small words and spaces, because each has its own locale data. No calendar other than the Gregorian.
- **CI (last run of each PR):**
  - #263 (3df61c7): CI 51712972627, Scaffold 51712972661, Android device 51712972649. iOS 51712972647 has one shard that never got a Mac; #265 contains the same code and ran both.
  - #264 (7940d74): CI 51721385813, Scaffold 51721385806, Android device 51721386410.
  - #265 (a1c7484): CI 51721391626, Scaffold 51721391599, Android device 51721391611, iOS 51721391594.

Owner steps:
- [ ] Delete the Phase 55 branches once merged (`KMP-5501-date-display`, `KMP-5502-date-reading`, `KMP-5503-validation-messages`, and this close-out)

## Phase 56: Web pages in the app ✅

Goal: a feature shows a web page and talks to it through typed messages, and never sees the platform's web view.

- [x] KMP-5601: `core:webview` with an ADR: allowed sites from configuration; JavaScript off unless asked for, file access always off
- [x] KMP-5602: the bridge: `@Serializable` sealed messages in both directions, only from allowed sites
- [x] KMP-56xx: close-out

**Verify:** a page outside the allowed sites doesn't load and can't send a message; both platforms.

Result (2026-12-25):
- **`core:webview`** (ADR 0035): `WebPage` shows only a `WebAddress`, which `WebSites` makes for the sites the environment allows. Scripts are off unless the page asks for them. Files on the device can't be read at all, which is stricter than planned: no page of a website needs them.
- **The bridge:** `WebBridge` carries `@Serializable` sealed messages in both directions, only for the page itself on an allowed site. An embedded page can't send. Android uses `androidx.webkit` (new library, inside this module only).
- **Verified on both platforms, on a real web view:** a page outside the allowed sites, reached by an address or a redirect, doesn't load, and can't send a message. Also checked: a form that posts elsewhere isn't sent (Android). The full local check passed for each ticket, and the scaffold check on CI.
- **Known limits:** Compose's test scene on iOS can't hold a native view, so the composable is tested on Android only; the iOS tests run on the web view and its delegate. Content that an allowed page embeds from another site is loaded. Turning the device starts the page again.
- **CI (last run of each PR):**
  - #266 (065dde6): CI 51731834918, Scaffold 51731834876, Android device 51731834856, iOS 51731834863 (second attempt: the simulator died before a test ran).
  - #267 (525c0ef): CI 51731837187, Scaffold 51731837193, Android device 51731837198 (second attempt: GitHub stopped the machine). iOS 51731837408 has one shard that never got a Mac; #269 contains the same code and ran both.

Owner steps:
- [ ] Add `DEV_`, `QA_` and `PROD_CORE_WEBVIEW_ALLOWED_SITES_STRING` to your own `env.properties` (host names, or `none`), and to the repository's Variables when CI should use real sites
- [ ] Delete the Phase 56 branches once merged (`KMP-5601-core-webview`, `KMP-5602-web-bridge`, and this close-out)

## Phase 57: Memory leaks ✅

Goal: a leak is found by a check, not by a user.

- [x] KMP-5701: LeakCanary in debug builds, with an ADR
- [x] KMP-5702: leak checks in the nightly device tests, so pull requests don't get slower; tests on iOS that screens and ViewModels are released
- [x] KMP-57xx: close-out

**Verify:** a leak added on purpose makes the check fail.

Result (2026-12-25):
- **`LeakWatch`** (`core:common`, ADR 0036): `MviViewModel` and the web view say when their life is over, so a feature needs no code for it. Debug builds pass that to LeakCanary, which shows what holds the object. Release builds contain no LeakCanary.
- **`LeakUiTest`** opens and leaves every screen of the app and requires that each ViewModel can be collected, on Android and iOS. It runs with the other UI tests: nightly, and on a pull request only with a device label. Konsist fails when a route is missing from it, and the generators add a new one.
- **Verified:** `ReleaseWatcherTest` leaks a ViewModel on purpose and the check names it, on the JVM and the iOS simulator. `LeakUiTest` found no leak in the app's screens, on an emulator and the iOS simulator (5 s there). The full local check passed for each ticket, and the scaffold check on CI.
- **Known limits:** a screen without a `MviViewModel` isn't watched, and neither is an object nobody announces.
- **CI (last run of each PR):**
  - #268 (cdbc13b): CI 51734605020, Scaffold 51734605040.
  - #269 (917a29c): CI 51734609053, Scaffold 51734609019, Android device 51734609045, iOS 51734608984.

Owner steps:
- [ ] Run a debug build on a phone and leave a few screens: the "Leaks" app stays empty
- [ ] Delete the Phase 57 branches once merged (`KMP-5701-leak-watch`, `KMP-5702-leak-tests`, and this close-out)

## Phase 58: The UI with users' real settings ✅

Goal: every screen works with large text, the dark theme, right-to-left and a narrow window.

- [x] KMP-5801: checks that run each screen and component in those settings, and fixes for what they find
- [x] KMP-5802: the generators write the same checks for a new screen
- [x] KMP-58xx: close-out

**Verify:** a control that is cut off or can't be reached on purpose makes the check fail.

Result (2026-12-25):
- **The check:** `checkInEveryUserSetting` (`core:testing`) draws a screen's or a component's previews with text at twice its size, in the dark theme, right to left and in a 320 dp wide window. It fails with every control that is cut off, whose label is cut off, or that can't be reached by scrolling. On Android the platform's accessibility checks run too, so the dark theme's contrast is checked.
- **What it found, and what changed:**
  - `CalendarStrip`: in a 320 dp window the last day got no width and couldn't be tapped. The strip now scrolls and starts at the selected day.
  - `TabBar`: labels ended in "…". Tabs scroll when their labels don't fit.
  - `PillButton`, `BoxButton`: a label was held to one line. It wraps to a second one and the button grows.
  - `CouponTicket`: "Copy" was cut off with large text. The stub grows with the text size.
  - `EmptyState`: the second action moves below the first when there is no room.
- **New screens:** the generators write the same check, and Konsist (`ScreenStateTest`) fails when a preview isn't in one.
- **Verified:** `UserSettingsCheckUiTest` cuts off a button, a label and a button nobody can reach on purpose, and the check names each. Every design system component, shared piece and feature screen passes on an emulator and the iOS simulator. The full local check passed for each ticket, and the scaffold check on KMP-5802.
- **Known limits:** the check looks at controls, not at plain text, and only at states that have a preview. A single word wider than its button breaks in the middle.
- **CI (last run of each PR):**
  - #270 (37fefb9): CI 51738828595 (second attempt: Maven Central refused a download), Scaffold 51738828571, Android device 51738828572, iOS 51738828788.
  - #271 (e1fba66): CI 51739246980 (second attempt, same reason), Scaffold 51739246813.

Owner steps:
- [ ] Set the largest text size on a phone and open each screen once
- [ ] Delete the Phase 58 branches once merged (`KMP-5801-user-settings`, `KMP-5802-generated-settings-checks`, and this close-out)

## Phase 59: Owner review before Cycle 9 is merged ✅

Goal: what the owner found while trying the whole cycle on a device is fixed before it reaches `main` (added 2026-12-25).

- [x] KMP-5901: a security sheet nobody can pass, and a risky app that is installed again is found again without a restart
- [x] KMP-5902: Android's navigation bar in the theme's color, also under a bottom sheet
- [x] KMP-5903: search waits for a pause that fits typing on a phone, and each search can set its own
- [x] KMP-5904: one ready reader for a backend's dates: moments, days and milliseconds, and an instant shown without conversion code
- [x] KMP-5905: the leak audit: a web view held by its failure screen, and checks for web views and activities
- [x] KMP-5906: a sample feature with web pages: a website and a page that talks to the app
- [x] KMP-59xx: close-out

**Verify:** each finding has a test that fails without its fix.

Result (2026-12-25):
- **Security sheet (KMP-5901):** developer options, root, a hooking tool, a changed copy, a harmful app and an app that taps for the user close the app off until a check finds nothing. The sheet shows what the last check found, not what the user answered, so an app installed again is found again.
- **Navigation bar (KMP-5902):** a screen's content ends above the bar, which shows the theme's background; a bottom sheet turns off the gray veil Android lays over it.
- **Search (KMP-5903):** the pause is 500 ms, longer than the usual gap between two letters on a phone, and a search can set its own.
- **A backend's dates (KMP-5904):** one annotation per DTO field, for a moment (`ApiDateSerializer`) or a calendar day (`ApiDaySerializer`).
- **Leaks (KMP-5905):** a failed web page let go of its web view too late; it does so at once now. New checks watch web views and activities.
- **Web pages (KMP-5906):** the `webpages` sample shows a website and a page that ships with the app and talks to it.
- **Verified:** with the old behavior put back, the tests of KMP-5901 (`IntegrityGateTest`), KMP-5903 (`PagedSearchTest`) and KMP-5905 (`WebPageStateTest`) fail. `ApiDatesTest` reads one response with every form of date; KMP-5906 has ViewModel and device tests. The full local check and the scaffold check passed.
- **Not shown:** `NavigationBarUiTest` (KMP-5902) passes on an emulator, but wasn't run without its fix.
- **Scrolling (KMP-5907, not merged):** the owner saw lists freeze. On an emulator the debug build does about 3.5 times the main-thread work of the release build for the same scroll, and on the owner's phone the release build scrolls well. A clickable `ListRow` of our own (#284) made a row cheaper to build, but was one more copy of a Material component to maintain, so it was closed. The skill now says to judge scrolling on a release build.
- **CI (#263 at 33ec079, with all six tickets):** CI 51778194718, Scaffold 51778194664, Android device 51778194669, iOS 51778194738 (third attempt: GitHub had no free Mac for the first two).

Owner steps:
- [ ] On a phone: the navigation bar with 3 buttons, the keyboard over a form, and the security sheet
- [ ] Delete the merged Phase 59 branches (`KMP-5901-mandatory-security-sheet`, `KMP-5902-navigation-bar`, `KMP-5903-search-debounce`, `KMP-5904-backend-dates`, `KMP-5905-leaks`, `KMP-5906-webview-sample`, and this close-out), and `KMP-5907-smooth-lists`

---

## Later: Template lifecycle & engineering handbook

Goal: apps made from the template can take its later improvements, and a new engineer is productive from the docs alone.

**Postponed by the owner on 2026-12-09** to keep Cycle 3 on code maintainability, **again on 2026-12-19** for Cycle 4, **and a third time on 2026-12-19** for Cycles 5–7 ("not just additional documentation, processes, or infrastructure"), together with the CI leftovers below. Kept here so the plan isn't lost.

- [ ] Template version and a `TEMPLATE_CHANGELOG.md` (what changed for apps made from the template, with the steps to apply), generated from Conventional Commits scoped to the template
- [ ] `docs/UPGRADING.md`: how an app made from the template pulls changes (a `template` git remote plus cherry-pick by tag, or a patch per release). Tried in CI on a renamed copy made from the previous tag
- [ ] The nightly renamed-template build runs `check` and the unit tests, not only the build
- [ ] Skill drift check: `check-skills.mjs` also fails when a class, task or file a skill names in backticks no longer exists
- [ ] Engineering handbook (`docs/handbook/`): recipes, each one a short, tested walk-through. Add a screen, add a form, add an endpoint, add a table and migration, add an environment key, add a platform `expect`/`actual`, release
- [ ] Docs site: Dokka API docs plus the handbook and ADRs published to GitHub Pages from `main`
- [ ] CI leftover: the iOS stall in the first UI test of a test binary (Phase 36, "Not met"). Moved to Phase 54 (KMP-5402)
- [x] CI leftover: check whether two unnamed `@Single PeriodicTask` bindings can replace each other in Koin; add a test, and fix it if it's real (KMP-4102: it was real, two `PeriodicTask` functions are one key and only one task ran. Each task is now its own class, Konsist forbids a list member as a binding function, and `KoinGraphContractTest` names both declared tasks on the device and the simulator)

**Verify:** a renamed copy from the previous tag takes the newest template release by following `UPGRADING.md` and passes `check`. Each handbook recipe is followed once in CI or by hand, with the result recorded.

## Cycle 10 (Phases 60–63): speed, images, files, language

**Approved by the owner on 2026-12-25**, while Phase 54 still waits for an iOS run on `main`. The phases run in order, one at a time.

**Order and why.**
- **60 first:** its scrolling benchmark shows whether the images of 61 make lists slower.
- **61 before 62:** the profile photo of 62 is shown with the shared image component.
- **63 last:** it depends on none of the others.

**Rules for every ticket:** as in Cycles 5–9 (own branch and PR, full local gate, scaffold check, skills and generators in the same PR, an ADR for every new library or architecture decision).

| Cycle | # | Phase | Depends on | Status |
| --- | --- | --- | --- | --- |
| 10 | 60 | [Speed you can measure](#phase-60-speed-you-can-measure-) | none | ✅ |
| 10 | 61 | [Images done once](#phase-61-images-done-once-) | 60 | ✅ |
| 10 | 62 | [Sending files](#phase-62-sending-files-) | 61 | ✅ |
| 10 | 63 | [App language](#phase-63-app-language-) | none | ✅ |

## Phase 60: Speed you can measure ✅

Goal: "it feels slow" becomes a number, and start-up does no slow work on the main thread.

- [x] KMP-6001: a scrolling benchmark on a release build, run on a connected phone with one command; not on CI
- [x] KMP-6002: the encryption and settings-file setup leaves the main thread at start-up
- [x] KMP-60xx: close-out

**Verify:** both benchmarks give numbers before and after; a test fails when that setup is back on the main thread.

Result (2026-12-25):
- **Scrolling (KMP-6001):** `bash scripts/benchmark.sh scroll` flings the article list of a release build on the connected phone and prints the frame times, with and without the Baseline Profile. `startup` and `all` work the same way. None of them runs on CI: an emulator's numbers mislead, so the script refuses one.
- **Start-up (KMP-6002):** `DataCipherImpl` and `SecureStoreImpl` read their key and open their file at the first use, off the main thread, instead of when Koin builds them. The rule is in the `kotlin-coroutines` skill.
- **Verified:** `KoinGraphTest` builds the whole graph on the main thread with StrictMode on and fails with the file and line of every read there. With the fix taken out it failed at `SecureStoreImpl.kt:28`; with the fix it passes (run 51810005961). A second test reads the disk on purpose and checks that it is found.
- **Start-up numbers:** time to the first frame with the Baseline Profile, median of each run on an emulator (run 51810844453, two runs each, in turns): 1050 and 961 ms before, 955 and 1022 ms after. **The difference is smaller than the noise.** What the ticket gives is a main thread that no longer waits for the keystore and the disk, not a faster start that these numbers can show.
- **Scroll numbers:** this phase changes nothing about scrolling. The before and after come with the shared image in Phase 61, which does.
- **Not explained:** one earlier start-up run with the fix failed on an emulator that had just started (run 51808358889). Five later runs, two of the old code and three with the fix, passed.
- **CI (last run of each PR):**
  - #286 (0ec70cd): CI 51808473305, Scaffold 51808473232.
  - #287 (cce590b): CI 51810757803, Scaffold 51810757747, Android device 51810758554.

Owner steps:
- [ ] Run `bash scripts/benchmark.sh startup` and `scroll` once on a phone and note the numbers: they are the ones to compare a later change with
- [ ] Delete the Phase 60 branches once merged (`KMP-6001-scroll-benchmark`, `KMP-6002-startup-off-main`, and this close-out)

## Phase 61: Images done once ✅

Goal: every image in the app loads by the app's own rules, and a feature writes no code for loading or failure.

- [x] KMP-6101: one image setup with an ADR: the app's network rules, memory and disk limits
- [x] KMP-6102: one shared image component with a loading and a failure look, and a Konsist rule that features use it
- [x] KMP-61xx: close-out

**Verify:** tests for a slow, a missing and a failed image; the scrolling benchmark doesn't get worse.

Result (2026-12-25):
- **One setup (KMP-6101, ADR 0037):** `AppImages` in `:composeApp` loads every image through `MediaHttpClient`, so with the app's timeouts, retries and log and without the user's token. A fifth of the app's memory and 100 MB on disk are the limits.
- **One component (KMP-6102):** `RemoteImage` in `core:presentation` has the loading and the failure look. `PlacementTest` fails when another module uses the image library.
- **A bug the tests found:** the library also keeps failed answers on disk, so a picture that was missing for a moment would have stayed missing. Only pictures are kept now (`KeepOnlyPictures`).
- **Verified:** `RemoteImageUiTest` covers a slow, a missing and a failed picture, and `AppImagesUiTest` the disk, on an emulator and the iOS simulator. The full local check passed for each ticket, and the scaffold check on KMP-6102.
- **Scrolling doesn't get worse:** P95 of `frameDurationCpuMs` with the Baseline Profile on an emulator, old code against both tickets, in turns: 301 → 257, 304 → 267 (run 51813404886), 273 → 264, 264 → 241 ms (run 51825368734). The median is noise: 159 → 182 and 161 → 186 ms in the first run, 180 → 172 and 172 → 171 ms in the second. The fade-in makes no difference (run 51820298008). An emulator draws without a graphics chip, so only the comparison counts, not the numbers.
- **CI (last run of each PR):**
  - #288 (6a8b0be): CI 51817397193, Scaffold 51817397150, Android device 51817397181, iOS 51817397267.
  - #290 (b505ae9): CI 51820274651, Scaffold 51820274703, Android device 51820274664, iOS 51820274681 (its second half got no Mac and was started again; the same tests passed in the iOS run of #291, which holds this code).

Owner steps:
- [ ] Accept ADR 0037
- [ ] Run `bash scripts/benchmark.sh scroll` on a phone with `main` before and after the merge
- [ ] Delete the Phase 61 branches once merged (`KMP-6101-image-setup`, `KMP-6102-remote-image`, and this close-out)

## Phase 62: Sending files ✅

Goal: a feature lets the user pick a file and sends it, with progress and typed errors.

- [x] KMP-6201: pick a photo or a file on both platforms, with no permission
- [x] KMP-6202: upload with progress, cancel and typed errors, without the whole file in memory
- [x] KMP-6203: a profile photo in the `registration` sample
- [x] KMP-62xx: close-out

**Verify:** tests for a large file, a cancelled upload and a lost connection.

Result (2026-12-25):
- **Picking (KMP-6201, ADR 0038):** `rememberFilePicker` opens the system's own picker, so the app asks for no permission. `PickedFiles.keep` copies the choice into the cache in small pieces, refuses a file over the limit, and deletes copies after a day.
- **Sending (KMP-6202):** `fileBody` sends the file from the disk with progress; cancelling the coroutine stops it. A connection that breaks off on Android is `NO_INTERNET` now, not an unknown error. An upload is never written to the log.
- **The sample (KMP-6203):** the registration form picks, shows, sends, repeats and removes a profile photo. It has no server, so `PhotoServiceLocalDataSource` stands in for one.
- **Verified:** `FileBodyTest` sends through the app's real client: a 50 MB file of which only what was sent is read, a cancelled upload and a lost connection. `PickedCopiesTest`, `PickedFilesTest` (emulator) and `PickedFilesSimulatorTest` (iOS) cover the copies. The full local check passed for each ticket, and the scaffold check on KMP-6203.
- **Not tested:** the system's pickers themselves, which need a person, and an upload to a real server.
- **CI (last run of each PR):**
  - #291 (e4b905f): CI 51825524564, Scaffold 51825524640, Android device 51825524644, iOS 51825524552.
  - #292 (365bd29): CI 51825528309, Scaffold 51825528426, Android device 51825528327, iOS 51825528346.
  - #293 (f063a58): CI 51825533959, Scaffold 51825534004, Android device 51825533924, iOS 51825533925.

Owner steps:
- [ ] Accept ADR 0038
- [ ] In the registration form, pick a photo on an Android phone and an iPhone, then turn the network off during the upload and try again
- [ ] Delete the Phase 62 branches once merged (`KMP-6201-pick-files`, `KMP-6202-upload`, `KMP-6203-profile-photo`, and this close-out)

## Phase 63: App language ✅

Goal: the user picks the app's language apart from the phone's (the open decision of Phase 19).

- [x] KMP-6301: the user picks the app's language in the settings screen, on every supported Android version and iOS (at first a link to the system's page, Android 13+ only; changed on the owner's request on 2026-12-26)
- [x] KMP-63xx: close-out
- [x] KMP-6302: a theme change shows everywhere in the same frame; with quick taps, the top bar and list rows stayed behind (found by the owner on 2026-12-26)
- [x] KMP-6303: with large text, no component breaks a word in two or cuts text off (found by the owner in `BottomNavBar` on 2026-12-26); `checkInEveryUserSetting` finds such texts. The components were then compared one by one with the published design system and follow its alignment and spacing
- [x] KMP-6304: the settings screen offers wallpaper colors only where the phone has them: Android 12 and later (found by the owner on 2026-12-26)
- [ ] KMP-6305: a PR stays green when GitHub has no Mac for its iOS checks (ADR 0041, asked for by the owner on 2026-12-26). Tick it once a PR without a Mac turned green: the workflow only runs from `main`
- [ ] KMP-6306: the iOS jobs that got no Mac start again by themselves every 3 hours, for labelled PRs and the nightly run on `main` (ADR 0041, asked for by the owner on 2026-12-26). Tick it once a retry ran on a Mac
- [x] KMP-6307: a new baseline profile (the last generated one is from before Phase 41), and its CI job no longer fails when the branch gets a commit meanwhile. Run 52003191503 did both. The emulator can't say what the profile saves: a cold start took 1.24 s with it and 1.41 s without in one run, 1.62 s and 1.57 s in the next. That still needs a real phone

**Verify:** texts, dates and the language sent to the server change together.

Result (2026-12-25):
- **The language (KMP-6301, ADR 0039):** the settings screen opens a list: follow phone, English, Bahasa Indonesia. A choice changes everything on screen at once and is kept. Android 13+ and iOS store it as their own setting for the app, so the system's page agrees; on Android 8 to 12 the app stores it with DataStore (ADR 0040). The open screen is drawn again and never reopened, which showed a black screen for a moment. Every layer reads the current language from `CurrentLanguage` (`core:common`).
- **Dates follow too:** they are written where they are drawn, because a ViewModel lives on when the language changes. A Konsist rule keeps formatting out of the mappers.
- **Verified:** the app was driven on emulators with Android 8, 11 and 14 (temporary run 51908465111): picking Indonesian in the settings changes the open screen, and after a restart the app is still Indonesian, dates included. `AppLanguageTest` checks texts, a date, `Accept-Language`, a turned screen and the next start, and passed on the same versions. `AppLanguageUiTest` checks the same on the iOS simulator, on the settings screen of the real app. `LocalizationTest` compares the lists of both systems with the app's languages. The full local check and the scaffold check passed.
- **Not tested:** the change on a real iPhone, and whether iOS also offers the choice in its Settings to a user with one phone language.
- **CI (last run):** #294 (adf77c7): CI 51825534067, Scaffold 51825534036, Android device 51825533989, iOS 51825534062.

Owner steps:
- [ ] Accept ADR 0039
- [ ] On an iPhone and an Android phone, best also one with Android 8 to 12: pick Indonesian in the app's settings, look at the article dates, close the app and open it again. On the iPhone, also open the photo picker in the registration form
- [ ] Delete the Phase 63 branches once merged (`KMP-6301-app-language`, and this close-out)

---

## Cycle 11 (Phases 64–66): Android versions, removing data, receiving files

**Approved by the owner on 2026-12-27.** The phases run in order, one at a time.

**Order and why.**
- **64 first:** what the next phases add is then tested on old and new Android versions too.
- **65 before 66:** downloaded files then join the call that removes everything.

**Rules for every ticket:** as in Cycles 5–10 (own branch and PR, full local gate, scaffold check, skills and generators in the same PR, an ADR for every new library or architecture decision).

| Cycle | # | Phase | Depends on | Status |
| --- | --- | --- | --- | --- |
| 11 | 64 | [The Android versions we promise](#phase-64-the-android-versions-we-promise-) | none | ✅ 2026-12-27 (owner steps open) |
| 11 | 65 | [Remove a user's data in one step](#phase-65-remove-a-users-data-in-one-step-) | 64 | ✅ 2026-12-27 (owner steps open) |
| 11 | 66 | [Receiving files](#phase-66-receiving-files-) | 65 | ✅ 2026-12-27 (owner steps open) |

## Phase 64: The Android versions we promise ✅

Goal: the oldest and the newest supported Android version are tested, not assumed.

- [x] KMP-6401: the nightly emulator tests also run on `minSdk` (Android 8) and `targetSdk` (Android 17), next to Android 14
- [x] KMP-6402: what those runs find is fixed
- [x] KMP-64xx: close-out

**Verify:** a manual run of every module is green on all three versions.

Result (2026-12-27):
- **Three versions every night (KMP-6401):** Android 8, 14 and 17. A PR with the `android-device` label still runs on 14 only. `AndroidVersionsTest` fails when `minSdk` or `targetSdk` changes without the workflow.
- **What the first runs found (KMP-6402):** no bug in the app. Tests expected things only some versions have, or were too strict about time on a slow emulator.
- **Not tested on Android 8:** pages that exchange messages with the app (its web view is too old; a test checks that the app shows its failure screen instead), and the test that a slow call on the main thread would be found (Android reports those since version 9).
- **Verified:** [run 52056318733](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52056318733), every module green on all three versions.

Owner steps:
- [ ] Look at the first nightly on `main` after the merge

## Phase 65: Remove a user's data in one step ✅

Goal: signing out, or a request to delete everything, leaves nothing behind.

- [x] KMP-6501: on iOS, secure values of an earlier install are cleared at the first launch after a reinstall, and never after an update
- [x] KMP-6502: one call removes everything: preferences, database, secure storage, pictures, picked files, waiting background tasks; a code rule keeps new storage from being forgotten
- [x] KMP-6503: "Delete my data" in the settings sample, with a confirmation
- [x] KMP-65xx: close-out

**Verify:** a test fills every kind of storage, makes the call and finds nothing.

Result (2026-12-27):
- **Reinstall on iOS (KMP-6501):** the first launch after a reinstall clears the Keychain before anything reads it. An update never does.
- **One call (KMP-6502, ADR 0042):** `UserData.removeAll()` cancels background work and empties the preferences, the databases, the secure storage, saved pictures, picked files, the chosen language, and the cookies and storage of web pages. Each place implements `UserDataStore` in its own module; `UserDataTest` fails when code stores something that no `UserDataStore` removes. Downloads joined in Phase 66.
- **Example (KMP-6503):** "Delete my data" in the settings sample asks first and says whether it worked.
- **A bug found on the way:** on iOS, cancelling background work failed in an app without background windows in `Info.plist`, so the call would always have failed there. Fixed, with a test.
- **Verified:** one test fills the secrets, the preferences and the database of the real app graph, makes the call and finds nothing; the other places have a test each. Green on Android 8, 14 and 17 ([run 52059187745](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52059187745)) and on the iOS simulator ([run 52059518731](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52059518731)).

Owner steps:
- [ ] Accept ADR 0042
- [ ] On an iPhone and an Android phone: change the theme and the language, then "Delete my data" in the settings; both are back to the default

## Phase 66: Receiving files ✅

Goal: the other direction of Phase 62.

- [x] KMP-6601: download a file with progress and a way to cancel
- [x] KMP-6602: open the downloaded file in another app, or share it
- [x] KMP-6603: a working example in a sample screen
- [x] KMP-66xx: close-out

**Verify:** a file downloaded in the sample opens in another app on both platforms.

Result (2026-12-27):
- **Download (KMP-6601, ADR 0043):** `FileDownloads` (`core:network`) writes a file into the cache in small pieces, with progress, a size limit and typed errors. Cancelling leaves nothing behind. `savePublicFile` never sends the user's token to another host.
- **Open and share (KMP-6602, ADR 0043):** `ExternalActions.openFile` and `shareFile`. On Android the chosen app may read that one file and nothing else; on iOS there is a preview or the share sheet.
- **Example (KMP-6603):** the article page downloads its picture, shows the progress, can be cancelled, and opens or shares the result.
- **A bug the emulators found:** on Android, the first tap on open or share would have crashed the app, because the list of shared folders was missing in the manifest. Fixed; the tests that found it pass.
- **Verified:** the hand-over to the system, and the name, type and content another app gets. Green on Android 8, 14 and 17 ([run 52059187745](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52059187745)) and on the iOS simulator, with a generated app ([run 52059518731](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52059518731)).
- **Not tested:** a real other app that opens the file. That is the phone check below.

Owner steps:
- [ ] Accept ADR 0043
- [ ] On an iPhone and an Android phone: download the picture of an article, open it in another app, share it, and save it from the share sheet
- [ ] Delete the Cycle 11 branches once merged

---

## Cycle 12 (Phases 67–70): temporary data, notifications, unlock

**Approved by the owner on 2026-12-27,** with the storage design discussed that day. The phases run in order, one at a time.

**Order and why.**
- **67 first:** what the later phases store then has a lifetime and is covered by the leftover test.
- **69 before 70:** the first permission request comes with the feature that needs it.

**Rules for every ticket:** as in Cycles 5–11 (own branch and PR, full local gate, scaffold check, skills and generators in the same PR, an ADR for every new library or architecture decision).

| Cycle | # | Phase | Depends on | Status |
| --- | --- | --- | --- | --- |
| 12 | 67 | [No data left behind](#phase-67-no-data-left-behind-) | none | ✅ 2026-12-27 (owner steps open) |
| 12 | 68 | [Small gaps from Cycle 11](#phase-68-small-gaps-from-cycle-11-) | 67 | ✅ 2026-12-27 |
| 12 | 69 | [Notifications on the phone](#phase-69-notifications-on-the-phone-) | 68 | ✅ 2026-12-27 (owner steps open) |
| 12 | 70 | [Unlock with fingerprint or face](#phase-70-unlock-with-fingerprint-or-face-) | 69 | ✅ 2026-12-27 (owner steps open) |

## Phase 67: No data left behind ✅

Goal: a developer can't leave data on the device by accident, neither when everything is removed nor when a flow is over.

- [x] KMP-6701: a test on the device finds whatever is left after `UserData.removeAll()`, also from a library; every ADR for a library says whether it keeps data
- [x] KMP-6702: a store is persistent or temporary. A temporary one has two required limits, since the last change and since it was first saved; expired data is never returned, and its file goes at the next start
- ~~KMP-6703: every table states how its rows go away, checked by a code rule~~: built, then removed by the owner's decision (2027-01-02), see below. The bug it found stays fixed: an article opened on its own goes once it is more than a week old
- [x] KMP-6704: a small multi-step example, and a guide on where to keep what
- [x] KMP-6705: the guide says what survives in the background, after the system ended the app and after the user closed it, on each platform (asked for by the owner on 2026-12-29)
- [x] KMP-67xx: close-out

**Verify:** the leftover test is green on Android 8, 14 and 17 and on iOS, and an expired value is never read, at the exact moment and after a restart.

Result (2026-12-27):
- **Leftover test (KMP-6701):** after `UserData.removeAll()` it lists every file of the app and fails for one it doesn't know. The known ones each have a reason next to them.
- **Temporary stores (KMP-6702, ADR 0044):** `createTemporary` needs `expiresAfter` and `atMost`. One wrapper checks the time, so no feature does. The files that are over go at the next start, after the first screen. They are in no backup.
- **Example (KMP-6704):** "Report a problem", three screens over one draft, and the guide on where to keep what (`kmp-data-layer`).
- **What survives (KMP-6705):** a table in `kmp-data-layer`. `SavedStateHandle` comes back on Android only: Compose 1.12.2 keeps it in memory on iOS (read in its source). Several places in the code and the skills left that out.
- **Verified:** Android 8, 14 and 17 ([run 52083389639](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52083389639)); the iOS simulator and a new project on iOS ([run 52083391580](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52083391580)).

Owner steps:
- [ ] Accept ADR 0044

Decided against: scopes for a session or a flow (data that ends with the app belongs in memory, and leaving a flow can't be recognized reliably), a background job for the cleanup (iOS rarely runs one for an app that is hardly used), a general expiry for tables (each query would need its own filter), and an annotation on every table that says how its rows go away (KMP-6703): more to learn and maintain than it gives back.

## Phase 68: Small gaps from Cycle 11 ✅

Goal: two gaps found while closing Cycle 11.

- [x] KMP-6801: CI checks that the skills match the code, also in a project made from the template
- [x] KMP-6802: a file picked on iOS with accents in its name is sent under the usual form of that name; confirm first that it isn't
- [x] KMP-68xx: close-out

**Verify:** a skill example that differs from the code turns a PR red.

Result (2026-12-27):
- **Skills (KMP-6801):** `check-skills.mjs` runs in `ci` and in the check of a new project.
- **Accents (KMP-6802):** confirmed first. Without the fix only the new test fails ([run 52083949136](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52083949136)): iOS hands over "á" as two characters. With the fix it passes ([run 52088708095](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52088708095)).

## Phase 69: Notifications on the phone ✅

Goal: the app can remind the user of something, without an outside service.

- [x] KMP-6901: ask for the permission at the right moment, and handle a no
- [x] KMP-6902: show or schedule a notification, and open the right screen on tap
- [x] KMP-6903: a working example in a sample screen
- [x] KMP-6904: the documentation says what a force stop does to a reminder
- [x] KMP-6905: a picture in a notification, asked for by the owner
- [x] KMP-6906: buttons on a notification, asked for by the owner
- [x] KMP-6907: sounds of the app's own, asked for by the owner
- [x] KMP-69xx: close-out

**Verify:** a scheduled notification appears on both platforms, and a tap opens its screen, also when the app was closed.

Result (2026-12-27):
- **Permission (KMP-6901, ADR 0045):** `rememberNotificationPermission` asks when the user chose something that needs it, never at the first start. After a no, the app offers the settings.
- **Show and schedule (KMP-6902):** `Notifications` in `core:notification`, with no server and no new library. On Android a reminder can be late, by hours while the phone lies unused; ADR 0045 says why, and what an app that must be on time needs.
- **Example (KMP-6903):** "Reminders" in the menu of the articles list.
- **A bug the simulator found:** on iOS a notification would have appeared without its title. Fixed; the test that found it passes.
- **Verified by tests:** on Android a scheduled notification is shown at its time and carries the link that a tap opens; on iOS what the app hands to the system (texts, time, link); in the app that the link opens the screen. Android 8, 14 and 17 ([run 52090328045](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52090328045)), iOS ([run 52094487916](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52094487916)).
- **Not tested:** the tap itself, and the notification on an iPhone's screen. That is the phone check below.
- **After a force stop (KMP-6904, 2027-01-01):** on the owner's phone a reminder didn't appear after a swipe out of the recent apps, only when the app was opened again. Most likely that phone force stops the app then, which cancels its jobs and alarms. The code stays; the guide, ADR 0045 and `Notifications.schedule` say it now.
- **Pictures (KMP-6905, 2027-01-01):** `AppNotification.image`, small beside the texts and large when opened. The iOS tests found that a picture whose file was deleted was still attached; fixed. Android 8, 14 and 17 ([run 53135155305](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/53135155305)), iOS ([run 53133095322](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/53133095322)).
- **Buttons (KMP-6906, 2027-01-01):** up to three, each opens a screen or does something without the app. Android 8, 14 and 17 ([run 53136654627](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/53136654627)), iOS with the next ticket.
- **Sounds (KMP-6907, ADR 0047, 2027-01-01):** a topic is `Default`, `Silent` or `Custom`, from one WAV for both apps. A higher `version` brings a new sound to people who have the app and leaves what they changed. The file is in the release build of Android and in the iOS app. Android 8, 14 and 17 ([run 53139582556](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/53139582556)), iOS ([run 53139584617](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/53139584617)).
- **Not tested:** how a picture, a button and a sound look and sound on a real phone, and that Android keeps a sound the user chose: a test can't choose one the way a user does.

Owner steps:
- [ ] Accept ADR 0045
- [ ] On an iPhone and an Android phone: "Reminders", "In 10 seconds", allow, close the app. The notification appears, and a tap opens the screen. On a phone that force stops closed apps (Xiaomi, for one), allow "Autostart" first
- [ ] Remove the app once before trying the sound: Android keeps the old sound of a topic it knows. Then a reminder in 10 seconds with a picture, the app closed: the bell rings, "Remind me again" brings it back and "Done" removes it. On the iPhone both buttons must be there
- [ ] The same in silent mode and in Do Not Disturb: no sound
- [ ] Accept ADR 0047

## Phase 70: Unlock with fingerprint or face ✅

Goal: a screen or a stored secret opens only for the phone's owner.

- [x] KMP-7001: the ADR for the Android library, decided by the owner before it is added
- [x] KMP-7002: ask for the fingerprint or face, with the phone's passcode as fallback
- [x] KMP-7003: a working example in a sample screen
- [x] KMP-7005: a phone without a screen lock is led to its settings, a check that couldn't run says so, and only the strongest class counts (Android 11+)
- [x] KMP-7006: each feature chooses what it accepts (`UnlockPolicy`): fingerprint, face or passcode, or only a fingerprint or face
- [x] KMP-70xx: close-out

**Verify:** the sample stays closed after a refused check, on both platforms.

Result (2026-12-27):
- **Library (KMP-7001, ADR 0046):** `androidx.biometric`, chosen by the owner. It is the only new library of the cycle, and only on Android.
- **Asking (KMP-7002):** `rememberUnlock` in `core:unlock`: fingerprint, face, or the phone's passcode. The answer is yes, no, or "this phone has no passcode".
- **Example (KMP-7003):** "Private note" in the menu of the articles list. It closes again when the app goes to the background, and its route is a `SensitiveRoute`, so neither a screenshot (Android) nor the list of recent apps shows it. `ModuleBoundariesTest` asks this of every feature that uses `rememberUnlock`.
- **Verified by tests:** the note stays closed after a no and on a phone without a passcode. Android 8, 14 and 17 ([run 52093904623](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52093904623)), iOS ([run 52094487916](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52094487916)).
- **Better guidance (KMP-7005, 2026-12-31):** the private note leads a phone without a screen lock to its settings, and says so when the check couldn't run (`UNAVAILABLE`). From Android 11 on only class 3 fingerprints and faces count. Android 8, 14 and 17 ([run 52902970210](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52902970210)), iOS ([run 52902972719](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52902972719), one part run again because GitHub had no Mac).
- **A policy per feature (KMP-7006, 2026-12-31):** `UnlockPolicy` says whether the phone's passcode counts. No screen uses `BIOMETRIC_ONLY` yet: a login also needs a token that only a fingerprint or face releases, in a phase and an ADR of its own. Android 8, 14 and 17 ([run 52915006387](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52915006387)), iOS ([run 52915008842](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/52915008842)).
- **A bug the owner found (KMP-7006, 2027-01-01):** with `BIOMETRIC_ONLY`, a phone without a fingerprint or face was led to the screen lock settings. The answer now says what is missing (`NO_SCREEN_LOCK` or `NO_BIOMETRICS`), and each has its own settings page. Android 8, 14 and 17 ([run 53122474340](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/53122474340)), iOS ([run 53122476381](https://github.com/muhrafitriandi/kmp-mobile-template/actions/runs/53122476381)).
- **Not tested:** a real finger or face. That is the phone check below.

Owner steps:
- [ ] Accept ADR 0046
- [ ] On an iPhone and an Android phone: "Private note" opens with a finger, a face or the passcode, and stays closed after "Cancel"
- [ ] On both, with the screen lock removed: "Private note" explains it, "Open settings" opens the settings, and the note opens once a lock is set
- [ ] Delete the Cycle 12 branches once merged

---

## Cycle 13 (Phases 71 and 73): ready for the stores

**Approved by the owner on 2027-01-02.** Phase 72 (`https://` links that open the app) waits for the owner's domain, and Phase 74 (why the iOS simulator dies, KMP-5404) wasn't chosen. No new library, annotation or code rule.

| Cycle | # | Phase | Depends on | Status |
| --- | --- | --- | --- | --- |
| 13 | 71 | [App Store readiness](#phase-71-app-store-readiness) | none | ✅ 2027-01-02 (owner steps open) |
| 13 | 73 | [Please update the app](#phase-73-please-update-the-app) | 71 | ✅ 2027-01-02 (owner steps open) |

## Phase 71: App Store readiness

Goal: an upload to App Store Connect isn't refused for something the template could have known.

- [x] KMP-7101: the privacy file, with a reason for each system function the app and its libraries call
- [x] KMP-7102: the answer to Apple's encryption question, so it isn't asked at every upload. The owner confirmed on 2027-01-02: only standard encryption
- [x] KMP-7103: the release check on a PR also compares the privacy file with what the built app really calls

**Verify:** a `release-dry-run` passes on both platforms and fails when a reason is missing.

- **Verified:** #341 and #343 passed the release check on both platforms. The built app calls `stat`, `statfs` and `NSUserDefaults`, all with a reason. Skia's `mach_absolute_time` isn't linked into it, so that reason went again. The failing case ran on made-up input, not on a Mac.
- **Owner:** merge #340, #341, #342, #343 in that order. Each app lists what it collects, and checks that the encryption answer is true for it.

## Phase 73: Please update the app

Goal: a version the server no longer supports says so and leads to the store, instead of failing in every request.

- [x] KMP-7301: HTTP 426 closes the app off behind a sheet that leads to the store

**Verify:** the sheet shows after a 426 on both platforms, can't be dismissed, and no other answer opens it.

- **Verified (#342):** full local check and scaffold check; the device tests on Android 8, 14 and 17 (run 53185853551) and the iOS simulator (run 53185855860).
- **Owner:** accept ADR 0049, put the App Store address in `StorePage.ios.kt`, and have the backend answer 426.

## Cycle 14 (Phases 78 and 79): Xcode 26, expired logins

**Approved by the owner on 2027-01-02.** Phase 72 (web links) waits for the owner's domain. Phase 74 (KMP-5404) is decided after Phase 78, which changes the Xcode and the simulator the tests run on. No new library.

| Cycle | # | Phase | Depends on | Status |
| --- | --- | --- | --- | --- |
| 14 | 78 | [Build with Xcode 26](#phase-78-build-with-xcode-26) | none | ✅ 2027-01-02 |
| 14 | 79 | [When a login expires](#phase-79-when-a-login-expires) | 78 | ✅ 2027-01-02 (owner steps open) |

## Phase 78: Build with Xcode 26

Goal: Apple accepts what the release builds. Since 2026-04-28 it refuses anything older than Xcode 26, and CI used 16.4.

- [x] KMP-7801: the iOS tests and the release build use Xcode 26.4.1, the newest that Kotlin lists for 2.4.21. Xcode 27 comes with Kotlin 2.5
- [x] KMP-7802: the app works on iOS 26, and differences are fixed
- [x] KMP-7803: the release check fails when the app was built with an SDK that Apple refuses

**Verify:** the simulator tests, the scaffolded app and a `release-dry-run` pass on the new Xcode.

- **Verified (#345, #346):** every simulator test and the scaffolded app on iOS 26.5 (run 53253078336), and the release builds with the iOS 26.4 SDK (runs 53253079918 and 53253156713). The app needed no change. In KMP-7803 a stand-in `xcrun` showed that the check stops SDK 18.5 and passes 26.4 and 27.0.
- **Known:** the linker notes that `icudtl_dat.o`, a data file in Compose's Skiko library, was built for the iOS 18.5 simulator and the app supports 18.2. It shows in the simulator build only, not in the release build.

## Phase 79: When a login expires

Goal: when the server no longer accepts the login, the app is back at its start and says why, and the user's data stays on the phone until the next login, also what they wrote offline. No sign-in screen. Keeping the data was decided by the owner on 2027-01-02; signing out on purpose still removes everything.

- [x] KMP-7901: an expired login returns to the start and tells the user, and the data stays ([ADR 0050](adr/0050-login-expired.md))
- [x] KMP-7902: writes made offline survive an expired login and are sent after the next one

**Verify:** both behave the same on Android and iOS.

- **Verified (#347, #348):** full local check and scaffold check; the device tests on Android 8, 14 and 17 (run 53255366479, KMP-7901) and every iOS simulator test with both tasks in (run 53255985052).
- **One iOS test failed on the way (KMP-7903, #349):** `WebPageDelegateTest.anAllowedPage_loads` in run 53255364722, and it passed unchanged in run 53255985052. It read the page's title at the moment the page was reported as loaded, and WebKit sends the title on its own. It now waits for it. The app never reads the title.
- **Found on the way:** after `UserData.removeAll()` the HTTP client still held the last user's tokens in memory. Fixed in KMP-7901, with a test that fails without the fix.
- **Owner:** accept ADR 0050.

## Cycle 15 (Phase 80): Kotlin 2.5 and Xcode 27

**Approved by the owner on 2027-01-02.** From April 2027 Apple accepts only apps built with the iOS 27 SDK. That needs Xcode 27, which Kotlin supports from 2.5.0. No new library.

| Cycle | Phase | Name | Depends on | Status |
| --- | --- | --- | --- | --- |
| 15 | 80 | [Kotlin 2.5 and Xcode 27](#phase-80-kotlin-25-and-xcode-27) | stable Koin compiler plugin | ⏳ waiting |

## Phase 80: Kotlin 2.5 and Xcode 27

- [x] KMP-8001: find out which libraries work with Kotlin 2.5.0
- [ ] KMP-8002: Kotlin 2.5, with KSP and the Koin compiler plugin
- [ ] KMP-8003: the iOS tests and the release build use Xcode 27, and the release check asks for the iOS 27 SDK

- **Found (KMP-8001):** only the Koin compiler plugin is in the way. 1.2.4, the newest stable one, crashes the Kotlin 2.5.0 compiler (`NoSuchMethodError: IrUtilsKt.hasDefaultValue`). A trial with 1.3.0-Beta1 and KSP 2.3.16, and no other change, passed: the Android debug build, the iOS test code of `:composeApp` compiled, Detekt and all 1,004 host tests. Device tests, simulator tests and Xcode 27 weren't part of it.
- **Decided by the owner on 2027-01-02:** wait for a stable Koin compiler plugin that lists Kotlin 2.5.0 ([ADR 0009](adr/0009-koin-compiler-plugin-on-an-unverified-kotlin-patch.md) allows stable releases only). If there is none by 2027-02-15, the owner decides again, so that there is time for Xcode 27 before April.

## Cycle 16 (Phase 84): Crash reports

**Approved by the owner on 2027-01-02** ("adopt Crashlytics", then "the entire Firebase Crashlytics setup"). Phases 72, 74, 81 and 82 were proposed for the next cycle and aren't approved. New libraries: Firebase Crashlytics and NSExceptionKt ([ADR 0051](adr/0051-firebase-crashlytics.md)).

| Cycle | Phase | Name | Depends on | Status |
| --- | --- | --- | --- | --- |
| 16 | 84 | [Crash reports](#phase-84-crash-reports) | none | ⏳ waits for the owner's Firebase project |

## Phase 84: Crash reports

Goal: every crash on a user's phone is readable in Firebase, on Android and iOS, and an app without Firebase still builds and runs.

- [x] KMP-8401: try Crashlytics on a release build of both platforms
- [x] KMP-8402: Crashlytics in both apps, with uploads in the release jobs, rules and a setup guide
- [ ] KMP-8403: a crash and an unexpected failure of both apps, read in the owner's Firebase project

- **Found (KMP-8401, run 53282831178):** on an iOS simulator, a crash in a click and one in a coroutine each left one report, with the Kotlin exception, its cause and the function, file and line. The last screen was in it. With Kotlin's own handler alone it would be an abort without a name.
- **Owner:** the Firebase projects, their files and the repo secrets ([RELEASE.md, Crash reports](RELEASE.md#crash-reports)), and ADR 0051.

## Later: Push notifications

**Put on hold by the owner on 2027-01-01.** Nothing starts until the owner says so. Kept here so the plan isn't lost. The ticket numbers are provisional.

Goal: an app can show a notification its server sends, on Android and iOS, with the topics, sounds, buttons, pictures and links of `core:notification`. An app without push has no Firebase. The design and its reasons are in [ADR 0048](adr/0048-push-notifications.md), which isn't accepted yet.

### Ready for a second source, without Firebase

**KMP-7501 The ADR.** Needs: the owner.
- Done when: ADR 0048 is accepted and the tickets below have their phase numbers.

**KMP-7502 Kinds of notifications.** Needs: 7501.
- `NotificationKind`, `Notifications.areAllowed()`, iOS categories at the start of the app, and a button tap on iOS that rebuilds its notification from the kind.
- Done when: local notifications behave as before, without a changed test; two kinds with one id fail; labels that depend on the argument fail.
- Tests: common, iOS simulator, Android 8/14/17.

**KMP-7503 `core:push` without a service.** Needs: 7502.
- `PushRegistration`, `PushAddress`, `PushError`, the message and its mapping, `FakePushRegistration`, the module rules.
- Done when: a wrong, old or oversized message never crashes and never shows half; an unknown kind shows in "General"; a test proves that no log holds an address or text.
- Tests: common only.

### Android

**KMP-7601 Firebase settings per environment.** Needs: 7503.
- Done when: `none` turns push off; a missing key or a project shared by two environments fails the build with a clear message.
- Tests: build-logic tests; release builds of dev, qa and prod.

**KMP-7602 Register on Android.** Needs: 7601.
- Done when: nothing is sent to Google before `register()`; the address survives a restart; `unregister()` works offline; a phone without Google Play says `Unavailable`; the app size is reported.
- Tests: device tests without a real project; a real project by hand.

**KMP-7603 Receive on Android.** Needs: 7602.
- Done when: a message shows with topic, sound, buttons, link and picture, in the foreground and with the app closed; a slow or broken picture never stops the texts; a topic that is off shows nothing.
- Tests: device tests give the service a `RemoteMessage`; a real message by hand.

### iOS

**KMP-7701 CI on Xcode 26.** Needs: nothing, can start at once.
- Done when: every iOS job is green on 26.2 or newer, without Firebase.

**KMP-7702 Register on iOS.** Needs: 7601, 7701.
- The Swift package, `PushConnector`, the app delegate, the push entitlement per environment.
- Done when: the app builds and runs without an Apple team as today; `register()` gives an address on a real iPhone; `none` keeps Firebase asleep.
- Tests: Kotlin tests with a fake connector; Xcode build; a real iPhone by hand.

**KMP-7703 Taps and buttons of a message.** Needs: 7502, 7702.
- Done when: in the simulator, a message from `simctl push` opens its link and runs its button, also when the app was closed.
- Tests: iOS tests with the payload; `simctl push` for the rest.

**KMP-7704 Pictures on iOS.** Needs: 7703.
- The extension target, for all three environments and for a renamed app.
- Done when: a picture shows; a slow, broken or too large one leaves the texts.
- Tests: Swift code built by CI; a real message by hand, because `simctl push` doesn't run extensions.

### Ready for other apps

**KMP-7801 Example and send script.** Needs: 7603, 7703.
- A sample screen: permission, registration state, copy the address. `scripts/send-push.mjs` sends the real format with the tester's own Firebase key, which is never stored.
- Done when: without a Firebase project the sample explains what is missing and everything still builds.

**KMP-7802 Optional for real.** Needs: 7801, 7704.
- `remove-samples.sh` removes push from both apps; `--keep-push` keeps it.
- Done when: the scaffold checks prove both: without it, no Firebase class, permission, entitlement or extension is left.

**KMP-7803 The guide.** Needs: 7802.
- For app developers: setup, kinds, sign-in and sign-out. For the server: the message, addresses, errors. What to check when nothing arrives. `SECURITY.md` and store privacy answers.

**KMP-7804 Real phones and close-out.** Needs: all, and you.
- The manual list below, with results and dates. What wasn't tried stays listed as not tested.

### Testing

| Scenario | Automatic | By hand, real phone |
| --- | --- | --- |
| Message to notification, wrong messages | yes | |
| Permission yes and no, topic off | yes, as today | yes |
| Foreground, background | yes: we hand in the message | console, then script |
| App ended, swiped away, force stopped | no | yes, both phones |
| Tap, deep link, buttons | yes | yes |
| Pictures | Android yes, iOS no | yes |
| Sounds | the channel and file, not the hearing | yes |
| Address: first, changed, reinstalled, two devices | logic only, with a fake | yes |
| Dev, qa and prod kept apart | the build's checks | send to the wrong project: must fail |
| Sign-out, then a message | yes | yes |

### Before it starts

- [ ] The owner accepts ADR 0048, and decides whether push is off in a new app (recommended) and kept with `--keep-push`
- [ ] A Firebase project and a paid Apple Developer account, for real delivery; everything else can be built without them
- [ ] Check the versions again: `firebase-messaging` may have the `android_v2` callbacks by then, and Kotlin's Swift package import may be stable

**Not verified yet,** because Firebase's site could only be read in search extracts, or because it needs a Mac or an account:
- whether the console's test message takes an installation ID;
- that Firebase delivers `data` at the top level of an iOS message (7703 checks it);
- that `cancel(id)` removes a server notification on iOS through its `apns-collapse-id` (7703);
- that Firebase 13 builds with our Kotlin framework on Xcode 26 (7702).

---

## Decisions and not adopted

Considered during the roadmap review and rejected for now, each with the reason. Revisit any of them through an ADR.

| Option | Decision | Reason |
| --- | --- | --- |
| Koin DSL for Ktor / networking | Not adopted (ADR 0005, Phase 16) | No KSP pass to save (Koin uses a compiler plugin); the DSL loses the build-time graph check and splits the DI style |
| Global click debounce in every design-system component | Not adopted | It hides double-execution bugs instead of fixing them, delays legitimate fast taps and still misses programmatic triggers. Guards live in the ViewModel, navigator and data layer (Phase 14) |
| More `orEmpty()`-style extensions | Not adopted | The stdlib has them; DTO defaults + `explicitNulls = false` already keep nulls out of mappers |
| Ktor `HttpCache` | Not adopted | Room is the cache (offline-first); two caches would disagree |
| AndroidX Paging 3 | Not adopted (ADR 0033, 2026-12-24) | It runs on iOS and with Room 3 now, but brings its own state and exception-based errors; revisit for lists of many thousands of items |
| kotlinx.collections.immutable | Not adopted | Strong skipping makes `List` in `UiState` fine; re-check if the Phase 21 metrics show otherwise |
| Roborazzi / Paparazzi | Not adopted | Roborazzi needs Robolectric (the rules forbid it); Phase 22 evaluates a layoutlib-based alternative |
| Compose Preview Screenshot Testing (`com.android.compose.screenshot`) | Not adopted (Phase 22 spike, KMP-2203, 2026-12-08, `0.0.1-alpha16`) | Applied to a module on `com.android.kotlin.multiplatform.library` (`core:designsystem`), it registers no `update`/`validate` tasks at all. It works only in `:androidApp`: there it rendered `PillButton`, and `validateDebugScreenshotTest` failed on a 1 dp padding change. But the `commonMain` previews are `private` in their modules, so each one would be copied into `androidApp/src/screenshotTest`, and `:androidApp` would depend on the cores directly. Still alpha. **Revisit** when the plugin supports the KMP library plugin and `commonMain` previews |
| Orbit, MVIKotlin | Not adopted | `MviViewModel` is about 40 lines and covers the contract |
| Ktorfit | Not adopted | Adds KSP code generation for little gain over plain Ktor calls in data sources |
| SQLDelight | Not adopted | Room 3 is KMP and already in place, with migrations and tests |
| Decompose, Voyager | Not adopted | Navigation 3 (JetBrains KMP) is in place |
| LeakCanary | Adopted in Phase 57 (ADR 0036) | Debug builds only, told about cleared ViewModels by `LeakWatch` |
| Remote config, feature flags, analytics and crash vendors | Out of scope | Product capabilities; the `Analytics` and `CrashReporter` interfaces are the extension points |
| Session & auth foundation (Phase 20), sample sign-in screen | Skipped (owner, 2026-12-08) | The template is a foundation, not an app with accounts. `TokenProvider`, bearer auth, single-flight refresh and `SecureStore` stay as extension points |
| Sample features in the shipped app | Kept as references (owner, 2026-12-09, reversing 2026-12-08) | `articles`, `settings`, `registration` (Phase 29) and `backgroundtasks` (Phase 34) show the patterns live. `scripts/remove-samples.sh` (Phase 30) removes them for a new app. A sample sign-in screen is still skipped (Phase 20) |
| `BaseFormViewModel`, reflection- or annotation-based validation, string-keyed rule maps | Not adopted (Phase 29 design) | Inheritance couples every form to one base class; reflection doesn't work the same on Kotlin/Native; string keys lose the types. Composable typed validators cover the same needs |
| Third-party validation libraries (Konform, Akkurate) | Not adopted (re-checked in the Phase 25 validation ADR) | The rules are small pure functions. Owning them keeps typed `Error`s, `Result`, parsed outputs and the code-point rules consistent with the rest of `core` |
| Rendering forms from a schema (a generic form engine) | Not adopted | Screens differ too much in layout; the schema owns rules and state, the screen owns layout |
| Outbox / guaranteed delivery of offline writes | Adopted in Phase 45 ([ADR 0027](adr/0027-offline-writes-outbox.md)): `Outbox` in `core:common/sync`, the `pending_writes` table in `AppDatabase`, a feature's send task | Conflict rules and ordering across features stay the app's job; a write the server refuses is dropped and the feature shows it |
| Local feature-flag interface without a remote source | Not adopted | A build-config boolean does the same today. It comes with the first remote-config ADR |
| Runtime permissions (`PermissionController`, a rationale dialog) | Not adopted (Phase 35, ADR 0022) | No feature uses a permission, and iOS usage strings for permissions an app doesn't use are an App Review problem. The first feature that needs one adds it to `core:platform`, with that permission only |
| In-app review and app update prompts | Not adopted (Phase 35, ADR 0022) | An interface without the store SDKs does nothing. The SDK and the interface come together through an ADR |
| A process-wide `AppLifecycleObserver` `Flow` | Not adopted (Phase 35, ADR 0022) | Compose's `Lifecycle` already covers both platforms for screens, and nothing outside the UI reacts to foreground and background |
| Swift-friendly export (SKIE, `@ObjCName` naming) | Not adopted | The UI is Compose Multiplatform; Swift only starts the app. Revisit if a native SwiftUI screen consumes Kotlin flows |
