# Architecture Decision Records

Decisions that shape this project, written in the [MADR](https://adr.github.io/madr/) format.

| # | Title | Status |
| --- | --- | --- |
| [0001](0001-feature-layered-modularization.md) | Feature-layered modularization with `:composeApp` + `:androidApp` | Accepted |
| [0002](0002-single-source-of-truth-for-stack-and-conventions.md) | Single source of truth for stack and conventions | Accepted |
| [0003](0003-result-type-and-implementation-naming.md) | `Result` type and `…Impl` implementation naming | Accepted |
| [0004](0004-network-config-and-storage-patterns.md) | Network, configuration, storage and UI patterns | Accepted (environments: amended by 0024) |
| [0005](0005-koin-annotations-including-networking.md) | Koin annotations stay, including for networking | Accepted |
| [0006](0006-android-only-libraries-in-the-android-shell.md) | Android-only libraries in the Android shell | Accepted |
| [0007](0007-android-test-libraries-in-test-code.md) | Android-only test libraries in test code | Proposed |
| [0008](0008-flaky-tests-retry-on-ci-and-quarantine.md) | Flaky tests: one retry on CI, quarantine with an issue | Proposed |
| [0009](0009-koin-compiler-plugin-on-an-unverified-kotlin-patch.md) | Koin compiler plugin on an unverified Kotlin patch release | Proposed |
| [0010](0010-use-cases-are-plain-classes.md) | Use cases are plain classes | Accepted |
| [0011](0011-screen-state-load-state-plus-flags.md) | Screen state: `LoadState` for the main content, flags for secondary work | Accepted |
| [0012](0012-validation-architecture.md) | Validation architecture: typed rules, a form schema, pure reducers | Accepted |
| [0013](0013-sample-features.md) | Sample features: references in the app, removable in one step | Accepted (3, last bullet: see 0023) |
| [0014](0014-design-system-scope.md) | Design-system scope: a foundation kit, and a compiled optional catalog | Superseded by 0019 |
| [0015](0015-module-boundaries.md) | Module boundaries: three trade-offs kept, each fenced in | Accepted |
| [0016](0016-type-safe-requests-with-ktor-resources.md) | Type-safe requests with Ktor Resources | Accepted |
| [0017](0017-background-work.md) | Background work: `core:background` with WorkManager and BGTaskScheduler | Accepted |
| [0018](0018-public-api-surface.md) | Public API surface: documented API in core, `internal` by default in features | Accepted (amended 2026-12-13) |
| [0019](0019-one-design-system-module.md) | One design-system module: every shared component in `core:designsystem` | Accepted |
| [0020](0020-no-remote-build-cache.md) | No remote Gradle build cache: the CI cache is not the bottleneck | Proposed |
| [0021](0021-core-background-dependencies.md) | `core:background` may use `core:observability` and `core:datastore` | Proposed |
| [0022](0022-core-platform.md) | `core:platform` and the Phase 35 platform services | Proposed |
| [0023](0023-preload-what-the-first-frame-shows.md) | Preload what the first frame shows | Proposed |
| [0024](0024-environment-values-at-runtime.md) | Environment values reach the shared code at runtime | Proposed |
| [0025](0025-koin-module-classes-and-class-bindings.md) | Koin: one module class per Gradle module, and a class for each member of a list | Proposed |
| [0026](0026-one-database-by-default.md) | One database by default, another only for a named reason | Proposed |
| [0027](0027-offline-writes-outbox.md) | Saves that survive being offline: an outbox in `AppDatabase`, sent by a feature's background task | Proposed |
| [0028](0028-property-based-tests-with-kotest-property.md) | Property-based tests with `kotest-property` | Proposed |
| [0029](0029-reporting-unexpected-failures.md) | Error boundaries report the failures they didn't expect | Proposed |
| [0030](0030-encrypted-storage.md) | Encrypted data on the device: one cipher, `cryptography-kotlin`, columns instead of a whole database | Proposed |
| [0031](0031-device-and-app-integrity.md) | Device and app integrity: own small checks, a policy in the app, and no promise | Proposed |
| [0032](0032-no-server-attestation.md) | No Play Integrity or App Attest in the template | Proposed |
| [0033](0033-one-pager.md) | One pager for online and offline-first lists | Proposed |
| [0034](0034-date-display-types.md) | Dates are shown through `DateDisplay` types, formatted by the platform | Proposed |
| [0035](0035-core-webview.md) | `core:webview`: web pages that stay on allowed sites | Proposed |
| [0036](0036-memory-leaks.md) | Finding memory leaks | Proposed |
| [0037](0037-images.md) | One setup for every image | Proposed |
| [0038](0038-files.md) | Picking and sending files | Proposed |
| [0039](0039-app-language.md) | The user picks the app's language in the app | Proposed |
| [0040](0040-core-platform-dependencies.md) | `core:platform` may use `core:datastore` | Proposed |
| [0041](0041-ios-checks-without-a-mac.md) | iOS checks when GitHub has no Mac: a neutral check, then a retry | Proposed |
| [0042](0042-remove-user-data.md) | Removing a user's data | Proposed |
| [0043](0043-receiving-files.md) | Receiving files | Proposed |
| [0044](0044-temporary-stores.md) | Temporary stores | Proposed |
| [0045](0045-core-notification.md) | `core:notification`: notifications without a server | Proposed |
| [0046](0046-core-unlock.md) | `core:unlock`: only the phone's owner | Proposed |
| [0047](0047-notification-sounds.md) | Notification sounds belong to the topic, in one file for both apps | Proposed |
| [0048](0048-push-notifications.md) | Notifications from a server: `core:push` over Firebase Cloud Messaging, optional | Proposed (on hold) |
| [0049](0049-update-required.md) | The server can ask for a newer version of the app: HTTP 426 and a sheet that leads to the store | Proposed |
| [0050](0050-login-expired.md) | When a login expires: back to the start with a message, and the data stays until the next login | Proposed |
| [0051](0051-firebase-crashlytics.md) | Crash reports go to Firebase Crashlytics, through Google's own SDK in each app shell | Proposed |

## Writing an ADR

1. Copy the structure of an existing ADR into `NNNN-short-title.md`, using the next number.
2. Status starts as `Proposed`. Change it to `Accepted` once approved, or to `Superseded by NNNN` later.
3. Never edit an accepted decision. Write a new ADR that supersedes it.
4. Add it to the table above.
5. For a new library, answer: does it keep data on the device? If it does, name the `UserDataStore` that removes it ([0042](0042-remove-user-data.md)).

An ADR is required to add a library that isn't in the approved stack, to make an exception to a module dependency rule, or to disable a quality gate.
