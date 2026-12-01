# Architecture

An overview of the **target** architecture of the KMP mobile template, for people. Most of it isn't built yet; see [ROADMAP.md](ROADMAP.md) for progress. The rules are kept in the skills, and this document links to them instead of restating them:

| Topic | Source of truth |
| --- | --- |
| Approved stack, golden rules, feature checklist | `.claude/skills/kmp-mobile-app-template` |
| Layer rules | `.claude/skills/kmp-clean-architecture` |
| Modules and allowed dependencies | `.claude/skills/kmp-module-structure` |
| Build setup | `.claude/skills/kmp-build-logic` |
| Decisions and their reasons | [`docs/adr/`](adr/README.md) |
| Research behind adopted patterns | [`docs/research/`](research/advanced-multi-modular-architecture.md) |

## Goals

- **Reusable**: you start a new app by renaming the package and removing the reference feature.
- **Scalable**: features are isolated Gradle modules, so the build and the team scale with features, not with the size of the codebase.
- **Maintainable**: one way to do each thing, enforced by convention plugins, a dependency-rule check, Konsist and tests.
- **Multiplatform by default**: Android and iOS share UI, logic and tests. Platform code is limited to small `actual`s behind `commonMain` interfaces.

## Platforms

| Platform | Entry point | Hosts |
| --- | --- | --- |
| Android | `:androidApp`: `Application` + `MainActivity` | `App()` from `:composeApp` |
| iOS | `iosApp` (Xcode): `iOSApp` + `ContentView` | `MainViewController()` from the `ComposeApp` framework |

The UI is Compose Multiplatform on both platforms.

## Module overview

```text
:androidApp ──▶ :composeApp ──▶ feature:*:{presentation,data,domain}
                               └─▶ core:*
iosApp (Xcode) ──▶ ComposeApp.framework (:composeApp)

feature:<name>:presentation ──▶ feature:<name>:domain ◀── feature:<name>:data
          │                              │                        │
          ▼                              ▼                        ▼
 core:presentation, designsystem,    core:common          core:network, database,
 navigation, common                                       datastore, security, common
```

```mermaid
graph TD
    androidApp[":androidApp"] --> composeApp[":composeApp"]
    iosApp["iosApp (Xcode)"] -.framework.-> composeApp

    composeApp --> fp["feature:x:presentation"]
    composeApp --> fd["feature:x:data"]
    composeApp --> fdo["feature:x:domain"]

    fp --> fdo
    fd --> fdo

    fp --> cpres["core:presentation"]
    fp --> cds["core:designsystem"]
    fp --> cnav["core:navigation"]

    fd --> cnet["core:network"]
    fd --> cdb["core:database"]
    fd --> cdst["core:datastore"]
    fd --> csec["core:security"]

    fdo --> ccommon["core:common"]
    cpres --> ccommon
    cnet --> ccommon
    cdb --> ccommon
```

The full module list and the allowed-dependency matrix are in `kmp-module-structure`. In short:
- **Features never depend on each other.** They talk through the routes in `core:navigation` and through shared `domain:*` modules.
- **`:composeApp` is the composition root.** It is the only module that sees every feature, and it wires them together through Koin and Navigation 3.
- **`:androidApp` is a thin shell.** AGP 9 forbids applying `com.android.application` inside a KMP module ([ADR 0001](adr/0001-feature-layered-modularization.md)).

## Layers inside a feature

```text
UI ──event──▶ ViewModel ──▶ UseCase ──▶ Repository (interface, domain)
 ▲                                          │ implemented in data
 └──state◀── ViewModel ◀── Flow ◀── Room (source of truth) ◀── refresh ◀── Ktor
```

- **Presentation** (MVI): `UiState` / `UiEvent` / `UiEffect`, a ViewModel built on `MviViewModel`, a stateful `Entry` and a stateless `Screen`.
- **Domain**: pure Kotlin models, repository interfaces, use cases and typed errors.
- **Data**: offline-first repositories over data sources. Room is the single source of truth, the network only fills it, and data source implementations turn exceptions into `DataError` (`safeApiCall`, `safeDbCall`).

Details: `kmp-clean-architecture`, `kmp-presentation-mvi`, `kmp-data-layer`, `kmp-network`, `kmp-error-handling`.

## Cross-cutting concerns

| Concern | Approach | Skill |
| --- | --- | --- |
| Dependency injection | Koin annotations + compiler plugin; graph checked at build time in `:composeApp` | `kmp-di-koin` |
| Navigation | Navigation 3 with an app-owned back stack, `NavRoute` routes in `core:navigation`, `Navigator`, per-feature `<feature>Entries` | `kmp-navigation` |
| Errors | `Result<D, E : Error>` (`Success`/`Failure`), `DataError` (`Network`/`Api`/`Local`), per-feature sealed errors, mapped to `UiText`; data sources are the only exception boundary | `kmp-error-handling` |
| Backend contract | `BaseResponse<T>` envelope unwrapped once in `safeApiCall`; common headers from `HeaderProvider`s; timeouts, safe retries, log redaction; optional certificate pinning | `kmp-network` |
| Environments | dev / qa / prod selected by one `buildkonfig.flavor` property; module-scoped, typed, validated keys from env vars or the local git-ignored `env.properties` | `kmp-build-logic` |
| Forms | typed validation rules in domain, `FormField` + `UiText` in presentation, validate on first submit then live | `kmp-form-validation` |
| Settings | typed DataStore (JSON) with a `StateFlow` cache; theme mode feeds `AppTheme` | `kmp-data-layer` |
| Threading and time | injected `AppDispatchers` and `Clock`, never globals | `kotlin-coroutines` |
| Secrets | `SecureStore` (Keychain/Keystore); nothing in code or build config | `kmp-data-layer` |
| Logging | Kermit behind `core:observability` | `kmp-mobile-app-template` |
| Testing | `commonTest` first; JVM host + iOS simulator; device for UI and Room | `kmp-*-testing` |

## Target repository layout

```text
.
├── androidApp/                 Android shell
├── composeApp/                 shared app (KMP library)
├── iosApp/                     Xcode project
├── core/<name>/                core modules
├── feature/<name>/{domain,data,presentation,testing}/
├── build-logic/convention/     convention plugins
├── gradle/libs.versions.toml   version catalog
├── docs/                       ARCHITECTURE, ROADMAP, adr/, research/
├── env.properties              local build config, git-ignored (module-scoped keys, see kmp-build-logic)
└── .claude/skills/             agent skills (see .claude/skills/README.md)
```

## Changing the architecture

Any change to a rule in this document or in the owner skills needs an ADR in `docs/adr/`. Update the owner skill and this overview in the same change.
