# 0004. Network, configuration, storage and UI patterns

- Status: Accepted; the environment parts are amended by [ADR 0024](0024-environment-values-at-runtime.md) (BuildKonfig and the `.run/` configurations are gone)
- Date: 2026-12-01

## Context and problem statement

A production app needs more than layers and modules: a backend contract (response envelope, error codes), typed request headers, per-environment build configuration, typed settings storage, form validation and a blocking loading overlay. Patterns for these are common in Android-only codebases (Hilt, Retrofit, Proto DataStore, buildSrc), but several don't run on iOS or have known flaws. The question was which patterns this project adopts, and in what Kotlin Multiplatform form.

## Decision

Adopted, in KMP form:

| Pattern | Form here | Owner skill |
| --- | --- | --- |
| `BaseResponse<T>` envelope | `@Serializable` in `core:network`, unwrapped once in `safeApiCall`; backend errors become `DataError.Api(code, message, fieldErrors, correlationId)` (a list since KMP-2908) | `kmp-network`, `kmp-error-handling` |
| Typed header providers | Ktor client plugin `CommonHeaders` + `HeaderProvider` multibinding (`getAll`); language, client id, request id, device info | `kmp-network` |
| Timeouts, retry, log redaction | Ktor `HttpTimeout`; `HttpRequestRetry` only for idempotent methods and system failures; log level per environment + `sanitizeHeader` | `kmp-network` |
| Connectivity observer | `ConnectivityObserver` (Android `ConnectivityManager` / iOS `nw_path_monitor`) for UI and sync triggers only | `kmp-network` |
| Certificate pinning per environment | optional; engine-level pinners, pins from BuildKonfig, backup pin mandatory | `kmp-network` |
| Envelope token rotation | optional client plugin; tokens go to `SecureStore`, not DataStore | `kmp-network` |
| Typed settings storage | typed DataStore with kotlinx.serialization JSON (`datastore-core-okio`), corruption → defaults, `StateFlow` cache. **Replaces Preferences DataStore**; Proto DataStore is out because protobuf-javalite doesn't run on iOS | `kmp-data-layer` |
| Form validation + `UiText` | typed rules in domain, `FormField` + `UiText` in `core:presentation`, validate on first submit then live, backend field errors | `kmp-form-validation`, `kmp-presentation-mvi` |
| Blocking loading overlay | `LoadingOverlay(mode)` in the design system, driven by `UiState` | `kmp-compose-components`, `kmp-presentation-mvi` |
| Dynamic color + dark mode setting | `AppTheme(themeMode, dynamicColor)` with an `expect` dynamic scheme | `kmp-compose-components` |
| Safe navigation | the `entryProvider` refuses routes without an entry; `goBack` is a no-op at the root | `kmp-navigation` |
| Request/response naming | `<Action>Request`, `<Name>Response`, `<Name>Dto`, `<Action>Params` | `kmp-data-layer`, `kmp-project-conventions` |
| Environments + `env.properties` | dev/qa/prod through one BuildKonfig flavor property; env var > `env.properties`; keys scoped per module, mandatory type suffixes, strict validation | `kmp-build-logic` |
| Signing from env, R8, repository settings, `.editorconfig`, Detekt baseline | run through `check`, not `preBuild` | `kmp-build-logic` |
| String naming `<feature>_validation_<field>_<rule>` | extended to all string resources | `kmp-compose-components` |

Considered and rejected:

| Pattern | Why |
| --- | --- |
| An exception hierarchy as the error model | Typed `DataError` is exhaustive and keeps throwables out of state. |
| Client-side circuit breaker | A server-side resilience pattern; capped retries are enough on a client, and a shared breaker adds a race-prone global. |
| Gating requests on connectivity | Connectivity status lags and lies (captive portals, a status still unknown at startup); let the request fail and map the exception. |
| Trust-all certificates in debug | A security hole that tends to leak into release; use real certificates or a debug network config. |
| Generic `UIState<T>` (Idle/Loading/Success/Error with `Throwable`) | One MVI `UiState` per screen with typed errors is clearer and testable. |
| Use-case base interfaces, generic Get/Set storage use cases | `operator fun invoke` is already uniform; hand-built use cases bypass DI. |
| A global navigation state holder, domain models in route keys | Not saved across process death, not testable, couples navigation to models. |
| `utils` modules with list/number helpers, presentation code that catches every exception | Duplicate the stdlib; catching in presentation breaks the error rules. |
| Chucker, the ben-manes versions plugin, buildSrc, formatting/Detekt on `preBuild` | Android-only, redundant with Renovate, slower than an included build, or break the configuration cache. |
| Dispatcher qualifiers (`@Dispatcher(IO)`) | `AppDispatchers` needs one injection and no qualifiers. |

## Consequences

- Good: the backend contract, headers, environments, settings, forms and loading work the same way on both platforms.
- Good: every adopted pattern has exactly one owner skill.
- Bad: the envelope is an assumption. A project whose backend has no envelope deletes `core:network/envelope` and uses `safeRawApiCall` everywhere.
- Bad: typed DataStore replaces Preferences DataStore; a later need for loose keys needs a new ADR.

## Addendum (2026-12-02): running an environment

> **Amended by [ADR 0024](0024-environment-values-at-runtime.md) (2026-12-19):** the values reach the shared modules at runtime, so Android product flavors in `:androidApp` become the environment switch for Android, and BuildKonfig goes.

The single `buildkonfig.flavor` switch stays: the AGP KMP library plugin is single-variant, so Android `productFlavors` could never reach the library modules and would only add a second switch that can drift. Instead, the tooling around the switch makes each environment easy to run:

- Android Studio: shared Gradle run configurations in `.run/` (`androidApp DEV|QA|PROD`) run `:androidApp:runDebug -Pbuildkonfig.flavor=<env>` (build, install, launch).
- iOS: Xcode configurations `Debug-<Env>` / `Release-<Env>` and shared schemes `KMPlate Dev|QA|Prod`. Each configuration's base file is `iosApp/Configuration/<Env>.xcconfig`, generated from `AppEnvironment` by `generateIosEnvironmentConfigs` and drift-checked in `check`. The build phase passes `-Pbuildkonfig.flavor=$(KMPLATE_ENVIRONMENT)` to Gradle, so bundle id, display name and BuildKonfig match the Android app of the same environment.
- `AppEnvironment` remains the only definition of the environments; how-to in `kmp-build-logic` [Environments](../../.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod).
