# 0007. Android-only test libraries in test code

- Status: Proposed
- Date: 2026-12-08
- Amends: [ADR 0006](0006-android-only-libraries-in-the-android-shell.md), which keeps Android-only libraries out of `core:*` and `feature:*`

## Context and problem statement

Tests in `commonTest` run on two platforms: on an Android device (`androidDeviceTest`) and on the iOS simulator. On Android they run on the androidx test stack. Some of its libraries exist only for Android, and the build already uses them:

- `androidx.test:runner` (in `core:testing` `androidMain`);
- `ui-test-junit4`, `ui-test-manifest` and `espresso-core` (in every `androidDeviceTest` source set, from the `compose.ui.test` convention plugin).

ADR 0006 allows Android-only libraries only in the Android shell, so these uses aren't covered by any decision. Phase 19 adds one more: Google's Accessibility Test Framework for Compose (`androidx.compose.ui:ui-test-accessibility`). It checks touch targets, labels and contrast during UI tests.

## Decision

Android-only **test** libraries from the androidx test family are allowed in test code only:

- an `androidDeviceTest` or `androidHostTest` source set, through a convention plugin or the module's build file;
- `core:testing` `androidMain`, behind an `expect` declaration in `commonMain`, with an `actual` on iOS that does the iOS equivalent, or nothing when there is none (with a KDoc that says so).

They never reach a shipped module's main source sets. `core:testing` is test-only: only test source sets may depend on it (`checkModuleDependencies`).

| Library | Where | iOS side |
| --- | --- | --- |
| `androidx.test:runner` | `core:testing` `androidMain` (device `Context` for Room) | a temp directory, no `Context` |
| `ui-test-junit4`, `ui-test-manifest`, `espresso-core` | `androidDeviceTest` (`compose.ui.test` plugin) | Compose's own iOS test host |
| `androidx.compose.ui:ui-test-accessibility` | `core:testing` `androidMain` (`enablePlatformAccessibilityChecks`) | none: no automatic checker exists for Compose on iOS; VoiceOver is checked by hand |

## Consequences

- Good: UI tests fail on accessibility errors on Android, the platform where an automatic checker exists.
- Good: the androidx test stack that the build already used now has a written decision.
- Bad: the host test classpath of every module that uses `core:testing` carries these libraries, although host tests never call them.
- Bad: iOS has no automatic accessibility check. The manual VoiceOver pass stays on the release checklist.
