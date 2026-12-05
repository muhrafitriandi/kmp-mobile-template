# 0004. Patterns adopted from the AdvancedMultiModularArchitecture project

- Status: Proposed
- Date: 2026-12-01

## Context and problem statement

The project owner's Android-only project [AdvancedMultiModularArchitecture](https://github.com/muhrafitriandi/AdvancedMultiModularArchitecture) (Hilt, Retrofit, Proto DataStore, buildSrc) contains production patterns this template didn't cover: a backend response envelope, typed request headers, per-environment build config, typed settings storage, form validation and a loading overlay. The question was which of them to bring into a Kotlin Multiplatform template, and in what form. The full study is in [`docs/research/advanced-multi-modular-architecture.md`](../research/advanced-multi-modular-architecture.md).

## Decision

Adopted, adapted to KMP:

| Pattern | Form in this template | Owner skill |
| --- | --- | --- |
| `BaseResponse<T>` envelope | `@Serializable` in `core:network`, unwrapped once in `safeApiCall`; backend errors become `DataError.Api(code, message, field, correlationId)` | `kmp-network`, `kmp-error-handling` |
| Typed header providers | Ktor client plugin `CommonHeaders` + `HeaderProvider` multibinding (`getAll`); language, client id, request id, device info | `kmp-network` |
| Timeouts, retry, log redaction | Ktor `HttpTimeout`; `HttpRequestRetry` only for idempotent methods and system failures; log level per environment + `sanitizeHeader` | `kmp-network` |
| Connectivity observer | `ConnectivityObserver` (Android ConnectivityManager / iOS `nw_path_monitor`) for UI and sync triggers only | `kmp-network` |
| Certificate pinning per environment | optional; engine-level pinners, pins from BuildKonfig, backup pin mandatory | `kmp-network` |
| Envelope token rotation | optional client plugin; tokens go to `SecureStore`, not DataStore | `kmp-network` |
| Typed settings storage (Proto DataStore) | typed DataStore with kotlinx.serialization JSON (`datastore-core-okio`), corruption → defaults, `StateFlow` cache. **Replaces Preferences DataStore** in the approved stack | `kmp-data-layer` |
| Form validation + `UiText` | typed rules in domain, `FormField` + `UiText` in `core:presentation`, validate on first submit then live, backend field errors | `kmp-form-validation`, `kmp-presentation-mvi` |
| Renderer loading overlay | `AppLoadingOverlay(mode)` in the design system, driven by `UiState` | `kmp-compose-components`, `kmp-presentation-mvi` |
| Dynamic color + dark mode setting | `AppTheme(themeMode, dynamicColor)` with an `expect` dynamic scheme | `kmp-compose-components` |
| Safe navigation | `entryProvider` fallback for unknown keys; `goBack` no-op at the root | `kmp-navigation` |
| Request/response naming | `<Action>Request`, `<Name>Response`, `<Name>Dto`, `<Action>Params` | `kmp-data-layer`, `kmp-mobile-app-template` |
| Flavors + `env.properties` | environments dev/qa/prod via BuildKonfig flavors; env var > `env.properties`; keys scoped per module, mandatory type suffixes, strict validation | `kmp-build-logic` |
| Signing from env, R8, repo settings, `.editorconfig`, Detekt baseline | as in the reference, run through `check`, not `preBuild` | `kmp-build-logic` |
| String naming `<feature>_validation_<field>_<rule>` | extended to all string resources | `kmp-compose-components` |

Rejected:

| Pattern | Why |
| --- | --- |
| Exception hierarchy (`ErrorException` …) as the error model | Typed `DataError` is exhaustive and keeps throwables out of state. |
| Client-side circuit breaker | A server-side resilience pattern; capped retries are enough on a client. The reference version also has a data race and uses JVM-only time. |
| Gating requests on connectivity | Connectivity status lags and lies (captive portals); the first request failed while the status was still unknown. |
| Trust-all certificates in debug | A security hole that tends to leak into release; use real certificates or a debug network config. |
| Generic `UIState<T>` (Idle/Loading/Success/Error with `Throwable`) | One MVI `UiState` per screen with typed errors is clearer and testable. |
| Use-case base interfaces, generic Get/Set DataStore use cases | `operator fun invoke` is already uniform; hand-built use cases bypass DI. |
| Global `NavStateHolder`, domain models in route keys | Not saved across process death, not testable, couples navigation to models. |
| `core:utils` list/number helpers, `startProcessLift` | Duplicate the stdlib; catching every exception in presentation breaks the error rules. |
| Chucker, ben-manes versions plugin, buildSrc, `spotlessApply`/`detekt` on `preBuild` | Android-only, redundant with Renovate, slower than an included build, or break the configuration cache. |
| Dispatcher qualifiers (`@Dispatcher(IO)`) | `AppDispatchers` needs one injection and no qualifiers. |

## Consequences

- Good: the template now covers the backend contract, headers, environments, settings, forms and loading the way the owner's production project does, on both platforms.
- Good: every adopted pattern has exactly one owner skill. `kmp-network` and `kmp-form-validation` are new.
- Bad: the envelope is now an assumption. A project whose backend has no envelope deletes `core:network/envelope` and uses `safeRawApiCall`.
- Bad: typed DataStore replaces Preferences DataStore; any later need for loose keys needs a new ADR.
- Library APIs in the new sections (Ktor plugins, Darwin pinner, `OkioStorage`, BuildKonfig flavors) must be verified when Phases 1 and 4 implement them.


## Addendum (2026-12-02): running an environment

The single `buildkonfig.flavor` switch stays: the AGP KMP library plugin is single-variant, so Android `productFlavors` could never reach the library modules and would only add a second switch that can drift. The owner approved better tooling around the switch instead:

- Android Studio: shared Gradle run configurations in `.run/` (`androidApp DEV|QA|PROD`) run `:androidApp:runDebug -Pbuildkonfig.flavor=<env>` (build, install, launch).
- iOS: Xcode configurations `Debug-<Env>` / `Release-<Env>` and shared schemes `KMPlate Dev|QA|Prod`. Each configuration's base file is `iosApp/Configuration/<Env>.xcconfig`, generated from `AppEnvironment` by `generateIosEnvironmentConfigs` and drift-checked in `check`. The build phase passes `-Pbuildkonfig.flavor=$(KMPLATE_ENVIRONMENT)` to Gradle, so bundle id, display name and BuildKonfig match the Android app of the same environment.
- `AppEnvironment` remains the only definition of the environments; how-to in `kmp-build-logic` [Environments](../../.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod).