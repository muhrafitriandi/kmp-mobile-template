# Foundation review (December 2026)

- Date: 2026-12-09
- Scope: every `core:*` module, both features (`articles`, `settings`), `:composeApp` and `:androidApp`, on `main` at e686f28. All main source sets, about 4 000 lines outside `core:designsystem`. `core:designsystem` (81 files, 10 500 lines) is reviewed for scope only (D-1).
- Measured against the six goals of Cycle 3: clean, scalable, reusable, maintainable, readable, best practice.
- Each finding names its evidence, its home (a Cycle 3 phase, or "won't fix" with the reason) and, where it needs one, the ADR that decides it.

## Summary

The foundation is in good shape:
- Error handling is typed end to end, and `CancellationException` is rethrown at every boundary.
- Dispatchers and the clock are injected everywhere.
- Platform code sits behind interfaces.
- Every module binds through one Koin module.
- The tests cover the risky parts (`SingleFlight`, paging, envelopes, keychain, migrations).

The findings fall into three groups:
1. **Duplication that two features already show.** Screen-state plumbing, user messages, busy flags, the paged list and the preference store. Phases 27 and 28 extract these.
2. **Core code that knows about a feature.** A feature qualifier in `core:common`, feature entities in `core:database`, feature routes in `core:navigation`, and the app theme depending on `settings`. Each is either a deliberate trade-off or needs a decision before the samples become removable (ADR, Phase 30).
3. **Scope.** 14 design-system components (2 900 lines) that no screen uses, and no explicit-API discipline in `core`.

