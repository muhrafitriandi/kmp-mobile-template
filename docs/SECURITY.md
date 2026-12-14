# Security baseline: OWASP MASVS, L1 profile

This is what the template does for each [OWASP MASVS](https://mas.owasp.org/MASVS/) control in the L1 profile (MAS-L1: standard security, the baseline for every app), and where the evidence is. A new app keeps this file and keeps it true: a change that weakens a row updates the row in the same PR, and a row that needs a decision gets an ADR.

Status:
- **Enforced:** a test, a build check or CI fails when the row stops being true.
- **Built in:** the code does it, and review keeps it; no test fails if someone removes it.
- **Per app:** the template can't decide it. The app's owner does, before the first release.

Paths are from the repository root.

## Storage

| Control | What the template does | Status | Evidence |
| --- | --- | --- | --- |
| MASVS-STORAGE-1: sensitive data is stored securely | Tokens and other secrets go in `SecureStore` only. Android: AES-256-GCM with a key generated inside the Android Keystore. iOS: Keychain items, `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`. Room and DataStore hold no secrets (**kmp-data-layer**). | Enforced | [`KeystoreCipher.kt`](../core/security/src/androidMain/kotlin/com/yandey/kmplate/core/security/KeystoreCipher.kt), [iOS `SecureStoreImpl.kt`](../core/security/src/iosMain/kotlin/com/yandey/kmplate/core/security/SecureStoreImpl.kt); tests: [`SecureStoreContractTest`](../core/security/src/commonTest/kotlin/com/yandey/kmplate/core/security/SecureStoreContractTest.kt), run on a device ([Android](../core/security/src/androidDeviceTest/kotlin/com/yandey/kmplate/core/security/SecureStoreTest.kt)) and the simulator ([iOS](../core/security/src/iosTest/kotlin/com/yandey/kmplate/core/security/SecureStoreTest.kt)) |
| MASVS-STORAGE-2: no sensitive data leaks (backups) | Android backups and device transfers leave out the SecureStore file (its Keystore key never leaves the device, so a restored copy couldn't be decrypted) and the Room cache. Keychain items are `ThisDeviceOnly`: a backup can only be restored to the same device, so they never move to another one. | Enforced | [`data_extraction_rules.xml`](../androidApp/src/main/res/xml/data_extraction_rules.xml), [`backup_rules.xml`](../androidApp/src/main/res/xml/backup_rules.xml); test: [`PlatformSecurityTest.backups_leaveOutTheSecureStore_andTheDatabase`](../architecture-test/src/test/kotlin/com/yandey/kmplate/architecture/PlatformSecurityTest.kt) |
| MASVS-STORAGE-2: no sensitive data leaks (logs) | HTTP logging sanitizes `Authorization` and the client id header at every level. | Enforced | [`HttpClientFactory.kt`](../core/network/src/commonMain/kotlin/com/yandey/kmplate/core/network/HttpClientFactory.kt); test: [`HttpClientFactoryTest`](../core/network/src/commonTest/kotlin/com/yandey/kmplate/core/network/HttpClientFactoryTest.kt) (a bearer token and the client id never reach the log) |
| MASVS-STORAGE-2: no logs in release | Log levels are set per environment: dev `Debug` / HTTP `HEADERS`, qa `Info` / `INFO`, prod `Warn` / `NONE` (`<ENV>_CORE_OBSERVABILITY_MIN_LOG_SEVERITY_STRING`, `<ENV>_CORE_NETWORK_HTTP_LOG_LEVEL_STRING`). Release builds ship no network inspector: Chucker is a `debugImplementation`, and `src/release` has an empty module. | Built in (levels: per app, in the repo Variables) | [`CoreObservabilityModule.kt`](../core/observability/src/commonMain/kotlin/com/yandey/kmplate/core/observability/di/CoreObservabilityModule.kt), [`NetworkConfig.kt`](../core/network/src/commonMain/kotlin/com/yandey/kmplate/core/network/NetworkConfig.kt), [`androidApp/build.gradle.kts`](../androidApp/build.gradle.kts), [release `NetworkInspectionModule`](../androidApp/src/release/kotlin/com/yandey/kmplate/di/NetworkInspectionModule.kt). The release checklist checks the prod values ([RELEASE.md](RELEASE.md)). |

## Crypto

| Control | What the template does | Status | Evidence |
| --- | --- | --- | --- |
| MASVS-CRYPTO-1: strong, current cryptography | No custom crypto. AES-256-GCM with a random IV per value (Android Keystore), and the Keychain on iOS. | Built in | [`KeystoreCipher.kt`](../core/security/src/androidMain/kotlin/com/yandey/kmplate/core/security/KeystoreCipher.kt) |
| MASVS-CRYPTO-2: key management | The Android key is generated in the Keystore and never exported; iOS keys are the Keychain's. No key or secret in the app binary: `BuildKonfig` holds no secrets (**kmp-build-logic**, "Build config is not a secret store"), and gitleaks scans for committed ones (see [Code](#code)). | Built in | [`KeystoreCipher.kt`](../core/security/src/androidMain/kotlin/com/yandey/kmplate/core/security/KeystoreCipher.kt), [`.gitleaks.toml`](../.gitleaks.toml) |

## Authentication

| Control | What the template does | Status | Evidence |
| --- | --- | --- | --- |
| MASVS-AUTH-1: secure authentication | The template has no sign-in. `core:network` sends a bearer token from `TokenProvider` and refreshes it once on a 401. Tokens live in `SecureStore`. | Per app (when the app adds sign-in) | [`TokenProvider.kt`](../core/network/src/commonMain/kotlin/com/yandey/kmplate/core/network/TokenProvider.kt); test: [`TokenRefreshTest`](../core/network/src/commonTest/kotlin/com/yandey/kmplate/core/network/TokenRefreshTest.kt) |
| MASVS-AUTH-2: local authentication | No biometric or device-credential gate in the template. | Per app | — |

## Network

| Control | What the template does | Status | Evidence |
| --- | --- | --- | --- |
| MASVS-NETWORK-1: TLS only, in every environment | Android refuses cleartext in every build type (`usesCleartextTraffic="false"`, a network security config with `cleartextTrafficPermitted="false"` and system CAs; debug adds user CAs for a proxy). iOS keeps App Transport Security's defaults. The build fails when an env URL isn't `https://`, in any environment. | Enforced | [`AndroidManifest.xml`](../androidApp/src/main/AndroidManifest.xml), [`network_security_config.xml`](../androidApp/src/main/res/xml/network_security_config.xml) ([debug](../androidApp/src/debug/res/xml/network_security_config.xml)); tests: [`TransportSecurityTest`](../architecture-test/src/test/kotlin/com/yandey/kmplate/architecture/TransportSecurityTest.kt), [`EnvironmentConfigResolverTest`](../build-logic/convention/src/test/kotlin/com/yandey/kmplate/convention/env/EnvironmentConfigResolverTest.kt); **kmp-network**, "Transport security" |
| MASVS-NETWORK-2: identity pinning | Optional, per app. Set `<ENV>_CORE_NETWORK_CERT_PINS_STRING` to at least two `sha256/…` pins (OkHttp `CertificatePinner`, iOS challenge handler); `none` turns it off. Pinning is an L2 control; the template ships it off. | Per app | [`PlatformEngine.android.kt`](../core/network/src/androidMain/kotlin/com/yandey/kmplate/core/network/engine/PlatformEngine.android.kt), [`PlatformEngine.ios.kt`](../core/network/src/iosMain/kotlin/com/yandey/kmplate/core/network/engine/PlatformEngine.ios.kt); test: [`NetworkConfigTest`](../core/network/src/commonTest/kotlin/com/yandey/kmplate/core/network/NetworkConfigTest.kt) (`none`, at least two pins, malformed pins fail at start-up); **kmp-network**, "Certificate pinning" |

## Platform

| Control | What the template does | Status | Evidence |
| --- | --- | --- | --- |
| MASVS-PLATFORM-1: IPC is secure (exported components) | Only the launcher activity is exported. No service, receiver or provider is exported, and no manifest sets `android:debuggable`. | Enforced | [`AndroidManifest.xml`](../androidApp/src/main/AndroidManifest.xml); test: [`PlatformSecurityTest`](../architecture-test/src/test/kotlin/com/yandey/kmplate/architecture/PlatformSecurityTest.kt) |
| MASVS-PLATFORM-1: IPC is secure (deep links) | A link is parsed, never trusted: `DeepLink.parse` rejects what isn't `scheme://host…`. Each feature accepts only its own host and well-formed ids. Anything else opens the start route. | Enforced | [`DeepLink.kt`](../core/navigation/src/commonMain/kotlin/com/yandey/kmplate/core/navigation/deeplink/DeepLink.kt); tests: [`DeepLinkTest`](../core/navigation/src/commonTest/kotlin/com/yandey/kmplate/core/navigation/deeplink/DeepLinkTest.kt), [`ArticlesDeepLinksTest`](../feature/articles/presentation/src/commonTest/kotlin/com/yandey/kmplate/feature/articles/presentation/navigation/ArticlesDeepLinksTest.kt) (sample) |
| MASVS-PLATFORM-2: WebViews are secure | The template has no WebView. An app that adds one needs an ADR: JavaScript off unless needed, no file access, an allow-list of hosts. | Per app | — |
| MASVS-PLATFORM-3: the UI is secure | `PasswordField` masks its value until the eye icon shows it, and marks the field as a password for accessibility services. | Enforced | [`PasswordField.kt`](../core/designsystem/src/commonMain/kotlin/com/yandey/kmplate/core/designsystem/component/PasswordField.kt); test: [`TextInputsUiTest.passwordField_masksTheValue_untilTheEyeIconShowsIt`](../core/designsystem/src/commonTest/kotlin/com/yandey/kmplate/core/designsystem/component/TextInputsUiTest.kt) (device and simulator) |

## Code

| Control | What the template does | Status | Evidence |
| --- | --- | --- | --- |
| MASVS-CODE-1: an up-to-date platform version | `targetSdk` 37, `minSdk` 26 (`gradle/libs.versions.toml`); Renovate proposes SDK and library updates. | Built in | [`libs.versions.toml`](../gradle/libs.versions.toml), [`renovate.json`](../renovate.json) |
| MASVS-CODE-2: an update mechanism | None in the template (store updates only). | Per app | — |
| MASVS-CODE-3: no known-vulnerable components | Every dependency is checked against a sha256 checksum. A PR that adds a vulnerable (moderate or worse) or copyleft dependency fails `Dependency review`. Actions are pinned to commit SHAs, and gitleaks scans the whole history for secrets. Push protection is on. | Enforced | [ADR 0020](adr/0020-supply-chain-and-secret-scanning.md), [`verification-metadata.xml`](../gradle/verification-metadata.xml), [`dependency-review.yml`](../.github/workflows/dependency-review.yml), [`secret-scan.yml`](../.github/workflows/secret-scan.yml), the "Check action pins" step in [`ci.yml`](../.github/workflows/ci.yml) |
| MASVS-CODE-4: input is validated | Form input is validated in the domain, and again by the use case (**kmp-form-validation**). Responses are decoded into typed DTOs, and errors become typed `DataError`s (**kmp-error-handling**). Deep links: see [Platform](#platform). | Enforced | [`RegistrationRules`](../feature/registration/domain/src/commonMain/kotlin/com/yandey/kmplate/feature/registration/domain/validation/RegistrationRules.kt) and [`RegistrationRulesTest`](../feature/registration/domain/src/commonTest/kotlin/com/yandey/kmplate/feature/registration/domain/validation/RegistrationRulesTest.kt) (sample), [`SafeApiCallTest`](../core/network/src/commonTest/kotlin/com/yandey/kmplate/core/network/SafeApiCallTest.kt) |
| Release builds are shrunk and obfuscated (R8) | Release builds run R8 with resource shrinking. The `app size` job in `ci` builds the release APK on every PR. | Built in | [`AppBuildType.kt`](../build-logic/convention/src/main/kotlin/com/yandey/kmplate/convention/model/AppBuildType.kt), [`proguard-rules.pro`](../androidApp/proguard-rules.pro), [`ci.yml`](../.github/workflows/ci.yml) |

## Not in the L1 profile

- **MASVS-RESILIENCE** (root/jailbreak detection, anti-tampering, anti-debugging): an L2/R decision per app, with an ADR.
- **MASVS-PRIVACY:** the template collects no personal data and has no analytics. An app that adds either documents what it collects, and why, in its store listings.

## Reporting a vulnerability

Open a [private security advisory](https://github.com/muhrafitriandi/kmp-mobile-template/security/advisories/new) on the repository, not a public issue. (Owner step: **Settings → Code security → Private vulnerability reporting** on.)