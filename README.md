# KMPlate

A Kotlin Multiplatform app for **Android + iOS** with a shared Compose Multiplatform UI: feature-layered modules, Clean Architecture, MVI, offline-first data, Koin and Navigation 3.

<!-- template-only -->
> **This repository is the KMP Mobile Template**, a reusable starting point for new apps. To start one, follow [Start a new project from this template](docs/NEW_PROJECT.md): the rename script turns this README into your app's README and removes the template-only files. The template's own progress is in the [roadmap](docs/ROADMAP.md).
<!-- /template-only -->

[![CI](https://github.com/muhrafitriandi/kmp-mobile-template/actions/workflows/ci.yml/badge.svg)](https://github.com/muhrafitriandi/kmp-mobile-template/actions/workflows/ci.yml)

## Documentation

- [Architecture](docs/ARCHITECTURE.md): module graph (generated), layers, cross-cutting concerns
- API docs: `./gradlew :documentation:dokkaGenerate`, then open `documentation/build/dokka/html/index.html`
- [Architecture decisions](docs/adr/README.md)
- [Build times](docs/BUILD_TIMES.md): the measured baseline (local and CI) and how to re-measure it
- [Releasing](docs/RELEASE.md): versioning, signing secrets, the dry run, checklist and rollback
- [Security](docs/SECURITY.md): what the template does per MASVS group, and what is left to the app
- [Design system spec](docs/design-system/README.md): the component API contract and an interactive playground
- [Skills index](.claude/skills/README.md): coding rules for engineers and AI agents (the stack is in `kmp-project-conventions`)

## CI

GitHub Actions runs one job, `ci`, on every pull request and on `main` (`.github/workflows/ci.yml`): the whole JVM gate (`./gradlew check`: ktlint, Detekt, Android Lint, host tests, module dependency check, Konsist, the merged Kover floor, the module graph) and the Android debug build. A second workflow, `iOS` (`.github/workflows/ios.yml`, macOS), runs the iOS simulator tests of every module and the Xcode build of the `KMPlate Dev` scheme nightly, by hand (Actions → iOS → Run workflow) and on pull requests labelled `ios`; the nightly run also builds the iOS app of a renamed template. Label a PR `ios` when it touches shared or iOS code. When GitHub has no Mac for it, the PR stays green, the check `iOS tests` says what isn't tested yet, and the missing jobs start again every 3 hours, as do those of the nightly run (`ios-without-a-mac.yml`, [ADR 0041](docs/adr/0041-ios-checks-without-a-mac.md)). Device tests run locally (`connectedAndroidDeviceTest`). release-please keeps a release PR with the next version and `CHANGELOG.md` from Conventional Commits; Renovate opens dependency updates.

One-time repo setup:

1. **Settings → Secrets and variables → Actions → Variables:** add every key from your `env.properties` (`DEV_`/`QA_`/`PROD_` × `CORE_NETWORK_BASE_URL_STRING`, `CORE_NETWORK_CLIENT_ID_STRING`, `CORE_NETWORK_HTTP_LOG_LEVEL_STRING`, `CORE_NETWORK_CERT_PINS_STRING`, `CORE_OBSERVABILITY_MIN_LOG_SEVERITY_STRING`, `CORE_SECURITY_INTEGRITY_CHECKS_BOOLEAN`, `CORE_SECURITY_SIGNING_CERT_STRING`, `CORE_WEBVIEW_ALLOWED_SITES_STRING`). `CERT_PINS` is `none` (no pinning) or at least two `sha256/…` pins; CI uses `none` when the variable isn't set. The two `CORE_SECURITY_` keys have a default on CI as well: checks off for `dev` and on for `qa` / `prod`, and no certificate to compare. `CORE_WEBVIEW_ALLOWED_SITES_STRING` (the sites the app shows inside itself, comma-separated) is `none` unless set. They are not secrets (they end up in the app), but CI also reads them from the Secrets tab.
2. Install the [Renovate GitHub App](https://github.com/apps/renovate) on the repository.
3. **Settings → Actions → General:** allow GitHub Actions to create and approve pull requests (release-please).
4. **Settings → Branches:** protect `main` and require the `ci` check. This is what blocks a merge when any gate of `check` or the build fails. Admins are not enforced on purpose: the release PR is opened with the workflow token, which starts no `ci` run, so an admin merges it with "bypass rules".

Releases: merging the release PR builds the signed AAB and the iOS archive and attaches them to the GitHub release; the `release-dry-run` PR label checks both without publishing. Setup and checklist: [docs/RELEASE.md](docs/RELEASE.md).

## Layout

* [/androidApp](./androidApp): the Android application.
* [/composeApp](./composeApp/src): the shared Compose Multiplatform app entry (`App()`, iOS `MainViewController`). Built with the `cmp.application` convention plugin.
* [/iosApp](./iosApp/iosApp): the iOS application entry point (Xcode).
* [/core](./core): shared foundation modules (`common`, `presentation`, `navigation`, `designsystem`, `network`, `database`, `datastore`, `security`, `background`, `platform`, `notification`, `webview`, `observability`, `testing`).
* [/feature](./feature): features as `<name>/{domain,data,presentation,testing}`; `articles` is the reference feature, the shape to copy for new ones; `settings` (DataStore), `registration` (a validated form), `backgroundtasks` (background work), `publishers` (an offline-first list without paging), `webpages` (web pages inside the app), `reports` (a flow of several screens over one draft), `reminders` (a notification that opens its screen) and `privatenote` (a screen only the phone's owner opens) are samples of their own patterns.
* [/build-logic](./build-logic): the convention plugins every module uses. [/coverage](./coverage), [/documentation](./documentation) and [/architecture-test](./architecture-test) aggregate coverage, API docs + module graph, and Konsist rules.

### Running the apps

Every build targets one environment: **DEV**, **QA** or **PROD**. On Android it's the product flavor (`dev`, `qa`, `prod`), on iOS the Xcode scheme. Each environment installs as its own app (`com.yandey.kmplate.dev` "KMPlate Dev", `com.yandey.kmplate.qa` "KMPlate QA", `com.yandey.kmplate` "KMPlate"), so all three can sit side by side.

| | DEV | QA | PROD |
| --- | --- | --- | --- |
| Android Studio (Build Variants, `:androidApp`, then Run) | `devDebug` | `qaDebug` | `prodDebug` |
| Terminal (build and install) | `./gradlew :androidApp:installDevDebug` | `:androidApp:installQaDebug` | `:androidApp:installProdDebug` |
| Xcode ([/iosApp](./iosApp)) | scheme `KMPlate Dev` | scheme `KMPlate QA` | scheme `KMPlate Prod` |

The shared modules have no flavors (KMP library modules can't); the app passes them its environment's values when Koin starts ([ADR 0024](docs/adr/0024-environment-values-at-runtime.md)). Per-environment values (base URL, log levels, …) live in your local, git-ignored `env.properties`. How it all fits together, and how to add an environment: `kmp-build-logic` [Environments](.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod).

Other commands:

- Android app APK: `./gradlew :androidApp:assembleQaDebug`
- Quality gate: `./gradlew check` (lint, tests, module dependency rules, architecture tests, coverage floor), auto-format: `./gradlew ktlintFormat`
- Coverage report: `./gradlew :coverage:koverHtmlReport`
- Git hooks: install [Lefthook](https://lefthook.dev) once, then run `lefthook install` in the repo (format + Detekt before a commit, Conventional Commits message check, `./gradlew check` before a push)
- iOS app: open [/iosApp](./iosApp) in Xcode, pick a `KMPlate <Env>` scheme and run.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- All tests (host + iOS simulator on macOS): `./gradlew allTests`
- Android host tests: `./gradlew testAndroidHostTest`
- Android device tests (emulator or device): `./gradlew connectedAndroidDeviceTest`
- iOS simulator tests: `./gradlew iosSimulatorArm64Test`

### Inspecting network traffic

| | Android (debug builds) | iOS |
| --- | --- | --- |
| In the app | **Chucker**: tap its notification to see every call with headers and bodies (`Authorization`, `X-Client-Id` and cookies redacted) | **Inspectra**, below |
| In the app, with mocking | **Inspectra**: tap the floating button to see the API calls or to mock an answer | the same, in a Debug build from Xcode |
| Proxy (Proxyman, Charles) | Install the proxy's CA on the device (Settings → Security → *Install a certificate* → *CA certificate*), set the Wi-Fi proxy. Debug builds trust user CAs (`androidApp/src/debug/res/xml/network_security_config.xml`) | Simulator: Proxyman's *Certificate → Install for iOS → Simulators* (Charles: *Help → SSL Proxying → Install Charles Root Certificate in iOS Simulators*); the simulator uses the Mac's proxy settings |
| Log | Logcat, tag `Network` | Xcode console (OSLog), tag `Network` |

The HTTP log level is per environment (`<ENV>_CORE_NETWORK_HTTP_LOG_LEVEL_STRING` in `env.properties`, `HEADERS` or `BODY` for dev). Release builds have neither Chucker nor user-CA trust. Certificate pinning (`<ENV>_CORE_NETWORK_CERT_PINS_STRING`) rejects a proxy's certificate, so leave the pins empty in the environment you inspect. Details: `kmp-network` [Inspecting traffic](.claude/skills/kmp-network/SKILL.md#inspecting-traffic).

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…