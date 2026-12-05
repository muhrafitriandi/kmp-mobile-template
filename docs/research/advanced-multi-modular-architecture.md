# Study: AdvancedMultiModularArchitecture

Notes from reading every source file of [muhrafitriandi/AdvancedMultiModularArchitecture](https://github.com/muhrafitriandi/AdvancedMultiModularArchitecture) (`main`, December 2026): about 170 files across `app`, `buildSrc`, `core:{data,datastore,designsystem,model,navigation,utils}`, `features:{auth,home}`, `detekt/` and `.editorconfig`. It is an Android-only app (Hilt, Retrofit + Gson, OkHttp, Proto DataStore, Navigation 3, Compose). The decisions that came out of this study are in [ADR 0004](../adr/0004-patterns-adopted-from-advanced-multi-modular-architecture.md).

Verdicts: **Adopt** (as is, in KMP form) · **Improve** (the idea, done better) · **Reject** (with the reason).

## Project shape

| Module | Contents |
| --- | --- |
| `app` | `MainApplication` (preloads DataStore managers), `MainActivity`, `MainNavigation` (NavDisplay), a settings screen, theme with Android 12 dynamic color, per-flavor `NetworkConfigure` + `app_name` |
| `core:model` | `BaseResponse<T>`, `ErrorResponse`, `TokenResponse`, `HttpStatusCode`, the `ErrorException` hierarchy, `DeviceModel`, `LoginNav` |
| `core:data` | `NetworkDataSource.safeApiCall`, OkHttp/Retrofit factories, interceptors (headers, token, logging, Chucker), header rules/providers, retry policy, circuit breaker, connectivity observer, SSL pinning, dispatcher module |
| `core:datastore` | `BaseDataStore`, `BaseProtoSerializer`, `BaseDataStoreManager` (StateFlow cache), preload registry, `BaseDataStoreRepository`, generic Get/Set use cases, `AppSettings` and `Token` stores |
| `core:designsystem` | form validation (`FieldKey`, `FieldState`, `FieldValidator`, registry, validators, `UiText`), renderer (`RendererUI`, `RendererMode`, `RendererState`), `scopedViewModel` |
| `core:navigation` | `NavRoute`, `NavEvent`, `NavDispatcher`, `NavRegistry.safeEntry`, global `NavStateHolder`, per-feature destination sealed classes |
| `core:utils` | dispatcher qualifier, use-case base interfaces, `UIState<T>` + ~30 extensions, list/number helpers, `ApiRoutes`, `QueryParams`, `BaseUrlType` |
| `features:auth` | login (full stack: API client, request/response, mapper, remote source, repository, use case, ViewModel, MVI contract, error-code mapper) and register (presentation only) |
| `buildSrc` | `MainGradlePlugin` (Android config, Spotless, Detekt, Dokka, Protobuf, versions plugin), flavors dev/qa/prod with `env.properties` + env vars and typed key suffixes, build types, signing from env, dependency provider functions |

## Network

| Finding | Verdict | In the template |
| --- | --- | --- |
| Every endpoint returns `BaseResponse<T>` (`payload`, `success`, `timeStamp`, `token`, `correlationId`, `errors{code, details[{message,type}]}`), and `BaseResponseMapper` unwraps it in one place, parsing the error body too | **Adopt + improve** | `kmp-network` [Envelope](../../.claude/skills/kmp-network/SKILL.md#envelope-baseresponset): `@Serializable` with defaults, unwrapped only in `safeApiCall`, errors become `DataError.Api` instead of exceptions, `correlationId` logged |
| Error body that isn't an envelope falls back to the HTTP status | **Adopt** | `envelopeErrorOrNull()` → `Int.toNetworkError()` |
| `ErrorException` subclasses per status, `HttpStatusCode.toErrorException()` | **Improve** | typed `DataError.Network`; Ktor's `HttpStatusCode` |
| `isSystemFailure()` decides what to retry and what trips the breaker | **Improve** | `HttpRequestRetry` retries only 5xx/I/O, only idempotent methods |
| `RetryPolicy` with exponential backoff | **Improve** | Ktor `HttpRequestRetry.exponentialDelay` (it retried POST too) |
| `SimpleCircuitBreaker` (closed/open/half-open, backoff) | **Reject** | server-side pattern; `getMetrics()` reads state outside the lock; `System.currentTimeMillis` is JVM-only |
| Connectivity pre-check before every request | **Reject** | `currentStatus` starts as `null`, so the first request after launch fails with "no internet" until the callback fires |
| `ConnectivityObserver` (`callbackFlow`, validated capability) | **Adopt** | `kmp-network` [Connectivity](../../.claude/skills/kmp-network/SKILL.md#connectivity), for UI/sync only; the reference also leaks a `CoroutineScope` in `init` |
| `RetrofitServiceFactory` caches one Retrofit per base URL; `BaseUrlType` enum | **Improve** | one `HttpClient` per host, `@Named` |
| `ApiRoutes` / `QueryParams` global objects in `core:utils` | **Improve** | per-feature `internal object <Feature>Endpoints` |
| Typed headers: `HeaderRule<T>` with a converter, `BaseHeaderProviders` forcing every header at compile time, interceptor skipping empty values | **Improve** | `CommonHeaders` client plugin + one `HeaderProvider` per header, collected with Koin `getAll` |
| Headers: Accept, Content-Type, Authorization, Client-ID, Accept-Language (with `en`→`en-US` mapping), Request-Time, Device-Info (JSON) | **Adopt** most | Authorization stays with Ktor `Auth`; device info from platform actuals (the reference hard-codes a Samsung model); `X-Request-Id` added |
| OkHttp: 30 s timeouts, no redirects, request limits | **Adopt** | `HttpTimeout`, `followRedirects = false` |
| Logging BODY in debug, NONE in release, redact Authorization/Client-ID | **Adopt** | log level per environment, `sanitizeHeader` |
| Chucker with gzip body decoder | **Reject** for now | Android-only; possible later in the OkHttp engine config via ADR |
| `TokenRefreshInterceptor` saves the envelope `token` asynchronously and retries a 401 once without refreshing | **Improve** | Ktor `Auth.refreshTokens` (single-flight) + optional `EnvelopeTokenCapture` plugin writing to `SecureStore` |
| Certificate pinning per flavor; fingerprint JSON in assets | **Adopt** (optional) | engine-level pinners, pins from BuildKonfig, backup pin mandatory |
| Debug builds trust every certificate and hostname | **Reject** | security hole; listed in "never do this" |
| A shared `Mutex` provided as a Hilt singleton | **Reject** | each class owns its own lock |

## Data, domain and storage

| Finding | Verdict | In the template |
| --- | --- | --- |
| `LoginRemoteDataSource` + `…Impl`, `LoginRepository` + `…Impl` | **Adopt** | `…Impl` for every implementation (ADR 0003) |
| `LoginRequest` / `LoginResponse`, domain `LoginParam` | **Adopt** | `<Action>Request`, `<Name>Response`, `<Name>Dto`, `<Action>Params` |
| `Login` domain model with every field nullable | **Improve** | domain models are non-null and typed; nullability is handled in mappers |
| Repository returns `Flow<Login>` for a one-shot call | **Improve** | one-shot commands are `suspend` + `Result` |
| Use-case base interfaces (`NoParamsUseCase`, …) with `invoke = execute` | **Reject** | `operator fun invoke` directly |
| Proto DataStore with `BaseProtoSerializer` (corruption → `CorruptionException`) | **Improve** | typed DataStore with a JSON serializer (protobuf-javalite isn't KMP) |
| `BaseDataStoreManager`: in-memory `StateFlow` cache, preload registry at app start | **Improve** | `stateIn(appScope, Eagerly)` in the store; no registry |
| `AppSettingsUi` model inside the datastore module | **Reject** | stored class (`…Preferences`) + domain model, like DTO/entity |
| Tokens in DataStore | **Reject** | `SecureStore` |
| Generic `Get/SetFieldDataStoreUseCase` created inside a ViewModel | **Reject** | normal use cases, injected |
| Dispatcher qualifier annotations | **Reject** | `AppDispatchers` |

## Presentation and navigation

| Finding | Verdict | In the template |
| --- | --- | --- |
| MVI: `UiState` + sealed `Event` + sealed `Effect`, effects via `MutableSharedFlow` | **Keep ours** | `MviViewModel` uses a `Channel`; a `SharedFlow` without replay drops effects while no one collects |
| `OnFieldChanged(field: LoginField, value)` single event | **Adopt** | `FieldChanged(field, value)` (`kmp-form-validation`) |
| `FieldState(value, error: UiText?)`, `isFormValid` derived | **Adopt** | `FormField<T>` in `core:presentation` |
| Validators returning `UiText` from a registry `Map<FieldKey, List<BaseValidator<Any>>>` with unchecked casts | **Improve** | typed rules in domain returning `Result`, mapped to `UiText` in presentation |
| `enabled = false` while typing, `true` on submit (login); `true` from the first keystroke (register) | **Improve** | one rule for every form, `showErrors`: off until the first submit, then live. In the reference login, typing after a failed submit clears the error instead of re-validating |
| `LoginErrorCodeMapper`: backend code → field error | **Adopt** | backend `VALIDATION_ERROR` → field error |
| `UiText` (Dynamic / Resource with args) | **Adopt** | Compose-resources based, in `core:presentation` |
| Generic `UIState<T>` + 30 extensions, `startProcessLift`, `catchException` | **Reject** | single screen state; ViewModels never catch exceptions. `flatMap`, `fold`, `getOrNull` were borrowed for `Result` |
| `RendererUI` with `RendererMode` (popup / fullscreen), loading combined from several states | **Improve** | `AppLoadingOverlay(mode)` + derived `UiState` flags; drawn in-layout, not as a `Dialog` |
| `scopedViewModel(Entry \| Activity)` | **Improve** | per-entry default; flow-scoped store preferred over an activity-scoped ViewModel |
| `NavRoute : NavKey`, sealed destinations per feature in `core:navigation` | **Adopt + improve** (owner decision, Phase 3) | every route implements `NavRoute` and lives in `core:navigation`, one `@Serializable` sealed group per feature registered with `subclassesOfSealed` |
| Feature entries as `EntryProviderScope<NavRoute>.authEntries(dispatcher)` extension functions | **Adopt** (Phase 3) | `<feature>Entries(navigator)`, called from `App()`; replaced the Koin-collected `EntryInstaller` |
| `NavEvent` + `NavDispatcher` | **Keep ours** | `Navigator` interface does the same |
| `NavRegistry.safeEntry` (refuse and log unregistered destinations) | **Adopt + improve** (Phase 3) | `goTo` refuses routes without an entry, asked of the `entryProvider` itself: no global registry |
| Back at the root just logs | **Adopt** | `goBack()` returns `false` at the root |
| `NavStateHolder` global `object` back stack, root hard-coded | **Reject** | not restored after process death, not testable |
| `LoginNav` (user data) passed in a route | **Reject** | keys carry IDs only |
| Dynamic color on Android 12+, dark-mode toggle in settings | **Adopt** | `AppTheme(themeMode, dynamicColor)` |
| Strings `<feature>_validation_<field>_<rule>` | **Adopt** | extended naming rule for all strings |

## Build and quality

| Finding | Verdict | In the template |
| --- | --- | --- |
| Flavors dev/qa/prod; `env.properties` + env vars (env var wins); prefix per flavor | **Adopt** | BuildKonfig flavors, one `buildkonfig.flavor` property for both platforms |
| Typed keys by suffix (`_BOOL`, `_INT`, `_FLOAT`, `_STR`) plus type guessing from the value; every key goes to the one app module | **Improve** | mandatory `_STRING`/`_BOOLEAN`/`_INT`/`_LONG` suffix, no guessing; keys scoped per module (`<ENV>_<MODULE>_<NAME>_<TYPE>`, global `<MODULE>_<NAME>_<TYPE>`); blank, unparsable, inconsistent or unknown keys fail the build |
| `println` of every generated field (including values) | **Reject** | would print secrets into CI logs |
| Per-flavor app id / version suffix / app name | **Adopt** | `:androidApp` from `buildkonfig.flavor`; iOS xcconfig |
| Release signing from env, minify + proguard, consumer rules | **Adopt** | `kmp-build-logic` [Android release build](../../.claude/skills/kmp-build-logic/SKILL.md#android-release-build) |
| `buildSrc` with sealed `BuildTypes`/`ProductFlavors`/`SigningConfigs` | **Improve** | `build-logic` included build; typed models (`AppBuildType`, `AppEnvironment`) in `convention/model` |
| `implementationNetwork()`-style dependency group functions | **Improve** | version-catalog bundles (`libs.bundles.ktor.common`): same one-liner, no code |
| `implementationAuthModule()` hiding `project(...)` deps | **Reject** | project deps stay visible in each module build file (dependency-rule check reads them) |
| One `MainGradlePlugin` applied to every module | **Reject** | layered base plugins + opt-in capability plugins: a module only gets what it uses |
| Spotless (ktlint, prettier for JSON/MD/YAML) + `.editorconfig` | **Adopt** `.editorconfig` rules | ktlint via convention plugin |
| `spotlessApply` and `detekt` wired into `preBuild` | **Reject** | rewrites sources during builds, breaks the configuration cache; use `check` + Lefthook |
| Detekt: `buildUponDefaultConfig`, baseline, HTML reports, `detektAll` | **Adopt** | Phase 7 |
| Dokka: public API only, suppress `.internal`, GitHub source links | **Adopt** | Phase 11 |
| ben-manes versions plugin | **Reject** | Renovate |
| `repositoriesMode FAIL_ON_PROJECT_REPOS`, `google()` content filter | **Adopt** | `kmp-build-logic` [Repositories and settings](../../.claude/skills/kmp-build-logic/SKILL.md#repositories-and-settings) |

## Smaller observations

- `register` is wired in navigation but its ViewModel never calls an API, and `features:home` is an empty module. Not relevant to the template.
- `LoginApiClient.register` posts to the forgot-password route. Centralized route constants didn't prevent the mix-up; per-feature endpoint objects next to the data source make it easier to spot.
- The reference keeps a hard-coded `"test-client-id"` in `DefaultHeaderProviders`. In the template, the client id comes from BuildKonfig per environment.