No finding is a correctness bug. The two regressions found in Phase 24 (#78, #82) were in the build and tests, not in this code.

## Findings

### Cross-cutting

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| X-1 | The busy-flag `try { set true } finally { set false }` block repeats per action | `ArticleListViewModel.refresh` and `loadMore` (2×) | Phase 28: `launchSingle(key, busy = …)` |
| X-2 | One-off user messages are re-implemented per screen: a `ShowMessage(UiText)` effect, a `SnackbarHostState` in the Entry, and `asStringAsync()` | `ArticleListUiEffect.ShowMessage` + `ArticleListEntry`, `SettingsHomeUiEffect.ShowMessage` + `SettingsHomeEntry` (2×) | Phase 28: `UserMessageController` |
| X-3 | The full-screen error/empty/loading switch is hand-written per screen | `ArticleListScreen` (`when` + private `FullScreenMessage`), `ArticleDetailScreen` (`notFound`) | Phase 28: `LoadState` + `StatefulContent` (ADR screen-state model) |
| X-4 | The app version is read from the platform twice, in two modules | `deviceInfo()` in `core:network` and `appInfo()` in `core:observability`, on both platforms (4 functions, `BUNDLE_VERSION_KEY` twice) | Phase 27: one `AppInfo` binding. `DeviceInfo` takes the version from it |
| X-5 | The iOS Documents-directory lookup is written twice | `documentDirectoryPath()` (`core:database`) and `dataStorePath()` (`core:datastore`) | Phase 27, with the typed stores: one helper. The storage modules keep their own file names |
| X-6 | Three error boundaries (`safeApiCall`, `safeDbCall`, `safeDataStoreCall`) have different shapes: what they catch (`Exception` vs `IOException`) and where the disk-full mapping lives (two `localErrorFor` functions) | `SafeDbCall.kt`, `SafeDataStoreCall.kt` | Phase 27 ("data-layer helpers"): one contract, platform catches unchanged |
| X-7 | No explicit-API discipline: everything in `core` is public unless someone remembered `internal` | e.g. `toNetworkError()`, `envelopeErrorOrNull()`, `ApiErrorCodes`, `createOkHttpEngine` are public | ADR public API surface. Phase 31 turns it on |

### `core:common`

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| C-1 | A core module names a feature: `KoinQualifiers.APP_SETTINGS_STORE` exists only for `feature:settings` | `CoreCommonModule.kt` | Phase 27: `KeyValueStore<T>` makes the qualifier unnecessary (typed binding). The qualifier moves out of core |
| C-2 | The four validation functions return `EmptyResult`, so a parsed value (age as `Int`) has to be parsed again | `Rules.kt` | Phase 29 (ADR validation) |
| C-3 | `Result` lacks combining helpers. Callers nest `flatMap`, or use `getOrElse { return … }` as an early exit | `ArticleRepositoryImpl.loadNextPage` | Phase 27: `Result` toolkit, only what callers need |
| C-4 | Packages are small and cohesive (`cache`, `coroutines`, `locale`, `result`, `validation`) | | No action. The Phase 25 placement guide records the split triggers before Phases 27–29 add `paging/` and more `validation/` |

### `core:presentation`

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| P-1 | `FormField<T>` has a value and an error only: no touched/dirty, cross-field or async state | `FormField.kt` | Phase 29 |
| P-2 | `UiText` has no plurals | `UiText.kt` | Phase 28 |
| P-3 | `ObserveEffects` uses `Dispatchers.Main.immediate` directly, not `AppDispatchers` | `ObserveEffects.kt` | Won't fix: it is UI-only code that must run on the main thread, tests drive it through Compose, and the kotlin-flows skill documents it |
| P-4 | `core:presentation` and `core:designsystem` may depend on each other either way (`CoreModules.UI`), although today neither does | `ModuleKind.kt` | Phase 25 placement guide: only presentation → designsystem (needed by `StatefulContent` and the form adapters) |

### `core:network`

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| N-1 | Paths are strings plus `parameter(...)` calls. Nothing types the URL | `ArticlesEndpoints`, `ArticleRemoteDataSourceImpl` | Phase 26 (ADR Ktor Resources) |
| N-2 | The HTTP log tag is defined twice | `HttpClientDefaults.LOG_TAG = "Network"` and `LogTags.NETWORK = "Network"` | Phase 26: use `LogTags.NETWORK` |
| N-3 | Error mapping, retries, timeouts, the envelope and certificate pins are well isolated and tested | | No action |

### `core:database`, `core:datastore`, `core:security`

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| S-1 | Feature entities and DAOs live in `core:database` (`ArticleEntity`, `ArticlePageStateEntity`, `ArticleDao`), so removing a feature edits core | `AppDatabase.kt` | ADR module boundaries (a trade-off Room imposes: one `@Database` class lists every entity) |
| S-2 | A feature needs `androidMain` and `iosMain` source sets just to build a DataStore path | `PlatformSettingsDataBindings.{android,ios}.kt` | Phase 27: an injected store factory in `core:datastore`, so a feature's store is common code only |
| S-3 | The iOS `SecureStore` calls the Keychain on the caller's dispatcher. Android switches to `io` and serializes with a `Mutex` | `SecureStoreImpl` (iOS vs Android) | Phase 32 (security baseline): the same dispatcher and locking contract on both, with a contract test |
| S-4 | The Room migration, the WAL file cleanup in tests, and corrupt-file handling in DataStore are covered | | No action |

### `core:navigation`

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| R-1 | Feature routes and their serializer registration live in core | `route/ArticlesRoute.kt`, `route/SettingsRoute.kt`, `RouteSerializers.kt` | ADR module boundaries (cross-feature navigation without feature → feature dependencies) |
| R-2 | Double-tap protection, refused routes and deep links are solid and tested | | No action |

### `core:observability`

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| O-1 | `Analytics` and `CrashReporter` default to log-only implementations, by design (vendor-free template) | | No action |
| O-2 | No log tag for background work yet | `LogTags` | Phase 34 adds `LogTags.BACKGROUND` |

### `core:designsystem`

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| D-1 | 14 components (2 900 lines) that no screen uses and that are business-specific: `ReceiptSummary`, `CouponTicket`, `ChatBubble`, `CalendarStrip`, `StatCard`, `UsageBar`, `Timeline`, `Countdown`, `RatingBar`, `QuantityStepper`, `ColorSwatchPicker`, `FileAttachment`, `SwipeRevealRow`, `AvatarGroup` | `grep` over `feature/` and `composeApp/` finds no use | ADR design-system scope. Phase 30 moves them to the spec's catalog |

### Features and the app shell

| ID | Finding | Evidence | Goes to |
| --- | --- | --- | --- |
| F-1 | The offline-first paging orchestration (page state, single-flight refresh, TTL, append) is written once, in `articles`. The next paged feature would copy it | `ArticleRepositoryImpl` | Phase 27: `OfflineFirstPager` |
| F-2 | The end-of-list trigger and the load-more footer are private to the articles screen | `LoadMoreWhenNearTheEnd`, the `loading-more` item | Phase 28: `PagedLazyColumn` |
| F-3 | **The app shell depends on a sample:** `App` observes `feature:settings` (`AppearanceViewModel`, `ThemePreference.toThemeMode()`) to pick the theme, and draws nothing until the settings load (`?: return`). Removing `settings` breaks the shell | `App.kt`, `AppearanceViewModel.kt` | ADR sample features → Phase 30: the shell reads the theme through a small interface in core with a "follow the system" default, and `settings` provides it |
| F-4 | `openDeepLink` reaches Koin through `KoinPlatform.getKoin()`, a service locator | `DeepLinks.kt` | Won't fix: it is the entry point the Activity and Swift call, outside any Koin-built object. Documented there |
| F-5 | Some use cases are one-line pass-throughs (`ObserveArticleUseCase`, `SetDynamicColorUseCase`) | | No action: the plain-classes ADR keeps them, so presentation depends on domain only |
| F-6 | Feature shape is consistent: Contract/Entry/Screen/ViewModel, `internal` data sources, fakes in `testing`, previews per state | | No action |

## What the decisions are

Phase 25 writes one ADR per open structural question. Each one starts as `Proposed`, and the owner accepts or rejects it:

| ADR | Question | Findings |
| --- | --- | --- |
| 0010 | Use-case contract (owner decided 2026-12-09: plain classes) | F-5 |
| 0011 | Screen-state model | X-1, X-3 |
| 0012 | Validation architecture | C-2, P-1 |
| 0013 | Sample features | F-3 |
| 0014 | Design-system scope | D-1 |
| 0015 | Module boundaries | S-1, R-1, C-1 |
| 0016 | Type-safe requests with Ktor Resources | N-1 |
| 0017 | Background work | O-2 |
| 0018 | Public API surface | X-7 |
